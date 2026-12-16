package net.donila.friend.debug;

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
import net.donila.friend.McFriend;
import net.donila.friend.skills.SkillTiers;
import net.fabricmc.loader.api.FabricLoader;

public final class SkillsPanel {
   private static boolean включено;

   private SkillsPanel() {
   }

   public static void register() {
      включено = FabricLoader.getInstance().isDevelopmentEnvironment();
   }

   public static void routes(HttpServer server) {
      if (включено) {
         server.createContext("/navyki", SkillsPanel::страница);
         server.createContext("/navyki/data", SkillsPanel::данные);
         server.createContext("/navyki/set", SkillsPanel::поставить);
         server.createContext("/povyshenie", SkillsPanel::страницаПовышения);
         server.createContext("/povyshenie/data", SkillsPanel::данныеПовышения);
         server.createContext("/povyshenie/up", SkillsPanel::повысить);
      }
   }

   public static void адреса(int port, List<String> сети) {
      if (включено) {
         String код = WeatherPanel.кодОкна();
         StringBuilder файл = new StringBuilder(
            "\u041e\u043a\u043d\u043e \u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439 \u043d\u0430\u0432\u044b\u043a\u043e\u0432. \u041a\u043e\u0434: "
               + код
               + "\n\n"
         );
         String здесь = "http://127.0.0.1:" + port + "/navyki";
         McFriend.LOGGER
            .info(
               "\u041d\u0430\u0432\u044b\u043a\u0438, \u043e\u043a\u043d\u043e \u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439 \u043d\u0430 \u044d\u0442\u043e\u043c \u043a\u043e\u043c\u043f\u044c\u044e\u0442\u0435\u0440\u0435: {}",
               здесь
            );
         файл.append("\u041d\u0430 \u044d\u0442\u043e\u043c \u043a\u043e\u043c\u043f\u044c\u044e\u0442\u0435\u0440\u0435: ").append(здесь).append('\n');

         for (String host : сети) {
            String там = "http://" + host + ":" + port + "/navyki?k=" + код;
            McFriend.LOGGER
               .info(
                  "\u041d\u0430\u0432\u044b\u043a\u0438, \u043e\u043a\u043d\u043e \u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439 \u0441 \u0442\u0435\u043b\u0435\u0444\u043e\u043d\u0430 (\u0442\u043e\u0442 \u0436\u0435 \u0432\u0430\u0439\u0444\u0430\u0439): {}",
                  там
               );
            файл.append("\u0421 \u0442\u0435\u043b\u0435\u0444\u043e\u043d\u0430 (\u0442\u043e\u0442 \u0436\u0435 \u0432\u0430\u0439\u0444\u0430\u0439): ")
               .append(там)
               .append('\n');
         }

         записать("\u043e\u043a\u043d\u043e-\u043d\u0430\u0432\u044b\u043a\u043e\u0432.txt", файл.toString());
         StringBuilder файл2 = new StringBuilder(
            "\u041e\u043a\u043d\u043e \u043f\u043e\u0432\u044b\u0448\u0435\u043d\u0438\u044f \u043d\u0430\u0432\u044b\u043a\u043e\u0432. \u041a\u043e\u0434: "
               + код
               + "\n\n"
         );
         String здесь2 = "http://127.0.0.1:" + port + "/povyshenie";
         McFriend.LOGGER
            .info(
               "\u041d\u0430\u0432\u044b\u043a\u0438, \u043e\u043a\u043d\u043e \u043f\u043e\u0432\u044b\u0448\u0435\u043d\u0438\u044f \u043d\u0430 \u044d\u0442\u043e\u043c \u043a\u043e\u043c\u043f\u044c\u044e\u0442\u0435\u0440\u0435: {}",
               здесь2
            );
         файл2.append("\u041d\u0430 \u044d\u0442\u043e\u043c \u043a\u043e\u043c\u043f\u044c\u044e\u0442\u0435\u0440\u0435: ").append(здесь2).append('\n');

         for (String host : сети) {
            String там = "http://" + host + ":" + port + "/povyshenie?k=" + код;
            McFriend.LOGGER
               .info(
                  "\u041d\u0430\u0432\u044b\u043a\u0438, \u043e\u043a\u043d\u043e \u043f\u043e\u0432\u044b\u0448\u0435\u043d\u0438\u044f \u0441 \u0442\u0435\u043b\u0435\u0444\u043e\u043d\u0430 (\u0442\u043e\u0442 \u0436\u0435 \u0432\u0430\u0439\u0444\u0430\u0439): {}",
                  там
               );
            файл2.append("\u0421 \u0442\u0435\u043b\u0435\u0444\u043e\u043d\u0430 (\u0442\u043e\u0442 \u0436\u0435 \u0432\u0430\u0439\u0444\u0430\u0439): ")
               .append(там)
               .append('\n');
         }

         записать("\u043e\u043a\u043d\u043e-\u043f\u043e\u0432\u044b\u0448\u0435\u043d\u0438\u044f.txt", файл2.toString());
      }
   }

   private static void записать(String имя, String текст) {
      try {
         Path путь = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve(имя);
         Files.createDirectories(путь.getParent());
         Files.writeString(путь, текст, StandardCharsets.UTF_8);
      } catch (IOException var3) {
         McFriend.LOGGER
            .warn("\u041d\u0430\u0432\u044b\u043a\u0438: \u043d\u0435 \u0437\u0430\u043f\u0438\u0441\u0430\u043b {} \u2014 {}", имя, var3.getMessage());
      }
   }

   private static boolean свой(HttpExchange обмен) {
      InetAddress откуда = обмен.getRemoteAddress().getAddress();
      if (откуда != null && откуда.isLoopbackAddress()) {
         return true;
      } else {
         String запрос = обмен.getRequestURI().getRawQuery();
         return запрос != null && запрос.matches("(.*&)?k=" + WeatherPanel.кодОкна() + "(&.*)?");
      }
   }

   private static void страница(HttpExchange обмен) throws IOException {
      String путь = обмен.getRequestURI().getPath();
      if (!"/navyki".equals(путь) && !"/navyki/".equals(путь)) {
         отдать(обмен, 404, "text/plain; charset=utf-8", "\u043d\u0435\u0442 \u0442\u0430\u043a\u043e\u0433\u043e");
      } else if (!свой(обмен)) {
         отдать(обмен, 403, "text/plain; charset=utf-8", "\u043d\u0443\u0436\u0435\u043d \u043a\u043e\u0434: ?k=\u2026");
      } else {
         try (InputStream in = SkillsPanel.class.getClassLoader().getResourceAsStream("assets/mcfriend/navyki.html")) {
            if (in == null) {
               отдать(обмен, 404, "text/plain; charset=utf-8", "navyki.html \u043d\u0435 \u043d\u0430\u0448\u043b\u0430\u0441\u044c");
               return;
            }

            отдать(обмен, 200, "text/html; charset=utf-8", in.readAllBytes());
         }
      }
   }

   private static void данные(HttpExchange обмен) throws IOException {
      if (!свой(обмен)) {
         отдать(обмен, 403, "text/plain; charset=utf-8", "\u043d\u0443\u0436\u0435\u043d \u043a\u043e\u0434");
      } else {
         StringBuilder json = new StringBuilder("{");

         for (int i = 0; i < SkillTiers.ВЕТКИ.length; i++) {
            String в = SkillTiers.ВЕТКИ[i];
            json.append(i == 0 ? "" : ",").append('"').append(в).append("\":").append(SkillTiers.ступень(в));
         }

         отдать(обмен, 200, "application/json; charset=utf-8", json.append('}').toString());
      }
   }

   private static void поставить(HttpExchange обмен) throws IOException {
      if (!свой(обмен)) {
         отдать(обмен, 403, "text/plain; charset=utf-8", "\u043d\u0443\u0436\u0435\u043d \u043a\u043e\u0434");
      } else {
         String запрос = обмен.getRequestURI().getRawQuery();
         String ветка = "";
         int n = 0;

         for (String пара : запрос == null ? new String[0] : запрос.split("&")) {
            if (пара.startsWith("branch=")) {
               ветка = пара.substring(7);
            } else if (пара.startsWith("n=")) {
               try {
                  n = Integer.parseInt(пара.substring(2));
               } catch (NumberFormatException var9) {
                  n = 0;
               }
            }
         }

         if (n >= 1 && n <= 5 && ("all".equals(ветка) || SkillTiers.есть(ветка))) {
            for (String в : SkillTiers.ВЕТКИ) {
               if ("all".equals(ветка) || в.equals(ветка)) {
                  SkillTiers.поставить(в, n);
               }
            }

            отдать(обмен, 200, "text/plain; charset=utf-8", "\u043e\u043a");
         } else {
            отдать(
               обмен,
               400,
               "text/plain; charset=utf-8",
               "\u043d\u0435 \u043f\u043e\u043d\u044f\u043b: \u0432\u0435\u0442\u043a\u0430 \u0438 \u0441\u0442\u0443\u043f\u0435\u043d\u044c 1\u20135"
            );
         }
      }
   }

   private static void страницаПовышения(HttpExchange обмен) throws IOException {
      String путь = обмен.getRequestURI().getPath();
      if (!"/povyshenie".equals(путь) && !"/povyshenie/".equals(путь)) {
         отдать(обмен, 404, "text/plain; charset=utf-8", "\u043d\u0435\u0442 \u0442\u0430\u043a\u043e\u0433\u043e");
      } else if (!свой(обмен)) {
         отдать(обмен, 403, "text/plain; charset=utf-8", "\u043d\u0443\u0436\u0435\u043d \u043a\u043e\u0434: ?k=\u2026");
      } else {
         try (InputStream in = SkillsPanel.class.getClassLoader().getResourceAsStream("assets/mcfriend/povyshenie.html")) {
            if (in == null) {
               отдать(обмен, 404, "text/plain; charset=utf-8", "povyshenie.html \u043d\u0435 \u043d\u0430\u0448\u043b\u0430\u0441\u044c");
               return;
            }

            отдать(обмен, 200, "text/html; charset=utf-8", in.readAllBytes());
         }
      }
   }

   private static void данныеПовышения(HttpExchange обмен) throws IOException {
      if (!свой(обмен)) {
         отдать(обмен, 403, "text/plain; charset=utf-8", "\u043d\u0443\u0436\u0435\u043d \u043a\u043e\u0434");
      } else {
         StringBuilder json = new StringBuilder("{");

         for (int i = 0; i < SkillTiers.ВЕТКИ.length; i++) {
            String в = SkillTiers.ВЕТКИ[i];
            json.append(i == 0 ? "" : ",")
               .append('"')
               .append(в)
               .append("\":[")
               .append(SkillTiers.ступень(в))
               .append(',')
               .append(SkillTiers.показано(в))
               .append(']');
         }

         отдать(обмен, 200, "application/json; charset=utf-8", json.append('}').toString());
      }
   }

   private static void повысить(HttpExchange обмен) throws IOException {
      if (!свой(обмен)) {
         отдать(обмен, 403, "text/plain; charset=utf-8", "\u043d\u0443\u0436\u0435\u043d \u043a\u043e\u0434");
      } else {
         String запрос = обмен.getRequestURI().getRawQuery();
         String ветка = "";

         for (String пара : запрос == null ? new String[0] : запрос.split("&")) {
            if (пара.startsWith("branch=")) {
               ветка = пара.substring(7);
            }
         }

         if (!"all".equals(ветка) && !SkillTiers.есть(ветка)) {
            отдать(обмен, 400, "text/plain; charset=utf-8", "\u043d\u0435 \u043f\u043e\u043d\u044f\u043b \u0432\u0435\u0442\u043a\u0443");
         } else {
            int выросло = 0;

            for (String в : SkillTiers.ВЕТКИ) {
               if (("all".equals(ветка) || в.equals(ветка)) && SkillTiers.повысить(в)) {
                  выросло++;
               }
            }

            отдать(обмен, 200, "text/plain; charset=utf-8", выросло > 0 ? "\u043e\u043a" : "\u0443\u0436\u0435 \u043f\u044f\u0442\u0430\u044f");
         }
      }
   }

   private static void отдать(HttpExchange обмен, int статус, String тип, String тело) throws IOException {
      отдать(обмен, статус, тип, тело.getBytes(StandardCharsets.UTF_8));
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
