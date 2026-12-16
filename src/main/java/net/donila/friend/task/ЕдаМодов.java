package net.donila.friend.task;

import net.donila.friend.port.ЗадачиПорт26;
import net.minecraft.world.InteractionResult;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.food.Food;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.world.Container;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.core.NonNullList;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.core.component.DataComponents;

/**
 * Моды еды (10.12): общее для готовки, грядок, диких культур и вина. Без компиляционной зависимости от модов —
 * только реестры, RecipeManager и рефлексия по именам методов модов.
 *
 * Таблица «тип рецепта → блок станции» — {@link #СТАНЦИИ}. Станции Боря не запускает по-настоящему, а имитирует:
 * стоит у блока, машет рукой, тратит ингредиенты из мешка и получает результат. Огонь под кастрюлей не проверяет.
 *
 * Культуры модов: блок не из minecraft с целым свойством age; спелая — age на максимуме. Собирает как игрок:
 * сначала «правый клик» FakePlayer'ом (виноград, томаты FD, кусты), если ничего не вышло — срезает с дропом и сажает
 * семя назад. Дикие культуры — блоки модов с именем wild_* и виноградные кусты.
 */
public final class ЕдаМодов {
    private ЕдаМодов() {}

    /** тип рецепта → блоки, у которых Боря его готовит */
    static final Map<String, List<String>> СТАНЦИИ = new LinkedHashMap<>();
    static {
        СТАНЦИИ.put("farmersdelight:cooking", List.of("farmersdelight:cooking_pot"));
        СТАНЦИИ.put("farmersdelight:cutting", List.of("farmersdelight:cutting_board"));
        СТАНЦИИ.put("minecraft:campfire_cooking", List.of("minecraft:campfire", "minecraft:soul_campfire", "farmersdelight:skillet", "farmersdelight:stove"));
        СТАНЦИИ.put("minecraft:smoking", List.of("minecraft:smoker"));
        СТАНЦИИ.put("farm_and_charm:pot_cooking", List.of("farm_and_charm:cooking_pot"));
        СТАНЦИИ.put("farm_and_charm:stove", List.of("farm_and_charm:stove"));
        СТАНЦИИ.put("farm_and_charm:roaster", List.of("farm_and_charm:roaster"));
        СТАНЦИИ.put("farm_and_charm:crafting_bowl", List.of("farm_and_charm:crafting_bowl"));
        СТАНЦИИ.put("farm_and_charm:cutting_board", List.of("farm_and_charm:cutting_board"));
        СТАНЦИИ.put("farm_and_charm:mincer", List.of("farm_and_charm:mincer"));
        СТАНЦИИ.put("bakery:jam_cooking", List.of("bakery:small_cooking_pot"));
        СТАНЦИИ.put("farm_and_charm:cutting_board_assembly", List.of("farm_and_charm:cutting_board"));
        СТАНЦИИ.put("bakery:blank_cake_interaction", List.of("bakery:baker_station"));
        СТАНЦИИ.put("vinery:apple_mashing", List.of("vinery:apple_press"));
        СТАНЦИИ.put("vinery:apple_fermenting", List.of("vinery:apple_press"));
        СТАНЦИИ.put("vinery:wine_fermentation", List.of("vinery:fermentation_barrel"));
        // давильный чан Vinery: не рецепт, а «3 виноградины + винная бутылка → бутылка сока», см. соки()
        СТАНЦИИ.put("vinery:grapevine_pot", List.of("vinery:grapevine_pot"));
        // еда модов из обычного крафта (бутерброды, салаты FD) — у верстака
        // тип рецепта у всего крафта — minecraft:crafting (crafting_shaped/shapeless — это сериализаторы, не типы)
        СТАНЦИИ.put("minecraft:crafting", List.of("minecraft:crafting_table"));
    }

    enum Вид { ЕДА, СОК, ВИНО, ПРОЧЕЕ }

    /** одна штука ингредиента; сок — тип сока Vinery (для вина), иначе null; тара — миска/бутылка, которую рецепт съедает */
    record Часть(String что, Predicate<ItemStack> годится, String сок, boolean тара) {
        Часть(String что, Predicate<ItemStack> годится, String сок) { this(что, годится, сок, false); }
    }

    record Блюдо(Identifier id, String тип, Set<Block> станции, List<Часть> съест, Predicate<ItemStack> инструмент, List<ItemStack> выход, Вид вид, int тиков) {
        String имя() {
            return выход.isEmpty() ? id.toString() : выход.get(0).getCount() + " " + выход.get(0).getHoverName().getString();
        }
    }

    // ---------- реестры ----------

    static Item вещь(String id) {
        Identifier и = Identifier.tryParse(id);
        if (и == null || !BuiltInRegistries.ITEM.containsKey(и)) return null;
        return BuiltInRegistries.ITEM.getValue(и);
    }

    static Block блок(String id) {
        Identifier и = Identifier.tryParse(id);
        if (и == null || !BuiltInRegistries.BLOCK.containsKey(и)) return null;
        return BuiltInRegistries.BLOCK.getValue(и);
    }

    static Identifier id(Block б) {
        return BuiltInRegistries.BLOCK.getKey(б);
    }

    static Identifier id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem());
    }

    static boolean еда(ItemStack s) {
        return !s.isEmpty() && s.get(DataComponents.FOOD) != null;
    }

    static boolean изМода(Block б) {
        return !"minecraft".equals(id(б).getNamespace());
    }

    // ---------- рецепты ----------

    private static RecipeManager кешМенеджер;
    private static List<Блюдо> кешБлюда = List.of();

    /** все блюда, которые Боря умеет готовить в этом мире (пересобирается после /reload) */
    static synchronized List<Блюдо> блюда(ServerLevel мир) {
        RecipeManager мен = мир.recipeAccess();
        if (мен == кешМенеджер) return кешБлюда;
        List<Блюдо> все = new ArrayList<>();
        Map<String, Integer> поТипам = new HashMap<>();
        int пропущено = 0;
        for (RecipeHolder<?> запись : мен.getRecipes()) {
            try {
                Блюдо б = изРецепта(мир, запись);
                if (б == null) continue;
                все.add(б);
                поТипам.merge(б.тип(), 1, Integer::sum);
            } catch (RuntimeException | ReflectiveOperationException | LinkageError e) {
                пропущено++;
            }
        }
        List<Блюдо> соки = соки();
        for (Блюдо б : соки) поТипам.merge(б.тип(), 1, Integer::sum);
        все.addAll(соки);
        кешМенеджер = мен;
        кешБлюда = List.copyOf(все);
        кешПроизв.clear();
        McFriend.LOGGER.info("Боря: моды еды — знаю {} рецептов у станций {}, не разобрал {}", все.size(), поТипам, пропущено);
        return кешБлюда;
    }

    private static Блюдо изРецепта(ServerLevel мир, RecipeHolder<?> запись) throws ReflectiveOperationException {
        Recipe<?> р = запись.value();
        Identifier тип = BuiltInRegistries.RECIPE_TYPE.getKey(р.getType());
        if (тип == null) return null;
        String т = тип.toString();
        List<String> где = СТАНЦИИ.get(т);
        if (где == null) return null;
        Set<Block> станции = new HashSet<>();
        for (String s : где) { Block б = блок(s); if (б != null) станции.add(б); }
        if (станции.isEmpty()) return null;
        if (т.equals("bakery:blank_cake_interaction")) return торт(запись, т, станции);
        List<ItemStack> выход = выход(мир, р);
        if (выход.isEmpty()) return null;
        Вид вид = т.equals("vinery:wine_fermentation") ? Вид.ВИНО : т.startsWith("vinery:apple") ? Вид.СОК : еда(выход.get(0)) ? Вид.ЕДА : Вид.ПРОЧЕЕ;
        boolean крафт = т.startsWith("minecraft:crafting");
        // из обычного крафта — только вещи модов (еда и полуфабрикаты: тесто, нарезка) и ванильная еда (хлеб);
        // ванильную еду Боря крафтит только как полуфабрикат для блюда модов (см. Кухня), сам по себе — нет
        if (крафт && "minecraft".equals(id(выход.get(0)).getNamespace()) && вид != Вид.ЕДА) return null;
        if (т.equals("minecraft:smoking") && вид != Вид.ЕДА) return null;
        List<Часть> съест = new ArrayList<>();
        Predicate<ItemStack> посуда = null;
        for (Ingredient инг : ингредиенты(р)) {
            if (инг == null || инг.isEmpty()) continue;
            // посуда Croptopia (сковорода, кастрюля, пресс…) в крафте остаётся сама собой — это инструмент, а не ингредиент
            if (крафт && посуда == null && остаётсяСобой(инг)) { посуда = инг::test; continue; }
            съест.add(new Часть(описать(инг), инг::test, null));
        }
        if (съест.isEmpty()) return null;
        List<ItemStack> тара = тара(р);
        Object сок = вызвать(р, "getJuiceData");
        if (сок != null) {
            String видСока = String.valueOf(вызвать(сок, "type"));
            Object n = вызвать(сок, "amount");
            int надо = n instanceof Integer i ? i : 0;
            if (надо > 0 && !видСока.isEmpty()) {
                int бутылок = Math.max(1, (надо + прибавкаСока() - 1) / прибавкаСока());
                for (int k = 0; k < бутылок; k++) съест.add(new Часть("сок " + видСока, s -> видСока.equals(типСока(s)), видСока));
                // сок вылили в бочку — бутылка освободилась, в неё и разольют вино: отдельная пустая не нужна
                Item бутылка = вещь("vinery:wine_bottle");
                тара.removeIf(t -> t.is(бутылка));
            }
        }
        for (ItemStack банка : тара) съест.add(new Часть(банка.getHoverName().getString(), s -> s.is(банка.getItem()), null, true));
        // джем Bakery разливают по банкам: банка на каждую порцию (в рецепте её нет)
        Item банка = вещь("bakery:jar");
        if (т.equals("bakery:jam_cooking") && банка != null)
            for (int k = 0; k < выход.get(0).getCount(); k++) съест.add(new Часть("банка", s -> s.is(банка), null, true));
        Predicate<ItemStack> инструмент = null;
        if (вызвать(р, "getTool") instanceof Ingredient нож && !нож.isEmpty()) инструмент = нож::test;
        if (инструмент == null) инструмент = посуда;
        int тиков = switch (вид) { case ВИНО -> 200; case СОК -> 100; default -> крафт || т.contains("cutting") ? 40 : 100; };
        return new Блюдо(запись.id().identifier(), т, Set.copyOf(станции), List.copyOf(съест), инструмент, выход, вид, тиков);
    }

    /**
     * Торт Bakery (blank_cake_interaction, стадия CAKE, результат — блок-торт): тесто для торта на стол пекаря,
     * сверху джем — торт; ножом (тег bakery:knives) режется на 4 куска. Выход — куски (их и едят).
     */
    private static Блюдо торт(RecipeHolder<?> запись, String т, Set<Block> станции) {
        Object р = запись.value();
        Object стадия = поле(р, "stage");
        if (стадия == null || !"CAKE".equals(String.valueOf(стадия))) return null;
        Object рез = вызвать(р, "result");
        Object куда = вызвать(рез, "setBlock");
        if (!(куда instanceof Identifier ид)) return null;
        Block торт = блок(ид.toString());
        if (торт == null || !(вызвать(торт, "getPieSliceItem") instanceof ItemStack кусок) || кусок.isEmpty()) return null;
        Ingredient чем = поле(р, "ingredient") instanceof Ingredient и ? и : null;
        Item тесто = вещь("bakery:cake_dough");
        if (чем == null || чем.isEmpty() || тесто == null) return null;
        TagKey<Item> ножи = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("bakery", "knives"));
        List<Часть> съест = List.of(new Часть("тесто для торта", s -> s.is(тесто), null), new Часть(описать(чем), чем::test, null));
        return new Блюдо(запись.id().identifier(), т, Set.copyOf(станции), съест, s -> s.is(ножи), List.of(кусок.copyWithCount(4)), Вид.ЕДА, 60);
    }

    static Object поле(Object o, String имя) {
        for (Class<?> c = o == null ? null : o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(имя);
                f.setAccessible(true);
                return f.get(o);
            } catch (NoSuchFieldException e) {
                // выше по иерархии
            } catch (ReflectiveOperationException | RuntimeException e) {
                return null;
            }
        }
        return null;
    }

    /** ингредиент, который после крафта возвращается сам (getRecipeRemainder == сам предмет) */
    private static boolean остаётсяСобой(Ingredient инг) {
        ItemStack[] все = ЗадачиПорт26.вещи(инг);
        if (все.length == 0) return false;
        for (ItemStack s : все) if (ЗадачиПорт26.остаток(s.getItem()) != s.getItem()) return false;
        return true;
    }

    private static List<Ingredient> ингредиенты(Recipe<?> р) throws ReflectiveOperationException {
        List<Ingredient> список = ЗадачиПорт26.ингредиенты(р);
        if (список != null && !список.isEmpty()) return список;
        // рецепты модов без getIngredients(): поля Ingredient и списки Ingredient
        List<Ingredient> все = new ArrayList<>();
        for (Class<?> c = р.getClass(); c != null && c != Object.class; c = c.getSuperclass())
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                Object v = f.get(р);
                if (v instanceof Ingredient и) все.add(и);
                else if (v instanceof List<?> l) for (Object o : l) if (o instanceof Ingredient и) все.add(и);
            }
        return все;
    }

    @SuppressWarnings("unchecked")
    private static List<ItemStack> выход(ServerLevel мир, Recipe<?> р) {
        if (вызвать(р, "getResults") instanceof List<?> l && !l.isEmpty() && l.get(0) instanceof ItemStack) {
            List<ItemStack> всё = new ArrayList<>();
            for (Object o : l) if (o instanceof ItemStack s && !s.isEmpty()) всё.add(s.copy());
            return всё;
        }
        ItemStack s = ЗадачиПорт26.результат(мир, р);
        return s == null || s.isEmpty() ? List.of() : List.of(s.copy());
    }

    /** тара, которую рецепт съедает: миска FD/Farm&Charm, винная бутылка Vinery */
    private static List<ItemStack> тара(Recipe<?> р) {
        List<ItemStack> тара = new ArrayList<>();
        Object нужна = первый(р, "isContainerRequired", "requireContainer", "isRequireContainer");
        if (!Boolean.FALSE.equals(нужна)) {
            Object t = первый(р, "getOutputContainer", "getContainer", "getContainerItem");
            if (t instanceof ItemStack s && !s.isEmpty()) тара.add(s.copy());
        }
        if (Boolean.TRUE.equals(первый(р, "isWineBottleRequired", "requiresBottle"))) {
            Item бутылка = вещь("vinery:wine_bottle");
            if (бутылка != null) тара.add(new ItemStack(бутылка));
        }
        return тара;
    }

    private static Object первый(Object o, String... имена) {
        for (String и : имена) {
            Object v = вызвать(o, и);
            if (v != null) return v;
        }
        return null;
    }

    /** публичный метод без аргументов по имени, или null */
    static Object вызвать(Object o, String имя) {
        if (o == null) return null;
        try {
            Method m = o.getClass().getMethod(имя);
            m.setAccessible(true);
            return m.invoke(o);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static String описать(Ingredient инг) {
        ItemStack[] st = ЗадачиПорт26.вещи(инг);
        return st.length == 0 ? "?" : st[0].getHoverName().getString() + (st.length > 1 ? "…" : "");
    }

    // ---------- Vinery: соки ----------

    private static Method типСокаМ;
    private static boolean типСокаИскал;

    /** тип сока Vinery у бутылки («red_general», «apple»…) или "" */
    static String типСока(ItemStack s) {
        if (s.isEmpty()) return "";
        if (!типСокаИскал) {
            типСокаИскал = true;
            try { типСокаМ = Class.forName("net.satisfy.vinery.core.wine.JuiceUtil").getMethod("getJuiceType", ItemStack.class); }
            catch (ReflectiveOperationException | LinkageError e) { типСокаМ = null; }
        }
        if (типСокаМ == null) return "";
        try { return String.valueOf(типСокаМ.invoke(null, s)); } catch (ReflectiveOperationException | RuntimeException e) { return ""; }
    }

    /** сколько уровня жидкости даёт одна бутылка сока в бочке (настройка Vinery, по умолчанию 25) */
    static int прибавкаСока() {
        try {
            Object v = Class.forName("net.satisfy.vinery.platform.PlatformHelper").getMethod("getMaxFluidIncrease").invoke(null);
            if (v instanceof Integer i && i > 0) return i;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) { /* нет Vinery */ }
        return 25;
    }

    /** давильный чан: 3 виноградины сорта + винная бутылка → бутылка сока этого сорта */
    private static List<Блюдо> соки() {
        List<Блюдо> все = new ArrayList<>();
        Block чан = блок("vinery:grapevine_pot");
        Item бутылка = вещь("vinery:wine_bottle");
        if (чан == null || бутылка == null) return все;
        try {
            Class<?> реестр = Class.forName("net.satisfy.vinery.core.registry.GrapeTypeRegistry");
            Set<Item> было = new HashSet<>();
            for (Field f : реестр.getFields()) {
                if (!Modifier.isStatic(f.getModifiers())) continue;
                Object сорт = f.get(null);
                if (сорт == null || !сорт.getClass().getSimpleName().equals("GrapeType")) continue;
                if (!(вызвать(сорт, "getFruit") instanceof Item ягода) || !(вызвать(сорт, "getBottle") instanceof Item сок)) continue;
                if (ягода == net.minecraft.world.item.Items.AIR || сок == net.minecraft.world.item.Items.AIR || !было.add(ягода)) continue;
                List<Часть> съест = new ArrayList<>();
                String имя = new ItemStack(ягода).getHoverName().getString();
                for (int i = 0; i < 3; i++) съест.add(new Часть(имя, s -> s.is(ягода), null));
                съест.add(new Часть("винная бутылка", s -> s.is(бутылка), null, true));
                все.add(new Блюдо(BuiltInRegistries.ITEM.getKey(сок), "vinery:grapevine_pot", Set.of(чан), List.copyOf(съест), null, List.of(new ItemStack(сок)), Вид.СОК, 100));
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            McFriend.LOGGER.info("Боря: моды еды — сорта винограда Vinery не прочитал: {}", e.toString());
        }
        return все;
    }

    // ---------- запасы: мешок + свои сундуки ----------

    /** где лежит: null — мешок Бори, иначе сундук */
    record Лежит(BlockPos где, int слот, ItemStack что) {}

    static List<BlockPos> сундуки(ServerLevel мир, BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        return дом == null ? List.of() : ПорядокВСундуках.свои(мир, who, дом);
    }

    static List<Лежит> запасы(ServerLevel мир, BoryaEntity who, List<BlockPos> сундуки) {
        List<Лежит> всё = new ArrayList<>();
        Container мешок = who.bag();
        for (int i = 0; i < мешок.getContainerSize(); i++) if (!мешок.getItem(i).isEmpty()) всё.add(new Лежит(null, i, мешок.getItem(i)));
        for (BlockPos p : сундуки) {
            Container я = Box.at(мир, p);
            if (я == null) continue;
            for (int i = 0; i < я.getContainerSize(); i++) if (!я.getItem(i).isEmpty()) всё.add(new Лежит(p, i, я.getItem(i)));
        }
        return всё;
    }

    /** золото, алмазы, зачарованное, редкое — на готовку не тратит, даже если рецепт просит */
    static boolean ценное(ItemStack s) {
        if (s.isEnchanted() || s.getRarity() != net.minecraft.world.item.Rarity.COMMON) return true;
        String п = id(s).getPath();
        return п.contains("gold") || п.contains("diamond") || п.contains("emerald") || п.contains("netherite");
    }

    // ---------- планирование: блюдо вместе с полуфабрикатами ----------

    /** что приготовить по порядку (последний шаг — само блюдо) и что для этого взять из мешка/сундуков */
    record План(List<Блюдо> шаги, Map<Лежит, Integer> взять) {}

    private static final Map<Часть, List<Блюдо>> кешПроизв = new IdentityHashMap<>();

    /** какие рецепты дают вещь, годную для этой части (сок нужного сорта, нарезанная капуста, тесто…) */
    static synchronized List<Блюдо> производители(Часть ч, List<Блюдо> все) {
        return кешПроизв.computeIfAbsent(ч, к -> {
            List<Блюдо> кто = new ArrayList<>();
            for (Блюдо б : все) for (ItemStack s : б.выход()) if (к.годится().test(s)) { кто.add(б); break; }
            return кто;
        });
    }

    /** клетка виртуального запаса: откуда (null — сделано по плану) и сколько ещё осталось */
    private static final class Ячейка {
        final Лежит откуда;
        final ItemStack что;
        int есть;

        Ячейка(Лежит откуда, ItemStack что, int есть) {
            this.откуда = откуда;
            this.что = что;
            this.есть = есть;
        }

        int ранг() {
            return this.откуда == null ? 0 : this.откуда.где() == null ? 1 : 2;
        }
    }

    private static final class Склад {
        final List<Ячейка> ячейки = new ArrayList<>();
        final Map<Лежит, Integer> взято = new LinkedHashMap<>();

        Склад копия() {
            Склад к = new Склад();
            for (Ячейка я : this.ячейки) к.ячейки.add(new Ячейка(я.откуда, я.что, я.есть));
            к.взято.putAll(this.взято);
            return к;
        }

        void принять(Склад к) {
            this.ячейки.clear();
            this.ячейки.addAll(к.ячейки);
            this.взято.clear();
            this.взято.putAll(к.взято);
        }

        /** взять одну штуку: сначала сделанное по плану, потом из мешка, потом из сундуков */
        boolean взять(Predicate<ItemStack> что) {
            Ячейка лучше = this.найти(что);
            if (лучше == null) return false;
            лучше.есть--;
            if (лучше.откуда != null) this.взято.merge(лучше.откуда, 1, Integer::sum);
            return true;
        }

        /** инструмент не тратится; лежит в сундуке — взять с собой */
        boolean инструмент(Predicate<ItemStack> что) {
            Ячейка лучше = this.найти(что);
            if (лучше == null) return false;
            if (лучше.откуда != null && лучше.откуда.где() != null && !this.взято.containsKey(лучше.откуда)) {
                лучше.есть--;
                this.взято.merge(лучше.откуда, 1, Integer::sum);
            }
            return true;
        }

        private Ячейка найти(Predicate<ItemStack> что) {
            Ячейка лучше = null;
            for (Ячейка я : this.ячейки) {
                if (я.есть <= 0 || ценное(я.что) || !что.test(я.что)) continue;
                if (лучше == null || я.ранг() < лучше.ранг()) лучше = я;
            }
            return лучше;
        }

        void положить(List<ItemStack> что) {
            for (ItemStack s : что) this.ячейки.add(new Ячейка(null, s, s.getCount()));
        }
    }

    /**
     * План блюда: чего не хватает — сделать из того, что есть (до {@code глубина} шагов вглубь: яблоко → мезга → сок → вино).
     * {@code есть} — есть ли у дома станция для рецепта. null — не выйдет.
     */
    static План план(Блюдо цель, List<Лежит> запасы, Predicate<Блюдо> есть, List<Блюдо> все, int глубина, int[] бюджет) {
        Склад с = new Склад();
        for (Лежит л : запасы) с.ячейки.add(new Ячейка(л, л.что(), л.что().getCount()));
        List<Блюдо> шаги = new ArrayList<>();
        if (!добыть(цель, с, шаги, глубина, есть, все, бюджет)) return null;
        шаги.add(цель);
        return new План(List.copyOf(шаги), new LinkedHashMap<>(с.взято));
    }

    private static boolean добыть(Блюдо б, Склад с, List<Блюдо> шаги, int глубина, Predicate<Блюдо> есть, List<Блюдо> все, int[] бюджет) {
        for (Часть ч : б.съест()) {
            if (с.взять(ч.годится())) continue;
            if (глубина <= 0 || --бюджет[0] < 0) return false;
            boolean добыл = false;
            for (Блюдо п : производители(ч, все)) {
                if (п == б || п.вид() == Вид.ВИНО || !есть.test(п)) continue;
                Склад к = с.копия();
                List<Блюдо> ш = new ArrayList<>(шаги);
                if (!добыть(п, к, ш, глубина - 1, есть, все, бюджет)) continue;
                ш.add(п);
                к.положить(п.выход());
                if (!к.взять(ч.годится())) continue;
                с.принять(к);
                шаги.clear();
                шаги.addAll(ш);
                добыл = true;
                break;
            }
            if (!добыл) return false;
        }
        return б.инструмент() == null || с.инструмент(б.инструмент());
    }

    /**
     * Готовить стоит, если сытость блюда — не меньше 60 % сытости ингредиентов всей цепочки: блюда модов дают
     * насыщение и эффекты (бутерброд FD сытнее по сути, хотя «голодных очков» в нём меньше, чем в хлебе с яйцами),
     * но переводить три стейка в одну плошку супа Боря не станет. Больше нуля — можно.
     */
    static double выгода(План п) {
        double вход = 0, выход = 0;
        for (var е : п.взять().entrySet()) вход += Food.restores(е.getKey().что()) * е.getValue();
        for (ItemStack s : п.шаги().get(п.шаги().size() - 1).выход()) выход += цена(s);
        return выход - 0.6 * вход;
    }

    /** сколько «сытости» лежит в мешке и своих сундуках */
    static double едыВЗапасах(List<Лежит> запасы) {
        double n = 0;
        for (Лежит л : запасы) if (Поесть.можноСамому(л.что())) n += Food.restores(л.что()) * л.что().getCount();
        return n;
    }

    static double цена(ItemStack s) {
        return еда(s) ? Food.restores(s) * s.getCount() : 0;
    }

    // ---------- станции ----------

    /** все блоки-станции у дома (до 24 по горизонтали) */
    static Map<Block, List<BlockPos>> станцииУДома(ServerLevel мир, HomeMemory.Дом дом, Set<Block> какие) {
        Map<Block, List<BlockPos>> всё = new HashMap<>();
        if (какие.isEmpty()) return всё;
        int cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        BlockPos.MutableBlockPos п = new BlockPos.MutableBlockPos();
        for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) {
            if (!мир.hasChunk((cx + dx) >> 4, (cz + dz) >> 4)) continue;
            for (int y = дом.низ() - 3; y <= дом.верх() + 3; y++) {
                п.set(cx + dx, y, cz + dz);
                Block б = мир.getBlockState(п).getBlock();
                if (какие.contains(б)) всё.computeIfAbsent(б, k -> new ArrayList<>()).add(п.immutable());
            }
        }
        return всё;
    }

    // ---------- культуры ----------

    @SuppressWarnings("unchecked")
    static IntegerProperty возраст(BlockState s) {
        Property<?> п = s.getBlock().getStateDefinition().getProperty("age");
        return п instanceof IntegerProperty и ? и : null;
    }

    static int максимум(IntegerProperty п) {
        int м = 0;
        for (Integer v : п.getPossibleValues()) м = Math.max(м, v);
        return м;
    }

    static boolean растение(Block б) {
        return б instanceof BushBlock || б instanceof CropBlock || б instanceof BonemealableBlock;
    }

    /** спелая культура мода: age на максимуме. Почки томатов FD (budding_*) не трогает — они сами станут кустом. */
    static boolean спелая(BlockState s) {
        Block б = s.getBlock();
        if (!изМода(б) || !растение(б)) return false;
        String путь = id(б).getPath();
        if (путь.startsWith("wild_") || путь.contains("budding") || б instanceof SaplingBlock) return false;
        // нижняя часть риса FD (держит метёлку): срезать — убить поле; собирают метёлку сверху
        if (б.getStateDefinition().getProperty("supporting") != null) return false;
        IntegerProperty п = возраст(s);
        return п != null && s.getValue(п) >= максимум(п);
    }

    /** дикая культура мода: wild_* (FD, Farm&Charm) или спелый виноградный куст Vinery */
    static boolean дикая(BlockState s) {
        Block б = s.getBlock();
        if (!изМода(б)) return false;
        String путь = id(б).getPath();
        if (путь.startsWith("wild_")) return true;
        if (!путь.contains("grape_bush")) return false;
        IntegerProperty п = возраст(s);
        return п != null && s.getValue(п) >= максимум(п);
    }

    /**
     * Может ли блок оказаться дикой культурой (дешёвая проверка по одному состоянию, для перебора секций чанка):
     * wild_* и виноград — или спелая культура мода вида «пшеница» (Croptopia сама растит спелые грядки на траве в биомах).
     * Фруктовые листья Croptopia (есть свойство distance) — нет: их не сорвать с земли.
     */
    static boolean можетБытьДикой(BlockState s) {
        if (дикая(s)) return true;
        Block б = s.getBlock();
        return б instanceof CropBlock && б.getStateDefinition().getProperty("distance") == null && спелая(s);
    }

    /** дикая культура на месте: {@link #дикая(BlockState)} или спелая культура мода, выросшая сама на траве/земле (не на пашне) */
    static boolean дикая(BlockGetter мир, BlockPos п) {
        BlockState s = мир.getBlockState(п);
        if (дикая(s)) return true;
        if (!можетБытьДикой(s)) return false;
        BlockState под = мир.getBlockState(п.below());
        Block з = под.getBlock();
        if (з instanceof FarmlandBlock || !"minecraft".equals(id(з).getNamespace())) return false;
        return з instanceof GrassBlock || под.is(BlockTags.DIRT);
    }

    /**
     * Саженец фруктового дерева мода (Croptopia: lemon_sapling → дерево с листьями lemon_crop): саженец мода,
     * у которого есть блок «<то же>_crop» с возрастом и свойством distance (фруктовые листья). Возвращает блок саженца.
     */
    static Block фруктовыйСаженец(ItemStack s) {
        if (s.isEmpty() || !(s.getItem() instanceof BlockItem bi) || !(bi.getBlock() instanceof SaplingBlock саженец)) return null;
        Identifier и = id(саженец);
        if ("minecraft".equals(и.getNamespace()) || !и.getPath().endsWith("_sapling")) return null;
        Block плод = блок(и.getNamespace() + ":" + и.getPath().substring(0, и.getPath().length() - "_sapling".length()) + "_crop");
        if (плод == null || плод.getStateDefinition().getProperty("distance") == null || плод.getStateDefinition().getProperty("age") == null) return null;
        return саженец;
    }

    /** в кроне есть фруктовые листья мода (в 2 бл. от любого бревна) — дерево не на дрова */
    public static boolean фруктовоеДерево(ServerLevel мир, java.util.List<BlockPos> брёвна) {
        for (BlockPos б : брёвна)
            for (int dx = -2; dx <= 2; dx++) for (int dy = -1; dy <= 2; dy++) for (int dz = -2; dz <= 2; dz++)
                if (фруктовыеЛистья(мир.getBlockState(б.offset(dx, dy, dz)))) return true;
        return false;
    }

    /** фруктовые листья мода (Croptopia): культура с возрастом и свойством distance */
    static boolean фруктовыеЛистья(BlockState s) {
        Block б = s.getBlock();
        return изМода(б) && б instanceof CropBlock && б.getStateDefinition().getProperty("distance") != null;
    }

    /** семя культуры мода: блок-предмет, который ставит растение (не дерево и не цветок) */
    static Block росток(ItemStack s) {
        if (s.isEmpty() || !(s.getItem() instanceof BlockItem bi)) return null;
        Block б = bi.getBlock();
        if (!изМода(б) || !растение(б) || б instanceof SaplingBlock || б instanceof FlowerBlock || s.is(ItemTags.SAPLINGS)) return null;
        if (возраст(б.defaultBlockState()) == null) return null;
        return б;
    }

    /**
     * Собрать урожай с блока, как это сделал бы игрок: правый клик пустой рукой; если блок не отозвался —
     * сломать с дропом и (если можно) посадить семя назад. Дроп — в мешок Бори. Возвращает, сколько вещей получил.
     */
    static int сорвать(ServerLevel мир, BoryaEntity who, BlockPos п, boolean пересадить) {
        BlockState было = мир.getBlockState(п);
        Block блок = было.getBlock();
        Set<Integer> лежали = new HashSet<>();
        AABB рядом = new AABB(п).inflate(1.5);
        for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, рядом, e -> true)) лежали.add(e.getId());
        FakePlayer рука = FakePlayer.get(мир);
        рука.setPos(who.getX(), who.getY(), who.getZ());
        рука.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        boolean кликнул = false;
        if (!дикая(было) || id(блок).getPath().contains("grape")) {
            BlockHitResult куда = new BlockHitResult(Vec3.atCenterOf(п), Direction.UP, п, false);
            try {
                InteractionResult итог = было.useItemOn(ItemStack.EMPTY, мир, рука, InteractionHand.MAIN_HAND, куда);
                if (итог instanceof InteractionResult.TryEmptyHandInteraction) было.useWithoutItem(мир, рука, куда);
            } catch (RuntimeException e) {
                McFriend.LOGGER.info("Боря: моды еды — {} не отозвался на клик: {}", id(блок), e.toString());
            }
            кликнул = мир.getBlockState(п) != было || !новые(мир, рядом, лежали).isEmpty();
        }
        boolean сломал = false;
        // фруктовые листья Croptopia: только правый клик; сломать — уничтожить дерево с урожаем
        if (!кликнул && блок.getStateDefinition().getProperty("distance") != null) return 0;
        if (!кликнул) {
            мир.destroyBlock(п, true, рука);
            сломал = true;
        }
        int получил = 0;
        ItemStack семя = ItemStack.EMPTY;
        for (ItemEntity e : новые(мир, рядом, лежали)) {
            ItemStack st = e.getItem().copy();
            if (сломал && пересадить && семя.isEmpty() && st.getItem() instanceof BlockItem bi && bi.getBlock() == блок) {
                семя = st.split(1);
            }
            получил += st.getCount();
            ItemStack остаток = who.bag() instanceof SimpleContainer м ? м.addItem(st) : st;
            if (остаток.isEmpty()) e.discard();
            else e.setItem(остаток);
        }
        if (сломал && пересадить) {
            if (семя.isEmpty()) семя = изМешка(who, s -> s.getItem() instanceof BlockItem bi && bi.getBlock() == блок);
            if (!семя.isEmpty() && мир.isEmptyBlock(п) && блок.defaultBlockState().canSurvive(мир, п)) {
                мир.setBlockAndUpdate(п, блок.defaultBlockState());
                семя = ItemStack.EMPTY;
            }
            if (!семя.isEmpty() && who.bag() instanceof SimpleContainer м) {
                ItemStack о = м.addItem(семя);
                if (!о.isEmpty()) Block.popResource(мир, п, о);
            }
        }
        return получил;
    }

    private static List<ItemEntity> новые(ServerLevel мир, AABB где, Set<Integer> лежали) {
        return мир.getEntitiesOfClass(ItemEntity.class, где, e -> e.isAlive() && !лежали.contains(e.getId()));
    }

    /** вынуть одну штуку из мешка */
    static ItemStack изМешка(BoryaEntity who, Predicate<ItemStack> что) {
        Container м = who.bag();
        for (int i = 0; i < м.getContainerSize(); i++) {
            ItemStack s = м.getItem(i);
            if (!s.isEmpty() && что.test(s)) {
                ItemStack одна = s.split(1);
                м.setChanged();
                return одна;
            }
        }
        return ItemStack.EMPTY;
    }

    static int вМешке(BoryaEntity who, Predicate<ItemStack> что) {
        return Box.count(who.bag(), что::test);
    }
}
