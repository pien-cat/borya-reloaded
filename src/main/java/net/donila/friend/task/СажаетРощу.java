package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class СажаетРощу implements Task {
   static final int RANK = 1;
   public static final String БЕРЁТ = "\u0431\u0435\u0440\u0451\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430";
   public static final String САЖАЕТ = "\u0441\u0430\u0436\u0430\u0435\u0442 \u0440\u043e\u0449\u0443";
   public static final String ДОМОЙ = "\u0438\u0434\u0451\u0442 \u0434\u043e\u043c\u043e\u0439";
   static final int СМОТРЕТЬ_КАЖДЫЕ = 100;
   static final int ДОЙТИ = 2400;
   static final double ПРИШЁЛ = 8.0;
   private СажаетРощу.Шаг шаг = СажаетРощу.Шаг.ВЗЯТЬ;
   private BlockPos решено;
   private boolean кончил;
   private boolean назадНачат;
   private long смотрелВ = -4611686018427387904L;
   private int начал;
   private final ДоСундука сундук = new ДоСундука();
   private final Посылка посылка = new Посылка();
   private final Сажалка сажалка = new Сажалка();
   private final ИзРощиДомой домой = new ИзРощиДомой();
   private static final BlockPos СУНДУК_НЕ_НУЖЕН = new BlockPos(0, -10000, 0);

   @Override
   public String name() {
      return switch (this.шаг) {
         case ВЗЯТЬ -> "\u0431\u0435\u0440\u0451\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430";
         default -> "\u0441\u0430\u0436\u0430\u0435\u0442 \u0440\u043e\u0449\u0443";
         case НАЗАД -> "\u043a\u043b\u0430\u0434\u0451\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b \u0432 \u0441\u0443\u043d\u0434\u0443\u043a";
         case ДОМОЙ -> "\u0438\u0434\u0451\u0442 \u0434\u043e\u043c\u043e\u0439";
      };
   }

   @Override
   public int rank() {
      return 1;
   }

   @Override
   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else if (who.level() instanceof ServerLevel мир && Роща.свободен(who)) {
         long сейчас = мир.getGameTime();
         Роща роща = who.роща();
         if (сейчас - this.смотрелВ < 100L && !роща.держит(сейчас)) {
            return this.решено != null;
         } else {
            this.смотрелВ = сейчас;
            this.решено = null;
            HomeMemory.Дом дом = who.дом().дом();
            if (дом != null && роща.рядом(who) && роща.пораСажать(мир, who)) {
               boolean изСундука = Роща.вСундуках(мир, дом) > 0 && роща.надо(мир) > Роща.клетокВМешке(who);
               this.решено = изСундука ? Роща.сундукССаженцами(мир, дом) : СУНДУК_НЕ_НУЖЕН;
               return this.решено != null;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   private void пошёл(BoryaEntity who) {
      this.шаг = СажаетРощу.Шаг.ИДТИ;
      this.начал = who.tickCount;
      this.посылка.сброс();
      Роща роща = who.роща();
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0440\u043e\u0449\u0430 \u2014 \u0441 \u0441\u043e\u0431\u043e\u0439 {} \u0441\u0430\u0436\u0435\u043d\u0446\u0435\u0432, \u0438\u0434\u0443 \u0441\u0430\u0436\u0430\u0442\u044c \u0432 {}{}",
            new Object[]{Роща.вМешке(who), роща.середина().toShortString(), роща.досадить() ? " (\u0434\u043e\u0441\u0430\u0436\u0438\u0432\u0430\u044e)" : ""}
         );
      if (Роща.тыРядом(who) && who.запасБлоков().уСвоегоДома(who)) {
         Remark.сказать(who, Lines.РОЩА_ИДУ, this, роща.метки());
      }
   }

   @Override
   public void begin(BoryaEntity who) {
      this.шаг = СажаетРощу.Шаг.ВЗЯТЬ;
      this.кончил = this.решено == null;
      this.назадНачат = false;
      this.начал = who.tickCount;
      this.посылка.сброс();
      this.сажалка.сброс();
      who.роща().отпустить();
      if (!this.кончил) {
         if (this.решено == СУНДУК_НЕ_НУЖЕН) {
            this.пошёл(who);
         } else {
            this.сундук.начать(who, this.решено);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0440\u043e\u0449\u0430 \u2014 \u0431\u0435\u0440\u0443 \u0441\u0430\u0436\u0435\u043d\u0446\u044b \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 {}, \u0441 \u0441\u043e\u0431\u043e\u0439 {}",
                  this.решено.toShortString(),
                  Роща.вМешке(who)
               );
         }
      }

      this.решено = null;
   }

   @Override
   public void tick(BoryaEntity who) {
      if (!this.кончил && who.level() instanceof ServerLevel мир) {
         Роща var6 = who.роща();
         switch (this.шаг) {
            case ВЗЯТЬ:
               ДоСундука.Итог итог = this.сундук.тик(мир, who, ящик -> Роща.взять(who, ящик, var6.надо(мир) - Роща.клетокВМешке(who)));
               if (итог == ДоСундука.Итог.ИДЁТ) {
                  return;
               }

               if (итог != ДоСундука.Итог.НЕ_ДОШЁЛ && Роща.вМешке(who) != 0) {
                  this.пошёл(who);
                  break;
               }

               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0440\u043e\u0449\u0430 \u2014 \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u043d\u0438\u0447\u0435\u0433\u043e \u043d\u0435 \u0432\u0437\u044f\u043b ({})",
                     итог == ДоСундука.Итог.ГОТОВО ? "\u043f\u0443\u0441\u0442\u043e" : "\u043d\u0435 \u0434\u043e\u0448\u0451\u043b"
                  );
               this.кончил = true;
               return;
            case ИДТИ:
               BlockPos ц = var6.середина();
               if (ц == null) {
                  this.назад();
                  return;
               }

               if (Math.hypot(who.getX() - (ц.getX() + 0.5), who.getZ() - (ц.getZ() + 0.5)) <= 8.0) {
                  if (this.посылка.идёт(who)) {
                     who.stop();
                  }

                  this.сажалка.начать(мир, who, var6);
                  this.шаг = СажаетРощу.Шаг.САЖАТЬ;
                  return;
               }

               if (who.tickCount - this.начал > 2400) {
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0440\u043e\u0449\u0430 \u2014 \u0434\u043e \u0440\u043e\u0449\u0438 \u043d\u0435 \u0434\u043e\u0448\u0451\u043b, \u043d\u0435\u0441\u0443 \u0441\u0430\u0436\u0435\u043d\u0446\u044b \u043d\u0430\u0437\u0430\u0434"
                     );
                  this.назад();
                  return;
               }

               this.посылка.к(who, ц, Vec3.atBottomCenterOf(ц), 2.0);
               break;
            case САЖАТЬ:
               if (!this.сажалка.тик(мир, who, var6)) {
                  return;
               }

               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0440\u043e\u0449\u0430 \u2014 \u043f\u043e\u0441\u0430\u0434\u0438\u043b {}, \u0441\u0430\u0436\u0435\u043d\u0446\u0435\u0432 \u0441 \u0441\u043e\u0431\u043e\u0439 {}",
                     this.сажалка.посадил(),
                     Роща.вМешке(who)
                  );
               var6.досадить(false);
               if (Роща.вМешке(who) > 0) {
                  this.назад();
               } else if (!who.запасБлоков().уСвоегоДома(who)) {
                  this.шаг = СажаетРощу.Шаг.ДОМОЙ;
                  this.домой.начать(who);
               } else {
                  this.кончил = true;
               }
               break;
            case НАЗАД:
               if (!this.назадНачат) {
                  HomeMemory.Дом дом = who.дом().дом();
                  BlockPos с = дом == null ? null : Роща.сундукСМестом(мир, who, дом);
                  if (с == null) {
                     this.кончил = true;
                     return;
                  }

                  this.сундук.начать(who, с);
                  this.назадНачат = true;
               }

               if (this.сундук.тик(мир, who, ящик -> Box.move(who.bag(), ящик, Роща::саженец, Integer.MAX_VALUE)) != ДоСундука.Итог.ИДЁТ) {
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0440\u043e\u0449\u0430 \u2014 \u043e\u0441\u0442\u0430\u0442\u043e\u043a \u0432 \u0441\u0443\u043d\u0434\u0443\u043a, \u0441 \u0441\u043e\u0431\u043e\u0439 {}",
                        Роща.вМешке(who)
                     );
                  this.кончил = true;
               }
               break;
            case ДОМОЙ:
               if (this.домой.тик(мир, who)) {
                  this.кончил = true;
               }
         }
      }
   }

   private void назад() {
      this.шаг = СажаетРощу.Шаг.НАЗАД;
      this.назадНачат = false;
   }

   @Override
   public boolean done(BoryaEntity who) {
      if (!(!this.кончил && who.level() instanceof ServerLevel мир)) {
         return true;
      } else {
         return this.шаг != СажаетРощу.Шаг.ИДТИ && this.шаг != СажаетРощу.Шаг.САЖАТЬ
            ? false
            : Роща.пораБросить(мир, who) || Роща.льёт(мир, who.роща().середина());
      }
   }

   @Override
   public void end(BoryaEntity who) {
      Роща роща = who.роща();
      boolean перебили = !this.кончил && (this.шаг == СажаетРощу.Шаг.ИДТИ || this.шаг == СажаетРощу.Шаг.САЖАТЬ) && Роща.вМешке(who) > 0;
      if (перебили) {
         роща.досадить(true);
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0440\u043e\u0449\u0430 \u2014 \u043f\u043e\u0441\u0430\u0434\u043a\u0443 \u043f\u0435\u0440\u0435\u0431\u0438\u043b\u0438, \u0441 \u0441\u043e\u0431\u043e\u0439 {} \u0441\u0430\u0436\u0435\u043d\u0446\u0435\u0432: \u0434\u043e\u0441\u0430\u0436\u0443 \u043f\u043e\u0442\u043e\u043c",
               Роща.вМешке(who)
            );
      }

      if (who.level() instanceof ServerLevel мир) {
         this.сундук.закрыть(мир);
         if (перебили && Роща.льёт(мир, роща.середина())) {
            роща.держать(мир.getGameTime());
         }

         this.смотрелВ = перебили ? -4611686018427387904L : мир.getGameTime();
      }

      this.сундук.стоп(who);
      if (this.посылка.идёт(who)) {
         who.stop();
      }

      this.сажалка.стоп(who);
      this.сажалка.сброс();
      this.домой.стоп(who);
      this.кончил = false;
      this.шаг = СажаетРощу.Шаг.ВЗЯТЬ;
   }

   @Override
   public String doing() {
      return this.шаг.name().toLowerCase(Locale.ROOT);
   }

   private static enum Шаг {
      ВЗЯТЬ,
      ИДТИ,
      САЖАТЬ,
      НАЗАД,
      ДОМОЙ;
   }
}
