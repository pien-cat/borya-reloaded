package net.donila.friend.home;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class Structures {
   public static final String ЧУЖАЯ = "\u0447\u0443\u0436\u0430\u044f \u043f\u043e\u0441\u0442\u0440\u043e\u0439\u043a\u0430";
   public static final String ПОДЗЕМЕЛЬЕ = "\u043f\u043e\u0434\u0437\u0435\u043c\u0435\u043b\u044c\u0435";
   private static final int РАССАДНИК = 8;
   private static final Map<String, String[]> ТАБЛИЦА = Map.ofEntries(
      Map.entry(
         "village_plains",
         new String[]{
            "\u0434\u0435\u0440\u0435\u0432\u043d\u044f \u043d\u0430 \u0440\u0430\u0432\u043d\u0438\u043d\u0435", "\u0434\u0435\u0440\u0435\u0432\u043d\u044f"
         }
      ),
      Map.entry(
         "village_desert",
         new String[]{
            "\u0434\u0435\u0440\u0435\u0432\u043d\u044f \u0432 \u043f\u0443\u0441\u0442\u044b\u043d\u0435", "\u0434\u0435\u0440\u0435\u0432\u043d\u044f"
         }
      ),
      Map.entry(
         "village_savanna",
         new String[]{
            "\u0434\u0435\u0440\u0435\u0432\u043d\u044f \u0432 \u0441\u0430\u0432\u0430\u043d\u043d\u0435", "\u0434\u0435\u0440\u0435\u0432\u043d\u044f"
         }
      ),
      Map.entry(
         "village_snowy",
         new String[]{"\u0434\u0435\u0440\u0435\u0432\u043d\u044f \u0432 \u0441\u043d\u0435\u0433\u0430\u0445", "\u0434\u0435\u0440\u0435\u0432\u043d\u044f"}
      ),
      Map.entry(
         "village_taiga",
         new String[]{"\u0434\u0435\u0440\u0435\u0432\u043d\u044f \u0432 \u0442\u0430\u0439\u0433\u0435", "\u0434\u0435\u0440\u0435\u0432\u043d\u044f"}
      ),
      Map.entry(
         "pillager_outpost",
         new String[]{"\u0430\u0432\u0430\u043d\u043f\u043e\u0441\u0442 \u0440\u0430\u0437\u0431\u043e\u0439\u043d\u0438\u043a\u043e\u0432"}
      ),
      Map.entry("mansion", new String[]{"\u043b\u0435\u0441\u043d\u043e\u0439 \u043e\u0441\u043e\u0431\u043d\u044f\u043a"}),
      Map.entry("jungle_pyramid", new String[]{"\u0445\u0440\u0430\u043c \u0432 \u0434\u0436\u0443\u043d\u0433\u043b\u044f\u0445"}),
      Map.entry("desert_pyramid", new String[]{"\u043f\u0438\u0440\u0430\u043c\u0438\u0434\u0430 \u0432 \u043f\u0443\u0441\u0442\u044b\u043d\u0435"}),
      Map.entry("igloo", new String[]{"\u0438\u0433\u043b\u0443"}),
      Map.entry("swamp_hut", new String[]{"\u0445\u0438\u0436\u0438\u043d\u0430 \u0432\u0435\u0434\u044c\u043c\u044b"}),
      Map.entry(
         "shipwreck",
         new String[]{
            "\u0437\u0430\u0442\u043e\u043d\u0443\u0432\u0448\u0438\u0439 \u043a\u043e\u0440\u0430\u0431\u043b\u044c",
            "\u043a\u043e\u0440\u0430\u0431\u043b\u044c"
         }
      ),
      Map.entry(
         "shipwreck_beached",
         new String[]{
            "\u043a\u043e\u0440\u0430\u0431\u043b\u044c \u043d\u0430 \u0431\u0435\u0440\u0435\u0433\u0443", "\u043a\u043e\u0440\u0430\u0431\u043b\u044c"
         }
      ),
      Map.entry("stronghold", new String[]{"\u043a\u0440\u0435\u043f\u043e\u0441\u0442\u044c"}),
      Map.entry("monument", new String[]{"\u043f\u043e\u0434\u0432\u043e\u0434\u043d\u0430\u044f \u043a\u0440\u0435\u043f\u043e\u0441\u0442\u044c"}),
      Map.entry("ocean_ruin_cold", new String[]{"\u043f\u043e\u0434\u0432\u043e\u0434\u043d\u044b\u0435 \u0440\u0443\u0438\u043d\u044b"}),
      Map.entry("ocean_ruin_warm", new String[]{"\u043f\u043e\u0434\u0432\u043e\u0434\u043d\u044b\u0435 \u0440\u0443\u0438\u043d\u044b"}),
      Map.entry(
         "fortress", new String[]{"\u043a\u0440\u0435\u043f\u043e\u0441\u0442\u044c \u041d\u0438\u0436\u043d\u0435\u0433\u043e \u043c\u0438\u0440\u0430"}
      ),
      Map.entry("bastion_remnant", new String[]{"\u0431\u0430\u0441\u0442\u0438\u043e\u043d"}),
      Map.entry("end_city", new String[]{"\u0433\u043e\u0440\u043e\u0434 \u041a\u0440\u0430\u044f"}),
      Map.entry("ancient_city", new String[]{"\u0434\u0440\u0435\u0432\u043d\u0438\u0439 \u0433\u043e\u0440\u043e\u0434"}),
      Map.entry("trail_ruins", new String[]{"\u0440\u0443\u0438\u043d\u044b \u0442\u0440\u043e\u043f"}),
      Map.entry(
         "trial_chambers", new String[]{"\u0438\u0441\u043f\u044b\u0442\u0430\u0442\u0435\u043b\u044c\u043d\u044b\u0435 \u043f\u0430\u043b\u0430\u0442\u044b"}
      ),
      Map.entry("mineshaft", new String[]{"\u0437\u0430\u0431\u0440\u043e\u0448\u0435\u043d\u043d\u0430\u044f \u0448\u0430\u0445\u0442\u0430"}),
      Map.entry("mineshaft_mesa", new String[]{"\u0437\u0430\u0431\u0440\u043e\u0448\u0435\u043d\u043d\u0430\u044f \u0448\u0430\u0445\u0442\u0430"}),
      Map.entry("ruined_portal", new String[]{"\u0440\u0430\u0437\u0440\u0443\u0448\u0435\u043d\u043d\u044b\u0439 \u043f\u043e\u0440\u0442\u0430\u043b"}),
      Map.entry("ruined_portal_desert", new String[]{"\u0440\u0430\u0437\u0440\u0443\u0448\u0435\u043d\u043d\u044b\u0439 \u043f\u043e\u0440\u0442\u0430\u043b"}),
      Map.entry("ruined_portal_jungle", new String[]{"\u0440\u0430\u0437\u0440\u0443\u0448\u0435\u043d\u043d\u044b\u0439 \u043f\u043e\u0440\u0442\u0430\u043b"}),
      Map.entry("ruined_portal_swamp", new String[]{"\u0440\u0430\u0437\u0440\u0443\u0448\u0435\u043d\u043d\u044b\u0439 \u043f\u043e\u0440\u0442\u0430\u043b"}),
      Map.entry(
         "ruined_portal_mountain", new String[]{"\u0440\u0430\u0437\u0440\u0443\u0448\u0435\u043d\u043d\u044b\u0439 \u043f\u043e\u0440\u0442\u0430\u043b"}
      ),
      Map.entry("ruined_portal_ocean", new String[]{"\u0440\u0430\u0437\u0440\u0443\u0448\u0435\u043d\u043d\u044b\u0439 \u043f\u043e\u0440\u0442\u0430\u043b"}),
      Map.entry("ruined_portal_nether", new String[]{"\u0440\u0430\u0437\u0440\u0443\u0448\u0435\u043d\u043d\u044b\u0439 \u043f\u043e\u0440\u0442\u0430\u043b"}),
      Map.entry("nether_fossil", new String[]{"\u043e\u043a\u0430\u043c\u0435\u043d\u0435\u043b\u043e\u0441\u0442\u044c"}),
      Map.entry("buried_treasure", new String[]{"\u043a\u043b\u0430\u0434"})
   );

   private Structures() {
   }

   public static Set<String> имена() {
      return new TreeSet<>(ТАБЛИЦА.keySet());
   }

   public static boolean знаем(Identifier имя) {
      return "minecraft".equals(имя.getNamespace()) && ТАБЛИЦА.containsKey(имя.getPath());
   }

   public static StructureStart поставить(ServerLevel мир, Identifier имя, BlockPos где) {
      Registry<Structure> реестр = мир.registryAccess().lookupOrThrow(Registries.STRUCTURE);
      net.minecraft.core.Holder.Reference<Structure> держатель = реестр.get(имя).orElse(null);
      if (держатель == null) {
         return null;
      } else {
         Structure постройка = держатель.value();
         ChunkGenerator генератор = мир.getChunkSource().getGenerator();
         StructureStart начало = постройка.generate(
            держатель,
            мир.dimension(),
            мир.registryAccess(),
            генератор,
            генератор.getBiomeSource(),
            мир.getChunkSource().randomState().createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED),
            мир.getChunkSource().randomState(),
            мир.getServer().getStructureTemplateManager(),
            мир.getSeed(),
            ChunkPos.containing(где),
            0,
            мир,
            биом -> true
         );
         if (!начало.isValid()) {
            return null;
         } else {
            BoundingBox рамка = начало.getBoundingBox();
            ChunkPos от = new ChunkPos(рамка.minX() >> 4, рамка.minZ() >> 4);
            ChunkPos до = new ChunkPos(рамка.maxX() >> 4, рамка.maxZ() >> 4);
            long домашний = начало.getChunkPos().pack();
            ChunkPos.rangeClosed(от, до)
               .forEach(
                  кусок -> {
                     начало.placeInChunk(
                        мир,
                        мир.structureManager(),
                        генератор,
                        мир.getRandom(),
                        new BoundingBox(
                           кусок.getMinBlockX(),
                           мир.getMinY(),
                           кусок.getMinBlockZ(),
                           кусок.getMaxBlockX(),
                           мир.getMaxY(),
                           кусок.getMaxBlockZ()
                        ),
                        кусок
                     );
                     мир.getChunk(кусок.x(), кусок.z()).addReferenceForStructure(постройка, домашний);
                  }
               );
            мир.getChunk(начало.getChunkPos().x(), начало.getChunkPos().z()).setStartForStructure(постройка, начало);
            return начало;
         }
      }
   }

   public static Set<String> метки() {
      Set<String> все = new LinkedHashSet<>();

      for (String[] м : ТАБЛИЦА.values()) {
         for (String одна : м) {
            все.add(одна);
         }
      }

      все.add("\u0447\u0443\u0436\u0430\u044f \u043f\u043e\u0441\u0442\u0440\u043e\u0439\u043a\u0430");
      все.add("\u043f\u043e\u0434\u0437\u0435\u043c\u0435\u043b\u044c\u0435");
      return все;
   }

   public static boolean естьЧасть(ServerLevel мир, BlockPos где) {
      for (Structure постройка : мир.structureManager().getAllStructuresAt(где).keySet()) {
         StructureStart начало = мир.structureManager().getStructureWithPieceAt(где.getX(), где.getY(), где.getZ(), постройка);
         if (начало != null && начало.isValid()) {
            return true;
         }
      }

      return false;
   }

   public static Structures.Постройка какая(ServerLevel мир, BlockPos где) {
      Registry<Structure> реестр = мир.registryAccess().lookupOrThrow(Registries.STRUCTURE);

      for (Structure постройка : мир.structureManager().getAllStructuresAt(где).keySet()) {
         StructureStart начало = мир.structureManager().getStructureWithPieceAt(где.getX(), где.getY(), где.getZ(), постройка);
         if (начало != null && начало.isValid()) {
            Identifier имя = реестр.getKey(постройка);
            String[] м = имя != null && "minecraft".equals(имя.getNamespace()) ? ТАБЛИЦА.get(имя.getPath()) : null;
            String часть = часть(начало, где);
            if (м == null) {
               return new Structures.Постройка(
                  "\u0447\u0443\u0436\u0430\u044f \u043f\u043e\u0441\u0442\u0440\u043e\u0439\u043a\u0430",
                  null,
                  (имя == null ? "?" : имя.toString()) + " " + часть
               );
            }

            return new Structures.Постройка(м[0], м.length > 1 ? м[1] : null, часть);
         }
      }

      return рассадник(мир, где) ? new Structures.Постройка("\u043f\u043e\u0434\u0437\u0435\u043c\u0435\u043b\u044c\u0435", null, "") : null;
   }

   public static boolean уДеревни(ServerLevel мир, BlockPos где, int блоков) {
      Registry<Structure> реестр = мир.registryAccess().lookupOrThrow(Registries.STRUCTURE);
      int cx = где.getX() >> 4;
      int cz = где.getZ() >> 4;
      int вокруг = (блоков >> 4) + 1;
      double предел = (double)блоков * блоков;

      for (int dx = -вокруг; dx <= вокруг; dx++) {
         for (int dz = -вокруг; dz <= вокруг; dz++) {
            if (мир.hasChunk(cx + dx, cz + dz)) {
               for (StructureStart начало : мир.structureManager().startsForStructure(cx + dx, cz + dz, постройка -> деревня(реестр, постройка))) {
                  if (начало.isValid()) {
                     for (StructurePiece кусок : начало.getPieces()) {
                        BoundingBox р = кусок.getBoundingBox();
                        double x = Math.max(Math.max(р.minX() - где.getX(), 0), где.getX() - р.maxX());
                        double z = Math.max(Math.max(р.minZ() - где.getZ(), 0), где.getZ() - р.maxZ());
                        if (x * x + z * z < предел) {
                           return true;
                        }
                     }
                  }
               }
            }
         }
      }

      return false;
   }

   private static boolean деревня(Registry<Structure> реестр, Structure постройка) {
      Identifier имя = реестр.getKey(постройка);
      String[] м = имя != null && "minecraft".equals(имя.getNamespace()) ? ТАБЛИЦА.get(имя.getPath()) : null;
      if (м == null) {
         return false;
      } else {
         for (String одна : м) {
            if ("\u0434\u0435\u0440\u0435\u0432\u043d\u044f".equals(одна)) {
               return true;
            }
         }

         return false;
      }
   }

   private static String часть(StructureStart начало, BlockPos где) {
      for (StructurePiece кусок : начало.getPieces()) {
         if (кусок.getBoundingBox().isInside(где)) {
            if (кусок instanceof PoolElementStructurePiece из) {
               String s = из.getElement().toString();
               int с = s.indexOf("Left[");
               int по = с < 0 ? -1 : s.indexOf(93, с);
               return с >= 0 && по >= 0 ? s.substring(с + 5, по).replace("minecraft:", "") : s;
            }

            return кусок.getClass().getSimpleName();
         }
      }

      return "";
   }

   private static boolean рассадник(ServerLevel мир, BlockPos где) {
      MutableBlockPos p = new MutableBlockPos();

      for (int x = -8; x <= 8; x++) {
         for (int y = -8; y <= 8; y++) {
            for (int z = -8; z <= 8; z++) {
               p.set(где.getX() + x, где.getY() + y, где.getZ() + z);
               if (мир.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) != null && мир.getBlockState(p).is(Blocks.SPAWNER)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public record Постройка(String метка, String группа, String часть) {
      public Set<String> метки() {
         Set<String> все = new LinkedHashSet<>();
         все.add(this.метка);
         if (this.группа != null) {
            все.add(this.группа);
         }

         return все;
      }
   }
}
