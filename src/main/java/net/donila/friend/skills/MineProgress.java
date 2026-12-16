/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.WorldSkills;

public final class MineProgress {
    public static final int[] НУЖНО = new int[]{1, 2, 4, 7};
    /** 10.12: было {30,40,54,72,96,128,170,226,300} = 1116 опыта до 10-го уровня, стало 294. Цены не выше старых — уровни не падают. */
    private static final int[] ЦЕНЫ = new int[]{12, 15, 19, 24, 30, 36, 44, 52, 62, 72, 84, 96};
    /** 11.12: окно «Шахта» как у остальных веток и три новых узла (факелы, огнеупор, талисман) — уровней 13, по очку на узел.
     *  Узел → {ряд, ступень}. Ряд 0 — удача, 1 — кирки, 2 — сам/находки, 3 — без цепочек. */
    public static final java.util.Map<String, int[]> УЗЛЫ = new java.util.LinkedHashMap<>();
    static {
        String[] ид = {"удача1", "удача2", "удача3", "к1", "к2", "к3", "к4", "к5", "сам", "находки", "факелы", "огнеупор", "талисман"};
        int[][] где = {{0,3},{0,4},{0,5},{1,1},{1,2},{1,3},{1,4},{1,5},{2,3},{2,4},{3,2},{3,3},{3,4}};
        for (int i = 0; i < ид.length; i++) УЗЛЫ.put(ид[i], где[i]);
    }

    public static String нужен(String id) {
        if (id.equals("сам")) return "к3";
        int[] г = УЗЛЫ.get(id);
        if (г == null || г[0] == 3) return null;
        for (var е : УЗЛЫ.entrySet()) if (е.getValue()[0] == г[0] && е.getValue()[1] == г[1] - 1) return е.getKey();
        return null;
    }

    static int взятоДо(int ст) {
        int k = 0;
        for (var е : УЗЛЫ.entrySet()) if (е.getValue()[1] <= ст && взят(е.getKey())) k++;
        return k;
    }

    /** Сколько ещё взять левее, чтобы открылась ступень ст (0 — открыта). Пороги НУЖНО: 1, 2, 4, 7 — как в бете. */
    public static int доСтупени(int ст) {
        int надо = 0;
        for (int с = 1; с < ст && с <= НУЖНО.length; с++) надо = Math.max(надо, НУЖНО[с - 1] - взятоДо(с));
        return надо;
    }

    public static boolean доступен(String id) {
        if (!УЗЛЫ.containsKey(id) || КИРКА.equals(id) || взят(id)) return false;
        String п = нужен(id);
        if (п != null && !взят(п)) return false;
        return доСтупени(УЗЛЫ.get(id)[1]) == 0;
    }
    public static final int ПОСЛЕДНИЙ = ЦЕНЫ.length + 1;
    public static final String КИРКА = "к1";
    public static final String КАМЕННАЯ = "к2";
    public static final long ПЕРВОЕ_ЖДЁТ_МС = 30000L;
    public static final long ПЕРВОЕ_БЕЗ_ОКНА_МС = 120000L;

    private MineProgress() {
    }

    public static int очки() {
        return Math.max(0, WorldSkills.get().очкиШахты);
    }

    public static int уровень() {
        return Math.max(0, WorldSkills.get().уровеньШахты);
    }

    public static int опыт() {
        return Math.max(0, WorldSkills.get().опытШахты);
    }

    public static int нужноОпыта() {
        int у = MineProgress.уровень();
        return у >= ПОСЛЕДНИЙ ? 0 : ЦЕНЫ[Math.max(0, у - 1)];
    }

    public static float доля() {
        int нужно = MineProgress.нужноОпыта();
        return нужно <= 0 ? 1.0f : Math.min(1.0f, (float)MineProgress.опыт() / (float)нужно);
    }

    public static boolean взят(String id) {
        return OpenSkills.открыт("mine", id);
    }

    public static boolean естьНаЧтоПотратить() {
        return MineProgress.очки() > 0 && OpenSkills.шахта();
    }

    public static boolean скоро(String id) {
        return false; // «Находки» сделаны (task/Находки), 09.12
    }

    public static synchronized boolean взять(String id) {
        НавыкиСеть.сКлиента("mine.взять", id, ""); // карточка 304
        WorldSkills н = WorldSkills.get();
        if (MineProgress.скоро(id) || н.очкиШахты <= 0 || !MineProgress.доступен(id)) {
            return false;
        }
        --н.очкиШахты;
        OpenSkills.открыть("mine", id);
        н.изменено();
        return true;
    }

    public static synchronized int добавитьОпыт(int сколько) {
        WorldSkills н = WorldSkills.get();
        if (н.уровеньШахты >= ПОСЛЕДНИЙ || сколько <= 0) {
            return 0;
        }
        сколько = net.donila.friend.task.Привычки.опыт(net.donila.friend.task.Привычки.Дело.ШАХТА, сколько);  // любимое — больше
        int был = н.уровеньШахты;
        н.опытШахты += сколько;
        MineProgress.поднять(н);
        н.изменено();
        return н.уровеньШахты > был ? н.уровеньШахты : 0;
    }

    private static void поднять(WorldSkills н) {
        while (н.уровеньШахты >= 1 && н.уровеньШахты < ПОСЛЕДНИЙ && н.опытШахты >= ЦЕНЫ[н.уровеньШахты - 1]) {
            н.опытШахты -= ЦЕНЫ[н.уровеньШахты - 1];
            ++н.уровеньШахты;
            ++н.очкиШахты;
        }
        if (н.уровеньШахты >= ПОСЛЕДНИЙ) {
            н.опытШахты = 0;
        }
    }

    public static synchronized void плюсУровень() {
        WorldSkills н = WorldSkills.get();
        if (н.уровеньШахты >= ПОСЛЕДНИЙ) {
            return;
        }
        if (н.уровеньШахты == 0) {
            н.уровеньШахты = 1;
            OpenSkills.открыть("mine", КИРКА);
        } else {
            ++н.уровеньШахты;
            ++н.очкиШахты;
        }
        MineProgress.поднять(н);
        н.изменено();
    }

    public static synchronized void сброс() {
        WorldSkills н = WorldSkills.get();
        OpenSkills.закрытьВетку("mine");
        н.очкиШахты = 0;
        н.уровеньШахты = 0;
        н.опытШахты = 0;
        н.стенкиШахтыПоказаны = null;
        н.узлыШахтыПоказаны = null;
        н.ступеньШахтыПоказана = null;
        н.киркаШахтыПоказана = false;
        н.вместеВШахте = 0L;
        н.рудыУчёбы = List.of();
        н.первыйУголь = false;
        н.первоеЖелезо = false;
        н.первыйЛазурит = false;
        н.первыеРуды = List.of();
        н.изменено();
    }

    /** Ступень на главном экране (1–5): самая правая открытая — по взятым (11.12). */
    public static int ступень() {
        int ст = 1;
        while (ст < 5 && доСтупени(ст + 1) == 0) ст++;
        return ст;
    }

    public static int показаннаяСтупень() {
        Integer п = WorldSkills.get().ступеньШахтыПоказана;
        return п == null ? 1 : п;
    }

    public static synchronized void показатьСтупень(int n) {
        WorldSkills н = WorldSkills.get();
        н.ступеньШахтыПоказана = n;
        н.изменено();
    }

    public static List<Integer> показСтенки() {
        return WorldSkills.get().стенкиШахтыПоказаны;
    }

    public static List<String> показУзлы() {
        return WorldSkills.get().узлыШахтыПоказаны;
    }

    public static synchronized void показать(List<Integer> стенки, List<String> узлы) {
        НавыкиСеть.сКлиента("mine.показать", НавыкиСеть.через(стенки), НавыкиСеть.через(узлы));
        WorldSkills н = WorldSkills.get();
        н.стенкиШахтыПоказаны = List.copyOf(стенки);
        н.узлыШахтыПоказаны = List.copyOf(узлы);
        н.изменено();
    }

    public static boolean киркаПоказана() {
        return WorldSkills.get().киркаШахтыПоказана;
    }

    public static synchronized void ждатьПервоеКопание() {
        WorldSkills н = WorldSkills.get();
        н.первоеКопаниеЖдёт = true;
        н.окноШахтыОткрылосьМс = 0L;
        н.вернулсяВИгру = false;
        н.первоеКопаниеЖдётСМс = System.currentTimeMillis();
        н.изменено();
    }

    public static boolean первоеКопаниеМожно() {
        WorldSkills н = WorldSkills.get();
        if (!н.первоеКопаниеЖдёт) {
            return true;
        }
        long сейчас = System.currentTimeMillis();
        if (н.первоеКопаниеЖдётСМс == 0L) {
            н.первоеКопаниеЖдётСМс = сейчас;
        }
        if (н.окноШахтыОткрылосьМс > 0L) {
            return н.вернулсяВИгру || сейчас - н.окноШахтыОткрылосьМс >= 30000L;
        }
        return сейчас - н.первоеКопаниеЖдётСМс >= 120000L;
    }

    public static synchronized void первоеКопаниеБыло() {
        WorldSkills н = WorldSkills.get();
        if (н.первоеКопаниеЖдёт) {
            н.первоеКопаниеЖдёт = false;
            н.изменено();
        }
    }

    public static void окноШахтыОткрылось() {
        НавыкиСеть.сКлиента("mine.окно", "", "");
        WorldSkills н = WorldSkills.get();
        if (н != null && н.первоеКопаниеЖдёт) {
            н.окноШахтыОткрылосьМс = System.currentTimeMillis();
            н.вернулсяВИгру = false;
        }
    }

    public static void вИгре() {
        WorldSkills н = WorldSkills.get();
        if (н != null && н.первоеКопаниеЖдёт && н.окноШахтыОткрылосьМс > 0L && !н.вернулсяВИгру) {
            н.вернулсяВИгру = true;
            НавыкиСеть.сКлиента("mine.вИгре", "", "");
        }
    }

    public static synchronized void показатьКирку() {
        НавыкиСеть.сКлиента("mine.кирка", "", "");
        WorldSkills н = WorldSkills.get();
        if (!н.киркаШахтыПоказана) {
            н.киркаШахтыПоказана = true;
            н.изменено();
        }
    }

    public static long вместеВШахте() {
        return Math.max(0L, WorldSkills.get().вместеВШахте);
    }

    public static synchronized long плюсВместе(long тиков) {
        WorldSkills н = WorldSkills.get();
        н.вместеВШахте = Math.max(0L, н.вместеВШахте) + тиков;
        н.изменено();
        return н.вместеВШахте;
    }

    public static synchronized void вместеСтало(long тиков) {
        WorldSkills н = WorldSkills.get();
        н.вместеВШахте = Math.max(0L, тиков);
        н.изменено();
    }

    public static List<String> рудыУчёбы() {
        List<String> р = WorldSkills.get().рудыУчёбы;
        return р == null ? List.of() : р;
    }

    public static synchronized boolean плюсРуда(String метка) {
        WorldSkills н = WorldSkills.get();
        List<String> было = н.рудыУчёбы == null ? List.of() : н.рудыУчёбы;
        if (было.contains(метка)) {
            return false;
        }
        ArrayList<String> стало = new ArrayList<String>(было);
        стало.add(метка);
        н.рудыУчёбы = List.copyOf(стало);
        н.изменено();
        return true;
    }

    public static boolean первыйУголь() {
        return WorldSkills.get().первыйУголь;
    }

    public static synchronized void первыйУгольСказан() {
        WorldSkills н = WorldSkills.get();
        н.первыйУголь = true;
        н.изменено();
    }

    public static boolean первоеЖелезо() {
        return WorldSkills.get().первоеЖелезо;
    }

    public static synchronized void первоеЖелезоСказано() {
        WorldSkills н = WorldSkills.get();
        н.первоеЖелезо = true;
        н.изменено();
    }

    public static boolean первыйЛазурит() {
        return WorldSkills.get().первыйЛазурит;
    }

    public static synchronized void первыйЛазуритСказан() {
        WorldSkills н = WorldSkills.get();
        н.первыйЛазурит = true;
        н.изменено();
    }

    public static synchronized void первыеРуды(boolean железоБыло, boolean лазуритБыл) {
        WorldSkills н = WorldSkills.get();
        н.первоеЖелезо = железоБыло;
        н.первыйЛазурит = лазуритБыл;
        н.изменено();
    }

    public static boolean перваяБыла(String руда) {
        return WorldSkills.get().первыеРуды.contains(руда);
    }

    public static synchronized void перваяСказана(String руда) {
        WorldSkills н = WorldSkills.get();
        if (!н.первыеРуды.contains(руда)) {
            ArrayList<String> стало = new ArrayList<String>(н.первыеРуды);
            стало.add(руда);
            н.первыеРуды = List.copyOf(стало);
            н.изменено();
        }
    }

    public static synchronized void первыеБыли(Collection<String> были) {
        WorldSkills н = WorldSkills.get();
        н.первыеРуды = List.copyOf(были);
        н.изменено();
    }

    public static int удача() {
        return MineProgress.взят("удача3") ? 3 : (MineProgress.взят("удача2") ? 2 : (MineProgress.взят("удача1") ? 1 : 0));
    }
}

