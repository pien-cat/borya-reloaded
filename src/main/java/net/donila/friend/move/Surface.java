package net.donila.friend.move;

import java.util.concurrent.CompletableFuture;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;

public final class Surface {
   public static final int NEAR = 48;
   private static final int FAR = 512;
   private static final int FAR_STEP = 16;
   static final int НЕБО_РЯДОМ = 6;

   private Surface() {
   }

   public static Surface.Exit find(ServerLevel level, BlockPos from) {
      Surface.Exit near = near(level, from);
      return near != null ? near : fromMap(level, from);
   }

   public static Surface.Exit near(ServerLevel level, BlockPos from) {
      Surface.Exit небо = небоРядом(level, from);
      if (небо != null) {
         return небо;
      } else if (open(level, from.getX(), from.getZ(), from.getY())) {
         return new Surface.Exit(top(level, from.getX(), from.getZ()), "\u0441\u0432\u043e\u0439 \u0441\u0442\u043e\u043b\u0431");
      } else {
         for (int d = 1; d <= 48; d++) {
            for (int dx = -d; dx <= d; dx++) {
               for (int dz = -d; dz <= d; dz++) {
                  if (Math.max(Math.abs(dx), Math.abs(dz)) == d) {
                     int x = from.getX() + dx;
                     int z = from.getZ() + dz;
                     if (level.getChunkSource().hasChunk(x >> 4, z >> 4) && open(level, x, z, from.getY())) {
                        return new Surface.Exit(top(level, x, z), "\u0441\u0443\u0445\u043e\u0439 \u0441\u0442\u043e\u043b\u0431 \u0432 " + d + " \u0431\u043b");
                     }
                  }
               }
            }
         }

         return null;
      }
   }

   private static Surface.Exit небоРядом(ServerLevel level, BlockPos from) {
      for (int d = 1; d <= 6; d++) {
         for (int dx = -d; dx <= d; dx++) {
            for (int dz = -d; dz <= d; dz++) {
               if (Math.max(Math.abs(dx), Math.abs(dz)) == d) {
                  int x = from.getX() + dx;
                  int z = from.getZ() + dz;
                  if (level.getChunkSource().hasChunk(x >> 4, z >> 4)) {
                     for (int dy : new int[]{0, 1, -1}) {
                        BlockPos ноги = new BlockPos(x, from.getY() + dy, z);
                        if (outside(level, ноги) && Terrain.standable(level, ноги, 1.9)) {
                           return new Surface.Exit(ноги, "\u043d\u0435\u0431\u043e \u0440\u044f\u0434\u043e\u043c \u0432 " + d + " \u0431\u043b");
                        }
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   public static CompletableFuture<Surface.Exit> farLater(ServerLevel level, BlockPos from) {
      BlockPos at = from.immutable();
      return CompletableFuture.supplyAsync(() -> fromMap(level, at), Util.backgroundExecutor());
   }

   public static boolean outside(ServerLevel level, BlockPos feet) {
      return level.getFluidState(feet).isEmpty() && feet.getY() >= level.getSeaLevel() - 1
         ? feet.getY() >= level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ())
         : false;
   }

   private static BlockPos top(ServerLevel level, int x, int z) {
      return new BlockPos(x, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
   }

   private static boolean open(ServerLevel level, int x, int z, int feetY) {
      int top = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
      if (!level.getFluidState(new BlockPos(x, top - 1, z)).isEmpty()) {
         return false;
      } else {
         for (int y = feetY + 1; y < top; y++) {
            BlockPos cell = new BlockPos(x, y, z);
            if (!level.getFluidState(cell).isEmpty()) {
               return false;
            }

            for (Direction side : Plane.HORIZONTAL) {
               FluidState fluid = level.getFluidState(cell.relative(side));
               if (!fluid.isEmpty() && fluid.isSource()) {
                  return false;
               }
            }
         }

         return true;
      }
   }

   private static Surface.Exit fromMap(ServerLevel level, BlockPos from) {
      ServerChunkCache source = level.getChunkSource();
      ChunkGenerator generator = source.getGenerator();
      RandomState random = source.randomState();
      int sea = level.getSeaLevel();

      for (int d = 64; d <= 512; d += 16) {
         BlockPos best = null;
         double bestGap = Double.MAX_VALUE;

         for (int dx = -d; dx <= d; dx += 16) {
            for (int dz = -d; dz <= d; dz += 16) {
               if (Math.max(Math.abs(dx), Math.abs(dz)) == d) {
                  int x = from.getX() + dx;
                  int z = from.getZ() + dz;
                  int ground = generator.getBaseHeight(x, z, Types.OCEAN_FLOOR_WG, level, random);
                  if (ground > sea) {
                     double gap = (double)dx * dx + (double)dz * dz;
                     if (gap < bestGap) {
                        bestGap = gap;
                        best = new BlockPos(x, ground, z);
                     }
                  }
               }
            }
         }

         if (best != null) {
            return new Surface.Exit(
               best, "\u0441\u0443\u0448\u0430 \u043f\u043e \u043a\u0430\u0440\u0442\u0435 \u043c\u0438\u0440\u0430 \u0432 " + d + " \u0431\u043b"
            );
         }
      }

      return null;
   }

   public record Exit(BlockPos feet, String how) {
   }
}
