package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Роща.Лунка;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

final class Сажалка {
   static final double РУКА = 4.0;
   static final int ПАУЗА = 12;
   static final int К_ЛУНКЕ = 400;
   private final List<Лунка> план = new ArrayList<>();
   private Лунка сейчас;
   private int пауза;
   private int начал;
   private int посадил;
   private final Посылка посылка = new Посылка();

   void начать(ServerLevel мир, BoryaEntity who, Роща роща) {
      this.сброс();
      this.план.addAll(роща.план(мир, who, who.getRandom()));
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0440\u043e\u0449\u0430 \u2014 \u0441\u0430\u0436\u0430\u0442\u044c {} \u043b\u0443\u043d\u043e\u043a, \u0441\u0430\u0436\u0435\u043d\u0446\u0435\u0432 \u0441 \u0441\u043e\u0431\u043e\u0439 {}",
            this.план.size(),
            Роща.вМешке(who)
         );
   }

   boolean пусто() {
      return this.план.isEmpty() && this.сейчас == null;
   }

   int посадил() {
      return this.посадил;
   }

   void сброс() {
      this.план.clear();
      this.сейчас = null;
      this.пауза = 0;
      this.посадил = 0;
      this.посылка.сброс();
   }

   void стоп(BoryaEntity who) {
      if (this.посылка.идёт(who)) {
         who.stop();
      }
   }

   boolean тик(ServerLevel мир, BoryaEntity who, Роща роща) {
      if (this.пауза > 0) {
         this.пауза--;
         return false;
      } else {
         if (this.сейчас == null) {
            if (this.план.isEmpty()) {
               return true;
            }

            this.сейчас = this.план.remove(0);
            this.начал = who.tickCount;
            this.посылка.сброс();
         }

         BlockPos ц = (BlockPos)this.сейчас.где().get(0);
         Vec3 куда = this.сейчас.где().size() > 1 ? Vec3.atLowerCornerOf(ц).add(1.0, 0.5, 1.0) : Vec3.atCenterOf(ц);
         if (who.getEyePosition().distanceTo(куда) > 4.0) {
            if (who.tickCount - this.начал > 400) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0440\u043e\u0449\u0430 \u2014 \u0434\u043e \u043b\u0443\u043d\u043a\u0438 {} \u043d\u0435 \u0434\u043e\u0448\u0451\u043b, \u0441\u043b\u0435\u0434\u0443\u044e\u0449\u0430\u044f",
                     ц.toShortString()
                  );
               this.сейчас = null;
               return false;
            } else {
               this.посылка.к(who, ц, куда, 1.5);
               return false;
            }
         } else {
            this.стоп(who);
            if (роща.посадить(мир, who, this.сейчас)) {
               this.посадил++;
            }

            this.сейчас = null;
            this.пауза = 12;
            return false;
         }
      }
   }
}
