package net.donila.friend.debug;

import net.donila.friend.McFriend;
import net.minecraft.server.MinecraftServer;

public final class TickMeter {
   private static final double BUDGET_MS = 50.0;
   private static final double LOUD_MS = 25.0;
   private static final double CEILING_MS = 25.0;
   private static double afterMs = 5.0;
   private static final double EASE = 0.1;
   private static long searchEnded;
   private static long began;
   private static double searchMs;
   private static int searches;

   private TickMeter() {
   }

   public static void searched(double ms) {
      searchMs += ms;
      searches++;
      searchEnded = System.nanoTime();
   }

   public static double spent() {
      return (System.nanoTime() - began) / 1000000.0;
   }

   public static double spare() {
      return 25.0 - spent() - afterMs;
   }

   public static void begin(MinecraftServer server) {
      began = System.nanoTime();
   }

   public static void end(MinecraftServer server) {
      long now = System.nanoTime();
      double ms = (now - began) / 1000000.0;
      if (searches > 0 && searchEnded > began) {
         double after = (now - searchEnded) / 1000000.0;
         afterMs = afterMs + (after - afterMs) * 0.1;
      }

      double theirs = ms - searchMs;
      if (ms >= 50.0 || theirs >= 25.0) {
         McFriend.LOGGER
            .warn(
               "\u0422\u0418\u041a \u0420\u0410\u0421\u0422\u042f\u041d\u0423\u041b\u0421\u042f: {} \u043c\u0441 (\u043d\u043e\u0440\u043c\u0430 {}) | \u043f\u043e\u0438\u0441\u043a \u043f\u0443\u0442\u0438 {} \u043c\u0441 \u0437\u0430 {} \u0440\u0430\u0437 | \u0432\u0438\u043d\u043e\u0432\u0430\u0442 {}",
               new Object[]{
                  String.format("%.1f", ms),
                  String.format("%.0f", 50.0),
                  String.format("%.1f", searchMs),
                  searches,
                  theirs >= 25.0
                     ? "\u041d\u0415 \u041c\u042b \u2014 \u0438\u0433\u0440\u0430"
                     : "\u043c\u044b, \u0438 \u044d\u0442\u043e \u043f\u0435\u0440\u0435\u0431\u043e\u0440"
               }
            );
      }

      searchMs = 0.0;
      searches = 0;
   }
}
