/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.skills;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.WorldSkills;

public final class SkillTiers {
    public static final String[] ВЕТКИ = new String[]{"borya", "mine", "herd", "garden", "fight", "friend"};
    private static final Map<String, Integer> СТУПЕНЬ = new ConcurrentHashMap<String, Integer>();
    private static final Map<String, Integer> ПОКАЗАНО = new ConcurrentHashMap<String, Integer>();

    private SkillTiers() {
    }

    public static int ступень(String ветка) {
        if ("fight".equals(ветка)) {
            return FightProgress.ступень();
        }
        if ("mine".equals(ветка)) {
            return MineProgress.ступень();
        }
        if ("borya".equals(ветка)) {
            return Math.max(1, OpenSkills.инструменты());
        }
        if (НовыеВетки.наша(ветка)) return НовыеВетки.ступень(ветка);
        return СТУПЕНЬ.getOrDefault(ветка, 1);
    }

    public static int показано(String ветка) {
        if ("fight".equals(ветка)) {
            return Math.min(SkillTiers.ступень(ветка), FightProgress.показаннаяСтупень());
        }
        if ("mine".equals(ветка)) {
            return Math.min(SkillTiers.ступень(ветка), MineProgress.показаннаяСтупень());
        }
        if ("borya".equals(ветка)) {
            Integer п = WorldSkills.get().ступеньБориПоказана;
            return Math.min(SkillTiers.ступень(ветка), п == null ? 1 : п);
        }
        if (НовыеВетки.наша(ветка)) return SkillTiers.ступень(ветка);
        return Math.min(SkillTiers.ступень(ветка), ПОКАЗАНО.getOrDefault(ветка, SkillTiers.ступень(ветка)));
    }

    private static boolean своя(String ветка) {
        return "fight".equals(ветка) || "borya".equals(ветка) || "mine".equals(ветка);
    }

    public static void поставить(String ветка, int n) {
        if (SkillTiers.своя(ветка)) {
            return;
        }
        int ст = Math.max(1, Math.min(5, n));
        СТУПЕНЬ.put(ветка, ст);
        ПОКАЗАНО.put(ветка, ст);
    }

    public static synchronized boolean повысить(String ветка) {
        if (SkillTiers.своя(ветка)) {
            return false;
        }
        int ст = SkillTiers.ступень(ветка);
        if (ст >= 5) {
            return false;
        }
        ПОКАЗАНО.putIfAbsent(ветка, ст);
        СТУПЕНЬ.put(ветка, ст + 1);
        return true;
    }

    public static void показать(String ветка, int n) {
        НавыкиСеть.сКлиента("tiers.показать", ветка, String.valueOf(n)); // карточка 304
        int ст = Math.max(1, Math.min(SkillTiers.ступень(ветка), n));
        if ("fight".equals(ветка)) {
            FightProgress.показатьСтупень(ст);
            return;
        }
        if ("mine".equals(ветка)) {
            MineProgress.показатьСтупень(ст);
            return;
        }
        if ("borya".equals(ветка)) {
            WorldSkills п = WorldSkills.get();
            п.ступеньБориПоказана = ст;
            п.изменено();
            return;
        }
        ПОКАЗАНО.put(ветка, ст);
    }

    public static boolean есть(String ветка) {
        for (String в : ВЕТКИ) {
            if (!в.equals(ветка)) continue;
            return true;
        }
        return false;
    }
}

