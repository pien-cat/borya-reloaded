package net.donila.friend.home;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЗоныИгрока;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Точка «дома» на полу, а не на низу коробки дома. У дома с подвалом низ коробки — пол подвала или даже стена
 * под ним: в «юрийной» низ 57, а (x, низ, z) = 30,57,312 — доски в стене подвала, туда Боря шёл «домой», когда тебя
 * нет, выжигал поиск и пытался копать под себя. Пол — уровень, ближе всего к земле вокруг дома; на нём место
 * ближе к середине, где можно стоять.
 */
public final class ПолДома {
    private ПолДома() {
    }

    /** по Боре: {дом, когда считали, точка}; пересчёт раз в минуту или когда дом сменился */
    private static final java.util.Map<java.util.UUID, Object[]> ПАМЯТЬ = new java.util.concurrent.ConcurrentHashMap<>();

    public static BlockPos точка(BoryaEntity б, HomeMemory.Дом д) {
        long т = б.level().getGameTime();
        Object[] к = ПАМЯТЬ.get(б.getUUID());
        if (к != null && к[0] == д && т - (long) к[1] < 1200L) return (BlockPos) к[2];
        BlockPos п = найти(б, д);
        ПАМЯТЬ.put(б.getUUID(), new Object[]{д, т, п});
        return п;
    }

    private static BlockPos найти(BoryaEntity б, HomeMemory.Дом д) {
        Level мир = б.level();
        int cx = Mth.floor(д.x()), cz = Mth.floor(д.z());
        int земля = земля(б, д);
        // ищем от уровня земли вверх-вниз, по кольцам от середины
        for (int шаг = 0; шаг <= Math.max(1, д.верх() - д.низ()); шаг++) {
            for (int dy : шаг == 0 ? new int[]{0} : new int[]{шаг, -шаг}) {
                int y = земля + dy;
                if (y < д.низ() || y > д.верх()) continue;
                for (int r = 0; r <= 5; r++) {
                    for (int dx = -r; dx <= r; dx++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                            BlockPos п = new BlockPos(cx + dx, y, cz + dz);
                            if (стоять(мир, п) && ЗоныИгрока.вДоме(б, п, 0) && !карман(мир, п)) return п;
                        }
                    }
                }
            }
        }
        return new BlockPos(cx, д.низ(), cz);
    }

    /** уровень земли вокруг дома: середина высот за углами коробки (снаружи на 2 блока), не ниже низа и не выше верха */
    static int земля(BoryaEntity б, HomeMemory.Дом д) {
        BoundingBox к = ЗоныИгрока.коробкаДома(б);
        List<Integer> h = new ArrayList<>();
        if (к != null) {
            for (int[] у : new int[][]{{к.minX() - 2, к.minZ() - 2}, {к.maxX() + 2, к.minZ() - 2}, {к.minX() - 2, к.maxZ() + 2}, {к.maxX() + 2, к.maxZ() + 2}}) {
                h.add(б.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, у[0], у[1]));
            }
        }
        if (h.isEmpty()) return д.низ();
        Collections.sort(h);
        int у = (h.get((h.size() - 1) / 2) + h.get(h.size() / 2)) / 2;
        return Math.max(д.низ(), Math.min(д.верх(), у));
    }

    /** замкнутая ниша воздуха меньше 64 клеток (дверь, люк, калитка — проход): в «юрийной» между подвалом и полом
     *  такая на 63–64, земля вокруг дома как раз там */
    static boolean карман(Level мир, BlockPos п) {
        java.util.Set<BlockPos> был = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> очередь = new java.util.ArrayDeque<>();
        был.add(п);
        очередь.add(п);
        while (!очередь.isEmpty()) {
            BlockPos c = очередь.poll();
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                BlockPos n = c.relative(d);
                if (был.contains(n) || !мир.isLoaded(n)) continue;
                var s = мир.getBlockState(n);
                if (s.getCollisionShape(мир, n).isEmpty() || s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock
                    || s.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock
                    || s.getBlock() instanceof net.minecraft.world.level.block.FenceGateBlock) {
                    if (был.size() >= 64) return false;
                    был.add(n);
                    очередь.add(n);
                }
            }
        }
        return true;
    }

    /** можно стоять: снизу опора, сама клетка и над ней пусто, не в жидкости */
    static boolean стоять(Level мир, BlockPos п) {
        return !мир.getBlockState(п.below()).getCollisionShape(мир, п.below()).isEmpty()
            && мир.getBlockState(п).getCollisionShape(мир, п).isEmpty()
            && мир.getBlockState(п.above()).getCollisionShape(мир, п.above()).isEmpty()
            && мир.getFluidState(п).isEmpty();
    }
}
