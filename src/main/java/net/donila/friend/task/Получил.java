package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class Получил implements Task {
   static final int RANK = 11;
   static final int СМОТРЕТЬ = 10;
   static final int ДОВЕРНУТЬСЯ = 12;
   static final int ЖДЁТ = 60;
   private static final float ВЫПАДЕТ = 0.085F;
   private Получил.Шаг шаг = Получил.Шаг.СМОТРИТ;
   private Player ты;
   private Vec3 рука;
   private int взялВ;
   private int смотритС;
   private boolean кончил;

   static boolean можно(BoryaEntity who) {
      return Цветы.свободен(who) || Follow.самСтоит(who) || who.tasks().current() instanceof Wood || who.tasks().current() instanceof Получил;
   }

   @Override
   public String name() {
      return "\u043f\u043e\u043b\u0443\u0447\u0438\u043b";
   }

   @Override
   public int rank() {
      return 11;
   }

   @Override
   public String doing() {
      return this.шаг == Получил.Шаг.СМОТРИТ
         ? "\u0441\u043c\u043e\u0442\u0440\u0438\u0442, \u0447\u0442\u043e \u0434\u0430\u043b\u0438"
         : "\u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0441\u043f\u0430\u0441\u0438\u0431\u043e";
   }

   @Override
   public boolean claims(BoryaEntity who) {
      Снаряжение.Получено дали = who.снаряжение().получено();
      if (дали == null) {
         return false;
      } else if (who.level().getGameTime() - дали.когда() > 60L) {
         who.снаряжение().забытьПолученное();
         who.ответить(дали.вид(), дали.от(), дали.метки());
         return false;
      } else {
         return можно(who) && !who.bubble().говорит();
      }
   }

   @Override
   public void begin(BoryaEntity who) {
      Снаряжение.Получено дали = who.снаряжение().получено();
      this.шаг = Получил.Шаг.СМОТРИТ;
      this.кончил = дали == null;
      this.ты = null;
      this.рука = null;
      if (дали != null) {
         who.stop();
         this.ты = дали.от();
         this.взялВ = who.tickCount;
         this.смотритС = -1;
         who.setItemSlot(EquipmentSlot.OFFHAND, дали.что().copyWithCount(1));
         who.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
         this.рука = гдеРука(who);
         who.eyes().смотреть(this.рука, false);
      }
   }

   private static Vec3 гдеРука(BoryaEntity who) {
      float угол = who.yBodyRot * (float) (Math.PI / 180.0);
      double вперёд = 0.55;
      double влево = 0.3;
      return new Vec3(
         who.getX() - Mth.sin(угол) * вперёд + Mth.cos(угол) * влево,
         who.getY() + who.getBbHeight() * 0.58,
         who.getZ() + Mth.cos(угол) * вперёд + Mth.sin(угол) * влево
      );
   }

   @Override
   public void tick(BoryaEntity who) {
      if (this.шаг == Получил.Шаг.ГОВОРИТ) {
         if (this.ты != null) {
            Gaze.глазами(who, this.ты);
         }
      } else {
         if (this.смотритС < 0) {
            if (!who.eyes().наЦели() && who.tickCount - this.взялВ < 12) {
               return;
            }

            this.смотритС = who.tickCount;
         }

         if (who.tickCount - this.смотритС >= 10) {
            this.сказать(who);
         }
      }
   }

   private void сказать(BoryaEntity who) {
      Снаряжение.Получено дали = who.снаряжение().получено();
      who.снаряжение().забытьПолученное();
      if (дали == null) {
         this.кончил = true;
      } else {
         if (this.ты != null) {
            who.eyes().смотреть(this.ты);
         }

         if (!Remark.сказать(who, дали.вид(), this, дали.метки())) {
            this.кончил = true;
         } else {
            this.шаг = Получил.Шаг.ГОВОРИТ;
         }
      }
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.кончил || this.шаг == Получил.Шаг.ГОВОРИТ && !who.bubble().моя(this);
   }

   @Override
   public void end(BoryaEntity who) {
      убратьИзРуки(who);
      Gaze.отпустить(who, this.рука);
      Gaze.отпустить(who, this.ты);
      this.ты = null;
      this.рука = null;
   }

   public static void убратьИзРуки(BoryaEntity who) {
      ItemStack в = who.getOffhandItem();
      if (в.is(ItemTags.SWORDS) || в.is(ItemTags.AXES) || Инструменты.род(в) != null) {
         who.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
         who.setDropChance(EquipmentSlot.OFFHAND, 0.085F);
      }
   }

   private static enum Шаг {
      СМОТРИТ,
      ГОВОРИТ;
   }
}
