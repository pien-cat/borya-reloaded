package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;

public final class ПроситсяВШахту implements Task {
   static final int RANK = 10;
   static final double ПОДОШЁЛ = 4.0;
   static final double ПОДОЙТИ = 5.0;
   static final double УШЁЛ = 24.0;
   static final double НЕ_ДОГНАТЬ = 40.0;
   static final int НЕ_ДОЙТИ = 200;
   static final int СКАЗАТЬ_ПРОБУЕТ = 40;
   private Player ты;
   private int trip = -1;
   private BlockPos куда;
   private int послалВ;
   private double ближе;
   private int ближеВ;
   private int сказатьДо = -1;
   private String делает = "";
   private int заСпинуВ = -1073741824;

   @Override
   public String name() {
      return "\u043f\u0440\u043e\u0441\u0438\u0442\u0441\u044f \u0441 \u0442\u043e\u0431\u043e\u0439 \u0432 \u0448\u0430\u0445\u0442\u0443";
   }

   @Override
   public int rank() {
      return 10;
   }

   @Override
   public String doing() {
      return this.делает;
   }

   @Override
   public boolean claims(BoryaEntity who) {
      return who.level() instanceof ServerLevel && who.шахта().просится() && !who.isSleeping() && !who.вОбмороке() && !who.погиб();
   }

   private static Player ближний(BoryaEntity who) {
      return who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), -1.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
   }

   @Override
   public void begin(BoryaEntity who) {
      this.ты = ближний(who);
      this.trip = -1;
      this.куда = null;
      this.послалВ = 0;
      this.ближе = Double.MAX_VALUE;
      this.ближеВ = who.tickCount;
      this.сказатьДо = -1;
      this.заСпинуВ = -1073741824;
      this.делает = who.шахта().ждётОтвета()
         ? "\u0436\u0434\u0451\u0442 \u043e\u0442\u0432\u0435\u0442\u0430"
         : "\u0438\u0434\u0451\u0442 \u043a \u0442\u0435\u0431\u0435";
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0442\u044b \u0432 \u0448\u0430\u0445\u0442\u0435 \u0431\u0435\u0437 \u043a\u043d\u043e\u043f\u043a\u0438 \u2014 {}",
            who.шахта().ждётОтвета()
               ? "\u0436\u0434\u0443 \u043e\u0442\u0432\u0435\u0442\u0430: \u00ab\u041f\u043e\u0448\u043b\u0438\u00bb \u0438\u043b\u0438 \u00ab\u041d\u0435\u0442\u00bb"
               : "\u0438\u0434\u0443 \u043a \u0442\u0435\u0431\u0435, \u043f\u043e\u043f\u0440\u043e\u0448\u0443\u0441\u044c \u0441 \u0442\u043e\u0431\u043e\u0439"
         );
   }

   @Override
   public void tick(BoryaEntity who) {
      if (this.ты == null || !this.ты.isAlive() || this.ты.level() != who.level()) {
         this.ты = ближний(who);
      }

      if (this.ты == null) {
         who.шахта().неОтветил(who, "\u0442\u0435\u0431\u044f \u043d\u0435\u0442");
      } else {
         double до = who.distanceTo(this.ты);
         if (who.шахта().ждётОтвета()) {
            this.делает = "\u0436\u0434\u0451\u0442 \u043e\u0442\u0432\u0435\u0442\u0430";
            if (до > 24.0) {
               who.шахта()
                  .неОтветил(
                     who,
                     "\u043d\u0435 \u043e\u0442\u0432\u0435\u0442\u0438\u043b \u0438 \u0443\u0448\u0451\u043b \u0434\u0430\u043b\u044c\u0448\u0435 24 \u0431\u043b\u043e\u043a\u043e\u0432"
                  );
            } else if (who.шахта().ждётДолго(who.level().getGameTime())) {
               who.шахта().промолчал(who);
            } else {
               Gaze.at(who, this.ты.getEyePosition());
               this.стоять(who);
            }
         } else if (до > 40.0) {
            who.шахта()
               .неОтветил(who, "\u0442\u044b \u0443\u0448\u0451\u043b, \u043f\u043e\u043a\u0430 \u044f \u0448\u0451\u043b \u043a \u0442\u0435\u0431\u0435");
         } else {
            if (до < this.ближе - 1.0) {
               this.ближе = до;
               this.ближеВ = who.tickCount;
            }

            boolean недойти = who.tickCount - this.ближеВ > 200;
            if (!(до <= 4.0) && !недойти && this.сказатьДо < 0) {
               if (who.tickCount - this.заСпинуВ >= 20) {
                  this.заСпинуВ = who.tickCount;
                  if (Teleport.заСпину(who, this.ты, 4.0)) {
                     this.стоять(who);
                     this.ближе = who.distanceTo(this.ты);
                     this.ближеВ = who.tickCount;
                     return;
                  }
               }

               this.делает = "\u0438\u0434\u0451\u0442 \u043a \u0442\u0435\u0431\u0435";
               this.идти(who);
            } else {
               this.стоять(who);
               Gaze.глазами(who, this.ты);
               this.делает = "\u043f\u0440\u043e\u0441\u0438\u0442\u0441\u044f";
               if (this.сказатьДо < 0) {
                  this.сказатьДо = who.tickCount + 40;
               }

               boolean сказал = Remark.сказать(who, Lines.ШАХТА_ПРОСИТСЯ, this);
               if (сказал || who.tickCount >= this.сказатьДо) {
                  who.шахта().попросился();
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: {} \u2014 \u043f\u0440\u043e\u0448\u0443\u0441\u044c \u0441 \u0442\u043e\u0431\u043e\u0439 \u0432 \u0448\u0430\u0445\u0442\u0443{}, \u0436\u0434\u0443 \u043e\u0442\u0432\u0435\u0442\u0430 \u043a\u043e\u043b\u0435\u0441\u043e\u043c",
                        недойти && до > 4.0
                           ? "\u043d\u0435 \u0434\u043e\u0439\u0442\u0438 \u0434\u043e \u0442\u0435\u0431\u044f, \u043f\u0440\u043e\u0448\u0443 \u043e\u0442\u0441\u044e\u0434\u0430"
                           : "\u043f\u043e\u0434\u043e\u0448\u0451\u043b",
                        сказал
                           ? ""
                           : " (\u0444\u0440\u0430\u0437\u0443 \u0441\u043a\u0430\u0437\u0430\u0442\u044c \u043d\u0435 \u0432\u044b\u0448\u043b\u043e)"
                     );
               }
            }
         }
      }
   }

   private void идти(BoryaEntity who) {
      BlockPos где = this.ты.blockPosition();
      boolean идёт = this.trip >= 0 && who.trip() == this.trip;
      if (!идёт || who.tickCount - this.послалВ >= 20 && (this.куда == null || где.distSqr(this.куда) > 2.25)) {
         this.trip = who.sendTo(где) ? who.trip() : -1;
         this.куда = где;
         this.послалВ = who.tickCount;
      }
   }

   private void стоять(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      this.trip = -1;
      this.куда = null;
   }

   @Override
   public boolean done(BoryaEntity who) {
      return !who.шахта().просится();
   }

   @Override
   public void end(BoryaEntity who) {
      this.стоять(who);
      Gaze.отпустить(who, this.ты);
      Task кто = who.tasks().вытесняет();
      if (who.шахта().просится()
         && (
            кто instanceof Foe
               || кто instanceof Fight
               || кто instanceof Fear
               || кто instanceof Boom
               || кто instanceof Faint
               || кто instanceof Fallen
               || кто instanceof Тушится
               || кто instanceof Ashore
               || кто instanceof Замурован
         )) {
         who.шахта().проситьСнова();
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u043f\u0440\u043e\u0441\u0438\u043b\u0441\u044f \u0441 \u0442\u043e\u0431\u043e\u0439 \u2014 \u043f\u0435\u0440\u0435\u0431\u0438\u043b\u0438 ({}), \u043f\u043e\u0442\u043e\u043c \u043f\u043e\u043f\u0440\u043e\u0448\u0443\u0441\u044c \u0441\u043d\u043e\u0432\u0430",
               кто.name()
            );
      }

      this.ты = null;
   }
}
