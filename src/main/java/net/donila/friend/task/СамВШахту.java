package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Surface;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class СамВШахту implements Task {
   static final int RANK = 2;
   public static final String ИМЯ = "\u0432 \u0441\u0432\u043e\u0435\u0439 \u0448\u0430\u0445\u0442\u0435";
   private static final int ПЕРЕГОН = 6;
   private static final int ВЗМАХ = 6;
   private static final int ИСКАТЬ_ЗА_ТИК = 1000;
   private static final int ДОЙТИ = 300;
   private static final int НЕ_ДОШЁЛ = 3;
   private static final double ТЫ_РЯДОМ = 60.0;
   private static final double ОТ_ДОМА = 36.0;
   private static final double ОТ_ДОМА_ДО = 64.0;
   private static final double БЕЗ_ДОМА_ОТ = 6.0;
   private static final double БЕЗ_ДОМА_ДО = 24.0;
   private static final double ГОЛОДЕН = 3.0;
   private boolean кончил;
   private String что = "";
   private int trip = -1;
   private BlockPos иду;
   private int послалВ;
   private int неДошёл;
   private Трасса поиск;
   private final Deque<BlockPos> план = new ArrayDeque<>();
   private int безТрассы;
   private BlockPos кандидат;
   private final Set<Long> плохиеМеста = new HashSet<>();
   private final List<BlockPos> неДойти = new ArrayList<>();
   private static final double НЕ_ДОЙТИ_РЯДОМ = 12.0;
   private static final int НЕ_ДОЙТИ_МЕСТ = 4;
   private long местаПохода = -1L;
   private Set<Long> назад;
   private ArrayDeque<BlockPos> назадОчередь;
   private long назадПоход = -1L;
   private boolean назадГотов;
   private int назадТиков;
   private static final int НАЗАД_КЛЕТОК = 40000;
   private static final int НАЗАД_ЗА_ТИК = 500;
   private long голоденС = -1L;
   private static final long ГОЛОДЕН_ЖДАТЬ = 600L;
   private Добывает добыча;
   private Кирка.Жила добычаЖила;
   private int добычаС;
   private int добычаБыло;
   public static volatile boolean безДобычиНаСтенде;
   private static final int ДОБЫЧА_НЕ_ДОЛЬШЕ = 4800;
   private BlockPos бью;
   private double сделано;
   private int взмах;
   private int осмотрелНа = -2;
   private boolean выбираюсь;
   private Лаз лазПоиск;
   private final Deque<BlockPos> лаз = new ArrayDeque<>();
   private int ходыВ = -1000;
   private int лазНеРаньше;
   private int лазСбоев;
   private boolean лазКопает;
   private int лазаНет;
   private boolean безЛаза;
   private int наЭтаже = -1;
   private Вылазка вылазка;
   private final Set<BlockPos> дошёл = new HashSet<>();
   private BlockPos окноСмотрел;
   private boolean упёрлась;
   private final boolean[] этажПройден = new boolean[3];
   private BlockPos осмотрелТут;
   private int мостик;
   private boolean подложил;
   private static final int МОСТИК = 10;
   private static final int ПУСТО_НА_ЭТАЖЕ = 100;
   private int пустых;
   private BlockPos прерванГде;
   private int прерванЭтаж = -1;
   private boolean прерванВПещере;
   private long согналиВ = -4611686018427387904L;
   public static volatile boolean БЕЗ_МНОГО_ЗЛЫХ;
   private static final int ОТ_ЗЛЫХ_НЕ_ДОЛЬШЕ = 200;
   private static final int ОТ_ЗЛЫХ_НЕ_ЧАЩЕ = 200;
   private BlockPos отЗлыхКуда;
   private int отЗлыхС;
   private Mob отЗлыхОт;
   private static final double ОТ_ЗЛЫХ_ДЕРЖИТ = 24.0;
   private int отЗлыхНеРаньше;
   private boolean отЗлыхНазад;
   private static final int ОТ_ЗЛЫХ_НАЗАД = 1200;
   private BlockPos рудаНеВзял;
   static final int ОБОРАЧИВАЕТСЯ = 30;
   static final long ОБОРАЧИВАЕТСЯ_НЕ_ЧАЩЕ = 400L;
   static final int ГЛЯНУЛ = 20;
   private final Map<UUID, Long> слушал = new HashMap<>();
   private long обернулсяВ = -4611686018427387904L;
   private int слушаетДо = -1073741824;
   private Vec3 глянулКуда;
   private int глянулДо;
   private static final int БЕЗ_ДЕЛА = 400;
   private static final int БЕЗ_ДЕЛА_НА_ХОДУ = 1800;
   private static final double ДЕЛО_ШАГОВ = 4.0;
   private int делоВ;
   private int местоВ;
   private Vec3 делоГде;
   private int застрял;
   private static final double ГОСТЬ_БЛИЖЕ = 10.0;
   private static final double ГОСТЬ_РЯДОМ = 24.0;
   private static final double ГОСТЬ_ОТОШЁЛ = 12.0;
   private static final int ГОСТЬ_ЖДАТЬ = 100;
   private Vec3 тыБыл;
   private int уходит;
   private static final String[] НЕ_ВХОД = new String[]{
      "\u0433\u043e\u0434\u0438\u0442\u0441\u044f",
      "\u043d\u0435 \u0437\u0435\u043c\u043b\u044f",
      "\u043f\u0435\u0441\u043e\u043a \u0438\u043b\u0438 \u0433\u0440\u0430\u0432\u0438\u0439",
      "\u043f\u043e\u0434 \u043b\u0438\u0441\u0442\u0432\u043e\u0439",
      "\u043d\u0435 \u0432\u0441\u0442\u0430\u0442\u044c",
      "\u0442\u0432\u043e\u0438 \u0431\u043b\u043e\u043a\u0438 \u0440\u044f\u0434\u043e\u043c",
      "\u0432\u043e\u0434\u0430 \u0438\u043b\u0438 \u043b\u0430\u0432\u0430 \u0440\u044f\u0434\u043e\u043c",
      "\u0443\u0436\u0435 \u0441\u043c\u043e\u0442\u0440\u0435\u043b",
      "\u0440\u044f\u0434\u043e\u043c \u0441 \u043c\u0435\u0441\u0442\u043e\u043c, \u043a\u0443\u0434\u0430 \u043d\u0435 \u0434\u043e\u0448\u0451\u043b",
      "\u043c\u0438\u0440 \u043d\u0435 \u0437\u0430\u0433\u0440\u0443\u0436\u0435\u043d",
      "\u043e\u0442\u0442\u0443\u0434\u0430 \u043f\u0435\u0448\u043a\u043e\u043c \u043d\u0430\u0437\u0430\u0434 \u043d\u0435 \u0434\u043e\u0439\u0442\u0438"
   };
   private static final int[] НАЗАД_ШАГИ = new int[]{0, -1, 1, 2, 3};
   private BlockPos кСтупени;
   private boolean кСтупениВход;
   private BlockPos жарДля;
   private boolean жарТам;
   private String плохоПочему = "";
   private BlockPos плохоГде;
   private static final int СРЫВОВ = 2;
   private boolean поЛестнице;
   private int срывов;
   private int дошёлДо = -1;
   private int вышеВсего = Integer.MAX_VALUE;
   private int безПодъёма;
   private static final int НЕ_ПОДНИМАЮСЬ = 600;
   public static volatile boolean БЕЗ_СТОРОЖА_ПОДЪЁМА;
   private BlockPos неЧинится;
   private BlockPos чиню;
   private BlockPos крайСказал;
   private static final int ПОЛ_НЕ_ДОЛЬШЕ = 1200;
   private static final int ПОЛ_БЛОК = 8;
   private int полС = -1;
   private int полСтавилВ = -1073741824;
   private static final int ИЗНОС_КАМНЯ = 4;
   private int камней;
   public static volatile boolean НАВЕРХУ_ПО_СТАРОМУ;
   private int камня = 2;
   private BlockPos кКраюОткуда;
   private int кКраюСтоит;
   private boolean ямуСказал;
   private static final int КРАЙ_ВБОК = 3;
   private static final int КРАЙ_ВВЕРХ = 6;
   private static final int К_КРАЮ_РАЗ = 5;
   private static final double ДОНЕСТИ_ДО = 8.0;
   private static final int НЕСТИ_НЕ_ДОЛЬШЕ = 1800;
   private long несуС = -1L;
   private long несуПоход = -1L;
   private final Посылка кТебе = new Посылка();

   @Override
   public String name() {
      return "\u0432 \u0441\u0432\u043e\u0435\u0439 \u0448\u0430\u0445\u0442\u0435";
   }

   @Override
   public int rank() {
      return 2;
   }

   @Override
   public String doing() {
      return this.что;
   }

   @Override
   public boolean claims(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир && !who.isSleeping() && !who.вОбмороке()) {
         СвояШахта.Поход п = who.свояШахта().поход();
         if (п == null || Tiredness.отдыхает(who)) {
            return false;
         } else {
            return п.шаг != СвояШахта.Шаг.ПРИ_ВСТРЕЧЕ ? true : мир.getGameTime() >= п.неРаньше && ты(мир, who, п) != null;
         }
      } else {
         return false;
      }
   }

   @Override
   public void begin(BoryaEntity who) {
      this.кончил = false;
      this.что = "";
      this.trip = -1;
      this.иду = null;
      this.неДошёл = 0;
      this.поиск = null;
      this.план.clear();
      if (this.отЗлыхКуда != null && (who.tickCount - this.отЗлыхС > 200 || who.tickCount < this.отЗлыхС)) {
         this.отЗлыхКуда = null;
         this.отЗлыхОт = null;
      }

      if (this.отЗлыхНазад && (who.tickCount - this.отЗлыхС > 1200 || who.tickCount < this.отЗлыхС)) {
         this.отЗлыхНазад = false;
      }

      this.лазПоиск = null;
      this.лаз.clear();
      this.лазНеРаньше = 0;
      this.лазСбоев = 0;
      this.камня = 2;
      if (who.свояШахта().поход() == null || who.свояШахта().поход().шаг != СвояШахта.Шаг.НАВЕРХ) {
         this.безЛаза = false;
         this.лазаНет = 0;
      }

      this.безТрассы = 0;
      this.кандидат = null;
      this.добыча = null;
      this.добычаЖила = null;
      this.бью = null;
      this.осмотрелНа = -2;
      this.выбираюсь = false;
      this.кСтупени = null;
      this.наЭтаже = -1;
      this.упёрлась = false;
      this.осмотрелТут = null;
      this.окноСмотрел = null;
      this.уходит = 0;
      this.делоГде = null;
      this.застрял = 0;
      this.поЛестнице = false;
      this.срывов = 0;
      this.дошёлДо = -1;
      this.неЧинится = null;
      this.чиню = null;
      this.кТебе.сброс();
      if (this.вылазка != null) {
         this.вылазка.назад = true;
      }

      Arrays.fill(this.этажПройден, false);
      СвояШахта.Поход п = who.свояШахта().поход();
      if (п == null || п.начат != this.несуПоход) {
         this.несуС = -1L;
      }

      if (п != null) {
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0431\u0435\u0440\u0443\u0441\u044c \u0437\u0430 \u043f\u043e\u0445\u043e\u0434: \u0448\u0430\u0433 {}, \u0440\u0443\u0434\u044b {} \u0438\u0437 {} ({}/{}/{}), \u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439 {}",
               new Object[]{п.шаг, п.всего(), п.норма, п.добыто[0], п.добыто[1], п.добыто[2], who.свояШахта().ступени().size()}
            );
      }
   }

   @Override
   public void end(BoryaEntity who) {
      this.прерванГде = who.blockPosition().immutable();
      this.прерванЭтаж = this.наЭтаже >= 0 ? this.наЭтаже : who.свояШахта().этажГде(who);
      this.прерванВПещере = this.вылазка != null;
      if (this.добыча != null) {
         this.добыча.end(who);
         this.добыча = null;
         this.добычаЖила = null;
      }

      this.полС = -1;
      who.кирка().самОт = null;
      this.стоять(who);
      who.пешком(false);
      if (this.бью != null && who.level() instanceof ServerLevel мир) {
         мир.destroyBlockProgress(who.getId(), this.бью, -1);
      }

      this.бью = null;
      this.поиск = null;
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.кончил || who.свояШахта().поход() == null;
   }

   @Override
   public void tick(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир) {
         СвояШахта ш = who.свояШахта();
         СвояШахта.Поход п = ш.поход();
         if (п == null) {
            this.кончил = true;
         } else {
            СвояШахта.Согнали согнали = ш.взятьСогнали();
            if (согнали != null && (п.шаг == СвояШахта.Шаг.ВНИЗ || п.шаг == СвояШахта.Шаг.НАВЕРХ)) {
               this.послеОпасности(who, мир, ш, п, согнали);
            }

            if (ш.наверхСам() && п.шаг == СвояШахта.Шаг.НАВЕРХ && !this.выбираюсь) {
               this.вылазка = null;
               this.выбираюсь = true;
               this.послалВ = who.tickCount - 20;
            }

            ш.окно(this.вылазка == null ? null : this.вылазка.окно);
            if (п.шаг != СвояШахта.Шаг.НАВЕРХ) {
               this.вышеВсего = Integer.MAX_VALUE;
               this.безПодъёма = 0;
            }

            if (п.шаг != СвояШахта.Шаг.ВНИЗ) {
               this.отЗлыхКуда = null;
            } else if (this.отЗлых(who, мир, ш, п)) {
               return;
            }

            if (!this.слушает(who, мир)) {
               if (п.шаг == СвояШахта.Шаг.ВНИЗ) {
                  this.гость(who, мир, п);
                  this.сторож(who, мир, ш, п);
               }

               if (п.шаг == СвояШахта.Шаг.ВНИЗ || п.шаг == СвояШахта.Шаг.МЕСТО) {
                  String пора = this.пораДомой(who, мир, п);
                  if (пора != null && (this.добыча == null || !терпит(пора))) {
                     this.домой(who, мир, ш, п, пора);
                  }
               }

               if ((п.шаг == СвояШахта.Шаг.ВНИЗ || п.шаг == СвояШахта.Шаг.МЕСТО) && this.голоденС >= 0L && this.ждётЕды(who, мир)) {
                  this.стоять(who);
                  this.что = "\u0445\u043e\u0447\u0435\u0442 \u0435\u0441\u0442\u044c, \u0432 \u0448\u0430\u0445\u0442\u0443 \u043f\u043e\u043a\u0430 \u043d\u0435 \u0438\u0434\u0451\u0442";
                  this.дело(who);
               } else {
                  switch (п.шаг) {
                     case МЕСТО:
                        this.место(who, мир, ш, п);
                        break;
                     case ВНИЗ:
                        this.вниз(who, мир, ш, п);
                        break;
                     case НАВЕРХ:
                        this.наверх(who, мир, ш, п);
                        break;
                     case ОТДАТЬ:
                     case ПРИ_ВСТРЕЧЕ:
                        this.отдать(who, мир, ш, п);
                  }
               }
            }
         }
      }
   }

   private boolean отЗлых(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п) {
      if (БЕЗ_МНОГО_ЗЛЫХ) {
         return false;
      } else {
         if (this.отЗлыхНазад) {
            Mob от = this.отЗлыхОт;
            if (this.вылазка != null
               && !ш.место(who.blockPosition())
               && от != null
               && от.isAlive()
               && от.level() == мир
               && !(от.distanceToSqr(who) > 576.0)
               && !ЗлойВШахте.заСтеной(who, от)
               && who.tickCount - this.отЗлыхС <= 1200) {
               int стенБыло = ш.стены().size();
               if (who.tickCount % 5 == 0 && ЗлойВШахте.заложить(who, мир, от)) {
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0443\u0445\u043e\u0434\u0438\u043b \u043e\u0442 \u0437\u043b\u044b\u0445 \u0438\u0437 \u043f\u0435\u0449\u0435\u0440\u044b{}; \u044f \u0432 {}",
                        ш.стены().size() > стенБыло
                           ? " \u0438 \u043f\u0440\u043e\u0445\u043e\u0434 \u0437\u0430 \u0441\u043e\u0431\u043e\u0439 \u0437\u0430\u043b\u043e\u0436\u0438\u043b"
                           : ": \u0434\u043e \u043c\u0435\u043d\u044f \u043e\u043d\u0438 \u0443\u0436\u0435 \u043d\u0435 \u0434\u043e\u0439\u0434\u0443\u0442",
                        who.blockPosition().toShortString()
                     );
                  this.отЗлыхНазад = false;
                  this.стоять(who);
                  return true;
               }

               this.вылазка.назад = true;
               this.дело(who);
               return false;
            }

            this.отЗлыхНазад = false;
         }

         if (this.отЗлыхКуда == null) {
            if (who.tickCount % 10 == 0 && who.tickCount >= this.отЗлыхНеРаньше) {
               Mob от = ЗлойВШахте.многоЗлых(who, мир);
               if (от == null) {
                  return false;
               } else {
                  int сколько = ЗлойВШахте.злыхРядом(who);
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0437\u043b\u044b\u0445 \u0440\u044f\u0434\u043e\u043c {}, \u0431\u043b\u0438\u0436\u043d\u0438\u0439 {} \u0432 {} \u0431\u043b, \u043d\u0430 \u043c\u0435\u043d\u044f \u0435\u0449\u0451 \u043d\u0438\u043a\u0442\u043e \u043d\u0435 \u0438\u0434\u0451\u0442: \u0432 \u043f\u0435\u0449\u0435\u0440\u0443 \u043d\u0435 \u0432\u044b\u0445\u043e\u0436\u0443; \u044f \u0432 {}, \u043d\u0430 \u0441\u0442\u0443\u043f\u0435\u043d\u0438 {} \u0438\u0437 {}",
                        new Object[]{
                           сколько,
                           от.getType().getDescription().getString(),
                           String.format(Locale.ROOT, "%.1f", от.distanceTo(who)),
                           who.blockPosition().toShortString(),
                           ш.гдеЯ(who),
                           ш.ступени().size()
                        }
                     );
                  this.кончитьДобычу(who, мир, п, "\u0440\u044f\u0434\u043e\u043c \u0437\u043b\u044b\u0435");
                  this.дело(who);
                  if (ЗлойВШахте.заложить(who, мир, от)) {
                     this.стоять(who);
                     return true;
                  } else {
                     BlockPos куда = ЗлойВШахте.кудаБежать(who, мир, от, true);
                     if (куда == null && this.вылазка != null && !ш.место(who.blockPosition())) {
                        this.вылазка.назад = true;
                        this.отЗлыхНазад = true;
                        this.отЗлыхОт = от;
                        this.отЗлыхС = who.tickCount;
                        McFriend.LOGGER
                           .info(
                              "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0437\u043b\u044b\u0445 \u0440\u044f\u0434\u043e\u043c {}, \u044f \u0432 \u043f\u0435\u0449\u0435\u0440\u0435, \u0441\u0432\u043e\u0439 \u0445\u043e\u0434 \u0434\u0430\u043b\u0435\u043a\u043e: \u0434\u0430\u043b\u044c\u0448\u0435 \u043d\u0435 \u0438\u0434\u0443, \u043f\u043e \u0441\u0432\u043e\u0438\u043c \u0442\u043e\u0447\u043a\u0430\u043c \u043d\u0430\u0437\u0430\u0434 \u043a \u043e\u043a\u043d\u0443 {}; \u044f \u0432 {}",
                              new Object[]{сколько, this.вылазка.окно.toShortString(), who.blockPosition().toShortString()}
                           );
                        return false;
                     } else if (куда == null) {
                        this.неЗаложил(
                           who,
                           мир,
                           ш,
                           от,
                           "\u0442\u0443\u0442 \u043d\u0435 \u0437\u0430\u043b\u043e\u0436\u0438\u0442\u044c, \u0438 \u0441\u0432\u043e\u0435\u0433\u043e \u0445\u043e\u0434\u0430 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442"
                        );
                        return false;
                     } else {
                        this.отЗлыхКуда = куда;
                        this.отЗлыхОт = от;
                        this.отЗлыхС = who.tickCount;
                        this.стоять(who);
                        this.что = "\u043e\u0442\u0445\u043e\u0434\u0438\u0442 \u043e\u0442 \u0437\u043b\u044b\u0445";
                        this.идти(who, куда, true);
                        return true;
                     }
                  }
               }
            } else {
               return false;
            }
         } else {
            Mob от = this.отЗлыхОт;
            if (от == null || !от.isAlive() || от.level() != мир || от.distanceToSqr(who) > 576.0 || ЗлойВШахте.заСтеной(who, от)) {
               от = ЗлойВШахте.многоЗлых(who, мир);
               this.отЗлыхОт = от;
            }

            if (от == null) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043e\u0442\u0445\u043e\u0434\u0438\u043b \u043e\u0442 \u0437\u043b\u044b\u0445, \u0430 \u043e\u043d\u0438 \u0443\u0448\u043b\u0438 \u0438\u043b\u0438 \u0434\u043e \u043c\u0435\u043d\u044f \u043d\u0435 \u0434\u043e\u0439\u0434\u0443\u0442: \u0434\u0430\u043b\u044c\u0448\u0435 \u0441\u0432\u043e\u0438\u043c \u0445\u043e\u0434\u043e\u043c; \u044f \u0432 {}",
                     who.blockPosition().toShortString()
                  );
               this.отЗлыхКуда = null;
               return false;
            } else {
               this.дело(who);
               boolean дошёл = who.blockPosition().closerThan(this.отЗлыхКуда, 1.5) && !this.иду(who);
               int стенБыло = ш.стены().size();
               if ((дошёл || who.tickCount % 5 == 0) && ЗлойВШахте.заложить(who, мир, от)) {
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043e\u0442\u043e\u0448\u0451\u043b \u043e\u0442 \u0437\u043b\u044b\u0445{}; \u044f \u0432 {}",
                        ш.стены().size() > стенБыло
                           ? " \u0438 \u0445\u043e\u0434 \u0437\u0430\u043b\u043e\u0436\u0438\u043b"
                           : ": \u0434\u043e \u043c\u0435\u043d\u044f \u043e\u043d\u0438 \u0443\u0436\u0435 \u043d\u0435 \u0434\u043e\u0439\u0434\u0443\u0442",
                        who.blockPosition().toShortString()
                     );
                  this.стоять(who);
                  this.отЗлыхКуда = null;
                  return true;
               } else {
                  if (дошёл && who.tickCount - this.отЗлыхС <= 200) {
                     int k = ш.гдеЯ(who);
                     if (k < 0) {
                        k = ш.ближняя(who);
                     }

                     if (k > 0) {
                        this.отЗлыхКуда = ш.ступени().get(k - 1);
                        дошёл = false;
                     }
                  }

                  if (!дошёл && who.tickCount - this.отЗлыхС <= 200) {
                     this.что = "\u043e\u0442\u0445\u043e\u0434\u0438\u0442 \u043e\u0442 \u0437\u043b\u044b\u0445";
                     this.идти(who, this.отЗлыхКуда, true);
                     return true;
                  } else {
                     this.неЗаложил(
                        who,
                        мир,
                        ш,
                        от,
                        дошёл
                           ? "\u043f\u043e\u0434\u043d\u044f\u043b\u0441\u044f \u0434\u043e \u0432\u0445\u043e\u0434\u0430, \u0430 \u0437\u0430\u043b\u043e\u0436\u0438\u0442\u044c \u0445\u043e\u0434 \u043d\u0435 \u0432\u044b\u0448\u043b\u043e"
                           : "\u043e\u0442\u0445\u043e\u0436\u0443 \u0434\u043e\u043b\u044c\u0448\u0435 \u0434\u0435\u0441\u044f\u0442\u0438 \u0441\u0435\u043a\u0443\u043d\u0434, \u0430 \u0437\u0430\u043b\u043e\u0436\u0438\u0442\u044c \u0445\u043e\u0434 \u043d\u0435 \u0432\u044b\u0448\u043b\u043e"
                     );
                     return false;
                  }
               }
            }
         }
      }
   }

   private void неЗаложил(BoryaEntity who, ServerLevel мир, СвояШахта ш, Mob от, String почему) {
      BlockPos где = от.blockPosition();
      ш.опасно(где);
      ш.согнал(где, List.of(), мир.getGameTime());
      this.отЗлыхКуда = null;
      this.отЗлыхНеРаньше = who.tickCount + 200;
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0437\u043b\u044b\u0445 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0441\u043a\u043e\u043b\u044c\u043a\u043e, {}: \u043c\u0435\u0441\u0442\u043e \u0437\u0430\u043f\u043e\u043c\u043d\u0438\u043b, \u0442\u0443\u0434\u0430 \u043d\u0435 \u043f\u043e\u0439\u0434\u0443; \u0437\u043b\u043e\u0439 \u0432 {}, \u044f \u0432 {}",
            new Object[]{почему, где.toShortString(), who.blockPosition().toShortString()}
         );
   }

   static boolean слушаетСам(BoryaEntity who) {
      return who.tasks().current() instanceof СамВШахту || ЗлойВШахте.свои(who);
   }

   private boolean слушает(BoryaEntity who, ServerLevel мир) {
      if (this.глянулКуда != null && who.tickCount >= this.глянулДо) {
         Gaze.отпустить(who, this.глянулКуда);
         this.глянулКуда = null;
      }

      if (who.tickCount < this.слушаетДо) {
         this.что = "\u043e\u0431\u0435\u0440\u043d\u0443\u043b\u0441\u044f \u043d\u0430 \u0437\u0432\u0443\u043a";
         return true;
      } else if (ПодЗемлёй.слушаетСам(who)) {
         return false;
      } else {
         Enemies враги = who.враги();
         Mob м = враги.услышан(who);
         if (м == null) {
            return false;
         } else {
            враги.оглянулся(м);
            long сейчас = мир.getGameTime();
            this.слушал.values().removeIf(когда -> сейчас - когда > 600L);
            boolean знает = this.слушал.containsKey(м.getUUID());
            Vec3 где = м.getEyePosition();
            double даль = м.distanceTo(who);
            boolean близко = даль < 8.0;
            String кто = м.getType().getDescription().getString();
            if (!знает && сейчас - this.обернулсяВ >= 400L && who.onGround() && !who.isInWater() && !who.onClimbable()) {
               this.слушал.put(м.getUUID(), сейчас);
               this.обернулсяВ = сейчас;
               this.слушаетДо = who.tickCount + 30;
               who.стоятьНаЗвук(30);
               who.eyes().выходка(близко ? 5 : 15, 1.0F);
               if (близко) {
                  who.eyes().вздрогнуть(где, 30);
               } else {
                  who.eyes().оглянуться(где, 30);
               }

               this.что = "\u043e\u0431\u0435\u0440\u043d\u0443\u043b\u0441\u044f \u043d\u0430 \u0437\u0432\u0443\u043a";
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0443\u0441\u043b\u044b\u0448\u0430\u043b \u0437\u043b\u043e\u0433\u043e \u2014 {} \u0432 {} \u0431\u043b: \u0432\u0441\u0442\u0430\u043b, \u043e\u0431\u043e\u0440\u0430\u0447\u0438\u0432\u0430\u044e\u0441\u044c{}",
                     new Object[]{кто, String.format(Locale.ROOT, "%.1f", даль), близко ? " \u0440\u044b\u0432\u043a\u043e\u043c" : ""}
                  );
               return true;
            } else {
               if (знает) {
                  this.слушал.put(м.getUUID(), сейчас);
               }

               if (близко) {
                  who.eyes().выходка(5, 1.0F);
               }

               this.глянулКуда = Gaze.вПределахЗрачков(who, где);
               this.глянулДо = who.tickCount + 20;
               who.eyes().глянуть(this.глянулКуда);
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0443\u0441\u043b\u044b\u0448\u0430\u043b \u0437\u043b\u043e\u0433\u043e \u2014 {} \u0432 {} \u0431\u043b: \u0433\u043b\u044f\u0436\u0443 \u043d\u0430 \u0445\u043e\u0434\u0443",
                     кто,
                     String.format(Locale.ROOT, "%.1f", даль)
                  );
               return false;
            }
         }
      }
   }

   private void дело(BoryaEntity who) {
      this.делоВ = who.tickCount;
      this.местоВ = who.tickCount;
      this.делоГде = who.position();
      this.застрял = 0;
   }

   private void сторож(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п) {
      if (this.делоГде != null && this.поиск == null) {
         if (who.position().distanceTo(this.делоГде) > 4.0) {
            this.местоВ = who.tickCount;
            this.делоГде = who.position();
         }

         boolean стоит = who.tickCount - this.местоВ >= 400;
         boolean ходит = who.tickCount - this.делоВ >= 1800;
         if (стоит || ходит) {
            this.застрял++;
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0437\u0430\u0441\u0442\u0440\u044f\u043b ({} \u0440\u0430\u0437): {} \u0441 \u0431\u0435\u0437 \u0434\u0435\u043b\u0430 ({}), \u0434\u0435\u043b\u0430\u043b \u00ab{}\u00bb, \u0448\u0451\u043b \u043a {}, \u044f \u0432 {}, \u043d\u0430 \u0441\u0442\u0443\u043f\u0435\u043d\u0438 {} \u0438\u0437 {}, \u043d\u0438\u0437 {}, \u0442\u0440\u0430\u0441\u0441\u0430 {} \u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439, \u0436\u0438\u043b\u0430 {}, \u0432\u044b\u043b\u0430\u0437\u043a\u0430 {}",
                  new Object[]{
                     this.застрял,
                     (who.tickCount - this.делоВ) / 20,
                     стоит ? "\u043d\u0430 \u043e\u0434\u043d\u043e\u043c \u043c\u0435\u0441\u0442\u0435" : "\u043d\u0430 \u0445\u043e\u0434\u0443",
                     this.что,
                     this.иду == null ? "\u2014" : this.иду.toShortString(),
                     who.blockPosition().toShortString(),
                     ш.гдеЯ(who),
                     ш.ступени().size(),
                     ш.есть() ? ш.низ().toShortString() : "\u2014",
                     this.план.size(),
                     this.добыча != null,
                     this.вылазка != null
                  }
               );
            if (this.застрял >= 2) {
               this.домой(who, мир, ш, п, "\u0437\u0430\u0441\u0442\u0440\u044f\u043b");
            } else {
               this.кончитьДобычу(who, мир, п, "\u0437\u0430\u0441\u0442\u0440\u044f\u043b");
               this.стоять(who);
               this.иду = null;
               this.неДошёл = 0;
               this.план.clear();
               this.осмотрелНа = -2;
               this.осмотрелТут = null;
               this.наЭтаже = -1;
               if (this.вылазка != null) {
                  this.вылазка.назад = true;
               }

               this.делоВ = who.tickCount;
               this.местоВ = who.tickCount;
               this.делоГде = who.position();
            }
         }
      } else {
         int было = this.застрял;
         this.дело(who);
         this.застрял = this.поиск != null ? 0 : было;
      }
   }

   private void гость(BoryaEntity who, ServerLevel мир, СвояШахта.Поход п) {
      if (who.tickCount % 10 == 0 && п.бросил.isEmpty()) {
         Player ты = п.чей == null ? null : мир.getPlayerByUUID(п.чей);
         if (ты != null && ты.isAlive() && !ты.isSpectator()) {
            double даль = ты.distanceTo(who);
            if (!п.гость) {
               if (даль <= 10.0 && Where.подЗемлёй(мир, who.blockPosition()) && Where.подЗемлёй(мир, ты.blockPosition())) {
                  п.гость = true;
                  this.тыБыл = ты.position();
                  this.уходит = 0;
                  who.ответить(Lines.САМ_В_ШАХТУ_ТЫ_ПРИШЁЛ, ты);
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0442\u044b \u043f\u0440\u0438\u0448\u0451\u043b \u043a\u043e \u043c\u043d\u0435 ({} \u0431\u043b): \u0440\u0430\u0434, \u043a\u043e\u043f\u0430\u044e \u0434\u0430\u043b\u044c\u0448\u0435; \u0443\u0439\u0434\u0451\u0448\u044c \u2014 \u043f\u043e\u0439\u0434\u0443 \u0441 \u0442\u043e\u0431\u043e\u0439",
                        (int)даль
                     );
               }
            } else if (!(даль <= 24.0) && this.тыБыл != null) {
               if (ты.position().distanceTo(this.тыБыл) < 12.0) {
                  this.уходит = 0;
               } else {
                  this.уходит += 10;
                  if (this.уходит >= 100) {
                     п.бросил = "\u0442\u044b \u0443\u0445\u043e\u0434\u0438\u0448\u044c";
                     п.заМной = true;
                     who.ответить(Lines.САМ_В_ШАХТУ_Я_С_ТОБОЙ, ты);
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0442\u044b \u0443\u0445\u043e\u0434\u0438\u0448\u044c ({} \u0431\u043b \u043e\u0442 \u043c\u0435\u043d\u044f): \u0438\u0434\u0443 \u0441 \u0442\u043e\u0431\u043e\u0439, \u043e\u0442\u0434\u0430\u043c, \u0447\u0442\u043e \u043d\u0430\u043a\u043e\u043f\u0430\u043b ({} \u0438\u0437 {})",
                           new Object[]{(int)даль, п.всего(), п.норма}
                        );
                  }
               }
            } else {
               this.тыБыл = ты.position();
               this.уходит = 0;
            }
         } else {
            this.уходит = 0;
         }
      }
   }

   private static boolean терпит(String пора) {
      return "\u043d\u043e\u0440\u043c\u0430".equals(пора) || "20 \u043c\u0438\u043d\u0443\u0442".equals(пора);
   }

   private String пораДомой(BoryaEntity who, ServerLevel мир, СвояШахта.Поход п) {
      if (!п.бросил.isEmpty()) {
         return п.бросил;
      } else if (п.набрал()) {
         return "\u043d\u043e\u0440\u043c\u0430";
      } else if (мир.getGameTime() - п.начат >= 24000L) {
         return "20 \u043c\u0438\u043d\u0443\u0442";
      } else if (Tiredness.устал(who)) {
         return "\u0443\u0441\u0442\u0430\u043b";
      } else if (!who.естьКирка()) {
         return "\u043d\u0435\u0442 \u043a\u0438\u0440\u043a\u0438";
      } else {
         if (who.meters().value("\u0441\u044b\u0442\u043e\u0441\u0442\u044c") < 3.0) {
            if (Where.подЗемлёй(мир, who.blockPosition())) {
               return "\u0433\u043e\u043b\u043e\u0434\u0435\u043d";
            }

            if (this.ждётЕды(who, мир) && мир.getGameTime() - this.голоденС >= 600L) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 {} \u0441 \u0433\u043e\u043b\u043e\u0434\u0435\u043d, \u0435\u0434\u044b \u0441 \u0441\u043e\u0431\u043e\u0439 \u043d\u0435\u0442: \u0432 \u0448\u0430\u0445\u0442\u0443 \u043d\u0435 \u043f\u043e\u0439\u0434\u0443",
                     30L
                  );
               return "\u0433\u043e\u043b\u043e\u0434\u0435\u043d";
            }
         } else {
            this.голоденС = -1L;
         }

         return who.getHealth() <= who.getMaxHealth() / 2.0F ? "\u043c\u0430\u043b\u043e \u0437\u0434\u043e\u0440\u043e\u0432\u044c\u044f" : null;
      }
   }

   private boolean ждётЕды(BoryaEntity who, ServerLevel мир) {
      if (!(who.meters().value("\u0441\u044b\u0442\u043e\u0441\u0442\u044c") >= 3.0) && !Where.подЗемлёй(мир, who.blockPosition()) && !естьЕда(who)) {
         if (this.голоденС < 0L) {
            this.голоденС = мир.getGameTime();
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0433\u043e\u043b\u043e\u0434\u0435\u043d (\u0441\u044b\u0442\u043e\u0441\u0442\u044c {}), \u0435\u0434\u044b \u0441 \u0441\u043e\u0431\u043e\u0439 \u043d\u0435\u0442: \u0432 \u0448\u0430\u0445\u0442\u0443 \u043f\u043e\u043a\u0430 \u043d\u0435 \u0438\u0434\u0443, \u0436\u0434\u0443 \u0435\u0434\u044b",
                  String.format(Locale.ROOT, "%.1f", who.meters().value("\u0441\u044b\u0442\u043e\u0441\u0442\u044c"))
               );
         }

         return true;
      } else {
         this.голоденС = -1L;
         return false;
      }
   }

   private static boolean естьЕда(BoryaEntity who) {
      for (int i = 0; i < who.bag().getContainerSize(); i++) {
         ItemStack s = who.bag().getItem(i);
         if (s.has(DataComponents.FOOD) && !s.is(Items.GOLDEN_APPLE) && !s.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            return true;
         }
      }

      return false;
   }

   private void домой(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п, String почему) {
      п.бросил = почему;
      п.шаг = ш.есть() ? СвояШахта.Шаг.НАВЕРХ : СвояШахта.Шаг.ОТДАТЬ;
      this.кончитьДобычу(who, мир, п, почему);
      who.кирка().самОт = null;
      this.поиск = null;
      this.план.clear();
      this.неДошёл = 0;
      this.иду = null;
      this.наЭтаже = -1;
      this.поЛестнице = false;
      this.срывов = 0;
      this.дошёлДо = -1;
      this.неЧинится = null;
      this.чиню = null;
      if (this.вылазка != null) {
         this.вылазка.назад = true;
      }

      if (this.бью != null) {
         мир.destroyBlockProgress(who.getId(), this.бью, -1);
         this.бью = null;
      }

      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0434\u043e\u043c\u043e\u0439 ({}): \u0440\u0443\u0434\u044b {} \u0438\u0437 {} ({}/{}/{}), \u043f\u0440\u043e\u0448\u043b\u043e {} \u0441, \u044f \u0432 {}",
            new Object[]{
               почему, п.всего(), п.норма, п.добыто[0], п.добыто[1], п.добыто[2], (мир.getGameTime() - п.начат) / 20L, who.blockPosition().toShortString()
            }
         );
   }

   private void послеОпасности(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п, СвояШахта.Согнали с) {
      if (мир.getGameTime() - this.согналиВ >= 600L) {
         п.согнали++;
      }

      this.согналиВ = мир.getGameTime();
      BlockPos я = who.blockPosition();
      boolean былВПещере = this.прерванВПещере || this.вылазка != null;
      this.вылазка = null;
      BlockPos где = this.прерванГде != null ? this.прерванГде : я;
      Кирка к = who.кирка();
      if (к.жила != null) {
         BlockPos было = к.самОт;
         к.самОт = было != null ? было : я.immutable();
         к.бросить(мир, "\u043e\u043f\u0430\u0441\u043d\u043e\u0435 \u043c\u0435\u0441\u0442\u043e");
         к.самОт = было;
      }

      int стенаНа = -1;
      BlockPos стенаКлетка = с.стена().isEmpty() ? null : с.стена().get(0);

      for (int i = 0; i < ш.ступени().size() && стенаНа < 0; i++) {
         BlockPos ст = ш.ступени().get(i);

         for (BlockPos кл : с.стена()) {
            if (ст.getX() == кл.getX() && ст.getZ() == кл.getZ() && кл.getY() >= ст.getY() && кл.getY() <= ст.getY() + 2) {
               стенаНа = i;
               стенаКлетка = кл;
               break;
            }
         }
      }

      int ступень = ш.гдеЯ(who);
      int этаж = ступень < 0 ? ш.этажГде(who) : -1;
      if (ступень < 0) {
         ступень = этаж >= 0 && ш.этаж(этаж).начат() ? ш.ступени().indexOf(ш.этаж(этаж).площадка()) : ш.ближняя(who);
      }

      boolean домЗаСтеной = стенаНа >= 0 && (стенаНа < ступень || стенаНа == ступень && стенаКлетка.getY() >= я.getY());
      if (!домЗаСтеной && стенаНа < 0 && стенаКлетка != null && этаж >= 0 && ш.этаж(этаж).начат()) {
         СвояШахта.Этаж э = ш.этаж(этаж);
         BlockPos п0 = э.площадка();
         домЗаСтеной = э.коридорГде(стенаКлетка) >= 0 && э.коридорГде(стенаКлетка) == э.коридорГде(я) && стенаКлетка.distManhattan(п0) < я.distManhattan(п0);
      }

      if (домЗаСтеной) {
         this.камня = 2;
         ЗлойВШахте.ходЗлых(who, мир, this.камня);
         int брошено = стенаНа >= 1 ? ш.обрезать(стенаНа - 1) : 0;
         if (этаж >= 0 && стенаНа < 0) {
            int коридор = ш.этаж(этаж).коридорГде(я);
            if (коридор >= 0) {
               ш.этаж(этаж).закрыть(коридор);
            }
         }

         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0442\u0443\u0442 \u043e\u043f\u0430\u0441\u043d\u043e (\u0437\u043b\u043e\u0439 \u0431\u044b\u043b \u0432 {}), \u043e\u043d \u043c\u0435\u0436\u0434\u0443 \u043c\u043d\u043e\u0439 \u0438 \u0432\u044b\u0445\u043e\u0434\u043e\u043c: \u0434\u043e\u043c\u043e\u0439, \u043d\u0430\u0432\u0435\u0440\u0445 \u0432\u044b\u0431\u0435\u0440\u0443\u0441\u044c \u0441\u0430\u043c{}; \u0441\u043e\u0433\u043d\u0430\u043b\u0438 {} \u0440\u0430\u0437 \u0437\u0430 \u043f\u043e\u0445\u043e\u0434; \u044f \u0432 {}",
               new Object[]{
                  с.злой().toShortString(),
                  брошено > 0
                     ? ", \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0443 \u043e\u0442 \u0441\u0442\u0435\u043d\u044b \u0432\u043d\u0438\u0437 \u0431\u0440\u043e\u0441\u0430\u044e (\u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439 "
                        + брошено
                        + ")"
                     : "",
                  п.согнали,
                  я.toShortString()
               }
            );
         this.вылазка = null;
         if (п.шаг == СвояШахта.Шаг.ВНИЗ) {
            this.домой(who, мир, ш, п, "\u0437\u043b\u044b\u0435");
         }

         this.вылазка = null;
         this.выбираюсь = true;
         ш.наверхСам(true);
         this.послалВ = who.tickCount - 20;
      } else {
         int ниже = -1;

         for (int i = ступень + 1; стенаНа < 0 && !былВПещере && this.прерванЭтаж < 0 && i < ш.ступени().size() && ниже < 0; i++) {
            if (ш.ступени().get(i).closerThan(с.злой(), 8.0)) {
               ниже = i;
            }
         }

         String что;
         if (стенаНа < 0 && ниже < 0) {
            if (былВПещере) {
               что = "\u0432 \u0442\u0443 \u043f\u0435\u0449\u0435\u0440\u0443 \u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0435 \u0437\u0430\u0433\u043b\u044f\u043d\u0443";
            } else if (this.прерванЭтаж >= 0 && ш.этаж(this.прерванЭтаж).начат()) {
               СвояШахта.Этаж э = ш.этаж(this.прерванЭтаж);
               int коридор = э.коридорГде(где);
               if (коридор < 0) {
                  СвояШахта.Забой з = э.следующий();
                  коридор = з == null ? -1 : з.коридор();
               }

               if (коридор >= 0) {
                  э.закрыть(коридор);
               }

               что = коридор < 0
                  ? "\u044d\u0442\u0430\u0436 " + (this.прерванЭтаж + 1) + " \u0438 \u0442\u0430\u043a \u043a\u043e\u043d\u0447\u0435\u043d"
                  : "\u043a\u043e\u0440\u0438\u0434\u043e\u0440 \u044d\u0442\u0430\u0436\u0430 "
                     + (this.прерванЭтаж + 1)
                     + (коридор == 0 ? " \u0432\u043f\u0440\u0430\u0432\u043e" : " \u0432\u043b\u0435\u0432\u043e")
                     + " \u043e\u0442 \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u044b \u0431\u0440\u043e\u0441\u0430\u044e, "
                     + (
                        э.следующий() == null
                           ? "\u044d\u0442\u0430\u0436 \u043a\u043e\u043d\u0447\u0435\u043d"
                           : "\u043a\u043e\u043f\u0430\u044e \u0432 \u0434\u0440\u0443\u0433\u0443\u044e \u0441\u0442\u043e\u0440\u043e\u043d\u0443"
                     );
            } else {
               что = "\u0442\u0443\u0434\u0430 \u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0435 \u043f\u043e\u0439\u0434\u0443";
            }
         } else {
            int до = стенаНа >= 0 ? Math.max(0, стенаНа - 1) : Math.max(0, ступень);
            int брошеноx = ш.обрезать(до);
            this.план.clear();
            this.поиск = null;
            this.упёрлась = false;
            this.безТрассы = 0;
            что = "\u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0443 \u043d\u0438\u0436\u0435 \u0441\u0442\u0443\u043f\u0435\u043d\u0438 "
               + до
               + " \u0431\u0440\u043e\u0441\u0430\u044e (\u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439 "
               + брошеноx
               + "), \u043d\u043e\u0432\u0443\u044e \u043f\u043e\u0432\u0435\u0434\u0443 \u0432 \u0441\u0442\u043e\u0440\u043e\u043d\u0443";
         }

         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0442\u0443\u0442 \u043e\u043f\u0430\u0441\u043d\u043e (\u0437\u043b\u043e\u0439 \u0431\u044b\u043b \u0432 {}): {}; \u0441\u043e\u0433\u043d\u0430\u043b\u0438 {} \u0440\u0430\u0437 \u0437\u0430 \u043f\u043e\u0445\u043e\u0434; \u044f \u0432 {}",
               new Object[]{с.злой().toShortString(), что, п.согнали, я.toShortString()}
            );
         if (п.согнали >= 3 && п.шаг == СвояШахта.Шаг.ВНИЗ) {
            this.домой(who, мир, ш, п, "\u0437\u043b\u044b\u0435");
         }
      }
   }

   private void место(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п) {
      if (ш.есть()) {
         п.шаг = СвояШахта.Шаг.ВНИЗ;
      } else {
         if (this.местаПохода != п.начат) {
            this.местаПохода = п.начат;
            this.плохиеМеста.clear();
            this.неДойти.clear();
         }

         if (!this.назадСчитан(who, мир, п)) {
            this.что = "\u0438\u0449\u0435\u0442 \u043c\u0435\u0441\u0442\u043e \u0434\u043b\u044f \u0448\u0430\u0445\u0442\u044b";
            this.стоять(who);
         } else {
            if (this.кандидат == null) {
               this.кандидат = this.найтиМесто(who, мир);
               if (this.кандидат == null) {
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043c\u0435\u0441\u0442\u0430 \u0434\u043b\u044f \u0432\u0445\u043e\u0434\u0430 \u043d\u0435\u0442 (\u0441\u043c\u043e\u0442\u0440\u0435\u043b {} \u043c\u0435\u0441\u0442, \u043d\u0435 \u0434\u043e\u0448\u0451\u043b \u0434\u043e {})",
                        this.плохиеМеста.size(),
                        this.неДойти.size()
                     );
                  this.назад = null;
                  this.домой(who, мир, ш, п, "\u043d\u0435\u0442 \u043c\u0435\u0441\u0442\u0430");
                  return;
               }

               this.неДошёл = 0;
               HomeMemory.Дом дом = who.дом().дом();
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043c\u0435\u0441\u0442\u043e \u0432\u0445\u043e\u0434\u0430 {}, \u043e\u0442 \u043a\u0440\u0430\u044f \u0434\u043e\u043c\u0430 {}",
                     this.кандидат.toShortString(),
                     дом == null
                        ? "\u0434\u043e\u043c\u0430 \u043d\u0435\u0442"
                        : String.format(Locale.ROOT, "%.0f \u0431\u043b", ЗапасБлоков.отКраяДома(дом, this.кандидат.getX() + 0.5, this.кандидат.getZ() + 0.5))
                  );
            }

            this.что = "\u0438\u0449\u0435\u0442 \u043c\u0435\u0441\u0442\u043e \u0434\u043b\u044f \u0448\u0430\u0445\u0442\u044b";
            if (who.distanceToSqr(Vec3.atBottomCenterOf(this.кандидат)) > 6.25) {
               this.идти(who, this.кандидат, false);
               if (this.неДошёл >= 6) {
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0434\u043e \u043c\u0435\u0441\u0442\u0430 {} \u043d\u0435 \u0434\u043e\u0439\u0442\u0438 (\u044f \u0432 {}): \u0440\u044f\u0434\u043e\u043c \u0441 \u043d\u0438\u043c \u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0435 \u0438\u0449\u0443; \u0442\u0430\u043a\u0438\u0445 \u043c\u0435\u0441\u0442 {}",
                        new Object[]{this.кандидат.toShortString(), who.blockPosition().toShortString(), this.неДойти.size() + 1}
                     );
                  this.плохиеМеста.add(this.кандидат.asLong());
                  this.неДойти.add(this.кандидат);
                  this.кандидат = null;
                  this.иду = null;
                  this.неДошёл = 0;
                  if (this.неДойти.size() >= 4) {
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043c\u0435\u0441\u0442\u0430 \u0434\u043b\u044f \u0432\u0445\u043e\u0434\u0430 \u043d\u0435\u0442: \u043d\u0435 \u0434\u043e\u0448\u0451\u043b \u0434\u043e {} \u043c\u0435\u0441\u0442",
                           this.неДойти.size()
                        );
                     this.домой(who, мир, ш, п, "\u043d\u0435\u0442 \u043c\u0435\u0441\u0442\u0430");
                  }
               }
            } else {
               this.стоять(who);
               if (this.поиск == null) {
                  this.поиск = new Трасса(мир, who, ш, this.кандидат, -1, -58);
               }

               if (this.поиск.шаг(1000)) {
                  List<BlockPos> путь = this.поиск.путь();
                  int узлов = this.поиск.узлов();
                  boolean доДна = this.поиск.доЦели();
                  this.поиск = null;
                  if (путь != null && !путь.isEmpty() && путь.get(путь.size() - 1).getY() <= СвояШахта.ЭТАЖИ[0]) {
                     ш.основать(this.кандидат);
                     this.назад = null;
                     this.план.clear();
                     this.план.addAll(путь);
                     п.шаг = СвояШахта.Шаг.ВНИЗ;
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0432\u0445\u043e\u0434 \u0432 {}, \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0430 {}: \u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439 {}, \u043f\u043e\u0432\u043e\u0440\u043e\u0442\u043e\u0432 {}, \u0443\u0437\u043b\u043e\u0432 \u043f\u043e\u0438\u0441\u043a\u0430 {}",
                           new Object[]{
                              this.кандидат.toShortString(),
                              доДна
                                 ? "\u0434\u043e \u0434\u043d\u0430"
                                 : "\u0434\u043e \u0432\u044b\u0441\u043e\u0442\u044b "
                                    + путь.get(путь.size() - 1).getY()
                                    + " (\u0434\u043e \u0434\u043d\u0430 \u043d\u0435 \u043f\u0440\u043e\u0439\u0442\u0438)",
                              путь.size(),
                              повороты(this.кандидат, путь),
                              узлов
                           }
                        );
                     this.кандидат = null;
                  } else {
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043e\u0442 {} \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0443 \u043d\u0435 \u043f\u0440\u043e\u043b\u043e\u0436\u0438\u0442\u044c (\u0443\u0437\u043b\u043e\u0432 {}): \u0438\u0449\u0443 \u0434\u0440\u0443\u0433\u043e\u0435 \u043c\u0435\u0441\u0442\u043e",
                           this.кандидат.toShortString(),
                           узлов
                        );
                     this.плохиеМеста.add(this.кандидат.asLong());
                     this.кандидат = null;
                     if (this.плохиеМеста.size() >= 8) {
                        this.домой(who, мир, ш, п, "\u043d\u0435\u0442 \u043c\u0435\u0441\u0442\u0430");
                     }
                  }
               }
            }
         }
      }
   }

   private static int повороты(BlockPos от, List<BlockPos> путь) {
      int повороты = 0;
      int было = -1;
      BlockPos прошлая = от;

      for (BlockPos с : путь) {
         int сторона = Трасса.сторона(прошлая, с);
         if (было >= 0 && сторона != было) {
            повороты++;
         }

         было = сторона;
         прошлая = с;
      }

      return повороты;
   }

   private BlockPos найтиМесто(BoryaEntity who, ServerLevel мир) {
      Set<Long> назад = this.назад;
      BlockPos место = this.найтиМесто(who, мир, назад);
      if (назад == null) {
         return место;
      } else {
         BlockPos безПравила = this.найтиМесто(who, мир, (Set<Long>)null);
         if (место == null) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043c\u0435\u0441\u0442 \u0432\u0445\u043e\u0434\u0430, \u043e\u0442\u043a\u0443\u0434\u0430 \u0434\u043e\u0439\u0434\u0443 \u043d\u0430\u0437\u0430\u0434 \u043f\u0435\u0448\u043a\u043e\u043c, \u043d\u0435\u0442 (\u043a\u043b\u0435\u0442\u043e\u043a \u043e\u0431\u0445\u043e\u0434\u0430 {}): \u0431\u0435\u0440\u0443, \u043a\u0430\u043a \u0440\u0430\u043d\u044c\u0448\u0435, {}",
                  назад.size(),
                  безПравила == null ? "\u0438 \u0442\u0430\u043a \u043c\u0435\u0441\u0442\u0430 \u043d\u0435\u0442" : безПравила.toShortString()
               );
            return безПравила;
         } else {
            if (!место.equals(безПравила)) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043c\u0435\u0441\u0442\u043e \u0432\u0445\u043e\u0434\u0430 {} \u0432\u043c\u0435\u0441\u0442\u043e \u0431\u043b\u0438\u0436\u043d\u0435\u0433\u043e {}: \u043e\u0442 \u0431\u043b\u0438\u0436\u043d\u0435\u0433\u043e \u043f\u0435\u0448\u043a\u043e\u043c \u043d\u0430\u0437\u0430\u0434 \u043d\u0435 \u0434\u043e\u0439\u0442\u0438",
                     место.toShortString(),
                     безПравила == null ? "\u2014" : безПравила.toShortString()
                  );
            }

            return место;
         }
      }
   }

   private BlockPos найтиМесто(BoryaEntity who, ServerLevel мир, Set<Long> назад) {
      int[] счёт = new int[НЕ_ВХОД.length];
      BlockPos место = this.найтиМесто(who, мир, true, счёт, назад);
      if (место != null) {
         return место;
      } else {
         int[] проще = new int[НЕ_ВХОД.length];
         место = this.найтиМесто(who, мир, false, проще, назад);
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0445\u043e\u0440\u043e\u0448\u0435\u0433\u043e \u043c\u0435\u0441\u0442\u0430 \u0434\u043b\u044f \u0432\u0445\u043e\u0434\u0430 \u043d\u0435\u0442 ({}); {}",
               почемуНет(счёт),
               место == null
                  ? "\u0438 \u043f\u043e\u043f\u0440\u043e\u0449\u0435 \u043d\u0435\u0442 (" + почемуНет(проще) + ")"
                  : "\u0431\u0435\u0440\u0443 \u043f\u043e\u043f\u0440\u043e\u0449\u0435, \u043d\u0430 \u0441\u044b\u043f\u0443\u0447\u0435\u043c \u0438\u043b\u0438 \u043f\u043e\u0434 \u043b\u0438\u0441\u0442\u0432\u043e\u0439: "
                     + место.toShortString()
            );
         return место;
      }
   }

   private boolean назадСчитан(BoryaEntity who, ServerLevel мир, СвояШахта.Поход п) {
      if (this.назадПоход == п.начат && this.назадГотов) {
         return true;
      } else {
         HomeMemory.Дом дом = who.дом().дом();
         BlockPos я = who.blockPosition();
         int cx = дом != null ? (int)Math.floor(дом.x()) : я.getX();
         int cz = дом != null ? (int)Math.floor(дом.z()) : я.getZ();
         int размах = (дом != null ? 96 : 24) + 8;
         double рост = who.getBbHeight();
         if (this.назадПоход != п.начат || this.назадОчередь == null) {
            this.назадПоход = п.начат;
            this.назадГотов = false;
            this.назадТиков = 0;
            this.назад = new HashSet<>();
            this.назадОчередь = new ArrayDeque<>();
            if (Terrain.standable(мир, я, рост) && this.назад.add(я.asLong())) {
               this.назадОчередь.add(я);
            }

            for (int dx = -4; дом != null && dx <= 4; dx++) {
               for (int dz = -4; dz <= 4; dz++) {
                  for (int dy = -1; dy <= 1; dy++) {
                     BlockPos к = BlockPos.containing(дом.x() + dx, дом.низ() + dy, дом.z() + dz);
                     if (Math.hypot(к.getX() + 0.5 - дом.x(), к.getZ() + 0.5 - дом.z()) <= 3.5
                        && мир.hasChunkAt(к)
                        && !Terrain.wet(мир, к)
                        && Terrain.standable(мир, к, рост)
                        && this.назад.add(к.asLong())) {
                        this.назадОчередь.add(к);
                     }
                  }
               }
            }
         }

         ArrayDeque<BlockPos> очередь = this.назадОчередь;
         Set<Long> были = this.назад;
         int взято = 0;
         this.назадТиков++;

         while (!очередь.isEmpty() && были.size() < 40000 && взято++ < 500) {
            BlockPos сюда = очередь.poll();

            for (Direction сторона : Plane.HORIZONTAL) {
               for (int dyx : НАЗАД_ШАГИ) {
                  BlockPos оттуда = сюда.relative(сторона).above(dyx);
                  if (Math.abs(оттуда.getX() - cx) <= размах
                     && Math.abs(оттуда.getZ() - cz) <= размах
                     && !были.contains(оттуда.asLong())
                     && мир.hasChunkAt(оттуда)
                     && !Terrain.wet(мир, оттуда)
                     && Terrain.standable(мир, оттуда, рост)) {
                     boolean пусто = true;

                     for (int y = 2; y <= dyx + 1 && пусто; y++) {
                        BlockPos над = сюда.above(y);
                        пусто = мир.getBlockState(над).getCollisionShape(мир, над).isEmpty();
                     }

                     if (пусто) {
                        были.add(оттуда.asLong());
                        очередь.add(оттуда);
                     }
                  }
               }
            }
         }

         if (!очередь.isEmpty() && были.size() < 40000) {
            return false;
         } else {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043e\u0442\u043a\u0443\u0434\u0430 \u0434\u043e\u0439\u0434\u0443 \u043d\u0430\u0437\u0430\u0434 \u043f\u0435\u0448\u043a\u043e\u043c: \u043a\u043b\u0435\u0442\u043e\u043a {}{}, \u0441\u043e\u0441\u0447\u0438\u0442\u0430\u043d\u043e \u0437\u0430 {} \u0442\u0438\u043a\u043e\u0432",
                  new Object[]{
                     были.size(),
                     очередь.isEmpty() ? "" : " (\u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0435 \u0441\u0447\u0438\u0442\u0430\u044e)",
                     this.назадТиков
                  }
               );
            this.назадГотов = true;
            this.назадОчередь = null;
            return true;
         }
      }
   }

   private static String почемуНет(int[] счёт) {
      StringBuilder с = new StringBuilder();

      for (int i = 1; i < счёт.length; i++) {
         if (счёт[i] > 0) {
            с.append(с.length() == 0 ? "" : ", ").append(НЕ_ВХОД[i]).append(' ').append(счёт[i]);
         }
      }

      return с.length() == 0
         ? "\u043a\u043b\u0435\u0442\u043e\u043a \u0432 \u043a\u043e\u043b\u044c\u0446\u0435 \u043d\u0435\u0442"
         : "\u043a\u043b\u0435\u0442\u043e\u043a: " + с;
   }

   private BlockPos найтиМесто(BoryaEntity who, ServerLevel мир, boolean строго, int[] счёт, Set<Long> назад) {
      HomeMemory.Дом дом = who.дом().дом();
      BlockPos я = who.blockPosition();
      int cx = дом != null ? (int)Math.floor(дом.x()) : я.getX();
      int cz = дом != null ? (int)Math.floor(дом.z()) : я.getZ();
      int размах = дом != null ? 96 : 24;
      BlockPos лучшее = null;
      double лучше = Double.MAX_VALUE;
      MutableBlockPos p = new MutableBlockPos();

      for (int dx = -размах; dx <= размах; dx += 2) {
         for (int dz = -размах; dz <= размах; dz += 2) {
            int x = cx + dx;
            int z = cz + dz;
            p.set(x, я.getY(), z);
            if (дом != null) {
               double край = ЗапасБлоков.отКраяДома(дом, x + 0.5, z + 0.5);
               if (край < 36.0 || край > 64.0) {
                  continue;
               }
            } else {
               double даль = Math.hypot(dx, dz);
               if (даль < 6.0 || даль > 24.0) {
                  continue;
               }
            }

            if (!мир.isLoaded(p)) {
               счёт[9]++;
            } else {
               int y = мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
               p.set(x, y, z);
               double дальx = p.distSqr(я);
               if (!(дальx >= лучше)) {
                  if (this.плохиеМеста.contains(p.asLong())) {
                     счёт[7]++;
                  } else {
                     boolean тотЖеБерег = false;

                     for (BlockPos н : this.неДойти) {
                        if (Math.hypot(н.getX() - x, н.getZ() - z) < 12.0) {
                           тотЖеБерег = true;
                           break;
                        }
                     }

                     if (тотЖеБерег) {
                        счёт[8]++;
                     } else {
                        int почему = вход(мир, who, p, строго);
                        if (почему != 0) {
                           счёт[почему]++;
                        } else if (назад != null && !назад.contains(p.asLong())) {
                           счёт[10]++;
                        } else {
                           лучшее = p.immutable();
                           лучше = дальx;
                        }
                     }
                  }
               }
            }
         }
      }

      return лучшее;
   }

   private static int вход(ServerLevel мир, BoryaEntity who, BlockPos ноги, boolean строго) {
      BlockPos пол = ноги.below();
      BlockState земля = мир.getBlockState(пол);
      boolean природное = Terrain.natural(земля) || земля.is(BlockTags.TERRACOTTA) || земля.is(Blocks.SANDSTONE) || земля.is(Blocks.RED_SANDSTONE);
      if (природное && земля.isFaceSturdy(мир, пол, Direction.UP) && !земля.is(BlockTags.LEAVES)) {
         if (строго && земля.getBlock() instanceof FallingBlock) {
            return 2;
         } else if (строго && !мир.canSeeSky(ноги)) {
            return 3;
         } else if (!Terrain.standable(мир, ноги, who.getBbHeight())) {
            return 4;
         } else if (Placed.of(мир).естьРядом(ноги, 3)) {
            return 5;
         } else {
            for (BlockPos к : BlockPos.betweenClosed(ноги.offset(-4, -3, -4), ноги.offset(4, 1, 4))) {
               if (!мир.getFluidState(к).isEmpty()) {
                  return 6;
               }
            }

            return 0;
         }
      } else {
         return 1;
      }
   }

   private void вниз(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п) {
      if (!ш.есть()) {
         п.шаг = СвояШахта.Шаг.МЕСТО;
      } else if (this.добывать(who, мир, ш, п)) {
         this.поЛестнице = false;
      } else if (this.вылазка != null) {
         this.поЛестнице = false;
         this.вылазка(who, мир, ш, п);
      } else {
         int я = ш.гдеЯ(who);
         int этаж = this.наЭтаже >= 0 ? this.наЭтаже : (я < 0 ? ш.этажГде(who) : -1);
         if (этаж >= 0 && this.этаж(who, мир, ш, п, этаж, я)) {
            this.поЛестнице = false;
         } else if (я < 0) {
            this.сорвался(who);
            if (this.кЛестнице(who, мир, ш)) {
               this.домой(who, мир, ш, п, "\u0434\u043e \u0448\u0430\u0445\u0442\u044b \u043d\u0435 \u0434\u043e\u0439\u0442\u0438");
            }
         } else {
            this.выбираюсь = false;
            this.кСтупени = null;
            if (я != this.осмотрелНа) {
               this.осмотрелНа = я;
               if (this.вПещеру(who, мир, ш, п)) {
                  return;
               }
            }

            BlockPos ступень = ш.ступени().get(я);
            int пояс = СвояШахта.пояс(ступень.getY());
            п.перенестиВниз(пояс);
            boolean конец = я == ш.ступени().size() - 1 && (ступень.getY() <= -58 || this.упёрлась);
            if (п.надо(пояс) && (СвояШахта.высотаЭтажа(пояс, ступень.getY()) || конец)) {
               СвояШахта.Этаж э = ш.этаж(пояс);
               boolean новый = !э.начат()
                  ? ступень.getY() == СвояШахта.ЭТАЖИ[пояс] || конец
                  : !э.площадка().equals(ступень)
                     && э.следующий() == null
                     && (пояс == 2 ? ступень.getY() > э.площадка().getY() : ступень.getY() < э.площадка().getY());
               if (новый) {
                  int вдоль = я > 0 ? Трасса.сторона(ш.ступени().get(я - 1), ступень) : 0;
                  ш.начатьЭтаж(пояс, ступень, Math.max(0, вдоль));
                  this.этажПройден[пояс] = false;
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043d\u0430\u0447\u0438\u043d\u0430\u044e \u044d\u0442\u0430\u0436 \u043f\u043e\u044f\u0441\u0430 {} \u043d\u0430 \u0432\u044b\u0441\u043e\u0442\u0435 {} \u043e\u0442 \u043f\u043b\u043e\u0449\u0430\u0434\u043a\u0438 {}",
                        new Object[]{пояс + 1, ступень.getY(), ступень.toShortString()}
                     );
               }

               if (э.начат() && э.площадка().equals(ступень) && !this.этажПройден[пояс]) {
                  if (э.следующий() != null) {
                     this.наЭтаже = пояс;
                     this.пустых = 0;
                     return;
                  }

                  this.этажПройден[пояс] = true;
               }
            }

            int низ = ш.ступени().size() - 1;
            if (я < низ) {
               if (я > this.дошёлДо) {
                  this.дошёлДо = я;
                  this.срывов = 0;
                  this.дело(who);
               }

               if (!this.чинить(who, мир, ш, п, я, я + 1)) {
                  this.что = "\u0441\u043f\u0443\u0441\u043a\u0430\u0435\u0442\u0441\u044f";
                  this.поЛестнице = true;
                  this.идти(who, ш.ступени().get(Math.min(низ, я + 6)), this.срывов < 2);
                  if (this.неДошёл >= 6 || this.срывов >= 6) {
                     this.домой(who, мир, ш, п, "\u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0443 \u0437\u0430\u0432\u0430\u043b\u0438\u043b\u043e");
                  }
               }
            } else if (ш.низ().getY() > -58 && !this.упёрлась) {
               this.копатьСтупень(who, мир, ш, п);
            } else {
               int последний = СвояШахта.пояс(ш.низ().getY());
               СвояШахта.Этаж нижний = ш.этаж(последний);
               if (п.надо(последний) && нижний.начат() && нижний.следующий() == null) {
                  int выше = нижний.площадка().getY() + 5;
                  int к = -1;

                  for (int i = ш.ступени().size() - 1; i >= 0 && СвояШахта.пояс(выше) == последний && выше <= ш.низ().getY() + 20; i--) {
                     if (ш.ступени().get(i).getY() == выше) {
                        к = i;
                        break;
                     }
                  }

                  if (к >= 0) {
                     this.что = "\u043f\u043e\u0434\u043d\u0438\u043c\u0430\u0435\u0442\u0441\u044f \u043d\u0430 \u044d\u0442\u0430\u0436 \u0432\u044b\u0448\u0435";
                     this.идти(who, ш.ступени().get(к), true);
                     return;
                  }
               }

               this.домой(
                  who,
                  мир,
                  ш,
                  п,
                  this.упёрлась ? "\u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0430 \u0443\u043f\u0451\u0440\u043b\u0430\u0441\u044c" : "\u0434\u043d\u043e"
               );
            }
         }
      }
   }

   private boolean вПещеру(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п) {
      BlockPos я = who.blockPosition();
      if (я.equals(this.окноСмотрел) || !п.надо(СвояШахта.пояс(я.getY())) || !ш.место(я) || !Where.подЗемлёй(мир, я)) {
         return false;
      } else if (!БЕЗ_МНОГО_ЗЛЫХ && ЗлойВШахте.многоЗлых(who, мир) != null) {
         return false;
      } else {
         this.окноСмотрел = я.immutable();
         BlockPos куда = Вылазка.дальше(мир, who, ш, я, this.дошёл, true);
         if (куда == null) {
            return false;
         } else {
            this.вылазка = new Вылазка(я, who.tickCount);
            this.вылазка.путь.add(куда);
            this.неДошёл = 0;
            this.осмотрелТут = null;
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0438\u0437 {} \u0432\u0438\u0434\u0435\u043d \u043f\u0440\u043e\u0445\u043e\u0434 \u0432 \u043f\u0435\u0449\u0435\u0440\u0443, \u0433\u0434\u0435 \u044f \u043d\u0435 \u0431\u044b\u043b: \u0437\u0430\u0433\u043b\u044f\u043d\u0443 (\u043f\u0435\u0440\u0432\u0430\u044f \u0442\u043e\u0447\u043a\u0430 {})",
                  я.toShortString(),
                  куда.toShortString()
               );
            return true;
         }
      }
   }

   private void вылазка(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п) {
      Вылазка в = this.вылазка;
      BlockPos я = who.blockPosition();
      if (!в.назад) {
         String хватит = !п.надо(СвояШахта.пояс(в.окно.getY()))
            ? "\u0434\u043e\u043b\u044f \u043f\u043e\u044f\u0441\u0430 \u043d\u0430\u0431\u0440\u0430\u043d\u0430"
            : (
               who.tickCount - в.начал > 3600
                  ? "\u0442\u0440\u0438 \u043c\u0438\u043d\u0443\u0442\u044b \u043f\u0440\u043e\u0448\u043b\u0438"
                  : (в.длина() > 48.0 ? "\u0434\u0430\u043b\u0435\u043a\u043e \u043e\u0442 \u0448\u0430\u0445\u0442\u044b" : null)
            );
         if (хватит != null) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0438\u0437 \u043f\u0435\u0449\u0435\u0440\u044b \u043d\u0430\u0437\u0430\u0434 ({}); \u0442\u043e\u0447\u0435\u043a \u043f\u0443\u0442\u0438 {}, \u0440\u0443\u0434\u044b {} \u0438\u0437 {}",
                  new Object[]{хватит, в.путь.size(), п.всего(), п.норма}
               );
            в.назад = true;
         }
      }

      this.что = в.назад
         ? "\u0432\u043e\u0437\u0432\u0440\u0430\u0449\u0430\u0435\u0442\u0441\u044f \u0438\u0437 \u043f\u0435\u0449\u0435\u0440\u044b"
         : "\u043e\u0441\u043c\u0430\u0442\u0440\u0438\u0432\u0430\u0435\u0442 \u043f\u0435\u0449\u0435\u0440\u0443";
      BlockPos цель = в.путь.isEmpty() ? в.окно : в.путь.get(в.путь.size() - 1);
      boolean тут = Math.abs(я.getY() - цель.getY()) <= 1 && who.distanceToSqr(Vec3.atBottomCenterOf(цель)) <= 1.6900000000000002;
      if (!тут) {
         this.идти(who, цель, true);
         if (this.неДошёл >= 3) {
            this.неДошёл = 0;
            this.иду = null;
            if (в.путь.isEmpty()) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0438\u0437 \u043f\u0435\u0449\u0435\u0440\u044b \u043a \u043e\u043a\u043d\u0443 {} \u043d\u0435 \u043f\u0440\u043e\u0439\u0442\u0438; \u044f \u0432 {}",
                     в.окно.toShortString(),
                     я.toShortString()
                  );
               this.вылазка = null;
            } else {
               ш.крошка(в.путь.get(в.путь.size() - 1));
               в.путь.remove(в.путь.size() - 1);
            }
         }
      } else {
         this.неДошёл = 0;
         if (в.путь.isEmpty()) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0432\u0435\u0440\u043d\u0443\u043b\u0441\u044f \u0438\u0437 \u043f\u0435\u0449\u0435\u0440\u044b \u0432 \u0441\u0432\u043e\u0439 \u0445\u043e\u0434 {}; \u0440\u0443\u0434\u044b {} \u0438\u0437 {}",
                  new Object[]{в.окно.toShortString(), п.всего(), п.норма}
               );
            this.вылазка = null;
            this.осмотрелНа = -2;
            this.осмотрелТут = null;
         } else if (в.назад) {
            ш.крошка(цель);
            в.путь.remove(в.путь.size() - 1);
         } else {
            ш.крошка(цель);
            this.дело(who);
            BlockPos дальше = Вылазка.дальше(мир, who, ш, я, this.дошёл, false);
            if (дальше == null) {
               в.путь.remove(в.путь.size() - 1);
            } else {
               в.путь.add(дальше);
            }
         }
      }
   }

   private boolean кЛестнице(BoryaEntity who, ServerLevel мир, СвояШахта ш) {
      boolean наверху = Surface.outside(мир, who.blockPosition());
      if (this.выбираюсь && !наверху) {
         this.что = "\u0432\u044b\u0431\u0438\u0440\u0430\u0435\u0442\u0441\u044f \u043d\u0430\u0432\u0435\u0440\u0445";
         if (!this.иду(who) && who.tickCount - this.послалВ >= 20) {
            who.пешком(false);
            if (who.выбратьсяНаверх()) {
               this.trip = who.trip();
               this.послалВ = who.tickCount;
            }
         }

         return false;
      } else {
         if (this.выбираюсь) {
            this.выбираюсь = false;
            this.неДошёл = 0;
            this.кСтупени = null;
         }

         if (this.кСтупени == null || !ш.место(this.кСтупени)) {
            int ближняя = наверху ? 0 : ш.ближняя(who);
            this.кСтупени = ш.ступени().get(ближняя);
            this.кСтупениВход = ближняя == 0;
         }

         this.что = this.кСтупениВход
            ? "\u0438\u0434\u0451\u0442 \u043a \u0441\u0432\u043e\u0435\u0439 \u0448\u0430\u0445\u0442\u0435"
            : "\u0432\u043e\u0437\u0432\u0440\u0430\u0449\u0430\u0435\u0442\u0441\u044f \u043d\u0430 \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0443";
         this.идти(who, this.кСтупени, false);
         if (this.неДошёл >= 3) {
            this.кСтупени = null;
            if (наверху) {
               return true;
            }

            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0434\u043e \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u044b \u043e\u0442\u0441\u044e\u0434\u0430 \u043d\u0435 \u0434\u043e\u0439\u0442\u0438, \u0432\u044b\u0431\u0438\u0440\u0430\u044e\u0441\u044c \u043d\u0430\u0432\u0435\u0440\u0445 \u0438 \u043f\u043e\u0439\u0434\u0443 \u043a \u0432\u0445\u043e\u0434\u0443; \u044f \u0432 {}",
                  who.blockPosition().toShortString()
               );
            this.выбираюсь = true;
            this.неДошёл = 0;
            this.стоять(who);
         }

         return false;
      }
   }

   private boolean этаж(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п, int пояс, int наСтупени) {
      СвояШахта.Этаж э = ш.этаж(пояс);
      if (!э.начат()) {
         this.наЭтаже = -1;
         return false;
      } else {
         this.наЭтаже = пояс;
         BlockPos я = who.blockPosition();
         if (!я.equals(this.осмотрелТут)) {
            this.осмотрелТут = я.immutable();
            if (this.вПещеру(who, мир, ш, п)) {
               return true;
            }
         }

         boolean нижеНекуда = пояс == СвояШахта.пояс(ш.низ().getY()) && (ш.низ().getY() <= -58 || this.упёрлась);
         if (this.пустых >= 100 && !this.этажПройден[пояс] && !нижеНекуда) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u044d\u0442\u0430\u0436 \u043f\u043e\u044f\u0441\u0430 {} \u043d\u0435 \u0434\u0430\u0451\u0442 \u043d\u0443\u0436\u043d\u043e\u0439 \u0440\u0443\u0434\u044b ({} \u0431\u043b\u043e\u043a\u043e\u0432 \u043a\u0430\u043c\u043d\u044f \u043f\u043e\u0434\u0440\u044f\u0434): \u0438\u0434\u0443 \u043d\u0438\u0436\u0435; \u0440\u0443\u0434\u044b {} \u0438\u0437 {} ({}/{}/{})",
                  new Object[]{пояс + 1, this.пустых, п.всего(), п.норма, п.добыто[0], п.добыто[1], п.добыто[2]}
               );
            this.этажПройден[пояс] = true;
         }

         СвояШахта.Забой з = п.надо(пояс) && !this.этажПройден[пояс] ? э.следующий() : null;
         if (з == null) {
            this.этажПройден[пояс] = true;
            if (наСтупени >= 0) {
               this.наЭтаже = -1;
               this.неДошёл = 0;
               this.мостик = 0;
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0441 \u044d\u0442\u0430\u0436\u0430 {} \u0432\u0435\u0440\u043d\u0443\u043b\u0441\u044f \u043d\u0430 \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0443; \u0440\u0443\u0434\u044b {} \u0438\u0437 {} ({}/{}/{})",
                     new Object[]{пояс + 1, п.всего(), п.норма, п.добыто[0], п.добыто[1], п.добыто[2]}
                  );
               return false;
            } else {
               this.что = "\u0432\u043e\u0437\u0432\u0440\u0430\u0449\u0430\u0435\u0442\u0441\u044f \u043d\u0430 \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0443";
               this.идти(who, э.площадка(), true);
               return true;
            }
         } else {
            this.что = з.ветка() < 0
               ? "\u043a\u043e\u043f\u0430\u0435\u0442 \u043a\u043e\u0440\u0438\u0434\u043e\u0440"
               : "\u043a\u043e\u043f\u0430\u0435\u0442 \u0432\u0435\u0442\u043a\u0443";
            if (я.equals(з.от()) || я.getY() == з.от().getY() && who.distanceToSqr(Vec3.atBottomCenterOf(з.от())) <= 0.48999999999999994) {
               Placed твоё = Placed.of(мир);
               if (this.жарко(мир, з.к())) {
                  this.упёрся(э, з, "\u043b\u0430\u0432\u0430 \u0431\u043b\u0438\u0436\u0435 \u0442\u0440\u0451\u0445 \u043a\u043b\u0435\u0442\u043e\u043a");
                  return true;
               } else {
                  for (int i = 1; i >= 0; i--) {
                     BlockPos к = з.к().above(i);
                     BlockState s = мир.getBlockState(к);
                     if (!s.getFluidState().isEmpty()) {
                        this.упёрся(э, з, "\u0432\u043e\u0434\u0430 \u0438\u043b\u0438 \u043b\u0430\u0432\u0430");
                        return true;
                     }

                     if (!Трасса.пусто(мир, к, s)) {
                        if (!Трасса.ломается(мир, who, ш, твоё, к, s)) {
                           this.упёрся(э, з, "\u043d\u0435\u043b\u044c\u0437\u044f \u043b\u043e\u043c\u0430\u0442\u044c");
                           return true;
                        }

                        this.стоять(who);
                        if (ПодЗемлёй.руда(s) != null) {
                           this.бить(who, мир, п, к, s);
                        } else {
                           this.копнуть(who, мир, к, s);
                        }

                        return true;
                     }

                     if (Трасса.вредит(s)) {
                        this.упёрся(э, з, "\u043e\u043f\u0430\u0441\u043d\u043e\u0435");
                        return true;
                     }
                  }

                  BlockPos пол = з.к().below();
                  BlockState подНогами = мир.getBlockState(пол);
                  if (!подНогами.getFluidState().isEmpty()) {
                     this.упёрся(э, з, "\u043f\u043e\u0434 \u0445\u043e\u0434\u043e\u043c \u0432\u043e\u0434\u0430 \u0438\u043b\u0438 \u043b\u0430\u0432\u0430");
                     return true;
                  } else if (!подНогами.isFaceSturdy(мир, пол, Direction.UP)) {
                     if (!Трасса.пусто(мир, пол, подНогами)) {
                        this.упёрся(э, з, "\u043f\u043e\u0434 \u0445\u043e\u0434\u043e\u043c \u043d\u0435 \u043f\u043e\u043b");
                        return true;
                     } else if (this.мостик >= 10) {
                        this.упёрся(
                           э, з, "\u043f\u0440\u043e\u0432\u0430\u043b \u0434\u043b\u0438\u043d\u043d\u0435\u0435 10 \u0431\u043b\u043e\u043a\u043e\u0432"
                        );
                        this.мостик = 0;
                        return true;
                     } else {
                        this.стоять(who);
                        if (!Burrow.поставить(who, мир, пол)) {
                           this.упёрся(э, з, "\u043f\u0440\u043e\u0432\u0430\u043b, \u0430 \u0431\u043b\u043e\u043a\u043e\u0432 \u043d\u0435\u0442");
                           return true;
                        } else {
                           this.мостик++;
                           this.подложил = true;
                           return true;
                        }
                     }
                  } else {
                     if (!this.подложил) {
                        this.мостик = 0;
                     }

                     this.подложил = false;
                     ш.прошёл(пояс, з);
                     this.дело(who);
                     return true;
                  }
               }
            } else {
               this.идти(who, з.от(), true);
               if (this.неДошёл >= 6) {
                  this.упёрся(э, з, "\u043a \u0437\u0430\u0431\u043e\u044e \u043d\u0435 \u043f\u0440\u043e\u0439\u0442\u0438");
               }

               return true;
            }
         }
      }
   }

   private boolean жарко(ServerLevel мир, BlockPos ноги) {
      if (!ноги.equals(this.жарДля)) {
         Heat жар = Heat.of(мир);
         this.жарДля = ноги.immutable();
         this.жарТам = Math.min(Трасса.жарПосле(мир, жар, ноги), Трасса.жарПосле(мир, жар, ноги.above())) <= 3;
      }

      return this.жарТам;
   }

   private void упёрся(СвояШахта.Этаж э, СвояШахта.Забой з, String почему) {
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 {} \u0443\u043f\u0451\u0440\u0441\u044f \u0432 {}: {}",
            new Object[]{з.ветка() < 0 ? "\u043a\u043e\u0440\u0438\u0434\u043e\u0440" : "\u0432\u0435\u0442\u043a\u0430", з.к().toShortString(), почему}
         );
      э.упёрся(з);
      this.неДошёл = 0;
      this.иду = null;
   }

   private void копатьСтупень(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п) {
      BlockPos низ = ш.низ();
      if (this.план.isEmpty()) {
         this.стоять(who);
         this.что = "\u0434\u0443\u043c\u0430\u0435\u0442, \u043a\u0443\u0434\u0430 \u043a\u043e\u043f\u0430\u0442\u044c";
         if (this.поиск == null) {
            List<BlockPos> ступени = ш.ступени();
            int сторона = ступени.size() >= 2 ? Трасса.сторона(ступени.get(ступени.size() - 2), низ) : -1;
            this.поиск = new Трасса(мир, who, ш, низ, сторона, -58);
         }

         if (!this.поиск.шаг(1000)) {
            return;
         }

         List<BlockPos> путь = this.поиск.путь();
         int узлов = this.поиск.узлов();
         this.поиск = null;
         if (путь == null || путь.isEmpty()) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043e\u0442 {} \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0443 \u0434\u0430\u043b\u044c\u0448\u0435 \u043d\u0435 \u043f\u0440\u043e\u043b\u043e\u0436\u0438\u0442\u044c (\u0443\u0437\u043b\u043e\u0432 {}): \u0442\u0443\u0442 \u0435\u0451 \u043a\u043e\u043d\u0435\u0446",
                  низ.toShortString(),
                  узлов
               );
            this.упёрлась = true;
            this.осмотрелНа = -2;
            return;
         }

         this.безТрассы = 0;
         this.план.addAll(путь);
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0442\u0440\u0430\u0441\u0441\u0430 \u043e\u0442 {}: \u0435\u0449\u0451 \u0441\u0442\u0443\u043f\u0435\u043d\u0435\u0439 {}, \u043f\u043e\u0432\u043e\u0440\u043e\u0442\u043e\u0432 {}, \u0443\u0437\u043b\u043e\u0432 \u043f\u043e\u0438\u0441\u043a\u0430 {}",
               new Object[]{низ.toShortString(), путь.size(), повороты(низ, путь), узлов}
            );
      }

      BlockPos след = this.план.peekFirst();
      if (Трасса.сторона(низ, след) >= 0 && след.getY() <= низ.getY() && низ.getY() - след.getY() <= 1) {
         this.что = "\u043a\u043e\u043f\u0430\u0435\u0442 \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0443";
         switch (this.готовить(who, мир, ш, п, низ, след)) {
            case РАБОТАЮ:
               return;
            case НЕЛЬЗЯ:
               this.переложить(who, this.плохоГде, this.плохоПочему);
               return;
            default:
               ш.добавить(след);
               this.план.pollFirst();
               this.дело(who);
         }
      } else {
         this.план.clear();
      }
   }

   private static String вокруг(ServerLevel мир, BoryaEntity who, СвояШахта ш) {
      BlockPos я = who.blockPosition();
      StringBuilder с = new StringBuilder("\u043d\u043e\u0433\u0438 ")
         .append(я.toShortString())
         .append(", \u043d\u0430 \u0437\u0435\u043c\u043b\u0435 ")
         .append(who.onGround());

      for (int dy = 2; dy >= -2; dy--) {
         с.append(" | y").append(dy > 0 ? "+" : "").append(dy).append(":");

         for (int dz = -1; dz <= 1; dz++) {
            с.append(dz == -1 ? " " : " / ");

            for (int dx = -1; dx <= 1; dx++) {
               BlockPos к = я.offset(dx, dy, dz);
               BlockState s = мир.getBlockState(к);
               String имя = s.isAir() ? "." : BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
               с.append(dx == -1 ? "" : " ").append(ш.место(к) ? "(\u0421)" : "").append(имя);
            }
         }
      }

      с.append(" | \u0440\u044f\u0434\u043e\u043c:");
      int рядом = 0;

      for (Entity кто : мир.getEntities(who, who.getBoundingBox().inflate(2.0))) {
         с.append(' ').append(BuiltInRegistries.ENTITY_TYPE.getKey(кто.getType()).getPath()).append('@').append(кто.blockPosition().toShortString());
         if (++рядом >= 8) {
            break;
         }
      }

      if (рядом == 0) {
         с.append(" \u043d\u0438\u043a\u043e\u0433\u043e");
      }

      if (who.getVehicle() != null) {
         с.append(" | \u0441\u0438\u0434\u0438\u0442 \u0432 ").append(BuiltInRegistries.ENTITY_TYPE.getKey(who.getVehicle().getType()).getPath());
      }

      return с.toString();
   }

   private СамВШахту.Ступень нельзя(BlockPos где, String почему) {
      this.плохоГде = где;
      this.плохоПочему = почему;
      return СамВШахту.Ступень.НЕЛЬЗЯ;
   }

   private СамВШахту.Ступень готовить(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п, BlockPos от, BlockPos след) {
      return this.готовить(who, мир, ш, п, от, след, false);
   }

   private СамВШахту.Ступень готовить(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п, BlockPos от, BlockPos след, boolean запас) {
      Placed твоё = Placed.of(мир);
      int выше = след.getY() >= от.getY() && !запас ? 1 : 2;
      if (this.жарко(мир, след)) {
         return this.нельзя(след, "\u043b\u0430\u0432\u0430 \u0431\u043b\u0438\u0436\u0435 \u0442\u0440\u0451\u0445 \u043a\u043b\u0435\u0442\u043e\u043a");
      } else {
         List<BlockPos> клетки = new ArrayList<>(4);
         if (след.getY() > от.getY()) {
            клетки.add(от.above(2));
         }

         for (int i = выше; i >= 0; i--) {
            клетки.add(след.above(i));
         }

         for (BlockPos к : клетки) {
            BlockState s = мир.getBlockState(к);
            if (!s.getFluidState().isEmpty()) {
               return this.нельзя(к, "\u0432\u043e\u0434\u0430 \u0438\u043b\u0438 \u043b\u0430\u0432\u0430");
            }

            if (!Трасса.пусто(мир, к, s)) {
               if (!Трасса.ломается(мир, who, ш, твоё, к, s, this.лазКопает)) {
                  return this.нельзя(к, "\u043d\u0435\u043b\u044c\u0437\u044f \u043b\u043e\u043c\u0430\u0442\u044c");
               }

               this.стоять(who);
               if (ПодЗемлёй.руда(s) != null) {
                  this.бить(who, мир, п, к, s);
               } else {
                  this.копнуть(who, мир, к, s);
               }

               return СамВШахту.Ступень.РАБОТАЮ;
            }

            if (Трасса.вредит(s)) {
               return this.нельзя(к, "\u043e\u043f\u0430\u0441\u043d\u043e\u0435");
            }
         }

         BlockPos верх = след.above(выше);
         if (!мир.getEntitiesOfClass(
               FallingBlockEntity.class, new AABB(след.getX(), след.getY(), след.getZ(), след.getX() + 1.0, след.getY() + 16.0, след.getZ() + 1.0)
            )
            .isEmpty()) {
            this.стоять(who);
            return СамВШахту.Ступень.РАБОТАЮ;
         } else {
            BlockPos над = верх.above();
            BlockState сверху = мир.getBlockState(над);
            if (сверху.getBlock() instanceof FallingBlock
               && FallingBlock.isFree(мир.getBlockState(верх))
               && Трасса.ломается(мир, who, ш, твоё, над, сверху, this.лазКопает)) {
               this.стоять(who);
               this.копнуть(who, мир, над, сверху);
               return СамВШахту.Ступень.РАБОТАЮ;
            } else {
               BlockPos пол = след.below();
               BlockState подНогами = мир.getBlockState(пол);
               if (!подНогами.getFluidState().isEmpty()) {
                  return this.нельзя(
                     пол,
                     "\u043f\u043e\u0434 \u0441\u0442\u0443\u043f\u0435\u043d\u044c\u044e \u0432\u043e\u0434\u0430 \u0438\u043b\u0438 \u043b\u0430\u0432\u0430"
                  );
               } else if (!подНогами.isFaceSturdy(мир, пол, Direction.UP)) {
                  if (!Трасса.пусто(мир, пол, подНогами)) {
                     return this.нельзя(пол, "\u043f\u043e\u0434 \u0441\u0442\u0443\u043f\u0435\u043d\u044c\u044e \u043d\u0435 \u043f\u043e\u043b");
                  } else if (who.getBoundingBox().intersects(new AABB(пол)) && !БЕЗ_СТОРОЖА_ПОДЪЁМА) {
                     if (!who.blockPosition().equals(от) && !who.гдеСтоит().equals(от)) {
                        this.идти(who, от, true);
                     } else {
                        if (!who.blockPosition().equals(от) && !от.equals(this.крайСказал)) {
                           this.крайСказал = от;
                           McFriend.LOGGER
                              .info(
                                 "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0441\u0442\u043e\u044e \u043d\u0430 \u043a\u0440\u0430\u044e \u0441\u0432\u043e\u0435\u0439 \u0441\u0442\u0443\u043f\u0435\u043d\u0438 {}, \u0441\u0435\u0440\u0435\u0434\u0438\u043d\u043e\u0439 \u043d\u0430\u0434 {}: \u0432\u0441\u0442\u0430\u044e \u043d\u0430 \u0441\u0435\u0440\u0435\u0434\u0438\u043d\u0443",
                                 от.toShortString(),
                                 who.blockPosition().toShortString()
                              );
                        }

                        this.стоять(who);
                        Vec3 v = who.getDeltaMovement();
                        who.setDeltaMovement(0.0, v.y, 0.0);
                        who.snapTo(от.getX() + 0.5, who.getY(), от.getZ() + 0.5, who.getYRot(), who.getXRot());
                     }

                     return СамВШахту.Ступень.РАБОТАЮ;
                  } else {
                     this.стоять(who);
                     if (БЕЗ_СТОРОЖА_ПОДЪЁМА && who.getBoundingBox().intersects(new AABB(пол))) {
                        if (who.blockPosition().equals(от)) {
                           Vec3 v = who.getDeltaMovement();
                           who.setDeltaMovement(0.0, v.y, 0.0);
                           who.snapTo(от.getX() + 0.5, who.getY(), от.getZ() + 0.5, who.getYRot(), who.getXRot());
                        } else {
                           this.идти(who, от, true);
                        }

                        return СамВШахту.Ступень.РАБОТАЮ;
                     } else {
                        if (!Burrow.поставить(who, мир, пол)) {
                           McFriend.LOGGER
                              .info(
                                 "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043f\u043e\u0434 \u0441\u0442\u0443\u043f\u0435\u043d\u044c {} \u043d\u0435\u0447\u0435\u0433\u043e \u043f\u043e\u0434\u043b\u043e\u0436\u0438\u0442\u044c",
                                 след.toShortString()
                              );
                           this.домой(who, мир, ш, п, "\u043d\u0435\u0442 \u0431\u043b\u043e\u043a\u043e\u0432");
                        }

                        return СамВШахту.Ступень.РАБОТАЮ;
                     }
                  }
               } else {
                  return СамВШахту.Ступень.ГОТОВА;
               }
            }
         }
      }
   }

   private boolean чинить(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п, int от, int к) {
      BlockPos тут = ш.ступени().get(от);
      BlockPos след = ш.ступени().get(к);
      if (!who.blockPosition().closerThan(тут, 1.5)) {
         return false;
      } else {
         switch (this.готовить(who, мир, ш, п, тут, след)) {
            case РАБОТАЮ:
               if (!след.equals(this.чиню)) {
                  this.чиню = след;
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0441\u0442\u0443\u043f\u0435\u043d\u044c {} \u043d\u0435 \u043f\u0440\u043e\u0439\u0442\u0438: \u0447\u0438\u043d\u044e \u0435\u0451; \u044f \u043d\u0430 \u0441\u0442\u0443\u043f\u0435\u043d\u0438 {}",
                        след.toShortString(),
                        тут.toShortString()
                     );
               }

               this.что = "\u0447\u0438\u043d\u0438\u0442 \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0443";
               return true;
            case НЕЛЬЗЯ:
               if (!след.equals(this.неЧинится)) {
                  this.неЧинится = след;
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0441\u0442\u0443\u043f\u0435\u043d\u044c {} \u043d\u0435 \u043f\u043e\u0447\u0438\u043d\u0438\u0442\u044c: {} \u0432 {}",
                        new Object[]{след.toShortString(), this.плохоПочему, this.плохоГде.toShortString()}
                     );
               }

               return false;
            default:
               return false;
         }
      }
   }

   private void сорвался(BoryaEntity who) {
      if (this.поЛестнице) {
         this.поЛестнице = false;
         this.срывов++;
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0441\u043e\u0448\u0451\u043b \u0441 \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u044b, \u043d\u0435 \u0434\u043e\u0439\u0434\u044f ({} \u0440\u0430\u0437 \u043f\u043e\u0434\u0440\u044f\u0434); \u044f \u0432 {}",
               this.срывов,
               who.blockPosition().toShortString()
            );
      }
   }

   private void переложить(BoryaEntity who, BlockPos где, String почему) {
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0441\u0442\u0443\u043f\u0435\u043d\u044c \u043d\u0435 \u0432\u044b\u043a\u043e\u043f\u0430\u0442\u044c, {} \u0432 {}: \u0438\u0449\u0443 \u0442\u0440\u0430\u0441\u0441\u0443 \u0437\u0430\u043d\u043e\u0432\u043e",
            почему,
            где.toShortString()
         );
      this.план.clear();
   }

   private boolean добывать(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п) {
      if (безДобычиНаСтенде) {
         return false;
      } else {
         Кирка к = who.кирка();
         if (this.добыча == null && this.чинитьПол(who, мир, ш)) {
            return true;
         } else {
            if (this.добыча == null) {
               BlockPos я = who.blockPosition();
               if (ш.место(я) || this.вылазка != null && this.дошёл.contains(я)) {
                  к.самОт = я.immutable();
               }

               if (к.самОт == null) {
                  return false;
               }

               if (к.жила != null) {
                  if (!к.докопать(мир, who)) {
                     к.бросить(мир, "\u0434\u043e\u043a\u0430\u043f\u044b\u0432\u0430\u0442\u044c \u043d\u0435\u043b\u044c\u0437\u044f");
                  } else if (!рядом(к.жила, к.самОт)) {
                     к.докопал(мир);
                  }
               }

               BlockPos начало = к.жила != null ? null : к.найти(мир, who);
               if (!БЕЗ_МНОГО_ЗЛЫХ && (к.жила != null || начало != null) && ЗлойВШахте.многоЗлых(who, мир) != null) {
                  BlockPos ближний = начало != null ? начало : к.следующий(мир, who, null);
                  if (ближний == null || !ближний.equals(this.рудаНеВзял)) {
                     this.рудаНеВзял = ближний == null ? null : ближний.immutable();
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0440\u0443\u0434\u0430 \u0432 {}, \u0430 \u0437\u043b\u044b\u0445 \u0440\u044f\u0434\u043e\u043c {}: \u043d\u0435 \u0431\u0435\u0440\u0443",
                           ближний == null ? "\u2014" : ближний.toShortString(),
                           ЗлойВШахте.злыхРядом(who)
                        );
                  }

                  if (к.жила != null) {
                     к.бросить(мир, "\u0440\u044f\u0434\u043e\u043c \u0437\u043b\u044b\u0435");
                  } else if (ближний != null) {
                     к.недостать(мир, ближний);
                  }

                  return false;
               }

               boolean злыеЕсть = (к.жила != null || начало != null) && ЗлойВШахте.злойУ(who, who.blockPosition(), 32.0) != null;
               if ((!ш.опасные().isEmpty() || злыеЕсть) && (к.жила != null || начало != null)) {
                  BlockPos ближнийx = начало != null ? начало : к.следующий(мир, who, null);
                  Mob злой = ближнийx != null && злыеЕсть ? ЗлойВШахте.злойУ(who, ближнийx, 10.0) : null;
                  if (ближнийx != null && (злой != null || ш.опасноБлиже(ближнийx, 10.0))) {
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0440\u0443\u0434\u0430 \u0432 {} \u0443 {}: \u043d\u0435 \u0431\u0435\u0440\u0443",
                           ближнийx.toShortString(),
                           злой != null
                              ? "\u0437\u043b\u043e\u0433\u043e ("
                                 + злой.getType().getDescription().getString()
                                 + " \u0432 "
                                 + злой.blockPosition().toShortString()
                                 + ")"
                              : "\u043e\u043f\u0430\u0441\u043d\u043e\u0433\u043e \u043c\u0435\u0441\u0442\u0430"
                        );
                     if (к.жила != null) {
                        к.бросить(
                           мир,
                           злой != null
                              ? "\u0440\u044f\u0434\u043e\u043c \u0437\u043b\u043e\u0439"
                              : "\u0443 \u043e\u043f\u0430\u0441\u043d\u043e\u0433\u043e \u043c\u0435\u0441\u0442\u0430"
                        );
                     } else {
                        к.недостать(мир, ближнийx);
                     }

                     return false;
                  }
               }

               if (к.жила == null && начало == null) {
                  return false;
               }

               this.стоять(who);
               this.добыча = new Добывает();
               this.добыча.begin(who);
               this.добычаЖила = к.жила;
               this.добычаС = who.tickCount;
               this.добычаБыло = к.жила == null ? 0 : к.жила.добыто;
               if (this.добычаЖила != null) {
                  BlockPos где = начало != null ? начало : к.следующий(мир, who, null);
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0432\u0438\u0436\u0443 \u0440\u0443\u0434\u0443: {} \u0432 {}, \u0436\u0438\u043b\u0430 {} \u0431\u043b; \u044f \u0432 {}, \u0441\u043c\u043e\u0442\u0440\u044e \u043e\u0442 {}{}",
                        new Object[]{
                           this.добычаЖила.какая.метка,
                           где == null ? "\u2014" : где.toShortString(),
                           this.добычаЖила.блоки.size(),
                           я.toShortString(),
                           к.самОт.toShortString(),
                           начало == null
                              ? " (\u0434\u043e\u043a\u0430\u043f\u044b\u0432\u0430\u044e \u043f\u0440\u0435\u0436\u043d\u044e\u044e, \u043e\u0441\u0442\u0430\u043b\u043e\u0441\u044c "
                                 + к.осталось(мир)
                                 + ")"
                              : ""
                        }
                     );
               }
            }

            if (Лишнее.забит(who) && Лишнее.выкинуть(who).isEmpty()) {
               п.бросил = "\u043c\u0435\u0448\u043e\u043a \u043f\u043e\u043b\u043e\u043d";
               this.кончитьДобычу(who, мир, п, "\u043c\u0435\u0448\u043e\u043a \u043f\u043e\u043b\u043e\u043d");
               return true;
            } else {
               int было = п.всего();
               this.добыча.tick(who);
               this.что = this.добыча.doing();
               this.дело(who);
               if (п.всего() > было) {
                  this.пустых = 0;
               }

               if (this.добыча.done(who)) {
                  this.кончитьДобычу(who, мир, п, null);
               } else if (who.tickCount - this.добычаС > 4800) {
                  this.кончитьДобычу(who, мир, п, "\u0434\u043e\u043b\u0433\u043e");
               }

               return true;
            }
         }
      }
   }

   private boolean чинитьПол(BoryaEntity who, ServerLevel мир, СвояШахта ш) {
      Кирка к = who.кирка();
      if (к.полВыбит.isEmpty()) {
         this.полС = -1;
         return false;
      } else {
         к.полВыбит.removeIf(пx -> мир.getBlockState(пx).isFaceSturdy(мир, пx, Direction.UP));
         if (к.полВыбит.isEmpty()) {
            this.полС = -1;
            return false;
         } else {
            if (this.полС < 0) {
               this.полС = who.tickCount;
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0447\u0438\u043d\u044e \u043f\u043e\u043b \u0441\u0432\u043e\u0435\u0433\u043e \u0445\u043e\u0434\u0430: \u0432\u044b\u0431\u0438\u0442\u043e {} \u0431\u043b, \u044f \u0432 {}",
                     к.полВыбит.size(),
                     who.blockPosition().toShortString()
                  );
            }

            if (who.tickCount - this.полС > 1200) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043f\u043e\u043b \u0441\u0432\u043e\u0435\u0433\u043e \u0445\u043e\u0434\u0430 \u0437\u0430 {} \u0441 \u043d\u0435 \u043f\u043e\u0447\u0438\u043d\u0438\u043b, \u043e\u0441\u0442\u0430\u0432\u043b\u044f\u044e: {} \u0431\u043b, \u044f \u0432 {}",
                     new Object[]{60, к.полВыбит.size(), who.blockPosition().toShortString()}
                  );
               к.полВыбит.clear();
               this.полС = -1;
               this.стоять(who);
               return false;
            } else {
               this.что = "\u0447\u0438\u043d\u0438\u0442 \u0441\u0432\u043e\u0439 \u0445\u043e\u0434";
               this.дело(who);
               BlockPos я = Кирка.гдеСтоит(мир, who);
               if (who.onGround() && ш.место(я) && !к.полВыбит.contains(я.below())) {
                  Vec3 глаза = who.getEyePosition();

                  for (BlockPos п : к.полВыбит) {
                     AABB клетка = new AABB(п);
                     if (!(клетка.distanceToSqr(глаза) > 20.25) && !who.getBoundingBox().intersects(клетка)) {
                        this.стоять(who);
                        if (who.tickCount - this.полСтавилВ < 8) {
                           return true;
                        }

                        BlockState там = мир.getBlockState(п);
                        if (там.getFluidState().isEmpty() && Трасса.пусто(мир, п, там)) {
                           if (!Burrow.поставить(who, мир, п)) {
                              McFriend.LOGGER
                                 .info(
                                    "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0432\u044b\u0431\u0438\u0442\u044b\u0439 \u043f\u043e\u043b \u0432 {} \u043d\u0435\u0447\u0435\u043c \u0437\u0430\u0434\u0435\u043b\u0430\u0442\u044c, \u043e\u0441\u0442\u0430\u0432\u043b\u044f\u044e {} \u0431\u043b",
                                    п.toShortString(),
                                    к.полВыбит.size()
                                 );
                              к.полВыбит.clear();
                              this.полС = -1;
                              return false;
                           }

                           this.полСтавилВ = who.tickCount;
                           к.полВыбит.remove(п);
                           McFriend.LOGGER
                              .info(
                                 "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u043b \u0431\u043b\u043e\u043a \u043d\u0430 \u043c\u0435\u0441\u0442\u043e \u0432\u044b\u0431\u0438\u0442\u043e\u0433\u043e \u043f\u043e\u043b\u0430 \u0432 {}, \u043e\u0441\u0442\u0430\u043b\u043e\u0441\u044c {}; \u044f \u0432 {}",
                                 new Object[]{п.toShortString(), к.полВыбит.size(), я.toShortString()}
                              );
                           return true;
                        }

                        McFriend.LOGGER
                           .info(
                              "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0432\u044b\u0431\u0438\u0442\u044b\u0439 \u043f\u043e\u043b \u0432 {} \u043d\u0435 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442\u044c: \u0442\u0430\u043c {}",
                              п.toShortString(),
                              там.getBlock()
                           );
                        к.полВыбит.remove(п);
                        return true;
                     }
                  }
               }

               BlockPos место = уДыры(who, мир, ш, к.полВыбит);
               if (место == null) {
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043a \u0432\u044b\u0431\u0438\u0442\u043e\u043c\u0443 \u043f\u043e\u043b\u0443 \u043d\u0435 \u043f\u043e\u0434\u043e\u0439\u0442\u0438, \u043e\u0441\u0442\u0430\u0432\u043b\u044f\u044e: {} \u0431\u043b, \u044f \u0432 {}",
                        к.полВыбит.size(),
                        я.toShortString()
                     );
                  к.полВыбит.clear();
                  this.полС = -1;
                  return false;
               } else {
                  this.идти(who, место, false);
                  return true;
               }
            }
         }
      }
   }

   private static BlockPos уДыры(BoryaEntity who, ServerLevel мир, СвояШахта ш, Set<BlockPos> дыры) {
      BlockPos лучшая = null;
      double лучше = Double.MAX_VALUE;
      double рука = 16.0;
      BlockPos я = who.blockPosition();

      for (BlockPos п : дыры) {
         for (BlockPos к : BlockPos.betweenClosed(п.offset(-4, -3, -4), п.offset(4, 4, 4))) {
            if (ш.место(к) && !дыры.contains(к.below()) && !к.equals(п)) {
               double д = к.distSqr(я);
               if (!(д >= лучше) && !(new AABB(п).distanceToSqr(Кирка.глазаВ(who, к)) > рука) && Terrain.standable(мир, к, who.getBbHeight())) {
                  лучше = д;
                  лучшая = к.immutable();
               }
            }
         }
      }

      return лучшая;
   }

   private static boolean рядом(Кирка.Жила жила, BlockPos от) {
      for (BlockPos б : жила.блоки) {
         if (б.distSqr(от) <= 256.0) {
            return true;
         }
      }

      return false;
   }

   private void кончитьДобычу(BoryaEntity who, ServerLevel мир, СвояШахта.Поход п, String почему) {
      if (this.добыча != null) {
         Кирка к = who.кирка();
         Кирка.Жила жила = this.добычаЖила;
         if (почему != null && к.жила != null) {
            к.бросить(мир, почему);
         }

         this.добыча.end(who);
         this.добыча = null;
         this.добычаЖила = null;
         if (жила != null) {
            int[] счёт = Кирка.осталосьОткрыто(мир, who, жила);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0441 \u0436\u0438\u043b\u043e\u0439 \u0432\u0441\u0451 ({}): \u0432\u0437\u044f\u043b {} \u0438\u0437 {} \u0431\u043b, \u043e\u0441\u0442\u0430\u043b\u043e\u0441\u044c {}, \u043e\u0442\u043a\u0440\u044b\u0442\u044b\u0445 {} (\u0443 \u043b\u0430\u0432\u044b \u0438\u043b\u0438 \u0432\u043e\u0434\u044b {}){}; \u0432 \u0441\u0447\u0451\u0442\u0435 \u043f\u043e\u0445\u043e\u0434\u0430 {} \u0438\u0437 {}",
                  new Object[]{
                     жила.какая.метка,
                     жила.добыто - this.добычаБыло,
                     жила.блоки.size(),
                     счёт[0],
                     счёт[1],
                     счёт[2],
                     почему == null ? "" : " (" + почему + ")",
                     п.всего(),
                     п.норма
                  }
               );
            if (счёт[1] > 0) {
               int разобрано = 0;

               for (BlockPos б : жила.блоки) {
                  if (разобрано >= 12) {
                     break;
                  }

                  if (Кирка.рудаЛи(мир, б, жила.какая) && Кирка.открыт(мир, б)) {
                     разобрано++;
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043e\u0441\u0442\u0430\u043b\u0441\u044f \u043e\u0442\u043a\u0440\u044b\u0442\u044b\u0439 \u0431\u043b\u043e\u043a: {} \u0432 {}; \u044f \u0432 {}: {}",
                           new Object[]{жила.какая.метка, б.toShortString(), who.blockPosition().toShortString(), Кирка.почемуОстался(мир, who, б)}
                        );
                  }
               }
            }
         }

         this.иду = null;
         this.неДошёл = 0;
         this.осмотрелНа = -2;
         this.осмотрелТут = null;
      }
   }

   static void вСчётПохода(BoryaEntity who, BlockPos б, ПодЗемлёй.Руда какая) {
      СвояШахта.Поход п = who.свояШахта().поход();
      if (п != null) {
         int пояс = СвояШахта.пояс(б.getY());
         boolean вСчёт = п.вСчёт(пояс, какая);
         if (вСчёт) {
            п.выкопал(пояс, какая);
         }

         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0432\u044b\u043a\u043e\u043f\u0430\u043b {} \u0432 {} (\u043f\u043e\u044f\u0441 {}: {} \u0438\u0437 {}{}); \u0432\u0441\u0435\u0433\u043e {} \u0438\u0437 {}",
               new Object[]{
                  какая.метка,
                  б.toShortString(),
                  пояс + 1,
                  п.добыто[пояс],
                  п.доля[пояс],
                  вСчёт ? "" : ", \u0441\u0432\u0435\u0440\u0445 \u0441\u0447\u0451\u0442\u0430",
                  п.всего(),
                  п.норма
               }
            );
      }
   }

   private void бить(BoryaEntity who, ServerLevel мир, СвояШахта.Поход п, BlockPos б, BlockState s) {
      if (!б.equals(this.бью)) {
         this.новыйУдар(who, мир, б);
         Кирка к = who.кирка();
         к.другойКиркой = Кирка.хозяйкинаНеБерёт(who, s);
         who.инструментДля(s);
         к.другойКиркой = false;
      }

      ItemStack кирка = who.getMainHandItem();
      if (!кирка.isCorrectToolForDrops(s)) {
         this.бью = null;
      } else if (this.сделано == 0.0 && Лишнее.забит(who) && Лишнее.выкинуть(who).isEmpty()) {
         п.бросил = "\u043c\u0435\u0448\u043e\u043a \u043f\u043e\u043b\u043e\u043d";
      } else if (this.удар(who, мир, б, s)) {
         Map<Item, Integer> было = Кирка.рудноеУНего(who);
         Vec3 середина = Vec3.atCenterOf(б);
         int удача = MineProgress.удача();
         if (удача > 0 && who.getRandom().nextDouble() < Добывает.УДАЧА[удача]) {
            for (ItemStack вещь : Block.getDrops(s, мир, б, null, who, ItemStack.EMPTY)) {
               Block.popResource(мир, б, вещь);
            }

            мир.sendParticles(ParticleTypes.HAPPY_VILLAGER, середина.x, середина.y, середина.z, 14, 0.45, 0.45, 0.45, 0.0);
         }

         мир.destroyBlock(б, true, who);
         who.подобрать(б);
         if (кирка.isDamageableItem()) {
            кирка.hurtAndBreak(1, who, EquipmentSlot.MAINHAND);
         }

         for (Entry<Item, Integer> е : Кирка.рудноеУНего(who).entrySet()) {
            int сколько = е.getValue() - было.getOrDefault(е.getKey(), 0);
            if (сколько > 0) {
               who.кирка().добыл(е.getKey(), сколько);
            }
         }

         ПодЗемлёй.Руда какая = ПодЗемлёй.руда(s);
         int пояс = СвояШахта.пояс(б.getY());
         boolean вСчёт = п.вСчёт(пояс, какая);
         if (вСчёт) {
            п.выкопал(пояс, какая);
            this.пустых = 0;
         }

         MineProgress.добавитьОпыт(Добывает.вес(какая));
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0432\u044b\u043a\u043e\u043f\u0430\u043b {} \u0432 {} (\u043f\u043e\u044f\u0441 {}: {} \u0438\u0437 {}{}); \u0432\u0441\u0435\u0433\u043e {} \u0438\u0437 {}",
               new Object[]{
                  какая.метка,
                  б.toShortString(),
                  пояс + 1,
                  п.добыто[пояс],
                  п.доля[пояс],
                  вСчёт ? "" : ", \u0441\u0432\u0435\u0440\u0445 \u0441\u0447\u0451\u0442\u0430",
                  п.всего(),
                  п.норма
               }
            );
      }
   }

   private void копнуть(BoryaEntity who, ServerLevel мир, BlockPos где, BlockState s) {
      if (!где.equals(this.бью)) {
         this.новыйУдар(who, мир, где);
         who.инструментДля(s);
      }

      float твёрдость = s.getDestroySpeed(мир, где);
      if (this.удар(who, мир, где, s)) {
         if (this.наЭтаже >= 0) {
            this.пустых++;
         }

         boolean взять = блокДляСтройки(s) && Burrow.блоков(who) < 128 && !Лишнее.забит(who);
         мир.destroyBlock(где, взять, who);
         if (взять) {
            who.подобрать(где);
         }

         ItemStack чем = who.getMainHandItem();
         if (твёрдость > 0.0F && чем.isDamageableItem() && ++this.камней % 4 == 0) {
            чем.hurtAndBreak(1, who, EquipmentSlot.MAINHAND);
         }
      }
   }

   private static boolean блокДляСтройки(BlockState s) {
      return s.is(BlockTags.BASE_STONE_OVERWORLD)
         || s.is(Blocks.COBBLESTONE)
         || s.is(Blocks.COBBLED_DEEPSLATE)
         || s.is(Blocks.DIRT)
         || s.is(Blocks.GRASS_BLOCK)
         || s.is(Blocks.COARSE_DIRT);
   }

   private void новыйУдар(BoryaEntity who, ServerLevel мир, BlockPos где) {
      if (this.бью != null) {
         мир.destroyBlockProgress(who.getId(), this.бью, -1);
      }

      this.бью = где.immutable();
      this.сделано = 0.0;
      this.взмах = 0;
   }

   private boolean удар(BoryaEntity who, ServerLevel мир, BlockPos где, BlockState s) {
      Vec3 середина = Vec3.atCenterOf(где);
      Gaze.глазами(who, середина);
      who.копаетДелом();
      if (this.взмах++ % 6 == 0) {
         Порт26.swing(who, InteractionHand.MAIN_HAND);
         SoundType звук = s.getSoundType();
         мир.playSound(null, где, звук.getHitSound(), SoundSource.BLOCKS, (звук.getVolume() + 1.0F) / 8.0F, звук.getPitch() * 0.5F);
         мир.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), середина.x, середина.y, середина.z, 6, 0.3, 0.3, 0.3, 0.02);
      }

      double тиков = Math.max(1.0, Breaking.ticksКакНаЗемле(мир, где, s, who));
      this.сделано += 1.0 / тиков;
      мир.destroyBlockProgress(who.getId(), где, Math.min(9, (int)(this.сделано * 10.0)));
      if (this.сделано < 1.0) {
         return false;
      } else {
         мир.destroyBlockProgress(who.getId(), где, -1);
         this.бью = null;
         this.сделано = 0.0;
         this.дело(who);
         return true;
      }
   }

   private void наверх(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п) {
      if (this.вылазка != null) {
         this.вылазка.назад = true;
         this.вылазка(who, мир, ш, п);
      } else {
         this.что = "\u043f\u043e\u0434\u043d\u0438\u043c\u0430\u0435\u0442\u0441\u044f \u0438\u0437 \u0448\u0430\u0445\u0442\u044b";
         if (!ш.есть()) {
            п.шаг = СвояШахта.Шаг.ОТДАТЬ;
         } else {
            int я = ш.гдеЯ(who);
            if (я != 0 && (!Surface.outside(мир, who.blockPosition()) || !who.blockPosition().closerThan(ш.вход(), 6.0))) {
               if (this.выбираюсь || this.добыча != null || !this.чинитьПол(who, мир, ш)) {
                  if (this.выбираюсь) {
                     BlockPos тут = who.blockPosition();
                     boolean небо = WalkerEntity.выбрался(мир, тут);
                     int земля = небо ? Where.рельеф(мир, тут.getX(), тут.getZ(), Types.OCEAN_FLOOR_WG) : 0;
                     boolean наЗемле = небо && (НАВЕРХУ_ПО_СТАРОМУ || земля - who.getY() <= 0.5);
                     if (наЗемле || !this.лазом(who, мир, ш, п)) {
                        boolean лезет = this.иду(who);
                        if (небо) {
                           int доЗемли = земля - тут.getY();
                           if (!наЗемле && лезет) {
                              if (!this.ямуСказал) {
                                 this.ямуСказал = true;
                                 McFriend.LOGGER
                                    .info(
                                       "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043d\u0430\u0434 \u0433\u043e\u043b\u043e\u0432\u043e\u0439 \u043d\u0435\u0431\u043e, \u0430 \u043b\u0430\u0437 \u043d\u0435 \u0434\u043e\u043a\u043e\u043f\u0430\u043d (\u0434\u043e \u0437\u0435\u043c\u043b\u0438 {} \u0431\u043b): \u043b\u0435\u0437\u0443 \u0434\u0430\u043b\u044c\u0448\u0435; \u044f \u0432 {}",
                                       доЗемли,
                                       тут.toShortString()
                                    );
                              }
                           } else {
                              BlockPos край = !наЗемле && this.кКраюСтоит < 5 ? край(мир, тут) : null;
                              if (край == null) {
                                 п.шаг = СвояШахта.Шаг.ОТДАТЬ;
                                 this.выбираюсь = false;
                                 this.кКраюОткуда = null;
                                 this.кКраюСтоит = 0;
                                 this.ямуСказал = false;
                                 McFriend.LOGGER
                                    .info(
                                       "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0432\u044b\u0431\u0440\u0430\u043b\u0441\u044f \u043d\u0430\u0432\u0435\u0440\u0445 \u043d\u0435 \u043f\u043e \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0435, \u0432 {}; \u0434\u043e \u0437\u0435\u043c\u043b\u0438 \u0442\u0443\u0442 {} \u0431\u043b, \u0445\u043e\u0434\u043e\u043a {}{}",
                                       new Object[]{
                                          тут.toShortString(),
                                          Math.max(0, доЗемли),
                                          лезет ? "\u0435\u0449\u0451 \u043b\u0435\u0437" : "\u0432\u0441\u0442\u0430\u043b",
                                          наЗемле
                                             ? ""
                                             : ", \u043a\u0440\u0430\u044f \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442 \u0438\u043b\u0438 \u043d\u0435 \u0432\u0437\u044f\u0442\u044c"
                                       }
                                    );
                              } else {
                                 if (who.tickCount - this.послалВ >= 20) {
                                    who.пешком(false);
                                    this.кКраюСтоит = тут.equals(this.кКраюОткуда) ? this.кКраюСтоит + 1 : 0;
                                    this.кКраюОткуда = тут;
                                    if (who.выбратьсяНаверх(край)) {
                                       this.trip = who.trip();
                                       this.послалВ = who.tickCount;
                                       McFriend.LOGGER
                                          .info(
                                             "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043b\u0430\u0437 \u043d\u0435 \u0434\u043e\u043a\u043e\u043f\u0430\u043d: \u043d\u0430\u0434 \u0433\u043e\u043b\u043e\u0432\u043e\u0439 \u043d\u0435\u0431\u043e, \u0430 \u0434\u043e \u0437\u0435\u043c\u043b\u0438 {} \u0431\u043b \u2014 \u0434\u043e\u043b\u0435\u0437\u0430\u044e \u0434\u043e \u043a\u0440\u0430\u044f {}; \u044f \u0432 {}, \u0440\u0430\u0437 \u0441 \u044d\u0442\u043e\u0433\u043e \u043c\u0435\u0441\u0442\u0430 {}",
                                             new Object[]{доЗемли, край.toShortString(), тут.toShortString(), this.кКраюСтоит + 1}
                                          );
                                    }
                                 }
                              }
                           }
                        } else {
                           this.кКраюОткуда = null;
                           this.кКраюСтоит = 0;
                           this.ямуСказал = false;
                           if (!лезет && who.tickCount - this.послалВ >= 20) {
                              who.пешком(false);
                              if (who.выбратьсяНаверх()) {
                                 this.trip = who.trip();
                                 this.послалВ = who.tickCount;
                              }
                           }
                        }
                     }
                  } else {
                     int этаж = я < 0 ? ш.этажГде(who) : -1;
                     if (этаж >= 0 && ш.этаж(этаж).начат()) {
                        this.поЛестнице = false;
                        this.идти(who, ш.этаж(этаж).площадка(), true);
                     } else if (я < 0) {
                        this.сорвался(who);
                        if (this.кСтупени == null || !ш.место(this.кСтупени)) {
                           this.кСтупени = ближняяЦелая(who, мир, ш);
                        }

                        this.идти(who, this.кСтупени, false);
                     } else {
                        this.кСтупени = null;
                        if (this.дошёлДо < 0 || я < this.дошёлДо) {
                           this.дошёлДо = я;
                           this.срывов = 0;
                        }

                        if (я < this.вышеВсего) {
                           this.вышеВсего = я;
                           this.безПодъёма = 0;
                        }

                        if (!БЕЗ_СТОРОЖА_ПОДЪЁМА && ++this.безПодъёма > 600) {
                           McFriend.LOGGER
                              .info(
                                 "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 {} \u0441 \u0438\u0434\u0443 \u043f\u043e \u0441\u0432\u043e\u0435\u0439 \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0435, \u0430 \u0432\u044b\u0448\u0435 \u0441\u0442\u0443\u043f\u0435\u043d\u0438 {} \u043d\u0435 \u043f\u043e\u0434\u043d\u044f\u043b\u0441\u044f: \u0432\u044b\u0431\u0438\u0440\u0430\u044e\u0441\u044c \u0441\u0430\u043c; \u044f \u0432 {}",
                                 new Object[]{30, this.вышеВсего, who.blockPosition().toShortString()}
                              );
                           McFriend.LOGGER
                              .info(
                                 "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0447\u0442\u043e \u0432\u043e\u043a\u0440\u0443\u0433 (\u0441\u0442\u043e\u0440\u043e\u0436 \u043f\u043e\u0434\u044a\u0451\u043c\u0430): {}",
                                 вокруг(мир, who, ш)
                              );
                           this.безПодъёма = 0;
                           this.выбираюсь = true;
                           this.кСтупени = null;
                           this.неДошёл = 0;
                           this.срывов = 0;
                           this.поЛестнице = false;
                           this.стоять(who);
                           return;
                        }

                        if (this.чинить(who, мир, ш, п, я, я - 1)) {
                           return;
                        }

                        this.поЛестнице = true;
                        this.идти(who, ш.ступени().get(Math.max(0, я - 6)), this.срывов < 2);
                     }

                     if (this.неДошёл >= (я < 0 && этаж < 0 ? 3 : 6) || this.срывов >= 6) {
                        McFriend.LOGGER
                           .info(
                              "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043f\u043e \u043b\u0435\u0441\u0442\u043d\u0438\u0446\u0435 \u043d\u0430\u0432\u0435\u0440\u0445 \u043d\u0435 \u043f\u0440\u043e\u0439\u0442\u0438, \u0432\u044b\u0431\u0438\u0440\u0430\u044e\u0441\u044c \u0441\u0430\u043c; \u044f \u0432 {}",
                              who.blockPosition().toShortString()
                           );
                        McFriend.LOGGER
                           .info(
                              "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0447\u0442\u043e \u0432\u043e\u043a\u0440\u0443\u0433 (\u043d\u0435 \u043f\u0440\u043e\u0439\u0442\u0438): {}",
                              вокруг(мир, who, ш)
                           );
                        this.выбираюсь = true;
                        this.кСтупени = null;
                        this.неДошёл = 0;
                        this.срывов = 0;
                        this.поЛестнице = false;
                        this.стоять(who);
                     }
                  }
               }
            } else {
               п.шаг = СвояШахта.Шаг.ОТДАТЬ;
               this.выбираюсь = false;
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0432\u044b\u0448\u0435\u043b \u043d\u0430\u0432\u0435\u0440\u0445 \u0432 {}",
                     who.blockPosition().toShortString()
                  );
            }
         }
      }
   }

   private boolean лазом(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п) {
      if (this.безЛаза) {
         return false;
      } else {
         BlockPos тут = who.blockPosition();
         if (who.tickCount - this.ходыВ >= 40) {
            this.ходыВ = who.tickCount;
            ЗлойВШахте.ходЗлых(who, мир, this.камня);
         }

         if (this.лаз.isEmpty() && this.лазПоиск == null) {
            if (!ЗлойВШахте.ходыЕсть()) {
               this.камня = 2;
               this.лазСбоев = 0;
               return false;
            }

            this.стоять(who);
            if (who.tickCount < this.лазНеРаньше) {
               this.что = "\u0436\u0434\u0451\u0442 \u0432 \u0443\u043a\u0440\u044b\u0442\u0438\u0438";
               return true;
            }

            this.ходыВ = who.tickCount;
            ЗлойВШахте.ходЗлых(who, мир, this.камня);
            if (!ЗлойВШахте.ходыЕсть()) {
               return false;
            }

            this.лазПоиск = ЗлойВШахте.лаз(who, мир);
         }

         if (this.лазПоиск != null) {
            this.что = "\u0434\u0443\u043c\u0430\u0435\u0442, \u043a\u0443\u0434\u0430 \u043a\u043e\u043f\u0430\u0442\u044c";
            if (!this.лазПоиск.шаг(1000)) {
               return true;
            }

            List<BlockPos> путь = this.лазПоиск.путь();
            int узлов = this.лазПоиск.узлов();
            boolean доЗемли = this.лазПоиск.доЗемли();
            this.лазПоиск = null;
            if (путь == null || путь.isEmpty()) {
               if (this.камня > 1) {
                  this.камня = 1;
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043b\u0430\u0437\u0430 \u043d\u0430\u0432\u0435\u0440\u0445 \u0441 \u0434\u0432\u0443\u043c\u044f \u0431\u043b\u043e\u043a\u0430\u043c\u0438 \u043a\u0430\u043c\u043d\u044f \u0434\u043e \u0445\u043e\u0434\u0430 \u0437\u043b\u044b\u0445 \u043d\u0435\u0442 (\u0443\u0437\u043b\u043e\u0432 {}): \u0442\u0435\u0441\u043d\u043e, \u0434\u0435\u0440\u0436\u0443 \u043e\u0434\u0438\u043d \u0431\u043b\u043e\u043a; \u044f \u0432 {}",
                        узлов,
                        тут.toShortString()
                     );
                  return true;
               } else {
                  this.камня = 2;
                  if (++this.лазаНет >= 3) {
                     this.безЛаза = true;
                     ш.запретить(Set.of());
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043b\u0430\u0437\u0430 \u043d\u0430\u0432\u0435\u0440\u0445 \u0432 \u043e\u0431\u0445\u043e\u0434 \u0445\u043e\u0434\u0430 \u0437\u043b\u044b\u0445 \u043d\u0435\u0442 \u0442\u0440\u0435\u0442\u0438\u0439 \u0440\u0430\u0437 \u043f\u043e\u0434\u0440\u044f\u0434 (\u0443\u0437\u043b\u043e\u0432 {}): \u0432\u044b\u0431\u0438\u0440\u0430\u044e\u0441\u044c \u043d\u0430\u043f\u0440\u044f\u043c\u0438\u043a, \u043a\u0430\u043a \u0443\u043c\u0435\u0435\u0442 \u0445\u043e\u0434\u043e\u043a; \u044f \u0432 {}",
                           узлов,
                           тут.toShortString()
                        );
                     return false;
                  } else {
                     this.лазНеРаньше = who.tickCount + 200;
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043b\u0430\u0437\u0430 \u043d\u0430\u0432\u0435\u0440\u0445 \u0432 \u043e\u0431\u0445\u043e\u0434 \u0445\u043e\u0434\u0430 \u0437\u043b\u044b\u0445 \u043d\u0435\u0442 (\u0443\u0437\u043b\u043e\u0432 {}, \u0440\u0430\u0437 {}): \u043a\u0430\u043c\u043d\u044f \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442, \u0436\u0434\u0443 \u0432 \u0443\u043a\u0440\u044b\u0442\u0438\u0438, \u0447\u0435\u0440\u0435\u0437 10 \u0441 \u043f\u043e\u043f\u0440\u043e\u0431\u0443\u044e \u0441\u043d\u043e\u0432\u0430; \u044f \u0432 {}",
                           new Object[]{узлов, this.лазаНет, тут.toShortString()}
                        );
                     return true;
                  }
               }
            }

            this.лазаНет = 0;
            int подСебя = 0;

            for (BlockPos к : путь) {
               if (к.getX() == тут.getX() && к.getZ() == тут.getZ() && к.getY() < тут.getY()) {
                  подСебя++;
               }
            }

            this.лаз.addAll(путь);
            BlockPos конец = путь.get(путь.size() - 1);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043b\u0430\u0437 \u043d\u0430\u0432\u0435\u0440\u0445 \u0432 \u043e\u0431\u0445\u043e\u0434 \u0445\u043e\u0434\u0430 \u0437\u043b\u044b\u0445: \u043a\u043b\u0435\u0442\u043e\u043a {}, \u043f\u043e\u0434 \u0441\u0435\u0431\u044f {}, {} {}, \u0443\u0437\u043b\u043e\u0432 \u043f\u043e\u0438\u0441\u043a\u0430 {}, \u043a\u0430\u043c\u043d\u044f \u0434\u043e \u0445\u043e\u0434\u0430 \u0434\u0435\u0440\u0436\u0443 {} \u0431\u043b; \u044f \u0432 {}",
                  new Object[]{
                     путь.size(),
                     подСебя,
                     доЗемли
                        ? "\u0432\u044b\u0439\u0434\u0435\u0442 \u043d\u0430 \u0437\u0435\u043c\u043b\u044e \u0432"
                        : "\u043f\u043e\u043a\u0430 \u0434\u043e",
                     конец.toShortString(),
                     узлов,
                     this.камня,
                     тут.toShortString()
                  }
               );
         }

         BlockPos след;
         for (след = this.лаз.peekFirst(); след != null && тут.equals(след); след = this.лаз.peekFirst()) {
            this.лаз.pollFirst();
            this.лазСбоев = 0;
         }

         if (след == null) {
            return true;
         } else {
            this.что = "\u043a\u043e\u043f\u0430\u0435\u0442 \u043b\u0430\u0437 \u043d\u0430\u0432\u0435\u0440\u0445";
            if (след.getX() == тут.getX() && след.getZ() == тут.getZ() && след.getY() == тут.getY() - 1) {
               BlockState s = мир.getBlockState(след);
               if (!s.getFluidState().isEmpty()) {
                  this.лазЗаново(
                     who, след, "\u043f\u043e\u0434 \u043d\u043e\u0433\u0430\u043c\u0438 \u0432\u043e\u0434\u0430 \u0438\u043b\u0438 \u043b\u0430\u0432\u0430"
                  );
                  return true;
               } else if (Трасса.пусто(мир, след, s)) {
                  return true;
               } else if (!Трасса.ломается(мир, who, ш, Placed.of(мир), след, s, true)) {
                  this.лазЗаново(
                     who,
                     след,
                     "\u043f\u043e\u0434 \u043d\u043e\u0433\u0430\u043c\u0438 \u043d\u0435\u043b\u044c\u0437\u044f \u043b\u043e\u043c\u0430\u0442\u044c"
                  );
                  return true;
               } else {
                  this.стоять(who);
                  if (ПодЗемлёй.руда(s) != null) {
                     this.бить(who, мир, п, след, s);
                  } else {
                     this.копнуть(who, мир, след, s);
                  }

                  return true;
               }
            } else if (Трасса.сторона(тут, след) < 0 || Math.abs(след.getY() - тут.getY()) > 1) {
               this.лазЗаново(who, тут, "\u0441\u043e\u0448\u0451\u043b \u0441 \u043b\u0430\u0437\u0430");
               return true;
            } else if (this.иду(who)) {
               return true;
            } else {
               boolean запас = false;
               Iterator<BlockPos> дальше = this.лаз.iterator();
               дальше.next();
               if (дальше.hasNext()) {
                  запас = дальше.next().getY() > след.getY();
               }

               this.лазКопает = true;

               СамВШахту.Ступень ступень;
               try {
                  ступень = this.готовить(who, мир, ш, п, тут, след, запас);
               } finally {
                  this.лазКопает = false;
               }

               switch (ступень) {
                  case РАБОТАЮ:
                     return true;
                  case НЕЛЬЗЯ:
                     this.лазЗаново(who, this.плохоГде, this.плохоПочему);
                     return true;
                  default:
                     if (след.equals(this.иду) && this.неДошёл >= 3) {
                        this.лазЗаново(
                           who,
                           след,
                           "\u043d\u0430 \u0433\u043e\u0442\u043e\u0432\u0443\u044e \u0441\u0442\u0443\u043f\u0435\u043d\u044c \u043d\u0435 \u0432\u0441\u0442\u0430\u043b"
                        );
                        return true;
                     } else {
                        this.идти(who, след, true);
                        return true;
                     }
               }
            }
         }
      }
   }

   private void лазЗаново(BoryaEntity who, BlockPos где, String почему) {
      this.лаз.clear();
      this.лазПоиск = null;
      this.стоять(who);
      this.лазСбоев++;
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043b\u0430\u0437 \u043d\u0430\u0432\u0435\u0440\u0445 \u0437\u0430\u043d\u043e\u0432\u043e ({} \u0440\u0430\u0437 \u043f\u043e\u0434\u0440\u044f\u0434): {} \u0432 {}; \u044f \u0432 {}",
            new Object[]{this.лазСбоев, почему, где == null ? "\u2014" : где.toShortString(), who.blockPosition().toShortString()}
         );
      if (this.лазСбоев >= 4) {
         this.лазСбоев = 0;
         this.лазНеРаньше = who.tickCount + 200;
      }
   }

   private static BlockPos край(ServerLevel мир, BlockPos тут) {
      BlockPos лучший = null;
      double ближе = Double.MAX_VALUE;

      for (int dx = -3; dx <= 3; dx++) {
         for (int dz = -3; dz <= 3; dz++) {
            if (dx != 0 || dz != 0) {
               int x = тут.getX() + dx;
               int z = тут.getZ() + dz;
               int верх = мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
               BlockPos клетка = new BlockPos(x, верх, z);
               int ниже = Where.нижеРельефа(мир, клетка);
               if (верх >= тут.getY() - 3 && верх <= тут.getY() + 6 && ниже <= 0 && ниже >= -1 && встать(мир, клетка)) {
                  double даль = клетка.distSqr(тут);
                  if (даль < ближе) {
                     ближе = даль;
                     лучший = клетка;
                  }
               }
            }
         }
      }

      return лучший;
   }

   private static boolean встать(ServerLevel мир, BlockPos клетка) {
      BlockPos под = клетка.below();
      return !мир.getBlockState(под).getCollisionShape(мир, под).isEmpty()
         && мир.getFluidState(под).isEmpty()
         && свободно(мир, клетка)
         && свободно(мир, клетка.above());
   }

   private static boolean свободно(ServerLevel мир, BlockPos клетка) {
      return мир.getBlockState(клетка).getCollisionShape(мир, клетка).isEmpty() && мир.getFluidState(клетка).isEmpty();
   }

   private static BlockPos ближняяЦелая(BoryaEntity who, ServerLevel мир, СвояШахта ш) {
      BlockPos лучшая = null;
      double ближе = Double.MAX_VALUE;

      for (BlockPos с : ш.ступени()) {
         double даль = who.distanceToSqr(с.getX() + 0.5, с.getY(), с.getZ() + 0.5);
         if (даль < ближе && Terrain.standable(мир, с, who.getBbHeight())) {
            ближе = даль;
            лучшая = с;
         }
      }

      return лучшая != null ? лучшая : ш.ступени().get(ш.ближняя(who));
   }

   private void отдать(BoryaEntity who, ServerLevel мир, СвояШахта ш, СвояШахта.Поход п) {
      this.что = "\u043d\u0435\u0441\u0451\u0442 \u0440\u0443\u0434\u0443";
      boolean руда = !who.кирка().своя(who).isEmpty();
      Player ты = ты(мир, who, п);
      if (ты != null && руда && who.distanceTo(ты) > 8.0) {
         if (this.несуС < 0L) {
            this.несуС = мир.getGameTime();
            this.несуПоход = п.начат;
            this.кТебе.сброс();
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043d\u0435\u0441\u0443 \u0440\u0443\u0434\u0443 \u0442\u0435\u0431\u0435: \u0434\u043e \u0442\u0435\u0431\u044f {} \u0431\u043b",
                  (int)who.distanceTo(ты)
               );
         }

         if (мир.getGameTime() - this.несуС <= 1800L) {
            who.пешком(false);
            if (this.кТебе.пора(who, ты.position(), 2.0)) {
               BlockPos к = Spots.near(мир, Spots.of(мир), ты.blockPosition(), 1, 2, 2, 2, who.blockPosition(), who.getBbHeight());
               this.кТебе.кТебе(who, к != null ? к : ты.blockPosition(), ты.position(), 2.0);
            }

            return;
         }

         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0434\u043e \u0442\u0435\u0431\u044f \u0441 \u0440\u0443\u0434\u043e\u0439 \u043d\u0435 \u0434\u043e\u0448\u0451\u043b \u0437\u0430 {} \u0441 (\u043e\u0441\u0442\u0430\u043b\u043e\u0441\u044c {} \u0431\u043b): \u043d\u0435\u0441\u0443, \u043a\u0430\u043a \u0431\u0443\u0434\u0442\u043e \u0442\u0435\u0431\u044f \u043d\u0435\u0442 \u0440\u044f\u0434\u043e\u043c",
               (мир.getGameTime() - this.несуС) / 20L,
               (int)who.distanceTo(ты)
            );
         ты = null;
      }

      this.стоять(who);
      if (this.кТебе.идёт(who)) {
         who.stop();
      }

      this.несуС = -1L;
      if (ты != null) {
         if (руда) {
            РудуТебе.нажал(who, ты);
         }

         if (п.заМной && !who.шахта().нельзяЗаТобой()) {
            who.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", true);
         }

         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043f\u043e\u0445\u043e\u0434 \u043a\u043e\u043d\u0447\u0435\u043d ({}), \u0442\u044b \u0440\u044f\u0434\u043e\u043c: {}; \u0440\u0443\u0434\u044b {} \u0438\u0437 {} ({}/{}/{}), \u0437\u0430 {} \u0441",
               new Object[]{
                  п.бросил.isEmpty() ? "\u043d\u043e\u0440\u043c\u0430" : п.бросил,
                  руда
                     ? "\u043e\u0442\u0434\u0430\u044e \u0442\u0435\u0431\u0435"
                     : "\u043e\u0442\u0434\u0430\u0432\u0430\u0442\u044c \u043d\u0435\u0447\u0435\u0433\u043e",
                  п.всего(),
                  п.норма,
                  п.добыто[0],
                  п.добыто[1],
                  п.добыто[2],
                  (мир.getGameTime() - п.начат) / 20L
               }
            );
         ш.кончить(false);
         this.кончил = true;
      } else if (who.дом().дом() == null && руда) {
         if (п.шаг != СвояШахта.Шаг.ПРИ_ВСТРЕЧЕ) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043f\u043e\u0445\u043e\u0434 \u043a\u043e\u043d\u0447\u0435\u043d ({}), \u043d\u0438 \u0442\u0435\u0431\u044f, \u043d\u0438 \u0434\u043e\u043c\u0430: \u043d\u043e\u0448\u0443 \u0440\u0443\u0434\u0443 \u0441 \u0441\u043e\u0431\u043e\u0439, \u043e\u0442\u0434\u0430\u043c \u043f\u0440\u0438 \u0432\u0441\u0442\u0440\u0435\u0447\u0435",
                  п.бросил.isEmpty() ? "\u043d\u043e\u0440\u043c\u0430" : п.бросил
               );
         }

         п.шаг = СвояШахта.Шаг.ПРИ_ВСТРЕЧЕ;
         п.неРаньше = мир.getGameTime() + 100L;
         this.кончил = true;
      } else {
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u043f\u043e\u0445\u043e\u0434 \u043a\u043e\u043d\u0447\u0435\u043d ({}), \u0442\u0435\u0431\u044f \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442: {}; \u0440\u0443\u0434\u044b {} \u0438\u0437 {} ({}/{}/{}), \u0437\u0430 {} \u0441",
               new Object[]{
                  п.бросил.isEmpty() ? "\u043d\u043e\u0440\u043c\u0430" : п.бросил,
                  руда
                     ? "\u043d\u0435\u0441\u0443 \u0434\u043e\u043c\u043e\u0439 \u0432 \u0441\u0443\u043d\u0434\u0443\u043a"
                     : "\u043d\u0435\u0441\u0442\u0438 \u043d\u0435\u0447\u0435\u0433\u043e",
                  п.всего(),
                  п.норма,
                  п.добыто[0],
                  п.добыто[1],
                  п.добыто[2],
                  (мир.getGameTime() - п.начат) / 20L
               }
            );
         ш.кончить(п.заМной);
         this.кончил = true;
      }
   }

   private static Player ты(ServerLevel мир, BoryaEntity who, СвояШахта.Поход п) {
      Player ты = п.чей == null ? null : мир.getPlayerByUUID(п.чей);
      return ты != null && ты.isAlive() && !ты.isSpectator() && ты.distanceTo(who) <= 60.0 ? ты : null;
   }

   private boolean иду(BoryaEntity who) {
      return this.trip >= 0 && who.trip() == this.trip && who.цельХода() != null;
   }

   private void стоять(BoryaEntity who) {
      if (this.иду(who)) {
         who.stop();
      }

      this.trip = -1;
      this.иду = null;
   }

   private void идти(BoryaEntity who, BlockPos куда, boolean пешком) {
      boolean туда = куда.equals(this.иду);
      if (!туда) {
         this.неДошёл = 0;
      }

      if (!туда || !this.иду(who) || who.tickCount - this.послалВ > 300) {
         if (!туда || who.tickCount - this.послалВ >= 20) {
            if (туда) {
               this.неДошёл++;
            }

            who.пешком(пешком && this.неДошёл < 3);
            if (who.sendTo(куда)) {
               if (!туда) {
                  СвояШахта ш = who.свояШахта();
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u2014 \u0438\u0434\u0443 ({}) \u043a {}, \u044f \u0432 {}, \u043d\u0430 \u0441\u0442\u0443\u043f\u0435\u043d\u0438 {} \u0438\u0437 {}, \u043d\u0438\u0437 {}",
                        new Object[]{
                           this.что,
                           куда.toShortString(),
                           who.blockPosition().toShortString(),
                           ш.гдеЯ(who),
                           ш.ступени().size(),
                           ш.есть() ? ш.низ().toShortString() : "\u2014"
                        }
                     );
               }

               this.trip = who.trip();
               this.иду = куда.immutable();
               this.послалВ = who.tickCount;
            }
         }
      }
   }

   private static enum Ступень {
      ГОТОВА,
      РАБОТАЮ,
      НЕЛЬЗЯ;
   }
}
