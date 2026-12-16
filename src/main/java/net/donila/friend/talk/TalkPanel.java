package net.donila.friend.talk;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicReference;
import net.donila.friend.McFriend;
import net.donila.friend.debug.SkillsPanel;
import net.donila.friend.debug.WeatherPanel;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

public final class TalkPanel {
   private static final int PORT = 7670;
   private static final int TRIES = 20;
   private static HttpServer server;
   private static int port;
   private static final AtomicReference<String[]> СКАЗАТЬ = new AtomicReference<>();
   private static final AtomicReference<Boolean> ЗА_МНОЙ = new AtomicReference<>();
   private static final AtomicReference<Identifier> ВНИМАНИЕ = new AtomicReference<>();
   private static final AtomicReference<String> ЗАБЫТЬ = new AtomicReference<>();
   private static final AtomicReference<String> СБРОСИТЬ = new AtomicReference<>();
   private static volatile Map<Identifier, Integer> ВСТРЕЧИ = Map.of();
   private static volatile Map<Identifier, Long> МОЛЧИТ = Map.of();

   private TalkPanel() {
   }

   public static void take(BoryaEntity who) {
      Boolean за = ЗА_МНОЙ.getAndSet(null);
      if (за != null) {
         who.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", за);
      }

      String забыть = ЗАБЫТЬ.getAndSet(null);
      if (забыть != null) {
         if ("\u0432\u0441\u0435\u0445".equals(забыть)) {
            who.said().забыть();
         } else {
            Identifier вид = Identifier.tryParse(забыть);
            if (вид != null) {
               who.said().забыть(вид);
            }
         }
      }

      String сбросить = СБРОСИТЬ.getAndSet(null);
      if (сбросить != null) {
         Identifier вид = Identifier.tryParse(сбросить);
         if (вид != null) {
            who.met().забыть(вид);
            who.said().забыть(вид);
            McFriend.LOGGER
               .info(
                  "\u0412\u043d\u0438\u043c\u0430\u043d\u0438\u0435: \u0432\u0441\u0442\u0440\u0435\u0447\u0438 \u0441 \u00ab{}\u00bb \u0441\u0431\u0440\u043e\u0448\u0435\u043d\u044b",
                  вид
               );
         }
      }

      if (who.tickCount % 20 == 0) {
         ВСТРЕЧИ = who.met().снимок();
         МОЛЧИТ = молчание(who);
      }

      Identifier кого = ВНИМАНИЕ.getAndSet(null);
      if (кого != null) {
         who.велеть(кого);
         McFriend.LOGGER
            .info(
               "\u0412\u043d\u0438\u043c\u0430\u043d\u0438\u0435: \u0432\u0435\u043b\u0435\u043d\u043e \u043f\u043e\u0441\u043c\u043e\u0442\u0440\u0435\u0442\u044c \u043d\u0430 \u00ab{}\u00bb",
               кого
            );
      }

      String[] фраза = СКАЗАТЬ.getAndSet(null);
      if (фраза != null) {
         who.bubble().сказать(фраза[0], фраза[1]);
         McFriend.LOGGER
            .info(
               "\u0420\u0435\u0447\u044c: \u0411\u043e\u0440\u044f {} \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u00ab{}\u00bb \u0433\u043e\u043b\u043e\u0441\u043e\u043c \u00ab{}\u00bb",
               new Object[]{who.getId(), фраза[0], фраза[1]}
            );
      }
   }

   public static void start() {
      if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
         for (int step = 0; step < 20 && server == null; step++) {
            try {
               HttpServer fresh = HttpServer.create(new InetSocketAddress("0.0.0.0", 7670 + step), 0);
               fresh.createContext("/", TalkPanel::page);
               fresh.createContext("/\u0441\u043a\u0430\u0437\u0430\u0442\u044c", TalkPanel::say);
               fresh.createContext("/\u0432\u044b\u043a\u043b\u044e\u0447\u0430\u0442\u0435\u043b\u044c", TalkPanel::flip);
               fresh.createContext("/\u0436\u0438\u0432\u043e\u0435", TalkPanel::alivePage);
               fresh.createContext("/\u0437\u0432\u0435\u0440\u0438", TalkPanel::alive);
               fresh.createContext("/\u0432\u043d\u0438\u043c\u0430\u043d\u0438\u0435", TalkPanel::notice);
               fresh.createContext("/\u0437\u0430\u0431\u044b\u0442\u044c", TalkPanel::forget);
               fresh.createContext("/\u0441\u0431\u0440\u043e\u0441\u0438\u0442\u044c-\u0432\u0441\u0442\u0440\u0435\u0447\u0438", TalkPanel::resetMet);
               WeatherPanel.routes(fresh);
               SkillsPanel.routes(fresh);
               fresh.setExecutor(null);
               fresh.start();
               server = fresh;
               port = 7670 + step;
            } catch (IOException var2) {
            }
         }

         if (server == null) {
            McFriend.LOGGER
               .warn(
                  "\u0420\u0435\u0447\u044c: \u043e\u043a\u043d\u043e \u043d\u0435 \u043f\u043e\u0434\u043d\u044f\u043b\u043e\u0441\u044c, \u0441\u0432\u043e\u0431\u043e\u0434\u043d\u043e\u0433\u043e \u043f\u043e\u0440\u0442\u0430 \u043d\u0435 \u043d\u0430\u0448\u043b\u043e\u0441\u044c"
               );
         } else {
            McFriend.LOGGER
               .info(
                  "\u0420\u0435\u0447\u044c, \u043e\u043a\u043d\u043e \u043d\u0430 \u044d\u0442\u043e\u043c \u043a\u043e\u043c\u043f\u044c\u044e\u0442\u0435\u0440\u0435: http://127.0.0.1:{}/",
                  port
               );

            for (String host : lan()) {
               McFriend.LOGGER
                  .info(
                     "\u0420\u0435\u0447\u044c, \u043e\u043a\u043d\u043e \u0441 \u0442\u0435\u043b\u0435\u0444\u043e\u043d\u0430 (\u0442\u043e\u0442 \u0436\u0435 \u0432\u0430\u0439\u0444\u0430\u0439): http://{}:{}/",
                     host,
                     port
                  );
            }

            WeatherPanel.адреса(port, lan());
            SkillsPanel.адреса(port, lan());
         }
      }
   }

   public static void stop() {
      if (server != null) {
         server.stop(0);
         server = null;
      }
   }

   private static List<String> lan() {
      List<String> found = new ArrayList<>();

      try {
         for (NetworkInterface net : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (net.isUp() && !net.isLoopback()) {
               for (InetAddress address : Collections.list(net.getInetAddresses())) {
                  if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                     found.add(address.getHostAddress());
                  }
               }
            }
         }
      } catch (Exception var5) {
      }

      return found;
   }

   private static void page(HttpExchange exchange) throws IOException {
      страница(exchange, "assets/mcfriend/talk.html");
   }

   private static void страница(HttpExchange exchange, String путь) throws IOException {
      byte[] body;
      try (InputStream in = TalkPanel.class.getClassLoader().getResourceAsStream(путь)) {
         if (in == null) {
            send(
               exchange,
               404,
               "text/plain; charset=utf-8",
               "\u0441\u0442\u0440\u0430\u043d\u0438\u0446\u0430 \u043d\u0435 \u043d\u0430\u0448\u043b\u0430\u0441\u044c".getBytes(StandardCharsets.UTF_8)
            );
            return;
         }

         body = in.readAllBytes();
      }

      send(exchange, 200, "text/html; charset=utf-8", body);
   }

   private static void say(HttpExchange exchange) throws IOException {
      Map<String, String> есть = query(exchange);
      String что = есть.getOrDefault("\u0447\u0442\u043e", "").trim();
      if (что.isEmpty()) {
         send(
            exchange,
            400,
            "text/plain; charset=utf-8",
            "\u043d\u0435\u0447\u0435\u0433\u043e \u0433\u043e\u0432\u043e\u0440\u0438\u0442\u044c".getBytes(StandardCharsets.UTF_8)
         );
      } else {
         СКАЗАТЬ.set(new String[]{что, есть.getOrDefault("\u043a\u0430\u043a", "\u0441\u043f\u043e\u043a\u043e\u0439\u043d\u043e")});
         McFriend.LOGGER.info("\u0420\u0435\u0447\u044c: \u0438\u0437 \u043e\u043a\u043d\u0430 \u043f\u0440\u0438\u0448\u043b\u043e \u00ab{}\u00bb", что);
         send(exchange, 200, "text/plain; charset=utf-8", "\u043e\u043a".getBytes(StandardCharsets.UTF_8));
      }
   }

   private static void alivePage(HttpExchange exchange) throws IOException {
      страница(exchange, "assets/mcfriend/alive.html");
   }

   private static Map<Identifier, Long> молчание(BoryaEntity who) {
      Map<Identifier, Long> снимок = new HashMap<>();
      long сейчас = who.level().getGameTime();

      for (Identifier вид : Lines.звери().keySet()) {
         long тиков = who.said().ждать(вид, сейчас);
         if (тиков > 0L) {
            снимок.put(вид, (тиков + 19L) / 20L);
         }
      }

      return снимок;
   }

   private static void alive(HttpExchange exchange) throws IOException {
      StringBuilder json = new StringBuilder("[");
      boolean первый = true;

      for (Entry<Identifier, String> зверь : Lines.звери().entrySet()) {
         Identifier вид = зверь.getKey();
         if (!Lines.ПЛЮХ.equals(вид) && !Lines.ВЫЛЕЗ.equals(вид)) {
            boolean вода = Lines.ПЕРЕД_ВОДОЙ.equals(вид);
            boolean живой = !Lines.незверь(вид);
            boolean небо = Lines.СОЛНЦЕ.equals(вид) || Lines.ЛУНА.equals(вид);
            String зовут = вода
               ? "\u0412\u043e\u0434\u0430 \u2014 \u0443 \u043a\u0440\u0430\u044f, \u043f\u043b\u044e\u0445\u043d\u0443\u043b\u0441\u044f, \u0432\u044b\u043b\u0435\u0437"
               : зверь.getValue();
            int реплик = вода ? Lines.сколько(Lines.ПЕРЕД_ВОДОЙ) + Lines.сколько(Lines.ПЛЮХ) + Lines.сколько(Lines.ВЫЛЕЗ) : Lines.сколько(вид);
            if (!первый) {
               json.append(',');
            }

            первый = false;
            json.append("{\"\u0432\u0438\u0434\":\"")
               .append(вид)
               .append("\",\"\u0437\u043e\u0432\u0443\u0442\":\"")
               .append(вJson(зовут))
               .append("\",\"\u0433\u0440\u0443\u043f\u043f\u0430\":\"")
               .append(живой ? "\u0437\u0432\u0435\u0440\u0438" : "\u043e\u0441\u0442\u0430\u043b\u044c\u043d\u043e\u0435")
               .append("\",\"\u0441\u043c\u043e\u0442\u0440\u0435\u0442\u044c\":")
               .append(живой || небо)
               .append(",\"\u0441\u0431\u0440\u043e\u0441\":")
               .append(живой || небо)
               .append(",\"\u0440\u0435\u043f\u043b\u0438\u043a\":")
               .append(реплик)
               .append(",\"\u0432\u0441\u0442\u0440\u0435\u0447\":")
               .append(ВСТРЕЧИ.getOrDefault(вид, 0))
               .append(",\"\u043c\u043e\u043b\u0447\u0438\u0442\":")
               .append(МОЛЧИТ.getOrDefault(вид, 0L))
               .append('}');
         }
      }

      json.append(']');
      send(exchange, 200, "application/json; charset=utf-8", json.toString().getBytes(StandardCharsets.UTF_8));
   }

   private static String вJson(String текст) {
      return текст.replace("\\", "\\\\").replace("\"", "\\\"");
   }

   private static void notice(HttpExchange exchange) throws IOException {
      String вид = query(exchange).getOrDefault("\u0432\u0438\u0434", "").trim();
      Identifier кто = Identifier.tryParse(вид);
      if (кто == null) {
         send(exchange, 400, "text/plain; charset=utf-8", "\u043d\u0435 \u0442\u043e\u0442 \u0432\u0438\u0434".getBytes(StandardCharsets.UTF_8));
      } else {
         ВНИМАНИЕ.set(кто);
         send(exchange, 200, "text/plain; charset=utf-8", "\u043e\u043a".getBytes(StandardCharsets.UTF_8));
      }
   }

   private static void forget(HttpExchange exchange) throws IOException {
      ЗАБЫТЬ.set(query(exchange).getOrDefault("\u0432\u0438\u0434", "\u0432\u0441\u0435\u0445").trim());
      send(exchange, 200, "text/plain; charset=utf-8", "\u043e\u043a".getBytes(StandardCharsets.UTF_8));
   }

   private static void resetMet(HttpExchange exchange) throws IOException {
      СБРОСИТЬ.set(query(exchange).getOrDefault("\u0432\u0438\u0434", "").trim());
      send(exchange, 200, "text/plain; charset=utf-8", "\u043e\u043a".getBytes(StandardCharsets.UTF_8));
   }

   private static void flip(HttpExchange exchange) throws IOException {
      String как = query(exchange).getOrDefault("\u043a\u0430\u043a", "0");
      ЗА_МНОЙ.set("1".equals(как) || "\u0434\u0430".equals(как) || "true".equals(как));
      send(exchange, 200, "text/plain; charset=utf-8", "\u043e\u043a".getBytes(StandardCharsets.UTF_8));
   }

   private static Map<String, String> query(HttpExchange exchange) {
      Map<String, String> есть = new HashMap<>();
      String строка = exchange.getRequestURI().getRawQuery();
      if (строка == null) {
         return есть;
      } else {
         for (String кусок : строка.split("&")) {
            int знак = кусок.indexOf(61);
            if (знак > 0) {
               есть.put(
                  URLDecoder.decode(кусок.substring(0, знак), StandardCharsets.UTF_8), URLDecoder.decode(кусок.substring(знак + 1), StandardCharsets.UTF_8)
               );
            }
         }

         return есть;
      }
   }

   private static void send(HttpExchange exchange, int code, String type, byte[] body) throws IOException {
      exchange.getResponseHeaders().add("Content-Type", type);
      exchange.getResponseHeaders().add("Cache-Control", "no-store");
      exchange.sendResponseHeaders(code, body.length);

      try (OutputStream out = exchange.getResponseBody()) {
         out.write(body);
      }
   }
}
