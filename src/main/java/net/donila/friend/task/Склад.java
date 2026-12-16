package net.donila.friend.task;

import net.donila.friend.port.ДанныеМира;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Talk;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.commands.Commands;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;

/**
 * Склад Бори (12.12): по каким правилам «Порядок в сундуках» решает, куда какую вещь класть.
 *
 * <h2>Категории (проверяются сверху вниз, первая подошедшая — категория вещи)</h2>
 * <pre>
 * | Категория        | Что туда идёт                                                                 | Чего там нет                    |
 * |------------------|-------------------------------------------------------------------------------|---------------------------------|
 * | инструменты      | всё, что изнашивается: инструменты, оружие, броня, удочка, ножницы, лук;      |                                 |
 * |                  | тег c:tools; посуда модов еды (нож, сковорода, кастрюля, пресс, ступка)       |                                 |
 * | с животных       | шерсть, кость, нитка, порох, перо, кожа, яйцо, слизь, жемчуг Края, стрелы…   |                                 |
 * | еда              | всё съедобное (ванильное и из модов: Croptopia, Farmer's Delight, Let's Do)   |                                 |
 * | руда             | руда, сырьё, слитки, самородки, уголь, алмаз, изумруд, лазурит, редстоун,     |                                 |
 * |                  | кварц, аметист, блоки из них; теги c:ores, c:ingots, c:nuggets, c:gems,       |                                 |
 * |                  | c:raw_materials                                                               |                                 |
 * | саженцы          | тег minecraft:saplings, фруктовые саженцы модов, пропагула                    |                                 |
 * | листва           | тег minecraft:leaves                                                          |                                 |
 * | сад              | семена (и c:seeds, семена культур модов), пшеница, тростник, бамбук, цветы,  | съедобное — это «еда»           |
 * |                  | костная мука, тыква, арбуз, сено, мох, кактус, водоросли, c:crops             |                                 |
 * | еда (модов)      | несъедобные ингредиенты модов еды (мука, соль, тесто, соки); блоком — только  |                                 |
 * |                  | вино, сок, торт, пирог, варенье                                               |                                 |
 * | дерево           | брёвна, древесина, стебли (и обтёсанные), доски, деревянные ступени, плиты,   | инструменты, саженцы, листва,   |
 * |                  | заборы, калитки, двери, люки, кнопки, плиты-нажимы, таблички, блоки бамбука,  | лодки, сундуки, верстаки        |
 * |                  | палки (теги minecraft:logs, planks, wooden_*, signs, hanging_signs)            |                                 |
 * | ступени и плиты  | не деревянные ступени, плиты, стены, заборы, панели, двери, люки, кнопки,     |                                 |
 * |                  | нажимные плиты, ковры                                                         |                                 |
 * | цельные блоки    | блок-предмет, чей блок — целый куб без начинки: камень, булыжник, земля,      | сундуки, печи (у них начинка),  |
 * |                  | песок, гравий, кирпичи, стекло, шерсть уже в «с животных»                     | верстаки и столы                |
 * | прочее           | всё остальное                                                                 |                                 |
 * </pre>
 *
 * <h2>Подпись сундука — рамка на сундуке (на любой половине двойного) или на столбе рядом</h2>
 * Рамка на столбе (не на сундуке) подписывает сундук рядом со столбом, по порядку:
 * 1) сбоку от столба, в том же ряду и лицом туда же, куда рамка — к югу/востоку, потом к северу/западу (склад2/склад3);
 * 2) по ту сторону столба, где рамка, вбок от неё — пара «сразу за столбом» (склад5 «юрийной», 12.12 00:42: сундуки
 *    вдоль прохода в стене x22/x28, столб — бревно в стене и выступ в проход x23/x27, рамки на южном боку выступа,
 *    по одной на ярус, — подпись пары к югу от столба);
 * 3) прямо за столбом, с другой стороны от рамки, лицом куда угодно (склад4: торцевой столб ряда — ближний двойной).
 * В рамке вещь без имени — значок: сундук для категории этой вещи, а сама вещь — первая в очереди (алмаз — «руда»,
 * булыжник — «цельные блоки», саженец ели — «саженцы»). Вещь, переименованная на наковальне, — надпись: «дерево»,
 * «руда», «еда» и т.п. (слова — {@link #ПО_ТЕКСТУ}); непонятная надпись — сундук игрока: Боря ничего туда не кладёт
 * и ничего оттуда не вынимает. Пустая рамка — не подпись.
 *
 * <h2>Куда класть вещь — по порядку</h2>
 * 1. Сундук, который игрок показал для этой категории (ответ на вопрос) — первым; «оставь, где лежит» — не трогает.
 * 2. Сундук с подписью-значком этой самой вещи. 3. Сундук с подписью или указанием этой категории (указание — из окна
 * «Сундуки» или ответа «только …»; оно сильнее рамки). 4. Сундук, куда игрок сам клал эту вещь (учёба, см. ниже).
 * 5. Подходящий сундук, где эта вещь уже лежит. 6. Сундук, куда игрок клал эту категорию. 7. Сундук без подписи, где
 * больше всего клеток этой категории («чей по содержимому»). Сундук с «не класть» для категории — не подходит.
 * Из подходящих — кто чаще клал, потом ближний к Боре, где есть место. Все подходящие полны — пустой сундук без подписи рядом с одним из
 * них: соседний в том же ряду (тот же ярус, лицом туда же, вплотную вбок или через столб), потом над или под ним. Так цельные блоки
 * (и любая категория) растут рядами, а не разбегаются по складу.
 * Подходящего сундука нет совсем — вещь лежит, где лежала, а Боря спрашивает игрока в чате (кнопки «покажу сундук»,
 * «в пустой сундук», «оставь, где лежит»), не чаще раза в 30 с, по одной категории раз в 10 мин. Ответ запоминается
 * для всей категории. Подходящие есть, но полны и соседей нет — «сундуков мало» (просит сундук, как раньше).
 *
 * <h2>Учится у игрока (по миру и по игроку, на сервере у каждого своё)</h2>
 * Игрок открыл сундук дома и закрыл: что прибавилось — «сюда кладёт» (вес — стопки, за каждый раз). Убыло то, что
 * недавно (10 мин) положил Боря, — поправка: эту вещь сюда не нести, категорию — тоже, если другой учёбы по ней нет;
 * куда игрок её переложит — выучится с запасом (+3). Смешанный сундук без подписи, где игрок ничего не положил, —
 * изредка (игроку раз в 10 мин, про сундук раз в день) вопрос кнопками «сюда класть X?»: да / нет / только X.
 * Для окна настроек: {@link #сундуки}, {@link #указать}, {@link #указание}, {@link #забытьСундук}.
 *
 * <h2>Выключатель</h2>
 * /mcfriend сортировка — состояние; вкл / выкл (на весь мир); забыть — забыть свои ответы и выученное. Хранится в мире
 * (mcfriend_sklad.dat). Разгрузку мешка выключатель не отменяет — она тоже по этим правилам (раздел «разгрузка»).
 * Выключено — Боря не перекладывает сундуки, не просит сундуков и не спрашивает; то, что уже нёс, возвращает, откуда взял.
 */
public final class Склад {
    private Склад() {}

    public enum Кат {
        БЛОКИ("цельные блоки", "цельные блоки", "блоки к блокам"), СТРОЙКА("ступени и плиты", "ступени и плиты", "ступени и плиты к своим"),
        ДЕРЕВО("дерево", "дерево", "дерево к дереву"), ЛИСТВА("листва", "листву", "листву отдельно"), САЖЕНЦЫ("саженцы", "саженцы", "саженцы отдельно"),
        САД("сад", "семена и цветы", "семена и цветы к саду"), ЕДА("еда", "еду", "еду к еде"), ЖИВОТНЫЕ("с животных", "добычу с животных", "шерсть и кости к своим"),
        РУДА("руда", "руду", "руду к руде"), ИНСТРУМЕНТЫ("инструменты", "инструменты", "инструменты к инструментам"), ПРОЧЕЕ("прочее", "всякую всячину", "мелочь в прочее");
        public final String имя;
        /** для реплик: «куда класть {вин}», «разложил: {куда}» */
        public final String вин, куда;
        Кат(String имя, String вин, String куда) { this.имя = имя; this.вин = вин; this.куда = куда; }
    }

    // ---------- категории ----------

    // моды еды — общий список в СовместимостьМодов (Delight-моды сервера 13.12)
    private static final Pattern ПОСУДА = Pattern.compile("knife|frying_pan|cooking_pot|food_press|mortar|rolling_pin|_pan$|_pot$");
    private static final Pattern ЕДА_БЛОКОМ = Pattern.compile("wine|juice|cake|pie|jam|cider|bottle");
    private static final Pattern СТРОЙКА = Pattern.compile("_(stairs|slab|wall|fence|fence_gate|pane|door|trapdoor|pressure_plate|button|carpet)$");
    private static final Set<String> РУДА = Set.of("coal", "charcoal", "diamond", "emerald", "lapis_lazuli", "redstone", "quartz", "amethyst_shard",
        "glowstone_dust", "flint", "iron_block", "gold_block", "copper_block", "diamond_block", "emerald_block", "coal_block", "redstone_block",
        "lapis_block", "netherite_block", "raw_iron_block", "raw_gold_block", "raw_copper_block", "ancient_debris", "amethyst_block", "quartz_block");
    private static final Set<String> САД = Set.of("wheat", "wheat_seeds", "beetroot_seeds", "melon_seeds", "pumpkin_seeds", "torchflower_seeds",
        "pitcher_pod", "sugar_cane", "bamboo", "bone_meal", "cactus", "pumpkin", "melon", "carved_pumpkin", "hay_block", "cocoa_beans", "nether_wart",
        "kelp", "vine", "lily_pad", "dandelion", "poppy", "blue_orchid", "allium", "azure_bluet", "oxeye_daisy", "cornflower", "lily_of_the_valley",
        "sunflower", "lilac", "rose_bush", "peony", "torchflower", "pitcher_plant", "wither_rose", "short_grass", "tall_grass", "fern", "large_fern",
        "moss_block", "moss_carpet", "pink_petals", "dead_bush", "seagrass", "sea_pickle", "spore_blossom", "glow_lichen", "big_dripleaf", "small_dripleaf");
    private static final Set<String> ЖИВОТНЫЕ = Set.of("bone", "string", "gunpowder", "ender_pearl", "slime_ball", "leather", "rabbit_hide",
        "rabbit_foot", "feather", "egg", "ink_sac", "glow_ink_sac", "phantom_membrane", "blaze_rod", "ghast_tear", "milk_bucket", "arrow",
        "turtle_scute", "armadillo_scute", "honeycomb", "nautilus_shell", "prismarine_shard", "prismarine_crystals", "spider_eye", "rotten_flesh");
    private static final List<String> ДЕРЕВО_ТЕГИ = List.of("logs", "planks", "wooden_stairs", "wooden_slabs", "wooden_fences", "fence_gates",
        "wooden_doors", "wooden_trapdoors", "wooden_buttons", "wooden_pressure_plates", "signs", "hanging_signs", "bamboo_blocks");
    private static final Map<String, TagKey<Item>> ТЕГИ = new java.util.concurrent.ConcurrentHashMap<>();

    static boolean тег(ItemStack s, String ns, String путь) {
        return s.is(ТЕГИ.computeIfAbsent(ns + ":" + путь, к -> TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ns, путь))));
    }

    public static Кат кат(ItemStack s) {
        if (s == null || s.isEmpty()) return Кат.ПРОЧЕЕ;
        Identifier ключ = BuiltInRegistries.ITEM.getKey(s.getItem());
        String ns = ключ.getNamespace(), id = ключ.getPath();
        boolean модЕды = СовместимостьМодов.модЕды(ns);
        if (s.isDamageableItem() || тег(s, "c", "tools") || модЕды && ПОСУДА.matcher(id).find() && s.get(DataComponents.FOOD) == null) return Кат.ИНСТРУМЕНТЫ;
        if (id.endsWith("_wool") || ЖИВОТНЫЕ.contains(id)) return Кат.ЖИВОТНЫЕ;
        if (s.get(DataComponents.FOOD) != null) return Кат.ЕДА;
        // мешки семян Crate Delight и Rustic Delight — к саду, ящики и мешки еды — к еде (это спрессованная еда, не хранилище)
        if (модЕды && s.getItem() instanceof BlockItem && id.endsWith("_seeds_bag")) return Кат.САД;
        if (модЕды && s.getItem() instanceof BlockItem && (id.endsWith("_crate") || id.endsWith("_bag") || id.endsWith("_basket"))
            && !id.contains("gunpowder") && !id.contains("leaf_litter")) return Кат.ЕДА;
        if (РУДА.contains(id) || id.endsWith("_ore") || id.startsWith("raw_") || id.endsWith("_ingot") || id.endsWith("_nugget") || id.endsWith("_scrap")
            || тег(s, "c", "ores") || тег(s, "c", "ingots") || тег(s, "c", "nuggets") || тег(s, "c", "raw_materials") || тег(s, "c", "gems")) return Кат.РУДА;
        if (s.is(ItemTags.SAPLINGS) || id.endsWith("_propagule") || ЕдаМодов.фруктовыйСаженец(s) != null) return Кат.САЖЕНЦЫ;
        if (тег(s, "minecraft", "leaves") || id.endsWith("_leaves")) return Кат.ЛИСТВА;
        if (САД.contains(id) || id.endsWith("_tulip") || id.endsWith("_seeds") || тег(s, "minecraft", "flowers") || тег(s, "c", "seeds")
            || тег(s, "c", "crops") || ЕдаМодов.росток(s) != null) return Кат.САД;
        if (модЕды && (!(s.getItem() instanceof BlockItem) || ЕДА_БЛОКОМ.matcher(id).find())) return Кат.ЕДА;
        if (СовместимостьМодов.едаПоТегу(s) && !(s.getItem() instanceof BlockItem)) return Кат.ЕДА;
        if (дерево(s, id)) return Кат.ДЕРЕВО;
        if (s.getItem() instanceof BlockItem bi) {
            if (СТРОЙКА.matcher(id).find()) return Кат.СТРОЙКА;
            if (цельный(bi.getBlock(), id)) return Кат.БЛОКИ;
        }
        return Кат.ПРОЧЕЕ;
    }

    private static boolean дерево(ItemStack s, String id) {
        if (id.equals("stick") || id.endsWith("_log") || id.endsWith("_wood") || id.endsWith("_stem") || id.endsWith("_hyphae") || id.endsWith("_planks")) return true;
        for (String т : ДЕРЕВО_ТЕГИ) if (тег(s, "minecraft", т)) return true;
        return false;
    }

    private static boolean цельный(Block б, String id) {
        if (б instanceof EntityBlock || id.contains("table") || id.contains("tnt")) return false;
        try {
            return б.defaultBlockState().isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** слова надписи на подписи → категория (по началу слова, без регистра) */
    static final Map<Кат, List<String>> ПО_ТЕКСТУ = new EnumMap<>(Кат.class);
    static {
        ПО_ТЕКСТУ.put(Кат.ДЕРЕВО, List.of("дерев", "доск", "бревн", "древес", "wood", "plank", "log"));
        ПО_ТЕКСТУ.put(Кат.ЛИСТВА, List.of("листв", "листь", "leaves"));
        ПО_ТЕКСТУ.put(Кат.САЖЕНЦЫ, List.of("саженц", "sapling"));
        ПО_ТЕКСТУ.put(Кат.БЛОКИ, List.of("блок", "камен", "камн", "стройм", "block", "stone"));
        ПО_ТЕКСТУ.put(Кат.СТРОЙКА, List.of("ступен", "плит", "лестн", "stair", "slab"));
        ПО_ТЕКСТУ.put(Кат.РУДА, List.of("руд", "слит", "ресурс", "ore", "ingot"));
        ПО_ТЕКСТУ.put(Кат.ИНСТРУМЕНТЫ, List.of("инструм", "оруж", "брон", "снаряж", "tool", "weapon", "armor"));
        ПО_ТЕКСТУ.put(Кат.ЕДА, List.of("еда", "еды", "продукт", "кухн", "food"));
        ПО_ТЕКСТУ.put(Кат.САД, List.of("сад", "семен", "семя", "цвет", "огород", "seed", "flower"));
        ПО_ТЕКСТУ.put(Кат.ЖИВОТНЫЕ, List.of("живот", "моб", "дроп", "mob", "drop"));
        ПО_ТЕКСТУ.put(Кат.ПРОЧЕЕ, List.of("проч", "разн", "всяк", "misc", "other"));
    }

    static Кат поТексту(String текст) {
        String т = текст.toLowerCase(java.util.Locale.ROOT).replace('ё', 'е');
        for (String слово : т.split("[^\\p{L}]+")) {
            if (слово.isEmpty()) continue;
            for (var е : ПО_ТЕКСТУ.entrySet()) for (String н : е.getValue()) if (слово.startsWith(н.replace('ё', 'е'))) return е.getKey();
        }
        return null;
    }

    /** подпись сундука: значок (вещь в рамке) или надпись; кат == null и значок == null — непонятная надпись */
    public record Подпись(Кат кат, Item значок, String текст) {
        boolean непонятная() { return кат == null && значок == null; }
        public String toString() { return значок != null ? "значок " + BuiltInRegistries.ITEM.getKey(значок).getPath() : кат != null ? "надпись «" + текст + "» (" + кат.имя + ")" : "надпись «" + текст + "» (непонятно)"; }
    }

    static Подпись подписьИз(ItemStack вРамке) {
        if (вРамке == null || вРамке.isEmpty()) return null;
        Component имя = вРамке.get(DataComponents.CUSTOM_NAME);
        if (имя != null) {
            String т = имя.getString();
            return new Подпись(поТексту(т), null, т);
        }
        return new Подпись(кат(вРамке), вРамке.getItem(), "");
    }

    // ---------- сундуки: половинки, соседи ----------

    static List<BlockPos> половинки(ServerLevel мир, BlockPos p) {
        BlockState s = мир.getBlockState(p);
        if (!(s.getBlock() instanceof ChestBlock) || !s.hasProperty(ChestBlock.TYPE) || s.getValue(ChestBlock.TYPE) == ChestType.SINGLE) return List.of(p);
        return List.of(p, p.relative(ChestBlock.getConnectedDirection(s)));
    }

    /** половина двойного сундука, ближняя к Боре: к ней и идти — «дошёл» бета считает от данной клетки (1,8 бл.) */
    public static BlockPos ближняяПоловина(ServerLevel мир, BlockPos p, BoryaEntity who) {
        BlockPos лучше = p;
        double даль = Double.MAX_VALUE;
        for (BlockPos h : половинки(мир, p)) {
            double d = who.distanceToSqr(Vec3.atCenterOf(h));
            if (d < даль) { даль = d; лучше = h; }
        }
        return лучше;
    }

    private static Direction лицом(ServerLevel мир, BlockPos p) {
        BlockState s = мир.getBlockState(p);
        return s.hasProperty(ChestBlock.FACING) ? s.getValue(ChestBlock.FACING) : Direction.NORTH;
    }

    /** соседи сундука из списка: сначала вплотную в том же ряду (ярус и лицо те же), потом над и под ним */
    static List<BlockPos> соседи(ServerLevel мир, BlockPos c, Map<BlockPos, BlockPos> чей) {
        Direction л = лицом(мир, c);
        boolean вдольZ = л.getStepX() != 0;
        List<BlockPos> ряд = new ArrayList<>(), ярус = new ArrayList<>();
        for (BlockPos h : половинки(мир, c)) {
            for (int d = -1; d <= 1; d += 2) {
                BlockPos q = чей.get(вдольZ ? h.offset(0, 0, d) : h.offset(d, 0, 0));
                // между парами столб (склад «юрийной»): сосед — через один не-сундук
                if (q == null) q = чей.get(вдольZ ? h.offset(0, 0, 2 * d) : h.offset(2 * d, 0, 0));
                if (q != null && !q.equals(c) && лицом(мир, q) == л && !ряд.contains(q)) ряд.add(q);
                q = чей.get(h.offset(0, d, 0));
                if (q != null && !q.equals(c) && !ярус.contains(q)) ярус.add(q);
            }
        }
        ряд.addAll(ярус);
        return ряд;
    }

    /**
     * Рамка висит не на сундуке, а на столбе между сундуками (склад «юрийной» с 12.12): подпись — для сундука сразу
     * за столбом в том же ряду, лицом туда же, куда рамка: сперва к югу/востоку (+z/+x), потом к северу/западу;
     * нет — сундук вбок от самой рамки, по её сторону столба (склад5: рамка на боку выступа, пара у стены за выступом);
     * нет и такого — сундук прямо за столбом (с другой стороны от рамки), как в склад4: торцевой столб у прохода.
     */
    static BlockPos заСтолбом(ServerLevel мир, BlockPos столб, Direction лицо, Map<BlockPos, BlockPos> чей) {
        if (чей.containsKey(столб) || лицо.getAxis() == Direction.Axis.Y) return null;
        boolean вдольZ = лицо.getStepX() != 0;
        for (int d = 1; d >= -1; d -= 2) {
            BlockPos q = чей.get(вдольZ ? столб.offset(0, 0, d) : столб.offset(d, 0, 0));
            if (q != null && лицом(мир, q) == лицо) return q;
        }
        BlockPos уРамки = столб.relative(лицо);
        if (!чей.containsKey(уРамки)) for (Direction вбок : new Direction[]{лицо.getClockWise(), лицо.getCounterClockWise()}) {
            BlockPos q = чей.get(уРамки.relative(вбок));
            if (q != null) return q;
        }
        return чей.get(столб.relative(лицо.getOpposite()));
    }

    // ---------- снимок склада ----------

    /** Склад Бори на один заход: сундуки, подписи, чей сундук по содержимому, что где лежит. */
    public static final class Снимок {
        final ServerLevel мир;
        final List<BlockPos> сундуки;
        final Map<BlockPos, BlockPos> чей = new HashMap<>();
        final Map<BlockPos, Подпись> подписи = new HashMap<>();
        final Map<BlockPos, Кат> главная = new HashMap<>();
        final Map<BlockPos, Set<Item>> вещи = new HashMap<>();
        final Map<BlockPos, Integer> пустых = new HashMap<>();
        private final Map<Кат, List<BlockPos>> подходят = new EnumMap<>(Кат.class);
        /** чей склад (хозяин Бори): его ответы и то, чему Боря у него научился */
        final UUID хозяин;
        final Учёба учёба;

        Снимок(ServerLevel мир, List<BlockPos> сундуки) {
            this(мир, сундуки, null);
        }

        Снимок(ServerLevel мир, List<BlockPos> сундуки, UUID хозяин) {
            this.мир = мир;
            this.хозяин = хозяин == null ? ОБЩИЙ : хозяин;
            Память пм = память;
            this.учёба = пм == null ? null : пм.игроки.get(this.хозяин);
            this.сундуки = List.copyOf(сундуки);
            for (BlockPos p : сундуки) for (BlockPos h : половинки(мир, p)) чей.put(h, p);
            if (!сундуки.isEmpty()) {
                int x0 = Integer.MAX_VALUE, y0 = x0, z0 = x0, x1 = Integer.MIN_VALUE, y1 = x1, z1 = x1;
                for (BlockPos h : чей.keySet()) {
                    x0 = Math.min(x0, h.getX()); y0 = Math.min(y0, h.getY()); z0 = Math.min(z0, h.getZ());
                    x1 = Math.max(x1, h.getX()); y1 = Math.max(y1, h.getY()); z1 = Math.max(z1, h.getZ());
                }
                AABB рамка = new AABB(x0 - 1, y0 - 1, z0 - 1, x1 + 2, y1 + 2, z1 + 2);
                List<ItemFrame> рамки = мир.getEntitiesOfClass(ItemFrame.class, рамка, e -> e.isAlive());
                // сперва рамки на самих сундуках, потом — на столбах рядом (они не перебивают)
                for (int проход = 0; проход < 2; проход++) for (ItemFrame р : рамки) {
                    Подпись под = подписьИз(р.getItem());
                    if (под == null) continue;
                    Direction л = р.getDirection();
                    BlockPos к = р.blockPosition().relative(л.getOpposite());
                    BlockPos сундук = проход == 0 ? чей.get(к) : заСтолбом(мир, к, л, чей);
                    if (сундук != null) подписи.putIfAbsent(сундук, под);
                }
            }
            // указание игрока (окно «Сундуки», ответ «только …») — как подпись и сильнее рамки
            if (учёба != null) for (BlockPos p : сундуки) {
                Кат к = учёба.указание(p);
                if (к != null) подписи.put(p, new Подпись(к, null, "указано: " + к.имя));
            }
            for (BlockPos p : сундуки) this.обновить(p);
        }

        /** содержимое сундука поменялось — пересчитать */
        void обновить(BlockPos p) {
            Container я = Box.at(мир, p);
            Map<Кат, Integer> клеток = new EnumMap<>(Кат.class);
            Set<Item> есть = new HashSet<>();
            int пусто = 0;
            if (я != null) for (int i = 0; i < я.getContainerSize(); i++) {
                ItemStack s = я.getItem(i);
                if (s.isEmpty()) { пусто++; continue; }
                клеток.merge(кат(s), 1, Integer::sum);
                есть.add(s.getItem());
            }
            Кат г = null;
            for (var е : клеток.entrySet()) if (г == null || е.getValue() > клеток.get(г)) г = е.getKey();
            if (г == null) главная.remove(p); else главная.put(p, г);
            вещи.put(p, есть);
            пустых.put(p, пусто);
            подходят.clear();
        }

        public Подпись подпись(BlockPos p) { return подписи.get(p); }
        public Кат главная(BlockPos p) { return главная.get(p); }

        /** лежит ли вещь в этом сундуке правильно (выносить не надо) */
        boolean годится(BlockPos p, ItemStack s) {
            Кат к = кат(s);
            Long м = запомнено(хозяин, к);
            if (м != null && (м == ОСТАВИТЬ || м == p.asLong())) return true;
            if (вес(p, s.getItem()) > 0) return true;   // игрок сам клал сюда эту вещь
            Подпись под = подписи.get(p);
            if (под != null) return под.непонятная() || под.значок == s.getItem() || под.кат == к;
            if (нет(p, к)) return false;
            return главная.get(p) == к || весКат(p, к) > 0;
        }

        /** сколько раз (в стопках) игрок клал сюда эту вещь */
        int вес(BlockPos p, Item вещь) { return учёба == null ? 0 : учёба.вес(p, id(вещь)); }
        int весКат(BlockPos p, Кат к) { return учёба == null ? 0 : учёба.весКат(p, к); }
        boolean нет(BlockPos p, Кат к) { return учёба != null && учёба.нет(p, к); }

        /** сундуки, куда можно класть эту категорию (без учёта места) */
        List<BlockPos> подходят(Кат к) {
            return подходят.computeIfAbsent(к, кк -> {
                List<BlockPos> все = new ArrayList<>();
                Long м = запомнено(хозяин, кк);
                if (м != null && м != ОСТАВИТЬ) {
                    BlockPos п = BlockPos.of(м);
                    if (чей.containsKey(п)) все.add(чей.get(п));
                }
                for (BlockPos p : сундуки) {
                    if (все.contains(p) || нет(p, кк)) continue;
                    Подпись под = подписи.get(p);
                    if (под != null ? под.кат == кк : главная.get(p) == кк || весКат(p, кк) > 0) все.add(p);
                }
                return все;
            });
        }

        /**
         * Порядок среди подходящих (меньше — раньше): 0 показанный игроком (ответ), 1 значок этой вещи в рамке,
         * 2 подпись или указание категории, 3 игрок сам клал сюда эту вещь, 4 такая вещь уже лежит,
         * 5 игрок клал сюда эту категорию, 6 догадка по содержимому. Равные — кто чаще клал, потом ближе.
         */
        private int ранг(BlockPos p, ItemStack s) {
            Кат к = кат(s);
            Long м = запомнено(хозяин, к);
            if (м != null && м == p.asLong()) return 0;
            Подпись под = подписи.get(p);
            if (под != null && под.значок == s.getItem()) return 1;
            if (под != null && под.кат == к) return 2;
            if (вес(p, s.getItem()) > 0) return 3;
            if (вещи.getOrDefault(p, Set.of()).contains(s.getItem())) return 4;
            return весКат(p, к) > 0 ? 5 : 6;
        }

        public enum Почему { НАШЁЛ, ОСТАВИТЬ, ПОЛНО, НЕ_ЗНАЮ }
        public record Куда(BlockPos сундук, Почему почему) {}

        /** Куда отнести вещь (кроме сундука «кроме» — оттуда её и берут). */
        Куда куда(BoryaEntity who, ItemStack s, BlockPos кроме) {
            Кат к = кат(s);
            Long м = запомнено(хозяин, к);
            if (м != null && м == ОСТАВИТЬ) return new Куда(null, Почему.ОСТАВИТЬ);
            List<BlockPos> подходят = new ArrayList<>(this.подходят(к));
            // куда игрок сам клал эту вещь — если подпись сундука не про другое
            for (BlockPos p : сундуки) {
                if (подходят.contains(p) || вес(p, s.getItem()) <= 0) continue;
                Подпись под = подписи.get(p);
                if (под == null || под.кат == к) подходят.add(p);
            }
            if (подходят.isEmpty()) return new Куда(null, Почему.НЕ_ЗНАЮ);
            Vec3 я = who == null ? null : who.position();
            подходят.sort(Comparator.<BlockPos>comparingInt(p -> ранг(p, s)).thenComparingInt(p -> -вес(p, s.getItem()) - весКат(p, к))
                .thenComparingDouble(p -> я == null ? 0 : я.distanceToSqr(Vec3.atCenterOf(p))).thenComparingLong(BlockPos::asLong));
            for (BlockPos p : подходят) {
                if (p.equals(кроме)) continue;
                Container ящик = Box.at(мир, p);
                if (ящик != null && влезет(ящик, s)) return new Куда(p, Почему.НАШЁЛ);
            }
            // все подходящие полны — пустой сундук без подписи рядом с ними, сначала в том же ряду
            for (BlockPos p : подходят) {
                for (BlockPos n : соседи(мир, p, чей)) {
                    if (n.equals(кроме) || подписи.containsKey(n) || пустых.getOrDefault(n, 0) == 0 || главная.containsKey(n) || занятПамятью(n)) continue;
                    return new Куда(n, Почему.НАШЁЛ);
                }
            }
            return new Куда(null, Почему.ПОЛНО);
        }

        /** соседние категории: своя полна и пустых нет — сюда (еда к саду, сланец к ступеням и т.п.) */
        static final Map<Кат, Set<Кат>> СОСЕДИ = Map.ofEntries(
            Map.entry(Кат.ЕДА, Set.of(Кат.САД, Кат.ЖИВОТНЫЕ)), Map.entry(Кат.САД, Set.of(Кат.ЕДА, Кат.САЖЕНЦЫ)),
            Map.entry(Кат.САЖЕНЦЫ, Set.of(Кат.САД, Кат.ЛИСТВА)), Map.entry(Кат.ЛИСТВА, Set.of(Кат.САЖЕНЦЫ, Кат.ДЕРЕВО)),
            Map.entry(Кат.ДЕРЕВО, Set.of(Кат.СТРОЙКА, Кат.ЛИСТВА)), Map.entry(Кат.СТРОЙКА, Set.of(Кат.БЛОКИ, Кат.ДЕРЕВО)),
            Map.entry(Кат.БЛОКИ, Set.of(Кат.СТРОЙКА)), Map.entry(Кат.РУДА, Set.of(Кат.ПРОЧЕЕ)), Map.entry(Кат.ИНСТРУМЕНТЫ, Set.of(Кат.ПРОЧЕЕ)),
            Map.entry(Кат.ЖИВОТНЫЕ, Set.of(Кат.ЕДА, Кат.ПРОЧЕЕ)), Map.entry(Кат.ПРОЧЕЕ, Set.of(Кат.ЖИВОТНЫЕ, Кат.РУДА, Кат.ИНСТРУМЕНТЫ)));

        /** сундук соседней категории со свободным местом (по подписи, указанию или содержимому), ближний к Боре */
        BlockPos соседний(BoryaEntity who, ItemStack s, Map<BlockPos, Кат> новые) {
            Кат к = кат(s);
            Set<Кат> рядом = СОСЕДИ.getOrDefault(к, Set.of());
            BlockPos лучше = null;
            double даль = Double.MAX_VALUE;
            for (BlockPos p : сундуки) {
                Подпись под = подписи.get(p);
                if (под != null && под.непонятная()) continue;
                Кат чья = новые.containsKey(p) ? новые.get(p) : под != null ? под.кат : главная.get(p);
                if (чья == null || !рядом.contains(чья) || нет(p, к)) continue;
                Container я = Box.at(мир, p);
                if (я == null || !влезет(я, s)) continue;
                double d = who.distanceToSqr(Vec3.atCenterOf(p));
                if (d < даль) { даль = d; лучше = p; }
            }
            if (лучше != null) McFriend.LOGGER.info("Боря: разгрузка — {} в сундук соседней категории {}", s.getHoverName().getString(), лучше.toShortString());
            return лучше;
        }

        /** пустой сундук без подписи, ближний к точке — для ответа «в пустой сундук» */
        BlockPos пустойРядом(BlockPos у) {
            return пустойРядом(у, Set.of());
        }

        BlockPos пустойРядом(BlockPos у, Set<BlockPos> кроме) {
            BlockPos лучше = null;
            double даль = Double.MAX_VALUE;
            for (BlockPos p : сундуки) {
                if (кроме.contains(p) || подписи.containsKey(p) || главная.containsKey(p) || пустых.getOrDefault(p, 0) == 0 || занятПамятью(p)) continue;
                double d = p.distSqr(у);
                if (d < даль) { даль = d; лучше = p; }
            }
            return лучше;
        }

        private boolean занятПамятью(BlockPos p) {
            Память п = память;
            if (п == null) return false;
            if (п.куда.containsValue(p.asLong())) return true;
            if (учёба == null) return false;
            return учёба.куда.containsValue(p.asLong()) || учёба.указание(p) != null || !учёба.вещи.getOrDefault(p.asLong(), Map.of()).isEmpty();
        }
    }

    /** влезет ли хоть одна штука такой стопки */
    static boolean влезет(Container ящик, ItemStack s) {
        for (int i = 0; i < ящик.getContainerSize(); i++) {
            ItemStack там = ящик.getItem(i);
            if (там.isEmpty()) return true;
            if (ItemStack.isSameItemSameComponents(там, s) && там.getCount() < Math.min(там.getMaxStackSize(), ящик.getMaxStackSize())) return true;
        }
        return false;
    }

    // ---------- память и выключатель ----------

    static final long ОСТАВИТЬ = Long.MIN_VALUE;
    static volatile Память память;

    public static boolean включено() {
        Память п = память;
        return п == null || !п.выкл;
    }

    /** Боря без хозяина и старые (до 12.12) ответы — общие для мира */
    public static final UUID ОБЩИЙ = new UUID(0L, 0L);

    /** чей склад: хозяин Бори (или ОБЩИЙ) */
    public static UUID хозяин(BoryaEntity who) {
        UUID х = net.donila.friend.entity.Хозяева.хозяин(who);
        return х == null ? ОБЩИЙ : х;
    }

    /** что игрок ответил про категорию: позиция сундука, ОСТАВИТЬ или null (своё — сперва, потом общее старое) */
    static Long запомнено(UUID кто, Кат к) {
        Память п = память;
        if (п == null) return null;
        Учёба у = п.игроки.get(кто == null ? ОБЩИЙ : кто);
        Long м = у == null ? null : у.куда.get(к.name());
        return м != null ? м : п.куда.get(к.name());
    }

    static Long запомнено(Кат к) {
        return запомнено(ОБЩИЙ, к);
    }

    static void запомнить(UUID кто, Кат к, long что, String как) {
        Учёба у = учёба(кто, true);
        if (у == null) return;
        у.куда.put(к.name(), что);
        память.setDirty();
        McFriend.LOGGER.info("Боря: склад — {}: {} ({})", к.имя, что == ОСТАВИТЬ ? "оставлять, где лежит" : "сундук " + BlockPos.of(что).toShortString(), как);
    }

    static Учёба учёба(UUID кто, boolean создать) {
        Память п = память;
        if (п == null) return null;
        UUID к = кто == null ? ОБЩИЙ : кто;
        return создать ? п.игроки.computeIfAbsent(к, x -> new Учёба()) : п.игроки.get(к);
    }

    /**
     * Чему Боря научился у одного игрока (по миру): какие вещи и категории игрок сам клал в какие сундуки (вес — в стопках,
     * за каждый раз), какие категории в сундук класть не надо (поправки и ответ «нет»), какие сундуки игрок указал
     * под категорию (окно «Сундуки», ответ «только …»), и ответы на вопросы «куда класть». Ключ сундука — каждая
     * его половина (BlockPos.asLong), чтобы находить с любой стороны.
     */
    public static final class Учёба {
        final Map<String, Long> куда = new HashMap<>();
        final Map<Long, String> указ = new HashMap<>();
        final Map<Long, Map<String, Integer>> вещи = new HashMap<>();
        final Map<Long, Map<String, Integer>> кат = new HashMap<>();
        final Map<Long, Set<String>> нет = new HashMap<>();

        int вес(BlockPos p, String вещь) { return вещи.getOrDefault(p.asLong(), Map.of()).getOrDefault(вещь, 0); }
        int весКат(BlockPos p, Кат к) { return кат.getOrDefault(p.asLong(), Map.of()).getOrDefault(к.name(), 0); }
        boolean нет(BlockPos p, Кат к) { return нет.getOrDefault(p.asLong(), Set.of()).contains(к.name()); }
        Кат указание(BlockPos p) {
            String к = указ.get(p.asLong());
            try { return к == null ? null : Кат.valueOf(к); } catch (IllegalArgumentException e) { return null; }
        }

        CompoundTag вТег() {
            CompoundTag т = new CompoundTag();
            CompoundTag к = new CompoundTag();
            for (var е : куда.entrySet()) к.putLong(е.getKey(), е.getValue());
            т.put("куда", к);
            CompoundTag у = new CompoundTag();
            for (var е : указ.entrySet()) у.putString(String.valueOf(е.getKey()), е.getValue());
            т.put("указ", у);
            т.put("вещи", числа(вещи));
            т.put("кат", числа(кат));
            CompoundTag н = new CompoundTag();
            for (var е : нет.entrySet()) if (!е.getValue().isEmpty()) н.putString(String.valueOf(е.getKey()), String.join(",", е.getValue()));
            т.put("нет", н);
            return т;
        }

        static Учёба изТега(CompoundTag т) {
            Учёба у = new Учёба();
            CompoundTag к = т.getCompoundOrEmpty("куда");
            for (String имя : к.keySet()) у.куда.put(имя, к.getLongOr(имя, 0L));
            CompoundTag ук = т.getCompoundOrEmpty("указ");
            for (String п : ук.keySet()) у.указ.put(Long.parseLong(п), ук.getStringOr(п, ""));
            изЧисел(т.getCompoundOrEmpty("вещи"), у.вещи);
            изЧисел(т.getCompoundOrEmpty("кат"), у.кат);
            CompoundTag н = т.getCompoundOrEmpty("нет");
            for (String п : н.keySet()) у.нет.put(Long.parseLong(п), new HashSet<>(List.of(н.getStringOr(п, "").split(","))));
            return у;
        }

        private static CompoundTag числа(Map<Long, Map<String, Integer>> м) {
            CompoundTag т = new CompoundTag();
            for (var е : м.entrySet()) {
                if (е.getValue().isEmpty()) continue;
                CompoundTag в = new CompoundTag();
                for (var е2 : е.getValue().entrySet()) в.putInt(е2.getKey(), е2.getValue());
                т.put(String.valueOf(е.getKey()), в);
            }
            return т;
        }

        private static void изЧисел(CompoundTag т, Map<Long, Map<String, Integer>> м) {
            for (String п : т.keySet()) {
                CompoundTag в = т.getCompoundOrEmpty(п);
                Map<String, Integer> вв = new HashMap<>();
                for (String и : в.keySet()) вв.put(и, в.getIntOr(и, 0));
                м.put(Long.parseLong(п), вв);
            }
        }
    }

    public static final class Память extends ДанныеМира {
        static final ДанныеМира.Фабрика<Память> ТИП = new ДанныеМира.Фабрика<>(Память::new, Память::загрузить, null);
        boolean выкл;
        /** старые (до 12.12) ответы — общие для мира; новые — в Учёба каждого игрока */
        final Map<String, Long> куда = new HashMap<>();
        final Map<UUID, Учёба> игроки = new HashMap<>();

        static Память загрузить(CompoundTag тег, HolderLookup.Provider реестры) {
            Память п = new Память();
            п.выкл = тег.getBooleanOr("выкл", false);
            CompoundTag к = тег.getCompoundOrEmpty("куда");
            for (String имя : к.keySet()) п.куда.put(имя, к.getLongOr(имя, 0L));
            CompoundTag и = тег.getCompoundOrEmpty("игроки");
            for (String id : и.keySet()) {
                try { п.игроки.put(UUID.fromString(id), Учёба.изТега(и.getCompoundOrEmpty(id))); }
                catch (RuntimeException e) { McFriend.LOGGER.warn("Боря: склад — запись игрока {} не прочиталась: {}", id, e.toString()); }
            }
            return п;
        }

        @Override
        public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
            тег.putBoolean("выкл", выкл);
            CompoundTag к = new CompoundTag();
            for (var е : куда.entrySet()) к.putLong(е.getKey(), е.getValue());
            тег.put("куда", к);
            CompoundTag и = new CompoundTag();
            for (var е : игроки.entrySet()) и.put(е.getKey().toString(), е.getValue().вТег());
            тег.put("игроки", и);
            return тег;
        }
    }

    // ---------- разгрузка: «кладёт лишнее в сундук» ----------
    //
    // Бета: задачи «кладёт лишнее в сундук» (Разгрузка) и «разгрузиться» (Разгрузиться) идут через КСундуку,
    // сундук берут из Лишнее.сундук() — ближайший в доме, где есть место, — и Лишнее.положить() сваливает туда всё
    // лишнее подряд. 12.12, 04:11, «юрийная»: 1115 шт. из шахты (редстоун, лазурит, глубинный булыжник, туф, руда,
    // книги, еда) легли в подписанный сундук склада с гнилой плотью. Теперь (миксины РазгрузкаПоСкладу,
    // РазгрузкаУСундука): каждая вещь — в сундук своей категории или подписи (как Снимок.куда); категории без
    // своего места — один пустой неподписанный сундук на категорию, и Боря говорит, что туда положил (подпиши,
    // если не так); ни места, ни пустого — вещь остаётся в мешке, в чужой сундук её не кладёт. У сундука кладётся
    // только то, что запланировано именно в него. Выключатель сортировки разгрузку не отменяет: это вещи Бори,
    // чужие сундуки он не перекладывает.

    static final class План {
        final Map<Item, BlockPos> куда = new HashMap<>();
        final Map<BlockPos, Кат> новые = new HashMap<>();
        final Map<BlockPos, BlockPos> чей;
        План(Map<BlockPos, BlockPos> чей) { this.чей = Map.copyOf(чей); }
    }

    private static final Map<UUID, План> планы = new java.util.concurrent.ConcurrentHashMap<>();
    /** у какого сундука Боря сейчас разгружается (КСундуку.тик, серверный поток) */
    private static BoryaEntity разгружает;
    private static BlockPos разгружаетУ;
    private static final Map<UUID, Set<Кат>> вНовые = new HashMap<>();
    private static final Map<UUID, Long> некудаСказалВ = new HashMap<>();
    static final Identifier В_НОВЫЙ = McFriend.id("sort_unload_new");
    static final Identifier НЕКУДА = McFriend.id("sort_unload_full");

    /** куда разгрузить лишнее (вместо Лишнее.сундук): ближний сундук из плана; null — некуда */
    public static BlockPos сундукДляЛишнего(BoryaEntity who, ServerLevel мир, double даль) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > даль + 24.0) return null;
        List<ItemStack> лишнее = Лишнее.лишнее(who);
        if (лишнее.isEmpty()) return null;
        Снимок сн = new Снимок(мир, ПорядокВСундуках.свои(мир, who, дом), хозяин(who));
        План план = new План(сн.чей);
        Map<Кат, BlockPos> подКат = new EnumMap<>(Кат.class);
        Set<BlockPos> занято = new HashSet<>();
        List<String> некуда = new ArrayList<>();
        for (ItemStack s : лишнее) {
            Item вещь = s.getItem();
            if (план.куда.containsKey(вещь)) continue;
            Кат к = кат(s);
            BlockPos p = null;
            Снимок.Куда к1 = сн.куда(who, s, null);
            if (к1.почему() == Снимок.Почему.НАШЁЛ) p = к1.сундук();
            else if (к1.почему() == Снимок.Почему.ОСТАВИТЬ) {
                // «оставь, где лежит» — про вещи в сундуках; свою добычу — туда, где эта категория уже лежит
                for (BlockPos q : сн.подходят(к)) { Container я = Box.at(мир, q); if (я != null && влезет(я, s)) { p = q; break; } }
            }
            if (p != null && план.новые.containsKey(p) && план.новые.get(p) != к) p = null;   // пустой уже взят под другую категорию
            if (p == null) {
                p = подКат.get(к);
                if (p == null) {
                    p = сн.пустойРядом(who.blockPosition(), занято);
                    if (p != null) { подКат.put(к, p); план.новые.put(p, к); }
                }
            }
            if (p == null) p = сн.соседний(who, s, план.новые);
            if (p == null) { некуда.add(s.getHoverName().getString()); continue; }
            if (сн.главная(p) == null) занято.add(p);
            план.куда.put(вещь, p);
        }
        планы.put(who.getUUID(), план);
        BlockPos лучше = null;
        double ближе = даль * даль;
        for (BlockPos p : new HashSet<>(план.куда.values())) {
            double d = who.distanceToSqr(Vec3.atCenterOf(p));
            if (d <= ближе) { ближе = d; лучше = p; }
        }
        if (!некуда.isEmpty()) {
            long сейчас = мир.getGameTime();
            Long был = некудаСказалВ.get(who.getUUID());
            if (был == null || сейчас - был >= НЕ_СТРОЮ_РАЗ) {
                некудаСказалВ.put(who.getUUID(), сейчас);
                McFriend.LOGGER.info("Боря: разгрузка — некуда положить {}: из {} сундуков дома ни своего, ни пустого, ни соседней категории с местом", некуда, сн.сундуки.size());
                Player ты = Встречает.хозяин(who);
                if (ты != null && ты.distanceTo(who) <= 24.0) сказать(who, НЕКУДА, ты, Map.of("что", String.join(", ", некуда.subList(0, Math.min(3, некуда.size())))));
            }
        }
        if (лучше != null) {
            List<String> что = new ArrayList<>();
            for (var е : план.куда.entrySet()) if (е.getValue().equals(лучше)) что.add(BuiltInRegistries.ITEM.getKey(е.getKey()).getPath());
            McFriend.LOGGER.info("Боря: разгрузка — в сундук {}{}: {}", лучше.toShortString(), план.новые.containsKey(лучше) ? " (пустой, под «" + план.новые.get(лучше).имя + "»)" : "", что);
            return ближняяПоловина(мир, лучше, who);
        }
        return null;
    }

    /** КСундуку.тик: Боря у сундука (или идёт к нему) — до конца тика */
    public static void разгружаюУ(BoryaEntity who, BlockPos у) {
        разгружает = who;
        разгружаетУ = у;
    }

    /** конец КСундуку.тик: сказать, что положил в новые пустые сундуки */
    public static void разгрузилУ(BoryaEntity who) {
        разгружает = null;
        разгружаетУ = null;
        Set<Кат> новые = вНовые.remove(who.getUUID());
        if (новые == null || новые.isEmpty()) return;
        List<String> имена = new ArrayList<>();
        for (Кат к : новые) имена.add(к.вин);
        McFriend.LOGGER.info("Боря: разгрузка — в пустой сундук: {}", имена);
        Player ты = Встречает.хозяин(who);
        if (ты != null && ты.distanceTo(who) <= 24.0) сказать(who, В_НОВЫЙ, ты, Map.of("кат", String.join(", ", имена)));
    }

    /** Лишнее.вЯщик: не класть эту стопку сюда (идёт разгрузка, а по плану она в другой сундук или некуда) */
    public static boolean неКласть(ItemStack s) {
        BoryaEntity who = разгружает;
        if (who == null || s.isEmpty()) return false;
        План п = планы.get(who.getUUID());
        if (п == null) return true;
        BlockPos ключ = п.чей.get(разгружаетУ);
        BlockPos надо = п.куда.get(s.getItem());
        if (ключ == null || !ключ.equals(надо)) return true;
        Кат к = п.новые.get(ключ);
        if (к != null) вНовые.computeIfAbsent(who.getUUID(), x -> java.util.EnumSet.noneOf(Кат.class)).add(к);
        if (who.level() instanceof ServerLevel мир) положилБоря(мир, ключ, s.getItem());
        return false;
    }

    // ---------- реплики ----------

    public static final Identifier СПРОСИЛ = McFriend.id("sort_ask");
    static final Identifier ПОКАЖИ = McFriend.id("sort_ask_show");
    static final Identifier ЗАПОМНИЛ = McFriend.id("sort_learned");
    static final Identifier В_ПУСТОЙ_ЛАДНО = McFriend.id("sort_learned_empty");
    static final Identifier НЕ_ТРОГАЮ = McFriend.id("sort_leave");
    static final Identifier НЕ_НАШ = McFriend.id("sort_not_ours");
    static final Identifier ВЫКЛ = McFriend.id("sort_off");
    static final Identifier ВКЛ = McFriend.id("sort_on");
    static final Identifier НЕ_СТРОЮ = McFriend.id("sort_no_build");
    public static final Identifier РАЗЛОЖИЛ = McFriend.id("sort_done_where");
    /** «на складе не строю» — не чаще раза в игровой день */
    static final long НЕ_СТРОЮ_РАЗ = 24000L;

    /** сказать реплику из своих файлов, со словами вместо {ключей} */
    public static boolean сказать(BoryaEntity who, Identifier вид, Object чья, Map<String, String> слова) {
        СвоиРеплики.загрузить(вид);
        who.said().забыть(вид);
        return Remark.сказать(who, вид, чья, Set.of(), Set.of(), слова);
    }

    /** одна строка из файла реплик (без пометок [..]) со словами — для текста вопроса */
    static String строка(Identifier вид, Map<String, String> слова, String запасная) {
        List<String> строки = new ArrayList<>();
        try (var in = Склад.class.getClassLoader().getResourceAsStream("assets/mcfriend/lines/" + вид.getPath() + ".md")) {
            if (in != null) for (String с : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\n")) {
                var m = Pattern.compile("^\\s*\\d+\\.\\s+(.*)$").matcher(с);
                if (m.matches()) строки.add(m.group(1).replaceAll("\\[[^\\]]*\\]", "").trim());
            }
        } catch (java.io.IOException e) {
            McFriend.LOGGER.warn("Боря: реплики {} не прочитались: {}", вид, e.toString());
        }
        String т = строки.isEmpty() ? запасная : строки.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(строки.size()));
        for (var е : слова.entrySet()) т = т.replace("{" + е.getKey() + "}", е.getValue());
        return т;
    }

    /** Боря хотел класть блоки в доме — отмечает миксин ДомНеКопать (может быть не серверный поток) */
    static final Map<UUID, Long> хотелСтроить = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<UUID, Long> сказалНеСтрою = new HashMap<>();

    public static void хотелСтроитьДома(BoryaEntity who) {
        хотелСтроить.put(who.getUUID(), 0L);
    }

    private static void неСтрою(MinecraftServer сервер, long сейчас) {
        for (UUID id : List.copyOf(хотелСтроить.keySet())) {
            хотелСтроить.remove(id);
            Long был = сказалНеСтрою.get(id);
            if (был != null && сейчас - был < НЕ_СТРОЮ_РАЗ) continue;
            BoryaEntity who = найти(сервер, id);
            if (who == null) continue;
            Player ты = Встречает.хозяин(who);
            if (ты == null || ты.distanceTo(who) > 12.0 || who.bubble().говорит()) continue;
            if (сказать(who, НЕ_СТРОЮ, ты, Map.of())) сказалНеСтрою.put(id, сейчас);
        }
    }

    // ---------- вопросы игроку ----------

    static final String ПОКАЖУ = "покажу сундук";
    static final String В_ПУСТОЙ = "в пустой сундук";
    static final String ОСТАВЬ = "оставь, где лежит";
    /** между вопросами */
    static final int ПАУЗА = 600;
    /** одну категорию — не чаще */
    static final int ПОВТОР = 12000;
    /** ждать, пока игрок откроет сундук */
    static final int ПОКАЗ = 1200;

    /** вопрос Бори: «куда класть {кат}» (сундук == null) или «сюда класть {кат}?» про смешанный сундук */
    record Вопрос(UUID боря, UUID кому, Кат кат, BlockPos пустой, BlockPos где, Talk.Line строка, BlockPos сундук) {}
    record Показ(UUID боря, Кат кат, long до) {}

    static final Map<UUID, Вопрос> вопросы = new HashMap<>();
    static final Map<UUID, Показ> показы = new HashMap<>();
    static final Map<String, Long> спрашивалВ = new HashMap<>();
    static long последнийВ = Long.MIN_VALUE / 2;

    /** для тестов: задать вопрос без пауз */
    public static volatile boolean СРАЗУ;

    /** Можно ли сейчас спросить про категорию (паузы прошли, другого вопроса нет). */
    static boolean можноСпросить(BoryaEntity who, Кат к, long сейчас) {
        if (вопросы.containsKey(who.getUUID()) || показы.values().stream().anyMatch(п -> п.боря().equals(who.getUUID()))) return false;
        if (СРАЗУ) return true;
        if (сейчас - последнийВ < ПАУЗА) return false;
        Long был = спрашивалВ.get(who.getUUID() + ":" + к.name());
        return был == null || сейчас - был >= ПОВТОР;
    }

    /** Спросить игрока, куда класть категорию; пример — вещь, которая лежит не там. */
    static boolean спросить(BoryaEntity who, Player ты, Снимок склад, Кат к, ItemStack пример, BlockPos где) {
        if (!(ты instanceof ServerPlayer игрок) || !(who.level() instanceof ServerLevel мир)) return false;
        BlockPos пустой = склад.пустойРядом(где);
        List<String> ответы = new ArrayList<>(List.of(ПОКАЖУ));
        if (пустой != null) ответы.add(В_ПУСТОЙ);
        ответы.add(ОСТАВЬ);
        String вопрос = строка(СПРОСИЛ, Map.of("кат", к.вин, "что", "«" + пример.getHoverName().getString() + "»"),
            "Куда класть " + к.вин + "? Своего сундука для этого не нашёл.");
        Talk.Line строка = Talk.begin(who, игрок, "склад", вопрос, ответы, true, 120, false, null);
        вопросы.put(who.getUUID(), new Вопрос(who.getUUID(), игрок.getUUID(), к, пустой, где, строка, null));
        long сейчас = мир.getGameTime();
        последнийВ = сейчас;
        спрашивалВ.put(who.getUUID() + ":" + к.name(), сейчас);
        McFriend.LOGGER.info("Боря: склад — спросил, куда класть {} (пример {} в {}){}", к.имя, BuiltInRegistries.ITEM.getKey(пример.getItem()), где.toShortString(),
            пустой == null ? "" : ", пустой рядом " + пустой.toShortString());
        return true;
    }

    /** открытый вопрос Бори (для тестов и окна) */
    public static Talk.Line вопрос(BoryaEntity who) {
        Вопрос в = вопросы.get(who.getUUID());
        return в == null ? null : в.строка();
    }

    /** про какую категорию открыт вопрос (null — вопроса нет) */
    public static Кат спрошено(BoryaEntity who) {
        Вопрос в = вопросы.get(who.getUUID());
        return в == null ? null : в.кат();
    }

    public static boolean ждётПоказа(BoryaEntity who) {
        return показы.values().stream().anyMatch(п -> п.боря().equals(who.getUUID()));
    }

    private static void тик(MinecraftServer сервер) {
        if (сервер.getTickCount() % 10 != 0) return;
        long сейчас = сервер.overworld().getGameTime();
        if (!хотелСтроить.isEmpty()) неСтрою(сервер, сейчас);
        if (!открыты.isEmpty()) закрытые(сервер, сейчас);
        if (вопросы.isEmpty() && показы.isEmpty()) return;
        показы.entrySet().removeIf(е -> {
            if (е.getValue().до() >= сейчас) return false;
            McFriend.LOGGER.info("Боря: склад — сундук для «{}» так и не показали", е.getValue().кат().имя);
            return true;
        });
        for (Вопрос в : List.copyOf(вопросы.values())) {
            String ответ = в.строка().answer();
            if (ответ == null) continue;
            вопросы.remove(в.боря());
            последнийВ = сейчас;
            BoryaEntity who = найти(сервер, в.боря());
            if (в.сундук() != null) { проСундук(сервер, who, в, ответ); continue; }
            if (ПОКАЖУ.equals(ответ)) {
                показы.put(в.кому(), new Показ(в.боря(), в.кат(), сейчас + ПОКАЗ));
                if (who != null) сказать(who, ПОКАЖИ, игрок(сервер, в.кому()), Map.of("кат", в.кат().вин));
                McFriend.LOGGER.info("Боря: склад — жду, какой сундук покажешь для «{}»", в.кат().имя);
            } else if (В_ПУСТОЙ.equals(ответ) && в.пустой() != null) {
                // пока думала, тот пустой могли занять — взять пустой на сейчас
                BlockPos пустой = в.пустой();
                HomeMemory.Дом дом = who == null ? null : who.дом().дом();
                if (дом != null && who.level() instanceof ServerLevel мир) {
                    BlockPos сейчасПустой = new Снимок(мир, ПорядокВСундуках.свои(мир, who, дом), хозяин(who)).пустойРядом(в.где());
                    if (сейчасПустой != null) пустой = сейчасПустой;
                }
                запомнить(в.кому(), в.кат(), пустой.asLong(), "ответ: в пустой");
                if (who != null) сказать(who, В_ПУСТОЙ_ЛАДНО, игрок(сервер, в.кому()), Map.of("кат", в.кат().вин));
            } else if (ОСТАВЬ.equals(ответ)) {
                запомнить(в.кому(), в.кат(), ОСТАВИТЬ, "ответ: оставь");
                if (who != null) сказать(who, НЕ_ТРОГАЮ, игрок(сервер, в.кому()), Map.of("кат", в.кат().вин));
            } else {
                McFriend.LOGGER.info("Боря: склад — на вопрос про «{}» не ответили, спрошу позже", в.кат().имя);
            }
        }
    }

    private static ServerPlayer игрок(MinecraftServer сервер, UUID id) {
        return сервер.getPlayerList().getPlayer(id);
    }

    private static BoryaEntity найти(MinecraftServer сервер, UUID id) {
        for (ServerLevel мир : сервер.getAllLevels()) if (мир.getEntity(id) instanceof BoryaEntity b) return b;
        return null;
    }

    /** игрок открыл сундук, пока Боря ждёт показа — запомнить */
    private static InteractionResult открыла(Player игрок, net.minecraft.world.level.Level мир, net.minecraft.world.InteractionHand рука, net.minecraft.world.phys.BlockHitResult куда) {
        if (мир instanceof ServerLevel с && игрок instanceof ServerPlayer и && !игрок.isSpectator()) открыл(с, и, куда.getBlockPos());
        if (!(мир instanceof ServerLevel сервер) || показы.isEmpty()) return InteractionResult.PASS;
        Показ п = показы.get(игрок.getUUID());
        if (п == null || !(сервер.getEntity(п.боря()) instanceof BoryaEntity who)) return InteractionResult.PASS;
        BlockPos где = куда.getBlockPos();
        if (!СовместимостьМодов.хранилище(сервер.getBlockState(где))) return InteractionResult.PASS;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) return InteractionResult.PASS;
        Map<BlockPos, BlockPos> чей = new HashMap<>();
        for (BlockPos p : ПорядокВСундуках.свои(сервер, who, дом)) for (BlockPos h : половинки(сервер, p)) чей.put(h, p);
        BlockPos сундук = чей.get(где);
        if (сундук == null) {
            сказать(who, НЕ_НАШ, игрок, Map.of());
            return InteractionResult.PASS;
        }
        показы.remove(игрок.getUUID());
        запомнить(игрок.getUUID(), п.кат(), сундук.asLong(), "показал");
        сказать(who, ЗАПОМНИЛ, игрок, Map.of("кат", п.кат().вин));
        return InteractionResult.PASS;
    }

    // ---------- учится у игрока ----------
    //
    // ИИ внутри нет — Боря учится по действиям. Игрок открыл сундук дома и закрыл: что прибавилось — то он сам туда
    // кладёт (вес — стопки, за каждый раз; это сильнее догадки по содержимому, слабее подписи). Убыло то, что сюда
    // недавно положил Боря, — поправка: эту вещь сюда больше не нести; а куда игрок её переложит — выучится с запасом.
    // Смешанный сундук без подписи, где игрок ничего не клал, — изредка вопрос кнопками: «Сюда класть X?» да / нет /
    // только X («только» — указание, как подпись). Всё по миру и по игроку: на сервере у каждого своё.

    record Открыт(UUID игрок, BlockPos где, Map<String, Integer> было, long с) {}
    static final Map<UUID, Открыт> открыты = new HashMap<>();
    /** что Боря положил в сундук (ключ — половина) и когда; для поправок */
    private static final Map<Long, Map<String, Long>> положилБоря = new HashMap<>();
    /** что игрок забрал из сундука после Бори — куда переложит, туда и учиться с запасом */
    private static final Map<UUID, Map<String, Long>> взялПослеБори = new HashMap<>();
    private static final Map<Long, Long> спросилПроСундук = new HashMap<>();
    private static final Map<UUID, Long> спросилИгрока = new HashMap<>();
    static final long ПОПРАВКА = 12000L;
    /** «сюда класть?» — не чаще раза в 10 мин одному игроку, про один сундук — раз в игровой день */
    static final long ПРО_СУНДУК_ИГРОКУ = 12000L, ПРО_СУНДУК = 24000L;
    static final String ДА = "да", НЕТ = "нет", ТОЛЬКО = "только ";
    static final Identifier СЮДА_КЛАСТЬ = McFriend.id("sort_chest_ask");
    static final Identifier ПОНЯЛ_СУНДУК = McFriend.id("sort_chest_ok");

    static String id(Item вещь) { return BuiltInRegistries.ITEM.getKey(вещь).toString(); }

    private static Map<String, Integer> счёт(Container я) {
        Map<String, Integer> м = new HashMap<>();
        for (int i = 0; i < я.getContainerSize(); i++) {
            ItemStack s = я.getItem(i);
            if (!s.isEmpty()) м.merge(id(s.getItem()), s.getCount(), Integer::sum);
        }
        return м;
    }

    /** Боря положил вещь в сундук (раскладка, разгрузка) */
    public static void положилБоря(ServerLevel мир, BlockPos p, Item вещь) {
        long t = мир.getGameTime();
        for (BlockPos h : половинки(мир, p)) положилБоря.computeIfAbsent(h.asLong(), x -> new HashMap<>()).put(id(вещь), t);
    }

    private static void открыл(ServerLevel мир, ServerPlayer игрок, BlockPos где) {
        if (!СовместимостьМодов.хранилище(мир.getBlockState(где))) return;
        Container я = Box.at(мир, где);
        if (я == null) return;
        открыты.put(игрок.getUUID(), new Открыт(игрок.getUUID(), где.immutable(), счёт(я), мир.getGameTime()));
    }

    private static void закрытые(MinecraftServer сервер, long сейчас) {
        for (Открыт о : List.copyOf(открыты.values())) {
            ServerPlayer игрок = игрок(сервер, о.игрок());
            if (игрок == null) { открыты.remove(о.игрок()); continue; }
            if (игрок.containerMenu != игрок.inventoryMenu) {
                if (сейчас - о.с() > 12000L) открыты.remove(о.игрок());
                continue;
            }
            открыты.remove(о.игрок());
            try { закрыл(игрок, о); }
            catch (RuntimeException e) { McFriend.LOGGER.warn("Боря: склад — не выучил по сундуку {}: {}", о.где().toShortString(), e.toString()); }
        }
    }

    /** Боря этого игрока, в чьём доме этот сундук (и сам ключ сундука в его складе) */
    private static Object[] чейСундук(ServerLevel мир, ServerPlayer игрок, BlockPos где) {
        for (BoryaEntity who : мир.getEntities(ModEntities.BORYA, b -> b.isAlive() && игрок.getUUID().equals(net.donila.friend.entity.Хозяева.хозяин(b)))) {
            HomeMemory.Дом дом = who.дом().дом();
            if (дом == null) continue;
            for (BlockPos p : ПорядокВСундуках.свои(мир, who, дом)) for (BlockPos h : половинки(мир, p)) if (h.equals(где)) return new Object[]{who, p};
        }
        return null;
    }

    private static void закрыл(ServerPlayer игрок, Открыт о) {
        ServerLevel мир = игрок.level();
        if (!мир.isLoaded(о.где())) return;
        Container я = Box.at(мир, о.где());
        if (я == null) return;
        Object[] чей = чейСундук(мир, игрок, о.где());
        if (чей == null) return;
        BoryaEntity who = (BoryaEntity) чей[0];
        BlockPos ключ = (BlockPos) чей[1];
        long сейчас = мир.getGameTime();
        Map<String, Integer> стало = счёт(я);
        Set<String> все = new HashSet<>(стало.keySet());
        все.addAll(о.было().keySet());
        List<BlockPos> половины = половинки(мир, ключ);
        Учёба у = учёба(игрок.getUUID(), true);
        if (у == null) return;
        boolean клал = false, поменял = false;
        for (String вещь : все) {
            int d = стало.getOrDefault(вещь, 0) - о.было().getOrDefault(вещь, 0);
            if (d == 0) continue;
            Item и = BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(вещь));
            Кат к = кат(new ItemStack(и));
            int стопок = Math.max(1, (Math.abs(d) + 63) / 64);
            if (d > 0) {
                int вес = стопок;
                Long взял = взялПослеБори.getOrDefault(игрок.getUUID(), Map.of()).get(вещь);
                boolean поправка = взял != null && сейчас - взял <= ПОПРАВКА;
                if (поправка) { вес += 3; взялПослеБори.get(игрок.getUUID()).remove(вещь); }
                for (BlockPos h : половины) {
                    у.вещи.computeIfAbsent(h.asLong(), x -> new HashMap<>()).merge(вещь, вес, Integer::sum);
                    у.кат.computeIfAbsent(h.asLong(), x -> new HashMap<>()).merge(к.name(), вес, Integer::sum);
                    Set<String> н = у.нет.get(h.asLong());
                    if (н != null) н.remove(к.name());
                }
                McFriend.LOGGER.info("Боря: склад — выучил: {} кладёшь в сундук {} (+{}{}, всего {})", вещь, ключ.toShortString(), вес, поправка ? ", поправка" : "", у.вес(ключ, вещь));
                клал = поменял = true;
            } else {
                Long когда = null;
                for (BlockPos h : половины) {
                    Long t = положилБоря.getOrDefault(h.asLong(), Map.of()).get(вещь);
                    if (t != null && (когда == null || t > когда)) когда = t;
                }
                if (когда == null || сейчас - когда > ПОПРАВКА || у.вес(ключ, вещь) > 0 && стало.getOrDefault(вещь, 0) > 0) continue;
                for (BlockPos h : половины) {
                    Map<String, Integer> в = у.вещи.get(h.asLong());
                    if (в != null) в.remove(вещь);
                    Map<String, Integer> кк = у.кат.get(h.asLong());
                    if (кк != null && кк.merge(к.name(), -стопок, Integer::sum) <= 0) кк.remove(к.name());
                    if (у.весКат(h, к) <= 0) у.нет.computeIfAbsent(h.asLong(), x -> new HashSet<>()).add(к.name());
                    Map<String, Long> б = положилБоря.get(h.asLong());
                    if (б != null) б.remove(вещь);
                }
                взялПослеБори.computeIfAbsent(игрок.getUUID(), x -> new HashMap<>()).put(вещь, сейчас);
                McFriend.LOGGER.info("Боря: склад — поправка: {} из сундука {} забрал, сюда {} больше не несу", вещь, ключ.toShortString(), к.вин);
                поменял = true;
            }
        }
        if (поменял) память.setDirty();
        if (!клал) спроситьПроСундук(мир, игрок, who, ключ, стало, у, сейчас);
    }

    /** смешанный сундук без подписи — изредка спросить «сюда класть X?» */
    private static void спроситьПроСундук(ServerLevel мир, ServerPlayer игрок, BoryaEntity who, BlockPos ключ, Map<String, Integer> стало, Учёба у, long сейчас) {
        if (!включено() || у.указание(ключ) != null || who.distanceTo(игрок) > 16.0) return;
        Снимок сн = new Снимок(мир, List.of(ключ), игрок.getUUID());
        if (сн.подпись(ключ) != null) return;
        Map<Кат, Integer> стопок = new EnumMap<>(Кат.class);
        for (var е : стало.entrySet()) стопок.merge(кат(new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(е.getKey())))), (е.getValue() + 63) / 64, Integer::sum);
        if (стопок.size() < 2) return;
        Кат г = null;
        for (var е : стопок.entrySet()) if (г == null || е.getValue() > стопок.get(г)) г = е.getKey();
        if (у.весКат(ключ, г) > 0 || у.нет(ключ, г)) return;
        if (вопросы.containsKey(who.getUUID()) || ждётПоказа(who)) return;
        if (!СРАЗУ) {
            Long был = спросилПроСундук.get(ключ.asLong()), былИ = спросилИгрока.get(игрок.getUUID());
            if (был != null && сейчас - был < ПРО_СУНДУК || былИ != null && сейчас - былИ < ПРО_СУНДУК_ИГРОКУ || сейчас - последнийВ < ПАУЗА) return;
        }
        String текст = строка(СЮДА_КЛАСТЬ, Map.of("кат", г.вин), "Сюда класть " + г.вин + "?");
        Talk.Line строка = Talk.begin(who, игрок, "склад", текст, List.of(ДА, НЕТ, ТОЛЬКО + г.вин), true, 120, false, null);
        вопросы.put(who.getUUID(), new Вопрос(who.getUUID(), игрок.getUUID(), г, null, ключ, строка, ключ));
        спросилПроСундук.put(ключ.asLong(), сейчас);
        спросилИгрока.put(игрок.getUUID(), сейчас);
        последнийВ = сейчас;
        McFriend.LOGGER.info("Боря: склад — спросил про смешанный сундук {}: сюда класть {}? ({})", ключ.toShortString(), г.имя, стопок);
    }

    private static void проСундук(MinecraftServer сервер, BoryaEntity who, Вопрос в, String ответ) {
        Учёба у = учёба(в.кому(), true);
        if (у == null || who == null || !(who.level() instanceof ServerLevel мир)) return;
        List<BlockPos> половины = половинки(мир, в.сундук());
        String что;
        if (ДА.equals(ответ)) {
            for (BlockPos h : половины) {
                у.кат.computeIfAbsent(h.asLong(), x -> new HashMap<>()).merge(в.кат().name(), 5, Integer::sum);
                Set<String> н = у.нет.get(h.asLong());
                if (н != null) н.remove(в.кат().name());
            }
            что = "сюда — " + в.кат().вин;
        } else if (НЕТ.equals(ответ)) {
            for (BlockPos h : половины) {
                у.нет.computeIfAbsent(h.asLong(), x -> new HashSet<>()).add(в.кат().name());
                Map<String, Integer> кк = у.кат.get(h.asLong());
                if (кк != null) кк.remove(в.кат().name());
            }
            что = в.кат().вин + " сюда не класть";
        } else if (ответ.startsWith(ТОЛЬКО)) {
            for (BlockPos h : половины) у.указ.put(h.asLong(), в.кат().name());
            что = "тут только " + в.кат().вин;
        } else return;
        память.setDirty();
        McFriend.LOGGER.info("Боря: склад — про сундук {}: {} (ответ «{}»)", в.сундук().toShortString(), что, ответ);
        сказать(who, ПОНЯЛ_СУНДУК, игрок(сервер, в.кому()), Map.of("что", что));
    }

    // ---------- для окна «Сундуки» (настройки) ----------

    /** сундук склада игрока: где, рамка (кат и текст), указание, чему научился (кат → вес), «не класть», по содержимому */
    public record СундукСклада(BlockPos где, Кат подпись, String надпись, Кат указание, Map<Кат, Integer> выучено, Set<Кат> нет, Кат поСодержимому) {}

    /** все сундуки дома Бори этого игрока (Боря должен быть загружен в мире игрока) */
    public static List<СундукСклада> сундуки(ServerPlayer игрок) {
        ServerLevel мир = игрок.level();
        for (BoryaEntity who : мир.getEntities(ModEntities.BORYA, b -> b.isAlive() && игрок.getUUID().equals(net.donila.friend.entity.Хозяева.хозяин(b)))) {
            HomeMemory.Дом дом = who.дом().дом();
            if (дом == null) continue;
            List<BlockPos> свои = ПорядокВСундуках.свои(мир, who, дом);
            Снимок без = new Снимок(мир, свои, new UUID(1L, 1L));   // рамки без указаний
            Снимок сн = new Снимок(мир, свои, игрок.getUUID());
            Учёба у = учёба(игрок.getUUID(), false);
            List<СундукСклада> всё = new ArrayList<>();
            for (BlockPos p : свои) {
                Подпись рамка = без.подпись(p);
                Map<Кат, Integer> выучено = new EnumMap<>(Кат.class);
                Set<Кат> нет = java.util.EnumSet.noneOf(Кат.class);
                if (у != null) for (Кат к : Кат.values()) { if (у.весКат(p, к) > 0) выучено.put(к, у.весКат(p, к)); if (у.нет(p, к)) нет.add(к); }
                всё.add(new СундукСклада(p, рамка == null ? null : рамка.кат(), рамка == null ? null : рамка.текст(), у == null ? null : у.указание(p), выучено, нет, сн.главная(p)));
            }
            return всё;
        }
        return List.of();
    }

    /** указать категорию сундука (null — снять): для Бори это как подпись в рамке */
    public static void указать(UUID игрок, ServerLevel мир, BlockPos сундук, Кат кат) {
        Учёба у = учёба(игрок, true);
        if (у == null) return;
        for (BlockPos h : половинки(мир, сундук)) {
            if (кат == null) у.указ.remove(h.asLong()); else у.указ.put(h.asLong(), кат.name());
        }
        память.setDirty();
        McFriend.LOGGER.info("Боря: склад — сундук {}: {} (указание)", сундук.toShortString(), кат == null ? "указание снято" : "только " + кат.вин);
    }

    public static Кат указание(UUID игрок, BlockPos сундук) {
        Учёба у = учёба(игрок, false);
        return у == null ? null : у.указание(сундук);
    }

    /** забыть всё про один сундук: указание, выученное, «не класть» */
    public static void забытьСундук(UUID игрок, ServerLevel мир, BlockPos сундук) {
        Учёба у = учёба(игрок, false);
        if (у == null) return;
        for (BlockPos h : половинки(мир, сундук)) { long к = h.asLong(); у.указ.remove(к); у.вещи.remove(к); у.кат.remove(к); у.нет.remove(к); }
        у.куда.values().removeIf(v -> половинки(мир, сундук).stream().anyMatch(h -> h.asLong() == v));
        память.setDirty();
    }

    // ---------- регистрация ----------

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(сервер -> {
            память = ДанныеМира.данные(сервер.overworld(), Память.ТИП, "mcfriend_sklad");
            вопросы.clear(); показы.clear(); спрашивалВ.clear(); хотелСтроить.clear(); сказалНеСтрою.clear();
            открыты.clear(); положилБоря.clear(); взялПослеБори.clear(); спросилПроСундук.clear(); спросилИгрока.clear(); планы.clear();
            последнийВ = Long.MIN_VALUE / 2;
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(сервер -> { память = null; вопросы.clear(); показы.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(Склад::тик);
        UseBlockCallback.EVENT.register(Склад::открыла);
        CommandRegistrationCallback.EVENT.register((d, r, e) -> d.register(Commands.literal("mcfriend").then(Commands.literal("сортировка")
            .executes(c -> { c.getSource().sendSuccess(() -> Component.literal(состояние()), false); return 1; })
            .then(Commands.literal("вкл").executes(c -> выключить(c.getSource(), false)))
            .then(Commands.literal("выкл").executes(c -> выключить(c.getSource(), true)))
            .then(Commands.literal("забыть").executes(c -> {
                Память п = память;
                ServerPlayer кто = c.getSource().getPlayer();
                if (п != null) {
                    п.куда.clear();
                    if (кто == null) п.игроки.clear(); else п.игроки.remove(кто.getUUID());
                    п.setDirty();
                }
                McFriend.LOGGER.info("Боря: склад — ответы и выученное про сундуки забыты (команда{})", кто == null ? ", все игроки" : "");
                c.getSource().sendSuccess(() -> Component.literal(net.donila.friend.entity.Обращение.дляИгрока("Боря забыл, какие сундуки ты ему {показывала|показывал|показываешь}. ", кто) + состояние()), false);
                return 1;
            })))));
    }

    private static int выключить(net.minecraft.commands.CommandSourceStack кто, boolean выкл) {
        Память п = память;
        if (п != null) { п.выкл = выкл; п.setDirty(); }
        if (выкл) { вопросы.values().forEach(в -> Talk.cancel(в.строка())); вопросы.clear(); показы.clear(); }
        McFriend.LOGGER.info("Боря: склад — сортировка {} (команда)", выкл ? "выключена" : "включена");
        кто.sendSuccess(() -> Component.literal(состояние()), false);
        ServerPlayer игрок = кто.getPlayer();
        if (игрок != null) for (BoryaEntity who : игрок.level().getEntities(ModEntities.BORYA, b -> b.isAlive() && b.distanceTo(игрок) <= 32.0)) {
            UUID х = net.donila.friend.entity.Хозяева.хозяин(who);
            if (х == null || х.equals(игрок.getUUID())) сказать(who, выкл ? ВЫКЛ : ВКЛ, игрок, Map.of());
        }
        return 1;
    }

    public static String состояние() {
        Память п = память;
        if (п == null) return "Мир не загружен.";
        StringBuilder sb = new StringBuilder(п.выкл
            ? "Сортировка выключена: Боря не трогает сундуки. Включить: /mcfriend сортировка вкл."
            : "Сортировка включена: Боря раскладывает вещи по сундукам дома. Выключить: /mcfriend сортировка выкл.");
        Map<String, Long> ответы = new java.util.TreeMap<>(п.куда);
        int выучил = 0, указал = 0;
        for (Учёба у : п.игроки.values()) {
            ответы.putAll(у.куда);
            for (var в : у.вещи.values()) выучил += в.size();
            указал += у.указ.size();
        }
        if (выучил + указал > 0) sb.append(" Выучил по сундукам игроков: записей о вещах ").append(выучил).append(", указаний ").append(указал).append(" (у двойного сундука — по записи на каждую половину).");
        if (!ответы.isEmpty()) {
            sb.append(" Запомнил:");
            for (var е : ответы.entrySet()) {
                String имя;
                try { имя = Кат.valueOf(е.getKey()).имя; } catch (IllegalArgumentException x) { имя = е.getKey(); }
                sb.append(' ').append(имя).append(" — ").append(е.getValue() == ОСТАВИТЬ ? "не трогать" : BlockPos.of(е.getValue()).toShortString()).append(';');
            }
            sb.append(" Забыть: /mcfriend сортировка забыть.");
        }
        return sb.toString();
    }
}
