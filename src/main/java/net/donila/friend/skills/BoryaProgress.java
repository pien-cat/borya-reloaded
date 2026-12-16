package net.donila.friend.skills;

import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Замена класса целиком (выпуск 1 навыков, 7 декабря). Отличия от беты:
 *  - за очко можно взять новые узлы ветки Бори: «ловк», «выносл1», «выносл2» (выносл2 — после выносл1), «мешок1»;
 *  - «вместе быстрее»: пока игрок ближе 32 бл к Боре, время для очков Бори идёт ×1.25.
 * Новая кривая очков (10.12): k-е очко стоит (4 + k) минут игры, а не 5·k. Все 18 узлов — ~4 ч вместо ~14 ч.
 * Новая цена любого очка не больше старой, поэтому уже заработанные очки после обновления не пропадают (только прибавляются).
 */
public final class BoryaProgress {
    static final double ВМЕСТЕ = 1.25;
    static final double ВМЕСТЕ_БЛИЖЕ = 32.0;
    private static final java.util.Map<java.util.UUID, Boolean> ВМЕСТЕ_С = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<java.util.UUID, Double> ДРОБЬ = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.UUID НИЧЕЙ = new java.util.UUID(0L, 0L);
    static final long ШАГ = 6000L;
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    private static final String[] ЗА_ОЧКО = new String[]{"и1", "и2", "и3", "и4", "и5", "бой", "шахта", "добыча", "ловк", "выносл1", "выносл2", "мешок1", "дружба", "сад", "стадо", "выносл3", "мешок3", "мешок2"};
    /** Пятый ряд ветки Бори (решение 09.12): видны, но ещё не сделаны. 10.12: «Мешок побольше» сделан — пусто. */
    public static final java.util.Set<String> СКОРО = java.util.Set.of();

    private BoryaProgress() {
    }

    /** Сколько тиков «прожито» нужно на n очков всего: Σ(4 + k) минут = 4n + n(n+1)/2 минут (минута = 1200 тиков). Было 6000·n(n+1)/2. */
    public static long нужно(int очков) {
        return 1200L * (4L * (long)очков + (long)очков * (long)(очков + 1) / 2L);
    }

    /** Сколько тиков осталось до следующего очка (для окна навыков). */
    /** Все очки ветки заработаны — новых не будет. */
    public static boolean всеОчки() {
        return BoryaProgress.заработано() >= ЗА_ОЧКО.length;
    }

    public static long доОчка() {
        if (BoryaProgress.всеОчки()) return 0L;
        long прожито = Math.max(0L, WorldSkills.get().прожито);
        return Math.max(0L, BoryaProgress.нужно(BoryaProgress.заработано() + 1) - прожито);
    }

    public static void боряЕсть(ServerLevel мир) {
        WorldSkills п = WorldSkills.get();
        if (СТЕНД || п.прожито >= 0L) {
            return;
        }
        п.прожито = 0L;
        п.часыБыли = мир.getOverworldClockTime();
        п.изменено();
    }

    /** Мультиплеер, срез 3: очки Бори у каждого хозяина свои; без хозяев — как раньше (общие). */
    static void тик(ServerLevel мир) {
        java.util.Set<java.util.UUID> хозяева = net.donila.friend.entity.Появление.память(мир.getServer()).хозяева();
        if (хозяева.isEmpty()) {
            BoryaProgress.тикОдин(мир, null);
            return;
        }
        for (java.util.UUID кто : хозяева) net.donila.friend.entity.Хозяева.дляНавыков(кто, () -> BoryaProgress.тикОдин(мир, кто));
    }

    private static void тикОдин(ServerLevel мир, java.util.UUID кто) {
        java.util.UUID ключ = кто == null ? НИЧЕЙ : кто;
        WorldSkills п = WorldSkills.get();
        if (п.прожито < 0L) {
            return;
        }
        long часы = мир.getOverworldClockTime();
        long прошло = часы - п.часыБыли;
        п.часыБыли = часы;
        if (мир.getGameTime() % 20L == 0L) {
            ВМЕСТЕ_С.put(ключ, BoryaProgress.рядом(мир, кто));
        }
        if (мир.getGameTime() % 1200L == 0L && ВМЕСТЕ_С.getOrDefault(ключ, false)) {
            НовыеВетки.опыт("friend", 1, "минута вместе"); // Дружба: минута рядом = 1 опыта (09.12)
        }
        if (прошло > 0L) {
            long добавить = прошло;
            if (ВМЕСТЕ_С.getOrDefault(ключ, false) && прошло < 200L) { // большие скачки (сон, /time) — без бонуса
                double дробь = ДРОБЬ.getOrDefault(ключ, 0.0) + прошло * (ВМЕСТЕ - 1.0);
                long целых = (long)дробь;
                ДРОБЬ.put(ключ, дробь - целых);
                добавить += целых;
            }
            п.прожито += добавить;
            п.изменено();
        }
    }

    /** Игрок рядом с Борей (ближе 32 бл), оба живы. */
    static boolean рядом(ServerLevel мир, java.util.UUID кто) {
        for (ServerPlayer ты : мир.players()) {
            if (!ты.isAlive() || ты.isSpectator()) continue;
            if (кто != null && !кто.equals(ты.getUUID())) continue;
            if (!мир.getEntitiesOfClass(BoryaEntity.class, ты.getBoundingBox().inflate(ВМЕСТЕ_БЛИЖЕ), б -> б.isAlive() && (кто == null || кто.equals(net.donila.friend.entity.Хозяева.хозяин(б)))).isEmpty()) return true;
        }
        return false;
    }

    public static boolean вместе() {
        java.util.UUID кто = net.donila.friend.entity.Хозяева.навыкиЧьи();
        if (кто == null && WorldSkills.первый() != null) кто = WorldSkills.первый();
        return ВМЕСТЕ_С.getOrDefault(кто == null ? НИЧЕЙ : кто, false);
    }

    public static void часыСдвинули(ServerLevel мир) {
        WorldSkills п = WorldSkills.get();
        if (п.прожито >= 0L) {
            п.часыБыли = мир.getOverworldClockTime();
            п.изменено();
        }
    }

    public static int заработано() {
        long прожито = WorldSkills.get().прожито;
        int очков = 0;
        // 11.12: очков не больше, чем узлов в ветке, — когда всё взято, больше не копятся
        while (очков < ЗА_ОЧКО.length && прожито >= BoryaProgress.нужно(очков + 1)) {
            ++очков;
        }
        return очков;
    }

    public static float доля() {
        long прожито = WorldSkills.get().прожито;
        if (BoryaProgress.всеОчки()) return 1.0f;
        if (прожито <= 0L) {
            return 0.0f;
        }
        long было = BoryaProgress.нужно(BoryaProgress.заработано());
        return (float)(прожито - было) / (float)(BoryaProgress.нужно(BoryaProgress.заработано() + 1) - было);
    }

    public static int очки() {
        return Math.max(0, BoryaProgress.заработано() - WorldSkills.get().очкиБориВзято);
    }

    public static boolean естьЧтоВзять() {
        for (String id : ЗА_ОЧКО) {
            if (!BoryaProgress.доступен(id)) continue;
            return true;
        }
        return false;
    }

    public static boolean естьНаЧтоПотратить() {
        return BoryaProgress.очки() > 0 && BoryaProgress.естьЧтоВзять();
    }

    public static boolean доступен(String id) {
        if (OpenSkills.открыт("borya", id)) {
            return false;
        }
        if (id.length() == 2 && id.charAt(0) == '\u0438' && Character.isDigit(id.charAt(1))) {
            int ст = id.charAt(1) - 48;
            return ст == 1 || OpenSkills.открыт("borya", "и" + (ст - 1));
        }
        if (id.equals("выносл2")) {
            return OpenSkills.открыт("borya", "выносл1");
        }
        if (id.equals("выносл3")) {
            return OpenSkills.открыт("borya", "выносл2");
        }
        if (СКОРО.contains(id)) {
            return false;
        }
        return true;
    }

    public static synchronized boolean взять(String id) {
        НавыкиСеть.сКлиента("borya.взять", id, ""); // карточка 304
        if (BoryaProgress.очки() <= 0 || !BoryaProgress.доступен(id)) {
            return false;
        }
        WorldSkills п = WorldSkills.get();
        ++п.очкиБориВзято;
        OpenSkills.открыть("borya", id);
        for (var в : НовыеВетки.УЗЕЛ_БОРИ.entrySet()) if (в.getValue().equals(id)) НовыеВетки.открылась(в.getKey());
        п.изменено();
        return true;
    }

    public static synchronized int новоеОчко() {
        WorldSkills п = WorldSkills.get();
        int заработано = BoryaProgress.заработано();
        if (заработано <= п.очкиБориПоказано) {
            return 0;
        }
        п.очкиБориПоказано = заработано;
        п.изменено();
        return заработано;
    }
}

