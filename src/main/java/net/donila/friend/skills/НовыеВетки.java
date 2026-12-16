package net.donila.friend.skills;

import net.donila.friend.port.Порт26;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;

/**
 * Основа новых веток (решения 07.12, ДИЗАЙН-НАВЫКИ.md §5): Садовничество (garden), Животноводство (herd), Дружба (friend).
 * Ветка открывается за очко Бори (узлы «сад», «стадо», «дружба»). При открытии — уровень 1 и одно очко.
 * Дальше опыт: сад — за урожай, дружба — за время вместе. Уровни 1–10, каждый уровень = очко.
 * Узлы без поведения видны, но взять их нельзя («Скоро») — очко не сгорит впустую.
 * Хранение — WorldSkills.ветки (снимок по сети уходит вместе со всем остальным).
 */
public final class НовыеВетки {
    public static final List<String> ВЕТКИ = List.of("garden", "herd", "friend");
    /** Узел ветки Бори, который открывает ветку. */
    public static final Map<String, String> УЗЕЛ_БОРИ = Map.of("garden", "сад", "herd", "стадо", "friend", "дружба");
    /** Цена следующего уровня (после 1-го). 10.12: было {20,30,40,54,70,90,115,145,180} = 744 до 10-го, стало 271 (~4–6 ч работы в ветке).
     *  Каждая цена не больше старой: уровни после обновления не падают, накопленный опыт остаётся. */
    static final int[] ЦЕНЫ = {10, 14, 18, 23, 28, 34, 40, 48, 56};
    /** Что нужно сначала: узел → предыдущий (в той же ветке). */
    static final Map<String, String> НУЖНО = new LinkedHashMap<>();
    /** Узлы, у которых уже есть поведение. Остальные — «Скоро». */
    public static final Set<String> СДЕЛАНО = Set.of("garden.урожай", "friend.встречает", "herd.куры", "garden.посадка", "herd.коровы", "herd.свиньи", "garden.мука", "friend.делится", "friend.подарки", "garden.тыквы", "garden.тростник", "garden.ягоды", "garden.яблоки", "herd.стрижка", "herd.дойка", "herd.лошади", "herd.всундук", "friend.свисток", "garden.роща", "garden.пекарь", "garden.повар", "herd.поводок", "herd.загон", "herd.пастух", "friend.лучший", "friend.прикрывает", "friend.сторож");

    static {
        String[][] п = {
            {"garden.посадка", "урожай"}, {"garden.мука", "посадка"}, {"garden.тыквы", "мука"}, {"garden.тростник", "тыквы"},
            {"garden.ягоды", "урожай"}, {"garden.яблоки", "ягоды"}, {"garden.роща", "яблоки"}, {"garden.пекарь", "урожай"}, {"garden.повар", "пекарь"},
            {"herd.коровы", "куры"}, {"herd.свиньи", "коровы"}, {"herd.лошади", "свиньи"}, {"herd.стрижка", "коровы"}, {"herd.дойка", "коровы"},
            {"herd.всундук", "стрижка"}, {"herd.поводок", "коровы"}, {"herd.загон", "поводок"}, {"herd.пастух", "загон"},
            {"friend.делится", "встречает"}, {"friend.подарки", "делится"}, {"friend.свисток", "подарки"}, {"friend.лучший", "свисток"},
            {"friend.прикрывает", "встречает"}, {"friend.сторож", "прикрывает"}};
        for (String[] x : п) НУЖНО.put(x[0], x[1]);
    }

    private НовыеВетки() {}

    public static boolean наша(String ветка) { return ВЕТКИ.contains(ветка); }

    public static boolean открыта(String ветка) {
        String у = УЗЕЛ_БОРИ.get(ветка);
        return у != null && OpenSkills.открыт("borya", у);
    }

    private static int[] з(String ветка) {
        return WorldSkills.get().ветки.computeIfAbsent(ветка, к -> new int[4]);
    }

    /** Сервер: ветку только что открыли за очко Бори — уровень 1. */
    static void открылась(String ветка) {
        int[] з = з(ветка);
        if (з[0] < 1) { з[0] = 1; з[1] = 0; }
        WorldSkills.get().изменено();
        McFriend.LOGGER.info("Боря: навыки — открыта ветка {}", ветка);
    }

    public static int уровень(String ветка) { return открыта(ветка) ? Math.max(1, з(ветка)[0]) : 0; }

    static int цена(int уровень) { return уровень < 1 || уровень > ЦЕНЫ.length ? Integer.MAX_VALUE : ЦЕНЫ[уровень - 1]; }

    /** Узлов в ветке (с корнем). 11.12: уровней не больше, чем узлов, — иначе лишние очки копятся (у Дружбы 7 узлов). */
    public static int узлов(String ветка) {
        int k = 0;
        for (String у : СДЕЛАНО) if (у.startsWith(ветка + ".")) k++;
        return Math.max(1, k);
    }

    /** Цена следующего уровня этой ветки; на последнем — MAX. */
    static int цена(String ветка, int уровень) { return уровень >= Math.min(последний(), узлов(ветка)) ? Integer.MAX_VALUE : цена(уровень); }

    public static float доля(String ветка) {
        if (!открыта(ветка)) return 0f;
        int[] з = з(ветка);
        int ц = цена(ветка, уровень(ветка));
        return ц == Integer.MAX_VALUE ? 1f : Math.min(1f, (float) з[1] / ц);
    }

    /** Опыт внутри текущего уровня и цена следующего (0, если уровень последний) — для окна навыков. */
    public static int опытСейчас(String ветка) { return открыта(ветка) ? Math.max(0, з(ветка)[1]) : 0; }

    public static int ценаСейчас(String ветка) { int ц = цена(ветка, уровень(ветка)); return ц == Integer.MAX_VALUE ? 0 : ц; }

    public static int последний() { return ЦЕНЫ.length + 1; }

    public static int очки(String ветка) { return Math.max(0, Math.min(уровень(ветка), узлов(ветка)) - з(ветка)[2]); }

    /** Сервер: опыт ветке. Вернёт новый уровень, если поднялся, иначе 0. */
    public static synchronized int опыт(String ветка, int сколько, String за) {
        if (!открыта(ветка) || сколько <= 0) return 0;
        // привычки: любимое дело хозяина — опыта больше
        if (ветка.equals("garden")) сколько = net.donila.friend.task.Привычки.опыт(net.donila.friend.task.Привычки.Дело.ОГОРОД, сколько);
        else if (ветка.equals("herd")) сколько = net.donila.friend.task.Привычки.опыт(net.donila.friend.task.Привычки.Дело.ФЕРМА, сколько);
        int[] з = з(ветка);
        if (з[0] < 1) з[0] = 1;
        з[1] += сколько;
        int поднялся = 0;
        while (з[1] >= цена(ветка, з[0])) { з[1] -= цена(ветка, з[0]); з[0]++; поднялся = з[0]; }
        if (цена(ветка, з[0]) == Integer.MAX_VALUE) з[1] = 0;
        WorldSkills.get().изменено();
        if (поднялся > 0) McFriend.LOGGER.info("Боря: навыки — {}: уровень {} (за {})", ветка, поднялся, за);
        if (поднялся > 0 && очки(ветка) > 0 && естьЧтоВзять(ветка)) сообщить(ветка, поднялся);
        return поднялся;
    }

    public static boolean доступен(String ветка, String id) {
        if (!открыта(ветка) || OpenSkills.открыт(ветка, id)) return false;
        if (!СДЕЛАНО.contains(ветка + "." + id)) return false;
        String пред = НУЖНО.get(ветка + "." + id);
        return пред == null || OpenSkills.открыт(ветка, пред);
    }

    public static boolean скоро(String ветка, String id) { return !СДЕЛАНО.contains(ветка + "." + id); }

    public static String нужноСначала(String ветка, String id) { return НУЖНО.get(ветка + "." + id); }

    public static synchronized boolean взять(String ветка, String id) {
        НавыкиСеть.сКлиента("ветка.взять", ветка, id);
        if (очки(ветка) <= 0 || !доступен(ветка, id)) return false;
        з(ветка)[2]++;
        OpenSkills.открыть(ветка, id);
        WorldSkills.get().изменено();
        return true;
    }

    /** Ступень на главном экране (1–5) — по уровню. */
    public static int ступень(String ветка) { return Math.max(1, Math.min(5, 1 + (уровень(ветка) - 1) / 2)); }

    public static boolean естьНаЧтоПотратить() {
        for (String в : ВЕТКИ) {
            if (очки(в) <= 0) continue;
            for (String у : СДЕЛАНО) if (у.startsWith(в + ".") && доступен(в, у.substring(в.length() + 1))) return true;
        }
        return false;
    }

    /** Есть ли в ветке узел, который можно взять прямо сейчас. */
    public static boolean естьЧтоВзять(String ветка) {
        for (String полный : СДЕЛАНО) {
            if (полный.startsWith(ветка + ".") && доступен(ветка, полный.substring(ветка.length() + 1))) return true;
        }
        return false;
    }

    /**
     * Новый уровень новой ветки (сад, стадо, дружба) — как у ветки Бори: строка над хотбаром, звук и чат
     * «новое очко … открой окно навыков». Раньше уровень писался только в лог, и игрок не знал про очки
     * (живая игра 12.12: дружба 7 и сад 5 с неистраченными очками). Шлём хозяину навыков, без хозяина — всем.
     */
    static void сообщить(String ветка, int уровень) {
        net.minecraft.server.MinecraftServer с = WorldSkills.сервер();
        if (с == null) return;
        String имя = switch (ветка) { case "garden" -> "Садовничество"; case "herd" -> "Животноводство"; case "friend" -> "Дружба"; default -> ветка; };
        int очков = очки(ветка);
        java.util.UUID чьи = net.donila.friend.entity.Хозяева.навыкиЧьи();
        Runnable послать = () -> {
            for (net.minecraft.server.level.ServerPlayer игрок : с.getPlayerList().getPlayers()) {
                if (чьи != null && !чьи.equals(игрок.getUUID())) continue;
                игрок.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Боря: «" + имя + "» — уровень " + уровень + ", новое очко навыков"));
                Порт26.playNotifySound(игрок, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.0f);
                игрок.sendSystemMessage(net.minecraft.network.chat.Component.translatable("mcfriend.branch.point_chat", имя, уровень, очков, net.minecraft.network.chat.Component.keybind("key.mcfriend.skills")).withStyle(net.minecraft.ChatFormatting.YELLOW));
            }
        };
        с.execute(послать);
    }
}
