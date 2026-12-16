package net.donila.friend.entity;

import net.minecraft.util.Prediction;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;

/**
 * Навык «Мешок нараспашку» (ветка Бори, место 3,2). В выживании Shift+удар по Боре открывает его мешок:
 * смотреть можно всё; щелчок по вещи в общем мешке — просьба. Боря отдаёт, если вещь ему не нужна,
 * и отказывает своей фразой, если нужна: снаряжение (рука, броня, инструменты, запасные, блоки),
 * материалы для крафта при навыке «Добыча» (брёвна, доски, палки, булыжник, железо, уголь, саженцы),
 * еда, когда он голоден. Класть в мешок через окно нельзя — подарки кидают (Q).
 * Решение пользователя 7 декабря: «можно смотреть и просить, но Боря может отказать, если ему что-то надо».
 * Отметка 7 (10.12): железо и уголь больше не «нужны» целиком — считает по раскладу железных вещей (ЖелезоПоПросьбе),
 * лишнее и данное тобой отдаёт, в том числе частью стопки.
 */
public final class МешокНараспашку {
    public static final String НАВЫК = "мешок1";
    static final double БЛИЖЕ = 8.0;
    private static final Map<Player, Long> СКАЗАЛ = new WeakHashMap<>();
    private static Field чей;

    private МешокНараспашку() {
    }

    public static boolean открыт() {
        return OpenSkills.открыт("borya", НАВЫК);
    }

    /** Можно ли игроку держать окно открытым (выживание с навыком, ближе 8 бл). */
    public static boolean можноСмотреть(Player игрок, BoryaEntity боря) {
        return боря != null && боря.isAlive() && открыт() && игрок.distanceToSqr(боря) <= БЛИЖЕ * БЛИЖЕ;
    }

    public static BoryaEntity чей(BoryaBag окно) {
        try {
            if (чей == null) {
                Field f = BoryaBag.class.getDeclaredField("чей");
                f.setAccessible(true);
                чей = f;
            }
            return (BoryaEntity)чей.get(окно);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /**
     * Щелчок в окне мешка в выживании. true — щелчок обработан здесь (ванильный не выполнять).
     * Ячейки окна: 0–26 общий мешок, дальше рука, броня, инструменты, блоки, запасные; после БОРИНЫХ — инвентарь игрока.
     */
    public static boolean щелчок(BoryaBag окно, int ячейка, Player игрок, boolean кладёт) {
        if (игрок.getAbilities().instabuild) return false;
        // «Мешок побольше» (10.12): новые ячейки мешка (44–52) стоят в окне после твоего инвентаря — щелчок по ним как по общему мешку.
        int доп = ячейка >= 0 && ячейка < окно.slots.size() ? ЯчейкаПобольше.вМешке(окно.getSlot(ячейка)) : -1;
        if (доп < 0 && (ячейка < 0 || ячейка >= BoryaBag.БОРИНЫХ)) {
            return false; // свой инвентарь — как обычно
        }
        BoryaEntity боря = чей(окно);
        if (боря == null || игрок.level().isClientSide()) return true;
        if (кладёт || !окно.getCarried().isEmpty()) {
            сказать(игрок, боря, "Не клади, лучше кинь мне — я тогда пойму, что это подарок.");
            return true;
        }
        if (доп < 0 && ячейка >= BoryaBag.МЕШОК) {
            // Живая игра 08.12: деревянные запасные при железных — отдаёт худшую из пары «основная/запасная».
            Slot место = окно.getSlot(ячейка);
            Container его = боря.bag();
            if (место != null && место.container == его) {
                int i = место.getContainerSlot();
                int пара = МешокБори.запасная(i) >= 0 ? МешокБори.запасная(i) : МешокБори.главная(i);
                ItemStack вещь = его.getItem(i);
                if (!вещь.isEmpty() && пара >= 0 && неХуже(его.getItem(пара), вещь)) {
                    ItemStack отдал = его.removeItemNoUpdate(i);
                    его.setChanged();
                    if (боря.bag() instanceof МешокБори м) м.прибрать();
                    if (!игрок.getInventory().add(отдал)) игрок.drop(отдал, false, Prediction.SERVER_ONLY);
                    сказать(игрок, боря, "Бери, у меня такой же получше есть.");
                    McFriend.LOGGER.info("Боря: мешок — отдал старый инструмент {} (есть не хуже: {})", id(отдал), id(его.getItem(пара)));
                    return true;
                }
                if (!вещь.isEmpty() && МешокБори.главная(i) >= 0) {
                    сказать(игрок, боря, "Это запасной — если основной сломается, без него никак.");
                    return true;
                }
            }
            сказать(игрок, боря, "Это моё снаряжение, без него никак.");
            return true;
        }
        Container мешок = боря.bag();
        if (доп >= 0) ячейка = доп;
        ItemStack вещь = мешок.getItem(ячейка);
        if (вещь.isEmpty()) return true;
        String вид = id(вещь);
        int всего = вещь.getCount();
        int можно = всего;
        String зачем;
        if (ЖелезоПоПросьбе.железо(вещь)) {
            // Отметка 7 (10.12): железо и уголь — только то, что нужно на его железные вещи; данное тобой — отдаёт. — агент marks
            можно = ЖелезоПоПросьбе.можноОтдать(боря, ячейка, вещь, игрок);
            зачем = можно <= 0 ? ЖелезоПоПросьбе.зачем(боря) : null;
        } else {
            зачем = нужно(боря, вещь);
        }
        if (зачем != null) {
            сказать(игрок, боря, зачем);
            McFriend.LOGGER.info("Боря: мешок — не отдал {} ×{}: {}", вид, всего, зачем);
            return true;
        }
        ItemStack отдал = можно >= всего ? мешок.removeItemNoUpdate(ячейка) : мешок.removeItem(ячейка, можно);
        int сколько = отдал.getCount();
        String что = отдал.getHoverName().getString(); // до add: тот обнуляет стопку
        мешок.setChanged();
        if (!игрок.getInventory().add(отдал)) игрок.drop(отдал, false, Prediction.SERVER_ONLY);
        // Живая игра 12.12: голое «Держи.» звучало «в пространство» и было непонятно, что отдал и кому. — агент реплик
        сказать(игрок, боря, сколько < всего ? "Держи " + что + ", " + сколько + " шт. Остальное мне самому нужно." : "Держи, это тебе: " + что + ".");
        McFriend.LOGGER.info("Боря: мешок — отдал {} ×{} из {}", вид, сколько, всего);
        return true;
    }

    /** null — можно отдать; иначе фраза отказа. */
    static String нужно(BoryaEntity боря, ItemStack вещь) {
        String id = id(вещь);
        if (вещь.get(DataComponents.FOOD) != null && боря.meters().value("сытость") < 5.0) {
            return "Я сам голодный, еду не отдам.";
        }
        if (OpenSkills.добыча()) {
            if (id.endsWith("_log") || id.endsWith("_wood") || id.endsWith("_stem") || id.endsWith("_planks") || id.equals("stick")) {
                return "Дерево мне на инструменты нужно.";
            }
            if (id.equals("cobblestone") || id.equals("cobbled_deepslate") || id.equals("blackstone")) {
                return "Камень мне нужен — на инструменты и печку.";
            }
        }
        if (id.endsWith("_sapling")) {
            return "Саженцы я для рощи берегу.";
        }
        return null;
    }

    /** Ступень материала: дерево 1, камень/золото 2, железо 3, алмаз 4, незерит 5; не инструмент — 0. */
    static int ступень(ItemStack s) {
        String id = id(s);
        if (id.startsWith("netherite_")) return 5;
        if (id.startsWith("diamond_")) return 4;
        if (id.startsWith("iron_")) return 3;
        if (id.startsWith("stone_") || id.startsWith("golden_")) return 2;
        if (id.startsWith("wooden_")) return 1;
        return 0;
    }

    /** Та же вещь (кирка к кирке, меч к мечу…) и не хуже по материалу и не на последнем издыхании. */
    static boolean неХуже(ItemStack другой, ItemStack этот) {
        if (другой.isEmpty() || этот.isEmpty()) return false;
        String а = id(другой), б = id(этот);
        String видА = а.substring(а.indexOf('_') + 1), видБ = б.substring(б.indexOf('_') + 1);
        if (а.equals(б)) return другой.getDamageValue() <= этот.getDamageValue();
        if (!видА.equals(видБ) || ступень(другой) == 0 || ступень(этот) == 0) return false;
        boolean живой = !другой.isDamageableItem() || другой.getDamageValue() < другой.getMaxDamage() * 0.8;
        return ступень(другой) >= ступень(этот) && живой;
    }

    static String id(ItemStack вещь) {
        return BuiltInRegistries.ITEM.getKey(вещь.getItem()).getPath();
    }

    private static void сказать(Player игрок, BoryaEntity боря, String фраза) {
        long сейчас = игрок.level().getGameTime();
        Long было = СКАЗАЛ.get(игрок);
        if (было != null && сейчас - было < 30L) return; // щёлкаешь подряд — не тараторит на каждую вещь
        СКАЗАЛ.put(игрок, сейчас);
        // Ответ на твою просьбу в окне мешка — тебе (повернётся и скажет тебе), а не «в пространство»; подпись — его имя. — агент реплик, 12.12
        List<Lines.Кусок> куски = new ArrayList<>();
        for (String кусок : фраза.split("(?<=[.!?])\\s+")) if (!кусок.isBlank()) куски.add(new Lines.Кусок(кусок, 0, "спокойно"));
        боря.bubble().сказать(new Lines.Фраза(куски, 0, "спокойно", Set.of("тебе")), игрок);
        игрок.sendOverlayMessage(Component.literal("§7" + боря.getName().getString() + ": " + фраза + "§r"));
    }
}
