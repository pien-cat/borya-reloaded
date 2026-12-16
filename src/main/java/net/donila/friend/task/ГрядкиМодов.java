package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Грядки модов еды (10.12). У дома (до 20 блоков, днём) Боря:
 *  — собирает спелые культуры модов (FD, Farm&Charm, Vinery, Croptopia…): age на максимуме. Как игрок — правым кликом
 *    (виноград, томаты), иначе срезает и сажает семя назад;
 *  — сажает семена модов на свободную пашню: семена из мешка, не хватит — сначала забирает из своих сундуков.
 * Ванильные пшеница/морковь/картошка/свёкла — по-прежнему «Урожай». Урожай — в мешок, дальше его разносит «Разгрузка».
 */
public final class ГрядкиМодов implements Task, Привычки.Торопится {
    public static volatile boolean СРАЗУ;
    static final int РАДИУС = 20;
    static final int ДОЛЬШЕ_НЕЛЬЗЯ = 3000;

    private record Дело(BlockPos где, boolean сажать, boolean сад) {
        Дело(BlockPos где, boolean сажать) { this(где, сажать, false); }
    }

    /** фруктовых деревьев мода у дома не больше стольких (листьев у дерева Croptopia ~20) */
    static final int САД = 6;

    private enum Шаг { СЕМЕНА, ОБХОД, ВСЁ }

    private final ДоСундука сундук = new ДоСундука();
    private final Посылка посылка = new Посылка();
    private final List<Дело> план = new ArrayList<>();
    private BlockPos сундукССеменами;
    private int семянНадо;
    private boolean нуженСаженец;
    private Шаг шаг = Шаг.ВСЁ;
    private boolean уСундука;
    private long смотрелВ = Long.MIN_VALUE / 2;

    /** привычки: ты занят тем же рядом — посмотреть сейчас, не дожидаясь интервала */
    @Override public void поторопить() { this.смотрелВ = Long.MIN_VALUE / 2; }
    private int начал, собрал, посадил, застрял;
    private BlockPos шёлК;

    @Override
    public String name() {
        return "ухаживает за грядками модов";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return this.шаг != Шаг.ВСЁ;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who)) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < (СРАЗУ ? 20L : Привычки.реже(who, Привычки.Дело.ОГОРОД, 200L))) return false;
        this.смотрелВ = сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !мир.isBrightOutside() || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > РАДИУС + 12) return false;
        if (Урожай.свободныхЯчеек(who.bag()) < 2) return false;
        List<BlockPos> спелые = new ArrayList<>(), пашня = new ArrayList<>();
        int фруктовыхЛистьев = 0, фруктовыхСаженцев = 0;
        int cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        int низ = Math.min(дом.низ(), who.getBlockY()) - 4, верх = Math.max(дом.верх(), who.getBlockY()) + 4;
        BlockPos.MutableBlockPos п = new BlockPos.MutableBlockPos();
        for (int dx = -РАДИУС; dx <= РАДИУС; dx++) for (int dz = -РАДИУС; dz <= РАДИУС; dz++) {
            if (!мир.hasChunk((cx + dx) >> 4, (cz + dz) >> 4)) continue;
            for (int y = низ; y <= верх; y++) {
                п.set(cx + dx, y, cz + dz);
                BlockState s = мир.getBlockState(п);
                if (ЕдаМодов.фруктовыеЛистья(s)) фруктовыхЛистьев++;
                else if (s.getBlock() instanceof SaplingBlock && ЕдаМодов.фруктовыйСаженец(new ItemStack(s.getBlock())) != null) фруктовыхСаженцев++;
                if (ЕдаМодов.спелая(s)) спелые.add(п.immutable());
                else if (s.is(Blocks.FARMLAND) && мир.isEmptyBlock(п.above())) пашня.add(п.above());
                else if (рисовоеМесто(мир, п)) пашня.add(п.immutable());
            }
        }
        // семена: сколько в мешке, сколько можно взять из сундуков
        int вМешке = ЕдаМодов.вМешке(who, x -> ЕдаМодов.росток(x) != null);
        List<BlockPos> садить = new ArrayList<>();
        this.сундукССеменами = null;
        this.семянНадо = 0;
        this.нуженСаженец = false;
        if (!пашня.isEmpty()) {
            int вСундуке = 0;
            if (вМешке < пашня.size()) {
                for (BlockPos p : ЕдаМодов.сундуки(мир, who)) {
                    int n = Box.count(Box.at(мир, p), x -> ЕдаМодов.росток(x) != null);
                    if (n > вСундуке) { вСундуке = n; this.сундукССеменами = p; }
                }
            }
            int можно = Math.min(пашня.size(), вМешке + вСундуке);
            for (BlockPos p : пашня) {
                if (садить.size() >= можно) break;
                if (годноеСемя(мир, who, p, this.сундукССеменами)) садить.add(p);
            }
            if (садить.size() <= вМешке) this.сундукССеменами = null;
            else this.семянНадо = садить.size() - вМешке;
        }
        // фруктовый саженец (Croptopia): одно дерево за обход, в стороне от дома и от других деревьев
        BlockPos сад = null;
        boolean саженецВМешке = ЕдаМодов.вМешке(who, x -> ЕдаМодов.фруктовыйСаженец(x) != null) > 0;
        BlockPos сундукССаженцем = null;
        if (!саженецВМешке) for (BlockPos p : ЕдаМодов.сундуки(мир, who))
            if (Box.count(Box.at(мир, p), x -> ЕдаМодов.фруктовыйСаженец(x) != null) > 0) { сундукССаженцем = p; break; }
        int деревьев = фруктовыхСаженцев + (фруктовыхЛистьев + 14) / 15;
        if ((саженецВМешке || сундукССаженцем != null) && деревьев < САД) {
            сад = садовоеМесто(мир, дом, низ, верх);
            if (сад != null && !саженецВМешке) {
                if (this.сундукССеменами == null) this.сундукССеменами = сундукССаженцем;
                if (this.сундукССеменами.equals(сундукССаженцем)) { this.семянНадо++; this.нуженСаженец = true; }
                else сад = null;
            }
        }
        if (спелые.isEmpty() && садить.isEmpty() && сад == null) return false;
        this.план.clear();
        List<Дело> все = new ArrayList<>();
        for (BlockPos p : спелые) все.add(new Дело(p, false));
        for (BlockPos p : садить) все.add(new Дело(p, true));
        if (сад != null) все.add(new Дело(сад, true, true));
        BlockPos от = this.сундукССеменами != null ? this.сундукССеменами : who.blockPosition();
        while (!все.isEmpty() && this.план.size() < 64) {
            final BlockPos о = от;
            Дело б = все.stream().min(Comparator.comparingDouble(x -> x.где().distSqr(о))).get();
            все.remove(б);
            this.план.add(б);
            от = б.где();
        }
        McFriend.LOGGER.info("Боря: грядки модов — спелых {}, посадить {} (семян в мешке {}, из сундука {}){}", спелые.size(), садить.size(), вМешке, this.семянНадо,
            сад == null ? "" : ", фруктовое дерево на " + сад.toShortString() + " (их у дома " + деревьев + ")");
        return true;
    }

    /** найдётся ли семя, которое приживётся на этой клетке (в мешке или в сундуке с семенами) */
    private static boolean годноеСемя(ServerLevel мир, BoryaEntity who, BlockPos где, BlockPos сундук) {
        if (подходящее(мир, who.bag(), где) >= 0) return true;
        Container я = сундук == null ? null : Box.at(мир, сундук);
        return я != null && подходящее(мир, я, где) >= 0;
    }

    private static int подходящее(ServerLevel мир, Container откуда, BlockPos где) {
        for (int i = 0; i < откуда.getContainerSize(); i++) {
            Block б = ЕдаМодов.росток(откуда.getItem(i));
            if (б != null && б.defaultBlockState().canSurvive(мир, где)) return i;
        }
        return -1;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.начал = who.tickCount;
        this.собрал = 0;
        this.посадил = 0;
        this.застрял = 0;
        this.шёлК = null;
        this.уСундука = false;
        this.посылка.сброс();
        this.шаг = this.план.isEmpty() ? Шаг.ВСЁ : this.сундукССеменами != null ? Шаг.СЕМЕНА : Шаг.ОБХОД;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.шаг == Шаг.ВСЁ || !(who.level() instanceof ServerLevel мир)) return;
        if (who.tickCount - this.начал > ДОЛЬШЕ_НЕЛЬЗЯ) { this.шаг = Шаг.ВСЁ; return; }
        if (this.шаг == Шаг.СЕМЕНА) {
            if (!this.уСундука) { this.сундук.начать(who, this.сундукССеменами); this.уСундука = true; }
            ДоСундука.Итог итог = this.сундук.тик(мир, who, ящик -> {
                int взял = Box.move(ящик, who.bag(), x -> ЕдаМодов.росток(x) != null || this.нуженСаженец && ЕдаМодов.фруктовыйСаженец(x) != null, this.семянНадо);
                McFriend.LOGGER.info("Боря: грядки модов — взял из сундука {} семян", взял);
            });
            if (итог == ДоСундука.Итог.ИДЁТ) return;
            this.шаг = Шаг.ОБХОД;
            return;
        }
        if (Урожай.свободныхЯчеек(who.bag()) == 0) { this.шаг = Шаг.ВСЁ; return; }
        Дело д = this.план.isEmpty() ? null : this.план.get(0);
        while (д != null && !актуально(мир, д)) {
            this.план.remove(0);
            д = this.план.isEmpty() ? null : this.план.get(0);
        }
        if (д == null) { this.шаг = Шаг.ВСЁ; return; }
        Vec3 ц = Vec3.atCenterOf(д.где());
        if (Math.hypot(who.getX() - ц.x, who.getZ() - ц.z) <= Урожай.ДОТЯНЕТСЯ && Math.abs(who.getY() - д.где().getY()) <= 2.5) {
            who.stop();
            who.getLookControl().setLookAt(ц.x, д.где().getY() + 0.2, ц.z);
            if (who.tickCount % 6 != 0) return;
            if (д.сад()) this.посадитьДерево(мир, who, д.где());
            else if (д.сажать()) this.посадить(мир, who, д.где());
            else {
                int n = ЕдаМодов.сорвать(мир, who, д.где(), true);
                Порт26.swing(who, InteractionHand.MAIN_HAND);
                this.собрал++;
                McFriend.LOGGER.info("Боря: грядки модов — собрал {} с {} ({} шт.)", ЕдаМодов.id(мир.getBlockState(д.где()).getBlock()), д.где().toShortString(), n);
            }
            this.план.remove(0);
            this.застрял = 0;
            return;
        }
        if (!д.где().equals(this.шёлК)) { this.шёлК = д.где(); this.застрял = 0; }
        if (++this.застрял > 300) {
            McFriend.LOGGER.info("Боря: грядки модов — к {} не подойти, пропускаю", д.где().toShortString());
            this.план.remove(0);
            this.застрял = 0;
            return;
        }
        this.посылка.к(who, д.где(), ц, 1.0);
    }

    /**
     * Рисовое поле (рис FD): стоячая вода глубиной в блок, сверху воздух, рядом (до 3 бл) уже растёт рис.
     * Без соседнего риса не сажает — чтобы не засадить пруд или канаву для полива.
     */
    static boolean рисовоеМесто(ServerLevel мир, BlockPos п) {
        BlockState s = мир.getBlockState(п);
        if (!s.is(Blocks.WATER) || !мир.getFluidState(п).isSource() || !мир.isEmptyBlock(п.above())) return false;
        if (!мир.getFluidState(п.below()).isEmpty()) return false;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            BlockState р = мир.getBlockState(п.offset(dx, 0, dz));
            if (ЕдаМодов.изМода(р.getBlock()) && р.getBlock().getStateDefinition().getProperty("supporting") != null) return true;
        }
        return false;
    }

    private static boolean актуально(ServerLevel мир, Дело д) {
        if (д.сад()) return мир.isEmptyBlock(д.где()) && мир.getBlockState(д.где().below()).is(BlockTags.DIRT);
        if (д.сажать()) return мир.isEmptyBlock(д.где()) && мир.getBlockState(д.где().below()).is(Blocks.FARMLAND) || рисовоеМесто(мир, д.где());
        return ЕдаМодов.спелая(мир.getBlockState(д.где()));
    }

    /**
     * Место под фруктовое дерево: трава/земля (не пашня), над ней 6 бл. воздуха, в 3 бл. вокруг нет брёвен, листвы,
     * саженцев и построек; не ближе 3 бл. к дому (по углам дома); 6–20 бл. от центра дома. Ближайшее к дому.
     */
    static BlockPos садовоеМесто(ServerLevel мир, HomeMemory.Дом дом, int низ, int верх) {
        float x0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, z0 = Float.MAX_VALUE, z1 = -Float.MAX_VALUE;
        for (float x : дом.углыX()) { x0 = Math.min(x0, x); x1 = Math.max(x1, x); }
        for (float z : дом.углыZ()) { z0 = Math.min(z0, z); z1 = Math.max(z1, z); }
        int cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        BlockPos лучше = null;
        double даль = Double.MAX_VALUE;
        for (int dx = -РАДИУС; dx <= РАДИУС; dx++) for (int dz = -РАДИУС; dz <= РАДИУС; dz++) {
            double d = Math.hypot(dx, dz);
            if (d < 6 || d > РАДИУС || d >= даль) continue;
            int x = cx + dx, z = cz + dz;
            if (x >= x0 - 3 && x <= x1 + 3 && z >= z0 - 3 && z <= z1 + 3) continue;
            if (!мир.hasChunk(x >> 4, z >> 4)) continue;
            for (int y = верх; y >= низ; y--) {
                BlockPos п = new BlockPos(x, y, z);
                BlockState под = мир.getBlockState(п.below());
                if (!мир.isEmptyBlock(п) || под.isAir()) continue;
                if (под.is(BlockTags.DIRT) && !под.is(Blocks.FARMLAND) && простор(мир, п)) { лучше = п; даль = d; }
                break;
            }
        }
        return лучше;
    }

    private static boolean простор(ServerLevel мир, BlockPos п) {
        for (int dy = 0; dy <= 5; dy++) if (!мир.isEmptyBlock(п.above(dy))) return false;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = -1; dy <= 5; dy++) {
            BlockState s = мир.getBlockState(п.offset(dx, dy, dz));
            if (s.isAir() || dy == -1 && s.is(BlockTags.DIRT)) continue;
            if (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.getBlock() instanceof SaplingBlock || ЕдаМодов.фруктовыеЛистья(s)) return false;
            if (dy >= 0 && !s.canBeReplaced()) return false;   // постройка, станция, сундук
            if (s.is(Blocks.FARMLAND) || s.is(Blocks.WATER)) return false;   // грядки и вода — не затенять и не трогать
        }
        return true;
    }

    private void посадитьДерево(ServerLevel мир, BoryaEntity who, BlockPos где) {
        Container м = who.bag();
        for (int i = 0; i < м.getContainerSize(); i++) {
            ItemStack s = м.getItem(i);
            Block б = ЕдаМодов.фруктовыйСаженец(s);
            if (б == null || !б.defaultBlockState().canSurvive(мир, где)) continue;
            мир.setBlockAndUpdate(где, б.defaultBlockState());
            s.shrink(1);
            м.setChanged();
            мир.playSound(null, где, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0f, 1.0f);
            Порт26.swing(who, InteractionHand.MAIN_HAND);
            this.посадил++;
            McFriend.LOGGER.info("Боря: грядки модов — посадил фруктовое дерево {} на {}", ЕдаМодов.id(б), где.toShortString());
            return;
        }
    }

    private void посадить(ServerLevel мир, BoryaEntity who, BlockPos где) {
        int i = подходящее(мир, who.bag(), где);
        if (i < 0) return;
        ItemStack s = who.bag().getItem(i);
        Block б = ЕдаМодов.росток(s);
        мир.setBlockAndUpdate(где, б.defaultBlockState());
        s.shrink(1);
        who.bag().setChanged();
        мир.playSound(null, где, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0f, 1.0f);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        this.посадил++;
        McFriend.LOGGER.info("Боря: грядки модов — посадил {} на {}", ЕдаМодов.id(б), где.toShortString());
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        if (who.level() instanceof ServerLevel мир) {
            this.сундук.закрыть(мир);
            this.смотрелВ = мир.getGameTime();
        }
        if (this.собрал + this.посадил > 0) McFriend.LOGGER.info("Боря: грядки модов — итог: собрал {}, посадил {}", this.собрал, this.посадил);
        this.план.clear();
        this.шаг = Шаг.ВСЁ;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.шаг == Шаг.ВСЁ;
    }
}
