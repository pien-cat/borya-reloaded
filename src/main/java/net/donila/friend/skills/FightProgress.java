/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.skills;

import java.util.List;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.WorldSkills;

public final class FightProgress {
    public static final int[] НУЖНО = new int[]{2, 5, 9, 12};
    /** 10.12: было {2,3,4,5,6,8,11,15,20,27,36,47,63,84,112} = 443 зомби до 15-го уровня, стало 121 — оказалось слишком быстро.
     *  11.12: 19 уровней под 19 узлов, 387 зомби до конца; за одного моба не больше 15 опыта (миксин ОпытБояПотолок).
     *  Уже набранный уровень не отнимается. */
    private static final int[] ЗОМБИ_НА_УРОВЕНЬ = new int[]{2, 3, 4, 5, 6, 8, 10, 12, 14, 16, 19, 22, 26, 30, 34, 38, 42, 46, 50};
    /** Опыта за зомби. */
    public static final int ЗА_ЗОМБИ = 6;
    /** Узлы окна боя: id → {ряд, ступень}. Ряды 2 и 3 без цепочек (кроме «размах» ← «м1»). */
    public static final java.util.Map<String, int[]> УЗЛЫ = new java.util.LinkedHashMap<>();
    static {
        String[] ид = {"м1", "м2", "м3", "м4", "м5", "б1", "б2", "б3", "б4", "дыхание", "лук", "скелеты", "крипер", "трофеи", "стойкость", "размах", "щит", "прыжок", "клич"};
        int[][] где = {{0,1},{0,2},{0,3},{0,4},{0,5},{1,1},{1,2},{1,3},{1,4},{2,1},{2,2},{2,3},{2,4},{2,5},{3,1},{3,2},{3,3},{3,4},{3,5}};
        for (int i = 0; i < ид.length; i++) УЗЛЫ.put(ид[i], где[i]);
    }

    /** Что взять сначала (в этой же ветке) или null. */
    public static String нужен(String id) {
        if (id.equals("размах")) return "м1";
        int[] г = УЗЛЫ.get(id);
        if (г == null || г[0] >= 2 || г[1] <= 1) return null;
        for (var е : УЗЛЫ.entrySet()) if (е.getValue()[0] == г[0] && е.getValue()[1] == г[1] - 1) return е.getKey();
        return null;
    }

    /** Сколько взято в ступенях 1..ст. */
    static int взятоДо(int ст) {
        int k = 0;
        for (var е : УЗЛЫ.entrySet()) if (е.getValue()[1] <= ст && взят(е.getKey())) k++;
        return k;
    }

    /** Сколько ещё взять левее, чтобы открылась ступень ст (0 — открыта). Пороги НУЖНО: 2, 5, 9, 12 — как в бете. */
    public static int доСтупени(int ст) {
        int надо = 0;
        for (int с = 1; с < ст && с <= НУЖНО.length; с++) надо = Math.max(надо, НУЖНО[с - 1] - взятоДо(с));
        return надо;
    }

    public static boolean доступен(String id) {
        if (!УЗЛЫ.containsKey(id) || взят(id)) return false;
        String п = нужен(id);
        if (п != null && !взят(п)) return false;
        return доСтупени(УЗЛЫ.get(id)[1]) == 0;
    }

    /** Сколько зомби до следующего уровня (0 — прокачано до конца). */
    public static int зомбиДоОчка() {
        int н = нужноОпыта();
        return н <= 0 ? 0 : Math.max(1, (н - опыт() + ЗА_ЗОМБИ - 1) / ЗА_ЗОМБИ);
    }
    public static final int ПОСЛЕДНИЙ = ЗОМБИ_НА_УРОВЕНЬ.length;

    private FightProgress() {
    }

    public static int очки() {
        return Math.max(0, WorldSkills.get().очкиБоя);
    }

    public static int уровень() {
        return Math.max(0, WorldSkills.get().уровеньБоя);
    }

    public static boolean естьНаЧтоПотратить() {
        return FightProgress.очки() > 0 && OpenSkills.бой();
    }

    public static boolean взят(String id) {
        return OpenSkills.открыт("fight", id);
    }

    public static synchronized boolean взять(String id) {
        НавыкиСеть.сКлиента("fight.взять", id, ""); // карточка 304
        WorldSkills н = WorldSkills.get();
        if (н.очкиБоя <= 0 || !FightProgress.доступен(id)) {
            return false;
        }
        --н.очкиБоя;
        OpenSkills.открыть("fight", id);
        н.изменено();
        return true;
    }

    public static int опыт() {
        return Math.max(0, WorldSkills.get().опытБоя);
    }

    public static int нужноОпыта() {
        return FightProgress.уровень() >= ПОСЛЕДНИЙ ? 0 : ЗОМБИ_НА_УРОВЕНЬ[FightProgress.уровень()] * ЗА_ЗОМБИ;
    }

    public static float доля() {
        int нужно = FightProgress.нужноОпыта();
        return нужно <= 0 ? 1.0f : Math.min(1.0f, (float)FightProgress.опыт() / (float)нужно);
    }

    public static synchronized int добавитьОпыт(int сколько) {
        WorldSkills н = WorldSkills.get();
        if (н.уровеньБоя >= ПОСЛЕДНИЙ) {
            return 0;
        }
        сколько = net.donila.friend.task.Привычки.опыт(net.donila.friend.task.Привычки.Дело.БОЙ, сколько);  // любимое — больше
        н.опытБоя += сколько;
        int был = н.уровеньБоя;
        while (н.уровеньБоя < ПОСЛЕДНИЙ && н.опытБоя >= ЗОМБИ_НА_УРОВЕНЬ[н.уровеньБоя] * ЗА_ЗОМБИ) {
            н.опытБоя -= ЗОМБИ_НА_УРОВЕНЬ[н.уровеньБоя] * ЗА_ЗОМБИ;
            ++н.уровеньБоя;
            ++н.очкиБоя;
        }
        if (н.уровеньБоя >= ПОСЛЕДНИЙ) {
            н.опытБоя = 0;
        }
        н.изменено();
        return н.уровеньБоя > был ? н.уровеньБоя : 0;
    }

    public static synchronized void плюсУровень() {
        WorldSkills н = WorldSkills.get();
        ++н.уровеньБоя;
        ++н.очкиБоя;
        н.изменено();
    }

    public static synchronized void сброс() {
        WorldSkills н = WorldSkills.get();
        OpenSkills.закрытьВетку("fight");
        н.очкиБоя = 0;
        н.уровеньБоя = 0;
        н.опытБоя = 0;
        н.стенкиПоказаны = null;
        н.узлыПоказаны = null;
        н.ступеньБояПоказана = null;
        н.изменено();
    }

    /** Ступень на главном экране (1–5): самая правая открытая. 11.12: считается по взятым, а не по «показанным стенкам» старого окна. */
    public static int ступень() {
        int ст = 1;
        while (ст < 5 && доСтупени(ст + 1) == 0) ст++;
        return ст;
    }

    public static int показаннаяСтупень() {
        Integer п = WorldSkills.get().ступеньБояПоказана;
        return п == null ? 1 : п;
    }

    public static synchronized void показатьСтупень(int n) {
        WorldSkills н = WorldSkills.get();
        н.ступеньБояПоказана = n;
        н.изменено();
    }

    public static List<Integer> показСтенки() {
        return WorldSkills.get().стенкиПоказаны;
    }

    public static List<String> показУзлы() {
        return WorldSkills.get().узлыПоказаны;
    }

    public static synchronized void показать(List<Integer> стенки, List<String> узлы) {
        НавыкиСеть.сКлиента("fight.показать", НавыкиСеть.через(стенки), НавыкиСеть.через(узлы));
        WorldSkills н = WorldSkills.get();
        н.стенкиПоказаны = List.copyOf(стенки);
        н.узлыПоказаны = List.copyOf(узлы);
        н.изменено();
    }

    public static boolean замокСломан() {
        return WorldSkills.get().замокБояСломан;
    }

    public static synchronized void замокСломан(boolean сломан) {
        WorldSkills н = WorldSkills.get();
        if (н.замокБояСломан != сломан) {
            // шлём серверу только перемену, а не каждый кадр окна навыков
            НавыкиСеть.сКлиента("fight.замок", String.valueOf(сломан), "");
            н.замокБояСломан = сломан;
            н.изменено();
        }
    }
}

