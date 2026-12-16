package net.donila.friend.task;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerLevel;
import net.donila.friend.move.Terrain;

/**
 * Живая игра 08.12: Боря обгонял игрока и выкапывал алмазы, за которыми игрок уже лез.
 * Ценная руда (золото, изумруд, алмаз) «твоя», если ты в 6 бл от неё или смотришь на неё (до 24 бл, конус ~15°). Метка держится 40 с
 * и покрывает соседние блоки в 2 бл (вся маленькая жила). Твою руду Боря сам не берёт.
 *
 * 12.12: алмазы под потолком, до которых ты с пола не дотянешься (4.5 бл от глаз ни с одной клетки рядом), — не «твои»:
 * Боря достаёт их сам. И жила, которую Боря пообещал достать тебе («Высоко! Сейчас достану»), на 2 минуты его.
 */
public final class ТвояРуда {
    static final double РЯДОМ = 6.0;
    static final double ВИДИШЬ = 24.0;
    static final double КОНУС = Math.cos(Math.toRadians(15));
    static final long ДЕРЖИТСЯ = 800L;
    private static final Map<BlockPos, Long> ТВОЯ = new ConcurrentHashMap<>();

    private static final Map<BlockPos, Long> БОРИНА = new ConcurrentHashMap<>();
    static final long БОРИНА_ДЕРЖИТСЯ = 2400L;
    static final double РУКА = 4.2; // как у Кирки (гдеВстать: до куба руды ≤ 4.2 от глаз) — иначе «можно с пола», а Кирка строит выше
    static final double ГЛАЗА = 1.62;

    private ТвояРуда() {}

    /** Боря обещал достать эту жилу тебе — на 2 минуты руда в 3 бл от неё не «твоя». */
    public static void разрешить(ServerLevel мир, BlockPos б) {
        long сейчас = мир.getGameTime();
        БОРИНА.values().removeIf(до -> до < сейчас);
        БОРИНА.put(б.immutable(), сейчас + БОРИНА_ДЕРЖИТСЯ);
    }

    /** Руду не достать с пола: ни с одной клетки, где можно стоять (до 4 бл вбок, до 6 вниз), глаза не ближе 4.5 бл к блоку. */
    public static boolean высоко(ServerLevel мир, BlockPos б) {
        AABB блок = new AABB(б);
        for (BlockPos к : BlockPos.betweenClosed(б.offset(-4, -6, -4), б.offset(4, 1, 4))) {
            if (к.equals(б) || !Terrain.standable(мир, к, 1.8)) continue;
            Vec3 глаза = new Vec3(к.getX() + 0.5, к.getY() + ГЛАЗА, к.getZ() + 0.5);
            if (блок.distanceToSqr(глаза) <= РУКА * РУКА) return false;
        }
        return true;
    }

    public static boolean твоя(Player ты, BlockPos б) {
        if (ты == null || !(ты.level() instanceof ServerLevel мир)) return false;
        ПодЗемлёй.Руда р = ПодЗемлёй.руда(мир.getBlockState(б));
        if (р == null || р.цена < 5) return false; // только ценная: золото, изумруд, алмаз — уголь и железо копаете вместе
        long сейчас = мир.getGameTime();
        БОРИНА.values().removeIf(до -> до < сейчас);
        for (BlockPos в : БОРИНА.keySet()) if (в.distSqr(б) <= 9.0) return false;
        if (р == ПодЗемлёй.Руда.АЛМАЗ && высоко(мир, б)) return false;
        ТВОЯ.values().removeIf(до -> до < сейчас);
        for (Map.Entry<BlockPos, Long> е : ТВОЯ.entrySet()) if (е.getKey().distSqr(б) <= 4.0) return true;
        Vec3 центр = Vec3.atCenterOf(б);
        Vec3 глаза = ты.getEyePosition();
        double даль = центр.distanceTo(глаза);
        boolean рядом = даль <= РЯДОМ;
        boolean смотрит = false;
        if (!рядом && даль <= ВИДИШЬ) {
            Vec3 взгляд = ты.getLookAngle();
            смотрит = взгляд.dot(центр.subtract(глаза).normalize()) >= КОНУС;
        }
        if (!рядом && !смотрит) return false;
        if (ТВОЯ.put(б.immutable(), сейчас + ДЕРЖИТСЯ) == null)
            McFriend.LOGGER.info("Боря: добыча — руда {} твоя ({}), не трогаю", б.toShortString(), рядом ? "ты рядом" : "ты на неё смотришь");
        return true;
    }
}
