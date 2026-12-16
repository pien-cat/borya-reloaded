package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;

public final class Разлука {
   static final double ВРОЗЬ = 60.0;
   static final long ДОЛГО = 12000L;
   static final double ВСТРЕТИЛИСЬ = 8.0;
   static final long ЖДАТЬ_ВСТРЕЧИ = 3600L;
   static final int РАЗ_В = 20;
   private long врозь;
   private long рядомС = -1L;

   public long врозь() {
      return this.врозь;
   }

   public void врозь(long тиков) {
      this.врозь = тиков;
      this.рядомС = -1L;
   }

   public void tick(BoryaEntity who) {
      if (!who.level().isClientSide() && who.tickCount % 20 == 0) {
         Player ты = who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), -1.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
         if (ты != null) {
            double даль = who.distanceTo(ты);
            long сейчас = who.level().getGameTime();
            if (даль > 60.0) {
               this.рядомС = -1L;
               if (!ждёт(who)) {
                  this.врозь += 20L;
               }
            } else if (this.врозь < 12000L) {
               this.врозь = 0L;
               this.рядомС = -1L;
            } else {
               if (this.рядомС < 0L) {
                  this.рядомС = сейчас;
               }

               if (даль <= 8.0 && !who.isSleeping() && !who.вОбмороке() && Sights.видитТебя(who, ты)) {
                  long минут = this.врозь / 1200L;
                  if (Remark.сказать(who, Lines.ДОЛГИЙ_ПУТЬ, null)) {
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0434\u043e\u043b\u0433\u043e \u0448\u0451\u043b \u043a \u0442\u0435\u0431\u0435 \u2014 {} \u043c\u0438\u043d \u0432\u0440\u043e\u0437\u044c, \u0434\u043e\u0448\u0451\u043b: \u0440\u0430\u0434\u0443\u044e\u0441\u044c",
                           минут
                        );
                     this.врозь = 0L;
                     this.рядомС = -1L;
                  }
               } else {
                  if (сейчас - this.рядомС > 3600L) {
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0434\u043e\u043b\u0433\u0430\u044f \u0440\u0430\u0437\u043b\u0443\u043a\u0430 \u2014 \u043f\u0440\u0438\u0448\u0451\u043b \u0431\u043b\u0438\u0436\u0435 {} \u0431\u043b, \u0430 \u0432\u0441\u0442\u0440\u0435\u0447\u0438 \u043d\u0435\u0442 3 \u043c\u0438\u043d: \u0437\u0430\u0431\u044b\u043b",
                           60
                        );
                     this.врозь = 0L;
                     this.рядомС = -1L;
                  }
               }
            }
         }
      }
   }

   static boolean ждёт(BoryaEntity who) {
      return who.уДома() || who.шахта().нельзяЗаТобой() || who.isSleeping();
   }

   public void save(CompoundTag tag) {
      tag.putLong("\u0420\u0430\u0437\u043b\u0443\u043a\u0430\u0412\u0440\u043e\u0437\u044c", this.врозь);
   }

   public void load(CompoundTag tag) {
      this.врозь = tag.getLongOr("\u0420\u0430\u0437\u043b\u0443\u043a\u0430\u0412\u0440\u043e\u0437\u044c", 0L);
      this.рядомС = -1L;
   }
}
