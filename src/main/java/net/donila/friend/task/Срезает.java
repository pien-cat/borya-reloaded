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
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Садовничество, узлы 09.12 — «срезать, не губя растение»:
 *  - «Тыквы и арбузы» (garden.тыквы): тыкву/арбуз рядом с привязанным к нему стеблем срезает, стебель не трогает;
 *  - «Тростник и бамбук» (garden.тростник): у столба тростника/бамбука высотой 3+ срезает всё выше нижнего блока;
 *  - «Ягоды» (garden.ягоды): спелый куст сладких ягод (возраст 2–3) — собирает ягоды, куст остаётся (возраст 1).
 * Зона — 20 бл вокруг дома; поставленное не тобой не трогает только по виду (это растения). Добыча — в мешок.
 * Опыт саду: +1 за 4 срезанных.
 */
public final class Срезает implements Task, Привычки.Торопится {
    static final int РАДИУС = 20;
    static final long СМОТРЕТЬ_КАЖДЫЕ = 300L;
    final String узел;
    private final ArrayDeque<BlockPos> план = new ArrayDeque<>();
    private final Посылка посылка = new Посылка();
    private long смотрелВ = Long.MIN_VALUE / 2;

    /** привычки: ты занят тем же рядом — посмотреть сейчас, не дожидаясь интервала */
    @Override public void поторопить() { this.смотрелВ = Long.MIN_VALUE / 2; }
    private boolean кончил;
    private int начал, срезал;

    public Срезает(String узел) {
        this.узел = узел;
    }

    @Override
    public String name() {
        return switch (this.узел) {
            case "тыквы" -> "срезает тыквы и арбузы";
            case "тростник" -> "срезает тростник";
            default -> "собирает ягоды";
        };
    }

    @Override
    public int rank() {
        return 1;
    }

    static String id(BlockState s) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
    }

    @SuppressWarnings("unchecked")
    static int возраст(BlockState s) {
        Property<?> п = s.getBlock().getStateDefinition().getProperty("age");
        return п == null ? -1 : (Integer) s.getValue((Property<Integer>) п);
    }

    @SuppressWarnings("unchecked")
    static BlockState сВозрастом(BlockState s, int в) {
        Property<?> п = s.getBlock().getStateDefinition().getProperty("age");
        return п == null ? s : s.setValue((Property<Integer>) п, в);
    }

    /** Подходит ли клетка для этого узла. */
    boolean годна(ServerLevel мир, BlockPos б, BlockState s) {
        String и = id(s);
        switch (this.узел) {
            case "тыквы": {
                if (!и.equals("pumpkin") && !и.equals("melon")) return false;
                String стебель = "attached_" + и + "_stem";
                for (Direction с : Direction.Plane.HORIZONTAL) {
                    BlockState р = мир.getBlockState(б.relative(с));
                    if (id(р).equals(стебель)) return true;
                }
                return false;
            }
            case "тростник": {
                if (!и.equals("sugar_cane") && !и.equals("bamboo")) return false;
                // срезаем всё выше нижнего: у клетки под ней тот же вид, а под той — тоже (столб 3+), либо клетка — вторая снизу при столбе 3+
                if (!id(мир.getBlockState(б.below())).equals(и)) return false;
                if (id(мир.getBlockState(б.below(2))).equals(и)) return false; // ищем только вторую снизу клетку
                return id(мир.getBlockState(б.above())).equals(и);
            }
            default:
                return и.equals("sweet_berry_bush") && возраст(s) >= 2;
        }
    }

    List<BlockPos> найти(ServerLevel мир, HomeMemory.Дом дом, BoryaEntity who) {
        List<BlockPos> все = new ArrayList<>();
        int cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        int низ = Math.min(дом.низ(), who.getBlockY()) - 4, верх = Math.max(дом.верх(), who.getBlockY()) + 6;
        BlockPos.MutableBlockPos п = new BlockPos.MutableBlockPos();
        for (int dx = -РАДИУС; dx <= РАДИУС; dx++) for (int dz = -РАДИУС; dz <= РАДИУС; dz++) {
            if (!мир.hasChunk((cx + dx) >> 4, (cz + dz) >> 4)) continue;
            for (int y = низ; y <= верх; y++) {
                п.set(cx + dx, y, cz + dz);
                BlockState s = мир.getBlockState(п);
                if (!s.isAir() && годна(мир, п, s)) все.add(п.immutable());
            }
        }
        List<BlockPos> путь = new ArrayList<>();
        BlockPos от = who.blockPosition();
        while (!все.isEmpty() && путь.size() < 32) {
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
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт("garden", this.узел)) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < Привычки.реже(who, Привычки.Дело.ОГОРОД, СМОТРЕТЬ_КАЖДЫЕ)) return false;
        this.смотрелВ = сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !мир.isBrightOutside() || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > РАДИУС + 12) return false;
        if (!(who.bag() instanceof МешокБори м) || !м.canAddItem(new ItemStack(Находки.вещь("sugar_cane")))) return false;
        this.план.clear();
        this.план.addAll(найти(мир, дом, who));
        return !this.план.isEmpty();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.план.isEmpty();
        this.начал = who.tickCount;
        this.срезал = 0;
        this.посылка.сброс();
        if (!this.кончил) McFriend.LOGGER.info("Боря: {} — {} шт. у дома", this.name(), this.план.size());
    }

    private void вМешок(BoryaEntity who, ServerLevel мир, BlockPos б, BlockState s) {
        for (ItemStack x : Block.getDrops(s, мир, б, null)) {
            ItemStack ост = who.bag() instanceof МешокБори м ? м.addItem(x) : x;
            if (!ост.isEmpty()) Block.popResource(мир, б, ост);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        BlockPos б = this.план.peek();
        if (б == null || who.tickCount - this.начал > 2400) { закончить(who); return; }
        BlockState s = мир.getBlockState(б);
        if (s.isAir() || !годна(мир, б, s)) { this.план.poll(); return; }
        Vec3 с = Vec3.atCenterOf(б);
        if (Math.hypot(who.getX() - с.x, who.getZ() - с.z) > 2.3 || Math.abs(who.getY() - б.getY()) > 3.0) {
            this.посылка.к(who, б, с, 1.0);
            return;
        }
        who.stop();
        who.getLookControl().setLookAt(с.x, с.y, с.z);
        if (who.tickCount % 8 != 0) return;
        this.план.poll();
        if (this.узел.equals("ягоды")) {
            int ягод = возраст(s) == 3 ? 2 + who.getRandom().nextInt(2) : 1 + who.getRandom().nextInt(2);
            ItemStack x = new ItemStack(Находки.вещь("sweet_berries"), ягод);
            ItemStack ост = who.bag() instanceof МешокБори м ? м.addItem(x) : x;
            if (!ост.isEmpty()) Block.popResource(мир, б, ост);
            мир.setBlockAndUpdate(б, сВозрастом(s, 1));
            мир.playSound(null, б, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0f, 0.9f);
        } else {
            // тростник/бамбук: срезаем сверху вниз всё от этой (второй снизу) клетки
            List<BlockPos> срез = new ArrayList<>();
            срез.add(б);
            if (this.узел.equals("тростник")) {
                String и = id(s);
                for (BlockPos в = б.above(); id(мир.getBlockState(в)).equals(и); в = в.above()) срез.add(в);
            }
            for (int i = срез.size() - 1; i >= 0; i--) {
                BlockPos к = срез.get(i);
                BlockState кs = мир.getBlockState(к);
                вМешок(who, мир, к, кs);
                мир.levelEvent(2001, к, Block.getId(кs));
                мир.setBlock(к, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        this.срезал++;
    }

    private void закончить(BoryaEntity who) {
        if (this.кончил) return;
        this.кончил = true;
        if (this.срезал == 0) return;
        McFriend.LOGGER.info("Боря: {} — готово, {} шт.", this.name(), this.срезал);
        int n = Math.max(1, this.срезал / 4);
        UUID чей = Хозяева.хозяин(who);
        Runnable опыт = () -> НовыеВетки.опыт("garden", n, this.узел);
        if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        закончить(who);
        this.план.clear();
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
