package net.donila.friend.talk;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;
import net.donila.friend.nodes.Action;
import net.donila.friend.nodes.Run;
import net.donila.friend.nodes.Step;
import net.donila.friend.task.Gaze;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class TalkAction implements Action {
   static final double HEARING = 32.0;
   static final double FETCH_FROM = 16.0;
   static final int WALK_GIVE_UP = 200;
   static final int LOOK_EVERY = 5;
   static final double REAIM = 1.5;
   private final String name;
   private final String task;
   private final List<String> answers;
   private final boolean wait;
   private final int seconds;
   private final boolean looking;
   private final int held;
   private Talk.Line line;
   private Player to;
   private int said;
   private ItemEntity fetching;
   private Vec3 aimedAt = Vec3.ZERO;
   private int trip = -1;
   private int walked;
   private int nextLook;
   private final Set<ItemEntity> refused = new HashSet<>();
   private Object взгляд;

   public TalkAction(String name, String task, List<String> answers, boolean wait, int seconds, boolean looking, int held) {
      this.name = name;
      this.task = task;
      this.answers = List.copyOf(answers);
      this.wait = wait;
      this.seconds = seconds;
      this.looking = looking;
      this.held = held;
   }

   private int pause() {
      return this.held > 0 ? this.held : Settings.get().talkPause();
   }

   @Override
   public Step start(Run run) {
      BoryaEntity who = run.who();
      this.to = run.player() != null ? run.player() : who.level().getNearestPlayer(who, 32.0);
      this.said = who.tickCount;
      if (this.to instanceof ServerPlayer player) {
         this.line = Talk.begin(
            who,
            player,
            this.name,
            this.task,
            this.answers,
            this.wait,
            this.seconds,
            who.switched("\u0433\u043e\u0432\u043e\u0440\u0438\u0442\u044c \u0447\u0435\u0440\u0435\u0437 \u041b\u041b\u041c"),
            who.tasks().current()
         );
         this.watch(who);
         return this.line.answer() == null ? Step.RUNNING : this.step(run);
      } else {
         this.line = null;
         return Step.done(this.wait ? "\u043c\u043e\u043b\u0447\u0438\u0442" : "");
      }
   }

   @Override
   public Step tick(Run run) {
      return this.line == null ? Step.done(this.wait ? "\u043c\u043e\u043b\u0447\u0438\u0442" : "") : this.step(run);
   }

   private Step step(Run run) {
      BoryaEntity who = run.who();
      String answer = this.line.answer();
      if (answer == null) {
         this.fetch(who);
         return Step.RUNNING;
      } else if (!this.wait && who.tickCount - this.said < this.pause()) {
         this.watch(who);
         return Step.RUNNING;
      } else {
         this.halt(who);
         this.неГлядеть(who);
         if ("\u0434\u0430\u043b \u0432\u0435\u0449\u044c".equals(answer)) {
            run.gift(this.line.given(), this.line.giver());
         }

         return Step.done(answer);
      }
   }

   private void fetch(BoryaEntity who) {
      if (this.wait && this.line.wantsGift) {
         if (this.fetching != null && !alive(this.fetching)) {
            this.giveUp(who, "\u0432\u0435\u0449\u044c \u043f\u0440\u043e\u043f\u0430\u043b\u0430");
         }

         if (this.fetching == null) {
            if (who.tickCount < this.nextLook) {
               this.watch(who);
               return;
            }

            this.nextLook = who.tickCount + 5;
            this.fetching = this.thrown(who);
            if (this.fetching == null) {
               this.watch(who);
               return;
            }

            this.trip = -1;
            this.walked = 0;
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u00ab{}\u00bb \u2014 \u0437\u0430 \u0431\u0440\u043e\u0448\u0435\u043d\u043d\u044b\u043c: {}",
                  this.name,
                  this.fetching.getItem().getHoverName().getString()
               );
         }

         if (this.looking) {
            Gaze.глазами(who, this.fetching);
            this.взгляд = this.fetching;
         }

         Talk.hold(this.line);
         if (this.within(who, this.fetching)) {
            this.halt(who);
         } else if (!this.mine(who)) {
            if (this.trip >= 0) {
               this.giveUp(
                  who,
                  "\u043d\u043e\u0433\u0438 \u0432\u0441\u0442\u0430\u043b\u0438, \u0430 \u0434\u043e \u0432\u0435\u0449\u0438 \u043d\u0435 \u0434\u043e\u0431\u0440\u0430\u043b\u0438\u0441\u044c"
               );
            } else {
               this.aim(who);
            }
         } else if (++this.walked > 200) {
            this.giveUp(who, "\u0438\u0434\u0443 \u0441\u043b\u0438\u0448\u043a\u043e\u043c \u0434\u043e\u043b\u0433\u043e");
         } else {
            if (who.tickCount >= this.nextLook) {
               this.nextLook = who.tickCount + 5;
               if (this.fetching.position().distanceToSqr(this.aimedAt) > 2.25) {
                  this.aim(who);
               }
            }
         }
      } else {
         this.watch(who);
      }
   }

   private ItemEntity thrown(BoryaEntity who) {
      if (this.to == null) {
         return null;
      } else {
         ItemEntity best = null;
         double closest = 256.0;

         for (ItemEntity dropped : who.level().getEntitiesOfClass(ItemEntity.class, who.getBoundingBox().inflate(16.0, 8.0, 16.0))) {
            if (alive(dropped) && !this.refused.contains(dropped) && dropped.getOwner() == this.to) {
               double away = who.distanceToSqr(dropped);
               if (away < closest) {
                  closest = away;
                  best = dropped;
               }
            }
         }

         return best;
      }
   }

   private void aim(BoryaEntity who) {
      who.sendTo(this.fetching.blockPosition());
      this.aimedAt = this.fetching.position();
      this.trip = who.trip();
      this.walked = 0;
      this.nextLook = who.tickCount + 5;
   }

   private void giveUp(BoryaEntity who, String why) {
      if (this.fetching != null) {
         this.refused.add(this.fetching);
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u00ab{}\u00bb \u2014 \u0437\u0430 \u0431\u0440\u043e\u0448\u0435\u043d\u043d\u044b\u043c \u043d\u0435 \u043f\u043e\u0448\u0451\u043b: {}",
               this.name,
               why
            );
      }

      this.halt(who);
      this.fetching = null;
   }

   private void halt(BoryaEntity who) {
      if (this.mine(who)) {
         who.stop();
      }

      this.trip = -1;
   }

   private void watch(BoryaEntity who) {
      if (this.looking && this.to != null && this.to.isAlive()) {
         Gaze.глазами(who, this.to);
         this.взгляд = this.to;
      }
   }

   private void неГлядеть(BoryaEntity who) {
      Gaze.отпустить(who, this.взгляд);
      this.взгляд = null;
   }

   private boolean mine(BoryaEntity who) {
      return this.trip >= 0 && who.trip() == this.trip;
   }

   private boolean within(BoryaEntity who, ItemEntity what) {
      double reach = Settings.get().pickupReach();
      return who.getBoundingBox().inflate(reach, 0.5, reach).intersects(what.getBoundingBox());
   }

   private static boolean alive(ItemEntity what) {
      return what.isAlive() && !what.isRemoved();
   }

   @Override
   public void stop(Run run) {
      this.halt(run.who());
      this.неГлядеть(run.who());
      this.fetching = null;
      this.refused.clear();
      Talk.cancel(this.line);
      this.line = null;
   }

   @Override
   public String doing() {
      if (this.fetching != null) {
         return "\u0438\u0434\u0451\u0442 \u0437\u0430 \u0431\u0440\u043e\u0448\u0435\u043d\u043d\u044b\u043c";
      } else {
         return this.wait ? "\u0436\u0434\u0451\u0442 \u043e\u0442\u0432\u0435\u0442\u0430" : "\u0433\u043e\u0432\u043e\u0440\u0438\u0442";
      }
   }

   @Override
   public boolean gazes() {
      return this.looking;
   }
}
