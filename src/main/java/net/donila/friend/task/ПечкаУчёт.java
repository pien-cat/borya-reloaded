package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerLevel;

/**
 * Помощник mixin'ов ПечкаСначалаСверить и ПечкаБезДубля (T13). Лежит в пакете task, чтобы звать
 * пакетные методы ЗапасЖелеза; состояние — здесь, а не в mixin'ах.
 */
public final class ПечкаУчёт {
    /** что Печка.отнять вернула в текущем «наказать» */
    public static int отнял;
    /** моёВПечке() в текущем «наказать» */
    public static int моё;

    private ПечкаУчёт() {}

    /** сверить печь до того, как Плавильня сама переснимет её содержимое */
    public static void сверить(BoryaEntity who, ServerLevel мир) {
        who.запасЖелеза().проверить(who, мир);
    }
}
