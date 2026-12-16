package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.Locale;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class ДолгийБег {
   static final long ПЕРВАЯ = 2400L;
   static final long СНОВА = 3600L;
   static final long СТОЯЛИ = 3600L;
   static final double НЕ_НА_МЕСТЕ = 30.0;
   static final int НАЗАД = 10;
   static final double У_ДОМА = 16.0;
   static final double СЛЫШНО = 10.0;
   static final int РАЗ_В = 20;
   static final long ЖДЁТ_РАЗ_В = 200L;
   private long бег;
   private long стоим;
   private boolean второй;
   private int сказано;
   private final ArrayDeque<Vec3> тыБыл = new ArrayDeque<>();
   private UUID чей;
   private long записан = -4611686018427387904L;
   private String ждёт = "";
   private long ждётВ = -4611686018427387904L;

   public long бег() {
      return this.бег;
   }

   public long стоим() {
      return this.стоим;
   }

   public boolean второй() {
      return this.второй;
   }

   public int сказано() {
      return this.сказано;
   }

   public void поставить(long бег, long стоим, boolean второй) {
      this.бег = бег;
      this.стоим = стоим;
      this.второй = второй;
   }

   public void tick(BoryaEntity who) {
      if (who.tickCount % 20 == 0 && who.level() instanceof ServerLevel мир) {
         Player ты = мир.getNearestPlayer(who.getX(), who.getY(), who.getZ(), -1.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
         if (ты == null) {
            this.тыБыл.clear();
         } else {
            this.записать(мир, ты);
            if (ты.isSleeping()) {
               this.сначала("\u0442\u044b \u043b\u0451\u0433");
            } else {
               HomeMemory.Дом дом = who.дом().дом();
               if (дом != null && Math.hypot(ты.getX() - дом.x(), ты.getZ() - дом.z()) <= 16.0) {
                  this.сначала("\u0442\u044b \u0443 \u0434\u043e\u043c\u0430");
               } else {
                  if (вместе(who, ты) && this.бежишь(мир, ты)) {
                     this.бег += 20L;
                     this.стоим = 0L;
                  } else {
                     this.стоим += 20L;
                     if (this.стоим >= 3600L) {
                        this.сначала("3 \u043c\u0438\u043d\u0443\u0442\u044b \u043d\u0435 \u0431\u0435\u0436\u0430\u043b\u0438");
                        return;
                     }
                  }

                  if (this.бег >= (this.второй ? 3600L : 2400L)) {
                     this.сказать(who, мир, ты);
                  }
               }
            }
         }
      }
   }

   private void записать(ServerLevel мир, Player ты) {
      long сейчас = мир.getGameTime();
      if (!ты.getUUID().equals(this.чей) || сейчас - this.записан > 25L) {
         this.тыБыл.clear();
      }

      this.чей = ты.getUUID();
      this.записан = сейчас;
      this.тыБыл.addLast(ты.position());

      while (this.тыБыл.size() > 11) {
         this.тыБыл.removeFirst();
      }
   }

   static boolean вместе(BoryaEntity who, Player ты) {
      Task дело = who.tasks().current();
      return who.distanceTo(ты) <= 60.0
         && (дело == null || дело instanceof Follow || дело instanceof NothingToDo)
         && !who.ordered()
         && !who.isSleeping()
         && !who.вОбмороке()
         && !who.уДома()
         && !who.шахта().нельзяЗаТобой()
         && !who.погода().вУкрытии()
         && who.былРядом();
   }

   private boolean бежишь(ServerLevel мир, Player ты) {
      if (ты.isSprinting()
         && !ты.isInWater()
         && !ты.isPassenger()
         && !ты.isFallFlying()
         && !ты.getAbilities().flying
         && this.тыБыл.size() > 10
         && !Where.подЗемлёй(мир, ты.blockPosition())) {
         Vec3 тогда = this.тыБыл.peekFirst();
         Vec3 сейчас = this.тыБыл.peekLast();
         return Math.hypot(сейчас.x - тогда.x, сейчас.z - тогда.z) > 30.0;
      } else {
         return false;
      }
   }

   private void сказать(BoryaEntity who, ServerLevel мир, Player ты) {
      long сейчас = мир.getGameTime();
      if (!вместе(who, ты)) {
         this.ждать(
            сейчас,
            "\u0411\u043e\u0440\u044f \u0437\u0430\u043d\u044f\u0442 \u0441\u0432\u043e\u0438\u043c \u0438\u043b\u0438 \u043d\u0435 \u0440\u044f\u0434\u043e\u043c"
         );
      } else if (who.bubble().говорит()) {
         this.ждать(сейчас, "\u0411\u043e\u0440\u044f \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0434\u0440\u0443\u0433\u043e\u0435");
      } else if (!who.злитсяМолчит(null) && !who.молчитБезТебя() && who.said().можно(Lines.ДОЛГИЙ_БЕГ, сейчас)) {
         double было = who.distanceTo(ты);
         if (было > 10.0 && !Teleport.заСпину(who, ты, 10.0)) {
            this.ждать(
               сейчас,
               "\u0434\u043e \u0442\u0435\u0431\u044f \u0434\u0430\u043b\u044c\u0448\u0435 10 \u0431\u043b\u043e\u043a\u043e\u0432, \u0430 \u0437\u0430 \u0441\u043f\u0438\u043d\u0443 \u043d\u0435 \u043f\u0435\u0440\u0435\u043d\u0435\u0441\u0442\u0438: \u0442\u044b \u0441\u043c\u043e\u0442\u0440\u0438\u0448\u044c \u043d\u0430 \u043d\u0435\u0433\u043e \u0438\u043b\u0438 \u043c\u0435\u0441\u0442\u0430 \u043d\u0435\u0442"
            );
         } else {
            long секунд = this.бег / 20L;
            if (!Remark.сказать(who, Lines.ДОЛГИЙ_БЕГ, null)) {
               this.ждать(сейчас, "\u0444\u0440\u0430\u0437\u0430 \u043d\u0435 \u0441\u043a\u0430\u0437\u0430\u043b\u0430\u0441\u044c");
            } else {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0434\u043e\u043b\u0433\u0438\u0439 \u0431\u0435\u0433 \u2014 {} \u0441 \u0431\u0435\u0433\u0430 \u0432 \u0441\u0447\u0451\u0442, \u0441\u043f\u0440\u0430\u0448\u0438\u0432\u0430\u044e, \u043a\u0443\u0434\u0430 \u043c\u044b \u0442\u0430\u043a \u0434\u043e\u043b\u0433\u043e \u0431\u0435\u0436\u0438\u043c{}; \u0434\u043e \u0442\u0435\u0431\u044f {} \u0431\u043b (\u0431\u044b\u043b\u043e {})",
                     new Object[]{
                        секунд,
                        this.второй ? " (\u0441\u043d\u043e\u0432\u0430)" : "",
                        String.format(Locale.ROOT, "%.1f", who.distanceTo(ты)),
                        String.format(Locale.ROOT, "%.1f", было)
                     }
                  );
               this.бег = 0L;
               this.стоим = 0L;
               this.второй = true;
               this.сказано++;
               this.ждёт = "";
            }
         }
      } else {
         this.ждать(сейчас, "\u0411\u043e\u0440\u044f \u0441\u0435\u0439\u0447\u0430\u0441 \u043c\u043e\u043b\u0447\u0438\u0442");
      }
   }

   private void ждать(long сейчас, String почему) {
      if (!почему.equals(this.ждёт) || сейчас - this.ждётВ >= 200L) {
         this.ждёт = почему;
         this.ждётВ = сейчас;
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0434\u043e\u043b\u0433\u0438\u0439 \u0431\u0435\u0433 \u2014 \u043f\u043e\u0440\u0430 \u0441\u043f\u0440\u043e\u0441\u0438\u0442\u044c, \u043a\u0443\u0434\u0430 \u0431\u0435\u0436\u0438\u043c, \u043d\u043e \u0436\u0434\u0451\u0442: {}",
               почему
            );
      }
   }

   private void сначала(String почему) {
      if (this.бег > 0L || this.второй) {
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0434\u043e\u043b\u0433\u0438\u0439 \u0431\u0435\u0433 \u2014 \u0441\u0447\u0451\u0442 \u0441 \u043d\u0443\u043b\u044f: {} (\u0431\u044b\u043b\u043e {} \u0441 \u0431\u0435\u0433\u0430 \u0432 \u0441\u0447\u0451\u0442{})",
               new Object[]{
                  почему, this.бег / 20L, this.второй ? ", \u043f\u0435\u0440\u0432\u0430\u044f \u0444\u0440\u0430\u0437\u0430 \u0431\u044b\u043b\u0430" : ""
               }
            );
      }

      this.бег = 0L;
      this.стоим = 0L;
      this.второй = false;
   }

   public void save(CompoundTag tag) {
      tag.putLong("\u0414\u043e\u043b\u0433\u0438\u0439\u0411\u0435\u0433", this.бег);
      tag.putLong("\u0414\u043e\u043b\u0433\u0438\u0439\u0411\u0435\u0433\u0421\u0442\u043e\u0438\u043c", this.стоим);
      tag.putBoolean("\u0414\u043e\u043b\u0433\u0438\u0439\u0411\u0435\u0433\u0412\u0442\u043e\u0440\u043e\u0439", this.второй);
   }

   public void load(CompoundTag tag) {
      this.бег = tag.getLongOr("\u0414\u043e\u043b\u0433\u0438\u0439\u0411\u0435\u0433", 0L);
      this.стоим = tag.getLongOr("\u0414\u043e\u043b\u0433\u0438\u0439\u0411\u0435\u0433\u0421\u0442\u043e\u0438\u043c", 0L);
      this.второй = tag.getBooleanOr("\u0414\u043e\u043b\u0433\u0438\u0439\u0411\u0435\u0433\u0412\u0442\u043e\u0440\u043e\u0439", false);
      this.тыБыл.clear();
   }
}
