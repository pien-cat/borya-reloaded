package net.donila.friend.nodes;

import net.donila.friend.port.Порт26;
import java.util.Set;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.place.Book;
import net.donila.friend.task.Gaze;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class ChestWords {
   static final String FULL = "\u043f\u043e\u043b\u043e\u043d";
   static final String UNREACHABLE = "\u043d\u0435 \u043f\u043e\u0434\u043e\u0439\u0442\u0438";
   static final double REACH = 3.5;
   static final int INNER = 1;
   static final int OUTER = 2;
   static final int DOWN = 3;
   static final int UP = 3;
   static final int GIVE_UP = 1200;
   static final int BEFORE = 12;
   static final int AFTER = 8;
   static final int SLOT_PAUSE = 6;

   private ChestWords() {
   }

   private static Vec3 centre(BlockPos chest) {
      return Vec3.atCenterOf(chest);
   }

   static BlockPos where(BoryaEntity who, ServerLevel level, BlockPos chest) {
      BlockPos best = null;
      double closest = Double.MAX_VALUE;

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            int flat = dx * dx + dz * dz;
            if (flat >= 1 && flat <= 4) {
               for (int dy = -3; dy <= 3; dy++) {
                  BlockPos spot = chest.offset(dx, dy, dz);
                  if (Terrain.standable(level, spot, who.getBbHeight())) {
                     Vec3 eyes = new Vec3(spot.getX() + 0.5, spot.getY() + who.getEyeHeight(), spot.getZ() + 0.5);
                     if (Box.visible(level, eyes, chest)) {
                        double away = spot.distSqr(who.blockPosition());
                        if (away < closest) {
                           closest = away;
                           best = spot;
                        }
                     }
                  }
               }
            }
         }
      }

      return best;
   }

   static final class Near implements Question {
      private final double within;

      Near(double within) {
         this.within = within;
      }

      @Override
      public String ask(Run run) {
         if (run.chest != null) {
            return "\u0434\u0430";
         } else {
            ServerLevel level = run.level;
            Book book = Book.of(level);
            long now = level.getGameTime();
            run.chest = book.nearestOwn(
               run.who.blockPosition(),
               this.within,
               where -> !book.found(where, "\u043f\u043e\u043b\u043e\u043d", now)
                  && !book.found(where, "\u043d\u0435 \u043f\u043e\u0434\u043e\u0439\u0442\u0438", now)
                  && Box.at(level, where) != null
            );
            return run.chest != null ? "\u0434\u0430" : "\u043d\u0435\u0442";
         }
      }
   }

   static final class Put implements Action {
      private final Predicate<ItemStack> rule;
      private ChestWords.Put.Phase phase = ChestWords.Put.Phase.OPEN;
      private BlockPos chest;
      private int waited;
      private boolean lifted;
      private boolean over;

      Put(Predicate<ItemStack> rule) {
         this.rule = rule;
      }

      @Override
      public Step start(Run run) {
         this.chest = run.chest;
         this.waited = 0;
         this.over = false;
         this.phase = ChestWords.Put.Phase.OPEN;
         if (this.chest == null) {
            return Step.DONE;
         } else {
            Box.open(run.level, this.chest);
            this.lifted = true;
            return Step.RUNNING;
         }
      }

      @Override
      public Step tick(Run run) {
         if (this.over) {
            this.over = false;
            return Step.DONE;
         } else {
            BoryaEntity who = run.who;
            ServerLevel level = run.level;
            switch (this.phase) {
               case OPEN:
                  Gaze.глазами(who, ChestWords.centre(this.chest));
                  if (++this.waited >= 12) {
                     this.phase = ChestWords.Put.Phase.PUT;
                  }
                  break;
               case PUT:
                  Gaze.глазами(who, ChestWords.centre(this.chest));
                  Container box = Box.at(level, this.chest);
                  if (box == null) {
                     this.shut(level);
                     this.finish(run);
                  } else if (++this.waited >= 6) {
                     this.waited = 0;
                     int put = Box.moveOne(who.bag(), box, this.rule);
                     if (put > 0) {
                        Порт26.swing(who, InteractionHand.MAIN_HAND);
                        McFriend.LOGGER
                           .info(
                              "\u0411\u043e\u0440\u044f: \u0443\u0431\u0440\u0430\u043b {} \u0432 \u0441\u0443\u043d\u0434\u0443\u043a {}",
                              put,
                              this.chest.toShortString()
                           );
                        if (Box.has(who.bag(), this.rule)) {
                           break;
                        }
                     } else {
                        McFriend.LOGGER
                           .info("\u0411\u043e\u0440\u044f: \u0441\u0443\u043d\u0434\u0443\u043a {} \u043f\u043e\u043b\u043e\u043d", this.chest.toShortString());
                        Book.of(level).looked(this.chest, Set.of("\u043f\u043e\u043b\u043e\u043d"), level.getGameTime());
                     }

                     this.waited = 0;
                     this.phase = ChestWords.Put.Phase.CLOSE;
                  }
                  break;
               case CLOSE:
                  Gaze.глазами(who, ChestWords.centre(this.chest));
                  if (++this.waited >= 8) {
                     this.shut(level);
                     this.finish(run);
                  }
            }

            return Step.RUNNING;
         }
      }

      @Override
      public void stop(Run run) {
         if (run.level != null) {
            this.shut(run.level);
         }

         if (this.chest != null) {
            Gaze.отпустить(run.who, ChestWords.centre(this.chest));
         }
      }

      @Override
      public String doing() {
         return this.phase.said;
      }

      @Override
      public boolean gazes() {
         return true;
      }

      private void finish(Run run) {
         if (this.chest != null) {
            Gaze.отпустить(run.who, ChestWords.centre(this.chest));
         }

         run.chest = null;
         this.over = true;
      }

      private void shut(ServerLevel level) {
         if (this.lifted && this.chest != null) {
            Box.close(level, this.chest);
            this.lifted = false;
         }
      }

      private static enum Phase {
         OPEN("\u043e\u0442\u043a\u0440\u044b\u0432\u0430\u0435\u0442"),
         PUT("\u0441\u043a\u043b\u0430\u0434\u044b\u0432\u0430\u0435\u0442"),
         CLOSE("\u0437\u0430\u043a\u0440\u044b\u0432\u0430\u0435\u0442");

         final String said;

         private Phase(String said) {
            this.said = said;
         }
      }
   }

   static final class Walk implements Action {
      private int trip = -1;
      private int walked;
      private boolean failed;
      private Vec3 взгляд;

      @Override
      public Step start(Run run) {
         this.trip = -1;
         this.walked = 0;
         this.failed = false;
         return this.go(run);
      }

      @Override
      public Step tick(Run run) {
         return this.go(run);
      }

      @Override
      public void stop(Run run) {
         if (this.mine(run.who)) {
            run.who.stop();
         }

         Gaze.отпустить(run.who, this.взгляд);
      }

      @Override
      public String doing() {
         return "\u0438\u0434\u0451\u0442 \u043a \u0441\u0443\u043d\u0434\u0443\u043a\u0443";
      }

      @Override
      public boolean gazes() {
         return true;
      }

      private boolean mine(BoryaEntity who) {
         return this.trip >= 0 && who.trip() == this.trip;
      }

      private Step go(Run run) {
         if (this.failed) {
            this.failed = false;
            Gaze.отпустить(run.who, this.взгляд);
            return Step.done("\u043d\u0435 \u0434\u043e\u0448\u0451\u043b");
         } else {
            BlockPos chest = run.chest;
            BoryaEntity who = run.who;
            ServerLevel level = run.level;
            if (chest == null) {
               Gaze.отпустить(who, this.взгляд);
               return Step.done("\u043d\u0435 \u0434\u043e\u0448\u0451\u043b");
            } else {
               Gaze.глазами(who, ChestWords.centre(chest));
               this.взгляд = who.eyes().точка();
               boolean close = who.distanceToSqr(ChestWords.centre(chest)) <= 12.25;
               if (close && Box.visible(level, who.getEyePosition(), chest)) {
                  if (this.mine(who)) {
                     who.stop();
                  }

                  return Step.done("\u0434\u043e\u0448\u0451\u043b");
               } else if (this.mine(who)) {
                  if (++this.walked <= 1200) {
                     return Step.RUNNING;
                  } else {
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0434\u043e \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u0432 {} \u043d\u0435 \u0434\u043e\u0439\u0442\u0438",
                           chest.toShortString()
                        );
                     this.skip(run, chest);
                     return Step.RUNNING;
                  }
               } else {
                  BlockPos spot = ChestWords.where(who, level, chest);
                  if (spot == null) {
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u043a \u0441\u0443\u043d\u0434\u0443\u043a\u0443 \u0432 {} \u043d\u0435 \u043f\u043e\u0434\u043e\u0439\u0442\u0438 \u0442\u0430\u043a, \u0447\u0442\u043e\u0431\u044b \u0434\u043e\u0441\u0442\u0430\u0442\u044c",
                           chest.toShortString()
                        );
                     this.skip(run, chest);
                     return Step.RUNNING;
                  } else {
                     who.sendTo(spot);
                     this.trip = who.trip();
                     this.walked = 0;
                     return Step.RUNNING;
                  }
               }
            }
         }
      }

      private void skip(Run run, BlockPos chest) {
         Book.of(run.level).looked(chest, Set.of("\u043d\u0435 \u043f\u043e\u0434\u043e\u0439\u0442\u0438"), run.level.getGameTime());
         run.chest = null;
         this.failed = true;
      }
   }
}
