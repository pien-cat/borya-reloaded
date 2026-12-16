package net.donila.friend.debug;

import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.entity.EntitySpawnReason;
import net.donila.friend.port.Порт26;
import net.minecraft.world.entity.EntityTypes;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.task.RainTalk;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;

public final class WeatherPanel {
   private static final int ДОЛГО = 72000;
   private static final int СЛЕПОК = 10;
   private static final long СТАРЫЙ = 3000L;
   private static boolean включено;
   private static String код = "";
   private static int порт;
   private static List<String> сети = List.of();
   private static final AtomicReference<String> КНОПКА = new AtomicReference<>();
   private static volatile String мир = "{}";
   private static final Map<Integer, Object[]> БОРИ = new ConcurrentHashMap<>();
   private static final int МОЛНИЯ_ДАЛЬШЕ_НЕТ = 48;

   private WeatherPanel() {
   }

   public static void register() {
      if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
         включено = true;
         код = завестиКод();
         ServerTickEvents.END_SERVER_TICK.register(WeatherPanel::тик);
      }
   }

   public static void routes(HttpServer server) {
      if (включено) {
         server.createContext("/pogoda", WeatherPanel::страница);
         server.createContext("/pogoda/data", WeatherPanel::данные);
         server.createContext("/pogoda/set", WeatherPanel::кнопка);
      }
   }

   public static void адреса(int port, List<String> сети) {
      if (включено) {
         порт = port;
         WeatherPanel.сети = List.copyOf(сети);
         StringBuilder файл = new StringBuilder("\u041e\u043a\u043d\u043e \u043f\u043e\u0433\u043e\u0434\u044b. \u041a\u043e\u0434: " + код + "\n\n");
         String здесь = "http://127.0.0.1:" + port + "/pogoda";
         McFriend.LOGGER
            .info(
               "\u041f\u043e\u0433\u043e\u0434\u0430, \u043e\u043a\u043d\u043e \u043d\u0430 \u044d\u0442\u043e\u043c \u043a\u043e\u043c\u043f\u044c\u044e\u0442\u0435\u0440\u0435: {}",
               здесь
            );
         файл.append("\u041d\u0430 \u044d\u0442\u043e\u043c \u043a\u043e\u043c\u043f\u044c\u044e\u0442\u0435\u0440\u0435: ").append(здесь).append('\n');

         for (String host : сети) {
            String там = "http://" + host + ":" + port + "/pogoda?k=" + код;
            McFriend.LOGGER
               .info(
                  "\u041f\u043e\u0433\u043e\u0434\u0430, \u043e\u043a\u043d\u043e \u0441 \u0442\u0435\u043b\u0435\u0444\u043e\u043d\u0430 (\u0442\u043e\u0442 \u0436\u0435 \u0432\u0430\u0439\u0444\u0430\u0439): {}",
                  там
               );
            файл.append("\u0421 \u0442\u0435\u043b\u0435\u0444\u043e\u043d\u0430 (\u0442\u043e\u0442 \u0436\u0435 \u0432\u0430\u0439\u0444\u0430\u0439): ")
               .append(там)
               .append('\n');
         }

         try {
            Path путь = FabricLoader.getInstance()
               .getGameDir()
               .resolve("mcfriend")
               .resolve("\u043e\u043a\u043d\u043e-\u043f\u043e\u0433\u043e\u0434\u044b.txt");
            Files.createDirectories(путь.getParent());
            Files.writeString(путь, файл.toString(), StandardCharsets.UTF_8);
         } catch (IOException var7) {
            McFriend.LOGGER
               .warn(
                  "\u041f\u043e\u0433\u043e\u0434\u0430: \u043d\u0435 \u0437\u0430\u043f\u0438\u0441\u0430\u043b \u043e\u043a\u043d\u043e-\u043f\u043e\u0433\u043e\u0434\u044b.txt \u2014 {}",
                  var7.getMessage()
               );
         }
      }
   }

   private static String завестиКод() {
      try {
         Path путь = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("\u043e\u043a\u043d\u043e-\u043f\u043e\u0433\u043e\u0434\u044b.txt");
         if (Files.exists(путь)) {
            String первая = Files.readAllLines(путь, StandardCharsets.UTF_8).get(0);
            String был = первая.replaceAll("\\D", "");
            if (был.length() == 4) {
               return был;
            }
         }
      } catch (Exception var3) {
      }

      return String.format(Locale.ROOT, "%04d", ThreadLocalRandom.current().nextInt(10000));
   }

   public static String кодОкна() {
      return код;
   }

   public static int порт() {
      return порт;
   }

   public static List<String> сети() {
      return сети;
   }

   private static void тик(MinecraftServer сервер) {
      ServerLevel верхний = сервер.overworld();
      String кнопка = КНОПКА.getAndSet(null);
      if (кнопка != null) {
         нажать(верхний, кнопка);
      }

      if (верхний.getGameTime() % 10L == 0L) {
         мир = слепокМира(верхний, верхний.getServer().getWeatherData());
      }
   }

   private static void нажать(ServerLevel верхний, String кнопка) {
      if (кнопка.startsWith("bolt-")) {
         молния(верхний, Integer.parseInt(кнопка.substring(5)));
      } else {
         switch (кнопка) {
            case "clear":
               Порт26.setWeatherParameters(верхний, 72000, 0, false, false);
               Weather.навязано = null;
               break;
            case "rain":
               Порт26.setWeatherParameters(верхний, 0, 72000, true, false);
               Weather.навязано = Precipitation.RAIN;
               break;
            case "thunder":
               Порт26.setWeatherParameters(верхний, 0, 72000, true, true);
               Weather.навязано = Precipitation.RAIN;
               break;
            case "snow":
               Порт26.setWeatherParameters(верхний, 0, 72000, true, false);
               Weather.навязано = Precipitation.SNOW;
               break;
            case "biome":
               Weather.навязано = null;
               break;
            default:
               return;
         }

         McFriend.LOGGER.info("\u041f\u043e\u0433\u043e\u0434\u0430: \u0438\u0437 \u043e\u043a\u043d\u0430 \u2014 {}", кнопка);
      }
   }

   private static void молния(ServerLevel мир, int даль) {
      даль = Mth.clamp(даль, 2, 48);
      Player ты = мир.players().isEmpty() ? null : мир.players().get(0);
      BoryaEntity боря = null;
      double лучше = Double.MAX_VALUE;

      for (Entity e : мир.getAllEntities()) {
         if (e instanceof BoryaEntity б && б.isAlive()) {
            double д = ты == null ? 0.0 : б.distanceToSqr(ты);
            if (д < лучше) {
               лучше = д;
               боря = б;
            }
         }
      }

      if (боря == null) {
         McFriend.LOGGER
            .info(
               "\u041f\u043e\u0433\u043e\u0434\u0430: \u043c\u043e\u043b\u043d\u0438\u044f \u0438\u0437 \u043e\u043a\u043d\u0430 \u2014 \u0411\u043e\u0440\u0438 \u0432 \u043c\u0438\u0440\u0435 \u043d\u0435\u0442, \u043d\u0435 \u0431\u044c\u044e"
            );
      } else {
         Vec3 он = боря.position();
         Vec3 прочь = ты == null ? Vec3.ZERO : new Vec3(он.x - ты.getX(), 0.0, он.z - ты.getZ());
         Vec3 куда = он.add((прочь.lengthSqr() < 1.0 ? new Vec3(1.0, 0.0, 0.0) : прочь.normalize()).scale(даль));
         int x = Mth.floor(куда.x);
         int z = Mth.floor(куда.z);
         int y = мир.getHeight(Types.MOTION_BLOCKING, x, z);
         LightningBolt удар = EntityTypes.LIGHTNING_BOLT.create(мир, EntitySpawnReason.COMMAND);
         if (удар != null) {
            удар.snapTo(x + 0.5, y, z + 0.5);
            удар.setVisualOnly(true);
            мир.addFreshEntity(удар);
            McFriend.LOGGER
               .info(
                  "\u041f\u043e\u0433\u043e\u0434\u0430: \u043c\u043e\u043b\u043d\u0438\u044f \u0438\u0437 \u043e\u043a\u043d\u0430 \u2014 {} \u0431\u043b\u043e\u043a\u043e\u0432 \u043e\u0442 \u0411\u043e\u0440\u0438, \u0432 {} {} {}",
                  new Object[]{даль, x, y, z}
               );
         }
      }
   }

   // 26.3: погода общая у сервера (WeatherData), а не в ServerLevelData
   private static String слепокМира(ServerLevel верхний, WeatherData данные) {
      Precipitation навязано = Weather.навязано;
      int ещё = данные.isRaining() ? данные.getRainTime() : данные.getClearWeatherTime();
      return String.format(
         Locale.ROOT,
         "{\"\u0434\u043e\u0436\u0434\u044c\":%b,\"\u0433\u0440\u043e\u0437\u0430\":%b,\"\u0441\u0438\u043b\u0430\":%.2f,\"\u0441\u0438\u043b\u0430\u0413\u0440\u043e\u0437\u044b\":%.2f,\"\u043d\u0430\u0432\u044f\u0437\u0430\u043d\u043e\":%s,\"\u043c\u0438\u043d\u0443\u0442\":%d}",
         данные.isRaining(),
         данные.isThundering(),
         верхний.getRainLevel(1.0F),
         верхний.getThunderLevel(1.0F),
         Panel.quote(
            навязано == null
               ? ""
               : (
                  навязано == Precipitation.SNOW
                     ? "\u0441\u043d\u0435\u0433 \u0432\u0435\u0437\u0434\u0435"
                     : "\u0434\u043e\u0436\u0434\u044c \u0432\u0435\u0437\u0434\u0435"
               )
         ),
         ещё / 1200
      );
   }

   public static void боря(BoryaEntity who) {
      if (включено && !who.level().isClientSide() && who.level().getGameTime() % 10L == 0L) {
         Weather.Сводка с = who.погода().сейчас();
         BlockPos ноги = who.blockPosition();
         BlockPos голова = Weather.голова(who);
         boolean игра = who.level().isRainingAt(ноги) || who.level().isRainingAt(голова);
         String биом = who.level().getBiome(ноги).unwrapKey().map(к -> к.identifier().getPath()).orElse("?");
         String json = String.format(
            Locale.ROOT,
            "{\"\u043a\u0442\u043e\":%d,\"\u0441\u043b\u043e\u0432\u0430\u043c\u0438\":%s,\"\u0447\u0442\u043e\":%s,\"\u0433\u0434\u0435\":%s,\"\u0447\u0435\u043c\":%s,\"\u0434\u0430\u043b\u044c\":%.0f,\"\u0431\u0438\u043e\u043c\":%s,\"\u0438\u0433\u0440\u0430\":%b,\"\u043c\u043e\u043a\u0440\u044b\u0439\":%b,\"\u0443\u0440\u043e\u0432\u0435\u043d\u044c\":%d,\"\u0443\u043a\u0440\u044b\u0442\u0438\u0435\":%s,\"x\":%d,\"y\":%d,\"z\":%d}",
            who.getId(),
            Panel.quote(с.словами()),
            Panel.quote(с.что().слово),
            Panel.quote(с.где().слово),
            Panel.quote(с.чем().слово),
            с.даль(),
            Panel.quote(биом),
            игра,
            who.вода().мокрый(),
            who.вода().уровень(),
            Panel.quote(who.укрытие().словами()),
            ноги.getX(),
            ноги.getY(),
            ноги.getZ()
         );
         БОРИ.put(who.getId(), new Object[]{System.currentTimeMillis(), json});
      }
   }

   private static boolean свой(HttpExchange обмен) {
      InetAddress откуда = обмен.getRemoteAddress().getAddress();
      if (откуда != null && откуда.isLoopbackAddress()) {
         return true;
      } else {
         String запрос = обмен.getRequestURI().getRawQuery();
         return запрос != null && запрос.matches("(.*&)?k=" + код + "(&.*)?");
      }
   }

   private static void страница(HttpExchange обмен) throws IOException {
      if (!"/pogoda".equals(обмен.getRequestURI().getPath()) && !"/pogoda/".equals(обмен.getRequestURI().getPath())) {
         отдать(обмен, 404, "text/plain; charset=utf-8", "\u043d\u0435\u0442 \u0442\u0430\u043a\u043e\u0433\u043e".getBytes(StandardCharsets.UTF_8));
      } else if (!свой(обмен)) {
         отдать(обмен, 403, "text/plain; charset=utf-8", "\u043d\u0443\u0436\u0435\u043d \u043a\u043e\u0434: ?k=\u2026".getBytes(StandardCharsets.UTF_8));
      } else {
         try (InputStream in = WeatherPanel.class.getClassLoader().getResourceAsStream("assets/mcfriend/weather.html")) {
            if (in == null) {
               отдать(
                  обмен,
                  404,
                  "text/plain; charset=utf-8",
                  "weather.html \u043d\u0435 \u043d\u0430\u0448\u043b\u0430\u0441\u044c".getBytes(StandardCharsets.UTF_8)
               );
               return;
            }

            отдать(обмен, 200, "text/html; charset=utf-8", in.readAllBytes());
         }
      }
   }

   private static void данные(HttpExchange обмен) throws IOException {
      if (!свой(обмен)) {
         отдать(обмен, 403, "text/plain; charset=utf-8", "\u043d\u0443\u0436\u0435\u043d \u043a\u043e\u0434".getBytes(StandardCharsets.UTF_8));
      } else {
         long сейчас = System.currentTimeMillis();
         StringBuilder json = new StringBuilder("{\"\u043c\u0438\u0440\":").append(мир).append(",\"\u0431\u043e\u0440\u0438\":[");
         boolean первый = true;

         for (Object[] слепок : БОРИ.values()) {
            if (сейчас - (Long)слепок[0] <= 3000L) {
               json.append(первый ? "" : ",").append((String)слепок[1]);
               первый = false;
            }
         }

         json.append("]}");
         отдать(обмен, 200, "application/json; charset=utf-8", json.toString().getBytes(StandardCharsets.UTF_8));
      }
   }

   private static void кнопка(HttpExchange обмен) throws IOException {
      if (!свой(обмен)) {
         отдать(обмен, 403, "text/plain; charset=utf-8", "\u043d\u0443\u0436\u0435\u043d \u043a\u043e\u0434".getBytes(StandardCharsets.UTF_8));
      } else {
         String запрос = обмен.getRequestURI().getRawQuery();
         String как = "";

         for (String пара : запрос == null ? new String[0] : запрос.split("&")) {
            if (пара.startsWith("how=")) {
               как = пара.substring(4);
            }
         }

         if ("reset".equals(как)) {
            RainTalk.сброс();
            отдать(обмен, 200, "text/plain; charset=utf-8", "\u043e\u043a".getBytes(StandardCharsets.UTF_8));
         } else if (!как.matches("bolt-\\d{1,2}") && !List.of("clear", "rain", "thunder", "snow", "biome").contains(как)) {
            отдать(
               обмен,
               400,
               "text/plain; charset=utf-8",
               "\u043d\u0435 \u043f\u043e\u043d\u044f\u043b \u043a\u043d\u043e\u043f\u043a\u0443".getBytes(StandardCharsets.UTF_8)
            );
         } else {
            КНОПКА.set(как);
            отдать(обмен, 200, "text/plain; charset=utf-8", "\u043e\u043a".getBytes(StandardCharsets.UTF_8));
         }
      }
   }

   private static void отдать(HttpExchange обмен, int статус, String тип, byte[] тело) throws IOException {
      обмен.getResponseHeaders().add("Content-Type", тип);
      обмен.getResponseHeaders().add("Cache-Control", "no-store");
      обмен.sendResponseHeaders(статус, тело.length);

      try (OutputStream out = обмен.getResponseBody()) {
         out.write(тело);
      }
   }
}
