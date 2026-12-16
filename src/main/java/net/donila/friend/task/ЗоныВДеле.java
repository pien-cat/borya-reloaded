package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЗоныИгрока;
import net.donila.friend.entity.Хозяева;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Огород и ферма, отмеченные игроком в «Настройках Бори» (ЗоныИгрока), — в делах Бори:
 * огород отмечен — своей грядки не копает (Грядка), спелое в огороде собирает (Урожай);
 * ферма отмечена — своего загона не строит (Загон). Миксины ОгородИгрока, ФермаИгрока.
 */
public final class ЗоныВДеле {
    private ЗоныВДеле() {}

    /** Тикающий Боря (Хозяева.тикает) — его хозяин отметил огород. */
    public static boolean естьОгород() {
        return !ЗоныИгрока.огороды(Хозяева.тикает()).isEmpty();
    }

    public static boolean естьФерма() {
        return !ЗоныИгрока.фермы(Хозяева.тикает()).isEmpty();
    }

    /** К найденному у дома — спелое в огородах хозяина (не дальше 64 бл от Бори). */
    public static List<BlockPos> урожай(List<BlockPos> было, ServerLevel мир, BoryaEntity who) {
        List<BoundingBox> огороды = ЗоныИгрока.огороды(who);
        if (огороды.isEmpty() || who == null) return было;
        Set<BlockPos> все = new HashSet<>(было);
        List<BlockPos> r = new ArrayList<>(было);
        BlockPos.MutableBlockPos п = new BlockPos.MutableBlockPos();
        for (BoundingBox з : огороды) {
            if (Math.abs(з.getCenter().getX() - who.getBlockX()) > 64 || Math.abs(з.getCenter().getZ() - who.getBlockZ()) > 64) continue;
            for (int x = з.minX(); x <= з.maxX(); x++) for (int z = з.minZ(); z <= з.maxZ(); z++) {
                if (!мир.hasChunk(x >> 4, z >> 4)) continue;
                for (int y = з.minY(); y <= з.maxY(); y++) {
                    п.set(x, y, z);
                    if (Урожай.спелая(мир.getBlockState(п)) && все.add(п.immutable())) r.add(п.immutable());
                }
            }
        }
        return r;
    }
}
