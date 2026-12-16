package net.donila.friend.entity;

import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * Свечение Бори (контур сквозь блоки: в норе и пока ведёт к алмазам) — одно место для цвета и выключателя.
 * Окно настроек подключается, подменяя ЦВЕТ и МОЖНО (например, по хозяину Бори):
 *  - ЦВЕТ — клиент, при отрисовке контура (ЗолотоеСвечение → Entity.getTeamColorValue), RGB 0xRRGGBB;
 *  - МОЖНО — сервер, раз в 0,5 с (ПодсветкаВНоре): false — Glowing снимается, пыль над норой остаётся.
 * Цвет нужен на клиенте: если он хранится на сервере, его надо передать клиенту (DataTracker или пакет).
 */
public final class СвечениеБори {
    public static final int ЗОЛОТО = 0xFFC83C;

    public static volatile ToIntFunction<BoryaEntity> ЦВЕТ = б -> ЗОЛОТО;
    public static volatile Predicate<BoryaEntity> МОЖНО = б -> true;

    private СвечениеБори() {}

    public static int цвет(BoryaEntity б) {
        try { return ЦВЕТ.applyAsInt(б) & 0xFFFFFF; } catch (RuntimeException e) { return ЗОЛОТО; }
    }

    public static boolean можно(BoryaEntity б) {
        try { return МОЖНО.test(б); } catch (RuntimeException e) { return true; }
    }
}
