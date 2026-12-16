package net.donila.friend.debug;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Meter;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

public final class ЛогБеты {
   static final int КАЖДЫЕ = 6000;
   static final long НОВЫЙ = 1200L;

   private ЛогБеты() {
   }

   public static void подключить() {
      ServerLifecycleEvents.SERVER_STARTED.register(ЛогБеты::вошёл);
      ServerTickEvents.END_SERVER_TICK.register(ЛогБеты::тик);
   }

   static String сборка() {
      try {
         String var1;
         try (InputStream в = ЛогБеты.class.getClassLoader().getResourceAsStream("assets/mcfriend/beta.txt")) {
            var1 = в == null
               ? "\u043d\u0435 \u0437\u0430\u043f\u0438\u0441\u0430\u043d\u0430 (\u0441\u0431\u043e\u0440\u043a\u0430 \u0440\u0430\u0437\u0440\u0430\u0431\u043e\u0442\u043a\u0438)"
               : new String(в.readAllBytes(), StandardCharsets.UTF_8).strip();
         }

         return var1;
      } catch (Exception var5) {
         return "\u043d\u0435 \u043f\u0440\u043e\u0447\u0438\u0442\u0430\u043b\u0430\u0441\u044c: " + var5;
      }
   }

   private static void вошёл(MinecraftServer сервер) {
      String версия = FabricLoader.getInstance().getModContainer("mcfriend").map(м -> м.getMetadata().getVersion().getFriendlyString()).orElse("?");
      McFriend.LOGGER
         .info(
            "\u0412\u0415\u0420\u0421\u0418\u042f | \u043c\u043e\u0434 {}; \u0441\u0431\u043e\u0440\u043a\u0430 \u0434\u043b\u044f \u0440\u0435\u0431\u044f\u0442: {}",
            версия,
            сборка()
         );
      ServerLevel верх = сервер.overworld();
      long играли = верх.getGameTime();
      McFriend.LOGGER
         .info(
            "\u041c\u0418\u0420 | \u00ab{}\u00bb, \u0437\u0435\u0440\u043d\u043e {}; \u0432 \u043d\u0451\u043c \u0443\u0436\u0435 \u0438\u0433\u0440\u0430\u043b\u0438 {} \u043c\u0438\u043d (\u0434\u0435\u043d\u044c {}); {}",
            new Object[]{
               сервер.getWorldData().getLevelName(),
               верх.getSeed(),
               играли / 1200L,
               верх.getOverworldClockTime() / 24000L + 1L,
               играли < 1200L ? "\u043d\u043e\u0432\u044b\u0439 \u043c\u0438\u0440" : "\u0441\u0442\u0430\u0440\u044b\u0439 \u043c\u0438\u0440"
            }
         );
   }

   private static void тик(MinecraftServer сервер) {
      if (сервер.getTickCount() % 6000 == 0) {
         for (ServerLevel мир : сервер.getAllLevels()) {
            for (BoryaEntity боря : мир.getEntities(ModEntities.BORYA, кто -> true)) {
               McFriend.LOGGER.info("\u0421\u041e\u0421\u0422\u041e\u042f\u041d\u0418\u0415 | {}", строка(мир, боря));
            }
         }
      }
   }

   public static String строка(ServerLevel мир, BoryaEntity боря) {
      HomeMemory.Дом дом = боря.дом().дом();
      StringBuilder показатели = new StringBuilder();

      for (Meter показатель : боря.meters().all()) {
         показатели.append(String.format(Locale.ROOT, " %s %.0f", показатель.name(), показатель.value()));
      }

      Player ты = мир.getNearestPlayer(боря, 512.0);
      return String.format(
         Locale.ROOT,
         "\u0411\u043e\u0440\u044f %.0f %.0f %.0f, %s, \u0434\u0435\u043b\u043e \u00ab%s\u00bb; \u0434\u043e\u043c \u0432 \u043f\u0430\u043c\u044f\u0442\u0438: %s; \u043f\u043e\u043a\u0430\u0437\u0430\u0442\u0435\u043b\u0438:%s; \u043c\u043e\u043b\u0447\u0438\u0442 %d \u0441; \u0442\u044b %s",
         боря.getX(),
         боря.getY(),
         боря.getZ(),
         мир.dimension().identifier(),
         боря.tasks().now(),
         дом == null
            ? "\u043d\u0435\u0442"
            : String.format(
               Locale.ROOT,
               "%s, %.0f %%, \u0441\u0435\u0440\u0435\u0434\u0438\u043d\u0430 %.0f %.0f",
               дом.ступень().слово,
               100.0 * дом.вероятность(),
               дом.x(),
               дом.z()
            ),
         показатели,
         боря.bubble().молчит() / 20L,
         ты == null ? "\u0434\u0430\u043b\u0435\u043a\u043e" : String.format(Locale.ROOT, "\u0432 %.0f \u0431\u043b", боря.distanceTo(ты))
      );
   }
}
