package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Животноводство, узел «Загон» (herd.загон): у дома Боря ищет ровную площадку 7×7 (как место для грядки: до 24 бл
 * от дома, не в доме, не у твоих построек, не на пашне), подходит, показывает её искрами и спрашивает колесом:
 * «Ставь загон» / «Не тут». «Да» — сколачивает из досок (бревна сам пилит) 23 забора и калитку и ставит
 * забор по краю, калитка — на стороне к дому. Если у дома уже есть загон с калиткой — новый не предлагает.
 * Без дерева — просит досок (не чаще раза в 10 мин). Опыт ветке: +5 за загон.
 * Загон у дома ищет {@link #свой} — им пользуются «На поводке» и «Пастух».
 * 12.12 (игрок: «сам строит загон … на ровной поверхности, а если такой нет — чтоб звери выбежать не могли»):
 *  - место ровное или с перепадом до 1 бл; забор идёт по рельефу, а где рядом внутри земля выше — столб в два забора
 *    (зверь со ступеньки не перепрыгнет); калитка — только там, где ровно с обеих сторон (игрок входит и выходит);
 *  - не на грядках, не на тропе, не вплотную к дому;
 *  - игрок рядом — показывает и спрашивает; не ответил за минуту или игрока нет рядом — ставит сам («Не тут» — снесёт в другой раз не будет, просто не здесь);
 *  - свой загон запоминает в мире ({@link СвоиЗагоны}) — находит и на склоне; ферма игрока из настроек тоже загон.
 */
public final class Загон implements Task {
    public static final Identifier ПРЕДЛОЖИТЬ = McFriend.id("herd_pen_offer");
    public static final Identifier НЕТ = McFriend.id("herd_pen_no");
    public static final Identifier ПОТОМ = McFriend.id("herd_pen_later");
    public static final Identifier ГОТОВО = McFriend.id("herd_pen_done");
    public static final Identifier НЕТ_ДЕРЕВА = McFriend.id("herd_pen_need_wood");
    public static final Identifier САМ = McFriend.id("herd_pen_self");
    static final int РАДИУС = 24;
    static final int ПОЛ = 3; // забор по краю 7×7, внутри 5×5
    static final int ЗАБОРОВ = 23;
    static final long СМОТРЕТЬ_КАЖДЫЕ = 1200L;
    static final long ПОСЛЕ_ОТКАЗА = 6000L;
    static final long ПРОСИТЬ_КАЖДЫЕ = 12000L;
    static final int ЖДАТЬ_ОТВЕТА = 1200;
    /** для теста: спрашивать без паузы */
    public static volatile boolean СРАЗУ;

    enum Шаг { ИДТИ, ЖДЁТ, СТРОИТ }

    /** Найденный загон у дома: калитка, клетка снаружи и внутри у калитки, клетки внутри (x,z упакованы), высота ног. */
    public record Пен(BlockPos калитка, BlockPos снаружи, BlockPos внутри, Set<Long> клетки, int y) {
        public boolean внутри(double x, double y, double z) {
            return Math.abs(y - this.y) <= 2.5 && this.клетки.contains(ключ((int) Math.floor(x), (int) Math.floor(z)));
        }

        public boolean внутри(Entity e) {
            return внутри(e.getX(), e.getY(), e.getZ());
        }

        public BlockPos середина() {
            long sx = 0, sz = 0;
            for (long к : this.клетки) { sx += (int) (к >> 32); sz += (int) к; }
            int n = Math.max(1, this.клетки.size());
            BlockPos ц = new BlockPos((int) Math.round((double) sx / n), this.y, (int) Math.round((double) sz / n));
            if (this.клетки.contains(ключ(ц.getX(), ц.getZ()))) return ц;
            return this.внутри;
        }
    }

    private Шаг шаг = Шаг.ИДТИ;
    private BlockPos место; // блок земли в середине
    private boolean кончил;
    private int начал, ждётС, сделал, неВстал;
    private long смотрелВ = Long.MIN_VALUE / 2, можноСнова = Long.MIN_VALUE / 2, просилВ = Long.MIN_VALUE / 2;
    private final List<BlockPos> отказано = new ArrayList<>();
    private final ArrayDeque<BlockPos> план = new ArrayDeque<>();
    private final Посылка посылка = new Посылка();
    private BlockPos калитка;
    private Direction калиткаСмотрит;
    private Item забор, калиткаВещь;
    private UUID чей;
    private Разметка разметка;

    /** Разметка загона: середина (земля), позиции заборов снизу вверх по столбам, калитка и куда она смотрит (наружу). */
    record Разметка(BlockPos ц, List<BlockPos> заборы, BlockPos калитка, Direction смотрит, int лишних) {}

    @Override
    public String name() {
        return switch (this.шаг) {
            case ИДТИ -> "идёт показать место для загона";
            case ЖДЁТ -> "ждёт ответа про загон";
            case СТРОИТ -> "строит загон";
        };
    }

    @Override
    public int rank() {
        return 1;
    }

    public static long ключ(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    // ---------- найти свой загон у дома ----------

    private record Запомнил(Пен пен, long до) {}
    private static final Map<Long, Запомнил> ЗАГОНЫ = new HashMap<>();

    static boolean заборный(BlockState s) {
        return s.is(BlockTags.FENCES) || s.is(BlockTags.WALLS) || s.is(BlockTags.FENCE_GATES);
    }

    static boolean проходимо(ServerLevel мир, BlockPos p) {
        BlockState s = мир.getBlockState(p);
        return !заборный(s) && s.getCollisionShape(мир, p).isEmpty() && s.getFluidState().isEmpty();
    }

    /** Загон с калиткой у дома (до 24 бл), или null. Ищет раз в 30 с. */
    public static Пен свой(ServerLevel мир, HomeMemory.Дом дом) {
        if (дом == null) return null;
        long к = ключ((int) Math.floor(дом.x()), (int) Math.floor(дом.z())) ^ ((long) дом.низ() << 20);
        long сейчас = мир.getGameTime();
        Запомнил з = ЗАГОНЫ.get(к);
        if (з != null && з.до() > сейчас && (з.пен() == null || мир.getBlockState(з.пен().калитка()).getBlock() instanceof FenceGateBlock)) return з.пен();
        Пен пен = СвоиЗагоны.of(мир).рядом(мир, дом.x(), дом.z(), РАДИУС + 8);
        if (пен == null) пен = искать(мир, дом);
        ЗАГОНЫ.put(к, new Запомнил(пен, сейчас + 600L));
        return пен;
    }

    /** Свой загон Бори или ферма игрока из настроек (с калиткой). */
    public static Пен свой(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир)) return null;
        Пен пен = свой(мир, who.дом().дом());
        if (пен != null) return пен;
        for (net.minecraft.world.level.levelgen.structure.BoundingBox к : net.donila.friend.entity.ЗоныИгрока.фермы(who)) {
            пен = фермой(мир, к);
            if (пен != null) return пен;
        }
        return null;
    }

    /** Ферма игрока (коробка) как загон: калитка на краю коробки или в шаге за край. */
    static Пен фермой(ServerLevel мир, net.minecraft.world.level.levelgen.structure.BoundingBox к) {
        for (int x = к.minX() - 1; x <= к.maxX() + 1; x++) for (int z = к.minZ() - 1; z <= к.maxZ() + 1; z++) {
            boolean край = x <= к.minX() || x >= к.maxX() || z <= к.minZ() || z >= к.maxZ();
            if (!край) continue;
            for (int y = к.minY() - 1; y <= к.maxY() + 1; y++) {
                BlockPos p = new BlockPos(x, y, z);
                if (!мир.isLoaded(p) || !(мир.getBlockState(p).getBlock() instanceof FenceGateBlock)) continue;
                double cx = (к.minX() + к.maxX()) / 2.0, cz = (к.minZ() + к.maxZ()) / 2.0;
                double dx = x + 0.5 - cx, dz = z + 0.5 - cz;
                Direction наружу = Math.abs(dx) * (к.maxZ() - к.minZ() + 1) >= Math.abs(dz) * (к.maxX() - к.minX() + 1)
                    ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                Set<Long> клетки = new HashSet<>();
                for (int a = к.minX(); a <= к.maxX(); a++) for (int b = к.minZ(); b <= к.maxZ(); b++) {
                    BlockPos q = new BlockPos(a, y, b);
                    if (!заборный(мир.getBlockState(q)) && !(мир.getBlockState(q).getBlock() instanceof FenceGateBlock)) клетки.add(ключ(a, b));
                }
                if (клетки.isEmpty()) continue;
                return new Пен(p, p.relative(наружу), p.relative(наружу.getOpposite()), клетки, y);
            }
        }
        return null;
    }

    public static void забыть() {
        ЗАГОНЫ.clear();
    }

    static Пен искать(ServerLevel мир, HomeMemory.Дом дом) {
        int cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        Пен лучший = null;
        double ближе = Double.MAX_VALUE;
        for (int dx = -РАДИУС; dx <= РАДИУС; dx++) for (int dz = -РАДИУС; dz <= РАДИУС; dz++) {
            int x = cx + dx, z = cz + dz;
            if (!мир.hasChunk(x >> 4, z >> 4)) continue;
            for (int y = дом.низ() - 4; y <= дом.верх() + 2; y++) {
                BlockPos p = new BlockPos(x, y, z);
                BlockState s = мир.getBlockState(p);
                if (!(s.getBlock() instanceof FenceGateBlock)) continue;
                Direction f = s.getValue(HorizontalDirectionalBlock.FACING);
                for (Direction сторона : new Direction[]{f, f.getOpposite()}) {
                    BlockPos в = p.relative(сторона);
                    Set<Long> клетки = залить(мир, дом, в, p);
                    if (клетки == null) continue;
                    double d = Math.hypot(x - дом.x(), z - дом.z());
                    if (d >= ближе) continue;
                    ближе = d;
                    лучший = new Пен(p.immutable(), p.relative(сторона.getOpposite()).immutable(), в.immutable(), клетки, y);
                }
            }
        }
        return лучший;
    }

    /** Заливка от клетки внутри на уровне калитки; null — не закрыто (вышли за 12 бл или больше 200 клеток) или это дом. */
    static Set<Long> залить(ServerLevel мир, HomeMemory.Дом дом, BlockPos старт, BlockPos калитка) {
        if (!проходимо(мир, старт)) return null;
        ArrayDeque<BlockPos> очередь = new ArrayDeque<>();
        Set<Long> были = new HashSet<>();
        очередь.add(старт);
        были.add(ключ(старт.getX(), старт.getZ()));
        boolean забор = false;
        while (!очередь.isEmpty()) {
            BlockPos p = очередь.poll();
            if (Math.abs(p.getX() - калитка.getX()) > 12 || Math.abs(p.getZ() - калитка.getZ()) > 12 || были.size() > 200) return null;
            if (Грядка.вДоме(дом, p.getX(), p.getZ(), 0)) return null;
            for (Direction с : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(с);
                if (q.equals(калитка)) continue;
                if (!мир.isLoaded(q)) return null;
                if (заборный(мир.getBlockState(q))) { забор = true; continue; }
                if (!проходимо(мир, q)) continue;
                if (!были.add(ключ(q.getX(), q.getZ()))) continue;
                очередь.add(q);
            }
        }
        return забор ? были : null;
    }

    // ---------- для колеса ----------

    public static boolean ждёт(BoryaEntity who) {
        Загон з = who.tasks().найти(Загон.class);
        return з != null && who.tasks().current() == з && з.шаг == Шаг.ЖДЁТ && !з.кончил;
    }

    public static void ответ(BoryaEntity who, Player ты, boolean да) {
        Загон з = who.tasks().найти(Загон.class);
        if (з == null || !ждёт(who)) return;
        long сейчас = who.level().getGameTime();
        if (!да) {
            з.отказано.add(з.место);
            з.можноСнова = сейчас + ПОСЛЕ_ОТКАЗА;
            з.кончил = true;
            СвоиРеплики.сказать(who, НЕТ, з);
            McFriend.LOGGER.info("Боря: загон — «Не тут» ({}), поищу другое место потом", з.место.toShortString());
            return;
        }
        if (!з.сколотить(who)) {
            з.кончил = true;
            СвоиРеплики.сказать(who, НЕТ_ДЕРЕВА, з);
            McFriend.LOGGER.info("Боря: загон — «Ставь», но дерева не хватило");
            return;
        }
        з.план.clear();
        з.план.addAll(з.клетки(who));
        з.шаг = Шаг.СТРОИТ;
        з.начал = who.tickCount;
        з.чей = ты.getUUID();
        who.said().забыть(ПРЕДЛОЖИТЬ);
        McFriend.LOGGER.info("Боря: загон — «Ставь загон»: {} заборов и калитка в {}", з.план.size() - 1, з.место.toShortString());
    }

    // ---------- дерево ----------

    static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
    }

    static Item вещь(String id) {
        return Находки.вещь(id);
    }

    static int сколько(Container мешок, Predicate<ItemStack> что) {
        int n = 0;
        for (int i = 0; i < мешок.getContainerSize(); i++) if (!мешок.getItem(i).isEmpty() && что.test(мешок.getItem(i))) n += мешок.getItem(i).getCount();
        return n;
    }

    static int взять(Container мешок, Predicate<ItemStack> что, int n) {
        int взял = 0;
        for (int i = 0; i < мешок.getContainerSize() && взял < n; i++) {
            ItemStack s = мешок.getItem(i);
            if (s.isEmpty() || !что.test(s)) continue;
            int k = Math.min(n - взял, s.getCount());
            s.shrink(k);
            взял += k;
        }
        мешок.setChanged();
        return взял;
    }

    static boolean заборВещь(ItemStack s) {
        String id = id(s);
        return id.endsWith("_fence") && !id.equals("nether_brick_fence");
    }

    static boolean калиткаВещь(ItemStack s) {
        return id(s).endsWith("_fence_gate");
    }

    /** Сколько досок нужно добавить, чтобы сколотить недостающее (0 — уже всё есть). */
    static int досокНадо(Container мешок) {
        return досокНадо(мешок, ЗАБОРОВ);
    }

    static int досокНадо(Container мешок, int нужно) {
        int заборов = Math.max(0, нужно - сколько(мешок, Загон::заборВещь));
        int калиток = сколько(мешок, Загон::калиткаВещь) > 0 ? 0 : 1;
        int рецептов = (заборов + 2) / 3;
        int палок = Math.max(0, рецептов * 2 + калиток * 4 - сколько(мешок, ДеревянныеВещи::палка));
        return рецептов * 4 + калиток * 2 + (палок + 3) / 4 * 2;
    }

    /** Сколотить заборы и калитку из дерева в мешке (на месте, по рецептам). */
    int заборовНадо() {
        return this.разметка == null ? ЗАБОРОВ : this.разметка.заборы().size();
    }

    boolean сколотить(BoryaEntity who) {
        Container мешок = who.bag();
        int нужно = this.заборовНадо();
        int надо = досокНадо(мешок, нужно);
        if (надо > 0 && who.level() instanceof ServerLevel мир) ДеревянныеВещи.вДоски(who, мир, надо);
        if (сколько(мешок, ДеревянныеВещи::доска) < надо) return false;
        // порода — по самым частым доскам
        Map<String, Integer> доски = new HashMap<>();
        // полный ID: доски модов (BoP fir_planks → biomesoplenty:fir_fence), а не minecraft:fir_fence
        for (int i = 0; i < мешок.getContainerSize(); i++) if (!мешок.getItem(i).isEmpty() && ДеревянныеВещи.доска(мешок.getItem(i))) доски.merge(BuiltInRegistries.ITEM.getKey(мешок.getItem(i).getItem()).toString(), мешок.getItem(i).getCount(), Integer::sum);
        String порода = доски.entrySet().stream().max(Map.Entry.comparingByValue()).map(e -> e.getKey().replace("_planks", "")).orElse("minecraft:oak");
        Item з = ЕдаМодов.вещь(порода + "_fence"), к = ЕдаМодов.вещь(порода + "_fence_gate");
        if (з == null || з == вещь("air")) з = вещь("oak_fence");
        if (к == null || к == вещь("air")) к = вещь("oak_fence_gate");
        int заборов = Math.max(0, нужно - сколько(мешок, Загон::заборВещь));
        int калиток = сколько(мешок, Загон::калиткаВещь) > 0 ? 0 : 1;
        int рецептов = (заборов + 2) / 3;
        int палокНужно = рецептов * 2 + калиток * 4;
        int палокНет = Math.max(0, палокНужно - сколько(мешок, ДеревянныеВещи::палка));
        int связок = (палокНет + 3) / 4; // 2 доски → 4 палки
        if (связок > 0) {
            взять(мешок, ДеревянныеВещи::доска, связок * 2);
            отдать(who, new ItemStack(вещь("stick"), связок * 4));
        }
        взять(мешок, ДеревянныеВещи::палка, палокНужно);
        взять(мешок, ДеревянныеВещи::доска, рецептов * 4 + калиток * 2);
        if (рецептов > 0) отдать(who, new ItemStack(з, рецептов * 3));
        if (калиток > 0) отдать(who, new ItemStack(к, 1));
        McFriend.LOGGER.info("Боря: загон — сколотил {} заборов и {} калиток ({})", рецептов * 3, калиток, порода);
        return сколько(мешок, Загон::заборВещь) >= нужно && сколько(мешок, Загон::калиткаВещь) > 0;
    }

    static void отдать(BoryaEntity who, ItemStack s) {
        ItemStack ост = who.stow(s);
        if (!ост.isEmpty()) Порт26.spawnAtLocation(who, ост, 0.5f);
    }

    // ---------- поиск места ----------

    static boolean земля(BlockState s) {
        return s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.PODZOL);
    }

    static boolean годна(ServerLevel мир, HomeMemory.Дом дом, BlockPos ц, Placed стройка) {
        int y = ц.getY();
        for (int dx = -ПОЛ - 1; dx <= ПОЛ + 1; dx++) for (int dz = -ПОЛ - 1; dz <= ПОЛ + 1; dz++) {
            int x = ц.getX() + dx, z = ц.getZ() + dz;
            if (!мир.hasChunk(x >> 4, z >> 4)) return false;
            BlockPos б = new BlockPos(x, y, z);
            if (стройка.есть(б) || стройка.есть(б.above()) || вДомеИлиРядом(дом, x, z)) return false;
            if (мир.getBlockState(б).is(Blocks.FARMLAND) || заборный(мир.getBlockState(б.above()))) return false;
            if (Math.abs(dx) > ПОЛ || Math.abs(dz) > ПОЛ) continue;
            if (Грядка.верх(мир, x, z) != y || !земля(мир.getBlockState(б))) return false;
            BlockState над = мир.getBlockState(б.above());
            if (!над.isAir() && !(над.canBeReplaced() && над.getFluidState().isEmpty())) return false;
            BlockState выше = мир.getBlockState(б.above(2));
            if (!выше.isAir() && !(выше.canBeReplaced() && выше.getFluidState().isEmpty())) return false;
        }
        return true;
    }

    static boolean вДомеИлиРядом(HomeMemory.Дом дом, int x, int z) {
        return Грядка.вДоме(дом, x, z, 3);
    }

    static boolean свободно(BlockState s) {
        return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty();
    }

    /** Разметка 7×7 по рельефу (перепад до 1 бл); null — место не годится. */
    static Разметка разметить(ServerLevel мир, HomeMemory.Дом дом, BlockPos ц, Placed стройка) {
        int y0 = ц.getY(), R = ПОЛ + 1;
        int[][] g = new int[2 * R + 1][2 * R + 1];
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
            int x = ц.getX() + dx, z = ц.getZ() + dz;
            if (!мир.hasChunk(x >> 4, z >> 4)) return null;
            int y = Грядка.верх(мир, x, z);
            g[dx + R][dz + R] = y;
            BlockPos б = new BlockPos(x, y, z);
            BlockState s = мир.getBlockState(б);
            if (s.is(Blocks.FARMLAND) || s.is(Blocks.DIRT_PATH)) return null; // грядка, тропа
            if (стройка.есть(б) || стройка.есть(б.above()) || вДомеИлиРядом(дом, x, z)) return null;
            if (заборный(мир.getBlockState(б.above())) || мир.getBlockState(б.above()).getBlock() instanceof FenceGateBlock) return null;
            if (Math.abs(dx) > ПОЛ || Math.abs(dz) > ПОЛ) continue;
            if (Math.abs(y - y0) > 1 || !земля(s)) return null;
            if (!свободно(мир.getBlockState(б.above())) || !свободно(мир.getBlockState(б.above(2)))) return null;
        }
        // столбы: забор от земли столба до высоты самой высокой земли рядом внутри (+1)
        List<int[]> столбы = new ArrayList<>();
        int лишних = 0;
        for (int dx = -ПОЛ; dx <= ПОЛ; dx++) for (int dz = -ПОЛ; dz <= ПОЛ; dz++) {
            if (Math.abs(dx) != ПОЛ && Math.abs(dz) != ПОЛ) continue;
            int gc = g[dx + R][dz + R], top = gc;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                int nx = dx + a, nz = dz + b;
                if (Math.abs(nx) > ПОЛ || Math.abs(nz) > ПОЛ) continue;
                top = Math.max(top, g[nx + R][nz + R]);
            }
            if (top - gc > 1) return null;
            лишних += top - gc;
            столбы.add(new int[]{dx, dz, gc + 1, top + 1});
        }
        // калитка: на стороне к дому (ближе к середине стороны), иначе на других; ровно внутри, снаружи и без второго забора
        double kx = дом.x() - (ц.getX() + 0.5), kz = дом.z() - (ц.getZ() + 0.5);
        Direction кДому = Math.abs(kx) >= Math.abs(kz) ? (kx > 0 ? Direction.EAST : Direction.WEST) : (kz > 0 ? Direction.SOUTH : Direction.NORTH);
        int[] калитка = null;
        Direction смотрит = null;
        поиск:
        for (Direction сторона : new Direction[]{кДому, кДому.getClockWise(), кДому.getCounterClockWise(), кДому.getOpposite()}) {
            Direction вбок = сторона.getClockWise();
            for (int off : new int[]{0, -1, 1, -2, 2}) {
                int dx = сторона.getStepX() * ПОЛ + вбок.getStepX() * off, dz = сторона.getStepZ() * ПОЛ + вбок.getStepZ() * off;
                int gc = g[dx + R][dz + R];
                int[] ст = null;
                for (int[] x : столбы) if (x[0] == dx && x[1] == dz) ст = x;
                if (ст == null || ст[2] != ст[3]) continue;
                int ix = dx - сторона.getStepX(), iz = dz - сторона.getStepZ(), ox = dx + сторона.getStepX(), oz = dz + сторона.getStepZ();
                if (g[ix + R][iz + R] != gc || g[ox + R][oz + R] != gc) continue;
                BlockPos снаружи = new BlockPos(ц.getX() + ox, gc + 1, ц.getZ() + oz);
                if (!свободно(мир.getBlockState(снаружи)) || !свободно(мир.getBlockState(снаружи.above()))) continue;
                калитка = ст;
                смотрит = сторона;
                break поиск;
            }
        }
        if (калитка == null) return null;
        List<BlockPos> заборы = new ArrayList<>();
        for (int[] ст : столбы) {
            if (ст == калитка) continue;
            for (int y = ст[2]; y <= ст[3]; y++) заборы.add(new BlockPos(ц.getX() + ст[0], y, ц.getZ() + ст[1]));
        }
        return new Разметка(ц, заборы, new BlockPos(ц.getX() + калитка[0], калитка[2], ц.getZ() + калитка[1]), смотрит, лишних);
    }

    BlockPos найти(ServerLevel мир, HomeMemory.Дом дом) {
        Placed стройка = Placed.of(мир);
        int cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        BlockPos лучшее = null;
        double лучше = Double.MAX_VALUE;
        for (int dx = -РАДИУС + ПОЛ; dx <= РАДИУС - ПОЛ; dx++) for (int dz = -РАДИУС + ПОЛ; dz <= РАДИУС - ПОЛ; dz++) {
            if (dx * dx + dz * dz > (РАДИУС - ПОЛ) * (РАДИУС - ПОЛ)) continue;
            int x = cx + dx, z = cz + dz;
            if (!мир.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos ц = new BlockPos(x, Грядка.верх(мир, x, z), z);
            if (Math.abs(ц.getY() - дом.низ()) > 4 || !земля(мир.getBlockState(ц))) continue;
            boolean отказ = false;
            for (BlockPos о : this.отказано) if (о.distSqr(ц) < 100) { отказ = true; break; }
            if (отказ) continue;
            double оценка = Math.sqrt(dx * dx + dz * dz);
            if (оценка >= лучше) continue;
            Разметка р = разметить(мир, дом, ц, стройка);
            if (р == null) continue;
            оценка += 3.0 * р.лишних(); // ровное — лучше
            if (оценка >= лучше) continue;
            лучшее = ц;
            лучше = оценка;
            this.разметка = р;
        }
        return лучшее;
    }

    /** Клетки забора (над землёй): ближние к Боре первыми, по кругу; калитка — на стороне к дому, ставится последней. */
    List<BlockPos> клетки(BoryaEntity who) {
        if (this.разметка != null && this.разметка.ц().equals(this.место)) {
            this.калитка = this.разметка.калитка();
            this.калиткаСмотрит = this.разметка.смотрит();
            List<BlockPos> все = new ArrayList<>(this.разметка.заборы()), путь = new ArrayList<>();
            BlockPos от = who.blockPosition();
            while (!все.isEmpty()) {
                final BlockPos о = от;
                // ближний столб; в столбе — снизу вверх
                BlockPos б = все.stream().min(Comparator.<BlockPos>comparingDouble(x -> Math.hypot(x.getX() - о.getX(), x.getZ() - о.getZ())).thenComparingInt(BlockPos::getY)).get();
                все.remove(б);
                путь.add(б);
                от = б;
            }
            путь.add(this.калитка);
            return путь;
        }
        HomeMemory.Дом дом = who.дом().дом();
        double kx = дом == null ? 0 : дом.x() - (this.место.getX() + 0.5), kz = дом == null ? 0 : дом.z() - (this.место.getZ() + 0.5);
        Direction кДому = Math.abs(kx) >= Math.abs(kz) ? (kx > 0 ? Direction.EAST : Direction.WEST) : (kz > 0 ? Direction.SOUTH : Direction.NORTH);
        BlockPos верх = this.место.above();
        this.калитка = верх.relative(кДому, ПОЛ);
        // калитка в стене вдоль X смотрит на север/юг, вдоль Z — на восток/запад: проход — к дому
        this.калиткаСмотрит = кДому;
        List<BlockPos> все = new ArrayList<>();
        for (int dx = -ПОЛ; dx <= ПОЛ; dx++) for (int dz = -ПОЛ; dz <= ПОЛ; dz++) {
            if (Math.abs(dx) != ПОЛ && Math.abs(dz) != ПОЛ) continue;
            BlockPos б = верх.offset(dx, 0, dz);
            if (!б.equals(this.калитка)) все.add(б);
        }
        List<BlockPos> путь = new ArrayList<>();
        BlockPos от = who.blockPosition();
        while (!все.isEmpty()) {
            final BlockPos о = от;
            BlockPos б = все.stream().min(Comparator.comparingDouble(x -> x.distSqr(о))).get();
            все.remove(б);
            путь.add(б);
            от = б;
        }
        путь.add(this.калитка);
        return путь;
    }

    // ---------- дело ----------

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт("herd", "загон")) return false;
        long сейчас = мир.getGameTime();
        if (сейчас < this.можноСнова || (!СРАЗУ && сейчас - this.смотрелВ < Привычки.реже(who, Привычки.Дело.ФЕРМА, СМОТРЕТЬ_КАЖДЫЕ)) || сейчас - this.смотрелВ < 40 || !мир.isBrightOutside()) return false;
        this.смотрелВ = сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > РАДИУС + 16) return false;
        if (свой(who) != null) return false;
        this.разметка = null;
        BlockPos м = this.найти(мир, дом);
        if (м == null) return false;
        if (досокНадо(who.bag(), this.заборовНадо()) > ДеревянныеВещи.вМешке(who).вДосках()) {
            if (ЗапасСтаду.нужноДерево(who, досокНадо(who.bag(), this.заборовНадо()))) return false; // в сундуках есть — сходит
            if (сейчас - this.просилВ >= ПРОСИТЬ_КАЖДЫЕ) {
                this.просилВ = сейчас;
                boolean сказал = СвоиРеплики.сказать(who, НЕТ_ДЕРЕВА, this);
                McFriend.LOGGER.info("Боря: загон — место есть ({}), но дерева мало (надо {} досок, есть {}); попросил={}", м.toShortString(), досокНадо(who.bag(), this.заборовНадо()), ДеревянныеВещи.вМешке(who).вДосках(), сказал);
            }
            return false;
        }
        this.место = м;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.место == null;
        this.шаг = Шаг.ИДТИ;
        this.начал = who.tickCount;
        this.сделал = 0;
        this.неВстал = 0;
        this.план.clear();
        this.посылка.сброс();
        if (!this.кончил) McFriend.LOGGER.info("Боря: загон — нашёл место {}, иду показать", this.место.toShortString());
    }

    void искры(ServerLevel мир) {
        for (int i = -ПОЛ; i <= ПОЛ; i++) for (int[] к : new int[][]{{i, -ПОЛ}, {i, ПОЛ}, {-ПОЛ, i}, {ПОЛ, i}}) {
            BlockPos б = this.место.offset(к[0], 1, к[1]);
            мир.sendParticles(ParticleTypes.HAPPY_VILLAGER, б.getX() + 0.5, б.getY() + 0.2, б.getZ() + 0.5, 1, 0.2, 0.1, 0.2, 0.0);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        Player ты = Встречает.хозяин(who);
        switch (this.шаг) {
            case ИДТИ -> {
                if (who.tickCount - this.начал > 1200) { this.кончил = true; return; }
                BlockPos край = this.место.offset(ПОЛ + 1, 1, 0);
                if (who.position().distanceTo(Vec3.atCenterOf(край)) > 2.5) {
                    this.посылка.к(who, край, Vec3.atCenterOf(край), 1.0);
                    return;
                }
                who.stop();
                if (ты == null || ты.distanceTo(who) > 32.0) { this.строитьСам(who, ты, "тебя рядом нет"); return; }
                this.шаг = Шаг.ЖДЁТ;
                this.ждётС = who.tickCount;
                boolean сказал = СвоиРеплики.сказать(who, ПРЕДЛОЖИТЬ, this);
                McFriend.LOGGER.info("Боря: загон — показываю место {}, жду ответа колесом (сказал={})", this.место.toShortString(), сказал);
            }
            case ЖДЁТ -> {
                if (who.tickCount % 10 == 0) this.искры(мир);
                if (ты != null) who.getLookControl().setLookAt(ты.getX(), ты.getEyeY(), ты.getZ());
                if (ты == null || ты.distanceTo(who) > 32.0 || who.tickCount - this.ждётС > ЖДАТЬ_ОТВЕТА) {
                    this.строитьСам(who, ты, "ответа нет");
                }
            }
            case СТРОИТ -> строить(мир, who);
        }
    }

    /** Ставит сам — игрок не ответил или его нет рядом (12.12: «сам строит загон»). */
    private void строитьСам(BoryaEntity who, Player ты, String почему) {
        if (!this.сколотить(who)) {
            this.кончил = true;
            this.можноСнова = who.level().getGameTime() + ПОСЛЕ_ОТКАЗА;
            СвоиРеплики.сказать(who, НЕТ_ДЕРЕВА, this);
            McFriend.LOGGER.info("Боря: загон — {}, ставлю сам, но дерева не хватило", почему);
            return;
        }
        this.план.clear();
        this.план.addAll(this.клетки(who));
        this.шаг = Шаг.СТРОИТ;
        this.начал = who.tickCount;
        this.чей = ты != null ? ты.getUUID() : Хозяева.хозяин(who);
        who.said().забыть(ПРЕДЛОЖИТЬ);
        СвоиРеплики.сказать(who, САМ, this);
        McFriend.LOGGER.info("Боря: загон — {}, ставлю сам: {} заборов и калитка в {}", почему, this.план.size() - 1, this.место.toShortString());
    }

    private void строить(ServerLevel мир, BoryaEntity who) {
        if (who.tickCount - this.начал > 4800) {
            McFriend.LOGGER.info("Боря: загон — не успел, поставил {}", this.сделал);
            this.кончил = true;
            return;
        }
        BlockPos б = this.план.peek();
        if (б == null) {
            СвоиРеплики.сказать(who, ГОТОВО, this);
            Runnable опыт = () -> НовыеВетки.опыт("herd", 5, "загон");
            if (this.чей != null) Хозяева.дляНавыков(this.чей, опыт); else опыт.run();
            СвоиЗагоны.of(мир).запомнить(this.калитка, this.место.above());
            забыть();
            McFriend.LOGGER.info("Боря: загон — готово: {} заборов и калитка {}", this.сделал - 1, this.калитка.toShortString());
            this.кончил = true;
            return;
        }
        // встать снаружи забора напротив клетки
        int dx = Integer.signum(б.getX() - this.место.getX()), dz = Integer.signum(б.getZ() - this.место.getZ());
        int ax = Math.abs(б.getX() - this.место.getX()) == ПОЛ ? dx : 0, az = Math.abs(б.getZ() - this.место.getZ()) == ПОЛ ? dz : 0;
        BlockPos стоять = б.offset(ax, 0, az);
        Vec3 с = Vec3.atCenterOf(б);
        if (Math.hypot(who.getX() - с.x, who.getZ() - с.z) > 3.2 || Math.abs(who.getY() - б.getY()) > 2.5) {
            this.посылка.к(who, стоять, Vec3.atCenterOf(стоять), 1.0);
            return;
        }
        who.stop();
        who.getLookControl().setLookAt(с.x, б.getY() + 0.5, с.z);
        if (who.tickCount % 5 != 0) return;
        this.план.poll();
        BlockState там = мир.getBlockState(б);
        if (заборный(там)) { this.сделал++; return; }
        if (!там.isAir() && !там.canBeReplaced()) { McFriend.LOGGER.info("Боря: загон — {} занято, пропускаю", б.toShortString()); return; }
        if (!мир.getEntities(null, new AABB(б)).isEmpty()) {
            if (++this.неВстал < 40) { this.план.addLast(б); return; }
        }
        boolean калитка = б.equals(this.калитка);
        Container мешок = who.bag();
        ItemStack что = null;
        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (!s.isEmpty() && (калитка ? калиткаВещь(s) : заборВещь(s))) { что = s; break; }
        }
        if (что == null) {
            McFriend.LOGGER.info("Боря: загон — кончились {}", калитка ? "калитки" : "заборы");
            this.план.clear();
            return;
        }
        Block блок = Block.byItem(что.getItem());
        BlockState st = блок.defaultBlockState();
        if (калитка) st = st.setValue(HorizontalDirectionalBlock.FACING, this.калиткаСмотрит).setValue(FenceGateBlock.OPEN, false);
        if (!там.isAir()) мир.destroyBlock(б, false);
        мир.setBlock(б, st, 3);
        мир.setBlock(б, Block.updateFromNeighbourShapes(st, мир, б), 3);
        что.shrink(1);
        мешок.setChanged();
        Placed.of(мир).отметить(б);
        мир.playSound(null, б, st.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0f, 0.9f);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        this.сделал++;
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        if (this.шаг == Шаг.СТРОИТ && !this.план.isEmpty()) {
            // недостроенный — достроит в следующий раз: запомним место, пусть снова спросит не скоро
            this.можноСнова = Math.max(this.можноСнова, who.level().getGameTime() + 1200L);
        } else if (this.шаг != Шаг.СТРОИТ) {
            this.можноСнова = Math.max(this.можноСнова, who.level().getGameTime() + 1200L);
        }
        this.кончил = true;
        this.план.clear();
        this.шаг = Шаг.ИДТИ;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
