package net.donila.friend.task;

import net.minecraft.world.item.ToolMaterial;
import net.donila.friend.port.Вещь26;
import net.donila.friend.port.Порт26;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.ОкноШахты;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class УчитсяКопать implements Task {
   static final int RANK = 12;
   static final int СМОТРЕТЬ = 15;
   static final int ДОЛЬШЕ = 600;
   private УчитсяКопать.Шаг шаг = УчитсяКопать.Шаг.ДОСТАЁТ;
   private Player ты;
   private int с;
   private boolean кончил;
   private boolean научился;
   private boolean окно;
   private Vec3 рука;
   public static volatile int эффектов;

   @Override
   public String name() {
      return "\u0443\u0447\u0438\u0442\u0441\u044f \u043a\u043e\u043f\u0430\u0442\u044c";
   }

   @Override
   public String doing() {
      return this.шаг == УчитсяКопать.Шаг.ДОСТАЁТ
         ? "\u0434\u043e\u0441\u0442\u0430\u0451\u0442 \u043a\u0438\u0440\u043a\u0443 \u0445\u043e\u0437\u044f\u0439\u043a\u0438"
         : "\u043d\u0430\u0443\u0447\u0438\u043b\u0441\u044f \u043a\u043e\u043f\u0430\u0442\u044c";
   }

   @Override
   public int rank() {
      return 12;
   }

   @Override
   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else if (Кирка.пораУчиться() && who.level() instanceof ServerLevel мир) {
         Player var4 = Кирка.ты(мир, who, 20.0);
         return Кирка.вместе(мир, who, var4) && ПодЗемлёй.свободен(who) && !who.bubble().говорит() && who.onGround() && !who.isInWater();
      } else {
         return false;
      }
   }

   @Override
   public void begin(BoryaEntity who) {
      this.шаг = УчитсяКопать.Шаг.ДОСТАЁТ;
      this.с = who.tickCount;
      this.кончил = false;
      this.научился = false;
      this.окно = false;
      this.ты = who.level() instanceof ServerLevel мир ? Кирка.ты(мир, who, 28.0) : null;
      who.stop();
      ItemStack кирка = найтиКирку(who);
      if (!кирка.isEmpty()) {
         ItemStack вПравой = who.getMainHandItem();
         if (!вПравой.isEmpty() && who.bag() instanceof SimpleContainer мешок) {
            ItemStack не = мешок.addItem(вПравой.copy());
            who.setItemInHand(InteractionHand.MAIN_HAND, не.isEmpty() ? ItemStack.EMPTY : не);
         }

         who.setItemSlot(EquipmentSlot.OFFHAND, кирка.copyWithCount(1));
         who.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
         who.показывать(true);
      }

      this.рука = гдеРука(who);
      who.eyes().смотреть(this.рука, false);
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0443\u0447\u0451\u0431\u0430 \u043a\u0438\u0440\u043a\u0435 \u2014 \u0434\u043e\u0441\u0442\u0430\u044e \u043a\u0438\u0440\u043a\u0443 {}",
            кирка.isEmpty() ? "(\u043a\u0438\u0440\u043a\u0438 \u043d\u0435\u0442)" : кирка.getHoverName().getString()
         );
   }

   static ItemStack найтиКирку(BoryaEntity who) {
      ItemStack люба = ItemStack.EMPTY;
      if (КиркаХозяйки.она(who.getMainHandItem())) {
         return who.getMainHandItem();
      } else {
         if (Вещь26.кирка(who.getMainHandItem())) {
            люба = who.getMainHandItem();
         }

         for (int i = 0; i < who.bag().getContainerSize(); i++) {
            ItemStack s = who.bag().getItem(i);
            if (КиркаХозяйки.она(s)) {
               return s;
            }

            if (люба.isEmpty() && Вещь26.кирка(s)) {
               люба = s;
            }
         }

         return люба;
      }
   }

   static Vec3 гдеРука(BoryaEntity who) {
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
      if (!this.кончил) {
         if (who.tickCount - this.с > 600) {
            this.кончил = true;
         } else {
            who.eyes().смотреть(this.рука, false);
            if (this.шаг == УчитсяКопать.Шаг.ДОСТАЁТ) {
               if (who.tickCount - this.с >= 15) {
                  this.научиться(who);
               }
            } else {
               if (!who.bubble().моя(this)) {
                  this.открытьОкно(who);
                  this.кончил = true;
               }
            }
         }
      }
   }

   private void научиться(BoryaEntity who) {
      this.шаг = УчитсяКопать.Шаг.ГОВОРИТ;
      if (!Кирка.умеет()) {
         if (MineProgress.показСтенки() == null || MineProgress.показУзлы() == null) {
            MineProgress.показать(List.of(), List.of("\u043a1"));
         }

         MineProgress.плюсУровень();
         if (this.ты instanceof ServerPlayer игрок && ServerPlayNetworking.canSend(игрок, ОкноШахты.TYPE)) {
            MineProgress.ждатьПервоеКопание();
         }
      }

      this.научился = true;
      if (who.level() instanceof ServerLevel мир) {
         мир.sendParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
      }

      who.показалУровень();
      if (this.ты != null) {
         this.ты.sendOverlayMessage(Component.translatable("mcfriend.mine.level", MineProgress.уровень()));
         Порт26.playNotifySound(this.ты, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
         Порт26.playNotifySound(this.ты, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 1.0F);
         this.ты.sendSystemMessage(Component.translatable("mcfriend.mine.learned").withStyle(ChatFormatting.GREEN));
      }

      эффектов++;
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0443\u0447\u0451\u0431\u0430 \u043a\u0438\u0440\u043a\u0435 \u2014 \u043a\u0430\u043a \u043d\u043e\u0432\u044b\u0439 \u0443\u0440\u043e\u0432\u0435\u043d\u044c: \u0438\u0441\u043a\u0440\u044b, \u0437\u0432\u0443\u043a, \u0441\u0442\u0440\u043e\u043a\u0430 \u00ab\u0443\u0440\u043e\u0432\u0435\u043d\u044c \u0448\u0430\u0445\u0442\u044b {}\u00bb, \u0437\u0435\u043b\u0451\u043d\u0430\u044f \u043d\u0430\u0434\u043f\u0438\u0441\u044c",
            MineProgress.уровень()
         );
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0443\u0447\u0451\u0431\u0430 \u043a\u0438\u0440\u043a\u0435 \u2014 \u043d\u0430\u0443\u0447\u0438\u043b\u0441\u044f \u043a\u043e\u043f\u0430\u0442\u044c: \u00ab\u0414\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u0430\u044f \u043a\u0438\u0440\u043a\u0430\u00bb \u043e\u0442\u043a\u0440\u044b\u0442\u0430, \u0443\u0440\u043e\u0432\u0435\u043d\u044c \u0448\u0430\u0445\u0442\u044b {}, \u0432\u043c\u0435\u0441\u0442\u0435 {} \u043c\u0438\u043d, \u0440\u0443\u0434\u044b {}",
            new Object[]{MineProgress.уровень(), MineProgress.вместеВШахте() / 1200L, MineProgress.рудыУчёбы()}
         );
      if (!Remark.сказать(who, Lines.ШАХТА_НАУЧИЛСЯ, this)) {
         this.открытьОкно(who);
         this.кончил = true;
      }
   }

   private void открытьОкно(BoryaEntity who) {
      if (!this.окно) {
         this.окно = true;
         who.кирка().окноЖдёт = false;
         послатьОкно(this.ты);
      }
   }

   static void послатьОкно(Player ты) {
      if (ты instanceof ServerPlayer игрок && ServerPlayNetworking.canSend(игрок, ОкноШахты.TYPE)) {
         ServerPlayNetworking.send(игрок, new ОкноШахты());
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0443\u0447\u0451\u0431\u0430 \u043a\u0438\u0440\u043a\u0435 \u2014 \u043e\u043a\u043d\u043e \u0448\u0430\u0445\u0442\u044b \u0443 \u0442\u0435\u0431\u044f"
            );
      }
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   @Override
   public void end(BoryaEntity who) {
      who.показывать(false);
      Получил.убратьИзРуки(who);
      who.инструментДля(Blocks.COAL_ORE.defaultBlockState());
      Gaze.отпустить(who, this.рука);
      if (this.научился && !this.окно) {
         who.кирка().окноЖдёт = true;
      }

      this.ты = null;
      this.рука = null;
   }

   private static enum Шаг {
      ДОСТАЁТ,
      ГОВОРИТ;
   }
}
