package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.port.ЗадачиПорт26;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class RainTalk {
   static final int МЕЖДУ = 80;
   static final double БЕЖАТЬ_ЕЩЁ = 5.0;
   static final int ПЕРЕЖДАТЬ_ОТ = 2400;
   static final int ПЕРЕЖДАТЬ_ДО = 3600;
   static final int ЖДАТЬ_СКАЗАТЬ = 160;
   static final int ЖДАТЬ_ВЫСОХ = 400;
   static final int ЖДАТЬ_НАЧАЛО = 100;
   static final int НОВЫЙ_ДОЖДЬ = 600;
   static final int ГЛЯДЕТЬ = 20;
   static final int ДОВЕСТИ = 20;
   static final int ИСКАТЬ_УЛИЦУ = 8;
   static final double ТЫ_РЯДОМ = 16.0;
   public static final String ПРО_ПОГОДУ = "\u0441\u043a\u0430\u0437\u0430\u043b \u043f\u0440\u043e \u043f\u043e\u0433\u043e\u0434\u0443";
   private static final AtomicInteger СБРОС = new AtomicInteger();
   private int сброшено = СБРОС.get();
   private boolean дождь;
   private long дождьБыл = -1L;
   private boolean началоГотово;
   private long началоЖдётС = -1L;
   private boolean бегСказан;
   private boolean прятался;
   private Shelter.Вид добежалДо;
   private long добежалКогда = -1L;
   private long пережидатьС = -1L;
   private boolean негдеСказано;
   private long негдеС = -1L;
   private boolean высохСказано;
   private long высохЖдётС = -1L;
   private boolean мокВЭтотДождь;
   private long конецЖдётС = -1L;
   private long снегБыл = -1L;
   private boolean снегЖдёт;
   private RainTalk.Сценка сценка;
   private Vec3 смотрелНаТочку;
   private Player смотрелНаТебя;
   private long последняя = -1L;
   private Lines.Фраза говорит;
   private int кусок = -1;
   private int взгляд = Integer.MIN_VALUE;
   private final List<Identifier> история = new ArrayList<>();
   private Lines.Фраза последняяФраза;
   // небо: гроза отдельно от дождя, закат, рассвет, полнолуние/новолуние
   static final long ЗАКАТ_С = 11800L;
   static final long ЗАКАТ_ДО = 12600L;
   static final long ЛУНА_С = 13000L;
   static final long ЛУНА_ДО = 14500L;
   static final long РАССВЕТ_С = 22800L;
   static final long РАССВЕТ_ДО = 23800L;
   static final int ГРОЗА_ЖДАТЬ = 200;
   private boolean грозаБыла;
   private boolean грозаЗнаем;
   private long грозаЖдётС = -1L;
   private final long[] небоДень = {-1L, -1L, -1L};

   public static void сброс() {
      СБРОС.incrementAndGet();
   }

   public void tick(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир) {
         long var9 = мир.getGameTime();
         if (this.сброшено != СБРОС.get()) {
            this.сброшено = СБРОС.get();
            this.сбросить(who, var9);
         }

         this.лицоПоКуску(who);
         if (who.bubble().моя(this)) {
            this.последняя = var9;
         }

         Weather погода = who.погода();
         boolean снаружи = погода.снаружиДождь();
         boolean наНём = снаружи && погода.сейчас().где() == Weather.Где.НА_НЁМ;
         boolean прячется = who.tasks().current() instanceof Hide;
         if (снаружи) {
            if (!this.дождь || var9 - this.дождьБыл > 600L) {
               this.новыйДождь();
            }

            this.дождь = true;
            this.дождьБыл = var9;
         } else if (this.дождь && !мир.isRaining()) {
            this.дождь = false;
            this.кончился(who, var9);
         }

         this.сценка(who, var9, прячется);
         this.гроза(who, мир, var9);
         if (this.дождь) {
            this.началоИБег(who, var9, наНём, прячется);
            this.добежал(who, var9);
            this.высох(who, var9, прячется);
            this.пережидает(who, var9, прячется);
            this.негде(who, var9, наНём, прячется);
         } else {
            this.конец(who, var9);
         }

         this.снег(who, var9);
         this.небо(who, мир, var9);
         this.прятался = прячется;
      }
   }

   private void новыйДождь() {
      this.началоГотово = false;
      this.началоЖдётС = -1L;
      this.пережидатьС = -1L;
      this.негдеСказано = false;
      this.негдеС = -1L;
      this.высохСказано = false;
      this.высохЖдётС = -1L;
      this.мокВЭтотДождь = false;
      this.конецЖдётС = -1L;
   }

   private void началоИБег(BoryaEntity who, long сейчас, boolean наНём, boolean прячется) {
      if (!this.началоГотово && наНём) {
         if (this.началоЖдётС < 0L) {
            this.началоЖдётС = сейчас;
         }

         if (!who.said().можно(Lines.ДОЖДЬ_НАЧАЛСЯ, сейчас) || сейчас - this.началоЖдётС > 100L) {
            this.началоГотово = true;
         } else if (this.грозаЖдётС >= 0L || ((ServerLevel)who.level()).getThunderLevel(1.0F) > 0.0F) {
            // с дождём идёт гроза — скажет thunder_start, «дождь начался» не дублируем
            this.началоГотово = true;
         } else if (this.можно(who, сейчас)
            && this.сразу(who, Lines.ДОЖДЬ_НАЧАЛСЯ, "\u043f\u0435\u0440\u0432\u044b\u0435 \u043a\u0430\u043f\u043b\u0438", сейчас)) {
            this.началоГотово = true;
         }
      }

      if (прячется && !this.прятался) {
         this.бегСказан = false;
      }

      if (прячется && !this.бегСказан && who.said().можно(Lines.ДОЖДЬ_БЕЖИТ, сейчас)) {
         Shelter.Место м = who.укрытие().место();
         if (м != null && Math.sqrt(who.blockPosition().distSqr(м.где())) > 5.0 && this.можно(who, сейчас)) {
            this.бегСказан = this.сразу(
               who, Lines.ДОЖДЬ_БЕЖИТ, "\u0431\u0435\u0436\u0438\u0442 \u0432 \u0443\u043a\u0440\u044b\u0442\u0438\u0435: " + м.словами(), сейчас
            );
         }
      }
   }

   void спрятался(BoryaEntity who, Shelter.Вид вид) {
      this.добежалДо = вид;
      this.добежалКогда = who.level().getGameTime();
   }

   private void добежал(BoryaEntity who, long сейчас) {
      if (this.добежалДо != null) {
         if (сейчас - this.добежалКогда > 160L) {
            this.добежалДо = null;
         } else if (this.можно(who, сейчас)) {
            boolean дом = this.добежалДо == Shelter.Вид.ДОМ || this.добежалДо == Shelter.Вид.ДОМ_У_ПЕЧКИ;
            Identifier вид = дом ? Lines.ДОЖДЬ_ДОМА : Lines.ДОЖДЬ_УКРЫЛСЯ;
            if (who.said().можно(вид, сейчас)) {
               this.глядя(who, вид, Set.of(), "\u0441\u043f\u0440\u044f\u0442\u0430\u043b\u0441\u044f: " + this.добежалДо.слово, false, сейчас);
            }

            this.добежалДо = null;
            this.пережидатьС = сейчас + this.через(who);
         }
      }
   }

   private void высох(BoryaEntity who, long сейчас, boolean прячется) {
      int уровень = who.вода().уровень();
      if (уровень > 0) {
         this.мокВЭтотДождь = true;
      }

      if (!this.высохСказано && this.высохЖдётС < 0L && this.мокВЭтотДождь && уровень == 0 && who.погода().вСухомУДождя() && !прячется) {
         this.высохЖдётС = сейчас;
         this.мокВЭтотДождь = false;
         this.добежалДо = null;
      }

      if (this.высохЖдётС >= 0L) {
         if (сейчас - this.высохЖдётС <= 400L && who.погода().вСухомУДождя()) {
            if (this.можно(who, сейчас)) {
               Identifier вид = Shelter.дома(who) ? Lines.ДОЖДЬ_ДОМА : Lines.ДОЖДЬ_УКРЫЛСЯ;
               this.глядя(
                  who,
                  вид,
                  Set.of("\u0441\u0443\u0445\u043e\u0439"),
                  "\u0432\u044b\u0441\u043e\u0445 \u0432 \u0443\u043a\u0440\u044b\u0442\u0438\u0438",
                  false,
                  сейчас
               );
               this.высохСказано = true;
               this.высохЖдётС = -1L;
            }
         } else {
            this.высохЖдётС = -1L;
         }
      }
   }

   private void пережидает(BoryaEntity who, long сейчас, boolean прячется) {
      if (who.погода().вСухомУДождя() && !прячется) {
         if (this.пережидатьС < 0L) {
            this.пережидатьС = сейчас + this.через(who);
         } else {
            if (сейчас >= this.пережидатьС && this.можно(who, сейчас) && who.said().можно(Lines.ДОЖДЬ_ЖДЁТ, сейчас)) {
               this.глядя(
                  who, Lines.ДОЖДЬ_ЖДЁТ, Set.of(), "\u043f\u0435\u0440\u0435\u0436\u0438\u0434\u0430\u0435\u0442 \u0434\u043e\u0436\u0434\u044c", false, сейчас
               );
               this.пережидатьС = сейчас + this.через(who);
            }
         }
      }
   }

   private void негде(BoryaEntity who, long сейчас, boolean наНём, boolean прячется) {
      if (наНём && !прячется && who.укрытие().нет()) {
         boolean пора = !this.негдеСказано || сейчас >= this.негдеС;
         if (пора && this.можно(who, сейчас) && who.said().можно(Lines.ДОЖДЬ_НЕГДЕ, сейчас)) {
            this.сразу(who, Lines.ДОЖДЬ_НЕГДЕ, "\u0443\u043a\u0440\u044b\u0442\u0438\u044f \u043d\u0435\u0442", сейчас);
            this.негдеСказано = true;
            this.негдеС = сейчас + this.через(who);
         }
      }
   }

   private void кончился(BoryaEntity who, long сейчас) {
      this.добежалДо = null;
      this.высохЖдётС = -1L;
      if (this.сценка != null && this.сценка.шаг != RainTalk.Шаг.ГОВОРИТ) {
         this.бросить(who);
      }

      if (who.said().можно(Lines.ДОЖДЬ_КОНЧИЛСЯ, сейчас)) {
         this.конецЖдётС = сейчас;
      }
   }

   private void конец(BoryaEntity who, long сейчас) {
      if (this.конецЖдётС >= 0L) {
         if (сейчас - this.конецЖдётС > 160L) {
            this.конецЖдётС = -1L;
         } else {
            if (this.можно(who, сейчас)) {
               this.конецЖдётС = -1L;
               this.глядя(who, Lines.ДОЖДЬ_КОНЧИЛСЯ, Set.of(), "\u0434\u043e\u0436\u0434\u044c \u043a\u043e\u043d\u0447\u0438\u043b\u0441\u044f", true, сейчас);
            }
         }
      }
   }

   private void снег(BoryaEntity who, long сейчас) {
      Weather.Сводка с = who.погода().сейчас();
      boolean наНём = с.что() == Weather.Осадки.СНЕГ && с.где() == Weather.Где.НА_НЁМ;
      if (наНём) {
         if (this.снегБыл < 0L || сейчас - this.снегБыл > 600L) {
            this.снегЖдёт = true;
         }

         this.снегБыл = сейчас;
      }

      if (this.снегЖдёт) {
         if (наНём && who.said().можно(Lines.СНЕГ, сейчас)) {
            if (this.можно(who, сейчас)) {
               this.сразу(who, Lines.СНЕГ, "\u043f\u043e\u0448\u0451\u043b \u0441\u043d\u0435\u0433", сейчас);
               this.снегЖдёт = false;
            }
         } else {
            this.снегЖдёт = false;
         }
      }
   }

   /**
    * Гроза отдельно от дождя: мир стал грозовым — Боря говорит thunder_start (слышно и под крышей, не во сне).
    * Если гроза пришла вместе с дождём, «дождь начался» молчит (см. началоИБег). Первый тик после загрузки
    * только запоминает погоду — без «гроза началась» посреди старой грозы.
    */
   private void гроза(BoryaEntity who, ServerLevel мир, long сейчас) {
      boolean гроза = мир.isThundering();
      if (!this.грозаЗнаем) {
         this.грозаЗнаем = true;
         this.грозаБыла = гроза;
         return;
      }

      if (гроза && !this.грозаБыла && небоЕсть(мир)) {
         this.грозаЖдётС = сейчас;
      }

      this.грозаБыла = гроза;
      if (this.грозаЖдётС >= 0L) {
         if (!гроза || сейчас - this.грозаЖдётС > ГРОЗА_ЖДАТЬ || who.isSleeping() || !who.said().можно(Lines.ГРОЗА_НАЧАЛАСЬ, сейчас)) {
            this.грозаЖдётС = -1L;
         } else if (this.можно(who, сейчас) && this.ты(who) != null) {
            Vec3 куда = Shelter.подКрышей(мир, who.blockPosition()) ? улица(who) : who.getEyePosition().add(Vec3.directionFromRotation(-50.0F, who.getYHeadRot()).scale(8.0));
            this.глядя(who, Lines.ГРОЗА_НАЧАЛАСЬ, Set.of(), "\u043d\u0430\u0447\u0430\u043b\u0430\u0441\u044c \u0433\u0440\u043e\u0437\u0430", true, сейчас, куда);
            this.грозаЖдётС = -1L;
            this.началоГотово = true;
         }
      }
   }

   /**
    * Закат (11800–12600), рассвет без сна (22800–23800, не сразу после «утро»), а в начале ночи (13000–14500)
    * полнолуние или новолуние. Раз за день каждое; впервые — всегда, потом через раз. Только в мире с небом,
    * без дождя, наяву, ты рядом и небо видно (под крышей — смотрит на улицу, из пещеры молчит).
    * Боря поворачивается туда, где солнце или луна: закат на западе (−X), восход и луна вечером — на востоке (+X).
    */
   private void небо(BoryaEntity who, ServerLevel мир, long сейчас) {
      if (!небоЕсть(мир) || мир.isRaining() || who.isSleeping()) {
         return;
      }

      long время = мир.getOverworldClockTime();
      long день = Math.floorDiv(время, 24000L);
      long часы = Math.floorMod(время, 24000L);
      int какое;
      Identifier вид;
      String почему;
      Vec3 сторона;
      if (часы >= ЗАКАТ_С && часы < ЗАКАТ_ДО) {
         какое = 0;
         вид = Lines.ЗАКАТ;
         почему = "\u0437\u0430\u043a\u0430\u0442";
         сторона = new Vec3(-1.0, 0.15, 0.0);
      } else if (часы >= ЛУНА_С && часы < ЛУНА_ДО) {
         какое = 1;
         int фаза = ЗадачиПорт26.фазаЛуны(мир);
         вид = фаза == 0 ? Lines.ПОЛНОЛУНИЕ : (фаза == 4 ? Lines.НОВОЛУНИЕ : null);
         почему = фаза == 0 ? "\u043f\u043e\u043b\u043d\u043e\u043b\u0443\u043d\u0438\u0435" : "\u043d\u043e\u0432\u043e\u043b\u0443\u043d\u0438\u0435";
         сторона = фаза == 4 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.35, 0.0);
      } else if (часы >= РАССВЕТ_С && часы < РАССВЕТ_ДО) {
         какое = 2;
         вид = Lines.РАССВЕТ;
         почему = "\u0440\u0430\u0441\u0441\u0432\u0435\u0442";
         сторона = new Vec3(1.0, 0.15, 0.0);
      } else {
         return;
      }

      if (this.небоДень[какое] == день) {
         return;
      } else if (вид == null || !who.said().можно(вид, сейчас) || вид == Lines.РАССВЕТ && !who.said().можно(Lines.УТРО, сейчас)) {
         this.небоДень[какое] = день;
      } else if (who.met().встреч(вид) > 0 && who.getRandom().nextInt(2) == 0) {
         this.небоДень[какое] = день;
         McFriend.LOGGER.info("\u0411\u043e\u0440\u044f: \u043d\u0435\u0431\u043e \u2014 {} \u0441\u0435\u0433\u043e\u0434\u043d\u044f \u043f\u0440\u043e\u043c\u043e\u043b\u0447\u0438\u0442", вид.getPath());
      } else if (this.можно(who, сейчас) && this.ты(who) != null) {
         Vec3 куда = Shelter.подКрышей(мир, who.blockPosition()) ? улица(who) : who.getEyePosition().add(сторона.normalize().scale(24.0));
         if (куда != null) {
            this.небоДень[какое] = день;
            this.глядя(who, вид, Set.of(), почему, true, сейчас, куда);
         }
      }
   }

   private static boolean небоЕсть(ServerLevel мир) {
      return мир.dimensionType().hasSkyLight() && !мир.dimensionType().hasCeiling();
   }

   private boolean сразу(BoryaEntity who, Identifier вид, String почему, long сейчас) {
      Lines.Фраза ф = Lines.про(вид, who, who.met(), who.getRandom(), this.есть(who));
      if (ф.пусто()) {
         return false;
      } else {
         RainTalk.Сценка с = new RainTalk.Сценка(вид, ф, почему);
         с.ты = ф.тебе() ? this.ты(who) : null;
         this.говорить(who, с, сейчас);
         return true;
      }
   }

   private void глядя(BoryaEntity who, Identifier вид, Set<String> нужно, String почему, boolean поглядеть, long сейчас) {
      this.глядя(who, вид, нужно, почему, поглядеть, сейчас, улица(who));
   }

   private void глядя(BoryaEntity who, Identifier вид, Set<String> нужно, String почему, boolean поглядеть, long сейчас, Vec3 улица) {
      Lines.Фраза ф = Lines.про(вид, who, who.met(), who.getRandom(), this.есть(who), нужно);
      if (!ф.пусто()) {
         RainTalk.Сценка с = new RainTalk.Сценка(вид, ф, почему);
         Player ты = this.ты(who);
         if (поглядеть && улица != null) {
            с.шаг = RainTalk.Шаг.УЛИЦА;
            с.точка = улица;
            с.ты = ф.тебе() ? ты : null;
         } else {
            с.шаг = RainTalk.Шаг.ПОВОРОТ;
            if (ф.тебе() && ты != null) {
               с.ты = ты;
            } else if (улица != null) {
               с.точка = улица;
            } else {
               с.ты = ты;
            }
         }

         if (!с.естьКуда()) {
            this.говорить(who, с, сейчас);
         } else {
            с.с = сейчас;
            this.сценка = с;
            this.смотреть(who, с);
         }
      }
   }

   private void сценка(BoryaEntity who, long сейчас, boolean прячется) {
      RainTalk.Сценка с = this.сценка;
      if (с != null) {
         Task дело = who.tasks().current();
         if (!(дело instanceof Boom)
            && !(дело instanceof Fear)
            && !(дело instanceof Foe)
            && !(дело instanceof Fallen)
            && !who.ordered()
            && !прячется
            && !занятКроватью(дело)
            && who.ворчитНа() == null) {
            long прошло = сейчас - с.с;
            switch (с.шаг) {
               case УЛИЦА:
                  this.смотреть(who, с);
                  if ((!who.eyes().наЦели() || прошло < 20L) && прошло < 40L) {
                     return;
                  }

                  if (с.ты != null) {
                     с.точка = null;
                     с.шаг = RainTalk.Шаг.ПОВОРОТ;
                     с.с = сейчас;
                     this.смотреть(who, с);
                     return;
                  }

                  this.говоритьВСценке(who, с, сейчас);
                  break;
               case ПОВОРОТ:
                  this.смотреть(who, с);
                  if (who.eyes().наЦели() || прошло >= 20L) {
                     this.говоритьВСценке(who, с, сейчас);
                  }
                  break;
               case ГОВОРИТ:
                  if (who.bubble().моя(this)) {
                     this.смотреть(who, с);
                     return;
                  }

                  this.бросить(who);
            }
         } else {
            this.бросить(who);
         }
      }
   }

   private void говоритьВСценке(BoryaEntity who, RainTalk.Сценка с, long сейчас) {
      if (who.bubble().говорит()) {
         if (сейчас - с.с > 160L) {
            this.бросить(who);
         }
      } else {
         this.говорить(who, с, сейчас);
      }
   }

   private void смотреть(BoryaEntity who, RainTalk.Сценка с) {
      if (с.шаг == RainTalk.Шаг.УЛИЦА && с.точка != null) {
         who.eyes().смотреть(с.точка, false);
      } else if (с.ты != null) {
         who.eyes().смотреть(с.ты);
      } else if (с.точка != null) {
         who.eyes().смотреть(с.точка, false);
      }
   }

   private void бросить(BoryaEntity who) {
      RainTalk.Сценка с = this.сценка;
      this.сценка = null;
      if (с != null) {
         boolean наш = с.ты != null && who.eyes().кто() == с.ты || с.точка != null && who.eyes().точка() == с.точка;
         if (наш) {
            who.eyes().отпустить();
         }
      }
   }

   public boolean держитВзгляд() {
      return this.сценка != null && this.сценка.естьКуда();
   }

   private boolean можно(BoryaEntity who, long сейчас) {
      if (this.сценка == null && !who.bubble().говорит() && (this.последняя < 0L || сейчас - this.последняя >= 80L)) {
         Water вода = who.вода();
         if (!вода.вВоде() && !вода.мнётся() && "\u041d\u0415\u0422".equals(вода.наБерегу())) {
            Task дело = who.tasks().current();
            return !(дело instanceof Boom)
               && !(дело instanceof Fear)
               && !(дело instanceof Foe)
               && !(дело instanceof Fallen)
               && !(дело instanceof Tell)
               && !(дело instanceof Ashore)
               && !занятКроватью(дело)
               && who.ворчитНа() == null;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean занятКроватью(Task дело) {
      return дело instanceof BedCarry || дело instanceof Sleep сон && сон.занятКроватью();
   }

   private void говорить(BoryaEntity who, RainTalk.Сценка с, long сейчас) {
      Lines.Фраза ф = с.ф;
      who.bubble().сказать(ф, this);
      who.said().сказал(с.вид, сейчас);
      who.met().встретил(с.вид);
      this.говорит = ф;
      this.кусок = -1;
      this.взгляд = Integer.MIN_VALUE;
      this.последняя = сейчас;
      this.история.add(с.вид);
      this.последняяФраза = ф;
      this.смотрелНаТочку = с.ты == null ? с.точка : null;
      this.смотрелНаТебя = с.ты;
      if (с.естьКуда()) {
         с.шаг = RainTalk.Шаг.ГОВОРИТ;
         с.с = сейчас;
         this.сценка = с;
         this.смотреть(who, с);
      }

      who.diary()
         .write(
            сейчас,
            ф.тебе()
               ? "\u0441\u043a\u0430\u0437\u0430\u043b \u0438\u0433\u0440\u043e\u043a\u0443"
               : "\u0441\u043a\u0430\u0437\u0430\u043b \u043f\u0440\u043e \u043f\u043e\u0433\u043e\u0434\u0443",
            "\u00ab" + ф.текст() + "\u00bb",
            "",
            1,
            who.ordered() ? "\u043f\u0440\u0438\u043a\u0430\u0437 \u0447\u0435\u043b\u043e\u0432\u0435\u043a\u0430" : who.tasks().now(),
            с.почему
         );
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u043f\u043e\u0433\u043e\u0434\u0430 \u2014 \u00ab{}\u00bb ({}, {}; \u0433\u043b\u044f\u0434\u044f {})",
            new Object[]{
               ф.текст(),
               с.вид.getPath(),
               с.почему,
               с.ты != null
                  ? "\u043d\u0430 \u0442\u0435\u0431\u044f"
                  : (с.точка != null ? "\u043d\u0430 \u0443\u043b\u0438\u0446\u0443" : "\u043a\u0430\u043a \u0435\u0441\u0442\u044c")
            }
         );
   }

   private Set<String> есть(BoryaEntity who) {
      Set<String> есть = new HashSet<>();
      ServerLevel мир = (ServerLevel)who.level();
      if (who.вода().уровень() == 0 && !who.вода().вВоде()) {
         есть.add("\u0441\u0443\u0445\u043e\u0439");
      } else {
         есть.add("\u043c\u043e\u043a\u0440\u044b\u0439");
      }

      Player ты = this.ты(who);
      if (ты != null && (мир.isRainingAt(ты.blockPosition()) || мир.isRainingAt(BlockPos.containing(ты.getX(), ты.getBoundingBox().maxY, ты.getZ())))) {
         есть.add("\u0442\u044b \u043f\u043e\u0434 \u0434\u043e\u0436\u0434\u0451\u043c");
      }

      if (!Shelter.дома(who)) {
         есть.add("\u043d\u0435 \u0434\u043e\u043c\u0430");
      }

      BlockPos печка = Shelter.печкаДома(who);
      if (печка != null) {
         есть.add("\u0435\u0441\u0442\u044c \u043f\u0435\u0447\u043a\u0430");
         BlockState блок = мир.getBlockState(печка);
         if (блок.hasProperty(BlockStateProperties.LIT) && блок.getValue(BlockStateProperties.LIT)) {
            есть.add("\u043f\u0435\u0447\u043a\u0430 \u0433\u043e\u0440\u0438\u0442");
         }
      }

      Weather.Крыша чем = who.погода().сейчас().чем();
      if (чем == Weather.Крыша.ЛИСТВА) {
         есть.add("\u043f\u043e\u0434 \u0434\u0435\u0440\u0435\u0432\u043e\u043c");
      } else if (чем == Weather.Крыша.КРЫША || чем == Weather.Крыша.ВОДА) {
         есть.add("\u043d\u0435 \u043f\u043e\u0434 \u0434\u0435\u0440\u0435\u0432\u043e\u043c");
      }

      return есть;
   }

   private Player ты(BoryaEntity who) {
      return who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
   }

   private int через(BoryaEntity who) {
      return 2400 + who.getRandom().nextInt(1201);
   }

   static Vec3 улица(BoryaEntity who) {
      ServerLevel мир = (ServerLevel)who.level();
      Vec3 глаза = who.getEyePosition();
      BlockPos ноги = who.blockPosition();
      if (!Shelter.подКрышей(мир, ноги)) {
         return глаза.add(Vec3.directionFromRotation(-45.0F, who.getYHeadRot()).scale(6.0));
      } else {
         List<BlockPos> открытые = new ArrayList<>();

         for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
               if (dx != 0 || dz != 0) {
                  int x = ноги.getX() + dx;
                  int z = ноги.getZ() + dz;
                  if (мир.getHeight(Types.MOTION_BLOCKING, x, z) <= ноги.getY() + 1) {
                     открытые.add(new BlockPos(x, ноги.getY(), z));
                  }
               }
            }
         }

         открытые.sort(Comparator.comparingDouble(кx -> кx.distSqr(ноги)));

         for (BlockPos к : открытые) {
            Vec3 цель = new Vec3(к.getX() + 0.5, глаза.y, к.getZ() + 0.5);
            HitResult удар = мир.clip(new ClipContext(глаза, цель, Block.VISUAL, Fluid.NONE, who));
            if (удар.getType() == Type.MISS) {
               return цель.add(цель.subtract(глаза).normalize().scale(2.0));
            }
         }

         return null;
      }
   }

   private void сбросить(BoryaEntity who, long сейчас) {
      who.said().забыть();
      this.последняя = -1L;
      this.началоГотово = false;
      this.началоЖдётС = -1L;
      this.высохСказано = false;
      this.негдеСказано = false;
      this.снегЖдёт = this.снегБыл >= 0L;
      this.пережидатьС = сейчас + 100L;
      this.негдеС = сейчас + 100L;
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u043c\u043e\u043b\u0447\u0430\u043d\u0438\u0435 \u0441\u0431\u0440\u043e\u0448\u0435\u043d\u043e \u2014 \u0438\u0437 \u043e\u043a\u043d\u0430"
         );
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
                  this.взгляд = лицо;
                  if (лицо != 0) {
                     float секунд = this.говорит.держать(сейчас);
                     if (who.eyes().выходкаСейчас() == лицо) {
                        who.eyes().продлить(лицо, секунд);
                     } else {
                        who.eyes().выходка(лицо, секунд);
                     }
                  }
               }
            }
         }
      }
   }

   public List<Identifier> история() {
      return this.история;
   }

   public Vec3 улицаСейчас() {
      RainTalk.Сценка с = this.сценка;
      if (с == null) {
         return null;
      } else {
         return с.шаг != RainTalk.Шаг.УЛИЦА && с.ты != null ? null : с.точка;
      }
   }

   public Lines.Фраза последняяФраза() {
      return this.последняяФраза;
   }

   public Vec3 смотрелНаТочку() {
      return this.смотрелНаТочку;
   }

   public Player смотрелНаТебя() {
      return this.смотрелНаТебя;
   }

   static {
      Diary.класс("\u0441\u043a\u0430\u0437\u0430\u043b \u043f\u0440\u043e \u043f\u043e\u0433\u043e\u0434\u0443", Diary.Класс.ВПЕЧАТЛЕНИЯ);
   }

   private static final class Сценка {
      final Identifier вид;
      final Lines.Фраза ф;
      final String почему;
      RainTalk.Шаг шаг;
      long с;
      Vec3 точка;
      Player ты;

      Сценка(Identifier вид, Lines.Фраза ф, String почему) {
         this.вид = вид;
         this.ф = ф;
         this.почему = почему;
      }

      boolean естьКуда() {
         return this.точка != null || this.ты != null;
      }
   }

   private static enum Шаг {
      УЛИЦА,
      ПОВОРОТ,
      ГОВОРИТ;
   }
}
