package net.donila.friend.entity;

import java.util.ArrayDeque;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;

/**
 * Высота дома, отмеченного углами: игрок кликает по полу, а дом — от подвала до крыши.
 * Обход воздуха внутри прямоугольника от клеток над полом: только по клеткам «под крышей»
 * (в том же столбце выше есть непрозрачный блок, листва не в счёт), через лестницы, люки и
 * проёмы — вверх по этажам до чердака и вниз в подвал. Двор и небо не захватываются.
 */
public final class ВысотаДома {
    private ВысотаДома() {}

    static final int ВВЕРХ = 48, ВНИЗ = 32, КЛЕТОК = 300_000;

    /** {низ, верх} дома по прямоугольнику x1..x2, z1..z2 (включительно) и полу y0; null — внутри нет воздуха под крышей или чанки не загружены. */
    public static int[] найти(ServerLevel мир, int x1, int x2, int z1, int z2, int y0) {
        for (int x = x1; x <= x2 + 15; x += 16) for (int z = z1; z <= z2 + 15; z += 16)
            if (!мир.hasChunk(Math.min(x, x2) >> 4, Math.min(z, z2) >> 4)) return null;
        int sx = x2 - x1 + 1, sz = z2 - z1 + 1;
        int низМира = мир.getMinY(), верхМира = мир.getMaxY() - 1;
        int ylo = Math.max(низМира, y0 - ВНИЗ), yhi = Math.min(верхМира, y0 + ВВЕРХ);
        if (ylo >= yhi) return null;
        int[] крыша = new int[sx * sz];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < sx; i++) for (int k = 0; k < sz; k++) {
            int верх = Integer.MIN_VALUE;
            for (int y = yhi; y >= ylo; y--) {
                BlockState s = мир.getBlockState(p.set(x1 + i, y, z1 + k));
                if (!s.isAir() && !s.canBeReplaced() && !(s.getBlock() instanceof LeavesBlock)) { верх = y; break; }
            }
            крыша[i * sz + k] = верх;
        }
        int sy = yhi - ylo + 1;
        boolean[] был = new boolean[sx * sz * sy];
        ArrayDeque<int[]> очередь = new ArrayDeque<>();
        for (int i = 0; i < sx; i++) for (int k = 0; k < sz; k++) {
            int y = y0 + 1;
            if (y > yhi || y >= крыша[i * sz + k] || !проход(мир, p.set(x1 + i, y, z1 + k))) continue;
            был[(i * sz + k) * sy + (y - ylo)] = true;
            очередь.add(new int[]{i, y, k});
        }
        if (очередь.isEmpty()) return null;
        int мин = Integer.MAX_VALUE, макс = Integer.MIN_VALUE, клеток = 0;
        int[][] шаги = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!очередь.isEmpty() && клеток++ < КЛЕТОК) {
            int[] c = очередь.poll();
            мин = Math.min(мин, c[1]); макс = Math.max(макс, c[1]);
            for (int[] ш : шаги) {
                int i = c[0] + ш[0], y = c[1] + ш[1], k = c[2] + ш[2];
                if (i < 0 || k < 0 || i >= sx || k >= sz || y < ylo || y > yhi) continue;
                int н = (i * sz + k) * sy + (y - ylo);
                if (был[н] || y >= крыша[i * sz + k]) continue;
                был[н] = true;
                if (проход(мир, p.set(x1 + i, y, z1 + k))) очередь.add(new int[]{i, y, k});
            }
        }
        return new int[]{мин - 1, макс + 1};
    }

    /** Можно стоять/пройти: не жидкость и не непрозрачный полный блок (лестницы, люки, ступени, плиты, сундуки — можно). */
    static boolean проход(ServerLevel мир, BlockPos p) {
        BlockState s = мир.getBlockState(p);
        if (!s.getFluidState().isEmpty()) return false;
        return s.isAir() || !s.isCollisionShapeFullBlock(мир, p);
    }
}
