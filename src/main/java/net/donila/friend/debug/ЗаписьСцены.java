package net.donila.friend.debug;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.СвояШахта;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.state.BlockState;

final class ЗаписьСцены {
   private static final int ВБОК_X = 18;
   private static final int ВБОК_Z = 14;
   private static final int ВНИЗ = 6;
   private static final int ВВЕРХ = 32;
   private static int сцен;
   private static Writer файл;
   private static BlockPos угол;
   private static int dx;
   private static int dy;
   private static int dz;
   private static char[] было;
   private static int запретовБыло = -1;
   private static long начало;

   private ЗаписьСцены() {
   }

   static void начать(ServerLevel мир, BoryaEntity б) {
      String путь = System.getenv("SAM_ZAPIS");
      if (путь != null && !путь.isBlank()) {
         закрыть();
         сцен++;

         try {
            Path куда = Path.of(путь.trim() + "-" + сцен + ".jsonl");
            if (куда.getParent() != null) {
               Files.createDirectories(куда.getParent());
            }

            файл = Files.newBufferedWriter(куда, StandardCharsets.UTF_8);
         } catch (IOException var4) {
            McFriend.LOGGER
               .warn(
                  "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u0437\u0430\u043f\u0438\u0441\u044c \u0441\u0446\u0435\u043d\u044b: \u0444\u0430\u0439\u043b {} \u043d\u0435 \u043e\u0442\u043a\u0440\u044b\u0442\u044c: {}",
                  путь,
                  var4.toString()
               );
            файл = null;
            return;
         }

         BlockPos я = б.blockPosition();
         угол = new BlockPos(я.getX() - 18, я.getY() - 6, я.getZ() - 14);
         dx = 37;
         dy = 39;
         dz = 29;
         было = new char[dx * dy * dz];
         запретовБыло = -1;
         начало = мир.getGameTime();
         строка(
            String.format(
               Locale.ROOT,
               "{\"\u0432\u0438\u0434\":\"\u0448\u0430\u043f\u043a\u0430\",\"\u0443\u0433\u043e\u043b\":[%d,%d,%d],\"\u0440\u0430\u0437\u043c\u0435\u0440\":[%d,%d,%d],\"z\":%d}",
               угол.getX(),
               угол.getY(),
               угол.getZ(),
               dx,
               dy,
               dz,
               я.getZ()
            )
         );
         блоки(мир, б, true);
         McFriend.LOGGER
            .info(
               "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u0437\u0430\u043f\u0438\u0441\u044c \u0441\u0446\u0435\u043d\u044b {} \u043d\u0430\u0447\u0430\u0442\u0430: \u043a\u043e\u0440\u043e\u0431\u043a\u0430 \u043e\u0442 {} \u0440\u0430\u0437\u043c\u0435\u0440\u043e\u043c {}\u00d7{}\u00d7{}",
               new Object[]{сцен, угол.toShortString(), dx, dy, dz}
            );
         Проверка.ждать(кто -> {
            тик(мир, кто);
            return false;
         }, кто -> {});
      }
   }

   private static void тик(ServerLevel мир, BoryaEntity б) {
      if (файл != null) {
         long t = мир.getGameTime() - начало;
         if (t % 2L == 0L) {
            if (t % 4L == 0L) {
               блоки(мир, б, false);
               запреты(б, t);
            }

            StringBuilder с = new StringBuilder(160);
            с.append(
               String.format(
                  Locale.ROOT,
                  "{\"\u0432\u0438\u0434\":\"\u043a\u0430\u0434\u0440\",\"t\":%d,\"\u0431\":[%.2f,%.2f,%.2f],\"hp\":%.0f,\"\u0434\u0435\u043b\u043e\":\"%s\",\"\u0437\u043b\u044b\u0435\":[",
                  t,
                  б.getX(),
                  б.getY(),
                  б.getZ(),
                  б.getHealth(),
                  б.tasks().now().replace("\\", "/").replace("\"", "'")
               )
            );
            boolean первый = true;

            for (Mob м : мир.getEntitiesOfClass(Mob.class, б.getBoundingBox().inflate(48.0), кто -> кто instanceof Enemy && кто.isAlive())) {
               с.append(первый ? "" : ",")
                  .append(
                     String.format(
                        Locale.ROOT, "[%.2f,%.2f,%.2f,\"%s\"]", м.getX(), м.getY(), м.getZ(), BuiltInRegistries.ENTITY_TYPE.getKey(м.getType()).getPath()
                     )
                  );
               первый = false;
            }

            строка(с.append("]}").toString());
         }
      }
   }

   private static void блоки(ServerLevel мир, BoryaEntity б, boolean все) {
      Set<BlockPos> стены = new HashSet<>(б.свояШахта().стены());
      StringBuilder с = new StringBuilder();
      MutableBlockPos к = new MutableBlockPos();
      int i = 0;

      for (int z = 0; z < dz; z++) {
         for (int y = 0; y < dy; y++) {
            for (int x = 0; x < dx; i++) {
               к.set(угол.getX() + x, угол.getY() + y, угол.getZ() + z);
               BlockState блок = мир.getBlockState(к);
               char знак = (char)(стены.contains(к) && !блок.isAir()
                  ? 87
                  : (!блок.getFluidState().isEmpty() ? 126 : (блок.getCollisionShape(мир, к).isEmpty() ? 46 : 35)));
               if (все) {
                  было[i] = знак;
               } else if (было[i] != знак) {
                  было[i] = знак;
                  с.append(с.length() == 0 ? "" : ",").append("[").append(i).append(",\"").append(знак).append("\"]");
               }

               x++;
            }
         }
      }

      if (все) {
         строка("{\"\u0432\u0438\u0434\":\"\u0431\u043b\u043e\u043a\u0438\",\"t\":0,\"\u0432\u0441\u0435\":\"" + new String(было) + "\"}");
      } else if (с.length() > 0) {
         строка(
            "{\"\u0432\u0438\u0434\":\"\u0431\u043b\u043e\u043a\u0438\",\"t\":"
               + (мир.getGameTime() - начало)
               + ",\"\u0441\u043c\u0435\u043d\u0430\":["
               + с
               + "]}"
         );
      }
   }

   private static void запреты(BoryaEntity б, long t) {
      СвояШахта ш = б.свояШахта();
      int сейчас = ш.неКопать().size();
      if (сейчас != запретовБыло) {
         запретовБыло = сейчас;
         StringBuilder с = new StringBuilder();

         for (BlockPos к : ш.неКопать()) {
            int x = к.getX() - угол.getX();
            int y = к.getY() - угол.getY();
            int z = к.getZ() - угол.getZ();
            if (x >= 0 && x < dx && y >= 0 && y < dy && z >= 0 && z < dz) {
               с.append(с.length() == 0 ? "" : ",").append(z * dx * dy + y * dx + x);
            }
         }

         строка(
            "{\"\u0432\u0438\u0434\":\"\u0437\u0430\u043f\u0440\u0435\u0442\u044b\",\"t\":"
               + t
               + ",\"\u0432\u0441\u0435\u0433\u043e\":"
               + сейчас
               + ",\"\u043a\u043b\u0435\u0442\u043a\u0438\":["
               + с
               + "]}"
         );
      }
   }

   private static void строка(String что) {
      try {
         файл.write(что);
         файл.write(10);
         файл.flush();
      } catch (IOException var2) {
         McFriend.LOGGER
            .warn(
               "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u0437\u0430\u043f\u0438\u0441\u044c \u0441\u0446\u0435\u043d\u044b: \u043d\u0435 \u043f\u0438\u0448\u0435\u0442\u0441\u044f: {}",
               var2.toString()
            );
         закрыть();
      }
   }

   private static void закрыть() {
      if (файл != null) {
         try {
            файл.close();
         } catch (IOException var1) {
         }

         файл = null;
      }
   }
}
