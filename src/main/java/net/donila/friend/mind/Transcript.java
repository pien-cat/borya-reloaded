package net.donila.friend.mind;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import net.donila.friend.McFriend;
import net.fabricmc.loader.api.FabricLoader;

public final class Transcript {
   private static final int KEEP = 60;
   private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");
   private static final Deque<Transcript.Entry> ENTRIES = new ArrayDeque<>();
   private static String systemPrompt = "";

   private Transcript() {
   }

   public static synchronized void init() {
      write();
   }

   public static synchronized void rememberSystem(String prompt) {
      systemPrompt = prompt;
   }

   public static synchronized void add(String sent, String got, long millis, boolean failed) {
      ENTRIES.addFirst(new Transcript.Entry(LocalTime.now().format(CLOCK), sent, got, millis, failed));

      while (ENTRIES.size() > 60) {
         ENTRIES.removeLast();
      }

      write();
   }

   public static Path file() {
      return FabricLoader.getInstance().getGameDir().resolve("mcfriend-chat.html");
   }

   private static void write() {
      StringBuilder html = new StringBuilder(8192);
      html.append(
         "<!doctype html><html lang=\"ru\"><head><meta charset=\"utf-8\">\n<meta http-equiv=\"refresh\" content=\"3\">\n<title>\u0427\u0442\u043e \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0434\u0440\u0443\u0433</title>\n<style>\nbody{background:#0f1218;color:#e7eaf0;font:14px/1.55 \"Segoe UI\",system-ui,sans-serif;\n     margin:0;padding:24px;max-width:1000px}\nh1{font-size:18px;margin:0 0 4px}\n.sub{color:#6d7789;font:12px \"Cascadia Mono\",Consolas,monospace;margin-bottom:20px}\ndetails{background:#161a22;border:1px solid #262d39;border-radius:8px;\n        padding:10px 14px;margin-bottom:20px}\nsummary{cursor:pointer;color:#99a3b4;font-size:13px}\npre{white-space:pre-wrap;word-break:break-word;margin:10px 0 0;\n    font:12px/1.5 \"Cascadia Mono\",Consolas,monospace;color:#99a3b4}\n.turn{border:1px solid #262d39;border-radius:8px;margin-bottom:12px;overflow:hidden}\n.head{display:flex;gap:14px;align-items:baseline;background:#1c212b;\n      padding:7px 14px;font:11px \"Cascadia Mono\",Consolas,monospace;color:#6d7789}\n.head .ms{margin-left:auto}\n.slow{color:#e0a041}\n.sent{padding:10px 14px;border-bottom:1px solid #1f2530}\n.sent pre{margin:0;color:#7ba0ef}\n.got{padding:12px 14px;font-size:15px;color:#e7eaf0}\n.got.bad{color:#e0808f;font:12px \"Cascadia Mono\",Consolas,monospace}\n.empty{color:#6d7789;padding:40px 0;text-align:center}\n</style></head><body>\n<h1>\u0427\u0442\u043e \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0434\u0440\u0443\u0433</h1>\n<div class=\"sub\">\u0441\u0442\u0440\u0430\u043d\u0438\u0446\u0430 \u043e\u0431\u043d\u043e\u0432\u043b\u044f\u0435\u0442\u0441\u044f \u0441\u0430\u043c\u0430 \u043a\u0430\u0436\u0434\u044b\u0435 3 \u0441\u0435\u043a\u0443\u043d\u0434\u044b &middot; \u043d\u043e\u0432\u044b\u0435 \u0441\u0432\u0435\u0440\u0445\u0443</div>\n"
      );
      html.append(
            "<details><summary>\u0425\u0430\u0440\u0430\u043a\u0442\u0435\u0440 \u2014 \u0443\u0445\u043e\u0434\u0438\u0442 \u0432 \u043a\u0430\u0436\u0434\u044b\u0439 \u0437\u0430\u043f\u0440\u043e\u0441 \u043e\u0442\u0434\u0435\u043b\u044c\u043d\u043e\u0439 \u0440\u043e\u043b\u044c\u044e</summary><pre>"
         )
         .append(
            escape(
               systemPrompt.isEmpty()
                  ? "(\u0435\u0449\u0451 \u043d\u0435 \u0431\u044b\u043b\u043e \u043d\u0438 \u043e\u0434\u043d\u043e\u0433\u043e \u0437\u0430\u043f\u0440\u043e\u0441\u0430)"
                  : systemPrompt
            )
         )
         .append("</pre></details>\n");
      if (ENTRIES.isEmpty()) {
         html.append(
            "<div class=\"empty\">\u041f\u043e\u043a\u0430 \u043d\u0438\u0447\u0435\u0433\u043e. \u041f\u043e\u0441\u0442\u0430\u0432\u044c \u043f\u0435\u0440\u0435\u0434 \u043d\u0438\u043c \u0440\u0443\u0434\u0443.</div>\n"
         );
      }

      for (Transcript.Entry e : ENTRIES) {
         html.append("<div class=\"turn\"><div class=\"head\"><span>")
            .append(e.time())
            .append("</span><span class=\"ms")
            .append(e.millis() > 4000L ? " slow" : "")
            .append("\">")
            .append(e.millis())
            .append(" \u043c\u0441</span></div>\n<div class=\"sent\"><pre>")
            .append(escape(e.sent()))
            .append("</pre></div>\n<div class=\"got")
            .append(e.failed() ? " bad" : "")
            .append("\">")
            .append(escape(e.got()))
            .append("</div></div>\n");
      }

      html.append("</body></html>");

      try {
         Files.writeString(file(), html.toString(), StandardCharsets.UTF_8);
      } catch (Exception var3) {
         McFriend.LOGGER
            .warn(
               "\u041d\u0435 \u0441\u043c\u043e\u0433 \u0437\u0430\u043f\u0438\u0441\u0430\u0442\u044c \u043f\u0440\u043e\u0442\u043e\u043a\u043e\u043b: {}",
               var3.getMessage()
            );
      }
   }

   private static String escape(String s) {
      return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
   }

   private record Entry(String time, String sent, String got, long millis, boolean failed) {
   }
}
