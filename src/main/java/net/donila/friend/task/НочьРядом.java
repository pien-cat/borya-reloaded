package net.donila.friend.task;

import java.util.Map;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Отметка 1 (живая игра 08.12, 18:36): ночь, дома нет, ты рядом в постройке — «чё-то ему на одном месте не сидится ночью».
 * Без дела Боря каждые несколько секунд бродил, ходил «посмотреть» на факел и печь, отворачивался от стен.
 * Ночью под крышей рядом с тобой (ближе 12 бл, оба под крышей) он теперь стоит на месте: не бродит и не ходит разглядывать,
 * от стены отворачивается не чаще раза в 30 с. Головой по-прежнему поглядывает и следит за тобой.
 */
public final class НочьРядом {
    static final double БЛИЖЕ = 12.0;
    private static final Map<BoryaEntity, Long> СКАЗАЛ = new WeakHashMap<>();
    private static final Map<BoryaEntity, Long> СТЕНА = new WeakHashMap<>();

    private НочьРядом() {}

    public static boolean спокойно(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир) || !Sleep.ночь(мир)) return false;
        Player ты = мир.getNearestPlayer(who.getX(), who.getY(), who.getZ(), БЛИЖЕ,
                кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
        if (ты == null || ты.distanceTo((Entity) who) > БЛИЖЕ) return false;
        return подКрышей(мир, who.blockPosition()) && подКрышей(мир, ты.blockPosition());
    }

    static boolean подКрышей(ServerLevel мир, BlockPos ноги) {
        return !мир.canSeeSky(ноги.above());
    }

    /** Вместо прогулки или похода «посмотреть» — стоит. В журнал — раз в минуту. */
    public static void стою(BoryaEntity who, String вместо) {
        long сейчас = who.level().getGameTime();
        Long было = СКАЗАЛ.get(who);
        if (было != null && сейчас - было < 1200L) return;
        СКАЗАЛ.put(who, сейчас);
        McFriend.LOGGER.info("Боря: ночь, ты рядом под крышей — стою спокойно (вместо: {})", вместо);
    }

    /** Отворачиваться от стены ночью рядом с тобой — не чаще раза в 30 с. */
    public static boolean недавноОтСтены(BoryaEntity who) {
        Long было = СТЕНА.get(who);
        return было != null && who.level().getGameTime() - было < 600L;
    }

    public static void отвернулся(BoryaEntity who) {
        СТЕНА.put(who, who.level().getGameTime());
    }
}
