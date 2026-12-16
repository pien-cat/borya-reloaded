package net.donila.friend.debug;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.Desktop;
import java.awt.Desktop.Action;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.donila.friend.McFriend;
import net.donila.friend.task.RainTalk;
import net.fabricmc.loader.api.FabricLoader;

public final class Panel {
   private static final int PORT = 7654;
   private static final int TRIES = 5;
   private static HttpServer server;
   private static int port;
   private static final Map<Integer, String> snapshots = new ConcurrentHashMap<>();
   private static final ConcurrentLinkedQueue<Panel.Edit> edits = new ConcurrentLinkedQueue<>();
   private static final ConcurrentLinkedQueue<Panel.Flip> flips = new ConcurrentLinkedQueue<>();
   private static final ConcurrentLinkedQueue<Panel.Forget> forgets = new ConcurrentLinkedQueue<>();
   private static final String[] BROWSERS = new String[]{
      "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
      "C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe",
      System.getenv("LOCALAPPDATA") + "\\Google\\Chrome\\Application\\chrome.exe",
      "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe",
      "C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe",
      "chrome",
      "msedge"
   };

   private Panel() {
   }

   public static boolean running() {
      return server != null;
   }

   public static String address() {
      return "http://127.0.0.1:" + port + "/";
   }

   public static void start(boolean openBrowser) {
      if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
         for (int step = 0; step < 5 && server == null; step++) {
            try {
               HttpServer fresh = HttpServer.create(new InetSocketAddress("127.0.0.1", 7654 + step), 0);
               fresh.createContext("/", Panel::page);
               fresh.createContext("/\u0434\u0430\u043d\u043d\u044b\u0435", Panel::data);
               fresh.createContext("/\u043f\u0440\u0430\u0432\u043a\u0430", Panel::edit);
               fresh.createContext("/\u0432\u044b\u043a\u043b\u044e\u0447\u0430\u0442\u0435\u043b\u044c", Panel::flip);
               fresh.createContext("/\u0437\u0430\u0431\u044b\u0442\u044c", Panel::forget);
               fresh.createContext("/\u0441\u0431\u0440\u043e\u0441", Panel::сброс);
               fresh.setExecutor(null);
               fresh.start();
               server = fresh;
               port = 7654 + step;
            } catch (IOException var3) {
            }
         }

         if (server == null) {
            McFriend.LOGGER
               .warn(
                  "\u041e\u0442\u043b\u0430\u0434\u043e\u0447\u043d\u043e\u0435 \u043e\u043a\u043d\u043e: \u043d\u0435 \u043d\u0430\u0448\u043b\u043e\u0441\u044c \u0441\u0432\u043e\u0431\u043e\u0434\u043d\u043e\u0433\u043e \u043f\u043e\u0440\u0442\u0430, \u043f\u0440\u043e\u043f\u0443\u0441\u043a\u0430\u044e"
               );
         } else {
            McFriend.LOGGER.info("\u041e\u0442\u043b\u0430\u0434\u043e\u0447\u043d\u043e\u0435 \u043e\u043a\u043d\u043e: {}", address());
            if (openBrowser) {
               open();
            }
         }
      }
   }

   public static void stop() {
      if (server != null) {
         server.stop(0);
         server = null;
      }
   }

   private static void open() {
      for (String browser : BROWSERS) {
         if (browser != null) {
            boolean bare = !browser.contains("\\") && !browser.contains("/");
            if (bare || Files.isExecutable(Path.of(browser))) {
               try {
                  new ProcessBuilder(browser, "--app=" + address(), "--window-size=780,920").start();
                  McFriend.LOGGER
                     .info(
                        "\u041e\u0442\u043b\u0430\u0434\u043e\u0447\u043d\u043e\u0435 \u043e\u043a\u043d\u043e: \u043e\u0442\u043a\u0440\u044b\u043b \u043e\u0442\u0434\u0435\u043b\u044c\u043d\u044b\u043c \u043e\u043a\u043d\u043e\u043c"
                     );
                  return;
               } catch (Exception var7) {
               }
            }
         }
      }

      try {
         Desktop desktop = Desktop.isDesktopSupported() ? Desktop.getDesktop() : null;
         if (desktop != null && desktop.isSupported(Action.BROWSE)) {
            desktop.browse(URI.create(address()));
            McFriend.LOGGER
               .info(
                  "\u041e\u0442\u043b\u0430\u0434\u043e\u0447\u043d\u043e\u0435 \u043e\u043a\u043d\u043e: \u0431\u0440\u0430\u0443\u0437\u0435\u0440\u0430 \u0434\u043b\u044f \u043e\u0442\u0434\u0435\u043b\u044c\u043d\u043e\u0433\u043e \u043e\u043a\u043d\u0430 \u043d\u0435 \u043d\u0430\u0448\u043b\u043e\u0441\u044c, \u043e\u0442\u043a\u0440\u044b\u043b \u0432\u043a\u043b\u0430\u0434\u043a\u043e\u0439"
               );
            return;
         }
      } catch (Throwable var6) {
      }

      McFriend.LOGGER
         .info(
            "\u041e\u0442\u043b\u0430\u0434\u043e\u0447\u043d\u043e\u0435 \u043e\u043a\u043d\u043e: \u043e\u0442\u043a\u0440\u043e\u0439 \u0441\u0430\u043c \u2014 {}",
            address()
         );
   }

   public static void publish(int who, String json) {
      snapshots.put(who, json);
   }

   public static void forget(int who) {
      snapshots.remove(who);
   }

   public static List<Panel.Edit> take(int who) {
      List<Panel.Edit> mine = null;

      for (int left = edits.size(); left > 0; left--) {
         Panel.Edit one = edits.poll();
         if (one == null) {
            break;
         }

         if (one.who() != who) {
            edits.add(one);
         } else {
            if (mine == null) {
               mine = new ArrayList<>(1);
            }

            mine.add(one);
         }
      }

      return mine == null ? List.of() : mine;
   }

   public static List<Panel.Forget> forgets(int who) {
      List<Panel.Forget> mine = null;

      for (int left = forgets.size(); left > 0; left--) {
         Panel.Forget one = forgets.poll();
         if (one == null) {
            break;
         }

         if (one.who() != who) {
            forgets.add(one);
         } else {
            if (mine == null) {
               mine = new ArrayList<>(1);
            }

            mine.add(one);
         }
      }

      return mine == null ? List.of() : mine;
   }

   public static List<Panel.Flip> flips(int who) {
      List<Panel.Flip> mine = null;

      for (int left = flips.size(); left > 0; left--) {
         Panel.Flip one = flips.poll();
         if (one == null) {
            break;
         }

         if (one.who() != who) {
            flips.add(one);
         } else {
            if (mine == null) {
               mine = new ArrayList<>(1);
            }

            mine.add(one);
         }
      }

      return mine == null ? List.of() : mine;
   }

   private static void page(HttpExchange exchange) throws IOException {
      byte[] body;
      try (InputStream in = Panel.class.getClassLoader().getResourceAsStream("assets/mcfriend/panel.html")) {
         if (in == null) {
            send(
               exchange,
               404,
               "text/plain; charset=utf-8",
               "panel.html \u043d\u0435 \u043d\u0430\u0448\u043b\u0430\u0441\u044c \u0432 \u043c\u043e\u0434\u0435".getBytes(StandardCharsets.UTF_8)
            );
            return;
         }

         body = in.readAllBytes();
      }

      send(exchange, 200, "text/html; charset=utf-8", body);
   }

   private static void data(HttpExchange exchange) throws IOException {
      StringBuilder json = new StringBuilder("[");
      boolean first = true;

      for (String one : snapshots.values()) {
         if (!first) {
            json.append(',');
         }

         json.append(one);
         first = false;
      }

      json.append(']');
      send(exchange, 200, "application/json; charset=utf-8", json.toString().getBytes(StandardCharsets.UTF_8));
   }

   private static void edit(HttpExchange exchange) throws IOException {
      Map<String, String> query = parse(exchange.getRequestURI().getRawQuery());

      try {
         int who = Integer.parseInt(query.getOrDefault("\u043a\u0442\u043e", ""));
         String what = query.getOrDefault("\u0447\u0442\u043e", "");
         double much = Double.parseDouble(query.getOrDefault("\u0441\u043a\u043e\u043b\u044c\u043a\u043e", ""));
         if (what.isEmpty()) {
            throw new IllegalArgumentException("\u0431\u0435\u0437 \u0438\u043c\u0435\u043d\u0438 \u043f\u043e\u043a\u0430\u0437\u0430\u0442\u0435\u043b\u044f");
         }

         edits.add(new Panel.Edit(who, what, much));
         send(exchange, 200, "text/plain; charset=utf-8", "\u043f\u0440\u0438\u043d\u044f\u0442\u043e".getBytes(StandardCharsets.UTF_8));
      } catch (RuntimeException var6) {
         send(
            exchange,
            400,
            "text/plain; charset=utf-8",
            ("\u043d\u0435 \u043f\u043e\u043d\u044f\u043b \u043f\u0440\u0430\u0432\u043a\u0443: " + var6.getMessage()).getBytes(StandardCharsets.UTF_8)
         );
      }
   }

   private static void forget(HttpExchange exchange) throws IOException {
      Map<String, String> query = parse(exchange.getRequestURI().getRawQuery());

      try {
         int who = Integer.parseInt(query.getOrDefault("\u043a\u0442\u043e", ""));
         long what = Long.parseLong(query.getOrDefault("\u0447\u0442\u043e", ""));
         forgets.add(new Panel.Forget(who, what));
         send(exchange, 200, "text/plain; charset=utf-8", "\u043f\u0440\u0438\u043d\u044f\u0442\u043e".getBytes(StandardCharsets.UTF_8));
      } catch (RuntimeException var5) {
         send(
            exchange,
            400,
            "text/plain; charset=utf-8",
            ("\u043d\u0435 \u043f\u043e\u043d\u044f\u043b \u043a\u0440\u0435\u0441\u0442\u0438\u043a: " + var5.getMessage()).getBytes(StandardCharsets.UTF_8)
         );
      }
   }

   private static void flip(HttpExchange exchange) throws IOException {
      Map<String, String> query = parse(exchange.getRequestURI().getRawQuery());

      try {
         int who = Integer.parseInt(query.getOrDefault("\u043a\u0442\u043e", ""));
         String what = query.getOrDefault("\u0447\u0442\u043e", "");
         String how = query.getOrDefault("\u043a\u0430\u043a", "");
         if (what.isEmpty()) {
            throw new IllegalArgumentException(
               "\u0431\u0435\u0437 \u0438\u043c\u0435\u043d\u0438 \u0432\u044b\u043a\u043b\u044e\u0447\u0430\u0442\u0435\u043b\u044f"
            );
         }

         if (!how.equals("0") && !how.equals("1")) {
            throw new IllegalArgumentException(
               "\u00ab\u043a\u0430\u043a\u00bb \u0434\u043e\u043b\u0436\u043d\u043e \u0431\u044b\u0442\u044c 0 \u0438\u043b\u0438 1"
            );
         }

         flips.add(new Panel.Flip(who, what, how.equals("1")));
         send(exchange, 200, "text/plain; charset=utf-8", "\u043f\u0440\u0438\u043d\u044f\u0442\u043e".getBytes(StandardCharsets.UTF_8));
      } catch (RuntimeException var5) {
         send(
            exchange,
            400,
            "text/plain; charset=utf-8",
            ("\u043d\u0435 \u043f\u043e\u043d\u044f\u043b \u0432\u044b\u043a\u043b\u044e\u0447\u0430\u0442\u0435\u043b\u044c: " + var5.getMessage())
               .getBytes(StandardCharsets.UTF_8)
         );
      }
   }

   private static void сброс(HttpExchange exchange) throws IOException {
      RainTalk.сброс();
      send(exchange, 200, "text/plain; charset=utf-8", "\u043f\u0440\u0438\u043d\u044f\u0442\u043e".getBytes(StandardCharsets.UTF_8));
   }

   private static Map<String, String> parse(String query) {
      Map<String, String> out = new HashMap<>();
      if (query != null && !query.isEmpty()) {
         for (String pair : query.split("&")) {
            int at = pair.indexOf(61);
            if (at > 0) {
               out.put(URLDecoder.decode(pair.substring(0, at), StandardCharsets.UTF_8), URLDecoder.decode(pair.substring(at + 1), StandardCharsets.UTF_8));
            }
         }

         return out;
      } else {
         return out;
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

   public static String quote(String raw) {
      StringBuilder out = new StringBuilder("\"");

      for (int i = 0; i < raw.length(); i++) {
         char c = raw.charAt(i);
         switch (c) {
            case '\t':
               out.append("\\t");
               break;
            case '\n':
               out.append("\\n");
               break;
            case '\r':
               out.append("\\r");
               break;
            case '"':
               out.append("\\\"");
               break;
            case '\\':
               out.append("\\\\");
               break;
            default:
               if (c < ' ') {
                  out.append(String.format("\\u%04x", Integer.valueOf(c)));
               } else {
                  out.append(c);
               }
         }
      }

      return out.append('"').toString();
   }

   public record Edit(int who, String meter, double value) {
   }

   public record Flip(int who, String name, boolean on) {
   }

   public record Forget(int who, long entry) {
   }
}
