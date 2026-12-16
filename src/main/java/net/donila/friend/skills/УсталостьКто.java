package net.donila.friend.skills;

import net.donila.friend.entity.BoryaEntity;

/** Какой Боря сейчас считает усталость (ставит mixin ВыносливостьБори в начале Tiredness.tick). */
public final class УсталостьКто {
    public static final ThreadLocal<BoryaEntity> КТО = new ThreadLocal<>();

    private УсталостьКто() {}
}
