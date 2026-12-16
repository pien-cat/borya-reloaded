package net.donila.friend.task;

import java.util.Locale;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Рыба {
   public static final long МИНУТА = 1200L;
   static final long ЖДЁТ = 300L;
   private long ждётДо = -1L;
   private Рыба.Подарок подарок;
   private long взялаВ = Long.MIN_VALUE;
   private UUID взялаОт;

   public boolean дело(BoryaEntity.Подобрал п) {
      return рыба(п.что()) && п.от() != null && п.от().getUUID().equals(this.взялаОт) && п.когда() >= this.взялаВ && п.когда() - this.взялаВ <= 1200L;
   }

   public static boolean рыба(ItemStack что) {
      return что.is(Items.COD) || что.is(Items.COOKED_COD) || что.is(Items.SALMON) || что.is(Items.COOKED_SALMON) || что.is(Items.TROPICAL_FISH);
   }

   public static boolean проРыбу(Lines.Фраза фраза) {
      return фраза != null
         && !фраза.пусто()
         && фраза.текст().toLowerCase(Locale.ROOT).contains("\u0441\u043a\u043e\u043b\u044c\u043a\u043e \u0434\u0430\u0448\u044c \u0440\u044b\u0431\u044b");
   }

   public void сказал(BoryaEntity who, Lines.Фраза фраза) {
      if (проРыбу(фраза)) {
         this.ждётДо = who.level().getGameTime() + Math.round(фраза.длится() * 20.0F) + 1200L;
         this.подарок = null;
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u043a\u0430\u0437\u0430\u043b \u043f\u0440\u043e \u0440\u044b\u0431\u0443 \u2014 \u043c\u0438\u043d\u0443\u0442\u0443 \u0436\u0434\u0443 \u0440\u044b\u0431\u0443, \u0434\u043e \u0442\u0438\u043a\u0430 {}",
               this.ждётДо
            );
      }
   }

   public boolean ждёт(long сейчас) {
      return this.ждётДо >= 0L && сейчас <= this.ждётДо;
   }

   public void подобрал(BoryaEntity who, Drops.Taken взято) {
      long сейчас = who.level().getGameTime();
      if (this.ждёт(сейчас) && взято.from() != null && рыба(взято.what())) {
         this.ждётДо = -1L;
         this.взялаВ = сейчас;
         this.взялаОт = взято.from().getUUID();
         Task дело = who.tasks().current();
         if (дело instanceof Поесть еда && еда.просит()) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0440\u044b\u0431\u0430 \u2014 \u043e\u0442\u0432\u0435\u0442 \u043d\u0430 \u043f\u0440\u043e\u0441\u044c\u0431\u0443 \u0435\u0434\u044b, \u0431\u0435\u0437 \u00ab\u044f \u0432 \u0434\u0435\u043b\u0435\u00bb"
               );
         } else if (Цветы.беда(who)) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0440\u044b\u0431\u0430 \u043c\u043e\u043b\u0447\u0430, \u0431\u0435\u0434\u0430: {}",
                  дело == null ? "-" : дело.name()
               );
         } else if (дело instanceof Follow && !Цветы.свободен(who)) {
            who.eyes().выходка(9, 1.5F);
            this.подарок = new Рыба.Подарок(взято.what().copyWithCount(1), взято.from(), сейчас + 200L);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0440\u044b\u0431\u0430 \u043d\u0430 \u0445\u043e\u0434\u0443: \u0443\u043b\u044b\u0431\u043a\u0430, \u0432\u0441\u0442\u0430\u043d\u0435\u0442\u0435 \u0437\u0430 10 \u0441 \u2014 \u00ab\u044f \u0432 \u0434\u0435\u043b\u0435\u00bb"
               );
         } else if (!Цветы.свободен(who) && !(дело instanceof Grumble) && !(дело instanceof Уступает)) {
            who.eyes().выходка(9, 1.5F);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0440\u044b\u0431\u0430 \u043c\u043e\u043b\u0447\u0430, \u0437\u0430\u043d\u044f\u0442: {}",
                  дело == null ? "-" : дело.name()
               );
         } else {
            this.подарок = new Рыба.Подарок(взято.what().copyWithCount(1), взято.from(), сейчас + 300L);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0440\u044b\u0431\u0430 \u2014 \u0441\u0435\u0439\u0447\u0430\u0441 \u00ab\u044f \u0432 \u0434\u0435\u043b\u0435\u00bb"
               );
         }
      }
   }

   boolean естьПодарок(long сейчас) {
      if (this.подарок != null && сейчас > this.подарок.до()) {
         this.подарок = null;
      }

      return this.подарок != null;
   }

   Рыба.Подарок подарок() {
      return this.подарок;
   }

   void забыть() {
      this.подарок = null;
   }

   public void сброс() {
      this.ждётДо = -1L;
      this.подарок = null;
   }

   public void save(CompoundTag tag) {
      tag.putLong("\u0420\u044b\u0431\u0430\u0414\u043e", this.ждётДо);
   }

   public void load(CompoundTag tag) {
      this.ждётДо = tag.contains("\u0420\u044b\u0431\u0430\u0414\u043e") ? tag.getLongOr("\u0420\u044b\u0431\u0430\u0414\u043e", 0L) : -1L;
      this.подарок = null;
   }

   record Подарок(ItemStack что, Player от, long до) {
   }
}
