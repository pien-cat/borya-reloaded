package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class WalkerWatch {
   private static final double STALL = 0.45;
   private static final double LEAP = 1.8;
   private static final double MOVING = 0.02;
   private static final int MEMORY = 10;
   private static final double[] recent = new double[10];
   private static Vec3 previous;
   private static int filled;
   private static int at;
   private static int hiccups;
   private static long windowBegan;

   private WalkerWatch() {
   }

   public static void tick(Minecraft client) {
      if (client.level == null) {
         previous = null;
      } else {
         WalkerEntity walker = null;

         for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof WalkerEntity found) {
               walker = found;
               break;
            }
         }

         if (walker == null) {
            previous = null;
         } else {
            Vec3 now = walker.position();
            if (previous == null) {
               previous = now;
               windowBegan = System.nanoTime();
            } else {
               double step = Math.sqrt((now.x - previous.x) * (now.x - previous.x) + (now.z - previous.z) * (now.z - previous.z));
               previous = now;
               double sum = 0.0;

               for (int i = 0; i < filled; i++) {
                  sum += recent[i];
               }

               double average = filled == 0 ? 0.0 : sum / filled;
               if (average > 0.02 && step > 0.0) {
                  if (step < average * 0.45) {
                     hiccups++;
                     McFriend.LOGGER
                        .warn(
                           "\u0423 \u041a\u041b\u0418\u0415\u041d\u0422\u0410 \u0417\u0410\u041c\u0418\u041d\u041a\u0410: \u0448\u0430\u0433 {} \u043f\u0440\u0438 \u043e\u0431\u044b\u0447\u043d\u044b\u0445 {}",
                           String.format("%.4f", step),
                           String.format("%.4f", average)
                        );
                  } else if (step > average * 1.8) {
                     hiccups++;
                     McFriend.LOGGER
                        .warn(
                           "\u0423 \u041a\u041b\u0418\u0415\u041d\u0422\u0410 \u0420\u042b\u0412\u041e\u041a \u0412\u0414\u041e\u0413\u041e\u041d\u041a\u0423: \u0448\u0430\u0433 {} \u043f\u0440\u0438 \u043e\u0431\u044b\u0447\u043d\u044b\u0445 {}",
                           String.format("%.4f", step),
                           String.format("%.4f", average)
                        );
                  }
               }

               recent[at] = step;
               at = (at + 1) % 10;
               filled = Math.min(filled + 1, 10);
               long now_ns = System.nanoTime();
               if (now_ns - windowBegan >= 60000000000L) {
                  if (hiccups > 0) {
                     McFriend.LOGGER
                        .warn(
                           "\u0417\u0410 \u041c\u0418\u041d\u0423\u0422\u0423 \u0443 \u043a\u043b\u0438\u0435\u043d\u0442\u0430: \u0440\u044b\u0432\u043a\u043e\u0432 {}",
                           hiccups
                        );
                  }

                  windowBegan = now_ns;
                  hiccups = 0;
               }
            }
         }
      }
   }
}
