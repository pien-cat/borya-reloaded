package net.donila.friend.mind;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class Llm {
   private static final ExecutorService POOL = Executors.newSingleThreadExecutor(runnable -> {
      Thread t = new Thread(runnable, "mcfriend-mind");
      t.setDaemon(true);
      return t;
   });

   private Llm() {
   }

   public static CompletableFuture<String> ask(Llm.Settings settings, String system, String user) {
      return CompletableFuture.supplyAsync(() -> call(settings, system, user), POOL);
   }

   private static String call(Llm.Settings settings, String system, String user) {
      byte[] body = buildBody(settings, system, user).getBytes(StandardCharsets.UTF_8);
      HttpURLConnection connection = null;

      String var6;
      try {
         connection = (HttpURLConnection)URI.create(settings.url()).toURL().openConnection();
         connection.setRequestMethod("POST");
         connection.setDoOutput(true);
         connection.setConnectTimeout(5000);
         connection.setReadTimeout(settings.timeoutSeconds() * 1000);
         connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
         connection.setFixedLengthStreamingMode(body.length);

         try (OutputStream out = connection.getOutputStream()) {
            out.write(body);
         }

         int code = connection.getResponseCode();
         if (code != 200) {
            throw new Llm.LlmUnavailable(
               "\u043c\u043e\u0434\u0435\u043b\u044c \u043e\u0442\u0432\u0435\u0442\u0438\u043b\u0430 \u043a\u043e\u0434\u043e\u043c "
                  + code
                  + ": "
                  + shorten(read(connection.getErrorStream()))
            );
         }

         var6 = extractText(read(connection.getInputStream()));
      } catch (Llm.LlmUnavailable var16) {
         throw var16;
      } catch (Exception var17) {
         throw new Llm.LlmUnavailable(
            "\u043d\u0435 \u0434\u043e\u0441\u0442\u0443\u0447\u0430\u043b\u0441\u044f \u0434\u043e \u043c\u043e\u0434\u0435\u043b\u0438: " + var17, var17
         );
      } finally {
         if (connection != null) {
            connection.disconnect();
         }
      }

      return var6;
   }

   private static String read(InputStream in) throws Exception {
      if (in == null) {
         return "";
      } else {
         InputStream stream = in;

         String var3;
         try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            stream.transferTo(buffer);
            var3 = buffer.toString(StandardCharsets.UTF_8);
         } catch (Throwable var5) {
            if (in != null) {
               try {
                  stream.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (in != null) {
            in.close();
         }

         return var3;
      }
   }

   private static String buildBody(Llm.Settings settings, String system, String user) {
      JsonArray messages = new JsonArray();
      messages.add(message("system", system));
      messages.add(message("user", user));
      JsonObject root = new JsonObject();
      root.addProperty("model", settings.model());
      root.addProperty("temperature", settings.temperature());
      root.addProperty("max_tokens", settings.maxTokens());
      root.addProperty("stream", false);
      root.add("messages", messages);
      return root.toString();
   }

   private static JsonObject message(String role, String content) {
      JsonObject m = new JsonObject();
      m.addProperty("role", role);
      m.addProperty("content", content);
      return m;
   }

   private static String extractText(String json) {
      try {
         JsonObject root = JsonParser.parseString(json).getAsJsonObject();
         JsonArray choices = root.getAsJsonArray("choices");
         if (choices != null && !choices.isEmpty()) {
            String text = choices.get(0).getAsJsonObject().getAsJsonObject("message").get("content").getAsString();
            return tidy(text);
         } else {
            throw new Llm.LlmUnavailable(
               "\u043c\u043e\u0434\u0435\u043b\u044c \u0432\u0435\u0440\u043d\u0443\u043b\u0430 \u043f\u0443\u0441\u0442\u043e\u0439 \u043e\u0442\u0432\u0435\u0442"
            );
         }
      } catch (Llm.LlmUnavailable var4) {
         throw var4;
      } catch (Exception var5) {
         throw new Llm.LlmUnavailable(
            "\u043d\u0435 \u0440\u0430\u0437\u043e\u0431\u0440\u0430\u043b \u043e\u0442\u0432\u0435\u0442 \u043c\u043e\u0434\u0435\u043b\u0438: "
               + shorten(json),
            var5
         );
      }
   }

   private static String tidy(String raw) {
      String text = raw.strip();

      while (text.length() > 1 && (text.startsWith("\"") && text.endsWith("\"") || text.startsWith("\u00ab") && text.endsWith("\u00bb"))) {
         text = text.substring(1, text.length() - 1).strip();
      }

      while (text.startsWith("\u2014") || text.startsWith("\u2013") || text.startsWith("-")) {
         text = text.substring(1).strip();
      }

      return text;
   }

   private static String shorten(String s) {
      return s == null ? "(\u043f\u0443\u0441\u0442\u043e)" : (s.length() > 200 ? s.substring(0, 200) + "\u2026" : s);
   }

   public static class LlmUnavailable extends RuntimeException {
      public LlmUnavailable(String message) {
         super(message);
      }

      public LlmUnavailable(String message, Throwable cause) {
         super(message, cause);
      }
   }

   public record Settings(String url, String model, double temperature, int maxTokens, int timeoutSeconds) {
   }
}
