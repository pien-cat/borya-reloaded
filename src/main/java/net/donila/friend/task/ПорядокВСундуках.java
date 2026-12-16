package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЧьиЯщики;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;

/**
 * Узел Бори «Порядок в сундуках» (borya.мешок3, 10.12; переделан 12.12). Боря раскладывает вещи в своих сундуках
 * у дома по категориям склада — таблица категорий, подписи в рамках и порядок выбора сундука описаны в {@link Склад}.
 * Чужие сундуки (поставил другой игрок) не трогает. Носит только то, что сам достал из сундука, — своё из мешка
 * (кирку, еду) не выкладывает. Вынимает вещь, только если знает, куда её положить; не знает — вещь остаётся, где лежала,
 * а Боря спрашивает игрока (кнопки в чате) и запоминает ответ. В каждом сундуке, который открыл, сводит неполные
 * стопки и складывает по категориям. Прервали — то, что нёс, доносит или возвращает, откуда взял.
 * Подходящие сундуки полны и рядом нет пустого: есть 16 досок — сколачивает два сундука, несёт тебе и просит
 * поставить (сам не ставит); досок нет — просит сделать сундук. И то и другое не чаще раза в день.
 * Выключено (/mcfriend сортировка выкл) — сундуки не трогает, только возвращает то, что уже нёс.
 * Было до 12.12 и почему переделано: «вид → сундук, где его больше всего» по 8 грубым видам — дерево вместе
 * с листвой и саженцами, подписи не читал, лишние виды кидал куда угодно, прерванная разборка оставляла сотни
 * вещей игрока у Бори в мешке (а ходок строил из этих блоков столбы на складе, см. ДомНеКопать).
 */
public final class ПорядокВСундуках implements Task {
    public static final Identifier ГОТОВО = McFriend.id("sort_done");
    public static final Identifier МАЛО = McFriend.id("sort_need_chest");
    public static final Identifier СДЕЛАЛ = McFriend.id("sort_made_chest");
    /** как часто проверять, нужен ли порядок */
    static final long СМОТРЕТЬ = 1200L;
    /** после полной разборки — пауза */
    static final long ПОСЛЕ = 6000L;
    /** просить сундук не чаще */
    static final long ПРОСИТЬ = 24000L;
    static final int ХОДОК = 40;
    static final int ДОСОК = 8;
    /** два сундука — сразу двойной */
    static final int ДВА = 2 * ДОСОК;
    /** дальше — не несёт */
    static final double ДАЛЬ = 48.0;
    /** для тестов: проверять каждые 20 тиков и без пауз */
    public static volatile boolean СРАЗУ;

    /** категория вещи (см. таблицу в {@link Склад}) */
    public static Склад.Кат вид(ItemStack s) {
        return Склад.кат(s);
    }

    static boolean доска(ItemStack s) {
        return !s.isEmpty() && s.is(ItemTags.PLANKS);
    }

    /** что Боря достал из сундуков и несёт: образец (1 шт.) → сколько, откуда взял */
    private record Несу(ItemStack что, int[] сколько, BlockPos откуда) {}

    private enum Шаг { СУНДУК, ДОСКИ, НЕСЁТ, ВСЁ }

    private final ДоСундука сундук = new ДоСундука();
    /** сундук склада, к которому идём (ключ снимка); ходок идёт к ближней его половине */
    private BlockPos ключ;
    private final Посылка посылка = new Посылка();
    private final List<Несу> несу = new ArrayList<>();
    /** сундуки, у которых в этот заход ничего не вышло переложить — больше к ним не ходить */
    private final java.util.Set<BlockPos> зря = new java.util.HashSet<>();
    /** сундуки, куда в этот заход не дойти или не влезло то, что несу, — туда не нести */
    private final java.util.Set<BlockPos> неСюда = new java.util.HashSet<>();
    private Склад.Снимок склад;
    /** что за этот заход разложил по своим сундукам — для реплики «дерево к дереву, саженцы отдельно» */
    private final Map<Склад.Кат, Integer> разложил = new java.util.EnumMap<>(Склад.Кат.class);
    private Шаг шаг = Шаг.ВСЁ;
    private boolean нужнаЕщё;
    private boolean решено;
    private int ходок;
    private int переложил;
    private int шёлС;
    private long смотрелВ = Long.MIN_VALUE / 2;
    private long просилВ = Long.MIN_VALUE / 2;
    private long готовДо = Long.MIN_VALUE / 2;

    @Override
    public String name() {
        return "раскладывает вещи по сундукам";
    }

    @Override
    public int rank() {
        return 1;
    }

    // ---------- сундуки ----------

    /**
     * Сундуки дома: бета — сундуки внутри дома (многоугольник, от пола до потолка). Дом, заданный углами в окне настроек,
     * бывает одним этажом, а склад — в подвале, кухня — в бочках (живая игра 12.12 08:27: дом y 66..69, склад y 58..61 —
     * «на складе нет ни их сундука, ни пустого»). Поэтому свои — ещё сундуки и бочки вокруг дома: ±24 бл от середины,
     * на 12 ниже пола и на 8 выше потолка (список — на один тик: поставленный сундук виден сразу). Чужие (поставил другой игрок) — не свои, как и в бете.
     */
    static List<BlockPos> свои(ServerLevel мир, BoryaEntity who, HomeMemory.Дом дом) {
        if (дом == null) return List.of();
        long сейчас = мир.getGameTime();
        Object[] к = СВОИ.get(who.getUUID());
        if (к != null && (Long) к[0] == сейчас && к[1] == дом) {
            @SuppressWarnings("unchecked") List<BlockPos> было = (List<BlockPos>) к[2];
            return было;
        }
        List<BlockPos> все = new ArrayList<>();
        java.util.Set<Long> уже = new java.util.HashSet<>();
        for (BlockPos p : Роща.сундуки(мир, дом)) if (!ЧьиЯщики.чужой(мир, p, who) && Box.at(мир, p) != null && уже.add(p.asLong())) все.add(p);
        int cx = net.minecraft.util.Mth.floor(дом.x()), cz = net.minecraft.util.Mth.floor(дом.z());
        for (BlockPos q : BlockPos.betweenClosed(cx - 24, дом.низ() - 12, cz - 24, cx + 24, дом.верх() + 8, cz + 24)) {
            if (!мир.isLoaded(q)) continue;
            BlockState st = мир.getBlockState(q);
            boolean сундук = st.getBlock() instanceof ChestBlock;
            // бочки, c:chests/c:barrels, шкафы и ящики Storage Delight — тоже склад (13.12)
            if (!СовместимостьМодов.хранилище(st) || Box.trapped(мир, q)) continue;
            // у двойного — одна половина, как в бете (Роща.сундуки)
            if (сундук && st.hasProperty(ChestBlock.TYPE) && st.getValue(ChestBlock.TYPE) == net.minecraft.world.level.block.state.properties.ChestType.LEFT) continue;
            if (уже.contains(q.asLong()) || ЧьиЯщики.чужой(мир, q, who) || Box.at(мир, q) == null) continue;
            уже.add(q.asLong());
            все.add(q.immutable());
        }
        List<BlockPos> итог = List.copyOf(все);
        СВОИ.put(who.getUUID(), new Object[]{сейчас, дом, итог});
        return итог;
    }

    private static final Map<java.util.UUID, Object[]> СВОИ = new HashMap<>();

    private static int пустых(Container ящик) {
        int n = 0;
        for (int i = 0; i < ящик.getContainerSize(); i++) if (ящик.getItem(i).isEmpty()) n++;
        return n;
    }

    /** куда отнести то, что несу: выключено — туда, откуда взял */
    private Склад.Снимок.Куда куда(BoryaEntity who, Несу н) {
        if (!Склад.включено()) return new Склад.Снимок.Куда(н.откуда(), Склад.Снимок.Почему.НАШЁЛ);
        return this.склад.куда(who, н.что(), null);
    }

    /** что в сундуке лежит не там и знаю куда; заодно — что не знаю куда (для вопроса) и где места нет */
    private boolean лежитНеТам(BoryaEntity who, BlockPos p, Map<Склад.Кат, Object[]> вопрос) {
        Container я = Box.at(this.склад.мир, p);
        if (я == null || this.зря.contains(p)) return false;
        boolean есть = false;
        for (int i = 0; i < я.getContainerSize(); i++) {
            ItemStack s = я.getItem(i);
            if (s.isEmpty() || this.склад.годится(p, s)) continue;
            Склад.Снимок.Куда к = this.склад.куда(who, s, p);
            if (к.почему() == Склад.Снимок.Почему.НАШЁЛ) { есть = true; if (вопрос == null) return true; }
            else if (к.почему() == Склад.Снимок.Почему.ПОЛНО) this.нужнаЕщё = true;
            else if (к.почему() == Склад.Снимок.Почему.НЕ_ЗНАЮ && вопрос != null) вопрос.putIfAbsent(Склад.кат(s), new Object[]{s.copy(), p});
        }
        return есть;
    }

    private int несуВсего() {
        int n = 0;
        for (Несу н : this.несу) n += н.сколько()[0];
        return n;
    }

    // ---------- задача ----------

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return this.шаг != Шаг.ВСЁ;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт("borya", "мешок3")) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < (СРАЗУ ? 20L : СМОТРЕТЬ)) return this.решено;
        this.смотрелВ = сейчас;
        this.решено = false;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 32) return false;
        List<BlockPos> сундуки = свои(мир, who, дом);
        if (сундуки.isEmpty()) return false;
        this.склад = new Склад.Снимок(мир, сундуки, Склад.хозяин(who));
        this.нужнаЕщё = false;
        this.зря.clear();
        this.несу.removeIf(н -> н.сколько()[0] <= 0);
        // прервали посреди разборки — сперва донести то, что нёс (и выключенным — вернуть)
        if (this.несуВсего() > 0) { this.решено = true; return true; }
        if (!Склад.включено()) return false;
        if (!СРАЗУ && сейчас < this.готовДо) return false;
        Map<Склад.Кат, Object[]> вопрос = new java.util.EnumMap<>(Склад.Кат.class);
        boolean есть = false;
        for (BlockPos p : сундуки) if (this.лежитНеТам(who, p, вопрос)) есть = true;
        for (var е : вопрос.entrySet()) if (this.спросить(who, мир, (ItemStack) е.getValue()[0], (BlockPos) е.getValue()[1], сейчас)) break;
        if (есть) { this.решено = true; return true; }
        this.решено = this.нужнаЕщё && (СРАЗУ || сейчас - this.просилВ >= ПРОСИТЬ);
        return this.решено;
    }

    /** вещь лежит не там, а подходящего сундука нет — спросить игрока, если он рядом */
    private boolean спросить(BoryaEntity who, ServerLevel мир, ItemStack пример, BlockPos где, long сейчас) {
        Склад.Кат к = Склад.кат(пример);
        if (!Склад.можноСпросить(who, к, сейчас)) return false;
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.level() != мир || ты.distanceTo(who) > 24.0) return false;
        return Склад.спросить(who, ты, this.склад, к, пример, где);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.зря.clear();
        this.неСюда.clear();
        this.ходок = 0;
        this.переложил = 0;
        this.разложил.clear();
        this.решено = false;
        this.шаг = Шаг.СУНДУК;
        McFriend.LOGGER.info("Боря: порядок в сундуках — {}", this.складСтрокой());
        if (who.level() instanceof ServerLevel мир) this.дальше(мир, who);
    }

    private String складСтрокой() {
        if (this.склад == null) return "склада нет";
        StringBuilder sb = new StringBuilder("сундуков ").append(this.склад.сундуки.size()).append(", с подписью ").append(this.склад.подписи.size());
        Map<Склад.Кат, Integer> чьи = new java.util.EnumMap<>(Склад.Кат.class);
        for (Склад.Кат к : this.склад.главная.values()) чьи.merge(к, 1, Integer::sum);
        sb.append("; по содержимому ").append(чьи);
        if (this.несуВсего() > 0) sb.append("; несу ").append(this.несуВсего()).append(" шт.");
        if (!Склад.включено()) sb.append("; сортировка выключена — только верну, что нёс");
        return sb.toString();
    }

    /** выбрать следующий сундук: сперва отнести то, что несу; потом забрать лежащее не там */
    private void дальше(ServerLevel мир, BoryaEntity who) {
        if (++this.ходок > ХОДОК) { this.кончить(мир, who); return; }
        BlockPos цель = null;
        for (Несу н : this.несу) {
            if (н.сколько()[0] <= 0) continue;
            цель = this.цельДля(мир, who, н);
            if (цель != null) break;
        }
        if (цель == null && this.несуВсего() > 0) {
            // нести некуда и вернуть некуда — в любой свой с местом, лишь бы не таскать
            this.нужнаЕщё = true;
            цель = this.любойСМестом(мир, who);
        }
        if (цель == null && Склад.включено() && пустыхВМешке(who) > 0) {
            double даль = Double.MAX_VALUE;
            for (BlockPos p : this.склад.сундуки) {
                if (!this.лежитНеТам(who, p, null)) continue;
                double d = who.distanceToSqr(Vec3.atCenterOf(p));
                if (d < даль) { даль = d; цель = p; }
            }
        }
        if (цель == null) { this.кончить(мир, who); return; }
        this.шаг = Шаг.СУНДУК;
        this.идти(мир, who, цель);
    }

    /**
     * К двойному сундуку — к его ближней половине: ДоСундука (бета) считает «дошёл» только в 1,8 бл. по горизонтали
     * от той клетки, что дали. На складе «юрийной» (12.12, 04:11) ряды поперёк прохода: Боря стоял в проходе x27 и
     * две минуты «шёл» к дальней половине x29 (2 бл.), так и не открыв сундук.
     */
    private void идти(ServerLevel мир, BoryaEntity who, BlockPos p) {
        this.ключ = p;
        this.сундук.начать(who, Склад.ближняяПоловина(мир, p, who));
    }

    /** куда нести то, что несу: в её сундук; туда не дойти или полно — обратно, откуда взял; null — некуда */
    private BlockPos цельДля(ServerLevel мир, BoryaEntity who, Несу н) {
        BlockPos к = this.куда(who, н).сундук();
        if (к != null && !this.неСюда.contains(к)) return к;
        Container я = this.неСюда.contains(н.откуда()) ? null : Box.at(мир, н.откуда());
        return я != null && Склад.влезет(я, н.что()) ? н.откуда() : null;
    }

    private BlockPos любойСМестом(ServerLevel мир, BoryaEntity who) {
        BlockPos цель = null;
        double даль = Double.MAX_VALUE;
        for (BlockPos p : this.склад.сундуки) {
            Container я = Box.at(мир, p);
            Склад.Подпись под = this.склад.подпись(p);
            if (я == null || пустых(я) == 0 || this.неСюда.contains(p) || под != null && под.непонятная()) continue;
            double d = who.distanceToSqr(Vec3.atCenterOf(p));
            if (d < даль) { даль = d; цель = p; }
        }
        return цель;
    }

    private static int пустыхВМешке(BoryaEntity who) {
        return пустых(who.bag());
    }

    /** у открытого сундука: положить то, что несу сюда, забрать лежащее не там, свести стопки */
    private void уСундука(ServerLevel мир, BoryaEntity who, BlockPos p, Container ящик) {
        int былоПереложил = this.переложил, былоНесу = this.несуВсего();
        boolean несСюда = false;
        for (Несу н : this.несу) {
            if (н.сколько()[0] <= 0) continue;
            BlockPos цель = this.цельДля(мир, who, н);
            // сюда: это её сундук (или вернуть сюда, откуда взял); или нести вовсе некуда — в любой с местом
            boolean сюда = p.equals(цель) || цель == null && this.нужнаЕщё;
            if (!сюда) continue;
            несСюда = true;
            int положил = Box.move(who.bag(), ящик, s -> ItemStack.isSameItemSameComponents(s, н.что()), н.сколько()[0]);
            н.сколько()[0] -= положил;
            this.переложил += положил;
            if (положил > 0 && !p.equals(н.откуда())) {
                this.разложил.merge(Склад.кат(н.что()), положил, Integer::sum);
                Склад.положилБоря(мир, p, н.что().getItem());   // заберёт игрок — поправка
            }
        }
        if (несСюда && this.переложил == былоПереложил) this.неСюда.add(p);
        this.несу.removeIf(н -> н.сколько()[0] <= 0);
        this.склад.обновить(p);
        if (Склад.включено()) for (int i = 0; i < ящик.getContainerSize(); i++) {
            ItemStack s = ящик.getItem(i);
            if (s.isEmpty() || this.склад.годится(p, s) || this.склад.куда(who, s, p).почему() != Склад.Снимок.Почему.НАШЁЛ) continue;
            ItemStack образец = s.copyWithCount(1);
            int взял = Box.move(ящик, who.bag(), x -> x == s, s.getCount());
            if (взял == 0) break;
            Несу был = null;
            for (Несу н : this.несу) if (ItemStack.isSameItemSameComponents(н.что(), образец) && н.откуда().equals(p)) был = н;
            if (был == null) this.несу.add(new Несу(образец, new int[]{взял}, p)); else был.сколько()[0] += взял;
        }
        if (this.переложил == былоПереложил && this.несуВсего() == былоНесу) this.зря.add(p);
        if (Склад.включено()) уплотнить(ящик);
        this.склад.обновить(p);
    }

    /** свести неполные стопки и сложить по видам, ничего не теряя */
    static void уплотнить(Container ящик) {
        List<ItemStack> было = new ArrayList<>();
        int штук = 0;
        for (int i = 0; i < ящик.getContainerSize(); i++) {
            ItemStack s = ящик.getItem(i);
            if (s.isEmpty()) continue;
            штук += s.getCount();
            int осталось = s.getCount();
            for (ItemStack к : было) {
                if (осталось == 0) break;
                if (!ItemStack.isSameItemSameComponents(к, s)) continue;
                int место = Math.min(к.getMaxStackSize(), ящик.getMaxStackSize()) - к.getCount();
                int сколько = Math.min(место, осталось);
                if (сколько > 0) { к.grow(сколько); осталось -= сколько; }
            }
            if (осталось > 0) было.add(s.copyWithCount(осталось));
        }
        if (было.size() > ящик.getContainerSize()) return;
        int после = 0;
        for (ItemStack к : было) после += к.getCount();
        if (после != штук) { McFriend.LOGGER.warn("Боря: порядок — пересчёт не сошёлся ({} → {}), сундук не трогаю", штук, после); return; }
        было.sort(Comparator.comparingInt((ItemStack s) -> Склад.кат(s).ordinal()).thenComparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString()));
        for (int i = 0; i < ящик.getContainerSize(); i++) ящик.setItem(i, i < было.size() ? было.get(i) : ItemStack.EMPTY);
        ящик.setChanged();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.шаг == Шаг.ВСЁ || !(who.level() instanceof ServerLevel мир)) return;
        switch (this.шаг) {
            case СУНДУК -> {
                ДоСундука.Итог итог = this.сундук.тик(мир, who, ящик -> this.уСундука(мир, who, this.ключ, ящик));
                if (итог == ДоСундука.Итог.ИДЁТ) return;
                if (итог == ДоСундука.Итог.НЕ_ДОШЁЛ) {
                    McFriend.LOGGER.info("Боря: порядок — не дошёл до сундука {}", this.ключ.toShortString());
                    this.зря.add(this.ключ);
                    this.неСюда.add(this.ключ);
                }
                this.сундук.закрыть(мир);
                this.дальше(мир, who);
            }
            case ДОСКИ -> {
                ДоСундука.Итог итог = this.сундук.тик(мир, who, ящик -> {
                    int есть = Box.count(who.bag(), ПорядокВСундуках::доска);
                    int взял = Box.move(ящик, who.bag(), ПорядокВСундуках::доска, ДВА - есть);
                    if (есть + взял < ДВА && взял > 0) Box.move(who.bag(), ящик, ПорядокВСундуках::доска, взял);
                });
                if (итог == ДоСундука.Итог.ИДЁТ) return;
                this.сундук.закрыть(мир);
                if (Box.count(who.bag(), ПорядокВСундуках::доска) >= ДВА && this.нести(мир, who)) return;
                this.попросить(мир, who);
            }
            case НЕСЁТ -> this.несёт(мир, who);
            default -> {}
        }
    }

    /** разборка кончилась: если сундуков мало — сколотить или попросить */
    private void кончить(ServerLevel мир, BoryaEntity who) {
        this.сундук.закрыть(мир);
        McFriend.LOGGER.info("Боря: порядок в сундуках — переложил {}, в мешке осталось {}{}", this.переложил, this.несуВсего(), this.нужнаЕщё ? ", сундуков мало" : "");
        if (this.переложил > 0 && !this.нужнаЕщё && Склад.включено()) {
            List<Склад.Кат> что = new ArrayList<>(this.разложил.keySet());
            что.sort(Comparator.comparingInt((Склад.Кат к) -> -this.разложил.get(к)));
            List<String> куда = new ArrayList<>();
            for (Склад.Кат к : что.subList(0, Math.min(3, что.size()))) куда.add(к.куда);
            Player ты = Встречает.хозяин(who);
            if (куда.isEmpty() || !Склад.сказать(who, Склад.РАЗЛОЖИЛ, ты != null ? ты : this, Map.of("куда", String.join(", ", куда)))) СвоиРеплики.сказать(who, ГОТОВО, this);
        }
        this.готовДо = мир.getGameTime() + ПОСЛЕ;
        if (!this.нужнаЕщё || !Склад.включено()) { this.шаг = Шаг.ВСЁ; return; }
        if (!СРАЗУ && мир.getGameTime() - this.просилВ < ПРОСИТЬ) { this.шаг = Шаг.ВСЁ; return; }
        int вМешке = Box.count(who.bag(), ПорядокВСундуках::доска);
        if (вМешке >= ДВА) {
            if (this.нести(мир, who)) return;
            this.шаг = Шаг.ВСЁ; // тебя нет рядом — доски целы, отнесу потом
            return;
        }
        for (BlockPos p : this.склад.сундуки) {
            Container я = Box.at(мир, p);
            if (я != null && вМешке + Box.count(я, ПорядокВСундуках::доска) >= ДВА) {
                this.шаг = Шаг.ДОСКИ;
                this.идти(мир, who, p);
                return;
            }
        }
        this.попросить(мир, who);
    }

    private void попросить(ServerLevel мир, BoryaEntity who) {
        this.просилВ = мир.getGameTime();
        this.шаг = Шаг.ВСЁ;
        McFriend.LOGGER.info("Боря: порядок — сундуков мало, досок нет: прошу сделать сундук или дать {} досок", ДВА);
        СвоиРеплики.сказать(who, МАЛО, this);
    }

    /** Доски на два сундука есть — несу тебе. Тебя нет (другой мир, дальше ДАЛЬ) — false. */
    private boolean нести(ServerLevel мир, BoryaEntity who) {
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.level() != мир || ты.distanceTo(who) > ДАЛЬ) { McFriend.LOGGER.info("Боря: порядок — доски на сундуки есть, но тебя нет рядом"); return false; }
        McFriend.LOGGER.info("Боря: порядок — сколочу два сундука и отнесу тебе");
        this.шаг = Шаг.НЕСЁТ;
        this.шёлС = who.tickCount;
        this.посылка.сброс();
        return true;
    }

    private void несёт(ServerLevel мир, BoryaEntity who) {
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.level() != мир || ты.distanceTo(who) > ДАЛЬ * 2) { McFriend.LOGGER.info("Боря: порядок — ты ушла, сундуки не отдал"); this.шаг = Шаг.ВСЁ; return; }
        if (who.distanceTo(ты) > 3.0) {
            if (who.tickCount - this.шёлС > 1200) { McFriend.LOGGER.info("Боря: порядок — не дошёл до тебя с сундуками"); this.шаг = Шаг.ВСЁ; return; }
            this.посылка.кТебе(who, ты.blockPosition(), ты.position(), 2.0);
            return;
        }
        if (this.посылка.идёт(who)) who.stop();
        Container мешок = who.bag();
        if (Box.count(мешок, ПорядокВСундуках::доска) < ДВА) { this.шаг = Шаг.ВСЁ; return; }
        int снять = ДВА;
        for (int i = 0; i < мешок.getContainerSize() && снять > 0; i++) {
            ItemStack s = мешок.getItem(i);
            if (!доска(s)) continue;
            int n = Math.min(снять, s.getCount());
            s.shrink(n);
            снять -= n;
            мешок.setItem(i, s.isEmpty() ? ItemStack.EMPTY : s);
        }
        мешок.setChanged();
        Vec3 у = who.getEyePosition();
        Vec3 к = ты.getEyePosition().subtract(у);
        double д = Math.max(0.5, к.length());
        ItemEntity вещь = new ItemEntity(мир, у.x, у.y - 0.3, у.z, new ItemStack(net.minecraft.world.item.Items.CHEST, 2),
            к.x / д * 0.3, 0.25, к.z / д * 0.3);
        вещь.setDefaultPickUpDelay();
        вещь.setTarget(ты.getUUID());
        мир.addFreshEntity(вещь);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        Gaze.глазами(who, ты.getEyePosition());
        McFriend.LOGGER.info("Боря: порядок — сколотил два сундука из {} досок и отдал тебе", ДВА);
        СвоиРеплики.сказать(who, СДЕЛАЛ, ты);
        this.просилВ = мир.getGameTime();
        this.готовДо = мир.getGameTime() + ПОСЛЕ;
        this.шаг = Шаг.ВСЁ;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.шаг == Шаг.ВСЁ;
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            this.сундук.закрыть(мир);
            this.смотрелВ = мир.getGameTime();
        }
        this.сундук.стоп(who);
        if (this.посылка.идёт(who)) who.stop();
        if (this.несуВсего() > 0) McFriend.LOGGER.info("Боря: порядок прерван, в мешке осталось {} шт. из сундуков", this.несуВсего());
        this.шаг = Шаг.ВСЁ;
    }

    @Override
    public String doing() {
        return this.шаг == Шаг.НЕСЁТ ? "несёт тебе сундуки" : "раскладывает вещи по сундукам";
    }
}
