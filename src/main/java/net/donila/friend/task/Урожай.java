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
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Садовничество, узел «Урожай» (garden.урожай): у дома собирает спелую пшеницу, морковь, картошку, свёклу
 * и сразу сажает заново (одно семя из урожая уходит на пересадку). Урожай — в мешок, лишнее Боря и так относит в сундук.
 * Опыт ветке: +1 за каждую собранную грядку.
 * Берётся только в простое (как роща): не за тобой, не спит, не в воде, не по приказу.
 */
public final class Урожай implements Task, Привычки.Торопится {
    static final int РАДИУС = 20;
    /** 12.12 (игрок: огород в 48+ бл от дома): дальше РАДИУС — до стольких бл, только по поверхности — агент еды из модов */
    static final int ДВОР = 48;
    /** 12.12: ночью — только грядки, где светло от факелов (свет блоков не меньше) */
    static final int СВЕТ = 8;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 100;
    static final int ДОЛЬШЕ_НЕЛЬЗЯ = 2400;
    static final double ДОТЯНЕТСЯ = 2.3;
    private final ArrayDeque<BlockPos> план = new ArrayDeque<>();
    private final Посылка посылка = new Посылка();
    private long смотрелВ = Long.MIN_VALUE / 2;

    /** привычки: ты занят тем же рядом — посмотреть сейчас, не дожидаясь интервала */
    @Override public void поторопить() { this.смотрелВ = Long.MIN_VALUE / 2; }
    private boolean кончил;
    private int начал;
    private int собрал;
    private int застрял;
    private BlockPos шёлК;

    @Override
    public String name() {
        return "собирает урожай";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил && !this.план.isEmpty();
        Level w = who.level();
        if (!(w instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт("garden", "урожай")) return false;
        // в грозу не берётся: «укрыться» перебивает через секунду, и так по кругу (тест farm H9, 13.12); после грозы — сразу
        if (мир.isThundering()) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < Привычки.реже(who, Привычки.Дело.ОГОРОД, СМОТРЕТЬ_КАЖДЫЕ)) return !this.план.isEmpty();
        this.смотрелВ = сейчас;
        this.план.clear();
        HomeMemory.Дом дом = who.дом().дом();
        // 12.12: не isDay() — в дождь утро и вечер для него «ночь», и после «укрыться» к грядкам не возвращался
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > ДВОР + 12) return false;
        if (свободныхЯчеек(who.bag()) == 0) return false;
        this.план.addAll(найти(мир, дом, who));
        if (!днём(мир)) this.план.removeIf(ц -> мир.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, ц) < СВЕТ); // ночью — только при свете
        return !this.план.isEmpty();
    }

    /** день по часам (с рассвета до заката), а не по яркости неба */
    static boolean днём(ServerLevel мир) {
        long t = мир.getOverworldClockTime() % 24000L;
        return t < 12500L || t >= 23300L;
    }

    static int свободныхЯчеек(Container мешок) {
        int n = 0;
        for (int i = 0; i < Math.min(27, мешок.getContainerSize()); i++) if (мешок.getItem(i).isEmpty()) n++;
        // «Мешок побольше» (10.12): ещё 9 общих ячеек, если узел взят.
        if (мешок instanceof net.donila.friend.entity.МешокБори м && м.больше)
            for (int i : net.donila.friend.entity.МешокБори.ДОПОЛНИТЕЛЬНЫЕ) if (i < мешок.getContainerSize() && мешок.getItem(i).isEmpty()) n++;
        return n;
    }

    static boolean спелая(BlockState s) {
        // культуры модов (томаты FD, рис, виноград…) собирает «ГрядкиМодов»: им нужен правый клик, а не срез — агент еды из модов
        return s.getBlock() instanceof CropBlock c && c.isMaxAge(s) && !ЕдаМодов.изМода(c);
    }

    static List<BlockPos> найти(ServerLevel мир, HomeMemory.Дом дом, BoryaEntity who) {
        List<BlockPos> все = new ArrayList<>();
        int cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        int низ = Math.min(дом.низ(), who.getBlockY()) - 4, верх = Math.max(дом.верх(), who.getBlockY()) + 4;
        BlockPos.MutableBlockPos п = new BlockPos.MutableBlockPos();
        for (int dx = -ДВОР; dx <= ДВОР; dx++) for (int dz = -ДВОР; dz <= ДВОР; dz++) {
            if (!мир.hasChunk((cx + dx) >> 4, (cz + dz) >> 4)) continue;
            if (Math.abs(dx) > РАДИУС || Math.abs(dz) > РАДИУС) {
                if (dx * dx + dz * dz > ДВОР * ДВОР) continue;
                int g = Грядка.верх(мир, cx + dx, cz + dz);
                for (int y = g; y <= g + 1; y++) { п.set(cx + dx, y, cz + dz); if (спелая(мир.getBlockState(п))) все.add(п.immutable()); }
                continue;
            }
            for (int y = низ; y <= верх; y++) {
                п.set(cx + dx, y, cz + dz);
                if (спелая(мир.getBlockState(п))) все.add(п.immutable());
            }
        }
        // обход «змейкой» от Бори: каждый раз ближайшая к предыдущей
        List<BlockPos> путь = new ArrayList<>();
        BlockPos от = who.blockPosition();
        while (!все.isEmpty() && путь.size() < 64) {
            final BlockPos о = от;
            BlockPos б = все.stream().min(Comparator.comparingDouble(x -> x.distSqr(о))).get();
            все.remove(б);
            путь.add(б);
            от = б;
        }
        return путь;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.план.isEmpty();
        this.начал = who.tickCount;
        this.собрал = 0;
        this.застрял = 0;
        this.шёлК = null;
        this.посылка.сброс();
        if (!this.кончил) McFriend.LOGGER.info("Боря: урожай — спелых грядок у дома {}, иду собирать", this.план.size());
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        if (who.tickCount - this.начал > ДОЛЬШЕ_НЕЛЬЗЯ || свободныхЯчеек(who.bag()) == 0) {
            this.кончил = true;
            return;
        }
        BlockPos ц = this.план.peek();
        while (ц != null && !спелая(мир.getBlockState(ц))) {
            this.план.poll();
            ц = this.план.peek();
        }
        if (ц == null) {
            this.кончил = true;
            return;
        }
        Vec3 середина = Vec3.atCenterOf(ц);
        double до = Math.hypot(who.getX() - середина.x, who.getZ() - середина.z);
        if (до <= ДОТЯНЕТСЯ && Math.abs(who.getY() - ц.getY()) <= 2.5) {
            who.stop();
            who.getLookControl().setLookAt(середина.x, ц.getY() + 0.2, середина.z);
            if (who.tickCount % 6 != 0) return;
            this.собрать(мир, who, ц);
            this.план.poll();
            this.застрял = 0;
            return;
        }
        if (!ц.equals(this.шёлК)) {
            this.шёлК = ц;
            this.застрял = 0;
        }
        if (++this.застрял > 300) {
            McFriend.LOGGER.info("Боря: урожай — к грядке {} не подойти, пропускаю", ц.toShortString());
            this.план.poll();
            this.застрял = 0;
            return;
        }
        this.посылка.к(who, ц, середина, 1.0);
    }

    private void собрать(ServerLevel мир, BoryaEntity who, BlockPos ц) {
        BlockState s = мир.getBlockState(ц);
        if (!(s.getBlock() instanceof CropBlock c) || !c.isMaxAge(s)) return;
        List<ItemStack> дроп = Block.getDrops(s, мир, ц, null);
        Item семя = s.getBlock().asItem();
        boolean наПосадку = false;
        for (ItemStack st : дроп) {
            if (!наПосадку && st.is(семя)) {
                st.shrink(1);
                наПосадку = true;
            }
            if (st.isEmpty()) continue;
            ItemStack остаток = who.bag() instanceof SimpleContainer м ? м.addItem(st) : st;
            if (!остаток.isEmpty()) Block.popResource(мир, ц, остаток);
        }
        мир.levelEvent(2001, ц, Block.getId(s));
        мир.setBlockAndUpdate(ц, наПосадку ? c.getStateForAge(0) : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        if (наПосадку) мир.playSound(null, ц, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0f, 1.0f);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        this.собрал++;
        UUID чей = Хозяева.хозяин(who);
        Runnable опыт = () -> НовыеВетки.опыт("garden", 1, "урожай");
        if (чей != null) Хозяева.дляНавыков(чей, опыт);
        else опыт.run();
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        if (this.собрал > 0) McFriend.LOGGER.info("Боря: урожай — собрал {} грядок, пересадил", this.собрал);
        boolean прервали = !this.кончил && !this.план.isEmpty();
        this.план.clear();
        this.кончил = true;
        // прервали (укрыться, бой, сон, еда) — к брошенным грядкам вернётся через секунду, а не через 5
        this.смотрелВ = who.level().getGameTime() - (прервали ? СМОТРЕТЬ_КАЖДЫЕ - 20 : 0);
        if (прервали) McFriend.LOGGER.info("Боря: урожай — прервали, вернусь к грядкам");
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || this.план.isEmpty();
    }
}
