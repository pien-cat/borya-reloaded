package net.donila.friend.nodes;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.diary.Diary;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.meter.Meter;
import net.donila.friend.mind.Settings;
import net.donila.friend.talk.TalkAction;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Spots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class Words {
   static final String ДА = "\u0434\u0430";
   static final String НЕТ = "\u043d\u0435\u0442";
   static final int COSTLY_EVERY = 20;
   private static final Set<String> METERS = Set.of(
      "\u0441\u044b\u0442\u043e\u0441\u0442\u044c",
      "\u043e\u0442\u043d\u043e\u0448\u0435\u043d\u0438\u044f",
      "\u0436\u0435\u043b\u0430\u043d\u0438\u0435 \u0432\u043d\u0438\u043c\u0430\u043d\u0438\u044f"
   );
   static final double FAR = 64.0;
   static final int ГЛЯНУТЬ_ОТДАВАЯ = 30;
   private static final Set<String> EVENTS = Set.of("\u0438\u0433\u0440\u043e\u043a \u0434\u0430\u043b");
   private static final int FULL = 20;

   private Words() {
   }

   private static String yes(boolean answer) {
      return answer ? "\u0434\u0430" : "\u043d\u0435\u0442";
   }

   public static Question costly(Question question) {
      return new Question() {
         private int askedAt = Integer.MIN_VALUE;
         private String answer;
         private Player player;

         @Override
         public String ask(Run run) {
            int now = run.who.tickCount;
            if (this.answer != null && now >= this.askedAt && now - this.askedAt < 20) {
               run.player = this.player;
               return this.answer;
            } else {
               this.answer = question.ask(run);
               this.askedAt = now;
               this.player = run.player;
               return this.answer;
            }
         }
      };
   }

   private static String meter(String name) {
      if (!METERS.contains(name)) {
         throw new IllegalArgumentException(
            "\u043f\u043e\u043a\u0430\u0437\u0430\u0442\u0435\u043b\u044f \u00ab" + name + "\u00bb \u0443 \u0411\u043e\u0440\u0438 \u043d\u0435\u0442"
         );
      } else {
         return name;
      }
   }

   public static Question meterBelow(String meter, double number) {
      String name = meter(meter);
      return run -> yes(run.who.meters().value(name) < number);
   }

   public static Question meterAbove(String meter, double number) {
      String name = meter(meter);
      return run -> yes(run.who.meters().value(name) > number);
   }

   public static Question belt(String meter, double[] edges, String... answers) {
      String name = meter(meter);
      if (answers.length != edges.length + 1) {
         throw new IllegalArgumentException(
            "\u0443 \u00ab"
               + name
               + "\u00bb \u043f\u043e\u044f\u0441\u043e\u0432 "
               + (edges.length + 1)
               + ", \u0430 \u043e\u0442\u0432\u0435\u0442\u043e\u0432 "
               + answers.length
         );
      } else {
         return run -> {
            Meter m = run.who.meters().get(name);
            if (!Arrays.equals(m.edges(), edges)) {
               throw new IllegalStateException(
                  "\u0433\u0440\u0430\u043d\u0438\u0446\u044b \u043f\u043e\u044f\u0441\u043e\u0432 \u00ab"
                     + name
                     + "\u00bb \u0443 \u043f\u043e\u043a\u0430\u0437\u0430\u0442\u0435\u043b\u044f "
                     + Arrays.toString(m.edges())
                     + ", \u0430 \u0443 \u044d\u0442\u043e\u0439 \u043d\u043e\u0434\u044b "
                     + Arrays.toString(edges)
                     + " \u2014 \u0441\u043e\u0431\u0440\u0430\u043d\u043d\u043e\u0435 \u0438\u0437 \u043d\u043e\u0434 \u043f\u0440\u043e\u0442\u0443\u0445\u043b\u043e, \u043f\u0435\u0440\u0435\u0441\u043e\u0431\u0435\u0440\u0438 \u043c\u043e\u0434"
               );
            } else {
               return answers[m.level()];
            }
         };
      }
   }

   public static Question sumBelow(String first, String second, double number) {
      String a = meter(first);
      String b = meter(second);
      return run -> yes(run.who.meters().value(a) + run.who.meters().value(b) < number);
   }

   public static Action changeMeter(String meter, double delta) {
      String name = meter(meter);
      return instant(run -> run.who.meters().get(name).add(delta));
   }

   public static Question bagHas(String rule) {
      Predicate<ItemStack> fits = Rules.of(rule);
      return run -> yes(Box.has(run.who.bag(), fits));
   }

   public static Question giftMatches(String rule) {
      Predicate<ItemStack> fits = Rules.of(rule);
      return run -> yes(!run.gift().isEmpty() && fits.test(run.gift()));
   }

   public static Question chance(double share) {
      return run -> yes(run.who.getRandom().nextDouble() < share);
   }

   public static Question switchOn(String name) {
      if (!"\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439".equals(name)
         && !"\u0431\u0440\u0430\u0442\u044c \u0438\u0437 \u043c\u043e\u0438\u0445 \u0441\u0443\u043d\u0434\u0443\u043a\u043e\u0432".equals(name)) {
         throw new IllegalArgumentException(
            "\u0433\u0430\u043b\u043e\u0447\u043a\u0438 \u00ab" + name + "\u00bb \u0443 \u0411\u043e\u0440\u0438 \u043d\u0435\u0442"
         );
      } else {
         return run -> yes(run.who.switched(name));
      }
   }

   public static Question playerNear(double blocks) {
      return run -> {
         run.player = nearest(run.who, blocks);
         return yes(run.player != null);
      };
   }

   static Player nearest(BoryaEntity who, double within) {
      return who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), within, entity -> EntitySelector.NO_SPECTATORS.test(entity) && entity.isAlive());
   }

   public static Action lookAt(String what, double seconds, double until) {
      final int from = (int)Math.round(Math.max(0.0, seconds) * 20.0);
      final int to = (int)Math.round(Math.max(0.0, until) * 20.0);
      return new Action() {
         private int left;

         @Override
         public Step start(Run run) {
            this.цель(run);
            this.left = to > from ? from + run.who.getRandom().nextInt(to - from + 1) : from;
            return this.left <= 0 ? Step.DONE : Step.RUNNING;
         }

         @Override
         public Step tick(Run run) {
            if (--this.left > 0) {
               return Step.RUNNING;
            } else {
               run.who.eyes().отпустить();
               run.lookAt = null;
               return Step.DONE;
            }
         }

         @Override
         public void stop(Run run) {
            if (this.left > 0) {
               run.who.eyes().отпустить();
               run.lookAt = null;
            }
         }

         @Override
         public boolean gazes() {
            return true;
         }

         @Override
         public String doing() {
            return "\u0441\u043c\u043e\u0442\u0440\u0438\u0442";
         }

         private void цель(Run run) {
            if ("\u0432\u043f\u0435\u0440\u0451\u0434 \u0441\u0435\u0431\u044f".equals(what)) {
               run.who.eyes().отпустить();
               run.lookAt = null;
            } else if (!"\u0438\u0433\u0440\u043e\u043a\u0430".equals(what)) {
               throw new IllegalArgumentException(
                  "\u0441\u043c\u043e\u0442\u0440\u0435\u0442\u044c \u043d\u0430 \u00ab"
                     + what
                     + "\u00bb \u043c\u043e\u0434 \u043f\u043e\u043a\u0430 \u043d\u0435 \u0443\u043c\u0435\u0435\u0442"
               );
            } else {
               if (run.player == null) {
                  run.player = Words.nearest(run.who, 64.0);
               }

               if (run.player != null) {
                  run.who.eyes().смотреть(run.player);
               }

               run.lookAt = run.player;
            }
         }
      };
   }

   public static Action goTo(String where) {
      return (Action)(switch (where) {
         case "\u0441\u0443\u043d\u0434\u0443\u043a" -> new ChestWords.Walk();
         case "\u0438\u0433\u0440\u043e\u043a" -> new Words.PlayerWalk(4.0);
         default -> throw new IllegalArgumentException(
            "\u0438\u0434\u0442\u0438 \u043a \u00ab" + where + "\u00bb \u043c\u043e\u0434 \u043f\u043e\u043a\u0430 \u043d\u0435 \u0443\u043c\u0435\u0435\u0442"
         );
      });
   }

   public static Action comeTo(double blocks) {
      return new Words.PlayerWalk(blocks);
   }

   public static Question chestNear(String whose, double blocks) {
      if (!"\u0438\u0433\u0440\u043e\u043a\u0430".equals(whose)) {
         throw new IllegalArgumentException(
            "\u0441\u0443\u043d\u0434\u0443\u043a\u0438 \u00ab"
               + whose
               + "\u00bb \u043a\u043d\u0438\u0436\u043a\u0430 \u043c\u0435\u0441\u0442 \u043f\u043e\u043a\u0430 \u043d\u0435 \u0440\u0430\u0437\u043b\u0438\u0447\u0430\u0435\u0442"
         );
      } else {
         return new ChestWords.Near(blocks);
      }
   }

   public static Action putIntoChest(String rule) {
      return new ChestWords.Put(Rules.of(rule));
   }

   public static Action waitFor(double seconds, double until) {
      final int from = (int)Math.round(Math.max(0.0, seconds) * 20.0);
      final int to = (int)Math.round(Math.max(0.0, until) * 20.0);
      return new Action() {
         private int waited;
         private int ticks;

         @Override
         public Step start(Run run) {
            this.waited = 0;
            this.ticks = to > from ? from + run.who.getRandom().nextInt(to - from + 1) : from;
            return this.ticks <= 0 ? Step.DONE : Step.RUNNING;
         }

         @Override
         public Step tick(Run run) {
            return ++this.waited >= this.ticks ? Step.DONE : Step.RUNNING;
         }

         @Override
         public String doing() {
            return "\u0436\u0434\u0451\u0442";
         }
      };
   }

   public static Question happened(String what, String rule, double minutes) {
      event(what);
      if (minutes < 0.0) {
         throw new IllegalArgumentException(
            "\u00ab"
               + what
               + "\u00bb \u0437\u0430 "
               + minutes
               + " \u043c\u0438\u043d\u0443\u0442 \u2014 \u043d\u0430\u0437\u0430\u0434 \u0436\u0443\u0440\u043d\u0430\u043b \u043d\u0435 \u0441\u043c\u043e\u0442\u0440\u0438\u0442"
         );
      } else {
         long within = Math.round(minutes * 60.0 * 20.0);
         if (within > Diary.life(what)) {
            throw new IllegalArgumentException(
               "\u043d\u043e\u0434\u0430 \u0441\u043f\u0440\u0430\u0448\u0438\u0432\u0430\u0435\u0442 \u043f\u0440\u043e \u00ab"
                  + what
                  + "\u00bb \u0437\u0430 "
                  + minutes
                  + " \u043c\u0438\u043d\u0443\u0442, \u0430 \u0436\u0443\u0440\u043d\u0430\u043b \u043f\u043e\u043c\u043d\u0438\u0442 \u0435\u0433\u043e "
                  + Diary.life(what) / 1200.0
                  + ". \u041e\u0442\u0432\u0435\u0442 \u0431\u044b\u043b \u0431\u044b \u0432\u0440\u0430\u043d\u044c\u0451\u043c \u2014 \u0443\u043a\u043e\u0440\u043e\u0442\u0438 \u0432\u043e\u043f\u0440\u043e\u0441 \u0438\u043b\u0438 \u0443\u0434\u043b\u0438\u043d\u0438 \u043f\u0430\u043c\u044f\u0442\u044c \u0441\u043e\u0431\u044b\u0442\u0438\u044f"
            );
         } else {
            Predicate<Diary.Entry> fits = anything(rule) ? entry -> true : byRule(Rules.of(rule));
            return run -> yes(run.who.diary().happened(run.who.level().getGameTime(), what, within, fits));
         }
      }
   }

   private static String event(String name) {
      if (!EVENTS.contains(name)) {
         throw new IllegalArgumentException(
            "\u0441\u043e\u0431\u044b\u0442\u0438\u044f \u00ab"
               + name
               + "\u00bb \u043c\u043e\u0434 \u043d\u0435 \u0437\u0430\u043f\u0438\u0441\u044b\u0432\u0430\u0435\u0442. \u0415\u0441\u0442\u044c: "
               + String.join(", ", EVENTS)
         );
      } else {
         return name;
      }
   }

   private static boolean anything(String rule) {
      return rule == null || rule.isBlank() || "\u0447\u0442\u043e-\u043d\u0438\u0431\u0443\u0434\u044c".equals(rule);
   }

   private static Predicate<Diary.Entry> byRule(Predicate<ItemStack> fits) {
      return entry -> {
         ItemStack thing = thing(entry.thing());
         return !thing.isEmpty() && fits.test(thing);
      };
   }

   static ItemStack thing(String name) {
      if (name != null && !name.isEmpty()) {
         Identifier id = Identifier.tryParse(name);
         if (id == null) {
            return ItemStack.EMPTY;
         } else {
            Item item = BuiltInRegistries.ITEM.getValue(id);
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
         }
      } else {
         return ItemStack.EMPTY;
      }
   }

   public static Action talk(String name, String task, String wait, double seconds, String eye, double look, String... answers) {
      boolean waiting = switch (wait) {
         case "\u0434\u0430" -> true;
         case "\u043d\u0435\u0442" -> false;
         default -> throw new IllegalArgumentException(
            "\u0436\u0434\u0430\u0442\u044c \u043e\u0442\u0432\u0435\u0442\u0430 \u2014 \u00ab\u0434\u0430\u00bb \u0438\u043b\u0438 \u00ab\u043d\u0435\u0442\u00bb, \u0430 \u043d\u0435 \u00ab"
               + wait
               + "\u00bb"
         );
      };
      String var13 = eye == null ? "" : eye.trim();

      boolean looking = switch (var13) {
         case "\u0434\u0430", "" -> true;
         case "\u043d\u0435\u0442" -> false;
         default -> throw new IllegalArgumentException(
            "\u0437\u0440\u0438\u0442\u0435\u043b\u044c\u043d\u044b\u0439 \u043a\u043e\u043d\u0442\u0430\u043a\u0442 \u2014 \u00ab\u0434\u0430\u00bb \u0438\u043b\u0438 \u00ab\u043d\u0435\u0442\u00bb, \u0430 \u043d\u0435 \u00ab"
               + eye
               + "\u00bb"
         );
      };
      if (name.isBlank()) {
         throw new IllegalArgumentException(
            "\u0443 \u0440\u0430\u0437\u0433\u043e\u0432\u043e\u0440\u0430 \u043d\u0435\u0442 \u0438\u043c\u0435\u043d\u0438 \u2014 \u043d\u0435 \u043f\u043e\u043d\u044f\u0442\u044c, \u043a\u0443\u0434\u0430 \u043f\u0438\u0441\u0430\u0442\u044c \u043f\u0440\u043e\u043c\u0442"
         );
      } else {
         int held = look > 0.0 ? (int)Math.round(look * 20.0) : 0;
         return new TalkAction(name.trim(), task, List.of(answers), waiting, (int)Math.round(seconds), looking, held);
      }
   }

   public static Question flagSet(String name) {
      return run -> yes(run.who.notes().flag(name));
   }

   public static Action setFlag(String name) {
      return instant(run -> run.who.notes().flag(name, true));
   }

   public static Action clearFlag(String name) {
      return instant(run -> run.who.notes().flag(name, false));
   }

   public static Question markSet(String name) {
      return run -> yes(run.who.notes().mark(name, run.who.level().getGameTime()));
   }

   public static Action setMark(String name, double seconds) {
      return instant(run -> run.who.notes().mark(name, seconds, run.who.level().getGameTime()));
   }

   public static Question counterReached(String name, double number) {
      return run -> yes(run.who.notes().count(name) >= number);
   }

   public static Action countUp(String name) {
      return instant(run -> run.who.notes().bump(name));
   }

   public static Action resetCounters() {
      return instant(run -> run.who.notes().resetAll());
   }

   public static Question foodThatFits() {
      return run -> {
         Meter satiety = run.who.meters().get("\u0441\u044b\u0442\u043e\u0441\u0442\u044c");
         return satiety == null ? "\u043d\u0435\u0442" : yes(!Food.best(run.who.bag(), satiety.max() - satiety.value()).isEmpty());
      };
   }

   public static Action eat(String how) {
      boolean modest = switch (how) {
         case "\u0441\u043a\u0440\u043e\u043c\u043d\u043e\u0435" -> true;
         case "\u0441\u044b\u0442\u043d\u043e\u0435" -> false;
         default -> throw new IllegalArgumentException(
            "\u0435\u0441\u0442\u044c \u043c\u043e\u0436\u043d\u043e \u00ab\u0441\u043a\u0440\u043e\u043c\u043d\u043e\u0435\u00bb \u0438\u043b\u0438 \u00ab\u0441\u044b\u0442\u043d\u043e\u0435\u00bb, \u0430 \u043d\u0435 \u00ab"
               + how
               + "\u00bb"
         );
      };
      return eating(run -> {
         Meter satiety = run.who.meters().get("\u0441\u044b\u0442\u043e\u0441\u0442\u044c");
         double room = satiety == null ? 10.0 : satiety.max() - satiety.value();
         ItemStack food = modest ? Food.modest(run.who.bag(), room) : Food.best(run.who.bag(), room);
         return food.isEmpty() ? Food.smallest(run.who.bag()) : food;
      });
   }

   public static Action eatGift() {
      return eating(
         run -> {
            ItemStack same = alike(run.who.bag(), run.gift());
            if (same.isEmpty()) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u00ab\u0441\u044a\u0435\u0441\u0442\u044c \u0442\u0443 \u0432\u0435\u0449\u044c\u00bb \u2014 {}",
                     run.gift().isEmpty()
                        ? "\u0430 \u0432\u0435\u0449\u0438 \u0438 \u043d\u0435 \u0434\u0430\u0432\u0430\u043b\u0438; \u0438\u0434\u0443 \u0434\u0430\u043b\u044c\u0448\u0435"
                        : "\u00ab"
                           + run.gift().getHoverName().getString()
                           + "\u00bb \u0432 \u043c\u0435\u0448\u043a\u0435 \u043d\u0435\u0442; \u0438\u0434\u0443 \u0434\u0430\u043b\u044c\u0448\u0435"
                  );
            }

            return same;
         }
      );
   }

   public static Action giveBack() {
      return instant(
         run -> {
            ItemStack gift = run.gift();
            if (gift.isEmpty()) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u00ab\u0432\u0435\u0440\u043d\u0443\u0442\u044c \u0442\u0443 \u0432\u0435\u0449\u044c\u00bb \u2014 \u0430 \u0432\u0435\u0449\u0438 \u0438 \u043d\u0435 \u0434\u0430\u0432\u0430\u043b\u0438; \u0438\u0434\u0443 \u0434\u0430\u043b\u044c\u0448\u0435"
                  );
            } else {
               ItemStack back = Toss.take(run.who.bag(), gift, gift.getCount());
               if (back.isEmpty()) {
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u00ab\u0432\u0435\u0440\u043d\u0443\u0442\u044c \u0442\u0443 \u0432\u0435\u0449\u044c\u00bb \u2014 {} \u0432 \u043c\u0435\u0448\u043a\u0435 \u043d\u0435\u0442; \u0438\u0434\u0443 \u0434\u0430\u043b\u044c\u0448\u0435",
                        gift.getHoverName().getString()
                     );
               } else {
                  Player to = run.giver() != null ? run.giver() : run.player;
                  if (to != null) {
                     run.who.eyes().оглянуться(to.getEyePosition(), 30);
                  }

                  Toss.toss(run.who, back, to == null ? null : to.position().add(0.0, 0.5, 0.0));
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0432\u0435\u0440\u043d\u0443\u043b {} {}",
                        Toss.name(back),
                        to == null
                           ? "\u043f\u0440\u043e\u0441\u0442\u043e \u043d\u0430\u0437\u0435\u043c\u044c"
                           : "\u0447\u0435\u043b\u043e\u0432\u0435\u043a\u0443 " + to.getName().getString()
                     );
               }
            }
         }
      );
   }

   public static Action giveTo(String rule, String how, int count, String which) {
      Predicate<ItemStack> fits = Rules.of(rule);
      String mode = how == null ? "" : how.trim();
      if (!"\u0447\u0438\u0441\u043b\u043e".equals(mode)
         && !"\u0441\u043a\u043e\u043b\u044c\u043a\u043e \u043d\u0435 \u0445\u0432\u0430\u0442\u0430\u0435\u0442".equals(mode)
         && !"\u043f\u043e\u043b\u043e\u0432\u0438\u043d\u0443 \u0441\u0432\u043e\u0435\u0433\u043e".equals(mode)) {
         throw new IllegalArgumentException(
            "\u043e\u0442\u0434\u0430\u0432\u0430\u0442\u044c \u043c\u043e\u0436\u043d\u043e \u00ab\u0447\u0438\u0441\u043b\u043e\u00bb, \u00ab\u0441\u043a\u043e\u043b\u044c\u043a\u043e \u043d\u0435 \u0445\u0432\u0430\u0442\u0430\u0435\u0442\u00bb \u0438\u043b\u0438 \u00ab\u043f\u043e\u043b\u043e\u0432\u0438\u043d\u0443 \u0441\u0432\u043e\u0435\u0433\u043e\u00bb, \u0430 \u043d\u0435 \u00ab"
               + how
               + "\u00bb"
         );
      } else {
         String var7 = which == null ? "" : which.trim();

         boolean modest = switch (var7) {
            case "\u0441\u043a\u0440\u043e\u043c\u043d\u043e\u0435", "" -> true;
            case "\u0441\u044b\u0442\u043d\u043e\u0435" -> false;
            default -> throw new IllegalArgumentException(
               "\u043e\u0442\u0434\u0430\u0432\u0430\u0442\u044c \u043c\u043e\u0436\u043d\u043e \u00ab\u0441\u043a\u0440\u043e\u043c\u043d\u043e\u0435\u00bb \u0438\u043b\u0438 \u00ab\u0441\u044b\u0442\u043d\u043e\u0435\u00bb, \u0430 \u043d\u0435 \u00ab"
                  + which
                  + "\u00bb"
            );
         };
         return instant(
            run -> {
               Player to = run.player != null ? run.player : nearest(run.who, 64.0);
               if (to == null) {
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u00ab\u043e\u0442\u0434\u0430\u0442\u044c \u0438\u0433\u0440\u043e\u043a\u0443\u00bb \u2014 \u0430 \u0438\u0433\u0440\u043e\u043a\u0430 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442; \u0438\u0434\u0443 \u0434\u0430\u043b\u044c\u0448\u0435"
                     );
               } else {
                  run.player = to;
                  Container bag = run.who.bag();
                  ItemStack pick = pickOut(bag, fits, modest);
                  if (pick.isEmpty()) {
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u00ab\u043e\u0442\u0434\u0430\u0442\u044c \u0438\u0433\u0440\u043e\u043a\u0443\u00bb \u2014 {} \u0432 \u043c\u0435\u0448\u043a\u0435 \u043d\u0435\u0442; \u0438\u0434\u0443 \u0434\u0430\u043b\u044c\u0448\u0435",
                           rule
                        );
                  } else {
                     int want = switch (mode) {
                        case "\u0441\u043a\u043e\u043b\u044c\u043a\u043e \u043d\u0435 \u0445\u0432\u0430\u0442\u0430\u0435\u0442" -> toFill(to, pick);
                        case "\u043f\u043e\u043b\u043e\u0432\u0438\u043d\u0443 \u0441\u0432\u043e\u0435\u0433\u043e" -> Math.max(1, sameCount(bag, pick) / 2);
                        default -> count;
                     };
                     ItemStack out = Toss.take(bag, pick, want);
                     if (out.isEmpty()) {
                        McFriend.LOGGER
                           .info(
                              "\u0411\u043e\u0440\u044f: \u00ab\u043e\u0442\u0434\u0430\u0442\u044c \u0438\u0433\u0440\u043e\u043a\u0443\u00bb \u2014 \u043f\u0440\u043e\u0441\u0438\u043b \u0441\u0435\u0431\u044f \u043e\u0442\u0434\u0430\u0442\u044c {} \u0448\u0442., \u0430 \u043e\u0442\u0434\u0430\u0432\u0430\u0442\u044c \u043d\u0435\u0447\u0435\u0433\u043e; \u0438\u0434\u0443 \u0434\u0430\u043b\u044c\u0448\u0435",
                              want
                           );
                     } else {
                        run.who.eyes().оглянуться(to.getEyePosition(), 30);
                        Toss.toss(run.who, out, to.position().add(0.0, 0.5, 0.0));
                        McFriend.LOGGER
                           .info(
                              "\u0411\u043e\u0440\u044f: \u043e\u0442\u0434\u0430\u043b {} \u0447\u0435\u043b\u043e\u0432\u0435\u043a\u0443 {}",
                              Toss.name(out),
                              to.getName().getString()
                           );
                     }
                  }
               }
            }
         );
      }
   }

   private static ItemStack pickOut(Container bag, Predicate<ItemStack> fits, boolean modest) {
      ItemStack best = ItemStack.EMPTY;
      double mark = 0.0;
      if (bag == null) {
         return best;
      } else {
         for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            ItemStack there = bag.getItem(slot);
            if (!there.isEmpty() && fits.test(there)) {
               double gives = Food.restores(there);
               if (best.isEmpty() || (modest ? gives < mark : gives > mark)) {
                  best = there;
                  mark = gives;
               }
            }
         }

         return best;
      }
   }

   private static int sameCount(Container bag, ItemStack like) {
      int found = 0;

      for (int slot = 0; slot < bag.getContainerSize(); slot++) {
         ItemStack there = bag.getItem(slot);
         if (!there.isEmpty() && ItemStack.isSameItemSameComponents(there, like)) {
            found += there.getCount();
         }
      }

      return found;
   }

   private static int toFill(Player to, ItemStack food) {
      double gives = Food.restores(food) * 2.0;
      if (gives <= 0.0) {
         return 1;
      } else {
         int missing = Math.max(0, 20 - to.getFoodData().getFoodLevel());
         return Math.max(1, (int)Math.ceil(missing / gives));
      }
   }

   private static ItemStack alike(Container bag, ItemStack want) {
      if (bag != null && want != null && !want.isEmpty()) {
         for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            ItemStack stack = bag.getItem(slot);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, want)) {
               return stack;
            }
         }

         return ItemStack.EMPTY;
      } else {
         return ItemStack.EMPTY;
      }
   }

   private static Action eating(Function<Run, ItemStack> choose) {
      return new Action() {
         private ItemStack food = ItemStack.EMPTY;
         private boolean dressed;
         private ItemStack costume = ItemStack.EMPTY;
         private int pause;
         private int waited;
         private int chewed;
         private int chewing;

         @Override
         public Step start(Run run) {
            this.food = choose.apply(run);
            if (this.food.isEmpty()) {
               return Step.DONE;
            } else {
               ItemStack held = run.who.getMainHandItem();
               if (held.isEmpty() || run.who.stow(held).isEmpty()) {
                  this.costume = this.food.copyWithCount(1);
                  run.who.setItemInHand(InteractionHand.MAIN_HAND, this.costume);
                  run.who.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
                  this.dressed = true;
               }

               this.pause = Settings.get().eatPause();
               this.waited = 0;
               this.chewed = 0;
               this.chewing = Math.max(1, Food.chewTicks(this.food) - 1);
               return Step.RUNNING;
            }
         }

         @Override
         public Step tick(Run run) {
            if (this.food.isEmpty()) {
               this.undress(run);
               return Step.DONE;
            } else if (this.waited < this.pause) {
               this.waited++;
               if (this.waited == this.pause && this.dressed) {
                  run.who.startUsingItem(InteractionHand.MAIN_HAND);
               }

               return Step.RUNNING;
            } else if (++this.chewed < this.chewing) {
               return Step.RUNNING;
            } else if (this.dressed && !run.who.isUsingItem()) {
               this.undress(run);
               return Step.DONE;
            } else {
               if (this.dressed) {
                  run.who.stopUsingItem();
               }

               String name = this.food.getHoverName().getString();
               double gives = Food.eat(run.who.bag(), this.food);
               Meter satiety = run.who.meters().get("\u0441\u044b\u0442\u043e\u0441\u0442\u044c");
               if (satiety != null) {
                  satiety.add(gives);
               }

               run.who.усталость().поел(run.who);
               run.who.level().playSound(null, run.who.getX(), run.who.getY(), run.who.getZ(), SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.4F, 1.0F);
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u044a\u0435\u043b {} \u2014 \u0441\u044b\u0442\u043e\u0441\u0442\u0438 \u043f\u0440\u0438\u0431\u044b\u043b\u043e {}",
                     name,
                     String.format("%.1f", gives)
                  );
               this.undress(run);
               return Step.DONE;
            }
         }

         @Override
         public void stop(Run run) {
            run.who.stopUsingItem();
            this.undress(run);
         }

         private void undress(Run run) {
            this.food = ItemStack.EMPTY;
            if (this.dressed) {
               this.dressed = false;
               if (run.who.getMainHandItem() == this.costume) {
                  run.who.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                  run.who.setDropChance(EquipmentSlot.MAINHAND, 2.0F);
               } else {
                  Words.strip(run.who.bag(), this.costume);
               }

               this.costume = ItemStack.EMPTY;
            }
         }

         @Override
         public String doing() {
            return "\u0435\u0441\u0442";
         }
      };
   }

   private static void strip(Container bag, ItemStack stack) {
      for (int slot = 0; slot < bag.getContainerSize(); slot++) {
         if (bag.getItem(slot) == stack) {
            bag.setItem(slot, ItemStack.EMPTY);
            bag.setChanged();
            return;
         }
      }
   }

   private static Action instant(Consumer<Run> what) {
      return new Action() {
         @Override
         public Step start(Run run) {
            what.accept(run);
            return Step.DONE;
         }

         @Override
         public Step tick(Run run) {
            return Step.DONE;
         }
      };
   }

   static final class PlayerWalk implements Action {
      static final double DEFAULT = 4.0;
      static final double NEAREST = 1.0;
      static final double FARTHEST = 16.0;
      static final double REAIM = 3.0;
      static final int CHECK = 10;
      static final int GIVE_UP = 1200;
      private final double close;
      private final int inner;
      private final int outer;
      private final double reaim;
      private Player player;
      private Vec3 aimedAt;
      private int trip = -1;
      private int walked;
      private int nextCheck;

      PlayerWalk(double blocks) {
         double want = Math.max(1.0, Math.min(16.0, blocks));
         this.outer = (int)Math.round(want);
         this.inner = Math.max(1, this.outer - 2);
         this.close = Math.max(1.0, want - 1.0);
         this.reaim = Math.max(1.0, Math.min(3.0, this.close));
      }

      @Override
      public Step start(Run run) {
         this.player = run.player != null ? run.player : Words.nearest(run.who, 64.0);
         this.trip = -1;
         this.walked = 0;
         if (this.player == null) {
            return Step.done("\u043d\u0435 \u0434\u043e\u0448\u0451\u043b");
         } else {
            run.player = this.player;
            return this.close(run) ? Step.done("\u0434\u043e\u0448\u0451\u043b") : this.aim(run);
         }
      }

      @Override
      public Step tick(Run run) {
         BoryaEntity who = run.who;
         if (!this.player.isRemoved() && this.player.isAlive()) {
            Gaze.глазами(who, this.player);
            if (this.close(run)) {
               this.stop(run);
               return Step.done("\u0434\u043e\u0448\u0451\u043b");
            } else if (!this.mine(who)) {
               Gaze.отпустить(who, this.player);
               return Step.done(
                  who.distanceTo(this.player) <= this.outer + 1.0 ? "\u0434\u043e\u0448\u0451\u043b" : "\u043d\u0435 \u0434\u043e\u0448\u0451\u043b"
               );
            } else if (++this.walked > 1200) {
               this.stop(run);
               return Step.done("\u043d\u0435 \u0434\u043e\u0448\u0451\u043b");
            } else {
               if (who.tickCount >= this.nextCheck) {
                  this.nextCheck = who.tickCount + 10;
                  if (this.player.position().distanceToSqr(this.aimedAt) > this.reaim * this.reaim) {
                     return this.aim(run);
                  }
               }

               return Step.RUNNING;
            }
         } else {
            this.stop(run);
            return Step.done("\u043d\u0435 \u0434\u043e\u0448\u0451\u043b");
         }
      }

      @Override
      public void stop(Run run) {
         if (this.mine(run.who)) {
            run.who.stop();
         }

         Gaze.отпустить(run.who, this.player);
      }

      @Override
      public String doing() {
         return "\u0438\u0434\u0451\u0442 \u043a \u0438\u0433\u0440\u043e\u043a\u0443";
      }

      @Override
      public boolean gazes() {
         return true;
      }

      private boolean close(Run run) {
         return run.who.distanceTo(this.player) <= this.close;
      }

      private boolean mine(BoryaEntity who) {
         return this.trip >= 0 && who.trip() == this.trip;
      }

      private Step aim(Run run) {
         BoryaEntity who = run.who;
         BlockPos spot = Spots.near(
            who.level(), Spots.of(who.level()), this.player.blockPosition(), this.inner, this.outer, 4, 3, who.blockPosition(), who.getBbHeight()
         );
         if (spot == null) {
            this.stop(run);
            return Step.done("\u043d\u0435 \u0434\u043e\u0448\u0451\u043b");
         } else {
            who.sendTo(spot);
            this.aimedAt = this.player.position();
            this.trip = who.trip();
            this.nextCheck = who.tickCount + 10;
            return Step.RUNNING;
         }
      }
   }
}
