package net.donila.friend.port;

import com.mojang.serialization.Codec;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.donila.friend.McFriend;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;

/**
 * 26.3: SavedData.Factory(конструктор, load, фиксер) + computeIfAbsent(factory, имя) заменены на
 * SavedDataType(id, конструктор, кодек, фиксер). Старые save(CompoundTag, реестры)/load(CompoundTag, реестры)
 * оставляем как есть: кодек гоняет CompoundTag туда-обратно.
 *
 * Файл теперь data/mcfriend/<имя>.dat вместо data/<имя>.dat — старый при первом обращении переносится.
 *
 */
public abstract class ДанныеМира extends SavedData {
   private static final Map<String, SavedDataType<?>> ТИПЫ = new ConcurrentHashMap<>();
   private static volatile HolderLookup.Provider реестры;

   public abstract CompoundTag save(CompoundTag tag, HolderLookup.Provider реестры);

   /** бывший SavedData.Factory */
   public record Фабрика<T extends ДанныеМира>(Supplier<T> новая, BiFunction<CompoundTag, HolderLookup.Provider, T> load, Object фиксер) {
   }

   /** бывший level.getDataStorage().computeIfAbsent(factory, имя) */
   @SuppressWarnings("unchecked")
   public static <T extends ДанныеМира> T данные(ServerLevel level, Фабрика<T> ф, String имя) {
      реестры = level.registryAccess();
      SavedDataStorage хранилище = level.getDataStorage();
      SavedDataType<T> тип = (SavedDataType<T>)ТИПЫ.computeIfAbsent(имя, к -> {
         Codec<T> кодек = CompoundTag.CODEC.xmap(t -> ф.load().apply(t, реестры), d -> d.save(new CompoundTag(), реестры));
         return new SavedDataType<>(Identifier.fromNamespaceAndPath(McFriend.MOD_ID, путь(к)), ф.новая(), кодек, null);
      });
      перенести(хранилище, имя, тип.id());
      return хранилище.computeIfAbsent(тип);
   }

   /** путь Identifier: только [a-z0-9_.-]; прочее (кириллица в старых именах) — как _xxxx */
   static String путь(String имя) {
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < имя.length(); i++) {
         char c = имя.charAt(i);
         if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '-' || c == '.') {
            sb.append(c);
         } else {
            sb.append(String.format("_%04x", (int)c));
         }
      }
      return sb.toString();
   }

   private static final Map<String, Boolean> ПЕРЕНЕСЕНО = new ConcurrentHashMap<>();

   private static void перенести(SavedDataStorage хранилище, String имя, Identifier id) {
      Path папка = папка(хранилище);
      if (папка == null || ПЕРЕНЕСЕНО.putIfAbsent(папка + "|" + имя, true) != null) {
         return;
      }
      try {
         Path старый = папка.resolve(имя + ".dat");
         Path новый = папка.resolve(id.getNamespace()).resolve(id.getPath() + ".dat");
         if (Files.isRegularFile(старый) && !Files.exists(новый)) {
            Files.createDirectories(новый.getParent());
            Files.move(старый, новый);
            McFriend.LOGGER.info("Данные мира {} перенесены в {}", старый, новый);
         }
      } catch (Exception e) {
         McFriend.LOGGER.warn("Не удалось перенести старые данные {}: {}", имя, e.toString());
      }
   }

   private static Path папка(SavedDataStorage хранилище) {
      try {
         for (Field f : SavedDataStorage.class.getDeclaredFields()) {
            if (f.getType() == Path.class) {
               f.setAccessible(true);
               return (Path)f.get(хранилище);
            }
         }
      } catch (Exception e) {
         McFriend.LOGGER.warn("Папка данных мира не найдена: {}", e.toString());
      }
      return null;
   }
}
