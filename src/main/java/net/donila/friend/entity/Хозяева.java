package net.donila.friend.entity;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Мультиплеер, срез 1 (карточка 302): у каждого игрока свой Боря.
 * Пока тикает Боря с хозяином, «список игроков» мира и сервера для него — только хозяин:
 * так все ~60 мест «ты = ближайший игрок» внутри его поведения видят только своего игрока.
 */
public final class Хозяева {
    public static final int МАКС_ИГРОКОВ = 4;
    private static final ThreadLocal<BoryaEntity> ТИКАЕТ = new ThreadLocal<>();
    private static final ThreadLocal<UUID> НАВЫКИ = new ThreadLocal<>();

    /** Чьи навыки сейчас: хозяин тикающего Бори или игрок, чьё действие исполняется. */
    public static UUID навыкиЧьи() {
        BoryaEntity б = ТИКАЕТ.get();
        if (б != null) {
            UUID х = хозяин(б);
            if (х != null) return х;
        }
        return НАВЫКИ.get();
    }

    public static void дляНавыков(UUID кто, Runnable что) {
        UUID было = НАВЫКИ.get();
        BoryaEntity тикал = ТИКАЕТ.get();
        НАВЫКИ.set(кто);
        ТИКАЕТ.remove();
        try {
            что.run();
        } finally {
            if (было == null) НАВЫКИ.remove(); else НАВЫКИ.set(было);
            if (тикал != null) ТИКАЕТ.set(тикал);
        }
    }

    /** Карточка 305: выполнить действие так, будто идёт тик этого Бори (список игроков — только хозяин, навыки — его). */
    public static void какВТике(BoryaEntity б, Runnable что) {
        BoryaEntity было = ТИКАЕТ.get();
        UUID навыки = НАВЫКИ.get();
        ТИКАЕТ.set(б);
        НАВЫКИ.remove();
        try {
            что.run();
        } finally {
            if (было == null) ТИКАЕТ.remove(); else ТИКАЕТ.set(было);
            if (навыки != null) НАВЫКИ.set(навыки);
        }
    }

    /** Карточка 305: полный список игроков даже внутри тика Бори (например, чужие кровати). */
    public static <T> T безФильтра(java.util.function.Supplier<T> что) {
        BoryaEntity было = ТИКАЕТ.get();
        ТИКАЕТ.remove();
        try {
            return что.get();
        } finally {
            if (было != null) ТИКАЕТ.set(было);
        }
    }

    /** Карточка 305: из найденных сущностей убрать чужих Борь (не этого игрока). Ничейные и прочие сущности остаются. */
    public static <T> List<T> безЧужих(List<T> все, Player игрок) {
        if (игрок == null) return все;
        List<T> свои = new java.util.ArrayList<>(все.size());
        for (T т : все) if (!(т instanceof BoryaEntity б) || свой(б, игрок)) свои.add(т);
        return свои;
    }

    private Хозяева() {
    }

    public static UUID хозяин(BoryaEntity б) {
        return б == null ? null : ((СХозяином)(Object)б).хозяинБори();
    }

    public static void хозяин(BoryaEntity б, UUID кто) {
        ((СХозяином)(Object)б).хозяинБори(кто);
    }

    /** Боря слушается этого игрока: свой, или пока ничей. */
    public static boolean свой(BoryaEntity б, Player игрок) {
        UUID х = хозяин(б);
        return х == null || игрок != null && х.equals(игрок.getUUID());
    }

    public static BoryaEntity тикает() {
        return ТИКАЕТ.get();
    }

    public static void войти(BoryaEntity б) {
        ТИКАЕТ.set(б);
    }

    public static void выйти() {
        ТИКАЕТ.remove();
    }

    /** Отфильтровать список игроков для тикающего Бори. null — фильтровать не надо. */
    public static <T extends Player> List<T> толькоХозяин(List<T> все) {
        BoryaEntity б = ТИКАЕТ.get();
        if (б == null) return null;
        UUID х = хозяин(б);
        if (х == null) return null;
        for (T и : все) {
            if (х.equals(и.getUUID())) return List.of(и);
        }
        return List.of();
    }

    /** Свой Боря игрока в его мире не дальше даль (даль < 0 — любой дальности). Ничьи — только если своего нет. */
    public static BoryaEntity свойБоря(ServerPlayer игрок, double даль) {
        ServerLevel мир = игрок.level();
        List<? extends BoryaEntity> все = мир.getEntities(ModEntities.BORYA, (BoryaEntity б) -> б.isAlive() && (даль < 0 || б.distanceToSqr((Entity)игрок) <= даль * даль));
        BoryaEntity мой = все.stream().filter(б -> игрок.getUUID().equals(хозяин(б))).min(Comparator.comparingDouble(игрок::distanceToSqr)).orElse(null);
        if (мой != null) return мой;
        return все.stream().filter(б -> хозяин(б) == null).min(Comparator.comparingDouble(игрок::distanceToSqr)).orElse(null);
    }

    /** Ничейный Боря (старый мир или поставлен отладкой) достаётся ближайшему игроку без своего Бори. */
    public static void ничейный(BoryaEntity б) {
        if (хозяин(б) != null || !(б.level() instanceof ServerLevel мир) || б.tickCount % 20 != 0) return;
        Появление память = Появление.память(мир.getServer());
        ServerPlayer кому = null;
        double лучше = 64.0 * 64.0;
        for (ServerPlayer и : мир.players()) {
            if (и.isSpectator() || память.естьБоря(и.getUUID())) continue;
            double д = и.distanceToSqr((Entity)б);
            if (д < лучше) { лучше = д; кому = и; }
        }
        if (кому == null || !память.можноЕщё()) return;
        хозяин(б, кому.getUUID());
        память.записать(кому.getUUID(), б.getUUID());
        McFriend.LOGGER.info("Боря: ничейный Боря {} теперь у {}", б.getUUID(), кому.getName().getString());
    }
}
