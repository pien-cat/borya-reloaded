package net.donila.friend.nodes.built;

public final class Belts {
   private Belts() {
   }

   public static double[] of(String meter) {
      return switch (meter) {
         case "\u0441\u044b\u0442\u043e\u0441\u0442\u044c" -> new double[]{3.0, 5.0, 7.0};
         case "\u043e\u0442\u043d\u043e\u0448\u0435\u043d\u0438\u044f" -> new double[]{1.0, 4.0, 6.0, 8.0};
         case "\u0436\u0435\u043b\u0430\u043d\u0438\u0435 \u0432\u043d\u0438\u043c\u0430\u043d\u0438\u044f" -> new double[0];
         default -> throw new IllegalArgumentException(
            "\u043f\u043e\u043a\u0430\u0437\u0430\u0442\u0435\u043b\u044f \u00ab"
               + meter
               + "\u00bb \u0441\u043b\u043e\u0432\u0430\u0440\u044c \u043d\u043e\u0434 \u043d\u0435 \u0437\u043d\u0430\u0435\u0442 \u2014 \u043f\u0440\u0430\u0432\u044c \u043f\u043e\u044f\u0441\u0430 \u0432 \u043d\u043e\u0434\u044b.html"
         );
      };
   }
}
