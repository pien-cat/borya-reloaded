package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.ServerLevel;

/**
 * Дикие культуры модов (10.12): дикая капуста/томаты/рис FD, wild_* Farm&Charm, кусты винограда Vinery.
 * Боря понемногу (24 чанка за раз) просматривает чанки в радиусе 500 блоков от дома и запоминает, где растёт
 * дикое. Днём, когда свободен и есть силы, идёт к ближайшей находке, срывает (куст винограда — правым кликом,
 * дикую культуру — срезает: из неё семена), обходит соседние в 24 блоках и возвращается домой.
 * ОГРАНИЧЕНИЕ: видит только загруженные чанки — те, что рядом с игроками (дальность прорисовки сервера).
 * Сам чанки не грузит; находки в выгруженных чанках не забываются, но идти к ним он начнёт, лишь когда чанк загрузится.
 * Берёт только то, что растёт под открытым небом (по карте высот): в пещеры и под чужие крыши не лезет.
 * Находки хранятся в памяти до перезапуска мира.
 */
public final class ДикиеКультуры implements Task {
    public static volatile boolean СРАЗУ;
    static final int ДАЛЬ = 500;
    static final int ЧАНКОВ_ЗА_РАЗ = 24;
    static final int ПОМНИТЬ = 256;
    static final int ДОЛЬШЕ_НЕЛЬЗЯ = 12000;

    private enum Шаг { ИДЁТ, ДОМОЙ, ВСЁ }

    private final Set<BlockPos> найдено = new LinkedHashSet<>();
    private final Set<BlockPos> зря = new HashSet<>();
    private final Посылка посылка = new Посылка();
    private List<long[]> чанки;
    private int индекс;
    private long ближниеВ = Long.MIN_VALUE / 2;
    private double домX = Double.NaN, домZ = Double.NaN;
    private long смотрелВ = Long.MIN_VALUE / 2;
    private long ходилВ = Long.MIN_VALUE / 2;
    private Шаг шаг = Шаг.ВСЁ;
    private BlockPos цель;
    private int начал, сорвал, проверилВ;
    private double былоДо;
    private int застрял;

    @Override
    public String name() {
        return "собирает дикие культуры";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public String doing() {
        return this.цель == null ? "" : this.цель.toShortString();
    }

    /** что Боря нашёл (для тестов и отладки) */
    public Set<BlockPos> найдено() {
        return this.найдено;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return this.шаг != Шаг.ВСЁ;
        if (!(who.level() instanceof ServerLevel мир)) return false;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < (СРАЗУ ? 10L : 40L)) return false;
        this.смотрелВ = сейчас;
        this.осмотреть(мир, дом);
        if (!Роща.свободен(who) || !мир.isBrightOutside() || !Роща.можноИдти(мир, who)) return false;
        if (сейчас - this.ходилВ < (СРАЗУ ? 40L : 2400L)) return false;
        if (Урожай.свободныхЯчеек(who.bag()) < 3) return false;
        // уходит за дикими только от дома: в походе с хозяином срывает «по пути» (СорватьПоПути), а не убегает к своим находкам
        if (Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 32) return false;
        this.цель = this.ближайшая(мир, who, дом, who.blockPosition(), Double.MAX_VALUE);
        if (this.цель == null) return false;
        McFriend.LOGGER.info("Боря: дикие культуры — иду к {} {} ({} бл. от дома, знаю мест {})", ЕдаМодов.id(мир.getBlockState(this.цель).getBlock()),
            this.цель.toShortString(), (int) Math.hypot(this.цель.getX() - дом.x(), this.цель.getZ() - дом.z()), this.найдено.size());
        return true;
    }

    /** понемногу просматривает загруженные чанки вокруг дома */
    private void осмотреть(ServerLevel мир, HomeMemory.Дом дом) {
        if (this.чанки == null || Math.hypot(дом.x() - this.домX, дом.z() - this.домZ) > 16) {
            this.домX = дом.x();
            this.домZ = дом.z();
            this.чанки = new ArrayList<>();
            int r = ДАЛЬ / 16 + 1, ox = (int) Math.floor(дом.x()) >> 4, oz = (int) Math.floor(дом.z()) >> 4;
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.hypot(dx * 16, dz * 16) > ДАЛЬ + 16) continue;
                this.чанки.add(new long[]{ox + dx, oz + dz, dx * dx + dz * dz});
            }
            this.чанки.sort((a, b) -> Long.compare(a[2], b[2]));
            this.индекс = 0;
        }
        int низ = мир.getMinSectionY();
        int новых = 0;
        String пример = null;
        // незагруженные чанки не в счёт: иначе круг по 500 бл. (~3900 чанков) шёл бы ~13 минут,
        // и новая находка у дома ждала бы своей очереди
        // раз в 10 с — ещё и все чанки в 64 бл. от дома (их ~50): что выросло у дома, видно сразу,
        // даже если Боря был занят и смотрел редко
        List<long[]> очередь = new ArrayList<>();
        boolean ближние = мир.getGameTime() - this.ближниеВ >= 200L;
        if (ближние) this.ближниеВ = мир.getGameTime();
        if (ближние) for (long[] ч : this.чанки) { if (ч[2] > 16) break; очередь.add(ч); }
        for (int k = 0, просмотрено = 0; k < ЧАНКОВ_ЗА_РАЗ && просмотрено < this.чанки.size(); просмотрено++) {
            long[] ч = this.чанки.get(this.индекс);
            this.индекс = (this.индекс + 1) % this.чанки.size();
            if (!мир.hasChunk((int) ч[0], (int) ч[1])) continue;
            if (ч[2] > 16 || !ближние) очередь.add(ч);
            k++;
        }
        for (long[] ч : очередь) {
            int cx = (int) ч[0], cz = (int) ч[1];
            if (!мир.hasChunk(cx, cz)) continue;
            LevelChunk чанк = мир.getChunk(cx, cz);
            LevelChunkSection[] секции = чанк.getSections();
            for (int i = 0; i < секции.length; i++) {
                LevelChunkSection с = секции[i];
                if (с == null || с.hasOnlyAir() || !с.maybeHas(ЕдаМодов::можетБытьДикой)) continue;
                for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                    if (!ЕдаМодов.можетБытьДикой(с.getBlockState(x, y, z))) continue;
                    BlockPos p = new BlockPos(cx * 16 + x, (низ + i) * 16 + y, cz * 16 + z);
                    if (!ЕдаМодов.дикая(мир, p)) continue;
                    if (Math.hypot(p.getX() - дом.x(), p.getZ() - дом.z()) > ДАЛЬ || !наПоверхности(мир, p)) continue;
                    if (this.найдено.size() < ПОМНИТЬ && this.найдено.add(p)) {
                        if (новых++ == 0) пример = ЕдаМодов.id(с.getBlockState(x, y, z).getBlock()) + " на " + p.toShortString();
                    }
                }
            }
        }
        if (новых > 0) McFriend.LOGGER.info("Боря: дикие культуры — заметил ещё {} (знаю {}), например {}", новых, this.найдено.size(), пример);
        // убрать то, что уже сорвали (в загруженных чанках)
        for (Iterator<BlockPos> it = this.найдено.iterator(); it.hasNext(); ) {
            BlockPos p = it.next();
            if (мир.hasChunk(p.getX() >> 4, p.getZ() >> 4) && !ЕдаМодов.дикая(мир, p)) it.remove();
        }
    }

    /** растёт под открытым небом (над ним нет твёрдого, листва не в счёт): в пещерах и под постройками не ищет */
    static boolean наПоверхности(ServerLevel мир, BlockPos p) {
        return мир.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()) <= p.getY() + 1;
    }

    private BlockPos ближайшая(ServerLevel мир, BoryaEntity who, HomeMemory.Дом дом, BlockPos от, double не_дальше) {
        BlockPos лучше = null;
        double даль = не_дальше * не_дальше;
        for (BlockPos p : this.найдено) {
            if (this.зря.contains(p) || !мир.hasChunk(p.getX() >> 4, p.getZ() >> 4) || !ЕдаМодов.дикая(мир, p) || !наПоверхности(мир, p)) continue;
            // подъём/спуск дороже шага по ровному: куст в обрыве под ногами хуже куста в 60 бл. на той же высоте
            double dx = p.getX() - от.getX(), dz = p.getZ() - от.getZ(), dy = 4.0 * (p.getY() - от.getY());
            double d = dx * dx + dz * dz + dy * dy;
            if (d < даль) { даль = d; лучше = p; }
        }
        return лучше;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.начал = who.tickCount;
        this.сорвал = 0;
        this.застрял = 0;
        this.проверилВ = who.tickCount;
        this.былоДо = Double.MAX_VALUE;
        this.посылка.сброс();
        this.шаг = this.цель == null ? Шаг.ВСЁ : Шаг.ИДЁТ;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.шаг == Шаг.ВСЁ || !(who.level() instanceof ServerLevel мир)) return;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) { this.шаг = Шаг.ВСЁ; return; }
        if (this.шаг == Шаг.ИДЁТ && (who.tickCount - this.начал > ДОЛЬШЕ_НЕЛЬЗЯ || !мир.isBrightOutside() || Урожай.свободныхЯчеек(who.bag()) == 0)) {
            McFriend.LOGGER.info("Боря: дикие культуры — пора домой (сорвал {})", this.сорвал);
            this.домой(who);
            return;
        }
        if (this.шаг == Шаг.ДОМОЙ) {
            BlockPos к = net.donila.friend.home.ПолДома.точка(who, дом);  // пол дома, не низ коробки
            if (Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) <= 12 || who.tickCount - this.начал > ДОЛЬШЕ_НЕЛЬЗЯ + 6000) {
                McFriend.LOGGER.info("Боря: дикие культуры — дома, сорвал {}", this.сорвал);
                this.шаг = Шаг.ВСЁ;
                return;
            }
            идти(мир, who, к, this.посылка);
            return;
        }
        if (this.цель == null || !ЕдаМодов.дикая(мир, this.цель)) {
            this.следующая(мир, who, дом);
            return;
        }
        Vec3 ц = Vec3.atCenterOf(this.цель);
        double до = Math.hypot(who.getX() - ц.x, who.getZ() - ц.z);
        if (до <= Урожай.ДОТЯНЕТСЯ && Math.abs(who.getY() - this.цель.getY()) <= 2.5) {
            who.stop();
            who.getLookControl().setLookAt(ц.x, this.цель.getY() + 0.2, ц.z);
            if (who.tickCount % 6 != 0) return;
            String что = ЕдаМодов.id(мир.getBlockState(this.цель).getBlock()).toString();
            int n = ЕдаМодов.сорвать(мир, who, this.цель, false);
            Порт26.swing(who, InteractionHand.MAIN_HAND);
            this.сорвал++;
            McFriend.LOGGER.info("Боря: дикие культуры — сорвал {} на {} ({} шт.)", что, this.цель.toShortString(), n);
            this.найдено.remove(this.цель);
            this.следующая(мир, who, дом);
            return;
        }
        // застрял: каждые 10 с должен подойти хотя бы на 2 блока
        if (who.tickCount - this.проверилВ >= 200) {
            this.проверилВ = who.tickCount;
            if (до > this.былоДо - 2) this.застрял++;
            else this.застрял = 0;
            this.былоДо = до;
            if (this.застрял >= 3) {
                McFriend.LOGGER.info("Боря: дикие культуры — к {} не пройти, пропускаю", this.цель.toShortString());
                this.зря.add(this.цель);
                // соседи той же кучки обычно так же недоступны (тот же обрыв/вода) — не тратить на каждого по 30 с
                for (BlockPos p : this.найдено) if (p.distSqr(this.цель) <= 64) this.зря.add(p);
                this.следующая(мир, who, дом);
                return;
            }
        }
        идти(мир, who, this.цель, this.посылка);
    }

    private void следующая(ServerLevel мир, BoryaEntity who, HomeMemory.Дом дом) {
        this.цель = this.ближайшая(мир, who, дом, who.blockPosition(), 24);
        this.застрял = 0;
        this.былоДо = Double.MAX_VALUE;
        this.проверилВ = who.tickCount;
        if (this.цель == null) this.домой(who);
    }

    private void домой(BoryaEntity who) {
        this.цель = null;
        this.шаг = Шаг.ДОМОЙ;
        this.посылка.сброс();
    }

    /** далеко — идёт перебежками по 24 блока по поверхности, близко — прямо к месту */
    static void идти(ServerLevel мир, BoryaEntity who, BlockPos куда, Посылка посылка) {
        double dx = куда.getX() + 0.5 - who.getX(), dz = куда.getZ() + 0.5 - who.getZ();
        double d = Math.hypot(dx, dz);
        BlockPos шаг = куда;
        if (d > 28) {
            int x = (int) Math.floor(who.getX() + dx / d * 24), z = (int) Math.floor(who.getZ() + dz / d * 24);
            if (мир.hasChunk(x >> 4, z >> 4)) шаг = new BlockPos(x, мир.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        }
        посылка.к(who, шаг, Vec3.atCenterOf(шаг), 3.0);
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        this.ходилВ = who.level().getGameTime();
        this.шаг = Шаг.ВСЁ;
        this.цель = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.шаг == Шаг.ВСЁ;
    }
}
