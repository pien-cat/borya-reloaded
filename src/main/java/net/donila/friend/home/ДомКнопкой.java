package net.donila.friend.home;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.СвоиРеплики;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Дом по кнопке (10.12). Хозяин стоит в доме → колесо → «Здесь наш дом». Дом закрепляется: Боря больше не угадывает
 * дом сам и не переезжает туда, где ты поспала. Перенести дом — та же кнопка в другом месте. Если своей кровати в доме
 * у Бори нет — просит её поставить. Закрепление хранится вместе с домом (mixin ДомЗакреплён).
 */
public final class ДомКнопкой {
    public static final Identifier ЗДЕСЬ = McFriend.id("home_set");
    public static final Identifier КРОВАТЬ = McFriend.id("home_need_bed");
    private static final Map<HomeMemory, Boolean> ЗАКРЕПЛЁН = Collections.synchronizedMap(new WeakHashMap<>());

    private ДомКнопкой() {}

    public static boolean закреплён(HomeMemory память) {
        return Boolean.TRUE.equals(ЗАКРЕПЛЁН.get(память));
    }

    public static void закреплён(HomeMemory память, boolean да) {
        if (да) ЗАКРЕПЛЁН.put(память, true); else ЗАКРЕПЛЁН.remove(память);
    }

    /** Хозяин уже стоит в закреплённом доме — кнопка не нужна. */
    public static boolean ужеЗдесь(BoryaEntity who, ServerPlayer игрок) {
        HomeMemory.Дом д = who.дом().дом();
        return д != null && закреплён(who.дом()) && BoryaBed.вДоме(д, игрок.blockPosition());
    }

    public static boolean закрепить(BoryaEntity who, ServerPlayer игрок) {
        if (!(игрок.level() instanceof ServerLevel мир) || who.level() != мир) return false;
        BlockPos ты = игрок.blockPosition();
        List<HomeGuess.Оценка> рядом = HomeGuess.оценить(мир, ты, 48, игрок);
        HomeGuess.Оценка лучше = null;
        for (HomeGuess.Оценка о : рядом) {
            if (!HomeGuess.внутри(о.зона(), игрок.getX(), игрок.getZ())) continue;
            if (ты.getY() < о.зона().низ() - 1 || ты.getY() > о.зона().верх() + 1) continue;
            if (лучше == null || о.зона().клеток() < лучше.зона().клеток()) лучше = о;
        }
        long сейчас = мир.getGameTime();
        HomeMemory.Дом дом;
        if (лучше != null) {
            Zones.Зона з = лучше.зона();
            int n = з.x().length;
            float[] ux = new float[n], uz = new float[n];
            double cx = 0, cz = 0;
            for (int i = 0; i < n; i++) { ux[i] = (float) з.x()[i]; uz[i] = (float) з.z()[i]; cx += з.x()[i] / n; cz += з.z()[i] / n; }
            дом = new HomeMemory.Дом(cx, cz, з.низ(), з.верх(), ux, uz, HomeGuess.Ступень.ДОМ, 1.0, false, сейчас, игрок.getUUID());
        } else {
            // постройки не видно (поле, яма) — дом квадратом 17×17 вокруг тебя
            float x = ты.getX(), z = ты.getZ();
            дом = new HomeMemory.Дом(x + 0.5, z + 0.5, ты.getY(), ты.getY() + 4,
                new float[]{x - 8f, x + 9f, x + 9f, x - 8f}, new float[]{z - 8f, z - 8f, z + 9f, z + 9f}, HomeGuess.Ступень.ДОМ, 1.0, false, сейчас, игрок.getUUID());
        }
        who.дом().поставить(дом);
        закреплён(who.дом(), true);
        McFriend.LOGGER.info("Боря: дом закреплён кнопкой у {} ({})", ты.toShortString(), лучше != null ? "постройка" : "квадрат вокруг тебя");
        BlockPos кровать = who.кровать().где();
        boolean естьКровать = кровать != null && BoryaBed.вДоме(дом, кровать);
        СвоиРеплики.сказать(who, естьКровать ? ЗДЕСЬ : КРОВАТЬ, игрок);
        return true;
    }
}
