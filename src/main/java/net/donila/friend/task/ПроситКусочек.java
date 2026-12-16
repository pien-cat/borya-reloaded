package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

public final class ПроситКусочек implements Task {
   static final int RANK = 11;
   static final double РЯДОМ = 8.0;
   static final double ПОДОЙТИ = 2.5;
   static final int ПОСЛЕ = 30;
   private Player ты;
   private int неЕшьС = -1;
   private boolean идёт;
   private BlockPos куда;
   private int послалВ;

   @Override
   public String name() {
      return "\u043f\u0440\u043e\u0441\u0438\u0442 \u043a\u0443\u0441\u043e\u0447\u0435\u043a";
   }

   @Override
   public int rank() {
      return 11;
   }

   @Override
   public String doing() {
      return this.идёт
         ? "\u043f\u043e\u0434\u0445\u043e\u0434\u0438\u0442 \u043a \u0442\u0435\u0431\u0435"
         : "\u0441\u043c\u043e\u0442\u0440\u0438\u0442, \u043a\u0430\u043a \u0442\u044b \u0435\u0448\u044c";
   }

   @Override
   public boolean claims(BoryaEntity who) {
      if (!(who.level() instanceof ServerLevel мир && !who.isSleeping() && !who.вОбмороке() && !who.погиб() && !who.злится())) {
         return false;
      } else if (!who.голод().ждётОтвета() && who.голод().кусочекДали() == null) {
         Task сейчас = who.tasks().current();
         return сейчас != null
               && !(сейчас instanceof NothingToDo)
               && !(сейчас instanceof HomeIdle)
               && !(сейчас instanceof УВхода)
               && !(сейчас instanceof Follow)
            ? false
            : Поесть.просилБыКусочек(who, Поесть.сытость(who)) && кто(who, мир) != null;
      } else {
         return false;
      }
   }

   private static Player кто(BoryaEntity who, ServerLevel мир) {
      Player ты = мир.getNearestPlayer(who, 8.0);
      return ты != null && !ты.isSpectator() && ты.isAlive() && Поесть.тыЕшь(ты) && who.hasLineOfSight(ты) ? ты : null;
   }

   @Override
   public void begin(BoryaEntity who) {
      ServerLevel мир = (ServerLevel)who.level();
      this.ты = кто(who, мир);
      this.неЕшьС = -1;
      this.идёт = false;
      this.куда = null;
      this.послалВ = 0;
      if (this.ты != null) {
         long сейчас = мир.getGameTime();
         if (who.голод().можноКусочек(сейчас) && Remark.сказать(who, Lines.ЕДА_ТЫ_ЕШЬ, this)) {
            who.голод().кусочек(this.ты.getUUID(), сейчас);
         }

         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0442\u044b \u0435\u0448\u044c, \u0430 \u044f \u0433\u043e\u043b\u043e\u0434\u0435\u043d \u0438 \u0441\u0432\u043e\u0435\u0439 \u0435\u0434\u044b \u043d\u0435\u0442 \u2014 \u043f\u043e\u0434\u0445\u043e\u0436\u0443, \u0441\u043c\u043e\u0442\u0440\u044e, \u043f\u0440\u043e\u0448\u0443 \u043a\u0443\u0441\u043e\u0447\u0435\u043a"
            );
      }
   }

   @Override
   public void tick(BoryaEntity who) {
      if (this.ты != null && who.level() instanceof ServerLevel мир) {
         Gaze.глазами(who, this.ты);
         if (Поесть.тыЕшь(this.ты)) {
            this.неЕшьС = -1;
         } else if (this.неЕшьС < 0) {
            this.неЕшьС = who.tickCount;
         }

         boolean подКрышей = who.погода().вУкрытии() && мир.isRainingAt(this.ты.blockPosition().above());
         double до = who.distanceTo(this.ты);
         if (до > 3.0 && !подКрышей) {
            BlockPos где = this.ты.blockPosition();
            if (!this.идёт || who.tickCount - this.послалВ >= 10 && где.distSqr(this.куда) > 2.25) {
               who.sendTo(где);
               this.идёт = true;
               this.куда = где;
               this.послалВ = who.tickCount;
            }
         } else if (this.идёт && (до <= 2.5 || подКрышей)) {
            who.stop();
            this.идёт = false;
            this.куда = null;
         }
      }
   }

   @Override
   public boolean done(BoryaEntity who) {
      if (this.ты == null || !this.ты.isAlive() || this.ты.isSpectator() || this.ты.level() != who.level()) {
         return true;
      } else if (who.голод().кусочекДали() != null || who.голод().ждётОтвета()) {
         return true;
      } else {
         return !(who.distanceTo(this.ты) > 16.0) && Поесть.просилБыКусочек(who, Поесть.сытость(who))
            ? this.неЕшьС >= 0 && who.tickCount - this.неЕшьС > 30
            : true;
      }
   }

   @Override
   public void end(BoryaEntity who) {
      if (this.идёт) {
         who.stop();
         this.идёт = false;
      }

      Gaze.отпустить(who, this.ты);
      this.ты = null;
      this.куда = null;
   }
}
