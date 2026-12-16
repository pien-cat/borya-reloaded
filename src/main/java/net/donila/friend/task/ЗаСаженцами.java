package net.donila.friend.task;

import net.minecraft.world.phys.AABB;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Роща.Срубленное;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

public final class ЗаСаженцами implements Task {
   static final int RANK = 1;
   public static final String ИМЯ = "\u0441\u043e\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b";
   static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
   static final int СОБИРАТЬ = 1200;
   static final int ЕЩЁ_ДЕРЕВО = 600;
   static final int СОБИРАТЬ_ДОЛЬШЕ = 3600;
   private List<Срубленное> решено = List.of();
   private List<Срубленное> цель = List.of();
   private ЗаСаженцами.Шаг шаг = ЗаСаженцами.Шаг.СОБИРАТЬ;
   private long смотрелВ = -4611686018427387904L;
   private boolean кончил;
   private int начал;
   private int собирать;
   private final Посылка посылка = new Посылка();
   private final Сажалка сажалка = new Сажалка();
   private final ИзРощиДомой домой = new ИзРощиДомой();

   @Override
   public String name() {
      return switch (this.шаг) {
         case САЖАТЬ -> "\u0441\u0430\u0436\u0430\u0435\u0442 \u0440\u043e\u0449\u0443";
         case ДОМОЙ -> "\u0438\u0434\u0451\u0442 \u0434\u043e\u043c\u043e\u0439";
         default -> "\u0441\u043e\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b";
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
         if (сейчас - this.смотрелВ < 40L) {
            return !this.решено.isEmpty();
         } else {
            this.смотрелВ = сейчас;
            this.решено = List.of();
            HomeMemory.Дом дом = who.дом().дом();
            if (дом != null && Роща.можноИдти(мир, who) && Роща.сундукСМестом(мир, who, дом) != null) {
               List<Срубленное> к = who.роща().заход(мир, who);
               if (к.stream().anyMatch(с -> Роща.льёт(мир, с.низ()))) {
                  return false;
               } else {
                  this.решено = к;
                  return !this.решено.isEmpty();
               }
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   @Override
   public void begin(BoryaEntity who) {
      this.цель = this.решено;
      this.решено = List.of();
      this.кончил = this.цель.isEmpty();
      this.шаг = ЗаСаженцами.Шаг.СОБИРАТЬ;
      this.начал = who.tickCount;
      this.собирать = Math.min(3600, 1200 + Math.max(0, this.цель.size() - 1) * 600);
      this.посылка.сброс();
      this.сажалка.сброс();
      if (!this.кончил && who.level() instanceof ServerLevel мир) {
         who.роща().отпустить();
         List<AABB> var5 = this.цель.stream().map(Срубленное::рамка).toList();
         who.хочу(
            "\u0441\u043e\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b",
            e -> var5.stream().anyMatch(р -> р.contains(e.position())) && Wood.упавшееСДерева(e.getItem()) && !(e.getOwner() instanceof Player),
            мир.getGameTime() + this.собирать + 200L
         );
         boolean ещёРаз = this.цель.stream().allMatch(с -> с.заходов() > 0);
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0440\u043e\u0449\u0430 \u2014 \u0438\u0434\u0443 \u0437\u0430 \u0441\u0430\u0436\u0435\u043d\u0446\u0430\u043c\u0438 \u043a \u0434\u0435\u0440\u0435\u0432\u044c\u044f\u043c ({}): {}{}{}",
               new Object[]{
                  this.цель.size(),
                  this.цель.stream().map(с -> с.низ().toShortString()).collect(Collectors.joining("; ")),
                  ещёРаз ? ", \u0435\u0449\u0451 \u0440\u0430\u0437: \u043d\u0430\u043f\u0430\u0434\u0430\u043b\u043e \u043f\u043e\u0441\u043b\u0435" : "",
                  this.цель.stream().anyMatch(Срубленное::вРоще) ? " (\u0435\u0441\u0442\u044c \u0432 \u0440\u043e\u0449\u0435)" : ""
               }
            );
         if (!ещёРаз && Роща.тыРядом(who)) {
            Remark.сказать(who, Lines.САЖЕНЦЫ_ИДУ, this, who.роща().метки());
         }
      }
   }

   @Override
   public void tick(BoryaEntity who) {
      if (!this.кончил && who.level() instanceof ServerLevel мир) {
         switch (this.шаг) {
            case САЖАТЬ:
               if (this.сажалка.тик(мир, who, who.роща())) {
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0440\u043e\u0449\u0430 \u2014 \u043f\u043e\u0441\u0430\u0434\u0438\u043b \u0443 \u0441\u0440\u0443\u0431\u043b\u0435\u043d\u043d\u043e\u0433\u043e {}, \u0441\u0430\u0436\u0435\u043d\u0446\u0435\u0432 \u0441 \u0441\u043e\u0431\u043e\u0439 {}",
                        this.сажалка.посадил(),
                        Роща.вМешке(who)
                     );
                  this.дальше(мир, who);
               }
               break;
            case ДОМОЙ:
               if (this.домой.тик(мир, who)) {
                  this.кончил = true;
               }
               break;
            default:
               List<ItemEntity> лежит = this.цель.stream().flatMap(с -> Роща.лежит(мир, с).stream()).distinct().toList();
               if (!лежит.isEmpty() && who.tickCount - this.начал <= this.собирать) {
                  ItemEntity ближе = лежит.stream().min(Comparator.comparingDouble(who::distanceToSqr)).orElseThrow();
                  this.посылка.к(who, ближе.blockPosition(), ближе.position(), 1.5);
                  return;
               }

               who.неХочу("\u0441\u043e\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b");
               who.роща().собрал(this.цель);
               if (this.посылка.идёт(who)) {
                  who.stop();
               }

               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0440\u043e\u0449\u0430 \u2014 \u0441\u043e\u0431\u0440\u0430\u043b \u0443 \u0434\u0435\u0440\u0435\u0432\u044c\u0435\u0432 ({}), \u0441\u0430\u0436\u0435\u043d\u0446\u0435\u0432 \u0441 \u0441\u043e\u0431\u043e\u0439 {}{}",
                     new Object[]{
                        this.цель.size(),
                        Роща.вМешке(who),
                        лежит.isEmpty() ? "" : ", \u043e\u0441\u0442\u0430\u043b\u044c\u043d\u043e\u0435 \u043d\u0435 \u0434\u043e\u0441\u0442\u0430\u043b"
                     }
                  );
               if (this.цель.stream().anyMatch(Срубленное::вРоще) && Роща.вМешке(who) > 0) {
                  this.сажалка.начать(мир, who, who.роща());
                  if (!this.сажалка.пусто()) {
                     this.шаг = ЗаСаженцами.Шаг.САЖАТЬ;
                     return;
                  }
               }

               this.дальше(мир, who);
         }
      }
   }

   private void дальше(ServerLevel мир, BoryaEntity who) {
      if (Роща.вМешке(who) > 0) {
         who.роща().держать(мир.getGameTime());
         this.кончил = true;
      } else if (this.шаг == ЗаСаженцами.Шаг.САЖАТЬ && !who.запасБлоков().уСвоегоДома(who)) {
         this.шаг = ЗаСаженцами.Шаг.ДОМОЙ;
         this.домой.начать(who);
      } else {
         this.кончил = true;
      }
   }

   @Override
   public boolean done(BoryaEntity who) {
      if (!(!this.кончил && who.level() instanceof ServerLevel мир)) {
         return true;
      } else {
         return this.шаг == ЗаСаженцами.Шаг.ДОМОЙ ? false : Роща.пораБросить(мир, who) || Роща.льёт(мир, who.blockPosition());
      }
   }

   @Override
   public void end(BoryaEntity who) {
      who.неХочу("\u0441\u043e\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b");
      if (this.посылка.идёт(who)) {
         who.stop();
      }

      this.сажалка.стоп(who);
      this.сажалка.сброс();
      this.домой.стоп(who);
      if (who.level() instanceof ServerLevel мир) {
         if (!this.кончил && Роща.льёт(мир, who.blockPosition())) {
            who.роща().держать(мир.getGameTime());
         }

         this.смотрелВ = мир.getGameTime();
      }

      this.цель = List.of();
      this.шаг = ЗаСаженцами.Шаг.СОБИРАТЬ;
      this.кончил = false;
   }

   @Override
   public String doing() {
      return switch (this.шаг) {
         case САЖАТЬ -> "\u0441\u0430\u0436\u0430\u0435\u0442 \u0443 \u0441\u0440\u0443\u0431\u043b\u0435\u043d\u043d\u043e\u0433\u043e";
         case ДОМОЙ -> "\u0434\u043e\u043c\u043e\u0439";
         default -> this.цель.isEmpty() ? "" : "\u043a \u0434\u0435\u0440\u0435\u0432\u044c\u044f\u043c " + this.цель.size();
      };
   }

   private static enum Шаг {
      СОБИРАТЬ,
      САЖАТЬ,
      ДОМОЙ;
   }
}
