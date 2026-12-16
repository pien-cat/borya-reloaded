package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

public final class TiredTalk {
   public static final double ЗЕВАЕТ = 5.0;
   static final double РЯДОМ = 16.0;
   static final int УТРОМ_ЧЕРЕЗ = 100;
   static final int УТРОМ_РАЗБРОС = 100;
   private Identifier утроВид;
   private long утроВ;

   public void утром(BoryaEntity who, Identifier вид) {
      long сейчас = who.level().getGameTime();
      this.утроВид = вид;
      this.утроВ = сейчас + 100L + who.getRandom().nextInt(101);
      if (Lines.НЕ_ВЫСПАЛСЯ.equals(вид)) {
         who.said().сказал(Lines.УСТАЛ, сейчас);
      }
   }

   private void утроСказать(BoryaEntity who) {
      Identifier вид = this.утроВид;
      this.утроВид = null;
      Task дело = who.tasks().current();
      if (!who.isSleeping()
         && !who.вОбмороке()
         && !(дело instanceof Boom)
         && !(дело instanceof Fear)
         && !(дело instanceof Foe)
         && !(дело instanceof Fight)
         && !(дело instanceof Fallen)) {
         Remark.сказать(who, вид, null);
      }
   }

   public void tick(BoryaEntity who) {
      if (this.утроВид != null && who.level().getGameTime() >= this.утроВ) {
         this.утроСказать(who);
      }

      if (who.tickCount % 20 == 0
         && !who.isSleeping()
         && !who.вОбмороке()
         && !(who.meters().value("\u044d\u043d\u0435\u0440\u0433\u0438\u044f") >= 5.0)
         && !who.bubble().говорит()) {
         Task дело = who.tasks().current();
         if (!(дело instanceof Boom)
            && !(дело instanceof Fear)
            && !(дело instanceof Tell)
            && !(дело instanceof Ashore)
            && !(дело instanceof Faint)
            && !(дело instanceof Foe)
            && !(дело instanceof Fallen)) {
            double сил = who.meters().value("\u044d\u043d\u0435\u0440\u0433\u0438\u044f");
            if (!who.isInWater() || !(сил <= 1.0) || !this.вместо(who, Lines.В_ВОДЕ_БЕЗ_СИЛ)) {
               if (!(дело instanceof Sleep)) {
                  if (who.switched("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439")
                     || !(who.level() instanceof ServerLevel мир0 && Sleep.ночь(мир0) && Sleep.кудаЛечь(мир0, who) != null)) {
                     if (!Tiredness.безСил(who)
                        || !who.шахта().заперта()
                        || !(
                           who.level() instanceof ServerLevel мирШ
                              && мирШ.getNearestPlayer(who, 16.0) != null
                              && Sleep.кроватьВШахте(мирШ, who) == null
                              && this.вместо(who, Lines.ШАХТА_БЕЗ_СИЛ)
                        )) {
                        if (!Tiredness.устал(who)
                           || who.шахта().заперта()
                           || !(
                              who.level() instanceof ServerLevel мир
                                 && мир.getNearestPlayer(who, 16.0) != null
                                 && Sleep.кудаЛечь(мир, who) == null
                                 && this.вместо(
                                    who,
                                    who.дом().дом() == null ? Lines.НЕТ_ДОМА : Lines.НЕТ_КРОВАТИ,
                                    Sleep.домОченьДалеко(who)
                                       ? Set.of("\u0434\u043e\u043c \u0434\u0430\u043b\u0435\u043a\u043e")
                                       : Set.of("\u043a\u0440\u043e\u0432\u0430\u0442\u0438 \u043d\u0435\u0442")
                                 )
                           )) {
                           if (Tiredness.устал(who) && who.switched("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439")) {
                              if (who.level() instanceof ServerLevel мир3 && мир3.getNearestPlayer(who, 16.0) != null) {
                                 this.вместо(who, Lines.УСТАЛ_ЗА_ТОБОЙ);
                              }
                           } else if (who.ждётНочиУ() == null
                              || !(who.level() instanceof ServerLevel мир2 && мир2.getNearestPlayer(who, 16.0) != null && this.вместо(who, Lines.ЖДУ_НОЧИ))) {
                              Remark.сказать(who, Lines.УСТАЛ, this);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean вместо(BoryaEntity who, Identifier вид) {
      return this.вместо(who, вид, Set.of());
   }

   private boolean вместо(BoryaEntity who, Identifier вид, Set<String> есть) {
      if (!Remark.сказать(who, вид, this, есть)) {
         return false;
      } else {
         who.said().сказал(Lines.УСТАЛ, who.level().getGameTime());
         return true;
      }
   }
}
