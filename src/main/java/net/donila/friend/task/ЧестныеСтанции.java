package net.donila.friend.task;

import net.donila.friend.port.ЗадачиПорт26;
import net.minecraft.world.InteractionResult;
import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.Container;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Станции модов «по-честному» (10.12): Боря не колдует результат, а кладёт ингредиенты в саму станцию — как воронка
 * (Fabric Transfer API, те же стороны, что у воронок), ждёт, пока станция сработает, и забирает готовое.
 * Только станции, которые проверены по коду модов:
 * - кастрюля FD: ингредиенты сверху (по одному в клетку), миска сбоку, готовое сбоку; нужен огонь под кастрюлей;
 * - бочка брожения Vinery: сок сверху (выливается в бочку), добавки сбоку, вино снизу; брожение — минуты;
 * - давильня Vinery: яблоки и бутылки сбоку, мезга и сок внутри, готовое снизу;
 * - разделочная доска FD: кладёт продукт правым кликом и режет своим ножом (FakePlayer), подбирает нарезку.
 * - Farm&Charm (10.12, часть 3): котёл и жаровня — ингредиенты сверху, миска сбоку, готовое снизу, нужен огонь под ними;
 *   плита — ингредиенты сверху, топливо (уголь, доски…) сбоку из мешка; миска для теста — кладёт по одной и мешает венчиком;
 *   доска F&C — собирает блюдо (хлеб, сверху джем) и снимает готовое пустой рукой;
 * - Bakery: кастрюлька для джема — кладёт ягоды и сахар, мешает, когда пора, разливает по своим банкам;
 *   стол пекаря — тесто, сверху джем, готовый торт режет ножом на 4 куска.
 * Остальные (мясорубка, сушилка, сковорода FD, чан для винограда) — по-старому, имитацией.
 */
public final class ЧестныеСтанции {
    private ЧестныеСтанции() {}

    /** для тестов: сколько раз Боря положил вещи в станцию и порезал на доске */
    public static volatile int ПОЛОЖИЛ, ПОРЕЗАЛ;

    /** с какой стороны что класть; поОдной — каждую штуку в отдельную клетку (кастрюля FD считает клетку за ингредиент) */
    private record Порты(Direction ингредиенты, Direction тара, Direction сок, boolean поОдной, boolean топливо, boolean мешать) {
        Порты(Direction ингредиенты, Direction тара, Direction сок, boolean поОдной) { this(ингредиенты, тара, сок, поОдной, false, false); }
    }

    private static final Direction ВЕРХ = Direction.UP, БОК = Direction.NORTH;
    private static final Map<String, Порты> ПОРТЫ = Map.of(
        "farmersdelight:cooking_pot", new Порты(ВЕРХ, БОК, ВЕРХ, true),
        "vinery:fermentation_barrel", new Порты(БОК, БОК, ВЕРХ, true),
        "vinery:apple_press", new Порты(БОК, БОК, БОК, false),
        "farm_and_charm:cooking_pot", new Порты(ВЕРХ, БОК, ВЕРХ, true),
        "farm_and_charm:roaster", new Порты(ВЕРХ, БОК, ВЕРХ, true),
        // плита: занятых клеток должно быть ровно столько, сколько ингредиентов — по одной; топливо — сбоку (клетка 4)
        "farm_and_charm:stove", new Порты(ВЕРХ, ВЕРХ, ВЕРХ, true, true, false),
        // миска: лишнее в клетке пропадает при готовке — строго по одной; сама не мешает
        "farm_and_charm:crafting_bowl", new Порты(ВЕРХ, ВЕРХ, ВЕРХ, true, false, true));

    /** станции без инвентаря: всё правым кликом (FakePlayer) */
    private static final Set<String> КЛИКИ = Set.of("bakery:small_cooking_pot", "bakery:baker_station", "farm_and_charm:cutting_board");
    private static final TagKey<Block> ГРЕЕТ = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("farm_and_charm", "allows_cooking"));

    private static final Direction[] ВЫХОД = { Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST };

    static boolean доска(Block б) {
        return "farmersdelight:cutting_board".equals(ЕдаМодов.id(б).toString());
    }

    static boolean умеет(Block б) {
        String id = ЕдаМодов.id(б).toString();
        return ПОРТЫ.containsKey(id) || доска(б) || КЛИКИ.contains(id);
    }

    /** доска Farm&Charm: сборка блюда (хлеб + джем) */
    static boolean сборка(Block б) {
        return "farm_and_charm:cutting_board".equals(ЕдаМодов.id(б).toString());
    }

    /** плита F&C с пустой топкой */
    static boolean нужноТопливо(ServerLevel мир, BlockPos п) {
        return п != null && "farm_and_charm:stove".equals(ЕдаМодов.id(мир.getBlockState(п).getBlock()).toString())
            && мир.getBlockEntity(п) instanceof Container инв && инв.getContainerSize() > 4 && инв.getItem(4).isEmpty();
    }

    static boolean джем(Block б) {
        return "bakery:small_cooking_pot".equals(ЕдаМодов.id(б).toString());
    }

    static boolean пекарь(Block б) {
        return "bakery:baker_station".equals(ЕдаМодов.id(б).toString());
    }

    /** сколько тиков станция работает над одной порцией (оценка, чтобы решить: ждать рядом или вернуться потом) */
    static int ждать(ServerLevel мир, BlockPos п) {
        String id = ЕдаМодов.id(мир.getBlockState(п).getBlock()).toString();
        return switch (id) {
            case "farmersdelight:cooking_pot" -> 400;
            case "vinery:fermentation_barrel" -> настройка("getTotalFermentationTime", 6000);
            case "vinery:apple_press" -> настройка("getApplePressMashingTime", 200) + настройка("getApplePressFermentationTime", 800);
            case "farm_and_charm:cooking_pot", "farm_and_charm:roaster" -> 900;
            case "farm_and_charm:stove" -> 240;
            case "farm_and_charm:crafting_bowl" -> 260;
            case "bakery:small_cooking_pot" -> 640;
            case "bakery:baker_station" -> 80;
            default -> 40;
        };
    }

    private static int настройка(String метод, int иначе) {
        try {
            Object v = Class.forName("net.satisfy.vinery.platform.PlatformHelper").getMethod(метод).invoke(null);
            if (v instanceof Integer i && i > 0) return i;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) { /* нет Vinery */ }
        return иначе;
    }

    /** почему нельзя по-честному (null — можно): не та станция, занята, холодная */
    static String нельзя(ServerLevel мир, BlockPos п) {
        Block б = мир.getBlockState(п).getBlock();
        if (доска(б)) {
            BlockEntity be = мир.getBlockEntity(п);
            return be != null && Boolean.FALSE.equals(ЕдаМодов.вызвать(be, "isEmpty")) ? "на доске что-то лежит" : null;
        }
        String id = ЕдаМодов.id(б).toString();
        BlockState сост = мир.getBlockState(п);
        if (сборка(б)) {
            BlockEntity be = мир.getBlockEntity(п);
            return ЕдаМодов.поле(be, "items") instanceof List<?> l && !l.isEmpty() ? "на доске что-то лежит" : null;
        }
        if (джем(б)) {
            if (сост.hasProperty(BlockStateProperties.LIT) && !сост.getValue(BlockStateProperties.LIT)) return "холодная — под ней нет огня";
            return Boolean.FALSE.equals(ЕдаМодов.вызвать(мир.getBlockEntity(п), "isEmpty")) ? "в ней уже варится" : null;
        }
        if (пекарь(б)) return мир.isEmptyBlock(п.above()) ? null : "на столе что-то стоит";
        if (!ПОРТЫ.containsKey(id)) return "эту станцию не умею";
        BlockEntity be = мир.getBlockEntity(п);
        if (be == null) return "у станции нет содержимого";
        if ((id.equals("farm_and_charm:cooking_pot") || id.equals("farm_and_charm:roaster")) && !мир.getBlockState(п.below()).is(ГРЕЕТ))
            return "холодная — под ней нет огня";
        if (Boolean.FALSE.equals(ЕдаМодов.вызвать(be, "isHeated"))) return "холодная — под ней нет огня";
        if (ЕдаМодов.вызвать(be, "getFluidLevel") instanceof Integer f && f > 0) return "в ней уже бродит";
        if (ЕдаМодов.вызвать(be, "getMeal") instanceof ItemStack m && !m.isEmpty()) return "в ней недоеденное";
        if (be instanceof Container инв) {
            boolean плита = id.equals("farm_and_charm:stove");
            for (int i = 0; i < инв.getContainerSize(); i++) if (!(плита && i == 4) && !инв.getItem(i).isEmpty()) return "в ней что-то лежит";
        } else {
            for (Direction d : new Direction[] { Direction.UP, Direction.NORTH }) {
                Storage<ItemVariant> st = ItemStorage.SIDED.find(мир, п, d);
                if (st != null) for (StorageView<ItemVariant> v : st) if (!v.isResourceBlank() && v.getAmount() > 0) return "в ней что-то лежит";
            }
        }
        return null;
    }

    /**
     * Положить части в станцию из мешка, все или ничего. Части, которые станция сделает сама (мезга в давильне),
     * передаются как {@code внутри} и не кладутся.
     */
    static boolean положить(ServerLevel мир, BoryaEntity who, BlockPos п, List<ЕдаМодов.Часть> части) {
        Block блок = мир.getBlockState(п).getBlock();
        if (джем(блок)) return вКастрюльку(мир, who, п, части);
        if (пекарь(блок)) return наСтол(мир, who, п, части);
        Порты порты = ПОРТЫ.get(ЕдаМодов.id(блок).toString());
        if (порты == null || !(who.bag() instanceof SimpleContainer мешок)) return false;
        List<ItemStack> взято = new ArrayList<>();
        List<ЕдаМодов.Часть> куда = new ArrayList<>();
        for (ЕдаМодов.Часть ч : части) {
            ItemStack одна = ЕдаМодов.изМешка(who, ч.годится());
            if (одна.isEmpty()) {
                McFriend.LOGGER.info("Боря: кухня — в мешке нет «{}», в станцию не кладу", ч.что());
                for (ItemStack s : взято) вернуть(мир, who, s);
                return false;
            }
            взято.add(одна);
            куда.add(ч);
        }
        // плита: без топлива не загорится — одно полено/уголь сбоку из мешка, если в топке пусто
        ItemStack дрова = ItemStack.EMPTY;
        if (порты.топливо() && мир.getBlockEntity(п) instanceof Container инв && инв.getContainerSize() > 4 && инв.getItem(4).isEmpty()) {
            дрова = ЕдаМодов.изМешка(who, ЗадачиПорт26::топливо);
            if (дрова.isEmpty()) {
                McFriend.LOGGER.info("Боря: кухня — для плиты нет топлива в мешке");
                for (ItemStack s : взято) вернуть(мир, who, s);
                return false;
            }
        }
        try (Transaction tx = Transaction.openOuter()) {
            if (!дрова.isEmpty()) {
                Storage<ItemVariant> топка = ItemStorage.SIDED.find(мир, п, БОК);
                if (топка == null || топка.insert(ItemVariant.of(дрова), 1, tx) != 1) {
                    tx.abort();
                    вернуть(мир, who, дрова);
                    for (ItemStack s : взято) вернуть(мир, who, s);
                    return false;
                }
            }
            for (int i = 0; i < взято.size(); i++) {
                ЕдаМодов.Часть ч = куда.get(i);
                Direction сторона = ч.сок() != null ? порты.сок() : ч.тара() ? порты.тара() : порты.ингредиенты();
                Storage<ItemVariant> st = ItemStorage.SIDED.find(мир, п, сторона);
                if (st == null || !вставить(st, взято.get(i), порты.поОдной() && !ч.тара(), tx)) {
                    McFriend.LOGGER.info("Боря: кухня — станция {} не берёт «{}» (сторона {})", п.toShortString(), ч.что(), сторона);
                    tx.abort();
                    if (!дрова.isEmpty()) вернуть(мир, who, дрова);
                    for (ItemStack s : взято) вернуть(мир, who, s);
                    return false;
                }
            }
            tx.commit();
        }
        мешок.setChanged();
        ПОЛОЖИЛ++;
        return true;
    }

    private static boolean вставить(Storage<ItemVariant> st, ItemStack одна, boolean поОдной, TransactionContext tx) {
        ItemVariant v = ItemVariant.of(одна);
        if (поОдной && st instanceof SlottedStorage<ItemVariant> сл) {
            for (int i = 0; i < сл.getSlotCount(); i++) {
                SingleSlotStorage<ItemVariant> к = сл.getSlot(i);
                if (!к.isResourceBlank()) continue;
                try (Transaction t = Transaction.openNested(tx)) {
                    if (к.insert(v, 1, t) == 1) {
                        t.commit();
                        return true;
                    }
                }
            }
        }
        return st.insert(v, 1, tx) == 1;
    }

    // ---------- станции без инвентаря: правый клик рукой FakePlayer ----------

    private static FakePlayer рука(ServerLevel мир, BoryaEntity who) {
        FakePlayer р = FakePlayer.get(мир);
        р.setPos(who.getX(), who.getY(), who.getZ());
        р.setShiftKeyDown(false);
        р.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return р;
    }

    /** клик предметом по верху блока; что осталось в руке и что выдали в инвентарь — назад в мешок */
    private static boolean кликнуть(ServerLevel мир, BoryaEntity who, FakePlayer р, BlockPos п, ItemStack чем) {
        BlockHitResult куда = new BlockHitResult(Vec3.atCenterOf(п).add(0, 0.45, 0), ВЕРХ, п, false);
        boolean вышло = false;
        try {
            р.setItemInHand(InteractionHand.MAIN_HAND, чем);
            BlockState st = мир.getBlockState(п);
            if (чем.isEmpty()) вышло = st.useWithoutItem(мир, р, куда).consumesAction();
            else {
                InteractionResult итог = st.useItemOn(чем, мир, р, InteractionHand.MAIN_HAND, куда);
                вышло = итог.consumesAction();
                if (итог instanceof InteractionResult.TryEmptyHandInteraction) вышло = st.useWithoutItem(мир, р, куда).consumesAction();
            }
        } catch (RuntimeException e) {
            McFriend.LOGGER.info("Боря: кухня — {} не отозвался: {}", ЕдаМодов.id(мир.getBlockState(п).getBlock()), e.toString());
        }
        ItemStack осталось = р.getMainHandItem();
        р.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (!осталось.isEmpty()) вернуть(мир, who, осталось);
        var инв = р.getInventory();
        for (int i = 0; i < инв.getContainerSize(); i++) if (!инв.getItem(i).isEmpty()) вернуть(мир, who, инв.removeItemNoUpdate(i));
        return вышло;
    }

    /** кастрюлька для джема Bakery: ингредиенты — addIngredient (как правый клик ягодой); банки остаются в мешке до розлива */
    private static boolean вКастрюльку(ServerLevel мир, BoryaEntity who, BlockPos п, List<ЕдаМодов.Часть> части) {
        BlockEntity be = мир.getBlockEntity(п);
        if (be == null) return false;
        FakePlayer р = рука(мир, who);
        int положил = 0;
        for (ЕдаМодов.Часть ч : части) {
            if (ч.тара()) {
                if (ЕдаМодов.вМешке(who, ч.годится()) == 0) { McFriend.LOGGER.info("Боря: кухня — нет банок для джема"); return откат(мир, who, п, положил); }
                continue;
            }
            ItemStack одна = ЕдаМодов.изМешка(who, ч.годится());
            if (одна.isEmpty()) return откат(мир, who, п, положил);
            try {
                java.lang.reflect.Method m = be.getClass().getMethod("addIngredient", ItemStack.class, Player.class);
                if (!Boolean.TRUE.equals(m.invoke(be, одна, р))) { вернуть(мир, who, одна); return откат(мир, who, п, положил); }
            } catch (ReflectiveOperationException | RuntimeException e) {
                McFriend.LOGGER.info("Боря: кухня — кастрюлька не берёт {}: {}", одна.getHoverName().getString(), e.toString());
                вернуть(мир, who, одна);
                return откат(мир, who, п, положил);
            }
            if (!одна.isEmpty()) вернуть(мир, who, одна);
            положил++;
        }
        var инв = р.getInventory();
        for (int i = 0; i < инв.getContainerSize(); i++) if (!инв.getItem(i).isEmpty()) вернуть(мир, who, инв.removeItemNoUpdate(i));
        ПОЛОЖИЛ++;
        return true;
    }

    /** не вышло: вылить положенное обратно (dump с игроком отдаёт ингредиенты, пока варка не началась) */
    private static boolean откат(ServerLevel мир, BoryaEntity who, BlockPos п, int положил) {
        if (положил > 0) {
            FakePlayer р = рука(мир, who);
            try {
                мир.getBlockEntity(п).getClass().getMethod("dump", Player.class).invoke(мир.getBlockEntity(п), р);
            } catch (ReflectiveOperationException | RuntimeException e) { /* останется в кастрюльке */ }
            var инв = р.getInventory();
            for (int i = 0; i < инв.getContainerSize(); i++) if (!инв.getItem(i).isEmpty()) вернуть(мир, who, инв.removeItemNoUpdate(i));
        }
        return false;
    }

    /** стол пекаря: тесто на стол (появится заготовка), сверху джем — через миг торт */
    private static boolean наСтол(ServerLevel мир, BoryaEntity who, BlockPos п, List<ЕдаМодов.Часть> части) {
        if (части.size() < 2) return false;
        ItemStack тесто = ЕдаМодов.изМешка(who, части.get(0).годится());
        if (тесто.isEmpty()) return false;
        FakePlayer р = рука(мир, who);
        кликнуть(мир, who, р, п, тесто);
        BlockPos верх = п.above();
        if (мир.isEmptyBlock(верх)) { McFriend.LOGGER.info("Боря: кухня — стол пекаря не взял тесто"); return false; }
        ItemStack начинка = ЕдаМодов.изМешка(who, части.get(1).годится());
        if (начинка.isEmpty()) return false;
        BlockState было = мир.getBlockState(верх);
        кликнуть(мир, who, р, верх, начинка);
        if (мир.getBlockState(верх) == было) {
            // не отозвался: пусть лежит заготовка, торт доделают руками
            McFriend.LOGGER.info("Боря: кухня — заготовка торта не взяла начинку");
        }
        ПОЛОЖИЛ++;
        return true;
    }

    /**
     * Доска Farm&Charm: собрать блюдо (по одной вещи правым кликом, по порядку), потом пустой рукой снять готовое
     * (выпадает предметом). Возвращает собранное (уже в мешке).
     */
    static List<ItemStack> собрать(ServerLevel мир, BoryaEntity who, BlockPos п, ЕдаМодов.Блюдо б) {
        List<ItemStack> вышло = new ArrayList<>();
        Set<Integer> лежали = лежат(мир, п);
        FakePlayer р = рука(мир, who);
        for (ЕдаМодов.Часть ч : б.съест()) {
            ItemStack одна = ЕдаМодов.изМешка(who, ч.годится());
            if (одна.isEmpty() || !кликнуть(мир, who, р, п, одна)) {
                if (!одна.isEmpty()) вернуть(мир, who, одна);
                // снять, что успел положить
                for (int k = 0; k < 6; k++) if (!кликнуть(мир, who, р, п, ItemStack.EMPTY)) break;
                подобрать(мир, who, п, лежали, вышло);
                return List.of();
            }
        }
        кликнуть(мир, who, р, п, ItemStack.EMPTY);
        подобрать(мир, who, п, лежали, вышло);
        if (!вышло.isEmpty()) ПОЛОЖИЛ++;
        return вышло;
    }

    private static Set<Integer> лежат(ServerLevel мир, BlockPos п) {
        Set<Integer> лежали = new HashSet<>();
        for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, new AABB(п).inflate(2.5), e -> true)) лежали.add(e.getId());
        return лежали;
    }

    private static void подобрать(ServerLevel мир, BoryaEntity who, BlockPos п, Set<Integer> лежали, List<ItemStack> куда) {
        if (!(who.bag() instanceof SimpleContainer мешок)) return;
        for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, new AABB(п).inflate(2.5), e -> e.isAlive() && !лежали.contains(e.getId()))) {
            ItemStack st = e.getItem().copy();
            куда.add(st);
            ItemStack о = мешок.addItem(st);
            if (о.isEmpty()) e.discard();
            else e.setItem(о);
        }
        мешок.setChanged();
    }

    /** каждый тик ожидания у станции: мешать венчиком (миска), мешать джем, когда пора */
    static void тик(ServerLevel мир, BoryaEntity who, BlockPos п, int тиков) {
        Block б = мир.getBlockState(п).getBlock();
        String id = ЕдаМодов.id(б).toString();
        BlockEntity be = мир.getBlockEntity(п);
        if (be == null) return;
        try {
            if (id.equals("farm_and_charm:crafting_bowl") && тиков % 3 == 0) {
                be.getClass().getMethod("addWhiskImpulse", float.class).invoke(be, 0.25f);
                if (тиков % 12 == 0) Порт26.swing(who, InteractionHand.MAIN_HAND);
            } else if (джем(б) && тиков % 20 == 0 && Boolean.TRUE.equals(ЕдаМодов.поле(be, "stirDue"))) {
                be.getClass().getMethod("stir").invoke(be);
                Порт26.swing(who, InteractionHand.MAIN_HAND);
            }
        } catch (ReflectiveOperationException | RuntimeException e) { /* станция другой версии */ }
    }

    /** есть ли готовое (что-то, годное по {@code что}) на выходе станции */
    static boolean готово(ServerLevel мир, BlockPos п, Predicate<ItemStack> что) {
        Block б = мир.getBlockState(п).getBlock();
        if (джем(б)) {
            BlockEntity be = мир.getBlockEntity(п);
            if (ЕдаМодов.поле(be, "consistency") != null) return true;
            return ЕдаМодов.поле(be, "timer") instanceof Integer т && ЕдаМодов.поле(be, "cookingTime") instanceof Integer всё && всё > 0 && т >= всё
                && Boolean.TRUE.equals(ЕдаМодов.вызвать(be, "canBottle"));
        }
        if (пекарь(б)) return мир.getBlockState(п.above()).getBlock().getClass().getName().endsWith("PieBlock");
        for (Direction d : ВЫХОД) {
            Storage<ItemVariant> st = ItemStorage.SIDED.find(мир, п, d);
            if (st == null) continue;
            for (StorageView<ItemVariant> v : st) if (!v.isResourceBlank() && v.getAmount() > 0 && что.test(v.getResource().toStack())) return true;
        }
        return false;
    }

    /** забрать готовое с выхода станции в мешок; возвращает забранное */
    static List<ItemStack> вынуть(ServerLevel мир, BoryaEntity who, BlockPos п, Predicate<ItemStack> что) {
        Block б = мир.getBlockState(п).getBlock();
        if (джем(б)) return разлить(мир, who, п);
        if (пекарь(б)) return нарезать(мир, who, п);
        List<ItemStack> всё = new ArrayList<>();
        Set<Storage<ItemVariant>> были = new HashSet<>();
        for (Direction d : ВЫХОД) {
            Storage<ItemVariant> st = ItemStorage.SIDED.find(мир, п, d);
            if (st == null || !были.add(st)) continue;
            try (Transaction tx = Transaction.openOuter()) {
                List<ItemStack> тут = new ArrayList<>();
                for (StorageView<ItemVariant> v : st) {
                    if (v.isResourceBlank() || v.getAmount() <= 0) continue;
                    ItemVariant р = v.getResource();
                    if (!что.test(р.toStack())) continue;
                    long n = v.extract(р, v.getAmount(), tx);
                    if (n > 0) тут.add(р.toStack((int) n));
                }
                tx.commit();
                всё.addAll(тут);
            }
        }
        for (ItemStack s : всё) вернуть(мир, who, s);
        return всё;
    }

    /** разделочная доска FD: положить продукт и разрезать своим ножом, нарезку — в мешок */
    static List<ItemStack> разрезать(ServerLevel мир, BoryaEntity who, BlockPos п, ЕдаМодов.Блюдо б) {
        List<ItemStack> вышло = new ArrayList<>();
        if (б.съест().isEmpty() || б.инструмент() == null || !(who.bag() instanceof SimpleContainer мешок)) return вышло;
        int нож = -1;
        for (int i = 0; i < мешок.getContainerSize(); i++) if (!мешок.getItem(i).isEmpty() && б.инструмент().test(мешок.getItem(i))) { нож = i; break; }
        if (нож < 0) return вышло;
        ItemStack продукт = ЕдаМодов.изМешка(who, б.съест().get(0).годится());
        if (продукт.isEmpty()) return вышло;
        Set<Integer> лежали = new HashSet<>();
        AABB рядом = new AABB(п).inflate(1.5);
        for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, рядом, e -> true)) лежали.add(e.getId());
        FakePlayer рука = FakePlayer.get(мир);
        рука.setPos(who.getX(), who.getY(), who.getZ());
        BlockHitResult куда = new BlockHitResult(Vec3.atCenterOf(п).add(0, 0.1, 0), Direction.UP, п, false);
        try {
            рука.setItemInHand(InteractionHand.MAIN_HAND, продукт);
            мир.getBlockState(п).useItemOn(продукт, мир, рука, InteractionHand.MAIN_HAND, куда);
            ItemStack осталось = рука.getMainHandItem();
            рука.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            if (!осталось.isEmpty()) вернуть(мир, who, осталось);
            ItemStack инструмент = мешок.getItem(нож);
            рука.setItemInHand(InteractionHand.MAIN_HAND, инструмент);
            BlockState доска = мир.getBlockState(п);
            доска.useItemOn(инструмент, мир, рука, InteractionHand.MAIN_HAND, куда);
            мешок.setItem(нож, рука.getMainHandItem());
            рука.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        } catch (RuntimeException e) {
            рука.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            McFriend.LOGGER.info("Боря: кухня — доска {} не отозвалась: {}", п.toShortString(), e.toString());
        }
        for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, рядом, e -> e.isAlive() && !лежали.contains(e.getId()))) {
            ItemStack st = e.getItem().copy();
            вышло.add(st);
            ItemStack о = мешок.addItem(st);
            if (о.isEmpty()) e.discard();
            else e.setItem(о);
        }
        мешок.setChanged();
        if (!вышло.isEmpty()) ПОРЕЗАЛ++;
        return вышло;
    }

    /** джем — по банкам: на каждую порцию своя пустая банка из мешка */
    private static List<ItemStack> разлить(ServerLevel мир, BoryaEntity who, BlockPos п) {
        List<ItemStack> всё = new ArrayList<>();
        BlockEntity be = мир.getBlockEntity(п);
        Item банка = ЕдаМодов.вещь("bakery:jar");
        for (int k = 0; k < 8 && be != null && Boolean.TRUE.equals(ЕдаМодов.вызвать(be, "canBottle")); k++) {
            ItemStack пустая = ЕдаМодов.изМешка(who, s -> s.is(банка));
            if (пустая.isEmpty()) { McFriend.LOGGER.info("Боря: кухня — банки кончились, остальной джем потом"); break; }
            if (!(ЕдаМодов.вызвать(be, "bottle") instanceof ItemStack джем) || джем.isEmpty()) { вернуть(мир, who, пустая); break; }
            вернуть(мир, who, джем);
            всё.add(джем);
        }
        return всё;
    }

    /** торт на столе пекаря — ножом из мешка на куски (не сидя), куски подобрать */
    private static List<ItemStack> нарезать(ServerLevel мир, BoryaEntity who, BlockPos п) {
        List<ItemStack> всё = new ArrayList<>();
        BlockPos верх = п.above();
        TagKey<Item> ножи = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("bakery", "knives"));
        if (!(who.bag() instanceof SimpleContainer мешок)) return всё;
        int нож = -1;
        for (int i = 0; i < мешок.getContainerSize(); i++) if (мешок.getItem(i).is(ножи)) { нож = i; break; }
        if (нож < 0) { McFriend.LOGGER.info("Боря: кухня — нечем резать торт (нет ножа)"); return всё; }
        Set<Integer> лежали = лежат(мир, верх);
        FakePlayer р = рука(мир, who);
        BlockHitResult куда = new BlockHitResult(Vec3.atCenterOf(верх).add(0, 0.2, 0), ВЕРХ, верх, false);
        for (int k = 0; k < 6 && мир.getBlockState(верх).getBlock().getClass().getName().endsWith("PieBlock"); k++) {
            ItemStack инструмент = мешок.getItem(нож);
            р.setItemInHand(InteractionHand.MAIN_HAND, инструмент);
            try {
                мир.getBlockState(верх).useItemOn(инструмент, мир, р, InteractionHand.MAIN_HAND, куда);
            } catch (RuntimeException e) {
                McFriend.LOGGER.info("Боря: кухня — торт не режется: {}", e.toString());
                break;
            } finally {
                мешок.setItem(нож, р.getMainHandItem());
                р.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
        }
        подобрать(мир, who, верх, лежали, всё);
        if (!всё.isEmpty()) ПОРЕЗАЛ++;
        return всё;
    }

    private static void вернуть(ServerLevel мир, BoryaEntity who, ItemStack s) {
        ItemStack о = who.bag() instanceof SimpleContainer м ? м.addItem(s) : s;
        if (!о.isEmpty()) Block.popResource(мир, who.blockPosition(), о);
    }
}
