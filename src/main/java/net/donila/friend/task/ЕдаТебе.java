package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/**
 * «Найди еды» — собрать нормальную порцию, а не 4 сырые курицы (жалоба 12.12, живая игра c9fa82d).
 * Пока заказ идёт и Боря у дома, до охоты «Поесть»:
 *  1. Сундуки дома: готовая еда, сначала самая сытная; берёт не больше половины еды в сундуках, то, что
 *     заготовлено, до нуля не выгребает (и каждого вида — не больше половины).
 *  2. Спелые грядки (пшеница, морковь, картошка, свёкла) в {@value #ГРЯДКИ} бл. от дома — срезает и пересаживает.
 *  3. Пшеница → хлеб на верстаке дома (3 на хлеб; запас на корм коровам — как у «Пекаря»).
 *  4. Сырое (мясо, рыба, картошка — всё, у чего есть рецепт коптильни/печи и готовое сытнее) — жарит в коптильне
 *     дома, нет её — в свободной печке. Жарит, когда набрано на порцию или «Поесть» уже несёт: охоту не перебивает.
 * Цель — {@value #ЦЕЛЬ} сытости игрока (хлеб — 5, стейк — 8); с {@value #ХВАТИТ} «Поесть» уже несёт (миксин
 * {@code НайдиЕдыСытно}). Несомое Боря сам не ест, пока сытость не ниже 5 ({@code ЗаготовкуНеЕсть}).
 * 12.12, живая игра («отдал свою», порция маленькая): свой запас Бори — общее правило {@link ЗапасБори} — снимается
 * в начале заказа и не отдаётся; порция — новая еда (сундуки, грядки, хлеб, жареное, охота) и то, что сверх запаса.
 * Цель 64, несёт с 40; за 3 минуты набралось хотя бы 16 — несёт, что есть. Отдаёт готовое, сырое — только если готового нет.
 */
public final class ЕдаТебе implements Task {
    public static final int ЦЕЛЬ = 64;
    public static final int ХВАТИТ = 40;
    /** заказ идёт дольше — несёт, что набралось, если хоть столько */
    static final int ХВАТИТ_ДОЛГО = 16;
    static final long ДОЛГО = 20 * 180;
    /** своя сытость ниже — сначала ест сам (как «Поесть»: ниже 5 добывает себе) */
    public static final double САМ_НИЖЕ = 5.0;
    /** за едой домой — если дом не дальше этого (игрок разрешила уходить далеко, 12.12) */
    static final int ДОМ_ДАЛЬ = 160;
    static final int ГРЯДКИ = 32;
    static final int ГРЯДОК_ЗА_РАЗ = 24;
    static final int КОПТИЛЬНЯ = 16;
    static final int ДОЛЬШЕ_НЕЛЬЗЯ = 20 * 150;

    enum Шаг { СУНДУКИ, ГРЯДКИ, ВЕРСТАК, ПЕЧЬ, ЖДЁТ, ВСЁ }

    private Шаг шаг = Шаг.ВСЁ;
    private long заказ = Long.MIN_VALUE;
    private boolean сундукиБыли, грядкиБыли;
    private long печьНеДо, смотрелВ = Long.MIN_VALUE / 2;
    private int начал, ждёт, застрял;
    private double ближе = Double.MAX_VALUE;
    private BlockPos доКуда;
    private Шаг план = Шаг.ВСЁ;
    private final Map<BlockPos, Map<Item, Integer>> взять = new LinkedHashMap<>();
    private final ArrayDeque<BlockPos> грядки = new ArrayDeque<>();
    private BlockPos станция, шёлК;
    private final ДоСундука сундук = new ДоСундука();
    private boolean уСундука;
    private final Посылка посылка = new Посылка();
    private int взялИзСундуков, срезал, испёк, пожарил;

    private static final Map<Item, ItemStack> ВАРЁНОЕ = new HashMap<>();
    /** шаг кончился — «Поесть» пару тиков не берёт заказ: в тот же тик планировщик пропускает кончившееся дело */
    private static final Map<java.util.UUID, Long> ПАУЗА = new java.util.concurrent.ConcurrentHashMap<>();

    public static boolean подождать(BoryaEntity who) {
        Long до = ПАУЗА.get(who.getUUID());
        return до != null && who.level().getGameTime() < до;
    }

    @Override
    public String name() {
        return switch (this.шаг) {
            case СУНДУКИ -> "берёт тебе еду из сундука";
            case ГРЯДКИ -> "собирает тебе урожай";
            case ВЕРСТАК -> "печёт тебе хлеб";
            case ПЕЧЬ, ЖДЁТ -> "жарит тебе еду";
            default -> "собирает тебе еду";
        };
    }

    @Override
    public int rank() {
        return 12;
    }

    // ---------- сколько еды ----------

    static int сытость(ItemStack s) {
        FoodProperties еда = s.get(DataComponents.FOOD);
        return еда == null ? 0 : еда.nutrition() * s.getCount();
    }

    /** что «Поесть» отдаст игроку: всё с едой, кроме золотых яблок */
    static boolean несётся(ItemStack s) {
        return !s.isEmpty() && s.has(DataComponents.FOOD) && !s.is(Items.GOLDEN_APPLE) && !s.is(Items.ENCHANTED_GOLDEN_APPLE);
    }

    /** готовое из печи/коптильни, если оно сытнее сырого; иначе пусто */
    static ItemStack варёное(ServerLevel мир, ItemStack s) {
        if (s.isEmpty() || !s.has(DataComponents.FOOD)) return ItemStack.EMPTY;
        Item что = s.getItem();
        ItemStack г = ВАРЁНОЕ.get(что);
        if (г == null) {
            г = ItemStack.EMPTY;
            SingleRecipeInput вход = new SingleRecipeInput(new ItemStack(что));
            for (RecipeType<?> тип : List.of(RecipeType.SMOKING, RecipeType.SMELTING)) {
                var r = мир.recipeAccess().getRecipeFor((RecipeType) тип, вход, мир);
                if (r.isPresent()) {
                    ItemStack res = net.donila.friend.port.ЗадачиПорт26.результат(мир, ((net.minecraft.world.item.crafting.RecipeHolder<?>) r.get()).value());
                    // сырое — то, что само почти не кормит (мясо, рыба, картошка: до 3), а жареное сытнее хотя бы на 2;
                    // хлеб (5) в печь не суём, хоть моды и делают из него тост
                    int было = сытость(new ItemStack(что)), станет = сытость(res.copyWithCount(1));
                    if (было <= 3 && станет >= было + 2) { г = res.copyWithCount(1); break; }
                }
            }
            ВАРЁНОЕ.put(что, г);
        }
        return г;
    }

    static boolean сырое(ServerLevel мир, ItemStack s) {
        return !варёное(мир, s).isEmpty();
    }

    // ---------- свой запас Бори (не отдаёт) ----------

    private record Запас(long заказ, Map<Item, Integer> оставить) {}
    private static final Map<java.util.UUID, Запас> ЗАПАС = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Свой запас Бори на этот заказ: сколько штук какой еды он держит себе (по {@link ЗапасБори}, снято в начале заказа).
     * Всё, что он принесёт нового, — сверх запаса, игроку. Заказа нет — последний снятый (для отдачи после снятия заказа).
     */
    public static Map<Item, Integer> запас(BoryaEntity who) {
        Запас з = ЗАПАС.get(who.getUUID());
        if (who.найдиЕды() == null) return з == null ? Map.of() : з.оставить();
        if (з != null && з.заказ() == who.найдиЕдыС()) return з.оставить();
        Map<Item, Integer> оставить = new HashMap<>();
        Container м = who.bag();
        for (int i = 0; i < м.getContainerSize(); i++) {
            ItemStack s = м.getItem(i);
            if (!s.isEmpty() && s.has(DataComponents.FOOD) && !оставить.containsKey(s.getItem()))
                оставить.put(s.getItem(), ЗапасБори.сколькоОставить(who, s));
        }
        оставить.values().removeIf(n -> n <= 0);
        оставить = new java.util.concurrent.ConcurrentHashMap<>(оставить);
        ЗАПАС.put(who.getUUID(), new Запас(who.найдиЕдыС(), оставить));
        McFriend.LOGGER.info("Боря: «Найди еды» — свой запас не отдаю: {}", оставить.entrySet().stream().map(e -> e.getKey().toString() + "×" + e.getValue()).toList());
        return оставить;
    }

    /** съел штуку: из своего запаса, если там она есть */
    public static void съелСвоё(BoryaEntity who, Item что) {
        Запас з = ЗАПАС.get(who.getUUID());
        if (з != null) з.оставить().computeIfPresent(что, (k, n) -> n > 1 ? n - 1 : null);
    }

    public static boolean естьЗапас(BoryaEntity who) {
        return ЗАПАС.containsKey(who.getUUID());
    }

    public static void забытьЗапас(BoryaEntity who) {
        ЗАПАС.remove(who.getUUID());
    }

    /** еда в мешке сверх запаса: вещь → штук (без золотых яблок и ядовитого); минус — штука, которую «съест» (для себеМожно) */
    static Map<Item, Integer> порция(BoryaEntity who, Item минус) {
        Map<Item, Integer> есть = new LinkedHashMap<>();
        Container м = who.bag();
        for (int i = 0; i < м.getContainerSize(); i++) {
            ItemStack s = м.getItem(i);
            if (несётся(s) && !Поесть.плохая(s)) есть.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        if (минус != null) есть.computeIfPresent(минус, (k, n) -> n - 1);
        Map<Item, Integer> оставить = запас(who);
        есть.replaceAll((k, n) -> Math.max(0, n - оставить.getOrDefault(k, 0)));
        есть.values().removeIf(n -> n <= 0);
        return есть;
    }

    private static int готово(ServerLevel мир, Map<Item, Integer> п) {
        int n = 0;
        for (var e : п.entrySet()) { ItemStack s = new ItemStack(e.getKey()); if (!сырое(мир, s)) n += сытость(s) * e.getValue(); }
        return n;
    }

    private static int будет(ServerLevel мир, Map<Item, Integer> п) {
        int n = 0;
        for (var e : п.entrySet()) { ItemStack s = new ItemStack(e.getKey()); if (сырое(мир, s)) n += сытость(варёное(мир, s)) * e.getValue(); }
        return n;
    }

    /** готовое в мешке сверх своего запаса — сколько сытости игрока */
    public static int готово(ServerLevel мир, BoryaEntity who) {
        return готово(мир, порция(who, null));
    }

    /** сырое в мешке сверх запаса — сколько будет, когда пожарит */
    static int будет(ServerLevel мир, BoryaEntity who) {
        return будет(мир, порция(who, null));
    }

    /** набрал ли на порцию (сырое — как пожаренное: пожарит перед тем, как нести); долго — хватит и меньшего */
    public static boolean хватит(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир)) return false;
        int есть = готово(мир, who) + будет(мир, who);
        return есть >= ХВАТИТ || есть >= ХВАТИТ_ДОЛГО && who.найдиЕды() != null && мир.getGameTime() - who.найдиЕдыС() >= ДОЛГО;
    }

    /**
     * Отдать игроку порцию (вместо «Поесть» — та кидала всю еду из мешка): сверх своего запаса, лучшее — готовое;
     * сырое — только если готового нет. Возвращает, сколько штук кинул.
     */
    public static int отдатьПорцию(BoryaEntity who, net.minecraft.world.phys.Vec3 куда) {
        if (!(who.level() instanceof ServerLevel мир)) return 0;
        Map<Item, Integer> п = порция(who, null);
        boolean естьГотовое = п.keySet().stream().anyMatch(x -> !сырое(мир, new ItemStack(x)));
        int кинул = 0;
        Container м = who.bag();
        for (int i = 0; i < м.getContainerSize(); i++) {
            ItemStack s = м.getItem(i);
            if (s.isEmpty()) continue;
            int можно = п.getOrDefault(s.getItem(), 0);
            if (можно <= 0 || естьГотовое && сырое(мир, s)) continue;
            int n = Math.min(можно, s.getCount());
            net.donila.friend.drop.Toss.подНоги(who, s.split(n), куда);
            п.put(s.getItem(), можно - n);
            кинул += n;
        }
        м.setChanged();
        McFriend.LOGGER.info("Боря: «Найди еды» — кинул тебе {} шт. (свой запас оставил{})", кинул, естьГотовое ? ", сырое не даю — есть готовое" : "");
        забытьЗапас(who);
        return кинул;
    }

    /** сколько штук отдаст (для фразы «Поесть»: ничего / держи) */
    public static int штукОтдаст(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир)) return 0;
        Map<Item, Integer> п = порция(who, null);
        boolean естьГотовое = п.keySet().stream().anyMatch(x -> !сырое(мир, new ItemStack(x)));
        int n = 0;
        for (var e : п.entrySet()) if (!(естьГотовое && сырое(мир, new ItemStack(e.getKey())))) n += e.getValue();
        return n;
    }

    /**
     * Можно ли Боре съесть это самому, пока идёт заказ: да, если и без этой штуки порция игроку набрана
     * (игрок, 12.12: «сам себе пусть тоже оставляет»).
     */
    public static boolean себеМожно(BoryaEntity who, ItemStack s) {
        if (!(who.level() instanceof ServerLevel мир) || s.isEmpty()) return false;
        // своё из запаса — можно всегда; из порции — если без этой штуки порция набрана
        if (запас(who).getOrDefault(s.getItem(), 0) > 0) return true;
        Map<Item, Integer> п = порция(who, s.getItem());
        int было = готово(мир, who) + будет(мир, who), станет = готово(мир, п) + будет(мир, п);
        return станет >= было || станет >= ХВАТИТ;
    }

    // ---------- когда браться ----------

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return this.шаг != Шаг.ВСЁ;
        if (!(who.level() instanceof ServerLevel мир) || who.найдиЕды() == null || who.найдиЕдыПозвал()) return false;
        if (who.погиб() || who.вОбмороке() || who.isSleeping() || who.шахта().глубоко(who)) return false;
        if (who.meters().value("сытость") < САМ_НИЖЕ) return false;
        long сейчас = мир.getGameTime();
        if (this.заказ != who.найдиЕдыС()) {
            this.заказ = who.найдиЕдыС();
            this.сундукиБыли = this.грядкиБыли = false;
            this.печьНеДо = 0;
            this.взялИзСундуков = this.срезал = this.испёк = this.пожарил = 0;
        }
        // охоту и еду «Поесть» не перебиваем, пока порция не набрана; «несёт тебе» — перебиваем, чтобы пожарить сырое
        Task сейчасДело = who.tasks().current();
        boolean несёт = сейчасДело instanceof Поесть п && "несёт тебе еду".equals(п.doing());
        if (сейчасДело instanceof Поесть && !несёт && !хватит(who)) return false;
        if (сейчас - this.смотрелВ < 20L) return false;
        this.смотрелВ = сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > ДОМ_ДАЛЬ) return false;
        int готово = готово(мир, who), будет = будет(мир, who);
        this.план = Шаг.ВСЁ;
        if (!this.сундукиБыли && готово + будет < ЦЕЛЬ && this.спланироватьСундуки(мир, who, ЦЕЛЬ - готово - будет)) this.план = Шаг.СУНДУКИ;
        else if (!this.грядкиБыли && готово + будет < ЦЕЛЬ && Урожай.свободныхЯчеек(who.bag()) > 0 && this.спланироватьГрядки(мир, who, дом, ЦЕЛЬ - готово - будет)) this.план = Шаг.ГРЯДКИ;
        else if (this.пшеницы(who) >= 3 && (this.станция = Готовит.верстак(мир, дом)) != null) this.план = Шаг.ВЕРСТАК;
        else if (будет > 0 && сейчас >= this.печьНеДо && (несёт || готово + будет >= ХВАТИТ || this.грядкиБыли && this.сундукиБыли && сейчасДело == null)
            && (this.станция = this.печь(мир, who, дом)) != null) this.план = Шаг.ПЕЧЬ;
        if (this.план != Шаг.ВСЁ) McFriend.LOGGER.info("Боря: «Найди еды» — в мешке готового на {}, сырого на {} — {}", готово, будет, this.план);
        return this.план != Шаг.ВСЁ;
    }

    private boolean спланироватьСундуки(ServerLevel мир, BoryaEntity who, int надо) {
        this.взять.clear();
        record Лежит(BlockPos где, ItemStack что, int сытно, boolean сырое) {}
        List<Лежит> всё = new ArrayList<>();
        int всего = 0;
        for (BlockPos p : ЕдаМодов.сундуки(мир, who)) {
            Container я = Box.at(мир, p);
            if (я == null) continue;
            for (int i = 0; i < я.getContainerSize(); i++) {
                ItemStack s = я.getItem(i);
                // бронь кухни — про мешок; в сундуках «Найди еды» важнее (кухня, если не хватит, вернёт взятое)
                if (!несётся(s) || !Поесть.можноСамому(s)) continue;
                boolean сыр = сырое(мир, s);
                int одна = сыр ? сытость(варёное(мир, s)) : сытость(s.copyWithCount(1));
                if (одна <= 0) continue;
                всё.add(new Лежит(p, s, одна, сыр));
                всего += одна * s.getCount();
            }
        }
        // заготовленное до нуля не выгребаем: не больше половины еды в сундуках
        int можно = Math.min(надо, всего / 2);
        if (можно <= 0) return false;
        McFriend.LOGGER.info("Боря: «Найди еды» — в сундуках еды на {} сытости, надо ещё {}, возьму на {}", всего, надо, можно);
        всё.sort(Comparator.comparing((Лежит л) -> л.сырое()).thenComparing(л -> -л.сытно()));
        int взял = 0;
        Map<Item, Integer> поВиду = new HashMap<>();
        for (Лежит л : всё) {
            if (взял >= можно) break;
            int штук = Math.min(л.что().getCount(), (можно - взял + л.сытно() - 1) / л.сытно());
            // и каждого вида — не больше половины того, что лежит
            int вида = 0;
            for (Лежит x : всё) if (x.что().is(л.что().getItem())) вида += x.что().getCount();
            int уже = поВиду.getOrDefault(л.что().getItem(), 0);
            штук = Math.min(штук, Math.max(0, вида / 2 - уже));
            if (штук <= 0) continue;
            поВиду.merge(л.что().getItem(), штук, Integer::sum);
            this.взять.computeIfAbsent(л.где(), k -> new LinkedHashMap<>()).merge(л.что().getItem(), штук, Integer::sum);
            взял += штук * л.сытно();
        }
        return !this.взять.isEmpty();
    }

    /** примерно сколько сытости игрока даст спелая грядка (пшеница — через хлеб, картошка — печёная) */
    static int сГрядки(BlockState s) {
        Block б = s.getBlock();
        if (б == Blocks.POTATOES) return 10;
        if (б == Blocks.CARROTS) return 8;
        return 2;
    }

    private boolean спланироватьГрядки(ServerLevel мир, BoryaEntity who, HomeMemory.Дом дом, int надо) {
        this.грядки.clear();
        List<BlockPos> все = new ArrayList<>();
        int cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        int низ = Math.min(дом.низ(), who.getBlockY()) - 4, верх = Math.max(дом.верх(), who.getBlockY()) + 4;
        BlockPos.MutableBlockPos п = new BlockPos.MutableBlockPos();
        for (int dx = -ГРЯДКИ; dx <= ГРЯДКИ; dx++) for (int dz = -ГРЯДКИ; dz <= ГРЯДКИ; dz++) {
            if (dx * dx + dz * dz > ГРЯДКИ * ГРЯДКИ || !мир.hasChunk((cx + dx) >> 4, (cz + dz) >> 4)) continue;
            for (int y = низ; y <= верх; y++) {
                п.set(cx + dx, y, cz + dz);
                if (Урожай.спелая(мир.getBlockState(п))) все.add(п.immutable());
            }
        }
        // столько, сколько надо на порцию, — остальное «Урожаю»
        BlockPos от = who.blockPosition();
        int даст = 0;
        while (!все.isEmpty() && this.грядки.size() < ГРЯДОК_ЗА_РАЗ && даст < надо) {
            final BlockPos о = от;
            BlockPos б = все.stream().min(Comparator.comparingDouble(x -> x.distSqr(о))).get();
            все.remove(б);
            this.грядки.add(б);
            даст += сГрядки(мир.getBlockState(б));
            от = б;
        }
        return !this.грядки.isEmpty();
    }

    private int пшеницы(BoryaEntity who) {
        Готовит пекарь = new Готовит("пекарь");
        return Загон.сколько(who.bag(), пекарь.это("wheat")) - пекарь.запас();
    }

    /** коптильня у дома (свободная), иначе свободная печка, которую не занимает железо */
    private BlockPos печь(ServerLevel мир, BoryaEntity who, HomeMemory.Дом дом) {
        BlockPos ц = Готовит.середина(дом);
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(ц.getX() - КОПТИЛЬНЯ, ц.getY() - 4, ц.getZ() - КОПТИЛЬНЯ,
                ц.getX() + КОПТИЛЬНЯ, Math.max(ц.getY() + 4, дом.верх()), ц.getZ() + КОПТИЛЬНЯ)) {
            if (!мир.getBlockState(p).is(Blocks.SMOKER) || !(мир.getBlockEntity(p) instanceof AbstractFurnaceBlockEntity к)) continue;
            if (!к.getItem(0).isEmpty() || !к.getItem(2).isEmpty() || СтанцииБори.закрыта(who, p)) continue;
            double d = p.distSqr(who.blockPosition());
            if (d < ближе) { ближе = d; лучшая = p.immutable(); }
        }
        if (лучшая != null) return лучшая;
        BlockPos печка = Готовит.печка(who, мир, дом);
        return печка == null || СтанцииБори.закрыта(who, печка) ? null : печка;
    }

    // ---------- дело ----------

    @Override
    public void begin(BoryaEntity who) {
        this.шаг = this.план;
        this.начал = who.tickCount;
        this.ждёт = 0;
        this.застрял = 0;
        this.шёлК = null;
        this.уСундука = false;
        this.посылка.сброс();
        if (this.шаг == Шаг.СУНДУКИ) {
            this.сундукиБыли = true;
            McFriend.LOGGER.info("Боря: «Найди еды» — сначала из сундуков дома: {}", this.описать());
        } else if (this.шаг == Шаг.ГРЯДКИ) {
            this.грядкиБыли = true;
            McFriend.LOGGER.info("Боря: «Найди еды» — спелых грядок {}, соберу", this.грядки.size());
        }
    }

    private String описать() {
        List<String> ч = new ArrayList<>();
        for (var e : this.взять.entrySet()) for (var в : e.getValue().entrySet()) ч.add(в.getValue() + " " + ЕдаМодов.id(new ItemStack(в.getKey())).getPath());
        return String.join(", ", ч);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.шаг == Шаг.ВСЁ || !(who.level() instanceof ServerLevel мир)) return;
        if (who.tickCount - this.начал > ДОЛЬШЕ_НЕЛЬЗЯ || who.найдиЕды() == null || who.meters().value("сытость") < 3.0) {
            if (this.шаг == Шаг.ЖДЁТ) this.печьНеДо = мир.getGameTime() + 2400L;
            McFriend.LOGGER.info("Боря: «Найди еды» — {}: бросаю", who.найдиЕды() == null ? "заказ снят" : "долго или сам голоден");
            this.шаг = Шаг.ВСЁ;
            return;
        }
        switch (this.шаг) {
            case СУНДУКИ -> this.сундуки(мир, who);
            case ГРЯДКИ -> this.грядки(мир, who);
            case ВЕРСТАК -> this.верстак(мир, who);
            case ПЕЧЬ -> this.положить(мир, who);
            case ЖДЁТ -> this.ждать(мир, who);
            default -> { }
        }
    }

    private void сундуки(ServerLevel мир, BoryaEntity who) {
        if (this.взять.isEmpty()) { this.шаг = Шаг.ВСЁ; return; }
        BlockPos p = this.взять.keySet().iterator().next();
        if (!this.уСундука) { this.сундук.начать(who, p); this.уСундука = true; }
        ДоСундука.Итог итог = this.сундук.тик(мир, who, ящик -> this.взятьИз(who, p, ящик));
        if (итог == ДоСундука.Итог.ИДЁТ) return;
        if (итог != ДоСундука.Итог.ГОТОВО) McFriend.LOGGER.info("Боря: «Найди еды» — до сундука {} не дошёл", p.toShortString());
        this.взять.remove(p);
        this.уСундука = false;
    }

    private void взятьИз(BoryaEntity who, BlockPos p, Container ящик) {
        if (!(who.bag() instanceof SimpleContainer мешок)) return;
        Map<Item, Integer> что = this.взять.getOrDefault(p, Map.of());
        for (var e : что.entrySet()) {
            int надо = e.getValue();
            for (int i = 0; i < ящик.getContainerSize() && надо > 0; i++) {
                ItemStack s = ящик.getItem(i);
                if (!s.is(e.getKey())) continue;
                ItemStack взял = s.split(Math.min(надо, s.getCount()));
                надо -= взял.getCount();
                this.взялИзСундуков += взял.getCount();
                ItemStack о = мешок.addItem(взял);
                if (!о.isEmpty()) { s.grow(о.getCount()); надо += о.getCount(); this.взялИзСундуков -= о.getCount(); break; }
            }
        }
        ящик.setChanged();
        мешок.setChanged();
        Порт26.swing(who, InteractionHand.MAIN_HAND);
    }

    private void грядки(ServerLevel мир, BoryaEntity who) {
        if (Урожай.свободныхЯчеек(who.bag()) == 0) { this.шаг = Шаг.ВСЁ; return; }
        BlockPos ц = this.грядки.peek();
        while (ц != null && !Урожай.спелая(мир.getBlockState(ц))) { this.грядки.poll(); ц = this.грядки.peek(); }
        if (ц == null) {
            McFriend.LOGGER.info("Боря: «Найди еды» — собрал грядок {}", this.срезал);
            this.шаг = Шаг.ВСЁ;
            return;
        }
        Vec3 с = Vec3.atCenterOf(ц);
        if (Math.hypot(who.getX() - с.x, who.getZ() - с.z) <= Урожай.ДОТЯНЕТСЯ && Math.abs(who.getY() - ц.getY()) <= 2.5) {
            who.stop();
            who.getLookControl().setLookAt(с.x, ц.getY() + 0.2, с.z);
            if (who.tickCount % 6 != 0) return;
            this.срезать(мир, who, ц);
            this.грядки.poll();
            this.застрял = 0;
            return;
        }
        if (!ц.equals(this.шёлК)) { this.шёлК = ц; this.застрял = 0; }
        if (++this.застрял > 300) { this.грядки.poll(); this.застрял = 0; return; }
        this.посылка.к(who, ц, с, 1.0);
    }

    /** как «Урожай»: срезать спелое, одно семя — на посадку, остальное в мешок */
    private void срезать(ServerLevel мир, BoryaEntity who, BlockPos ц) {
        BlockState s = мир.getBlockState(ц);
        if (!(s.getBlock() instanceof CropBlock c) || !c.isMaxAge(s)) return;
        List<ItemStack> дроп = Block.getDrops(s, мир, ц, null);
        Item семя = s.getBlock().asItem();
        boolean наПосадку = false;
        for (ItemStack st : дроп) {
            if (!наПосадку && st.is(семя)) { st.shrink(1); наПосадку = true; }
            if (st.isEmpty()) continue;
            ItemStack о = who.bag() instanceof SimpleContainer м ? м.addItem(st) : st;
            if (!о.isEmpty()) Block.popResource(мир, ц, о);
        }
        мир.levelEvent(2001, ц, Block.getId(s));
        мир.setBlockAndUpdate(ц, наПосадку ? c.getStateForAge(0) : Blocks.AIR.defaultBlockState());
        if (наПосадку) мир.playSound(null, ц, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0f, 1.0f);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        this.срезал++;
    }

    private boolean дошёл(BoryaEntity who, BlockPos к) {
        Vec3 с = Vec3.atCenterOf(к);
        if (Math.hypot(who.getX() - с.x, who.getZ() - с.z) <= 2.3 && Math.abs(who.getY() - к.getY()) <= 2.5) {
            who.stop();
            who.getLookControl().setLookAt(с.x, к.getY() + 0.5, с.z);
            return true;
        }
        // застрял — когда 30 с не становится ближе (живая игра: с 135 бл не дошёл за 30 с и бросил)
        double д = Math.hypot(who.getX() - с.x, who.getZ() - с.z);
        if (!к.equals(this.доКуда)) { this.доКуда = к; this.ближе = Double.MAX_VALUE; this.застрял = 0; }
        if (д < this.ближе - 1.0) { this.ближе = д; this.застрял = 0; }
        if (++this.застрял > 600) {
            McFriend.LOGGER.info("Боря: «Найди еды» — к {} не подойти", к.toShortString());
            this.шаг = Шаг.ВСЁ;
            return false;
        }
        this.посылка.к(who, к, с, 1.0);
        return false;
    }

    /** хлеб на верстаке: стучит, как «Пекарь» */
    private void верстак(ServerLevel мир, BoryaEntity who) {
        if (!мир.getBlockState(this.станция).is(Blocks.CRAFTING_TABLE)) { this.шаг = Шаг.ВСЁ; return; }
        if (!this.дошёл(who, this.станция)) return;
        if (++this.ждёт % 8 != 0) return;
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        if (this.ждёт < 24) return;
        Готовит пекарь = new Готовит("пекарь");
        int хлебов = Math.min(16, this.пшеницы(who) / 3);
        int сделал = 0;
        for (; сделал < хлебов; сделал++) {
            if (Загон.сколько(who.bag(), пекарь.это("wheat")) < 3) break;
            for (int k = 0; k < 3; k++) ЕдаМодов.изМешка(who, пекарь.это("wheat"));
            ItemStack о = who.bag() instanceof SimpleContainer м ? м.addItem(new ItemStack(Items.BREAD)) : ItemStack.EMPTY;
            if (!о.isEmpty()) Block.popResource(мир, who.blockPosition(), о);
        }
        this.испёк += сделал;
        мир.playSound(null, this.станция, SoundEvents.WOOD_BREAK, SoundSource.NEUTRAL, 0.5f, 1.0f);
        McFriend.LOGGER.info("Боря: «Найди еды» — испёк хлеба {} на верстаке {}", сделал, this.станция.toShortString());
        this.шаг = Шаг.ВСЁ;
    }

    /** сырое — в коптильню/печку: самое многочисленное сырое (одного вида), топливо из мешка */
    private void положить(ServerLevel мир, BoryaEntity who) {
        if (!(мир.getBlockEntity(this.станция) instanceof AbstractFurnaceBlockEntity печь) || !печь.getItem(0).isEmpty()) { this.шаг = Шаг.ВСЁ; return; }
        if (!this.дошёл(who, this.станция)) return;
        boolean коптильня = мир.getBlockState(this.станция).is(Blocks.SMOKER);
        // своё сырьё (запас Бори) не жарим — только сверх запаса
        Map<Item, Integer> сырого = new LinkedHashMap<>(порция(who, null));
        сырого.keySet().removeIf(x -> !сырое(мир, new ItemStack(x)));
        Item что = сырого.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        if (что == null) { this.шаг = Шаг.ВСЁ; return; }
        int штук = Math.min(сырого.get(что), коптильня ? 24 : 12);
        if (!Печка.топить(who, мир, печь, штук)) {
            McFriend.LOGGER.info("Боря: «Найди еды» — нечем топить {}, несу сырое", коптильня ? "коптильню" : "печку");
            this.печьНеДо = мир.getGameTime() + 6000L;
            this.шаг = Шаг.ВСЁ;
            return;
        }
        ItemStack вход = Toss.take(who.bag(), new ItemStack(что), штук);
        печь.setItem(0, вход);
        печь.setChanged();
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        this.ждёт = 0;
        McFriend.LOGGER.info("Боря: «Найди еды» — жарю {} × {} в {} {}", вход.getCount(), ЕдаМодов.id(new ItemStack(что)).getPath(),
            коптильня ? "коптильне" : "печке", this.станция.toShortString());
        this.шаг = Шаг.ЖДЁТ;
    }

    private void ждать(ServerLevel мир, BoryaEntity who) {
        if (!(мир.getBlockEntity(this.станция) instanceof AbstractFurnaceBlockEntity печь)) { this.шаг = Шаг.ВСЁ; return; }
        Vec3 с = Vec3.atCenterOf(this.станция);
        who.getLookControl().setLookAt(с.x, this.станция.getY() + 0.5, с.z);
        if (++this.ждёт % 10 != 0) return;
        ItemStack выход = печь.getItem(2);
        if (!выход.isEmpty() && who.bag() instanceof SimpleContainer мешок) {
            int было = выход.getCount();
            ItemStack о = мешок.addItem(выход.copy());
            печь.setItem(2, о);
            печь.setChanged();
            this.пожарил += было - о.getCount();
        }
        if (печь.getItem(0).isEmpty() && печь.getItem(2).isEmpty()) {
            McFriend.LOGGER.info("Боря: «Найди еды» — пожарил {}, готово на {} сытости", this.пожарил, готово(мир, who));
            this.шаг = Шаг.ВСЁ;
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        if (who.level() instanceof ServerLevel мир) this.сундук.закрыть(мир);
        if (this.шаг == Шаг.ЖДЁТ && who.level() instanceof ServerLevel мир) {
            // ушёл, не дождавшись: готовое потом заберёт «Поесть»/сам игрок, сюда не возвращаемся сразу
            this.печьНеДо = мир.getGameTime() + 2400L;
        }
        this.шаг = Шаг.ВСЁ;
        this.уСундука = false;
        // следующий шаг — сразу, а не через секунду: иначе «Поесть» успевает уйти в обход или понести сырое
        this.смотрелВ = Long.MIN_VALUE / 2;
        ПАУЗА.put(who.getUUID(), who.level().getGameTime() + 3L);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.шаг == Шаг.ВСЁ;
    }
}
