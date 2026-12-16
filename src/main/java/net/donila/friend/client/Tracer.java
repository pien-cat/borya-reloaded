package net.donila.friend.client;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class Tracer {
   private static final int MAX_TICKS = 1200;
   private static final int STEADY = 6;
   private static boolean on;
   private static int tick;
   private static Vec3 was;
   private static Vec3 left;
   private static int leftAt;
   private static boolean leftJumping;
   private static double apex;
   private static final List<String> flights = new ArrayList<>();
   private static final List<Tracer.Leg> legs = new ArrayList<>();
   private static boolean pending;
   private static int held;

   private Tracer() {
   }

   public static boolean isOn() {
      return on;
   }

   public static void set(Minecraft client, boolean want) {
      if (want != on) {
         on = want;
         if (on) {
            start(client);
         } else {
            stop();
         }
      }
   }

   private static void start(Minecraft client) {
      tick = 0;
      was = client.player == null ? Vec3.ZERO : client.player.position();
      left = null;
      flights.clear();
      legs.clear();
      held = 0;
      McFriend.LOGGER.info("=== \u0421\u041b\u0415\u0416\u041a\u0410 \u0412\u041a\u041b\u042e\u0427\u0415\u041d\u0410 ===");
      McFriend.LOGGER
         .info(
            " \u0442\u0438\u043a        x       y       z   \u0432\u043f\u0435\u0440\u0451\u0434    \u0432\u0432\u0435\u0440\u0445  \u043a\u043b\u0430\u0432\u0438\u0448\u0438   \u0441\u043e\u0441\u0442\u043e\u044f\u043d\u0438\u0435            \u043f\u043e\u0433\u0440  \u0432\u043e\u0437\u0434\u0443\u0445"
         );
   }

   private static void stop() {
      McFriend.LOGGER
         .info("=== \u0421\u041b\u0415\u0416\u041a\u0410 \u0412\u042b\u041a\u041b\u042e\u0427\u0415\u041d\u0410, \u0442\u0438\u043a\u043e\u0432 {} ===", tick);
      legs();
      McFriend.LOGGER.info("");
      if (flights.isEmpty()) {
         McFriend.LOGGER
            .info(
               "\u043f\u043e\u043b\u0451\u0442\u043e\u0432 \u043d\u0435 \u0431\u044b\u043b\u043e \u2014 \u0441 \u0437\u0435\u043c\u043b\u0438 \u043d\u0435 \u0441\u0445\u043e\u0434\u0438\u043b"
            );
      }

      for (String line : flights) {
         McFriend.LOGGER.info(line);
      }
   }

   private static void legs() {
      if (!legs.isEmpty()) {
         McFriend.LOGGER.info("");
         McFriend.LOGGER.info("=== \u0420\u0410\u0417\u0411\u041e\u0420 \u041f\u041e \u041a\u0423\u0421\u041a\u0410\u041c ===");
         McFriend.LOGGER.info("");
         McFriend.LOGGER
            .info(
               String.format(
                  "%-10s %-7s %-8s %-9s %-8s %-9s %-12s %s",
                  "\u0447\u0442\u043e",
                  "\u0442\u0438\u043a\u0438",
                  "\u0432\u0431\u043e\u043a",
                  "\u0442\u0438\u043a/\u0431\u043b\u043e\u043a",
                  "\u0432\u0432\u0435\u0440\u0445",
                  "\u0442\u0438\u043a/\u0431\u043b\u043e\u043a",
                  "\u0433\u043b\u0443\u0431\u0438\u043d\u0430",
                  "\u043f\u0440\u043e\u0447\u0435\u0435"
               )
            );

         for (Tracer.Leg leg : legs) {
            int ticks = leg.ended - leg.began;
            double flat = Math.sqrt((leg.to.x - leg.from.x) * (leg.to.x - leg.from.x) + (leg.to.z - leg.from.z) * (leg.to.z - leg.from.z));
            double lift = leg.to.y - leg.from.y;
            if (ticks >= 3 && (!(flat < 0.5) || !(Math.abs(lift) < 0.5))) {
               String extra = leg.wet
                  ? String.format(
                     "%s, \u0432\u043e\u0437\u0434\u0443\u0445\u0430 \u0443\u0448\u043b\u043e %d",
                     leg.swam
                        ? "\u0440\u0435\u0436\u0438\u043c \u043f\u043b\u0430\u0432\u0430\u043d\u044c\u044f \u0412\u041a\u041b\u042e\u0427\u0410\u041b\u0421\u042f"
                        : "\u043f\u043b\u044b\u043b \u043f\u043e\u0432\u0435\u0440\u0445\u0443",
                     leg.airFrom - leg.airTo
                  )
                  : "";
               McFriend.LOGGER
                  .info(
                     String.format(
                        "%-10s %-7d %-8s %-9s %-8s %-9s %-12s %s",
                        leg.wet ? "\u0412\u041f\u041b\u0410\u0412\u042c" : "\u043f\u043e \u0441\u0443\u0448\u0435",
                        ticks,
                        String.format("%.2f", flat),
                        flat >= 0.5 ? String.format("%.2f", ticks / flat) : "\u2014",
                        String.format("%+.2f", lift),
                        Math.abs(lift) >= 0.5 ? String.format("%.2f", ticks / Math.abs(lift)) : "\u2014",
                        leg.wet ? String.format("\u0434\u043e %.2f", leg.deepest) : "",
                        extra
                     )
                  );
            }
         }
      }
   }

   public static void tick(Minecraft client) {
      if (on) {
         LocalPlayer player = client.player;
         if (player != null) {
            if (tick >= 1200) {
               McFriend.LOGGER
                  .info(
                     "(\u043f\u0440\u0435\u0434\u0435\u043b {} \u0442\u0438\u043a\u043e\u0432 \u2014 \u0432\u044b\u043a\u043b\u044e\u0447\u0430\u044e \u0441\u0430\u043c\u0430)",
                     1200
                  );
               on = false;
               stop();
            } else {
               Vec3 now = player.position();
               double dx = now.x - was.x;
               double dy = now.y - was.y;
               double dz = now.z - was.z;
               double flat = Math.sqrt(dx * dx + dz * dz);
               boolean ground = player.onGround();
               boolean wet = player.isInWater();
               boolean under = player.isUnderWater();
               boolean swims = player.isSwimming();
               boolean sprint = player.isSprinting();
               boolean jumpKey = client.options.keyJump.isDown();
               double deep = player.getFluidHeight(FluidTags.WATER);
               int air = player.getAirSupply();
               McFriend.LOGGER
                  .info(
                     "{}  {} {} {}  {} {}  {}  {}  {} {}",
                     new Object[]{
                        String.format("%4d", tick),
                        String.format("%7.2f", now.x),
                        String.format("%7.2f", now.y),
                        String.format("%7.2f", now.z),
                        String.format("%7.4f", flat),
                        String.format("%8.4f", dy),
                        keys(client, sprint),
                        String.format("%-20s", state(ground, wet, under, swims)),
                        String.format("%5.2f", deep),
                        String.format("%4d", air)
                     }
                  );
               track(now, wet, deep, swims, under, air);
               if (left == null && !ground) {
                  left = was;
                  leftAt = tick;
                  leftJumping = jumpKey;
                  apex = was.y;
               }

               if (left != null) {
                  apex = Math.max(apex, now.y);
               }

               if (left != null && ground) {
                  double step = left.y - now.y;
                  double fell = apex - now.y;
                  double went = Math.sqrt((now.x - left.x) * (now.x - left.x) + (now.z - left.z) * (now.z - left.z));
                  flights.add(
                     String.format(
                        "\u041f\u041e\u041b\u0401\u0422 %d: %d \u0442\u0438\u043a\u043e\u0432, \u0432\u043f\u0435\u0440\u0451\u0434 %.2f, \u0441\u043f\u0443\u0441\u0442\u0438\u043b\u0441\u044f \u043d\u0430 %.2f, \u043f\u0430\u0434\u0430\u043b %.2f (\u0443\u0440\u043e\u043d %d), \u043e\u0442\u0440\u044b\u0432 %s",
                        flights.size() + 1,
                        tick - leftAt,
                        went,
                        step,
                        fell,
                        fell > 3.0 ? (int)Math.ceil(fell - 3.0) : 0,
                        leftJumping ? "\u0421 \u041f\u0420\u042b\u0416\u041a\u041e\u041c" : "\u0431\u0435\u0437 \u043f\u0440\u044b\u0436\u043a\u0430"
                     )
                  );
                  left = null;
               }

               was = now;
               tick++;
            }
         }
      }
   }

   private static void track(Vec3 now, boolean wet, double deep, boolean swims, boolean under, int air) {
      Tracer.Leg last = legs.isEmpty() ? null : legs.get(legs.size() - 1);
      if (last == null) {
         last = new Tracer.Leg(wet, tick, now, air);
         legs.add(last);
         pending = wet;
         held = 0;
      } else if (wet != last.wet) {
         if (wet == pending) {
            held++;
         } else {
            pending = wet;
            held = 1;
         }

         if (held >= 6) {
            last = new Tracer.Leg(wet, tick - 6, now, air);
            legs.add(last);
            held = 0;
         }
      } else {
         pending = wet;
         held = 0;
      }

      last.ended = tick;
      last.to = now;
      last.airTo = air;
      last.deepest = Math.min(last.deepest, now.y);
      last.swam |= swims;
      last.dived |= under;
   }

   private static String keys(Minecraft client, boolean sprint) {
      return (client.options.keyUp.isDown() ? "W" : "-")
         + (client.options.keyLeft.isDown() ? "A" : "-")
         + (client.options.keyDown.isDown() ? "S" : "-")
         + (client.options.keyRight.isDown() ? "D" : "-")
         + (client.options.keyJump.isDown() ? " ^" : "  ")
         + (client.options.keyShift.isDown() ? "v" : " ")
         + (sprint ? "\u00bb" : " ");
   }

   private static String state(boolean ground, boolean wet, boolean under, boolean swims) {
      StringBuilder out = new StringBuilder();
      out.append(ground ? "\u0437\u0435\u043c\u043b\u044f" : "     ");
      out.append(wet ? " \u0432\u043e\u0434\u0430" : "     ");
      out.append(under ? " \u0421 \u0413\u041e\u041b\u041e\u0412\u041e\u0419" : "          ");
      out.append(swims ? " \u041f\u041b\u042b\u0412\u0401\u0422" : "");
      return out.toString();
   }

   @Environment(EnvType.CLIENT)
   private static final class Leg {
      private final boolean wet;
      private final int began;
      private final Vec3 from;
      private int ended;
      private Vec3 to;
      private double deepest;
      private boolean swam;
      private boolean dived;
      private int airFrom;
      private int airTo;

      private Leg(boolean wet, int began, Vec3 from, int air) {
         this.wet = wet;
         this.began = began;
         this.from = from;
         this.to = from;
         this.ended = began;
         this.airFrom = air;
         this.airTo = air;
         this.deepest = from.y;
      }
   }
}
