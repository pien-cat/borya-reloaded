package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class Мастерская {
   static final int СТУКОВ = 3;
   static final int МЕЖДУ = 7;
   static final int ПОКАЗ = 20;
   static final int ФРАЗА_ЖДЁТ = 200;
   static final double ВПЛОТНУЮ = 2.0;
   static final int ДОЙТИ = 1200;
   private final BlockPos верстак;
   private final ArrayDeque<ДеревянныеВещи.Изделие> очередь;
   final List<ДеревянныеВещи.Изделие> сделал = new ArrayList<>();
   private Мастерская.Шаг шаг = Мастерская.Шаг.ИДТИ;
   private int тиков;
   private int стуков;
   private boolean показывает;
   private ItemStack былоВЛевой = ItemStack.EMPTY;
   private ItemStack сделанная = ItemStack.EMPTY;
   private int trip = -1;
   private BlockPos послан;
   private long идтиНеРаньше;
   private long дойтиДо = -1L;
   private int неВышло;
   String почему = "";
   private Object фраза;
   private int фразуЖдёт;
   private Vec3 рука;
   boolean безФразы;

   Мастерская(BlockPos верстак, List<? extends ДеревянныеВещи.Изделие> что) {
      this.верстак = верстак.immutable();
      this.очередь = new ArrayDeque<>(что);
   }

   BlockPos верстак() {
      return this.верстак;
   }

   ДеревянныеВещи.Изделие сейчас() {
      return this.очередь.peek();
   }

   ItemStack мастерит() {
      ДеревянныеВещи.Изделие з = this.очередь.peek();
      return з == null ? ItemStack.EMPTY : new ItemStack(з.предмет());
   }

   Мастерская.Шаг шаг() {
      return this.шаг;
   }

   boolean тик(BoryaEntity who, ServerLevel мир, Object чья) {
      if (this.шаг != Мастерская.Шаг.ГОТОВО && this.шаг != Мастерская.Шаг.НЕ_ВЫШЛО) {
         if (!мир.getBlockState(this.верстак).is(Blocks.CRAFTING_TABLE)) {
            return this.неВышло(who, "\u0432\u0435\u0440\u0441\u0442\u0430\u043a\u0430 \u043d\u0435\u0442");
         } else if (who.отвечает()) {
            return false;
         } else {
            Vec3 центр = Vec3.atCenterOf(this.верстак);
            switch (this.шаг) {
               case ИДТИ:
                  if (this.дойтиДо < 0L) {
                     this.дойтиДо = мир.getGameTime() + 1200L;
                  }

                  if (this.подойти(who, мир)) {
                     if (this.trip >= 0 && who.trip() == this.trip) {
                        who.stop();
                     }

                     this.trip = -1;
                     this.шаг = Мастерская.Шаг.ПОВЕРНУТЬСЯ;
                     this.тиков = 0;
                  } else if (this.неВышло >= 3 || мир.getGameTime() > this.дойтиДо) {
                     return this.неВышло(who, "\u043d\u0435 \u0434\u043e\u0448\u0451\u043b \u0434\u043e \u0432\u0435\u0440\u0441\u0442\u0430\u043a\u0430");
                  }
                  break;
               case ПОВЕРНУТЬСЯ:
                  Gaze.глазами(who, центр);
                  if (++this.тиков >= 6 && (Gaze.вбокДо(who, центр) <= 15.0 || this.тиков >= 30)) {
                     this.шаг = Мастерская.Шаг.СТУЧАТЬ;
                     this.тиков = 0;
                     this.стуков = 0;
                  }
                  break;
               case СТУЧАТЬ:
                  Gaze.глазами(who, центр);
                  if (this.тиков % 7 == 0 && this.стуков < 3) {
                     Порт26.swing(who, InteractionHand.MAIN_HAND);
                     мир.playSound(null, this.верстак, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.7F, 0.85F + who.getRandom().nextFloat() * 0.2F);
                     this.стуков++;
                  }

                  this.тиков++;
                  if (this.стуков >= 3 && this.тиков >= 21) {
                     ДеревянныеВещи.Изделие в = this.очередь.peek();
                     ItemStack вещь = в instanceof ДеревянныеВещи.Заказ заказ
                        ? ДеревянныеВещи.сделать(who, мир, заказ)
                        : ЖелезныеВещи.сделать(who, мир, (ЖелезныеВещи.Доспех)в);
                     if (вещь.isEmpty()) {
                        return this.неВышло(
                           who,
                           (
                                 в.ступень() == ДеревянныеВещи.Ступень.ЖЕЛЕЗО
                                    ? "\u043d\u0435 \u0445\u0432\u0430\u0442\u0438\u043b\u043e \u0441\u043b\u0438\u0442\u043a\u043e\u0432, \u043f\u0430\u043b\u043e\u043a \u0438\u043b\u0438 \u0434\u043e\u0441\u043e\u043a \u043d\u0430 "
                                    : (
                                       в.ступень() == ДеревянныеВещи.Ступень.КАМЕНЬ
                                          ? "\u043d\u0435 \u0445\u0432\u0430\u0442\u0438\u043b\u043e \u043a\u0430\u043c\u043d\u044f \u0438\u043b\u0438 \u043f\u0430\u043b\u043e\u043a \u043d\u0430 "
                                          : "\u043d\u0435 \u0445\u0432\u0430\u0442\u0438\u043b\u043e \u0434\u0435\u0440\u0435\u0432\u0430 \u043d\u0430 "
                                    )
                              )
                              + в.имя()
                        );
                     }

                     who.запасЖелеза().пересчитать();
                     this.показать(who, вещь);
                     this.сделанная = вещь.copy();
                     ItemStack остаток = who.stow(вещь);
                     if (!остаток.isEmpty()) {
                        Порт26.spawnAtLocation(who, остаток);
                     }

                     мир.playSound(null, who.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 1.5F);
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0441\u0434\u0435\u043b\u0430\u043b {} \u0443 \u0432\u0435\u0440\u0441\u0442\u0430\u043a\u0430 {}",
                           в.имя(),
                           this.верстак.toShortString()
                        );
                     this.фраза = null;
                     this.фразуЖдёт = 0;
                     if (!this.безФразы && ДеревянныеВещи.тыРядом(who) != null) {
                        Object знак = new Object();
                        List<Identifier> все = List.of(Lines.ИНСТР_СДЕЛАЛ, Lines.КАМЕНЬ_СДЕЛАЛ, Lines.ЖЕЛЕЗО_СДЕЛАЛ);
                        Identifier вид = в.ступень() == ДеревянныеВещи.Ступень.ЖЕЛЕЗО
                           ? Lines.ЖЕЛЕЗО_СДЕЛАЛ
                           : (в.ступень() == ДеревянныеВещи.Ступень.КАМЕНЬ ? Lines.КАМЕНЬ_СДЕЛАЛ : Lines.ИНСТР_СДЕЛАЛ);
                        long t = мир.getGameTime();
                        boolean можно = все.stream().allMatch(дx -> дx.equals(вид) || who.said().можно(дx, t));
                        if (можно && Remark.сказать(who, вид, знак, Set.of(), Set.of(), Map.of("\u0432\u0435\u0449\u044c", в.имя()))) {
                           this.фраза = знак;

                           for (Identifier д : все) {
                              if (!д.equals(вид)) {
                                 who.said().было(д, t);
                              }
                           }
                        }
                     }

                     this.рука = УчитсяКопать.гдеРука(who);
                     this.шаг = Мастерская.Шаг.ПОКАЗАТЬ;
                     this.тиков = 0;
                  }
                  break;
               case ПОКАЗАТЬ:
                  who.eyes().смотреть(this.рука, false);
                  this.тиков++;
                  boolean говорит = this.фраза != null && who.bubble().моя(this.фраза);
                  if (говорит && who.bubble().чья() != this.фраза && ++this.фразуЖдёт >= 200) {
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0444\u0440\u0430\u0437\u0430 \u043f\u0440\u043e {} \u043d\u0435 \u0434\u043e\u0436\u0434\u0430\u043b\u0430\u0441\u044c \u043e\u0447\u0435\u0440\u0435\u0434\u0438 \u0437\u0430 {} \u0441: \u043d\u0435 \u0433\u043e\u0432\u043e\u0440\u044e",
                           this.очередь.peek().имя(),
                           10
                        );
                     this.фразуПрочь(who);
                     говорит = false;
                  }

                  if (this.тиков >= 20 && !говорит) {
                     this.фраза = null;
                     this.убратьПоказ(who);
                     вЛапуЛучшую(who, this.сделанная);
                     if (this.очередь.peek() instanceof ЖелезныеВещи.Доспех) {
                        Снаряжение.надеть(who);
                     }

                     this.сделанная = ItemStack.EMPTY;
                     this.сделал.add(this.очередь.poll());
                     if (this.очередь.isEmpty()) {
                        this.отпуститьВзгляд(who);
                        this.шаг = Мастерская.Шаг.ГОТОВО;
                        return true;
                     }

                     this.шаг = Мастерская.Шаг.СТУЧАТЬ;
                     this.тиков = 0;
                     this.стуков = 0;
                  }
            }

            return false;
         }
      } else {
         return true;
      }
   }

   private boolean неВышло(BoryaEntity who, String почему) {
      this.почему = почему;
      this.шаг = Мастерская.Шаг.НЕ_ВЫШЛО;
      this.фразуПрочь(who);
      this.убратьПоказ(who);
      this.отпуститьВзгляд(who);
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0437\u0430 \u0432\u0435\u0440\u0441\u0442\u0430\u043a\u043e\u043c \u043d\u0435 \u0432\u044b\u0448\u043b\u043e: {}",
            почему
         );
      return true;
   }

   private static void вЛапуЛучшую(BoryaEntity who, ItemStack сделал) {
      ItemStack вЛапе = who.getMainHandItem();
      int ячейка = МешокБори.своя(сделал);
      if (!сделал.isEmpty()
         && !вЛапе.isEmpty()
         && ячейка >= 0
         && МешокБори.своя(вЛапе) == ячейка
         && МешокБори.весИнструмента(сделал) > МешокБори.весИнструмента(вЛапе)) {
         Container мешок = who.bag();

         for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (ItemStack.isSameItemSameComponents(s, сделал)) {
               мешок.setItem(i, вЛапе);
               who.setItemInHand(InteractionHand.MAIN_HAND, s);
               who.setDropChance(EquipmentSlot.MAINHAND, 2.0F);
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 {} \u0432 \u043b\u0430\u043f\u0443 \u0432\u043c\u0435\u0441\u0442\u043e {}",
                     s.getHoverName().getString(),
                     вЛапе.getHoverName().getString()
                  );
               return;
            }
         }
      }
   }

   private void показать(BoryaEntity who, ItemStack вещь) {
      if (!this.показывает) {
         this.былоВЛевой = who.getOffhandItem().copy();
      }

      who.setItemSlot(EquipmentSlot.OFFHAND, вещь.copyWithCount(1));
      who.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
      who.показывать(true);
      this.показывает = true;
   }

   void убратьПоказ(BoryaEntity who) {
      if (this.показывает) {
         this.показывает = false;
         who.показывать(false);
         who.setItemSlot(EquipmentSlot.OFFHAND, this.былоВЛевой);
         who.setDropChance(EquipmentSlot.OFFHAND, 0.085F);
         this.былоВЛевой = ItemStack.EMPTY;
      }
   }

   private void фразуПрочь(BoryaEntity who) {
      if (this.фраза != null && who.bubble().моя(this.фраза) && who.bubble().чья() != this.фраза) {
         who.bubble().оборвать(this.фраза);
      }

      this.фраза = null;
   }

   private void отпуститьВзгляд(BoryaEntity who) {
      Gaze.отпустить(who, this.рука);
      Gaze.отпустить(who, Vec3.atCenterOf(this.верстак));
      this.рука = null;
   }

   void бросить(BoryaEntity who) {
      this.фразуПрочь(who);
      this.убратьПоказ(who);
      this.отпуститьВзгляд(who);
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      this.trip = -1;
   }

   private boolean подойти(BoryaEntity who, ServerLevel мир) {
      double dx = who.getX() - (this.верстак.getX() + 0.5);
      double dz = who.getZ() - (this.верстак.getZ() + 0.5);
      if (Math.hypot(dx, dz) <= 2.0 && Math.abs(who.getY() - this.верстак.getY()) < 2.5) {
         return true;
      } else {
         long сейчас = мир.getGameTime();
         boolean идёт = this.trip >= 0 && who.trip() == this.trip;
         if (!идёт && сейчас >= this.идтиНеРаньше) {
            BlockPos куда = ДеревянныеВещи.гдеВстать(мир, who, this.верстак);
            if (куда != null && who.sendTo(куда)) {
               this.trip = who.trip();
               this.послан = куда;
            } else {
               this.неВышло++;
            }

            this.идтиНеРаньше = сейчас + 20L;
         }

         return false;
      }
   }

   static enum Шаг {
      ИДТИ,
      ПОВЕРНУТЬСЯ,
      СТУЧАТЬ,
      ПОКАЗАТЬ,
      ГОТОВО,
      НЕ_ВЫШЛО;
   }
}
