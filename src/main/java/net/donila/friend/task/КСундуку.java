package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

final class КСундуку {
   static final int ДОЙТИ_ДОЛЬШЕ = 1200;
   static final int У_СУНДУКА = 10;
   static final int СУНДУКОВ = 4;
   private final double даль;
   private BlockPos сундук;
   private BlockPos открыт;
   private boolean уСундука;
   private boolean переложил;
   private long паузаДо;
   private long шагС;
   private int trip = -1;
   private BlockPos послан;
   private long идтиНеРаньше;
   private int неВышло;
   private double дальПослал = Double.MAX_VALUE;
   private int сундуков;
   int положено;

   КСундуку(double даль) {
      this.даль = даль;
   }

   void начать(BoryaEntity who, BlockPos сундук, long сейчас) {
      this.сундук = сундук;
      this.шагС = сейчас;
      this.уСундука = false;
      this.переложил = false;
      this.trip = -1;
      this.послан = null;
      this.идтиНеРаньше = 0L;
      this.неВышло = 0;
      this.дальПослал = Double.MAX_VALUE;
      this.сундуков = 1;
      this.положено = 0;
   }

   BlockPos сундук() {
      return this.сундук;
   }

   КСундуку.Итог тик(BoryaEntity who, ServerLevel мир, long сейчас) {
      if (!Лишнее.цел(мир, this.сундук)) {
         return this.следующий(who, мир, сейчас) ? КСундуку.Итог.ИДЁТ : КСундуку.Итог.ГОТОВО;
      } else if (!this.уСундука) {
         if (!this.подойти(who, this.сундук, 1.8)) {
            if (сейчас - this.шагС <= 1200L && this.неВышло < 3) {
               return КСундуку.Итог.ИДЁТ;
            } else {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u2014 \u0434\u043e \u0441\u0443\u043d\u0434\u0443\u043a\u0430 {} \u043d\u0435 \u0434\u043e\u0448\u0451\u043b",
                     this.сундук.toShortString()
                  );
               return КСундуку.Итог.НЕ_ДОШЁЛ;
            }
         } else {
            this.стоп(who);
            Box.open(мир, this.сундук);
            this.открыт = this.сундук;
            Gaze.глазами(who, Vec3.atCenterOf(this.сундук));
            this.уСундука = true;
            this.паузаДо = сейчас + 10L;
            return КСундуку.Итог.ИДЁТ;
         }
      } else {
         Gaze.глазами(who, Vec3.atCenterOf(this.сундук));
         if (сейчас < this.паузаДо) {
            return КСундуку.Итог.ИДЁТ;
         } else if (!this.переложил) {
            Container ящик = Box.at(мир, this.сундук);
            int n = ящик == null ? 0 : Лишнее.положить(who, ящик);
            this.положено += n;
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u2014 \u043f\u043e\u043b\u043e\u0436\u0438\u043b \u043b\u0438\u0448\u043d\u0435\u0435 \u0432 \u0441\u0443\u043d\u0434\u0443\u043a {}: {} \u0448\u0442., \u043b\u0438\u0448\u043d\u0435\u0433\u043e \u043e\u0441\u0442\u0430\u043b\u043e\u0441\u044c \u043c\u0435\u0441\u0442 {}",
                  new Object[]{this.сундук.toShortString(), n, Лишнее.мест(who)}
               );
            Порт26.swing(who, InteractionHand.MAIN_HAND);
            this.переложил = true;
            this.паузаДо = сейчас + 10L;
            return КСундуку.Итог.ИДЁТ;
         } else {
            this.закрыть(мир);
            return this.следующий(who, мир, сейчас) ? КСундуку.Итог.ИДЁТ : КСундуку.Итог.ГОТОВО;
         }
      }
   }

   private boolean следующий(BoryaEntity who, ServerLevel мир, long сейчас) {
      if (this.сундуков < 4 && Лишнее.мест(who) != 0) {
         BlockPos другой = Лишнее.сундук(who, мир, this.даль);
         if (другой == null) {
            return false;
         } else {
            int было = this.сундуков;
            int положено = this.положено;
            this.начать(who, другой, сейчас);
            this.сундуков = было + 1;
            this.положено = положено;
            return true;
         }
      } else {
         return false;
      }
   }

   boolean подойти(BoryaEntity who, BlockPos куда, double близко) {
      double dx = who.getX() - (куда.getX() + 0.5);
      double dz = who.getZ() - (куда.getZ() + 0.5);
      if (Math.hypot(dx, dz) <= близко && Math.abs(who.getY() - куда.getY()) < 2.5
         || who.level() instanceof ServerLevel мир && РядомССундуком.рядом(who, мир, куда, близко)) {
         return true;
      } else {
         boolean идёт = this.trip >= 0 && who.trip() == this.trip;
         boolean ушла = this.послан == null || this.послан.distSqr(куда) > 9.0;
         long сейчас = who.level().getGameTime();
         if ((!идёт || ушла) && сейчас >= this.идтиНеРаньше) {
            double даль = Math.hypot(dx, dz);
            if (!идёт && !ушла && this.trip >= 0 && даль > this.дальПослал - 1.0) {
               this.неВышло++;
            }

            if (who.sendTo(куда)) {
               this.trip = who.trip();
               this.послан = куда.immutable();
            } else {
               this.неВышло++;
            }

            this.дальПослал = даль;
            this.идтиНеРаньше = сейчас + 20L;
         }

         return false;
      }
   }

   void заново(long сейчас) {
      this.trip = -1;
      this.послан = null;
      this.идтиНеРаньше = 0L;
      this.неВышло = 0;
      this.дальПослал = Double.MAX_VALUE;
      this.шагС = сейчас;
   }

   boolean неВышло(long сейчас) {
      return сейчас - this.шагС > 1200L || this.неВышло >= 3;
   }

   void стоп(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      this.trip = -1;
   }

   void закрыть(ServerLevel мир) {
      if (this.открыт != null) {
         Box.close(мир, this.открыт);
         this.открыт = null;
      }
   }

   static enum Итог {
      ИДЁТ,
      ГОТОВО,
      НЕ_ДОШЁЛ;
   }
}
