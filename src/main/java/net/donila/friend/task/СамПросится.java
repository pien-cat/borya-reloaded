package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Появление;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.wheel.Wheel;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;

public final class СамПросится {
   static final double РЯДОМ = 16.0;
   static final long ДЕНЬ_С = 1000L;
   static final long ДЕНЬ_ДО = 11000L;
   private static final boolean НА_СТЕНДЕ = System.getProperty("fabric-api.gametest") != null;
   static final int ТОЛЬКО_ПОЯВИЛСЯ = 40;
   private long деньЖребия = -1L;
   private boolean хочетВШахту;
   private boolean просится;
   private boolean ждётОтвета;
   private long ждётОтветаС = -1L;
   private long деньВШахте = -1L;
   static final double ДРАЛИСЬ_РЯДОМ = 32.0;
   private long ночьЖребия = -1L;
   private boolean хочетДраться;
   private boolean проситсяДраться;
   private long ночьПросьбы = -1L;
   private long ночьДраки = -1L;
   static final int ОПОВЕЩЕНИЙ = 6;
   private int оповещений;
   private String оповещение = "";

   public int оповещений() {
      return this.оповещений;
   }

   public String оповещение() {
      return this.оповещение;
   }

   void оповестить(BoryaEntity who, Player ты, String какое) {
      if (ты instanceof ServerPlayer игрок) {
         int n = 1 + who.getRandom().nextInt(6);
         if (("mcfriend.ask." + какое + "." + n).equals(this.оповещение)) {
            n = n % 6 + 1;
         }

         this.оповещение = "mcfriend.ask." + какое + "." + n;
         this.оповещений++;
         игрок.sendSystemMessage(Component.translatable(this.оповещение, Component.keybind("key.mcfriend.wheel")).withStyle(ChatFormatting.GREEN));
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u043e\u043f\u043e\u0432\u0435\u0449\u0435\u043d\u0438\u0435 \u0442\u0435\u0431\u0435 \u0432 \u0447\u0430\u0442 \u2014 {}",
               this.оповещение
            );
      }
   }

   static long день(ServerLevel мир) {
      return мир.getOverworldClockTime() / 24000L;
   }

   void tick(BoryaEntity who, boolean вместеВШахте) {
      if (who.level() instanceof ServerLevel мир) {
         if (вместеВШахте) {
            this.деньВШахте = день(мир);
         }

         if (Sleep.ночь(мир)
            && who.tasks().current() instanceof Fight
            && this.ночьДраки != день(мир)
            && who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), 32.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive()) != null) {
            this.ночьДраки = день(мир);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u043d\u043e\u0447\u044c\u044e \u0434\u0435\u0440\u0443\u0441\u044c, \u0430 \u0442\u044b \u0440\u044f\u0434\u043e\u043c \u2014 \u0434\u0440\u0430\u043b\u0438\u0441\u044c \u0432\u043c\u0435\u0441\u0442\u0435: \u044d\u0442\u043e\u0439 \u0438 \u0441\u043b\u0435\u0434\u0443\u044e\u0449\u0435\u0439 \u043d\u043e\u0447\u044c\u044e \u0442\u0440\u0435\u043d\u0438\u0440\u043e\u0432\u0430\u0442\u044c\u0441\u044f \u043d\u0435 \u043f\u0440\u043e\u0448\u0443\u0441\u044c"
               );
         }
      }
   }

   public boolean проситсяДраться() {
      return this.проситсяДраться;
   }

   boolean пораДраться(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир && who.tickCount >= 40 && OpenSkills.бой() && !FightProgress.взят("\u043c3") && Sleep.ночь(мир)) {
         long ночь = день(мир);
         if (this.ночьЖребия != ночь) {
            this.ночьЖребия = ночь;
            this.хочетДраться = !НА_СТЕНДЕ && who.getRandom().nextBoolean();
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0436\u0440\u0435\u0431\u0438\u0439 \u043d\u043e\u0447\u0438 {} \u2014 \u0442\u0440\u0435\u043d\u0438\u0440\u043e\u0432\u0430\u0442\u044c\u0441\u044f \u0434\u0440\u0430\u0442\u044c\u0441\u044f {}",
                  ночь,
                  this.хочетДраться ? "\u043f\u043e\u043f\u0440\u043e\u0448\u0443\u0441\u044c" : "\u043d\u0435 \u043f\u0440\u043e\u0448\u0443\u0441\u044c"
               );
         }

         if (!this.хочетДраться || this.ночьДраки >= 0L && this.ночьДраки >= ночь - 1L) {
            return false;
         } else if (!who.isSleeping()
            && !who.вОбмороке()
            && !who.погиб()
            && !who.ordered()
            && безДела(who)
            && !(who.meters().value("\u0441\u044b\u0442\u043e\u0441\u0442\u044c") < 5.0)
            && !Tiredness.устал(who)
            && !who.шахта().нельзяЗаТобой()
            && !who.шахта().заперта()
            && !Wheel.ждётОтвета(who)) {
            Player ты = тыРядом(who);
            return ты != null && !Where.подЗемлёй(мир, who.blockPosition()) && !Where.подЗемлёй(мир, ты.blockPosition());
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   void началНочью() {
      this.проситсяДраться = true;
   }

   void попросилсяНочью(BoryaEntity who) {
      this.проситсяДраться = false;
      this.хочетДраться = false;
      if (who.level() instanceof ServerLevel мир) {
         this.ночьПросьбы = день(мир);
      }
   }

   void неПопросилсяНочью(BoryaEntity who, String почему) {
      this.проситсяДраться = false;
      this.хочетДраться = false;
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0448\u0451\u043b \u043f\u0440\u043e\u0441\u0438\u0442\u044c\u0441\u044f \u0442\u0440\u0435\u043d\u0438\u0440\u043e\u0432\u0430\u0442\u044c\u0441\u044f \u2014 {}: \u044d\u0442\u043e\u0439 \u043d\u043e\u0447\u044c\u044e \u043d\u0435 \u043f\u0440\u043e\u0448\u0443\u0441\u044c",
            почему
         );
   }

   void проситьНочьюСнова() {
      this.проситсяДраться = false;
   }

   public boolean тренировочнаяНочь(BoryaEntity who) {
      return this.ночьПросьбы >= 0L && who.level() instanceof ServerLevel мир && this.ночьПросьбы == день(мир) && Sleep.ночь(мир);
   }

   public boolean хотелДраться(BoryaEntity who) {
      return this.тренировочнаяНочь(who) && this.ночьДраки != this.ночьПросьбы;
   }

   public void жребийНочи(BoryaEntity who, boolean выпал) {
      if (who.level() instanceof ServerLevel мир) {
         this.ночьЖребия = день(мир);
         this.хочетДраться = выпал;
         this.проситсяДраться = false;
         this.ночьПросьбы = -1L;
         this.ночьДраки = -1L;
      }
   }

   public void прошлойНочьюДрались(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир) {
         this.ночьДраки = день(мир) - 1L;
      }
   }

   public boolean дралисьЭтойНочью(BoryaEntity who) {
      return this.ночьДраки >= 0L && who.level() instanceof ServerLevel мир && this.ночьДраки == день(мир);
   }

   public boolean проситсяВШахту() {
      return this.просится;
   }

   public boolean ждётОтветаВШахту() {
      return this.просится && this.ждётОтвета;
   }

   private static Player тыРядом(BoryaEntity who) {
      Player ты = who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
      return ты != null && !ты.isSleeping() ? ты : null;
   }

   private static boolean безДела(BoryaEntity who) {
      Task сейчас = who.tasks().current();
      return сейчас == null || сейчас instanceof NothingToDo || сейчас instanceof Follow за && за.стоитРядом(who);
   }

   boolean пораВШахту(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир
         && who.tickCount >= 40
         && OpenSkills.шахта()
         && !MineProgress.взят("\u0441\u0430\u043c")
         && !Появление.первыеДни(мир)) {
         long сегодня = день(мир);
         if (this.деньЖребия != сегодня) {
            this.деньЖребия = сегодня;
            this.хочетВШахту = !НА_СТЕНДЕ && who.getRandom().nextBoolean();
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0436\u0440\u0435\u0431\u0438\u0439 \u0434\u043d\u044f {} \u2014 \u0432 \u0448\u0430\u0445\u0442\u0443 \u0441\u0435\u0433\u043e\u0434\u043d\u044f {}",
                  сегодня,
                  this.хочетВШахту ? "\u043f\u043e\u043f\u0440\u043e\u0448\u0443\u0441\u044c" : "\u043d\u0435 \u043f\u0440\u043e\u0448\u0443\u0441\u044c"
               );
         }

         if (!this.хочетВШахту) {
            return false;
         } else {
            long час = мир.getOverworldClockTime() % 24000L;
            if (час < 1000L || час >= 11000L || this.деньВШахте >= сегодня - 1L && this.деньВШахте >= 0L) {
               return false;
            } else if (!who.isSleeping()
               && !who.вОбмороке()
               && !who.погиб()
               && !who.ordered()
               && безДела(who)
               && !who.погода().снаружиДождь()
               && !(who.meters().value("\u0441\u044b\u0442\u043e\u0441\u0442\u044c") < 5.0)
               && !Tiredness.шагом(who)
               && !who.шахта().нельзяЗаТобой()
               && !who.шахта().заперта()
               && !Wheel.ждётОтвета(who)) {
               Player ты = тыРядом(who);
               return ты != null && !Where.подЗемлёй(мир, who.blockPosition()) && !Where.подЗемлёй(мир, ты.blockPosition());
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   void начал() {
      this.просится = true;
      this.ждётОтвета = false;
      this.ждётОтветаС = -1L;
   }

   void попросился() {
      this.ждётОтвета = true;
      this.ждётОтветаС = -1L;
   }

   void проситьСнова() {
      this.просится = false;
      this.ждётОтвета = false;
      this.ждётОтветаС = -1L;
   }

   boolean ждётДолго(long сейчас) {
      if (!this.ждётОтвета) {
         return false;
      } else {
         if (this.ждётОтветаС < 0L) {
            this.ждётОтветаС = сейчас;
         }

         return сейчас - this.ждётОтветаС >= 400L;
      }
   }

   private void кончил() {
      this.просится = false;
      this.ждётОтвета = false;
      this.ждётОтветаС = -1L;
      this.хочетВШахту = false;
   }

   void ответ(BoryaEntity who, boolean пошли) {
      if (this.ждётОтветаВШахту()) {
         this.кончил();
         if (пошли) {
            who.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", true);
            Remark.сказать(who, Lines.ШАХТА_ДНЁМ_ПОШЛИ, null);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u041f\u043e\u0448\u043b\u0438\u00bb: \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u0432\u043a\u043b\u044e\u0447\u0435\u043d\u0430, \u0438\u0434\u0451\u043c \u0432 \u0448\u0430\u0445\u0442\u0443"
               );
         } else {
            Remark.сказать(who, Lines.ШАХТА_ДНЁМ_НЕТ, null);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u041d\u0435\u0442\u00bb: \u0432 \u0448\u0430\u0445\u0442\u0443 \u0441\u0435\u0433\u043e\u0434\u043d\u044f \u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0435 \u043f\u0440\u043e\u0448\u0443\u0441\u044c"
               );
         }
      }
   }

   void промолчал(BoryaEntity who) {
      if (this.просится) {
         boolean сказал = Remark.сказать(who, Lines.ШАХТА_ДНЁМ_НЕТ, null);
         this.кончил();
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u043f\u0440\u043e\u0441\u0438\u043b\u0441\u044f \u0432 \u0448\u0430\u0445\u0442\u0443 \u2014 \u043d\u0435 \u043e\u0442\u0432\u0435\u0442\u0438\u043b \u0437\u0430 {} \u0441\u0435\u043a\u0443\u043d\u0434: \u043a\u0430\u043a \u00ab\u041d\u0435\u0442\u00bb, {}; \u0441\u0435\u0433\u043e\u0434\u043d\u044f \u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0435 \u043f\u0440\u043e\u0448\u0443\u0441\u044c",
               20L,
               сказал
                  ? "\u0444\u0440\u0430\u0437\u0430, \u043a\u0430\u043a \u043d\u0430 \u00ab\u041d\u0435\u0442\u00bb"
                  : "\u0444\u0440\u0430\u0437\u0443 \u0441\u043a\u0430\u0437\u0430\u0442\u044c \u043d\u0435 \u0432\u044b\u0448\u043b\u043e"
            );
      }
   }

   void неОтветил(BoryaEntity who, String почему) {
      if (this.просится) {
         this.кончил();
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u043f\u0440\u043e\u0441\u0438\u043b\u0441\u044f \u0432 \u0448\u0430\u0445\u0442\u0443 \u2014 {}: \u043a\u0430\u043a \u00ab\u041d\u0435\u0442\u00bb, \u043c\u043e\u043b\u0447\u0430; \u0441\u0435\u0433\u043e\u0434\u043d\u044f \u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0435 \u043f\u0440\u043e\u0448\u0443\u0441\u044c",
               почему
            );
      }
   }

   public void жребий(BoryaEntity who, boolean выпал) {
      if (who.level() instanceof ServerLevel мир) {
         this.деньЖребия = день(мир);
         this.хочетВШахту = выпал;
         this.просится = false;
         this.ждётОтвета = false;
         this.ждётОтветаС = -1L;
         this.деньВШахте = -1L;
      }
   }

   public void вчераВШахте(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир) {
         this.деньВШахте = день(мир) - 1L;
      }
   }

   public boolean хочетВШахту() {
      return this.хочетВШахту;
   }

   void save(CompoundTag tag) {
      tag.putLong("\u0421\u0430\u043c\u0414\u0435\u043d\u044c\u0416\u0440\u0435\u0431\u0438\u044f", this.деньЖребия);
      tag.putBoolean("\u0421\u0430\u043c\u0425\u043e\u0447\u0435\u0442\u0412\u0428\u0430\u0445\u0442\u0443", this.хочетВШахту);
      tag.putLong("\u0421\u0430\u043c\u0414\u0435\u043d\u044c\u0412\u0428\u0430\u0445\u0442\u0435", this.деньВШахте);
      tag.putLong("\u0421\u0430\u043c\u041d\u043e\u0447\u044c\u0416\u0440\u0435\u0431\u0438\u044f", this.ночьЖребия);
      tag.putBoolean("\u0421\u0430\u043c\u0425\u043e\u0447\u0435\u0442\u0414\u0440\u0430\u0442\u044c\u0441\u044f", this.хочетДраться);
      tag.putLong("\u0421\u0430\u043c\u041d\u043e\u0447\u044c\u041f\u0440\u043e\u0441\u044c\u0431\u044b", this.ночьПросьбы);
      tag.putLong("\u0421\u0430\u043c\u041d\u043e\u0447\u044c\u0414\u0440\u0430\u043a\u0438", this.ночьДраки);
   }

   void load(CompoundTag tag) {
      this.деньЖребия = tag.contains("\u0421\u0430\u043c\u0414\u0435\u043d\u044c\u0416\u0440\u0435\u0431\u0438\u044f")
         ? tag.getLongOr("\u0421\u0430\u043c\u0414\u0435\u043d\u044c\u0416\u0440\u0435\u0431\u0438\u044f", 0L)
         : -1L;
      this.хочетВШахту = tag.getBooleanOr("\u0421\u0430\u043c\u0425\u043e\u0447\u0435\u0442\u0412\u0428\u0430\u0445\u0442\u0443", false);
      this.деньВШахте = tag.contains("\u0421\u0430\u043c\u0414\u0435\u043d\u044c\u0412\u0428\u0430\u0445\u0442\u0435")
         ? tag.getLongOr("\u0421\u0430\u043c\u0414\u0435\u043d\u044c\u0412\u0428\u0430\u0445\u0442\u0435", 0L)
         : -1L;
      this.ночьЖребия = tag.contains("\u0421\u0430\u043c\u041d\u043e\u0447\u044c\u0416\u0440\u0435\u0431\u0438\u044f")
         ? tag.getLongOr("\u0421\u0430\u043c\u041d\u043e\u0447\u044c\u0416\u0440\u0435\u0431\u0438\u044f", 0L)
         : -1L;
      this.хочетДраться = tag.getBooleanOr("\u0421\u0430\u043c\u0425\u043e\u0447\u0435\u0442\u0414\u0440\u0430\u0442\u044c\u0441\u044f", false);
      this.ночьПросьбы = tag.contains("\u0421\u0430\u043c\u041d\u043e\u0447\u044c\u041f\u0440\u043e\u0441\u044c\u0431\u044b")
         ? tag.getLongOr("\u0421\u0430\u043c\u041d\u043e\u0447\u044c\u041f\u0440\u043e\u0441\u044c\u0431\u044b", 0L)
         : -1L;
      this.ночьДраки = tag.contains("\u0421\u0430\u043c\u041d\u043e\u0447\u044c\u0414\u0440\u0430\u043a\u0438")
         ? tag.getLongOr("\u0421\u0430\u043c\u041d\u043e\u0447\u044c\u0414\u0440\u0430\u043a\u0438", 0L)
         : -1L;
      this.проситсяДраться = false;
      this.просится = false;
      this.ждётОтвета = false;
      this.ждётОтветаС = -1L;
   }
}
