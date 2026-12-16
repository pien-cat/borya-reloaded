package net.donila.friend.task;

import net.minecraft.tags.ItemTags;
import net.donila.friend.port.Порт26;
import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

public final class ПослеСна implements Task {
   static final int RANK = 12;
   static final double БЛИЖЕ = 3.0;
   static final int ПЕШКОМ = 300;
   static final long ЖИВЁТ = 2400L;
   static final double ЗА_СПИНОЙ = 6.0;
   private Player ты;
   private int с;
   private final Посылка посылка = new Посылка();
   private int trip = -1;
   private boolean кончил;
   private boolean вРуке;

   @Override
   public String name() {
      return "\u043f\u043e\u0441\u043b\u0435 \u0441\u043d\u0430 \u0432 \u0448\u0430\u0445\u0442\u0435";
   }

   @Override
   public String doing() {
      return "\u043d\u0435\u0441\u0451\u0442 \u0442\u0435\u0431\u0435 \u043a\u0440\u043e\u0432\u0430\u0442\u044c";
   }

   @Override
   public int rank() {
      return 12;
   }

   @Override
   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else if (!who.isSleeping() && !who.вОбмороке() && who.level() instanceof ServerLevel мир) {
         Кирка к = who.кирка();
         boolean проснулся = к.проснулсяВ >= 0L && мир.getGameTime() - к.проснулсяВ <= 2400L;
         if (!проснулся && к.проснулсяВ >= 0L) {
            к.проснулсяВ = -1L;
         }

         return (к.несётКровать && естьКровать(who) || проснулся) && Кирка.ты(мир, who, 512.0) != null;
      } else {
         return false;
      }
   }

   @Override
   public void begin(BoryaEntity who) {
      this.кончил = false;
      this.с = who.tickCount;
      this.посылка.сброс();
      this.trip = -1;
      this.вРуке = false;
      if (!(who.level() instanceof ServerLevel мир)) {
         this.кончил = true;
      } else {
         Кирка var4 = who.кирка();
         this.ты = Кирка.ты(мир, who, 512.0);
         if (!var4.несётКровать) {
            var4.проснулсяВ = -1L;
            if (var4.тыБылТут || this.ты == null) {
               if (this.ты != null) {
                  Remark.сказать(who, Lines.СОН_ТЫ_ТУТ, null);
               }

               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u043e\u043d \u0432 \u0448\u0430\u0445\u0442\u0435 \u2014 \u043f\u0440\u043e\u0441\u043d\u0443\u043b\u0441\u044f, \u0442\u044b \u0440\u044f\u0434\u043e\u043c: \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u043e\u0441\u0442\u0430\u0432\u0438\u043b"
                  );
               this.кончил = true;
               return;
            }

            if (!this.снять(who, мир, var4.кроватьПослеСна)) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u043e\u043d \u0432 \u0448\u0430\u0445\u0442\u0435 \u2014 \u043f\u0440\u043e\u0441\u043d\u0443\u043b\u0441\u044f, \u0442\u0435\u0431\u044f \u043d\u0435\u0442, \u0430 \u043a\u0440\u043e\u0432\u0430\u0442\u0438 \u0443\u0436\u0435 \u043d\u0435\u0442: \u0438\u0434\u0443 \u043a \u0442\u0435\u0431\u0435"
                  );
               this.кончил = true;
               return;
            }

            var4.несётКровать = true;
         }

         this.показать(who);
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u043e\u043d \u0432 \u0448\u0430\u0445\u0442\u0435 \u2014 \u043d\u0435\u0441\u0443 \u0442\u0435\u0431\u0435 \u043a\u0440\u043e\u0432\u0430\u0442\u044c, \u0442\u044b \u0432 {} \u0431\u043b",
               String.format(Locale.ROOT, "%.0f", who.distanceTo(this.ты))
            );
         if (who.distanceTo(this.ты) > 60.0) {
            this.перенестись(who);
         }
      }
   }

   static boolean естьКровать(BoryaEntity who) {
      for (int i = 0; i < who.bag().getContainerSize(); i++) {
         if (who.bag().getItem(i).is(ItemTags.BEDS)) {
            return true;
         }
      }

      return false;
   }

   static BlockPos изголовье(BlockPos где, BlockState s) {
      return s.getValue(BedBlock.PART) == BedPart.HEAD ? где.immutable() : где.relative(s.getValue(BedBlock.FACING)).immutable();
   }

   private boolean снять(BoryaEntity who, ServerLevel мир, BlockPos где) {
      if (где != null && мир.getBlockState(где).getBlock() instanceof BedBlock) {
         BlockState s = мир.getBlockState(где);
         BlockPos голова = изголовье(где, s);
         BlockState г = мир.getBlockState(голова);
         if (г.getBlock() instanceof BedBlock && !голова.equals(who.кровать().где())) {
            ItemStack кровать = new ItemStack(г.getBlock());
            if (who.bag() instanceof SimpleContainer мешок && мешок.canAddItem(кровать)) {
               BlockPos ноги = голова.relative(г.getValue(BedBlock.FACING).getOpposite());
               BlockState н = мир.getBlockState(ноги);
               Порт26.swing(who, InteractionHand.MAIN_HAND);
               мир.destroyBlock(голова, false, who);
               if (н.getBlock() instanceof BedBlock) {
                  мир.levelEvent(2001, ноги, Block.getId(н));
                  if (мир.getBlockState(ноги).getBlock() instanceof BedBlock) {
                     мир.removeBlock(ноги, false);
                  }
               }

               мешок.addItem(кровать);
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u043e\u043d \u0432 \u0448\u0430\u0445\u0442\u0435 \u2014 \u0441\u043d\u044f\u043b \u043a\u0440\u043e\u0432\u0430\u0442\u044c {}, \u043d\u0435\u0441\u0443 \u0442\u0435\u0431\u0435",
                     голова.toShortString()
                  );
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void показать(BoryaEntity who) {
      for (int i = 0; i < who.bag().getContainerSize(); i++) {
         ItemStack s = who.bag().getItem(i);
         if (s.is(ItemTags.BEDS)) {
            who.setItemSlot(EquipmentSlot.OFFHAND, s.copyWithCount(1));
            who.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
            this.вРуке = true;
            return;
         }
      }
   }

   private void убрать(BoryaEntity who) {
      if (this.вРуке && who.getOffhandItem().is(ItemTags.BEDS)) {
         who.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
         who.setDropChance(EquipmentSlot.OFFHAND, 0.085F);
      }

      this.вРуке = false;
   }

   @Override
   public void tick(BoryaEntity who) {
      if (!this.кончил && this.ты != null) {
         if (!this.ты.isAlive()) {
            this.кончил = true;
         } else if (who.distanceTo(this.ты) <= 3.0) {
            who.stop();
            Gaze.at(who, this.ты.getEyePosition());
            Remark.сказать(who, Lines.СОН_ТЫ_НЕДАЛЕКО, null);
            this.кинуть(who);
         } else if (who.tickCount - this.с <= 300 && !(who.distanceTo(this.ты) > 60.0) || !this.перенестись(who)) {
            if (this.посылка.пора(who, this.ты.position(), 2.0)) {
               BlockPos к = Spots.near(who.level(), Spots.of(who.level()), this.ты.blockPosition(), 1, 2, 2, 2, who.blockPosition(), who.getBbHeight());
               this.посылка.кТебе(who, к != null ? к : this.ты.blockPosition(), this.ты.position(), 2.0);
               this.trip = who.trip();
            }
         }
      }
   }

   private boolean перенестись(BoryaEntity who) {
      if (!Teleport.заСпину(who, this.ты, 6.0) && !Teleport.поближе(who, this.ты)) {
         return false;
      } else {
         Gaze.at(who, this.ты.getEyePosition());
         Remark.сказать(who, Lines.СОН_ОДИН_ДАЛЕКО, null);
         this.кинуть(who);
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u043e\u043d \u0432 \u0448\u0430\u0445\u0442\u0435 \u2014 \u043f\u0440\u043e\u0441\u043d\u0443\u043b\u0441\u044f \u043e\u0434\u0438\u043d, \u0442\u044b \u0434\u0430\u043b\u0435\u043a\u043e: \u043f\u0435\u0440\u0435\u043d\u0451\u0441\u0441\u044f \u043a \u0442\u0435\u0431\u0435 \u0441 \u043a\u0440\u043e\u0432\u0430\u0442\u044c\u044e"
            );
         return true;
      }
   }

   private void кинуть(BoryaEntity who) {
      this.убрать(who);

      for (int i = 0; i < who.bag().getContainerSize(); i++) {
         ItemStack s = who.bag().getItem(i);
         if (s.is(ItemTags.BEDS)) {
            ItemStack одна = s.split(1);
            who.bag().setItem(i, s.isEmpty() ? ItemStack.EMPTY : s);
            ItemEntity лежит = Toss.подНоги(who, одна, this.ты.position());
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u043e\u043d \u0432 \u0448\u0430\u0445\u0442\u0435 \u2014 \u043a\u0438\u043d\u0443\u043b \u0442\u0435\u0431\u0435 \u043a\u0440\u043e\u0432\u0430\u0442\u044c {}",
                  лежит == null ? "(\u043d\u0435 \u0432\u044b\u0448\u043b\u043e)" : лежит.blockPosition().toShortString()
               );
            break;
         }
      }

      who.кирка().несётКровать = false;
      this.кончил = true;
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   @Override
   public void end(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      this.убрать(who);
      Gaze.отпустить(who, this.ты != null ? this.ты.getEyePosition() : null);
      this.ты = null;
      this.trip = -1;
   }
}
