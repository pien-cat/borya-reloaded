package net.donila.friend.diary;

import net.donila.friend.port.Порт26;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class Where {
   static final int ПОД_ЗЕМЛЁЙ = 4;
   static final int ПЕЩЕРА = 150;
   static final int УЩЕЛЬЕ = 8;
   static final int ВОЗДУХ_ДАЛЬ = 8;
   static final int ВОЗДУХА_НЕ_БОЛЬШЕ = 2000;
   static final int ЯМА_ВЫШЕ = 2;
   static final int ЯМА_ДАЛЬ = 3;
   static final int ЯМА_СТОРОН = 7;
   static final int ВОДА_ДАЛЬ = 4;
   static final int ОТКРЫТАЯ_ДАЛЬ = 8;
   static final int ОТКРЫТАЯ_ВНИЗ = 20;
   static final int ЛУЖА = 12;
   static final int ПРУД = 250;
   static final int ВОДЫ_НЕ_БОЛЬШЕ = 400;
   static final int ШАХТА_ГЛУБЖЕ = 5;
   static final int ШАХТА_КРЫША = 3;
   private static final Map<ServerLevel, EnumMap<Types, Long2IntOpenHashMap>> РЕЛЬЕФ = new WeakHashMap<>();
   static final int КРЫША_ДАЛЬ = 64;

   private Where() {
   }

   public static String словами(ServerLevel мир, BlockPos ноги) {
      return разобрать(мир, ноги).словами();
   }

   public static Where.Место разобрать(ServerLevel мир, BlockPos ноги) {
      int крыша = крыша(мир, ноги);
      int рельеф = рельеф(мир, ноги.getX(), ноги.getZ(), Types.WORLD_SURFACE_WG);
      int ниже = рельеф - ноги.getY();
      Holder<Biome> биом = мир.getBiome(ноги);
      String имяБиома = биом.unwrapKey().map(к -> к.identifier().getPath()).orElse("?");
      String вВоде = вВоде(мир, ноги);
      if (постройка(мир, ноги, StructureTags.MINESHAFT)) {
         return new Where.Место(
            вВоде.isEmpty()
               ? "\u0432 \u0437\u0430\u0431\u0440\u043e\u0448\u0435\u043d\u043d\u043e\u0439 \u0448\u0430\u0445\u0442\u0435"
               : вВоде + ", \u0432 \u0437\u0430\u0431\u0440\u043e\u0448\u0435\u043d\u043d\u043e\u0439 \u0448\u0430\u0445\u0442\u0435",
            имяБиома,
            крыша,
            ниже,
            0,
            0,
            0
         );
      } else if (крыша > 0) {
         if (ниже < 4) {
            List<String> части = new ArrayList<>();
            части.add("\u043f\u043e\u0434 \u043a\u0440\u044b\u0448\u0435\u0439");
            if (!вВоде.isEmpty()) {
               части.add(вВоде);
            }

            сверху(мир, ноги, биом, части, !вВоде.isEmpty());
            return new Where.Место(String.join(", ", части), имяБиома, крыша, ниже, 0, 0, 0);
         } else {
            int воздуха = залить(
               мир,
               ноги,
               2000,
               клетка -> Math.abs(клетка.getX() - ноги.getX()) <= 8
                  && Math.abs(клетка.getY() - ноги.getY()) <= 8
                  && Math.abs(клетка.getZ() - ноги.getZ()) <= 8
                  && мир.getBlockState(клетка).isAir()
            );
            String подЗемлёй = !подземный(биом) && воздуха < 150
               ? "\u043f\u043e\u0434 \u0437\u0435\u043c\u043b\u0451\u0439"
               : "\u0432 \u043f\u0435\u0449\u0435\u0440\u0435";
            return new Where.Место(вВоде.isEmpty() ? подЗемлёй : вВоде + ", " + подЗемлёй, имяБиома, крыша, ниже, воздуха, 0, 0);
         }
      } else {
         List<String> части = new ArrayList<>();
         if (!вВоде.isEmpty()) {
            части.add(вВоде);
            сверху(мир, ноги, биом, части, true);
            return new Where.Место(String.join(", ", части), имяБиома, крыша, ниже, 0, 0, 0);
         } else {
            int яма = яма(мир, ноги);
            if (яма >= 7) {
               части.add("\u0432 \u044f\u043c\u0435");
            } else if (ниже >= 8) {
               части.add("\u0432 \u0443\u0449\u0435\u043b\u044c\u0435");
            }

            int воды = сверху(мир, ноги, биом, части, false);
            return new Where.Место(String.join(", ", части), имяБиома, крыша, ниже, 0, воды, яма);
         }
      }
   }

   private static String вВоде(ServerLevel мир, BlockPos ноги) {
      if (!мир.getFluidState(ноги).is(FluidTags.WATER)) {
         return "";
      } else {
         int воды = залить(мир, ноги, 400, гдеx -> мир.getFluidState(гдеx).is(FluidTags.WATER));
         Holder<Biome> чья = мир.getBiome(ноги);
         String где = воды < 12
            ? "\u0432 \u043b\u0443\u0436\u0435"
            : (
               воды < 250
                  ? "\u0432 \u043f\u0440\u0443\u0434\u0443"
                  : (
                     !чья.is(BiomeTags.IS_OCEAN) && !чья.is(BiomeTags.IS_BEACH) && !чья.is(Biomes.STONY_SHORE)
                        ? (чья.is(BiomeTags.IS_RIVER) ? "\u0432 \u0440\u0435\u043a\u0435" : "\u0432 \u043e\u0437\u0435\u0440\u0435")
                        : "\u0432 \u043c\u043e\u0440\u0435"
                  )
            );
         return мир.getFluidState(ноги.above()).is(FluidTags.WATER) ? "\u043f\u043e\u0434 \u0432\u043e\u0434\u043e\u0439, " + где : где;
      }
   }

   private static int сверху(ServerLevel мир, BlockPos ноги, Holder<Biome> биом, List<String> части, boolean вВоде) {
      if (постройка(мир, ноги, StructureTags.VILLAGE)) {
         части.add("\u0432 \u0434\u0435\u0440\u0435\u0432\u043d\u0435");
      }

      String край = край(биом);
      if (!край.isEmpty() && (!вВоде || !водный(биом))) {
         части.add(край);
      }

      if (!вВоде && !водный(биом)) {
         BlockPos вода = вода(мир, ноги);
         if (вода == null) {
            return 0;
         } else {
            int воды = залить(мир, вода, 400, где -> мир.getFluidState(где).is(FluidTags.WATER));
            if (воды < 12) {
               части.add("\u0443 \u043b\u0443\u0436\u0438");
            } else if (воды < 250) {
               части.add("\u0443 \u043f\u0440\u0443\u0434\u0430");
            } else {
               Holder<Biome> чья = мир.getBiome(вода);
               части.add(
                  !чья.is(BiomeTags.IS_OCEAN) && !чья.is(BiomeTags.IS_BEACH)
                     ? (чья.is(BiomeTags.IS_RIVER) ? "\u0443 \u0440\u0435\u043a\u0438" : "\u0443 \u043e\u0437\u0435\u0440\u0430")
                     : "\u0443 \u043c\u043e\u0440\u044f"
               );
            }

            return воды;
         }
      } else {
         return 0;
      }
   }

   static String край(Holder<Biome> биом) {
      if (биом.is(BiomeTags.IS_RIVER)) {
         return "\u0443 \u0440\u0435\u043a\u0438";
      } else if (биом.is(BiomeTags.IS_BEACH) || биом.is(Biomes.STONY_SHORE)) {
         return "\u043d\u0430 \u0431\u0435\u0440\u0435\u0433\u0443";
      } else if (биом.is(BiomeTags.IS_OCEAN)) {
         return "\u0443 \u043c\u043e\u0440\u044f";
      } else if (биом.is(Biomes.SWAMP) || биом.is(Biomes.MANGROVE_SWAMP)) {
         return "\u043d\u0430 \u0431\u043e\u043b\u043e\u0442\u0435";
      } else if (подземный(биом)) {
         return "\u0432 \u043f\u0435\u0449\u0435\u0440\u0435";
      } else if (биом.is(Biomes.MUSHROOM_FIELDS)) {
         return "\u043d\u0430 \u0433\u0440\u0438\u0431\u043d\u043e\u043c \u043e\u0441\u0442\u0440\u043e\u0432\u0435";
      } else if (биом.is(Biomes.DESERT)) {
         return "\u0432 \u043f\u0443\u0441\u0442\u044b\u043d\u0435";
      } else if (биом.is(BiomeTags.IS_BADLANDS)) {
         return "\u0432 \u043f\u0443\u0441\u0442\u043e\u0448\u0438";
      } else if (биом.is(BiomeTags.IS_JUNGLE)) {
         return "\u0432 \u0434\u0436\u0443\u043d\u0433\u043b\u044f\u0445";
      } else if (биом.is(BiomeTags.IS_SAVANNA)) {
         return "\u0432 \u0441\u0430\u0432\u0430\u043d\u043d\u0435";
      } else if (биом.is(Biomes.CHERRY_GROVE)) {
         return "\u0432 \u0432\u0438\u0448\u043d\u0451\u0432\u043e\u0439 \u0440\u043e\u0449\u0435";
      } else if (биом.is(Biomes.MEADOW)) {
         return "\u043d\u0430 \u043b\u0443\u0433\u0443";
      } else if (биом.is(BiomeTags.IS_MOUNTAIN)) {
         return "\u0432 \u0433\u043e\u0440\u0430\u0445";
      } else if (биом.is(BiomeTags.IS_TAIGA)) {
         return "\u0432 \u0442\u0430\u0439\u0433\u0435";
      } else if (биом.is(BiomeTags.IS_FOREST)) {
         return "\u0432 \u043b\u0435\u0441\u0443";
      } else if (биом.is(BiomeTags.IS_HILL)) {
         return "\u043d\u0430 \u0445\u043e\u043b\u043c\u0430\u0445";
      } else if (биом.is(Biomes.SNOWY_PLAINS) || биом.is(Biomes.ICE_SPIKES)) {
         return "\u043d\u0430 \u0441\u043d\u0435\u0436\u043d\u043e\u0439 \u0440\u0430\u0432\u043d\u0438\u043d\u0435";
      } else {
         return !биом.is(Biomes.PLAINS) && !биом.is(Biomes.SUNFLOWER_PLAINS) ? "" : "\u0432 \u043f\u043e\u043b\u0435";
      }
   }

   private static boolean водный(Holder<Biome> биом) {
      return биом.is(BiomeTags.IS_RIVER) || биом.is(BiomeTags.IS_BEACH) || биом.is(Biomes.STONY_SHORE) || биом.is(BiomeTags.IS_OCEAN);
   }

   private static boolean подземный(Holder<Biome> биом) {
      return биом.is(Biomes.DRIPSTONE_CAVES) || биом.is(Biomes.LUSH_CAVES) || биом.is(Biomes.DEEP_DARK);
   }

   private static boolean постройка(ServerLevel мир, BlockPos ноги, TagKey<Structure> род) {
      return мир.structureManager().getStructureWithPieceAt(ноги, род).isValid();
   }

   public static boolean вШахте(ServerLevel мир, BlockPos ноги) {
      return подЗемлёй(мир, ноги) || мир.dimensionType().hasSkyLight() && постройка(мир, ноги, StructureTags.MINESHAFT);
   }

   public static boolean подЗемлёй(ServerLevel мир, BlockPos ноги) {
      if (!мир.dimensionType().hasSkyLight()) {
         return false;
      } else {
         int ниже = нижеРельефа(мир, ноги);
         return ниже >= 8 || ниже >= 5 && крыша(мир, ноги) >= 3;
      }
   }

   public static int нижеРельефа(ServerLevel мир, BlockPos ноги) {
      return рельеф(мир, ноги.getX(), ноги.getZ(), Types.OCEAN_FLOOR_WG) - ноги.getY();
   }

   public static synchronized int рельеф(ServerLevel мир, int x, int z, Types тип) {
      Long2IntOpenHashMap карта = РЕЛЬЕФ.computeIfAbsent(мир, м -> new EnumMap<>(Types.class)).computeIfAbsent(тип, т -> {
         Long2IntOpenHashMap к = new Long2IntOpenHashMap();
         к.defaultReturnValue(Integer.MIN_VALUE);
         return к;
      });
      long клетка = (long)x << 32 | z & 4294967295L;
      int y = карта.get(клетка);
      if (y == Integer.MIN_VALUE) {
         y = мир.getChunkSource().getGenerator().getBaseHeight(x, z, тип, мир, мир.getChunkSource().randomState());
         карта.put(клетка, y);
      }

      return y;
   }

   public static boolean подКрышей(ServerLevel мир, BlockPos ноги) {
      return крыша(мир, ноги) > 0;
   }

   private static int крыша(ServerLevel мир, BlockPos ноги) {
      int верх = Math.min(мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, ноги.getX(), ноги.getZ()), ноги.getY() + 2 + 64);
      int твёрдых = 0;
      MutableBlockPos клетка = new MutableBlockPos();

      for (int y = ноги.getY() + 2; y < верх; y++) {
         BlockState блок = мир.getBlockState(клетка.set(ноги.getX(), y, ноги.getZ()));
         if (Порт26.blocksMotion(блок) && !(блок.getBlock() instanceof LeavesBlock)) {
            твёрдых++;
         }
      }

      return твёрдых;
   }

   private static int яма(ServerLevel мир, BlockPos ноги) {
      int выше = 0;

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            if (dx != 0 || dz != 0) {
               int x = ноги.getX() + dx * 3;
               int z = ноги.getZ() + dz * 3;
               if (мир.hasChunkAt(new BlockPos(x, ноги.getY(), z))) {
                  boolean стоит = мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z) >= ноги.getY() + 2;
                  boolean рельеф = рельеф(мир, x, z, Types.WORLD_SURFACE_WG) >= ноги.getY() + 2;
                  if (стоит && рельеф) {
                     выше++;
                  }
               }
            }
         }
      }

      return выше;
   }

   private static BlockPos вода(ServerLevel мир, BlockPos ноги) {
      for (BlockPos клетка : BlockPos.withinBoxByManhattanDistance(ноги, 4, 2, 4)) {
         if (мир.hasChunkAt(клетка) && мир.getFluidState(клетка).is(FluidTags.WATER)) {
            return клетка.immutable();
         }
      }

      return открытаяВода(мир, ноги);
   }

   private static BlockPos открытаяВода(ServerLevel мир, BlockPos ноги) {
      BlockPos ближняя = null;
      double ближе = Double.MAX_VALUE;

      for (int dx = -8; dx <= 8; dx++) {
         for (int dz = -8; dz <= 8; dz++) {
            if (dx * dx + dz * dz <= 64) {
               int x = ноги.getX() + dx;
               int z = ноги.getZ() + dz;
               if (мир.hasChunkAt(new BlockPos(x, ноги.getY(), z))) {
                  BlockPos верх = new BlockPos(x, мир.getHeight(Types.WORLD_SURFACE, x, z) - 1, z);
                  if (верх.getY() >= ноги.getY() - 20 && верх.getY() <= ноги.getY() + 2 && мир.getFluidState(верх).is(FluidTags.WATER)) {
                     double даль = верх.distSqr(ноги);
                     if (даль < ближе) {
                        ближняя = верх;
                        ближе = даль;
                     }
                  }
               }
            }
         }
      }

      return ближняя;
   }

   private static int залить(ServerLevel мир, BlockPos начало, int предел, Predicate<BlockPos> годится) {
      Set<BlockPos> было = new HashSet<>();
      ArrayDeque<BlockPos> очередь = new ArrayDeque<>();
      очередь.add(начало);
      было.add(начало);
      int сколько = 0;

      while (!очередь.isEmpty() && сколько < предел) {
         BlockPos клетка = очередь.poll();
         if (мир.hasChunkAt(клетка) && годится.test(клетка)) {
            сколько++;

            for (Direction куда : Direction.values()) {
               BlockPos рядом = клетка.relative(куда);
               if (было.add(рядом)) {
                  очередь.add(рядом);
               }
            }
         }
      }

      return сколько;
   }

   public record Место(String словами, String биом, int крыша, int ниже, int воздуха, int воды, int яма) {
   }
}
