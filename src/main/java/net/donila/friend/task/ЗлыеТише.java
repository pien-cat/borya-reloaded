package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

/**
 * T25-2: ложные «прячется от врага». Звук моба засчитывался сквозь любую толщу камня (до 16 бл),
 * а пока Боря занят делом, его отвлекал каждый злой в 30 бл. Здесь — фильтры для mixin/ЗлыеТише.
 */
public final class ЗлыеТише {
    /** Глухо: моба не видно ни одной точкой, и он дальше 8 бл или выше/ниже больше чем на 4. */
    static final double СКВОЗЬ_СТЕНУ = 8.0;
    static final double ПО_ВЫСОТЕ = 4.0;
    /** Занятый Боря замечает новых злых только ближе этого. */
    static final double ЗАНЯТ_ЗАМЕЧАЕТ = 20.0;

    private ЗлыеТише() {
    }

    public static boolean глухо(BoryaEntity who, Mob м) {
        if (м == null || Sights.видноЧасть((Entity)who, (Entity)м)) return false;
        return м.distanceTo((Entity)who) > СКВОЗЬ_СТЕНУ || Math.abs(м.getY() - who.getY()) > ПО_ВЫСОТЕ;
    }

    public static boolean занятИДалеко(BoryaEntity who, Mob м) {
        if (м == null) return false;
        Task дело = who.tasks().current();
        if (дело == null || дело instanceof NothingToDo || дело instanceof Foe) return false;
        return м.distanceTo((Entity)who) > ЗАНЯТ_ЗАМЕЧАЕТ;
    }
}
