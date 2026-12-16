package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

public final class Разгрузиться implements Task {
   static final int RANK = 12;
   static final int СМОТРЕТЬ_КАЖДЫЕ = 20;
   static final double НАЗАД_ДАЛЬШЕ_НЕТ = 64.0;
   static final long ПЕРЕРЫВ_ЗА_МНОЙ = 600L;
   private КСундуку поход = new КСундуку(64.0);
   private Разгрузиться.Шаг шаг;
   private BlockPos решено;
   private Инвентарь.Запрос решёнЗапрос;
   private boolean кнопка;
   private boolean заМной;
   private ItemEntity вещь;
   private long смотрелВ = -4611686018427387904L;
   private long закончилЗаМнойВ = -4611686018427387904L;
   private boolean кончил;

   @Override
   public String name() {
      return "\u0438\u0434\u0451\u0442 \u0440\u0430\u0437\u0433\u0440\u0443\u0437\u0438\u0442\u044c\u0441\u044f";
   }

   @Override
   public String doing() {
      return this.шаг == Разгрузиться.Шаг.НАЗАД
         ? "\u043d\u0430\u0437\u0430\u0434 \u0437\u0430 \u0432\u0435\u0449\u044c\u044e"
         : (this.поход.сундук() == null ? "" : "\u043a \u0441\u0443\u043d\u0434\u0443\u043a\u0443 " + this.поход.сундук().toShortString());
   }

   @Override
   public int rank() {
      return 12;
   }

   @Override
   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else if (!who.ordered() && !who.isSleeping() && !who.isInWater() && !who.вОбмороке() && who.level() instanceof ServerLevel мир) {
         Task var8 = who.tasks().current();
         long t = мир.getGameTime();
         Инвентарь.Запрос з = who.инвентарь().запрос();
         if (з != null && t - з.когда() <= 40L && прерываю(var8)) {
            BlockPos сундук = who.инвентарь().сундук(who, мир, з.даль());
            if (сундук != null) {
               this.решено = сундук;
               this.решёнЗапрос = з;
               return true;
            }
         }

         if (!who.switched("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439")
            || !(var8 instanceof Follow)
            || t - this.закончилЗаМнойВ < 600L) {
            return false;
         } else if (t - this.смотрелВ < 20L) {
            return false;
         } else {
            this.смотрелВ = t;
            if (Лишнее.забит(who) && Лишнее.мест(who) != 0) {
               BlockPos сундук = who.инвентарь().сундук(who, мир, 32.0);
               if (сундук == null) {
                  this.смотрелВ = t + 80L;
                  return false;
               } else {
                  this.решено = сундук;
                  this.решёнЗапрос = null;
                  return true;
               }
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   private static boolean прерываю(Task сейчас) {
      return сейчас == null
         || сейчас instanceof Wood
         || сейчас instanceof Поесть
         || сейчас instanceof ПодбираетРуду
         || сейчас instanceof Follow
         || сейчас instanceof NothingToDo
         || сейчас instanceof HomeIdle
         || сейчас instanceof УВхода;
   }

   @Override
   public void begin(BoryaEntity who) {
      this.кончил = false;
      this.шаг = Разгрузиться.Шаг.К_СУНДУКУ;
      long сейчас = who.level().getGameTime();
      if (this.решено == null) {
         this.кончил = true;
      } else {
         Инвентарь.Запрос з = this.решёнЗапрос;
         this.заМной = з == null;
         this.кнопка = з == null || з.кнопка();
         this.вещь = з == null ? null : з.вещь();
         this.поход = new КСундуку(з == null ? 32.0 : з.даль());
         this.поход.начать(who, this.решено, сейчас);
         who.инвентарь().снятьЗапрос();
         who.hurry(this.кнопка);
         Player ты = Инвентарь.ты(who);
         if (ты != null && !who.злится()) {
            who.ответить(this.кнопка ? Lines.ИНВ_ДОГОНЮ : Lines.ИНВ_ДОМОЙ, ты);
         }

         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u2014 \u0438\u0434\u0443 \u0440\u0430\u0437\u0433\u0440\u0443\u0437\u0438\u0442\u044c\u0441\u044f \u0432 \u0441\u0443\u043d\u0434\u0443\u043a {}{}{}",
               new Object[]{
                  this.решено.toShortString(),
                  this.кнопка
                     ? ", \u0441 \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u2014 \u043f\u043e\u0442\u043e\u043c \u0434\u043e\u0433\u043e\u043d\u044e"
                     : "",
                  this.вещь == null
                     ? ""
                     : ", \u043f\u043e\u0442\u043e\u043c \u043d\u0430\u0437\u0430\u0434 \u0437\u0430 " + this.вещь.getItem().getHoverName().getString()
               }
            );
         this.решено = null;
         this.решёнЗапрос = null;
      }
   }

   @Override
   public void tick(BoryaEntity who) {
      if (!this.кончил && who.level() instanceof ServerLevel мир) {
         long var5 = мир.getGameTime();
         if (this.шаг == Разгрузиться.Шаг.К_СУНДУКУ) {
            switch (this.поход.тик(who, мир, var5)) {
               case ИДЁТ:
               default:
                  break;
               case ГОТОВО:
                  this.назад(who, var5);
                  break;
               case НЕ_ДОШЁЛ:
                  who.инвентарь().неДошёл(var5);
                  this.кончил = true;
            }
         } else if (this.вещь != null && this.вещь.isAlive()) {
            Gaze.глазами(who, this.вещь);
            if (Pickup.достаёт(who, this.вещь)) {
               this.поход.стоп(who);
               who.притянуть(this.вещь);
               this.кончил = true;
            } else {
               if (!this.поход.подойти(who, this.вещь.blockPosition(), 1.2) && this.поход.неВышло(var5)) {
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u2014 \u043d\u0430\u0437\u0430\u0434 \u043a {} \u043d\u0435 \u0434\u043e\u0448\u0451\u043b, \u0434\u0435\u043b\u043e \u043d\u0430\u0439\u0434\u0451\u0442 \u0441\u0430\u043c\u043e",
                        this.вещь.getItem().getHoverName().getString()
                     );
                  this.кончил = true;
               }
            }
         } else {
            this.кончил = true;
         }
      }
   }

   private void назад(BoryaEntity who, long сейчас) {
      if (this.вещь != null && this.вещь.isAlive() && !(this.вещь.distanceTo(who) > 64.0)) {
         this.шаг = Разгрузиться.Шаг.НАЗАД;
         this.поход.заново(сейчас);
      } else {
         this.кончил = true;
      }
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   @Override
   public void end(BoryaEntity who) {
      this.поход.стоп(who);
      if (who.level() instanceof ServerLevel мир) {
         this.поход.закрыть(мир);
      }

      if (this.вещь != null) {
         Gaze.отпустить(who, this.вещь);
      }

      if (this.поход.положено > 0) {
         who.инвентарь().разгрузился();
      }

      if (this.заМной) {
         this.закончилЗаМнойВ = who.level().getGameTime();
      }

      who.hurry(false);
      this.поход.положено = 0;
      this.вещь = null;
      this.шаг = null;
   }

   private static enum Шаг {
      К_СУНДУКУ,
      НАЗАД;
   }
}
