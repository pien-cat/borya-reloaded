package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Карточка 358: кто из игроков недавно поставил блок (только свежие, в памяти, без сохранения).
 * Нужно, чтобы реакция Бори «ты строишь» шла только на стройку его хозяина. Общий список поставленных
 * блоков (Placed) — дом, кровати, «не ломать чужое» — нарочно остаётся общим: дом бывает общий на двоих.
 */
public final class ЧьиБлоки {
    private record Кто(UUID игрок, long когда) {}
    private static final long ПОМНИТ = 6000L;
    private static final Long2ObjectOpenHashMap<Кто> ЧЬИ = new Long2ObjectOpenHashMap<>();
    private record Фильтр(UUID хозяин, ServerLevel мир) {}
    private static final ThreadLocal<Фильтр> ТОЛЬКО = new ThreadLocal<>();

    private ЧьиБлоки() {
    }

    private static long ключ(ServerLevel мир, BlockPos где) {
        return где.asLong() * 31 + мир.dimension().identifier().hashCode();
    }

    public static synchronized void поставил(ServerLevel мир, BlockPos где, Player кто) {
        if (кто == null) return;
        long сейчас = мир.getGameTime();
        if (ЧЬИ.size() > 4096) ЧЬИ.values().removeIf(к -> Math.abs(сейчас - к.когда()) > ПОМНИТ);
        ЧЬИ.put(ключ(мир, где), new Кто(кто.getUUID(), сейчас));
    }

    public static synchronized UUID чей(ServerLevel мир, BlockPos где) {
        Кто к = ЧЬИ.get(ключ(мир, где));
        return к == null || Math.abs(мир.getGameTime() - к.когда()) > ПОМНИТ ? null : к.игрок();
    }

    /** Выполнить с фильтром: свежие блоки других игроков не считаются. */
    public static <T> T толькоХозяина(UUID хозяин, ServerLevel мир, java.util.function.Supplier<T> что) {
        Фильтр было = ТОЛЬКО.get();
        ТОЛЬКО.set(new Фильтр(хозяин, мир));
        try {
            return что.get();
        } finally {
            if (было == null) ТОЛЬКО.remove(); else ТОЛЬКО.set(было);
        }
    }

    public static List<BlockPos> отсеять(List<BlockPos> свежие) {
        Фильтр ф = ТОЛЬКО.get();
        if (ф == null || свежие == null || свежие.isEmpty()) return свежие;
        UUID хозяин = ф.хозяин();
        ServerLevel мир = ф.мир();
        List<BlockPos> свои = new ArrayList<>(свежие.size());
        for (BlockPos p : свежие) {
            UUID кто = чей(мир, p);
            if (кто == null || кто.equals(хозяин)) свои.add(p);
        }
        return свои;
    }
}
