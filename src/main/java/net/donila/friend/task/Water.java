package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Move;
import net.donila.friend.move.Terrain;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Sounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Water {
   static final int ГЛЯДИТ = 20;
   static final int ПАУЗА_МИН = 40;
   static final int ПАУЗА_МАКС = 60;
   static final int ЖДЁТ_ВОДЫ = 200;
   static final double ГЛУБЖЕ = 0.3;
   static final int ВЫДЕРЖКА = 5;
   static final int ВЫЛЕЗ = 20;
   static final float ЗЛИТСЯ = 2.0F;
   static final int НЕДОВОЛЕН = 200;
   static final int ОТПУСКАЕТ = 100;
   static final int ЗАПАС = 60;
   static final double РЯДОМ = 5.0;
   static final double ПОДОЙТИ = 10.0;
   static final int ПОГЛЯДЕТЬ = 10;
   static final int ЖДЁТ_ДЕЛА = 60;
   static final int ВСТАТЬ = 30;
   static final double У_СЕРЕДИНЫ = 0.5;
   static final double НА_КЛЕТКЕ = 0.9;
   static final int УРОВНЕЙ = 15;
   static final int МОКРОТА = 300;
   static final double КАПЕЛЬ_НА_1 = 2.0;
   static final double КАПЕЛЬ_НА_15 = 80.0;
   static final double РОСТ = 2.0;
   static final double РОСТ_ПРИСЕВ = 1.75;
   static final double ПОД_МАКУШКОЙ = 0.1;
   public static final String МЯЛСЯ = "\u043c\u044f\u043b\u0441\u044f \u0443 \u0432\u043e\u0434\u044b";
   public static final String ПОЛЕЗ = "\u043f\u043e\u043b\u0435\u0437 \u0432 \u0432\u043e\u0434\u0443";
   public static final String УПАЛ = "\u0443\u043f\u0430\u043b \u0432 \u0432\u043e\u0434\u0443";
   public static final String СПАСАЛСЯ = "\u043f\u0440\u044b\u0433\u043d\u0443\u043b \u0432 \u0432\u043e\u0434\u0443 \u043e\u0442 \u043e\u0433\u043d\u044f";
   public static final String ВЫЛЕЗ_ИЗ_ВОДЫ = "\u0432\u044b\u043b\u0435\u0437 \u0438\u0437 \u0432\u043e\u0434\u044b";
   private long мнётсяС = -1L;
   private Vec3 наВоду;
   private Lines.Фраза передВодой;
   private boolean сказал;
   private long ждётВодыДо = -1L;
   private boolean вВоде;
   private int мокроТиков;
   private int сухоТиков;
   private boolean спасался;
   private boolean бежал;
   private boolean отЖара;
   private long вылезС = -1L;
   private int мокрота;
   private boolean льёт;
   private boolean подДождём;
   private long лицоДо = -1L;
   private long тик;
   private boolean скажетВылез;
   private Player столкнул;
   static final long СТОЛКНУЛ_ТИКОВ = 40L;
   static final long ДУЕТСЯ_ЗА_ВОДУ = 1200L;
   private Water.Берег берег = Water.Берег.НЕТ;
   private long берегС;
   private Player ты;
   private Lines.Фраза вылезФраза;
   private String какНаБерегу = "";
   private int вылезСказал;
   private boolean держуНаБерегу;
   private double намокДо;
   private double капнуть;
   private int капель;
   private double каплиДо;
   private Lines.Фраза говорит;
   private int кусок = -1;
   private int взгляд = 0;
   private int заминок;
   private int плюхов;
   private int фраз;
   private String последний = "";

   public boolean постоять(BoryaEntity who, Move move) {
      long сейчас = who.level().getGameTime();
      if (this.берег != Water.Берег.СМОТРИТ && this.берег != Water.Берег.ГОВОРИТ) {
         if (this.мнётсяС >= 0L) {
            if (входит(who, move) && !this.пораИдти(who, сейчас)) {
               return true;
            } else {
               this.хватит(
                  who,
                  входит(who, move)
                     ? "\u043f\u043e\u0448\u0451\u043b \u0432 \u0432\u043e\u0434\u0443"
                     : "\u0434\u043e\u0440\u043e\u0433\u0430 \u0443\u0432\u0435\u043b\u0430 \u043e\u0442 \u0432\u043e\u0434\u044b"
               );
               return false;
            }
         } else if (!входит(who, move) || who.isInWater()) {
            return false;
         } else if (who.tasks().current() instanceof Foe) {
            return false;
         } else if (who.tasks().current() instanceof Тушится) {
            return false;
         } else if (!who.said().можно(Lines.ПЕРЕД_ВОДОЙ, сейчас)) {
            return false;
         } else {
            this.мяться(who, move, сейчас);
            return true;
         }
      } else {
         if (!this.держуНаБерегу) {
            Vec3 середина = Vec3.atBottomCenterOf(move.from());
            double доСередины = Math.hypot(who.getX() - середина.x, who.getZ() - середина.z);
            boolean прыжок = move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP;
            this.держуНаБерегу = доСередины <= 0.5 || прыжок && who.onGround() && доСередины <= 0.9;
         }

         return this.держуНаБерегу;
      }
   }

   static boolean входит(BoryaEntity who, Move move) {
      return !Terrain.wet(who.level(), move.from()) && !Terrain.pocket(who.level(), move.from()) && Terrain.wet(who.level(), move.to());
   }

   private boolean пораИдти(BoryaEntity who, long сейчас) {
      long стоит = сейчас - this.мнётсяС;
      return стоит < 40L ? false : стоит >= 60L || this.сказал && !who.bubble().моя(this);
   }

   private void мяться(BoryaEntity who, Move move, long сейчас) {
      this.мнётсяС = сейчас;
      this.сказал = false;
      this.ждётВодыДо = сейчас + 60L + 200L;
      this.наВоду = Vec3.atCenterOf(move.to());
      this.заминок++;
      who.said().было(Lines.ПЕРЕД_ВОДОЙ, сейчас);
      this.передВодой = Lines.про(Lines.ПЕРЕД_ВОДОЙ, who, who.met(), who.getRandom());
      who.eyes().смотреть(this.наВоду, false);
      int тиков = Math.max(40, 20 + Math.round(this.передВодой.держать(0) * 20.0F));
      this.лицо(who, this.передВодой.взглядНачала(), тиков / 20.0F);
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0432\u043e\u0434\u0430 \u2014 \u043c\u043d\u0443\u0441\u044c \u0443 \u043a\u0440\u0430\u044f {}, \u0432\u043f\u0435\u0440\u0435\u0434\u0438 \u0432\u043e\u0434\u0430 {}",
            move.from().toShortString(),
            move.to().toShortString()
         );
   }

   private void хватит(BoryaEntity who, String почему) {
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0432\u043e\u0434\u0430 \u2014 \u043c\u044f\u043b\u0441\u044f {} \u0442\u0438\u043a\u043e\u0432, {}",
            who.level().getGameTime() - this.мнётсяС,
            почему
         );
      if (!this.сказал) {
         who.eyes().погасить(this.взгляд);
         this.записать(
            who,
            "\u043c\u044f\u043b\u0441\u044f \u0443 \u0432\u043e\u0434\u044b",
            "\u043c\u043e\u043b\u0447\u0430 \u2014 " + почему,
            "\u0434\u043e\u0440\u043e\u0433\u0430 \u043b\u0435\u0433\u043b\u0430 \u0447\u0435\u0440\u0435\u0437 \u0432\u043e\u0434\u0443",
            who.level().getGameTime()
         );
      }

      if (this.наВоду != null && this.наВоду.equals(who.eyes().точка())) {
         who.eyes().отпустить();
      }

      this.мнётсяС = -1L;
      this.наВоду = null;
   }

   public void tick(BoryaEntity who) {
      long сейчас = who.level().getGameTime();
      this.тик = сейчас;
      if (this.мнётсяС >= 0L) {
         if (!who.стоит() && !who.pondering()) {
            this.хватит(who, "\u0434\u043e\u0440\u043e\u0433\u0443 \u0431\u0440\u043e\u0441\u0438\u043b\u0438");
         } else if (!this.сказал && сейчас - this.мнётсяС >= 20L) {
            this.сказатьПередВодой(who, сейчас);
         }
      }

      if (!who.погиб() && !who.вОбмороке()) {
         this.лицоПоКуску(who);
         this.вода(who, сейчас);
         this.мокнуть(who);
         if (!who.isSleeping()) {
            this.капать(who, сейчас);
         }

         this.наБерегу(who, сейчас);
         who.eyes().состояние(this.мокрый());
         this.недоволен(who, сейчас);
      } else {
         if (this.вВоде || this.берег != Water.Берег.НЕТ) {
            this.вВоде = false;
            this.мокроТиков = 0;
            this.сухоТиков = 0;
            this.скажетВылез = false;
            this.забытьБерег();
         }

         this.мокнуть(who);
         who.eyes().состояние(false);
      }
   }

   private void сказатьПередВодой(BoryaEntity who, long сейчас) {
      this.сказал = true;
      if (this.передВодой.пусто()) {
         Sounds.голосом(who, this.передВодой.голос());
         this.записать(
            who,
            "\u043c\u044f\u043b\u0441\u044f \u0443 \u0432\u043e\u0434\u044b",
            "\u043c\u043e\u043b\u0447\u0430 \u2014 \u0444\u0440\u0430\u0437 \u043d\u0435\u0442",
            "\u0434\u043e\u0440\u043e\u0433\u0430 \u043b\u0435\u0433\u043b\u0430 \u0447\u0435\u0440\u0435\u0437 \u0432\u043e\u0434\u0443",
            сейчас
         );
      } else {
         this.сказать(
            who,
            this.передВодой,
            Lines.ПЕРЕД_ВОДОЙ,
            "\u043c\u044f\u043b\u0441\u044f \u0443 \u0432\u043e\u0434\u044b",
            "\u0434\u043e\u0440\u043e\u0433\u0430 \u043b\u0435\u0433\u043b\u0430 \u0447\u0435\u0440\u0435\u0437 \u0432\u043e\u0434\u0443",
            сейчас
         );
      }
   }

   private void вода(BoryaEntity who, long сейчас) {
      boolean мокро = who.getFluidHeight(FluidTags.WATER) > 0.3;
      boolean бежит = who.fleeing();
      if (бежит && !this.бежал) {
         this.отЖара = Heat.of(who.level()).body(who.blockPosition()) < 5;
      }

      this.бежал = бежит;
      if (this.вВоде) {
         this.сухоТиков = мокро ? 0 : this.сухоТиков + 1;
         if (this.сухоТиков == 1) {
            this.вылезС = сейчас;
         }

         if (this.сухоТиков >= 20) {
            this.вВоде = false;
            this.мокроТиков = 0;
            this.вылез(who, сейчас);
         }
      } else if (мокро) {
         if (++this.мокроТиков >= 5 || сейчас <= this.ждётВодыДо) {
            this.вВоде = true;
            this.сухоТиков = 0;
            this.плюхнулся(who, сейчас);
         }
      } else {
         this.мокроТиков = 0;
         if (!who.isInWater()) {
            this.спасался = бежит && this.отЖара || who.tasks().current() instanceof Тушится;
         }
      }
   }

   private void плюхнулся(BoryaEntity who, long сейчас) {
      this.плюхов++;
      boolean послеЗаминки = сейчас <= this.ждётВодыДо;
      this.ждётВодыДо = -1L;
      Task дело = who.tasks().current();
      if (дело instanceof NothingToDo || дело instanceof Afar || дело instanceof HomeIdle дома && дома.живёт()) {
         who.tasks().прервать(who, "\u043f\u043b\u044e\u0445\u043d\u0443\u043b\u0441\u044f \u0432 \u0432\u043e\u0434\u0443");
      }

      this.скажетВылез = false;
      boolean сам = послеЗаминки || !who.getRoute().isEmpty() && !who.fleeing();
      String событие = сам ? "\u043f\u043e\u043b\u0435\u0437 \u0432 \u0432\u043e\u0434\u0443" : "\u0443\u043f\u0430\u043b \u0432 \u0432\u043e\u0434\u0443";
      String почему = сам
         ? "\u0434\u043e\u0440\u043e\u0433\u0430 \u043b\u0435\u0433\u043b\u0430 \u0447\u0435\u0440\u0435\u0437 \u0432\u043e\u0434\u0443"
         : "\u043d\u0435 \u0441\u0430\u043c: \u043f\u0440\u043e\u0432\u0430\u043b\u0438\u043b\u0441\u044f \u0438\u043b\u0438 \u0441\u0442\u043e\u043b\u043a\u043d\u0443\u043b\u0438";
      if (this.спасался) {
         Sounds.ай(who);
         this.последний = "\u0441\u043f\u0430\u0441\u0430\u043b\u0441\u044f";
         this.записать(
            who,
            "\u043f\u0440\u044b\u0433\u043d\u0443\u043b \u0432 \u0432\u043e\u0434\u0443 \u043e\u0442 \u043e\u0433\u043d\u044f",
            "\u043e\u0434\u043d\u043e \u00ab\u0430\u0439\u00bb",
            "\u043e\u0433\u043e\u043d\u044c \u0440\u044f\u0434\u043e\u043c",
            сейчас
         );
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0432\u043e\u0434\u0430 \u2014 \u043f\u043b\u044e\u0445\u043d\u0443\u043b\u0441\u044f, \u0441\u043f\u0430\u0441\u0430\u044f\u0441\u044c \u043e\u0442 \u0436\u0430\u0440\u0430: \u043e\u0434\u043d\u043e \u00ab\u0430\u0439\u00bb"
            );
      } else if (Tiredness.безСил(who) && Remark.сказать(who, Lines.В_ВОДЕ_БЕЗ_СИЛ, null)) {
         this.последний = "\u0431\u0435\u0437 \u0441\u0438\u043b";
         this.записать(who, событие, "\u00ab\u0441\u0438\u043b \u043f\u043b\u044b\u0442\u044c \u043d\u0435\u0442\u00bb", почему, сейчас);
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0432\u043e\u0434\u0430 \u2014 \u043f\u043b\u044e\u0445\u043d\u0443\u043b\u0441\u044f \u0431\u0435\u0437 \u0441\u0438\u043b: \u00ab\u0441\u0438\u043b \u043f\u043b\u044b\u0442\u044c \u043d\u0435\u0442\u00bb"
            );
      } else {
         Player толкнул = who.толкнул(40L);
         if (толкнул != null) {
            Sounds.ай(who);
            this.лицо(who, 11, 2.0F);
            this.последний = "\u0441\u0442\u043e\u043b\u043a\u043d\u0443\u043b";
            this.скажетВылез = true;
            this.столкнул = толкнул;
            this.записать(
               who,
               "\u0443\u043f\u0430\u043b \u0432 \u0432\u043e\u0434\u0443",
               "\u00ab\u0430\u0439\u00bb \u0438 \u0437\u043b\u043e\u0441\u0442\u044c",
               "\u0441\u0442\u043e\u043b\u043a\u043d\u0443\u043b "
                  + толкнул.getName().getString()
                  + ": \u0443\u0434\u0430\u0440 \u0438\u043b\u0438 \u0442\u043e\u043b\u0447\u043e\u043a \u043d\u0435 \u0440\u0430\u043d\u044c\u0448\u0435 2 \u0441",
               сейчас
            );
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0432\u043e\u0434\u0430 \u2014 \u043c\u0435\u043d\u044f \u0441\u0442\u043e\u043b\u043a\u043d\u0443\u043b {}: \u00ab\u0430\u0439\u00bb \u0438 \u0437\u043b\u043e\u0441\u0442\u044c, \u0432\u044b\u043b\u0435\u0437\u0443 \u2014 \u0441\u043a\u0430\u0436\u0443",
                  толкнул.getName().getString()
               );
         } else {
            if (!послеЗаминки) {
               if (!who.said().можно(Lines.ПЕРЕД_ВОДОЙ, сейчас)) {
                  Sounds.ай(who);
                  this.последний = "\u043f\u0435\u0440\u0435\u0440\u044b\u0432";
                  this.записать(
                     who,
                     событие,
                     "\u043c\u043e\u043b\u0447\u0430, \u043e\u0434\u043d\u043e \u00ab\u0430\u0439\u00bb \u2014 \u043f\u044f\u0442\u0438 \u043c\u0438\u043d\u0443\u0442 \u043d\u0435 \u043f\u0440\u043e\u0448\u043b\u043e",
                     почему,
                     сейчас
                  );
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0432\u043e\u0434\u0430 \u2014 \u043f\u043b\u044e\u0445\u043d\u0443\u043b\u0441\u044f, \u043f\u044f\u0442\u0438 \u043c\u0438\u043d\u0443\u0442 \u043d\u0435 \u043f\u0440\u043e\u0448\u043b\u043e: \u043e\u0434\u043d\u043e \u00ab\u0430\u0439\u00bb"
                     );
                  return;
               }

               who.said().было(Lines.ПЕРЕД_ВОДОЙ, сейчас);
            }

            this.последний = "\u0437\u043b\u0438\u0442\u0441\u044f";
            this.скажетВылез = true;
            Lines.Фраза ф = Lines.про(
               Lines.ПЛЮХ,
               who,
               who.met(),
               who.getRandom(),
               Set.of(послеЗаминки ? "\u043d\u0430\u0440\u043e\u0447\u043d\u043e" : "\u0441\u043b\u0443\u0447\u0430\u0439\u043d\u043e")
            );
            boolean айВРеплике = !ф.пусто() && ф.куски().get(0).пауза() == 0 && "\u0443\u0440\u043e\u043d".equals(ф.куски().get(0).голос());
            if (!айВРеплике) {
               Sounds.ай(who);
            }

            this.лицо(who, ф.взглядНачала(), ф.пусто() ? 2.0F : ф.держать(0));
            if (ф.пусто()) {
               this.записать(
                  who,
                  событие,
                  "\u00ab\u0430\u0439\u00bb \u0438 \u043e\u0431\u0438\u0434\u0430, \u043c\u043e\u043b\u0447\u0430 \u2014 \u0444\u0440\u0430\u0437 \u043d\u0435\u0442",
                  почему,
                  сейчас
               );
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0432\u043e\u0434\u0430 \u2014 \u043f\u043b\u044e\u0445\u043d\u0443\u043b\u0441\u044f: \u00ab\u0430\u0439\u00bb \u0438 \u0437\u043b\u043e\u0441\u0442\u044c, \u0444\u0440\u0430\u0437 \u0432 water_in.md \u043d\u0435\u0442"
                  );
            } else {
               this.сказать(who, ф, Lines.ПЛЮХ, событие, почему, сейчас);
            }
         }
      }
   }

   private void вылез(BoryaEntity who, long сейчас) {
      if (!this.скажетВылез) {
         this.записать(
            who,
            "\u0432\u044b\u043b\u0435\u0437 \u0438\u0437 \u0432\u043e\u0434\u044b",
            "\u043c\u043e\u043b\u0447\u0430 \u2014 \u0437\u0430\u0445\u043e\u0434\u0438\u043b \u0431\u0435\u0437 \u0441\u043b\u043e\u0432",
            "\u0432\u044b\u043b\u0435\u0437 \u043c\u043e\u043a\u0440\u044b\u043c",
            сейчас
         );
      } else {
         this.скажетВылез = false;
         Lines.Фраза ф = Lines.про(this.столкнул != null ? Lines.ВОДА_СТОЛКНУЛ : Lines.ВЫЛЕЗ, who, who.met(), who.getRandom());
         if (ф.пусто()) {
            this.столкнул = null;
            this.записать(
               who,
               "\u0432\u044b\u043b\u0435\u0437 \u0438\u0437 \u0432\u043e\u0434\u044b",
               "\u043c\u043e\u043b\u0447\u0430 \u2014 \u0444\u0440\u0430\u0437 \u043d\u0435\u0442",
               "\u0432\u044b\u043b\u0435\u0437 \u043c\u043e\u043a\u0440\u044b\u043c",
               сейчас
            );
         } else {
            Player ты = this.столкнул != null && this.столкнул.isAlive() && this.столкнул.level() == who.level() ? this.столкнул : Boom.игрок(who);
            double даль = ты == null ? Double.MAX_VALUE : who.distanceTo(ты);
            if (!(даль <= 5.0) && (!(даль <= 10.0) || !who.ordered())) {
               if (даль <= 10.0) {
                  this.берег = Water.Берег.ЖДЁТ_ПОДОЙТИ;
                  this.берегС = сейчас;
                  this.ты = ты;
                  this.вылезФраза = ф;
               } else {
                  this.сказатьВылез(
                     who, ф, "\u043d\u0430 \u0445\u043e\u0434\u0443 \u2014 \u0442\u0435\u0431\u044f \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442", сейчас
                  );
               }
            } else {
               this.сказатьНаБерегу(who, ф, ты, "\u0432\u0441\u0442\u0430\u043b \u0440\u044f\u0434\u043e\u043c \u0441 \u0442\u043e\u0431\u043e\u0439");
            }
         }
      }
   }

   public void сказатьНаБерегу(BoryaEntity who, Lines.Фраза ф, Player ты, String как) {
      if (ф != null && !ф.пусто()) {
         if (ты == null) {
            this.сказатьВылез(
               who,
               ф,
               "\u043d\u0430 \u0445\u043e\u0434\u0443 \u2014 \u0442\u0435\u0431\u044f \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442",
               who.level().getGameTime()
            );
         } else {
            this.берег = Water.Берег.СМОТРИТ;
            this.берегС = who.level().getGameTime();
            this.ты = ты;
            this.вылезФраза = ф;
            this.какНаБерегу = как;
            who.eyes().смотреть(ты);
         }
      }
   }

   private void сказатьВылез(BoryaEntity who, Lines.Фраза ф, String как, long сейчас) {
      this.вылезСказал++;
      Player столкнул = this.столкнул;
      this.сказать(
         who,
         ф,
         столкнул != null ? Lines.ВОДА_СТОЛКНУЛ : Lines.ВЫЛЕЗ,
         "\u0432\u044b\u043b\u0435\u0437 \u0438\u0437 \u0432\u043e\u0434\u044b",
         "\u0432\u044b\u043b\u0435\u0437 \u0438\u0437 \u0432\u043e\u0434\u044b \u2014 " + как,
         сейчас
      );
      if (столкнул != null) {
         this.столкнул = null;
         who.обиделсяЗаВоду(сейчас + 1200L);
         who.дуться(столкнул, сейчас + 1200L);
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0432\u043e\u0434\u0430 \u2014 {} \u043c\u0435\u043d\u044f \u0441\u0442\u043e\u043b\u043a\u043d\u0443\u043b: \u043c\u0438\u043d\u0443\u0442\u0443 \u0437\u043b\u044e\u0441\u044c \u0438 \u0434\u0443\u044e\u0441\u044c",
               столкнул.getName().getString()
            );
      }
   }

   private void наБерегу(BoryaEntity who, long сейчас) {
      switch (this.берег) {
         case НЕТ:
         default:
            break;
         case СМОТРИТ:
            who.eyes().смотреть(this.ты);
            long прошло = сейчас - this.берегС;
            boolean встал = who.стоит() || who.getRoute().isEmpty();
            if ((who.eyes().наЦели() || прошло >= 10L) && (встал || прошло >= 30L)) {
               this.сказатьВылез(who, this.вылезФраза, this.какНаБерегу, сейчас);
               this.берег = Water.Берег.ГОВОРИТ;
            }
            break;
         case ГОВОРИТ:
            if (who.bubble().моя(this)) {
               who.eyes().смотреть(this.ты);
               return;
            }

            if (this.ты != null && who.eyes().кто() == this.ты) {
               who.eyes().отпустить();
            }

            this.забытьБерег();
            break;
         case ЖДЁТ_ПОДОЙТИ:
            if (сейчас - this.берегС > 60L) {
               this.сказатьВылез(
                  who,
                  this.вылезФраза,
                  "\u043d\u0430 \u0445\u043e\u0434\u0443 \u2014 \u043f\u043e\u0434\u043e\u0439\u0442\u0438 \u043d\u0435 \u0432\u044b\u0448\u043b\u043e",
                  сейчас
               );
               this.забытьБерег();
            }
      }
   }

   private void забытьБерег() {
      this.берег = Water.Берег.НЕТ;
      this.ты = null;
      this.вылезФраза = null;
      this.держуНаБерегу = false;
   }

   public boolean ждётПодойти() {
      return this.берег == Water.Берег.ЖДЁТ_ПОДОЙТИ;
   }

   public Player кому() {
      return this.ты;
   }

   public Lines.Фраза взятьПодойти() {
      Lines.Фраза ф = this.вылезФраза;
      this.забытьБерег();
      return ф;
   }

   private void капать(BoryaEntity who, long сейчас) {
      double глубина = who.getFluidHeight(FluidTags.WATER);
      if (глубина > 0.3) {
         this.намокДо = Math.max(this.намокДо, who.isSwimming() ? 2.0 : Math.min(2.0, глубина));
         this.капнуть = 0.0;
      } else {
         if (this.подДождём) {
            this.намокДо = 2.0;
         }

         int уровень = this.уровень();
         if (уровень <= 0) {
            if (!this.мокрый()) {
               this.намокДо = 0.0;
            }
         } else if (!(this.намокДо <= 0.0) && who.level() instanceof ServerLevel мир) {
            double var11 = 2.0 * Math.pow(40.0, (уровень - 1) / 14.0);
            this.капнуть += var11 / 20.0;

            while (this.капнуть >= 1.0) {
               this.капнуть--;
               Vec3 где = капля(who, this.намокДо);
               мир.sendParticles(ParticleTypes.FALLING_WATER, где.x, где.y, где.z, 1, 0.0, 0.0, 0.0, 0.0);
               this.капель++;
               this.каплиДо = Math.max(this.каплиДо, где.y - Math.min(who.yo, who.getY()));
            }
         }
      }
   }

   private void мокнуть(BoryaEntity who) {
      boolean вводе = who.getFluidHeight(FluidTags.WATER) > 0.3;
      Weather.Сводка погода = who.погода().сейчас();
      boolean дождь = погода.где() == Weather.Где.НА_НЁМ && погода.что() != Weather.Осадки.СНЕГ;
      this.подДождём = дождь;
      this.льёт = this.вВоде || вводе || дождь;
      if (вводе) {
         this.мокрота = 300;
      } else if (дождь) {
         this.мокрота = Math.min(300, this.мокрота + 1);
      } else {
         this.мокрота = Math.max(0, this.мокрота - 1);
      }
   }

   public int уровень() {
      return (this.мокрота + 19) / 20;
   }

   private static Vec3 капля(BoryaEntity who, double докуда) {
      RandomSource жребий = who.getRandom();
      double доля = (who.isCrouching() ? 1.75 : 2.0) / 2.0;
      double y = жребий.nextDouble() * Math.min(1.9 * доля, докуда * доля);
      double вбок;
      double вглубь;
      if (y < 0.75 * доля) {
         вбок = 0.25;
         вглубь = 0.125;
      } else if (y < 1.5 * доля) {
         вбок = 0.4375;
         вглубь = 0.125;
      } else {
         вбок = 0.25;
         вглубь = 0.25;
      }

      вбок += 0.03;
      вглубь += 0.03;
      double край = жребий.nextDouble() * 2.0 * (вбок + вглубь);
      double x;
      double z;
      if (край < 2.0 * вбок) {
         x = край - вбок;
         z = жребий.nextBoolean() ? вглубь : -вглубь;
      } else {
         z = край - 2.0 * вбок - вглубь;
         x = жребий.nextBoolean() ? вбок : -вбок;
      }

      double поворот = Math.toRadians(who.yBodyRot);
      double впередX = -Math.sin(поворот);
      double впередZ = Math.cos(поворот);
      double вправоX = -Math.cos(поворот);
      double вправоZ = -Math.sin(поворот);
      return new Vec3(who.xo + вправоX * x + впередX * z, Math.min(who.yo, who.getY()) + y, who.zo + вправоZ * x + впередZ * z);
   }

   public boolean занят(BoryaEntity who) {
      return this.мокрый() || this.мнётсяС >= 0L || this.берег != Water.Берег.НЕТ || who.bubble().моя(this);
   }

   public boolean мокрый() {
      return this.вВоде || this.мокрота > 0;
   }

   private void недоволен(BoryaEntity who, long сейчас) {
      if (сейчас >= who.обиделсяДо()) {
         long держать;
         if (this.льёт) {
            держать = сейчас + 60L;
         } else {
            if (this.мокрота <= 100) {
               return;
            }

            держать = сейчас + this.мокрота - 100L;
         }

         int идёт = who.eyes().выходкаСейчас();
         if (идёт == 0) {
            who.eyes().выходка(14, (float)(держать - сейчас) / 20.0F);
            this.лицоДо = держать;
         } else if (идёт == 14) {
            if (this.льёт ? this.лицоДо - сейчас < 20L : this.лицоДо < держать) {
               who.eyes().продлить(14, (float)(держать - сейчас) / 20.0F);
               this.лицоДо = держать;
            }
         }
      }
   }

   private void сказать(BoryaEntity who, Lines.Фраза ф, Identifier вид, String событие, String почему, long сейчас) {
      who.bubble().сказать(ф, this);
      who.met().встретил(вид);
      this.говорит = ф;
      this.кусок = -1;
      this.фраз++;
      who.diary()
         .write(
            сейчас,
            ф.тебе() ? "\u0441\u043a\u0430\u0437\u0430\u043b \u0438\u0433\u0440\u043e\u043a\u0443" : событие,
            "\u00ab" + ф.текст() + "\u00bb",
            "",
            1,
            дело(who),
            почему
         );
      McFriend.LOGGER.info("\u0411\u043e\u0440\u044f: \u0432\u043e\u0434\u0430 \u2014 \u00ab{}\u00bb ({})", ф.текст(), почему);
   }

   private void записать(BoryaEntity who, String событие, String что, String почему, long сейчас) {
      who.diary().write(сейчас, событие, что, "", 1, дело(who), почему);
   }

   private static String дело(BoryaEntity who) {
      return who.ordered() ? "\u043f\u0440\u0438\u043a\u0430\u0437 \u0447\u0435\u043b\u043e\u0432\u0435\u043a\u0430" : who.tasks().now();
   }

   private void лицоПоКуску(BoryaEntity who) {
      if (this.говорит != null) {
         if (who.bubble().чья() != this) {
            this.говорит = null;
         } else {
            int сейчас = who.bubble().кусок();
            if (сейчас >= 0 && сейчас != this.кусок) {
               this.кусок = сейчас;
               if (сейчас < this.говорит.куски().size() && this.говорит.куски().get(сейчас).моргнуть()) {
                  who.eyes().моргнутьСейчас();
               }

               int лицо = this.говорит.взглядКуска(сейчас);
               if (лицо != this.взгляд) {
                  this.лицо(who, лицо, this.говорит.держать(сейчас));
               }
            }
         }
      }
   }

   private void лицо(BoryaEntity who, int лицо, float секунд) {
      this.взгляд = лицо;
      if (лицо != 0) {
         if (who.eyes().выходкаСейчас() == лицо) {
            who.eyes().продлить(лицо, секунд);
         } else {
            who.eyes().выходка(лицо, секунд);
         }
      }
   }

   public boolean мнётся() {
      return this.мнётсяС >= 0L;
   }

   public boolean вВоде() {
      return this.вВоде;
   }

   public long вылез() {
      return this.вылезС;
   }

   public int вылезСказал() {
      return this.вылезСказал;
   }

   public int капель() {
      return this.капель;
   }

   public double каплиДо() {
      return this.каплиДо;
   }

   public double намокДо() {
      return this.намокДо;
   }

   public String наБерегу() {
      return this.берег.name();
   }

   public int заминок() {
      return this.заминок;
   }

   public int плюхов() {
      return this.плюхов;
   }

   public int фраз() {
      return this.фраз;
   }

   public String последний() {
      return this.последний;
   }

   static {
      Diary.класс("\u043c\u044f\u043b\u0441\u044f \u0443 \u0432\u043e\u0434\u044b", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("\u043f\u043e\u043b\u0435\u0437 \u0432 \u0432\u043e\u0434\u0443", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("\u0443\u043f\u0430\u043b \u0432 \u0432\u043e\u0434\u0443", Diary.Класс.ОПАСНОСТЬ);
      Diary.класс("\u043f\u0440\u044b\u0433\u043d\u0443\u043b \u0432 \u0432\u043e\u0434\u0443 \u043e\u0442 \u043e\u0433\u043d\u044f", Diary.Класс.ОПАСНОСТЬ);
      Diary.класс("\u0432\u044b\u043b\u0435\u0437 \u0438\u0437 \u0432\u043e\u0434\u044b", Diary.Класс.ВПЕЧАТЛЕНИЯ);
   }

   private static enum Берег {
      НЕТ,
      СМОТРИТ,
      ГОВОРИТ,
      ЖДЁТ_ПОДОЙТИ;
   }
}
