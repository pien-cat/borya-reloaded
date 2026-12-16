package net.donila.friend.debug;

import java.util.List;
import net.donila.friend.port.ОтладкаПорт26;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.stream.Stream;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.level.storage.LevelResource;

public final class ОтметкаМир {
   static final int КУСКОВ = 2;
   private static final DateTimeFormatter КОГДА = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

   private ОтметкаМир() {
   }

   public static Path папка() {
      return FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("\u043e\u0442\u043c\u0435\u0442\u043a\u0438");
   }

   public static void сохранить(MinecraftServer сервер, int номер) {
      long начал = System.nanoTime();

      try {
         Path куда = папка().resolve(LocalDateTime.now().format(КОГДА) + "_" + номер);
         Files.createDirectories(куда);
         Map<ServerLevel, Set<ChunkPos>> куски = new LinkedHashMap<>();
         StringBuilder что = new StringBuilder();
         ServerLevel верх = сервер.overworld();
         что.append(
            String.format(
               Locale.ROOT,
               "\u043e\u0442\u043c\u0435\u0442\u043a\u0430 %d; \u043c\u0438\u0440 \u00ab%s\u00bb, \u0437\u0435\u0440\u043d\u043e %d; \u0438\u0433\u0440\u043e\u0432\u043e\u0435 \u0432\u0440\u0435\u043c\u044f %d, \u0434\u0435\u043d\u044c %d, \u0432\u0440\u0435\u043c\u044f \u0434\u043d\u044f %d, %s%n",
               номер,
               сервер.getWorldData().getLevelName(),
               верх.getSeed(),
               верх.getGameTime(),
               верх.getOverworldClockTime() / 24000L,
               верх.getOverworldClockTime() % 24000L,
               верх.isThundering() ? "\u0433\u0440\u043e\u0437\u0430" : (верх.isRaining() ? "\u0434\u043e\u0436\u0434\u044c" : "\u044f\u0441\u043d\u043e")
            )
         );

         for (ServerPlayer игрок : сервер.getPlayerList().getPlayers()) {
            вокруг(куски, игрок.level(), игрок.chunkPosition());
            NbtIo.writeCompressed(ОтладкаПорт26.тег(игрок), куда.resolve("\u0442\u044b.nbt"));
            что.append(
               String.format(
                  Locale.ROOT, "\u0442\u044b: %.2f %.2f %.2f, %s%n", игрок.getX(), игрок.getY(), игрок.getZ(), игрок.level().dimension().identifier()
               )
            );
         }

         int борь = 0;

         for (ServerLevel мир : сервер.getAllLevels()) {
            for (BoryaEntity боря : мир.getEntities(ModEntities.BORYA, кто -> true)) {
               борь++;
               вокруг(куски, мир, боря.chunkPosition());
               CompoundTag весь = ОтладкаПорт26.тег(боря);
               весь.putString("id", EntityType.getKey(боря.getType()).toString());
               NbtIo.writeCompressed(весь, куда.resolve("\u0431\u043e\u0440\u044f-" + борь + ".nbt"));
               что.append(
                  String.format(
                     Locale.ROOT,
                     "\u0411\u043e\u0440\u044f %d: %.2f %.2f %.2f, %s, \u0434\u0435\u043b\u043e \u00ab%s\u00bb%n",
                     борь,
                     боря.getX(),
                     боря.getY(),
                     боря.getZ(),
                     мир.dimension().identifier(),
                     боря.tasks().now()
                  )
               );
            }
         }

         int всего = 0;

         for (Entry<ServerLevel, Set<ChunkPos>> один : куски.entrySet()) {
            ServerLevel мир = один.getKey();
            ListTag список = new ListTag();

            for (ChunkPos p : один.getValue()) {
               LevelChunk кусок = мир.getChunkSource().getChunkNow(p.x(), p.z());
               if (кусок != null) {
                  список.add(SerializableChunkData.copyOf(мир, кусок).write());
               }
            }

            CompoundTag всё = new CompoundTag();
            всё.putString("\u043c\u0438\u0440", мир.dimension().identifier().toString());
            всё.put("\u043a\u0443\u0441\u043a\u0438", список);
            NbtIo.writeCompressed(всё, куда.resolve("\u043a\u0443\u0441\u043a\u0438-" + имяФайла(мир) + ".nbt"));
            всего += список.size();
            что.append(
               String.format(
                  Locale.ROOT, "\u043a\u0443\u0441\u043a\u0438 %s: %d \u0438\u0437 %d%n", мир.dimension().identifier(), список.size(), один.getValue().size()
               )
            );
         }

         верх.getDataStorage().saveAndJoin();
         Path данныеКуда = куда.resolve("\u0434\u0430\u043d\u043d\u044b\u0435");
         Files.createDirectories(данныеКуда);
         // 26.3: наши данные мира лежат в data/mcfriend/ (см. port/ДанныеМира), старые — в data/
         for (Path данные : List.of(сервер.getWorldPath(LevelResource.ROOT).resolve("data"), сервер.getWorldPath(LevelResource.ROOT).resolve("data").resolve("mcfriend")))
         if (Files.isDirectory(данные)) {
            try (Stream<Path> файлы = Files.list(данные)) {
               for (Path ф : (Iterable<Path>)файлы::iterator) {
                  if (ф.getFileName().toString().startsWith("mcfriend_")) {
                     Files.copy(ф, данныеКуда.resolve(ф.getFileName()));
                  }
               }
            }
         }

         Files.writeString(куда.resolve("\u0447\u0442\u043e.txt"), что.toString());

         long байт;
         try (Stream<Path> все = Files.walk(куда)) {
            байт = все.filter(x$0 -> Files.isRegularFile(x$0)).mapToLong(фx -> фx.toFile().length()).sum();
         }

         McFriend.LOGGER
            .info(
               "\u041e\u0422\u041c\u0415\u0422\u041a\u0410 {} | \u0441\u043d\u0438\u043c\u043e\u043a \u043c\u0438\u0440\u0430: {} \u2014 \u043a\u0443\u0441\u043a\u043e\u0432 {}, \u0411\u043e\u0440\u044c {}, {} \u041a\u0411, {} \u043c\u0441",
               new Object[]{номер, куда.getFileName(), всего, борь, байт / 1024L, (System.nanoTime() - начал) / 1000000L}
            );
      } catch (Exception var21) {
         McFriend.LOGGER
            .warn(
               "\u041e\u0422\u041c\u0415\u0422\u041a\u0410 {} | \u0441\u043d\u0438\u043c\u043e\u043a \u043c\u0438\u0440\u0430 \u043d\u0435 \u0441\u043e\u0445\u0440\u0430\u043d\u0438\u043b\u0441\u044f: {}",
               номер,
               var21.toString()
            );
      }
   }

   private static void вокруг(Map<ServerLevel, Set<ChunkPos>> куски, ServerLevel мир, ChunkPos середина) {
      Set<ChunkPos> свои = куски.computeIfAbsent(мир, м -> new LinkedHashSet<>());

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            свои.add(new ChunkPos(середина.x() + dx, середина.z() + dz));
         }
      }
   }

   private static String имяФайла(ServerLevel мир) {
      return мир.dimension().identifier().toString().replace(':', '_').replace('/', '_');
   }
}
