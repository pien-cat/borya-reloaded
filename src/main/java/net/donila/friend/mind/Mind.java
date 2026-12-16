package net.donila.friend.mind;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import net.donila.friend.McFriend;

public class Mind {
   private final Queue<String> ready = new ConcurrentLinkedQueue<>();
   private final AtomicBoolean thinking = new AtomicBoolean(false);

   public boolean isThinking() {
      return this.thinking.get();
   }

   public boolean ask(String playerName, String memory, String situation) {
      Settings settings = Settings.get();
      if (!settings.enabled) {
         return false;
      } else if (!this.thinking.compareAndSet(false, true)) {
         return false;
      } else {
         String system = Prompt.system(playerName, memory);
         Transcript.rememberSystem(system);
         long started = System.currentTimeMillis();
         Llm.ask(settings.forRequest(), system, situation).whenComplete((answer, error) -> {
            long millis = System.currentTimeMillis() - started;
            if (error != null) {
               String why = rootMessage(error);
               McFriend.LOGGER.warn("\u041c\u043e\u0437\u0433 \u043c\u043e\u043b\u0447\u0438\u0442: {}", why);
               Transcript.add(situation, why, millis, true);
            } else if (answer != null && !answer.isBlank()) {
               this.ready.add(answer);
               Transcript.add(situation, answer, millis, false);
            }

            this.thinking.set(false);
         });
         return true;
      }
   }

   public String take() {
      return this.ready.poll();
   }

   private static String rootMessage(Throwable e) {
      Throwable t = e;

      while (t.getCause() != null) {
         t = t.getCause();
      }

      return t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
   }
}
