package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Садовничество, узел «Костная мука» (garden.мука, 09.12): у дома (20 бл) подсыпает костную муку из мешка
 * на неспелые грядки (пшеница, морковь, картошка, свёкла). За раз не больше 8 горстей, потом перерыв 5 мин —
 * чтобы не спустить всю муку. Опыт: +1 за 4 горсти.
 */
public final class Подкормка implements Task, Привычки.Торопится {
    static final int РАДИУС = 20;
    static final int ЗА_РАЗ = 8;
    static final long ПЕРЕРЫВ = 6000L;
    static final long СМОТРЕТЬ_КАЖДЫЕ = 300L;
    private final ArrayDeque<BlockPos> план = new ArrayDeque<>();
    private final Посылка посылка = new Посылка();
    private long смотрелВ = Long.MIN_VALUE / 2, можноС = Long.MIN_VALUE / 2;

    /** привычки: ты занят тем же рядом — посмотреть сейчас, не дожидаясь интервала */
    @Override public void поторопить() { this.смотрелВ = Long.MIN_VALUE / 2; }
    private boolean кончил;
    private int начал, сыпал;

    @Override
    public String name() {
        return "подкармливает грядки";
    }

    @Override
    public int rank() {
        return 1;
    }

    static boolean мука(ItemStack s) {
        return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().equals("bone_meal");
    }

    static int муки(Container мешок) {
        int n = 0;
        for (int i = 0; i < мешок.getContainerSize(); i++) if (мука(мешок.getItem(i))) n += мешок.getItem(i).getCount();
        return n;
    }

    static boolean растёт(BlockState s) {
        return s.getBlock() instanceof CropBlock c && !c.isMaxAge(s);
    }

    static List<BlockPos> найти(ServerLevel мир, HomeMemory.Дом дом, BoryaEntity who, int сколько) {
        List<BlockPos> все = new ArrayList<>();
        int cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        int низ = Math.min(дом.низ(), who.getBlockY()) - 4, верх = Math.max(дом.верх(), who.getBlockY()) + 4;
        BlockPos.MutableBlockPos п = new BlockPos.MutableBlockPos();
        for (int dx = -РАДИУС; dx <= РАДИУС; dx++) for (int dz = -РАДИУС; dz <= РАДИУС; dz++) {
            if (!мир.hasChunk((cx + dx) >> 4, (cz + dz) >> 4)) continue;
            for (int y = низ; y <= верх; y++) {
                п.set(cx + dx, y, cz + dz);
                if (растёт(мир.getBlockState(п))) все.add(п.immutable());
            }
        }
        List<BlockPos> путь = new ArrayList<>();
        BlockPos от = who.blockPosition();
        while (!все.isEmpty() && путь.size() < сколько) {
            final BlockPos о = от;
            BlockPos б = все.stream().min(Comparator.comparingDouble(x -> x.distSqr(о))).get();
            все.remove(б);
            путь.add(б);
            от = б;
        }
        return путь;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт("garden", "мука")) return false;
        long сейчас = мир.getGameTime();
        if (сейчас < this.можноС || сейчас - this.смотрелВ < Привычки.реже(who, Привычки.Дело.ОГОРОД, СМОТРЕТЬ_КАЖДЫЕ)) return false;
        this.смотрелВ = сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !мир.isBrightOutside() || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > РАДИУС + 12) return false;
        int муки = муки(who.bag());
        if (муки == 0) return false;
        this.план.clear();
        this.план.addAll(найти(мир, дом, who, Math.min(ЗА_РАЗ, муки)));
        return !this.план.isEmpty();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.план.isEmpty();
        this.начал = who.tickCount;
        this.сыпал = 0;
        this.посылка.сброс();
        if (!this.кончил) McFriend.LOGGER.info("Боря: подкормка — {} грядок, муки {}", this.план.size(), муки(who.bag()));
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        BlockPos ц = this.план.peek();
        if (ц == null || who.tickCount - this.начал > 2400) { закончить(who, мир); return; }
        if (!растёт(мир.getBlockState(ц))) { this.план.poll(); return; }
        Vec3 с = Vec3.atCenterOf(ц);
        if (Math.hypot(who.getX() - с.x, who.getZ() - с.z) > 2.3 || Math.abs(who.getY() - ц.getY()) > 2.5) {
            this.посылка.к(who, ц, с, 1.0);
            return;
        }
        who.stop();
        who.getLookControl().setLookAt(с.x, ц.getY() + 0.3, с.z);
        if (who.tickCount % 8 != 0) return;
        this.план.poll();
        Container мешок = who.bag();
        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (!мука(s)) continue;
            if (BoneMealItem.growCrop(s, мир, ц)) {
                мир.levelEvent(1505, ц, 15);
                Порт26.swing(who, InteractionHand.MAIN_HAND);
                мешок.setChanged();
                this.сыпал++;
            }
            return;
        }
        закончить(who, мир); // муки больше нет
    }

    private void закончить(BoryaEntity who, ServerLevel мир) {
        if (this.кончил) return;
        this.кончил = true;
        this.можноС = мир.getGameTime() + ПЕРЕРЫВ;
        if (this.сыпал == 0) return;
        McFriend.LOGGER.info("Боря: подкормка — подсыпал муки {} раз", this.сыпал);
        int n = Math.max(1, this.сыпал / 4);
        UUID чей = Хозяева.хозяин(who);
        Runnable опыт = () -> НовыеВетки.опыт("garden", n, "костная мука");
        if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        if (who.level() instanceof ServerLevel мир) закончить(who, мир);
        this.план.clear();
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
