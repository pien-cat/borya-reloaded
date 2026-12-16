package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.wood.Request;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ДелаетВещи implements Task, Мастерит {
   static final int RANK = 1;
   static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
   static final int У_СУНДУКА = 10;
   static final int ДОЙТИ = 1200;
   static final int ЖДАТЬ_ОТВЕТ = 1200;
   static final double К_ТЕБЕ = 3.5;
   private ДелаетВещи.Шаг решено;
   private ДелаетВещи.Шаг шаг;
   private boolean кончил;
   private BlockPos сундук;
   private ДеревянныеВещи.Вещь вещь;
   private ДеревянныеВещи.Ступень ступень;
   private BlockPos верстак;
   private boolean временный;
   private final List<ДеревянныеВещи.Заказ> делать = new ArrayList<>();
   private int камняНадо;
   private Мастерская мастерская;
   private final List<ЖелезныеВещи.Доспех> доспехи = new ArrayList<>();
   private Плавильня плавильня;
   private BlockPos печка;
   private int железаНадо;
   private boolean ставитПечку;
   private boolean просилВернуть;
   private boolean сказалСломал;
   private ДелаетВещи.Ставит ставит;
   private BlockPos куда;
   private boolean уТебя;
   private long ждётДо;
   private Player ты;
   private int trip = -1;
   private BlockPos послан;
   private long идтиНеРаньше;
   private int неВышло;
   private long шагС;
   private boolean уСундука;
   private BlockPos открыт;
   private long паузаДо;
   private boolean переложил;
   private Vec3 тыСтоял;
   static final double ТЫ_СДВИНУЛСЯ = 3.0;

   @Override
   public String name() {
      if (this.шаг == null) {
         return "\u0434\u0435\u043b\u0430\u0435\u0442 \u0441\u0435\u0431\u0435 \u0432\u0435\u0449\u0438";
      } else {
         return switch (this.шаг) {
            case ГОТОВОЕ -> "\u0431\u0435\u0440\u0451\u0442 \u0438\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442 \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430";
            case ДЕРЕВО -> "\u0431\u0435\u0440\u0451\u0442 \u0434\u0435\u0440\u0435\u0432\u043e \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430";
            case ВЕРСТАК -> "\u0441\u0442\u0430\u0432\u0438\u0442 \u0432\u0435\u0440\u0441\u0442\u0430\u043a";
            case ДЕЛАЕТ -> this.мастерская != null && this.мастерская.сейчас() != null
               ? this.мастерская.сейчас().дело()
               : "\u0434\u0435\u043b\u0430\u0435\u0442 \u0441\u0435\u0431\u0435 \u0432\u0435\u0449\u0438";
            case ЛИШНЕЕ -> "\u043a\u043b\u0430\u0434\u0451\u0442 \u0434\u0435\u0440\u0435\u0432\u043e \u0432 \u0441\u0443\u043d\u0434\u0443\u043a";
            case ПОХОД -> "\u0438\u0434\u0451\u0442 \u0437\u0430 \u0434\u0435\u0440\u0435\u0432\u043e\u043c";
            case ПРОСИТ -> "\u043f\u0440\u043e\u0441\u0438\u0442 \u0434\u0435\u0440\u0435\u0432\u043e";
            case УЛИЧНЫЙ -> "\u0437\u0430\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0432\u043e\u0439 \u0432\u0435\u0440\u0441\u0442\u0430\u043a";
            case КАМЕНЬ -> "\u0431\u0435\u0440\u0451\u0442 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430";
            case КАМЕНЬ_ДАЙ -> "\u043f\u0440\u043e\u0441\u0438\u0442 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a";
            case НАБОР -> "\u0434\u0435\u043b\u0430\u0435\u0442 \u0441\u0435\u0431\u0435 \u0432\u0435\u0449\u0438";
            case КОПАТЬ_КАМЕНЬ -> "\u0438\u0434\u0451\u0442 \u0437\u0430 \u043a\u0430\u043c\u043d\u0435\u043c";
            case ЖЕЛЕЗО -> "\u0431\u0435\u0440\u0451\u0442 \u0436\u0435\u043b\u0435\u0437\u043e \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430";
            case ТОПЛИВО -> "\u0431\u0435\u0440\u0451\u0442 \u0442\u043e\u043f\u043b\u0438\u0432\u043e \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430";
            case ЖЕЛЕЗО_ДАЙ -> "\u043f\u0440\u043e\u0441\u0438\u0442 \u0436\u0435\u043b\u0435\u0437\u043e";
            case ПЕЧКА -> "\u0441\u0442\u0430\u0432\u0438\u0442 \u043f\u0435\u0447\u043a\u0443";
            case ПЛАВИТ -> "\u043f\u043b\u0430\u0432\u0438\u0442 \u0436\u0435\u043b\u0435\u0437\u043e";
            case ВЕРНИ -> "\u043f\u0440\u043e\u0441\u0438\u0442 \u0432\u0435\u0440\u043d\u0443\u0442\u044c";
            case ПОДОБРАТЬ -> "\u043f\u043e\u0434\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0432\u043e\u0451 \u0443 \u043f\u0435\u0447\u043a\u0438";
            case УЛИЧНАЯ -> "\u0437\u0430\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0432\u043e\u044e \u043f\u0435\u0447\u043a\u0443";
            case ПЕЧКА_КАМЕНЬ -> "\u043f\u0440\u043e\u0441\u0438\u0442 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a";
         };
      }
   }

   @Override
   public ItemStack мастерит() {
      return this.шаг == ДелаетВещи.Шаг.ДЕЛАЕТ && this.мастерская != null ? this.мастерская.мастерит() : ItemStack.EMPTY;
   }

   static boolean делаетРядомСТобой(BoryaEntity who) {
      return who.tasks().current() instanceof ДелаетВещи д && д.тыСтоял != null;
   }

   static boolean тыУшёл(BoryaEntity who) {
      if (who.tasks().current() instanceof ДелаетВещи д && д.тыСтоял != null) {
         Player ты = ДеревянныеВещи.тыРядом(who);
         return ты == null || ты.position().distanceTo(д.тыСтоял) > 3.0;
      } else {
         return false;
      }
   }

   @Override
   public String doing() {
      return (this.шаг == null ? "" : this.шаг.name().toLowerCase())
         + (this.делать.isEmpty() ? "" : " " + this.делать)
         + (this.доспехи.isEmpty() ? "" : " " + this.доспехи)
         + (this.ставит == null ? "" : ", \u0432\u0435\u0440\u0441\u0442\u0430\u043a: " + this.ставит.name().toLowerCase());
   }

   @Override
   public int rank() {
      return 1;
   }

   @Override
   public boolean claims(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир
         && ДеревянныеВещи.добыча()
         && !who.ordered()
         && !who.isSleeping()
         && !who.isInWater()
         && !who.вОбмороке()
         && (!who.злится() || who.злитсяЗаПечку())
         && who.дрова() == null) {
         Task сейчас = who.tasks().current();
         if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof HomeIdle) && !(сейчас instanceof УВхода)) {
            return false;
         } else if (who.tickCount % 40 != 0) {
            return false;
         } else {
            this.решено = this.решить(who, мир);
            return this.решено != null;
         }
      } else {
         return false;
      }
   }

   private ДелаетВещи.Шаг решить(BoryaEntity who, ServerLevel мир) {
      ЗапасДерева з = who.запасДерева();
      HomeMemory.Дом дом = who.дом().дом();
      List<ДеревянныеВещи.Заказ> нужны = ДеревянныеВещи.нужны(who);
      this.делать.clear();
      this.сундук = null;
      this.вещь = null;
      this.ступень = null;
      this.верстак = null;
      this.камняНадо = 0;
      this.доспехи.clear();
      this.печка = null;
      this.железаНадо = 0;
      ЖелезныеВещи.Расклад жр = null;
      if (ЖелезныеВещи.делает()) {
         who.запасЖелеза().пересчитать();
         жр = who.запасЖелеза().расклад(who, мир);
         ДелаетВещи.Шаг срочно = this.железоСрочно(who, мир);
         if (срочно != null) {
            return срочно;
         }
      }

      BlockPos уличный = з.уличныйВерстак();
      if (уличный != null) {
         if (мир.isLoaded(уличный) && мир.getBlockState(уличный).is(Blocks.CRAFTING_TABLE)) {
            if ((дом == null || верстакДома(who, мир, дом, уличный)) && уличный.distSqr(who.blockPosition()) <= 1024.0) {
               this.верстак = уличный;
               return ДелаетВещи.Шаг.УЛИЧНЫЙ;
            }
         } else {
            з.уличныйВерстак(null);
         }
      }

      if (дом == null && ДеревянныеВещи.тыРядом(who) == null) {
         return null;
      } else {
         ДеревянныеВещи.Дерево вМешке = ДеревянныеВещи.вМешке(who);
         if (нужны.isEmpty()) {
            ДелаетВещи.Шаг железный = жр == null ? null : this.железо(who, мир, жр, дом);
            if (железный != null) {
               return железный;
            } else if (жр != null && !жр.доспехиСейчас.isEmpty()) {
               this.доспехи.addAll(жр.доспехиСейчас);
               return this.дерево(who, мир, з, дом, вМешке);
            } else if (!ДеревянныеВещи.наборПолон(who)) {
               return вМешке.вДосках() >= ДеревянныеВещи.досокНаНабор(who) ? ДелаетВещи.Шаг.НАБОР : this.дерево(who, мир, з, дом, вМешке);
            } else if (дом != null && who.запасБлоков().уСвоегоДома(who) && лишнееДерево(who) > 0) {
               this.сундук = ДеревянныеВещи.сундукКуда(who, мир, ДеревянныеВещи::дерево);
               return this.сундук != null ? ДелаетВещи.Шаг.ЛИШНЕЕ : null;
            } else {
               return жр == null ? null : this.железоПотом(who, мир, жр, дом);
            }
         } else {
            if (дом != null) {
               for (ДеревянныеВещи.Заказ з1 : нужны) {
                  ДеревянныеВещи.Вещь в = з1.вещь();
                  List<ItemStack> мои = ДеревянныеВещи.мои(who, в);

                  for (BlockPos p : ДеревянныеВещи.сундукиДома(who, мир)) {
                     Container ящик = Box.at(мир, p);
                     if (ящик != null && !ДеревянныеВещи.готоваяВ(ящик, в, мои, з1.ступень()).isEmpty()) {
                        this.сундук = p;
                        this.вещь = в;
                        this.ступень = з1.ступень();
                        return ДелаетВещи.Шаг.ГОТОВОЕ;
                     }
                  }
               }
            }

            ДелаетВещи.Шаг железный = жр == null ? null : this.железо(who, мир, жр, дом);
            if (железный != null) {
               return железный;
            } else {
               int камняУНего = ДеревянныеВещи.камняУНего(who);
               int камняНаВсе = ДеревянныеВещи.камняНа(ДеревянныеВещи.каменные(нужны));
               if (дом != null && камняНаВсе > камняУНего) {
                  BlockPos сКамнем = ДеревянныеВещи.сундукС(who, мир, ДеревянныеВещи::камень);
                  if (сКамнем != null && who.bag() instanceof МешокБори мешок && мешок.canAddItem(new ItemStack(Items.COBBLESTONE))) {
                     this.сундук = сКамнем;
                     this.камняНадо = камняНаВсе - камняУНего;
                     return ДелаетВещи.Шаг.КАМЕНЬ;
                  }
               }

               List<ДеревянныеВещи.Заказ> ждутЕщё = ДеревянныеВещи.ждутКамня(нужны, камняУНего);
               if (!ждутЕщё.isEmpty()
                  && дом != null
                  && з.лесенка() != null
                  && who.blockPosition().distSqr(з.лесенка()) < 256.0
                  && Кирка.ступеньКирки() >= 1
                  && who.естьКирка()
                  && ЗапасБлоков.днём(мир)
                  && !Sleep.тыЛёг(мир, who)
                  && who.meters().value("\u044d\u043d\u0435\u0440\u0433\u0438\u044f") >= 5.0) {
                  this.камняНадо = ДеревянныеВещи.камняНа(ждутЕщё);
                  return ДелаетВещи.Шаг.КОПАТЬ_КАМЕНЬ;
               } else {
                  this.делать.addAll(ДеревянныеВещи.сделаетИз(who, мир, нужны, камняУНего));
                  if (жр != null) {
                     this.доспехи.addAll(жр.доспехиСейчас);
                  }

                  if (!this.пусто()) {
                     return this.дерево(who, мир, з, дом, вМешке);
                  } else {
                     List<ДеревянныеВещи.Заказ> ждут = ДеревянныеВещи.ждутКамня(нужны, камняУНего);
                     if (!ждут.isEmpty()) {
                        boolean сам = ДеревянныеВещи.добудетСам(who, мир, ДеревянныеВещи.Ступень.КАМЕНЬ);
                        if (!сам && !з.камняПросил() && ДеревянныеВещи.тыРядом(who) != null) {
                           return ДелаетВещи.Шаг.КАМЕНЬ_ДАЙ;
                        } else if (дом != null
                           && сам
                           && who.естьКирка()
                           && ЗапасБлоков.днём(мир)
                           && !Wood.дождь(мир, who)
                           && !Sleep.тыЛёг(мир, who)
                           && who.meters().value("\u044d\u043d\u0435\u0440\u0433\u0438\u044f") >= 5.0) {
                           this.камняНадо = ДеревянныеВещи.камняНа(ждут);
                           return ДелаетВещи.Шаг.КОПАТЬ_КАМЕНЬ;
                        } else if (!ДеревянныеВещи.наборПолон(who)) {
                           return вМешке.вДосках() >= ДеревянныеВещи.досокНаНабор(who) ? ДелаетВещи.Шаг.НАБОР : this.дерево(who, мир, з, дом, вМешке);
                        } else {
                           return жр == null ? null : this.железоПотом(who, мир, жр, дом);
                        }
                     } else {
                        return жр == null ? null : this.железоПотом(who, мир, жр, дом);
                     }
                  }
               }
            }
         }
      }
   }

   private ДелаетВещи.Шаг дерево(BoryaEntity who, ServerLevel мир, ЗапасДерева з, HomeMemory.Дом дом, ДеревянныеВещи.Дерево вМешке) {
      BlockPos рядом = верстакДома(who, мир, дом);
      boolean верстакЕсть = рядом != null || ДеревянныеВещи.верстакВМешке(who);
      ДеревянныеВещи.Дерево всего = дом == null ? вМешке : вМешке.плюс(ДеревянныеВещи.вСундуках(who, мир));
      int набор = this.пусто() ? ДеревянныеВещи.досокНаНабор(who) : 0;
      int надо = ДеревянныеВещи.досокНа(this.делать, !верстакЕсть && !this.пусто(), всего.палок()) + набор + this.досокСверх();
      if (всего.вДосках() >= надо) {
         if (вМешке.вДосках() < ДеревянныеВещи.досокНа(this.делать, !верстакЕсть && !this.пусто(), вМешке.палок()) + набор + this.досокСверх()) {
            this.сундук = ДеревянныеВещи.сундукС(who, мир, ДеревянныеВещи::дерево);
            return this.сундук != null ? ДелаетВещи.Шаг.ДЕРЕВО : null;
         } else if (this.пусто()) {
            return ДелаетВещи.Шаг.НАБОР;
         } else if (рядом != null) {
            this.верстак = рядом;
            return ДелаетВещи.Шаг.ДЕЛАЕТ;
         } else {
            return ДелаетВещи.Шаг.ВЕРСТАК;
         }
      } else if (!з.деревьевНет(мир)) {
         if (!ЗапасБлоков.днём(мир) || Wood.дождь(мир, who) || Sleep.тыЛёг(мир, who) || who.meters().value("\u044d\u043d\u0435\u0440\u0433\u0438\u044f") < 5.0) {
            return null;
         } else {
            return дом == null && ДеревянныеВещи.тыРядом(who) == null ? null : ДелаетВещи.Шаг.ПОХОД;
         }
      } else {
         return !з.просилДерево() && ДеревянныеВещи.тыРядом(who) != null ? ДелаетВещи.Шаг.ПРОСИТ : null;
      }
   }

   private static BlockPos верстакДома(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом) {
      return ДеревянныеВещи.верстакРядом(мир, дом == null ? who.blockPosition() : BlockPos.containing(дом.x(), дом.низ(), дом.z()));
   }

   private static int лишнееДерево(BoryaEntity who) {
      ДеревянныеВещи.Дерево д = ДеревянныеВещи.вМешке(who);
      int держит = ДеревянныеВещи.наборСДосками() ? Math.min(д.досок(), 3) : 0;
      return Math.max(0, д.вДосках() - держит);
   }

   private static boolean верстакДома(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом, BlockPos кроме) {
      BlockPos центр = BlockPos.containing(дом.x(), дом.низ(), дом.z());
      BlockPos в = ДеревянныеВещи.верстакРядом(мир, центр);
      return в != null && !в.equals(кроме) && BoryaBed.вДоме(дом, в);
   }

   @Override
   public void begin(BoryaEntity who) {
      this.шаг = this.решено;
      this.решено = null;
      this.кончил = false;
      this.мастерская = null;
      this.временный = false;
      this.ставит = this.шаг != ДелаетВещи.Шаг.ВЕРСТАК && this.шаг != ДелаетВещи.Шаг.ПЕЧКА ? null : ДелаетВещи.Ставит.СДЕЛАТЬ;
      this.ставитПечку = this.шаг == ДелаетВещи.Шаг.ПЕЧКА;
      who.запасЖелеза().ставитПечку = this.ставитПечку;
      this.плавильня = this.шаг == ДелаетВещи.Шаг.ПЛАВИТ && this.печка != null ? new Плавильня(this.печка) : null;
      this.просилВернуть = false;
      this.сказалСломал = false;
      this.куда = null;
      this.уТебя = false;
      this.ты = null;
      this.trip = -1;
      this.послан = null;
      this.неВышло = 0;
      this.шагС = who.level().getGameTime();
      this.уСундука = false;
      this.открыт = null;
      this.переложил = false;
      this.паузаДо = 0L;
      Player тыТут = who.дом().дом() == null ? ДеревянныеВещи.тыРядом(who) : null;
      this.тыСтоял = тыТут == null ? null : тыТут.position();
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 {} {}{}{}",
            new Object[]{
               this.шаг,
               this.делать,
               this.доспехи.isEmpty() ? "" : " " + this.доспехи,
               this.шаг == ДелаетВещи.Шаг.КАМЕНЬ ? " (\u043a\u0430\u043c\u043d\u044f \u0432\u0437\u044f\u0442\u044c " + this.камняНадо + ")" : ""
            }
         );
      if (this.шаг == ДелаетВещи.Шаг.ДЕЛАЕТ && this.верстак != null) {
         this.мастерская = new Мастерская(this.верстак, this.очередь());
      }
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   @Override
   public void end(BoryaEntity who) {
      if (this.мастерская != null) {
         this.мастерская.бросить(who);
      }

      if (this.плавильня != null) {
         this.плавильня.бросить(who);
         this.плавильня = null;
      }

      who.запасЖелеза().ставитПечку = false;
      if (this.открыт != null && who.level() instanceof ServerLevel мир) {
         Box.close(мир, this.открыт);
         this.открыт = null;
      }

      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      this.trip = -1;
      who.вплавь(false);
      ЗапасДерева з = who.запасДерева();
      if (з.ждётОтвета() || this.ставит == ДелаетВещи.Ставит.ЖДЁТ_ПОКАЗ) {
         з.вопрос = "";
         з.ответ = "";
         з.показКончен();
         if (this.ставит == ДелаетВещи.Ставит.ЖДЁТ_ПОКАЗ) {
            this.показ(this.ты, false);
         }
      }

      if (this.временный && this.верстак != null && who.level() instanceof ServerLevel мир && мир.getBlockState(this.верстак).is(Blocks.CRAFTING_TABLE)) {
         if (this.верстак.distToCenterSqr(who.position()) <= 25.0) {
            ДеревянныеВещи.забратьВерстак(who, мир, this.верстак);
         } else {
            з.уличныйВерстак(this.верстак);
         }
      }

      this.временный = false;
      this.мастерская = null;
      this.шаг = null;
      this.тыСтоял = null;
   }

   @Override
   public void tick(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир && this.шаг != null) {
         long сейчас = мир.getGameTime();
         if (!who.отвечает()) {
            switch (this.шаг) {
               case ГОТОВОЕ:
               case ДЕРЕВО:
               case ЛИШНЕЕ:
               case КАМЕНЬ:
               case ЖЕЛЕЗО:
               case ТОПЛИВО:
                  this.уСундука(who, мир, сейчас);
                  break;
               case ВЕРСТАК:
               case ПЕЧКА:
                  this.верстак(who, мир, сейчас);
                  break;
               case ДЕЛАЕТ:
                  this.делает(who, мир);
                  break;
               case ПОХОД:
                  this.поход(who, мир);
                  break;
               case ПРОСИТ:
                  this.просит(who, мир, сейчас);
                  break;
               case УЛИЧНЫЙ:
                  this.уличный(who, мир, сейчас);
                  break;
               case КАМЕНЬ_ДАЙ:
                  this.проситКамень(who, мир, сейчас);
                  break;
               case НАБОР:
                  boolean полон = ДеревянныеВещи.собратьНабор(who, мир);
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u043d\u0430\u0431\u043e\u0440 \u0441 \u0441\u043e\u0431\u043e\u0439 {}: \u0432\u0435\u0440\u0441\u0442\u0430\u043a {}, \u043f\u0430\u043b\u043e\u043a {}, \u0434\u043e\u0441\u043e\u043a {}",
                        new Object[]{
                           полон ? "\u0441\u043e\u0431\u0440\u0430\u043d" : "\u0441\u043e\u0431\u0440\u0430\u043d \u043d\u0435 \u0432\u0435\u0441\u044c",
                           ДеревянныеВещи.верстакВМешке(who),
                           Box.count(who.bag(), ДеревянныеВещи::палка),
                           Box.count(who.bag(), ДеревянныеВещи::доска)
                        }
                     );
                  this.кончил = true;
                  break;
               case КОПАТЬ_КАМЕНЬ:
                  who.запасДерева().копатьКамня(this.камняНадо);
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u043a\u0430\u043c\u043d\u044f \u043d\u0435 \u0445\u0432\u0430\u0442\u0430\u0435\u0442 \u043d\u0430 {}: \u0438\u0434\u0443 \u043a\u043e\u043f\u0430\u0442\u044c \u0441\u0435\u0431\u0435 {} \u043a\u0430\u043c\u043d\u044f",
                        ДеревянныеВещи.ждутКамня(ДеревянныеВещи.нужны(who), ДеревянныеВещи.камняУНего(who)),
                        this.камняНадо
                     );
                  this.кончил = true;
                  break;
               case ЖЕЛЕЗО_ДАЙ:
                  this.попросить(who, мир, сейчас, Lines.ЖЕЛЕЗО_ДАЙ, who.запасЖелеза()::попросил, "\u0436\u0435\u043b\u0435\u0437\u043e");
                  break;
               case ПЛАВИТ:
                  this.плавит(who, мир);
                  break;
               case ВЕРНИ:
                  this.верни(who, мир, сейчас);
                  break;
               case ПОДОБРАТЬ:
                  this.подобрать(who, мир, сейчас);
                  break;
               case УЛИЧНАЯ:
                  this.уличнаяПечка(who, мир, сейчас);
                  break;
               case ПЕЧКА_КАМЕНЬ:
                  this.попросить(
                     who,
                     мир,
                     сейчас,
                     Lines.ПЕЧКА_КАМЕНЬ_ДАЙ,
                     who.запасЖелеза()::попросилКамень,
                     "\u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a \u043d\u0430 \u043f\u0435\u0447\u043a\u0443"
                  );
            }
         }
      } else {
         this.кончил = true;
      }
   }

   private void уСундука(BoryaEntity who, ServerLevel мир, long сейчас) {
      if (this.сундук == null || !СовместимостьМодов.хранилище(мир.getBlockState(this.сундук))) {
         this.кончил = true;
      } else if (this.уСундука) {
         Gaze.глазами(who, Vec3.atCenterOf(this.сундук));
         if (сейчас >= this.паузаДо) {
            if (!this.переложил) {
               Container ящик = Box.at(мир, this.сундук);
               if (ящик != null) {
                  switch (this.шаг) {
                     case ГОТОВОЕ:
                        this.взятьГотовое(who, ящик);
                        break;
                     case ДЕРЕВО:
                        this.взятьДерево(who, ящик);
                     case ВЕРСТАК:
                     case ДЕЛАЕТ:
                     case ПОХОД:
                     case ПРОСИТ:
                     case УЛИЧНЫЙ:
                     case КАМЕНЬ_ДАЙ:
                     case НАБОР:
                     case КОПАТЬ_КАМЕНЬ:
                     default:
                        break;
                     case ЛИШНЕЕ:
                        this.положитьДерево(who, ящик);
                        break;
                     case КАМЕНЬ:
                        this.взятьКамень(who, ящик);
                        break;
                     case ЖЕЛЕЗО:
                        this.взятьЖелезо(who, ящик);
                        break;
                     case ТОПЛИВО:
                        this.взятьТопливо(who, ящик);
                  }

                  ящик.setChanged();
               }

               Порт26.swing(who, InteractionHand.MAIN_HAND);
               this.переложил = true;
               this.паузаДо = сейчас + 10L;
            } else {
               Box.close(мир, this.сундук);
               this.открыт = null;
               this.кончил = true;
            }
         }
      } else if (this.подойти(who, мир, this.сундук, 1.8)) {
         who.stop();
         this.trip = -1;
         Box.open(мир, this.сундук);
         this.открыт = this.сундук;
         Gaze.глазами(who, Vec3.atCenterOf(this.сундук));
         this.уСундука = true;
         this.паузаДо = сейчас + 10L;
      } else {
         if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0434\u043e \u0441\u0443\u043d\u0434\u0443\u043a\u0430 {} \u043d\u0435 \u0434\u043e\u0448\u0451\u043b",
                  this.сундук.toShortString()
               );
            this.кончил = true;
         }
      }
   }

   private void взятьГотовое(BoryaEntity who, Container ящик) {
      ItemStack готовая = ДеревянныеВещи.готоваяВ(ящик, this.вещь, ДеревянныеВещи.мои(who, this.вещь), this.ступень);
      if (!готовая.isEmpty()) {
         ItemStack взял = готовая.split(1);
         ItemStack остаток = who.stow(взял);
         if (!остаток.isEmpty()) {
            готовая.grow(остаток.getCount());
         } else {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0432\u0437\u044f\u043b \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 {}",
                  взял.getItem()
               );
         }
      }
   }

   private void взятьДерево(BoryaEntity who, Container ящик) {
      boolean верстакЕсть = верстакДома(who, (ServerLevel)who.level(), who.дом().дом()) != null || ДеревянныеВещи.верстакВМешке(who);
      int взял = 0;

      label51:
      while (
         ДеревянныеВещи.вМешке(who).вДосках()
            < ДеревянныеВещи.досокНа(this.делать, !верстакЕсть && !this.пусто(), ДеревянныеВещи.вМешке(who).палок())
               + (this.пусто() ? ДеревянныеВещи.досокНаНабор(who) : 0)
               + this.досокСверх()
      ) {
         int было = взял;

         for (int i = 0; i < ящик.getContainerSize(); i++) {
            ItemStack s = ящик.getItem(i);
            if (ДеревянныеВещи.дерево(s)) {
               ItemStack одно = s.split(1);
               ItemStack остаток = who.stow(одно);
               if (остаток.isEmpty()) {
                  взял++;
                  if (взял == было) {
                     break label51;
                  }
                  continue label51;
               }

               s.grow(остаток.getCount());
            }
         }
         break;
      }

      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0432\u0437\u044f\u043b \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u0434\u0435\u0440\u0435\u0432\u0430 {} \u0448\u0442., \u0432 \u043c\u0435\u0448\u043a\u0435 {}",
            взял,
            ДеревянныеВещи.вМешке(who)
         );
   }

   private void положитьДерево(BoryaEntity who, Container ящик) {
      int палокОставить = ДеревянныеВещи.наборНужен() ? 2 : 0;
      int досокОставить = ДеревянныеВещи.наборСДосками() ? 3 : 0;
      int сколько = Box.move(who.bag(), ящик, ДеревянныеВещи::бревно, Integer.MAX_VALUE);
      сколько += Box.move(who.bag(), ящик, ДеревянныеВещи::доска, Math.max(0, Box.count(who.bag(), ДеревянныеВещи::доска) - досокОставить));
      сколько += Box.move(who.bag(), ящик, ДеревянныеВещи::палка, Math.max(0, Box.count(who.bag(), ДеревянныеВещи::палка) - палокОставить));
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u043f\u043e\u043b\u043e\u0436\u0438\u043b \u0432 \u0441\u0443\u043d\u0434\u0443\u043a \u0434\u0435\u0440\u0435\u0432\u0430 {} \u0448\u0442.",
            сколько
         );
   }

   private void взятьКамень(BoryaEntity who, Container ящик) {
      int взял = 0;

      for (int i = 0; i < ящик.getContainerSize() && взял < this.камняНадо; i++) {
         ItemStack s = ящик.getItem(i);
         if (ДеревянныеВещи.камень(s)) {
            int n = Math.min(s.getCount(), this.камняНадо - взял);
            ItemStack остаток = who.stow(s.split(n));
            взял += n - остаток.getCount();
            if (!остаток.isEmpty()) {
               s.grow(остаток.getCount());
               break;
            }
         }
      }

      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0432\u0437\u044f\u043b \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u043a\u0430\u043c\u043d\u044f {} (\u043d\u0443\u0436\u043d\u043e \u0431\u044b\u043b\u043e {}), \u0443 \u043c\u0435\u043d\u044f {}",
            new Object[]{взял, this.камняНадо, ДеревянныеВещи.камняУНего(who)}
         );
   }

   private void верстак(BoryaEntity who, ServerLevel мир, long сейчас) {
      ЗапасДерева з = who.запасДерева();
      HomeMemory.Дом дом = who.дом().дом();
      switch (this.ставит) {
         case СДЕЛАТЬ:
            if (this.ставитПечку
               ? !Печка.вМешке(who) && !Печка.сделать(who, мир)
               : !ДеревянныеВещи.верстакВМешке(who) && !ДеревянныеВещи.сделатьВерстак(who, мир)) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 {}",
                     this.ставитПечку
                        ? "\u043d\u0430 \u043f\u0435\u0447\u043a\u0443 \u043d\u0435 \u0445\u0432\u0430\u0442\u0438\u043b\u043e \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a\u0430"
                        : "\u043d\u0430 \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u043d\u0435 \u0445\u0432\u0430\u0442\u0438\u043b\u043e \u0434\u043e\u0441\u043e\u043a"
                  );
               this.кончил = true;
               return;
            }

            this.ставит = ДелаетВещи.Ставит.РЕШИТЬ;
            break;
         case РЕШИТЬ:
            if (дом == null) {
               this.куда = ДеревянныеВещи.гдеПоставить(мир, who, who.blockPosition());
               this.временный = true;
               this.ставит = ДелаетВещи.Ставит.ПОСТАВИТЬ;
            } else if ((this.ты = ДеревянныеВещи.тыРядом(who)) != null) {
               this.ставит = ДелаетВещи.Ставит.К_ТЕБЕ;
               this.шагС = сейчас;
            } else {
               this.куда = this.наУлице(who, мир, дом);
               this.ставит = ДелаетВещи.Ставит.ИДТИ;
               this.шагС = сейчас;
            }

            if (this.ставит != ДелаетВещи.Ставит.К_ТЕБЕ && this.куда == null) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u043d\u0435\u043a\u0443\u0434\u0430 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442\u044c \u0432\u0435\u0440\u0441\u0442\u0430\u043a"
                  );
               this.кончил = true;
            }
            break;
         case К_ТЕБЕ:
            if (this.ты != null && this.ты.isAlive() && !(this.ты.distanceTo(who) > 32.0)) {
               if (!this.подойти(who, мир, this.ты.blockPosition(), 3.5)) {
                  if (сейчас - this.шагС > 1200L) {
                     this.кончил = true;
                  }

                  return;
               }

               who.stop();
               this.trip = -1;
               з.вопрос = "\u0432\u0435\u0440\u0441\u0442\u0430\u043a";
               з.ответ = "";
               this.ждётДо = сейчас + 1200L;
               Remark.сказать(who, this.ставитПечку ? Lines.ПЕЧКА_ГДЕ : Lines.ВЕРСТАК_ГДЕ, this);
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0441\u043f\u0440\u0430\u0448\u0438\u0432\u0430\u044e, \u0433\u0434\u0435 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442\u044c {}",
                     this.ставитПечку ? "\u043f\u0435\u0447\u043a\u0443" : "\u0432\u0435\u0440\u0441\u0442\u0430\u043a"
                  );
               this.ставит = ДелаетВещи.Ставит.ЖДЁТ_ОТВЕТ;
               break;
            }

            this.ставит = ДелаетВещи.Ставит.РЕШИТЬ;
            this.ты = null;
            this.куда = this.наУлице(who, мир, дом);
            this.ставит = this.куда != null ? ДелаетВещи.Ставит.ИДТИ : ДелаетВещи.Ставит.РЕШИТЬ;
            if (this.куда == null) {
               this.кончил = true;
            }

            return;
         case ЖДЁТ_ОТВЕТ:
            if (this.ты != null) {
               Gaze.глазами(who, this.ты.getEyePosition());
            }

            if ("\u043f\u043e\u043a\u0430\u0436\u0443".equals(з.ответ) && this.ты != null) {
               з.вопрос = "";
               з.ответ = "";
               з.ждатьПоказа(this.ты.getUUID());
               this.показ(this.ты, true);
               this.ждётДо = сейчас + 1200L;
               who.ответить(this.ставитПечку ? Lines.ПЕЧКА_ПОКАЖУ : Lines.ВЕРСТАК_ПОКАЖУ, this.ты);
               this.ты.sendOverlayMessage(Component.translatable(this.ставитПечку ? "mcfriend.furnace.show" : "mcfriend.table.show"));
               this.ставит = ДелаетВещи.Ставит.ЖДЁТ_ПОКАЗ;
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u00ab\u0421\u0435\u0439\u0447\u0430\u0441 \u043f\u043e\u043a\u0430\u0436\u0443\u00bb: \u0436\u0434\u0443 \u0442\u0432\u043e\u0439 \u0449\u0435\u043b\u0447\u043e\u043a \u043f\u043e \u0431\u043b\u043e\u043a\u0443"
                  );
               return;
            }

            boolean где = "\u0433\u0434\u0435 \u0445\u043e\u0447\u0435\u0448\u044c".equals(з.ответ);
            if (где || сейчас > this.ждётДо) {
               з.вопрос = "";
               з.ответ = "";
               if (где && this.ты != null) {
                  who.ответить(this.ставитПечку ? Lines.ПЕЧКА_ГДЕ_ХОЧЕШЬ : Lines.ВЕРСТАК_ГДЕ_ХОЧЕШЬ, this.ты);
               }

               this.куда = this.уСебя(who, мир, дом);
               this.уТебя = this.ты != null;
               this.ставит = this.куда != null ? ДелаетВещи.Ставит.ИДТИ : ДелаетВещи.Ставит.РЕШИТЬ;
               this.шагС = сейчас;
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 {}: \u0441\u0442\u0430\u0432\u043b\u044e \u0443 \u0441\u0435\u0431\u044f {}",
                     где
                        ? "\u00ab\u0421\u0442\u0430\u0432\u044c \u0433\u0434\u0435 \u0445\u043e\u0447\u0435\u0448\u044c\u00bb"
                        : "\u043e\u0442\u0432\u0435\u0442\u0430 \u043d\u0435\u0442",
                     this.куда
                  );
               if (this.куда == null) {
                  this.кончил = true;
               }
            }
            break;
         case ЖДЁТ_ПОКАЗ:
            BlockPos показано = з.показано();
            if (this.ты != null) {
               Gaze.глазами(who, this.ты.getEyePosition());
            }

            if (показано != null) {
               з.показКончен();
               this.показ(this.ты, false);
               this.куда = показано;
               this.уТебя = true;
               this.ставит = ДелаетВещи.Ставит.ИДТИ;
               this.шагС = сейчас;
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0442\u044b \u043f\u043e\u043a\u0430\u0437\u0430\u043b \u043c\u0435\u0441\u0442\u043e \u0432\u0435\u0440\u0441\u0442\u0430\u043a\u0443 {}",
                     показано.toShortString()
                  );
            } else if (сейчас > this.ждётДо) {
               з.показКончен();
               this.показ(this.ты, false);
               this.куда = this.уСебя(who, мир, дом);
               this.уТебя = this.ты != null;
               this.ставит = this.куда != null ? ДелаетВещи.Ставит.ИДТИ : ДелаетВещи.Ставит.РЕШИТЬ;
               this.шагС = сейчас;
               if (this.куда == null) {
                  this.кончил = true;
               }
            }
            break;
         case ИДТИ:
            if (this.подойти(who, мир, this.куда, 2.5)) {
               who.stop();
               this.trip = -1;
               this.ставит = ДелаетВещи.Ставит.ПОСТАВИТЬ;
            } else if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0434\u043e \u043c\u0435\u0441\u0442\u0430 \u0432\u0435\u0440\u0441\u0442\u0430\u043a\u0430 {} \u043d\u0435 \u0434\u043e\u0448\u0451\u043b",
                     this.куда.toShortString()
                  );
               this.кончил = true;
            }
            break;
         case ПОСТАВИТЬ:
            if (this.куда == null || !ДеревянныеВещи.можноПоставить(мир, who, this.куда)) {
               this.куда = ДеревянныеВещи.гдеПоставить(мир, who, this.куда != null ? this.куда : who.blockPosition());
            }

            Gaze.глазами(who, this.куда == null ? who.getEyePosition() : Vec3.atCenterOf(this.куда));
            if (this.ставитПечку) {
               if (this.куда != null && Печка.поставить(who, мир, this.куда)) {
                  who.запасЖелеза().печка(this.куда, дом != null && !BoryaBed.вДоме(дом, this.куда));
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u043b \u043f\u0435\u0447\u043a\u0443 {}{}",
                        this.куда.toShortString(),
                        who.запасЖелеза().уличная() ? " \u043d\u0430 \u0443\u043b\u0438\u0446\u0435" : ""
                     );
                  if (this.уТебя && this.ты != null && this.ты.distanceTo(who) <= 16.0) {
                     who.ответить(Lines.ПЕЧКА_ПОСТАВИЛ, this.ты);
                  }

                  this.кончил = true;
                  return;
               }

               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u043f\u0435\u0447\u043a\u0443 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442\u044c \u043d\u0435 \u0432\u044b\u0448\u043b\u043e"
                  );
               this.кончил = true;
               return;
            }

            if (this.куда == null || !ДеревянныеВещи.поставитьВерстак(who, мир, this.куда)) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442\u044c \u043d\u0435 \u0432\u044b\u0448\u043b\u043e"
                  );
               this.кончил = true;
               return;
            }

            this.верстак = this.куда;
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u043b \u0432\u0435\u0440\u0441\u0442\u0430\u043a {}{}",
                  this.куда.toShortString(),
                  this.временный ? " \u043d\u0430 \u0432\u0440\u0435\u043c\u044f" : ""
               );
            if (дом != null && !BoryaBed.вДоме(дом, this.куда)) {
               з.уличныйВерстак(this.куда);
            }

            if (!this.временный && this.уТебя && this.ты != null && this.ты.distanceTo(who) <= 16.0) {
               who.ответить(Lines.ВЕРСТАК_ПОСТАВИЛ, this.ты);
            }

            this.шаг = ДелаетВещи.Шаг.ДЕЛАЕТ;
            this.мастерская = new Мастерская(this.верстак, this.очередь());
      }
   }

   private void показ(Player ты, boolean on) {
      if (ты instanceof ServerPlayer игрок && ServerPlayNetworking.canSend(игрок, ВерстакПоказ.TYPE)) {
         ServerPlayNetworking.send(игрок, new ВерстакПоказ(on, this.ставитПечку));
      }
   }

   private BlockPos уСебя(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом) {
      BlockPos кровать = who.кровать().где();
      if (кровать != null) {
         BlockPos у = ДеревянныеВещи.гдеПоставить(мир, who, кровать);
         if (у != null && (дом == null || BoryaBed.вДоме(дом, у))) {
            return у;
         }
      }

      return ДеревянныеВещи.гдеПоставить(мир, who, who.blockPosition());
   }

   private BlockPos наУлице(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом) {
      if (дом == null) {
         return ДеревянныеВещи.гдеПоставить(мир, who, who.blockPosition());
      } else {
         BlockPos лучшее = null;
         double лучше = Double.MAX_VALUE;
         int cx = (int)Math.floor(дом.x());
         int cz = (int)Math.floor(дом.z());

         for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
               double отКрая = ЗапасБлоков.отКраяДома(дом, cx + dx + 0.5, cz + dz + 0.5);
               if (!(отКрая < 2.0) && !(отКрая > 6.0)) {
                  for (int y = дом.низ() - 2; y <= дом.низ() + 2; y++) {
                     BlockPos p = new BlockPos(cx + dx, y, cz + dz);
                     double д = p.distToCenterSqr(who.position());
                     if (д < лучше && !BoryaBed.вДоме(дом, p) && ДеревянныеВещи.можноПоставить(мир, who, p) && мир.canSeeSky(p)) {
                        лучше = д;
                        лучшее = p.immutable();
                     }
                  }
               }
            }
         }

         return лучшее;
      }
   }

   public static InteractionResult щелчок(Player игрок, Level level, InteractionHand рука, BlockHitResult куда) {
      if (!level.isClientSide() && level instanceof ServerLevel мир && рука == InteractionHand.MAIN_HAND) {
         for (BoryaEntity б : мир.getEntitiesOfClass(BoryaEntity.class, игрок.getBoundingBox().inflate(64.0))) {
            if (б.запасДерева().ждётПоказа(игрок.getUUID())) {
               BlockPos клетка = мир.getBlockState(куда.getBlockPos()).canBeReplaced() ? куда.getBlockPos() : куда.getBlockPos().relative(куда.getDirection());
               if (!ДеревянныеВещи.можноПоставить(мир, б, клетка)) {
                  игрок.sendOverlayMessage(Component.translatable(б.запасЖелеза().ставитПечку ? "mcfriend.furnace.cant" : "mcfriend.table.cant"));
                  return InteractionResult.SUCCESS;
               }

               б.запасДерева().показал(клетка);
               игрок.sendOverlayMessage(Component.translatable(б.запасЖелеза().ставитПечку ? "mcfriend.furnace.shown" : "mcfriend.table.shown"));
               return InteractionResult.SUCCESS;
            }
         }

         return InteractionResult.PASS;
      } else {
         return InteractionResult.PASS;
      }
   }

   private boolean пусто() {
      return this.делать.isEmpty() && this.доспехи.isEmpty();
   }

   private int досокСверх() {
      return this.доспехи.stream().mapToInt(ЖелезныеВещи.Доспех::досокСверх).sum();
   }

   private List<ДеревянныеВещи.Изделие> очередь() {
      List<ДеревянныеВещи.Изделие> всё = new ArrayList<>();

      for (ДеревянныеВещи.Заказ з : this.делать) {
         if (з.вещь() != ДеревянныеВещи.Вещь.ЛОПАТА && з.вещь() != ДеревянныеВещи.Вещь.МОТЫГА) {
            всё.add(з);
         }
      }

      всё.addAll(this.доспехи);

      for (ДеревянныеВещи.Заказ зx : this.делать) {
         if (зx.вещь() == ДеревянныеВещи.Вещь.ЛОПАТА || зx.вещь() == ДеревянныеВещи.Вещь.МОТЫГА) {
            всё.add(зx);
         }
      }

      return всё;
   }

   private ДелаетВещи.Шаг железоСрочно(BoryaEntity who, ServerLevel мир) {
      ЗапасЖелеза ж = who.запасЖелеза();
      if (ж.долг() > 0) {
         Player кто = ж.должник(мир);
         if (кто != null && кто.isAlive() && кто.distanceTo(who) <= 16.0 && who.hasLineOfSight(кто)) {
            return ДелаетВещи.Шаг.ВЕРНИ;
         }
      }

      BlockPos сломана = ж.сломана();
      return сломана != null && мир.isLoaded(сломана) && сломана.distSqr(who.blockPosition()) <= 2304.0 ? ДелаетВещи.Шаг.ПОДОБРАТЬ : null;
   }

   private static boolean топливо(ItemStack s) {
      return ЖелезныеВещи.уголь(s) || ДеревянныеВещи.бревно(s) || ДеревянныеВещи.доска(s);
   }

   private static boolean подДождём(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом, BlockPos печка) {
      return Wood.дождь(мир, who) && !BoryaBed.вДоме(дом, печка) && мир.canSeeSky(печка.above());
   }

   static int плавить(ЖелезныеВещи.Расклад р) {
      return Math.min(Math.max(0, р.наЦель - р.слитков - р.вПечке), р.сырья);
   }

   private ДелаетВещи.Шаг железо(BoryaEntity who, ServerLevel мир, ЖелезныеВещи.Расклад р, HomeMemory.Дом дом) {
      if (дом == null) {
         return null;
      } else {
         int приНём = р.слитков + р.сырья + р.вПечке;
         if (р.вСундуках > 0 && приНём < р.наЦель) {
            BlockPos с = ДеревянныеВещи.сундукС(who, мир, ЖелезныеВещи::железо);
            if (с != null) {
               this.сундук = с;
               this.железаНадо = р.наЦель - приНём;
               return ДелаетВещи.Шаг.ЖЕЛЕЗО;
            }
         }

         int плавить = плавить(р);
         if (плавить <= 0) {
            return null;
         } else {
            BlockPos печка = Печка.выбрать(who, мир, BlockPos.containing(дом.x(), дом.низ(), дом.z()));
            if (печка == null) {
               return this.печкуСтавить(who, мир);
            } else if (подДождём(who, мир, дом, печка)) {
               return null;
            } else {
               AbstractFurnaceBlockEntity печь = Печка.тут(мир, печка);
               if (печь != null && Печка.огня(мир, печь) < (Печка.руды(печь) + плавить) * 200 && !Печка.естьЧемТопить(who)) {
                  BlockPos с = ДеревянныеВещи.сундукС(who, мир, ДелаетВещи::топливо);
                  if (с == null) {
                     return null;
                  } else {
                     this.сундук = с;
                     this.железаНадо = плавить;
                     return ДелаетВещи.Шаг.ТОПЛИВО;
                  }
               } else {
                  this.печка = печка;
                  return ДелаетВещи.Шаг.ПЛАВИТ;
               }
            }
         }
      }
   }

   private ДелаетВещи.Шаг печкуСтавить(BoryaEntity who, ServerLevel мир) {
      if (!Печка.вМешке(who) && ДеревянныеВещи.камняУНего(who) < 8) {
         BlockPos сКамнем = ДеревянныеВещи.сундукС(who, мир, ДеревянныеВещи::камень);
         if (сКамнем != null) {
            this.сундук = сКамнем;
            this.камняНадо = 8 - ДеревянныеВещи.камняУНего(who);
            return ДелаетВещи.Шаг.КАМЕНЬ;
         } else {
            Player ты = ДеревянныеВещи.тыРядом(who);
            return !who.запасЖелеза().просилКамень() && ты != null && who.hasLineOfSight(ты) ? ДелаетВещи.Шаг.ПЕЧКА_КАМЕНЬ : null;
         }
      } else {
         return ДелаетВещи.Шаг.ПЕЧКА;
      }
   }

   private ДелаетВещи.Шаг железоПотом(BoryaEntity who, ServerLevel мир, ЖелезныеВещи.Расклад р, HomeMemory.Дом дом) {
      ЗапасЖелеза ж = who.запасЖелеза();
      if (ж.плавит() != null && дом != null && мир.isLoaded(ж.плавит())) {
         AbstractFurnaceBlockEntity печь = Печка.тут(мир, ж.плавит());
         if (печь != null && !подДождём(who, мир, дом, ж.плавит())) {
            boolean готовое = Math.min(Печка.слитков(печь), ж.моёВПечке()) > 0;
            if (готовое || Печка.огня(мир, печь) > 0 || Печка.естьЧемТопить(who) || ж.топливаЗабрали() > 0) {
               this.печка = ж.плавит();
               return ДелаетВещи.Шаг.ПЛАВИТ;
            }

            BlockPos с = ДеревянныеВещи.сундукС(who, мир, ДелаетВещи::топливо);
            if (с != null) {
               this.сундук = с;
               this.железаНадо = Math.max(1, Печка.руды(печь));
               return ДелаетВещи.Шаг.ТОПЛИВО;
            }
         }
      }

      if (ж.уличная() && ж.плавит() == null && дом != null) {
         BlockPos своя = ж.печка();
         if (мир.isLoaded(своя) && Печка.тут(мир, своя) != null && своя.distSqr(who.blockPosition()) <= 1024.0) {
            BlockPos другая = Печка.свободнаяРядом(мир, BlockPos.containing(дом.x(), дом.низ(), дом.z()), своя);
            if (другая != null && BoryaBed.вДоме(дом, другая)) {
               this.печка = своя;
               return ДелаетВещи.Шаг.УЛИЧНАЯ;
            }
         }
      }

      if (р.неХватает() > 0 && !ж.просил()) {
         Player ты = ДеревянныеВещи.тыРядом(who);
         if (ты != null && who.hasLineOfSight(ты)) {
            return ДелаетВещи.Шаг.ЖЕЛЕЗО_ДАЙ;
         }
      }

      return null;
   }

   private void плавит(BoryaEntity who, ServerLevel мир) {
      if (this.плавильня == null || this.плавильня.тик(who, мир, this)) {
         this.плавильня = null;
         who.запасЖелеза().проверить(who, мир);
         ДелаетВещи.Шаг срочно = this.железоСрочно(who, мир);
         if (срочно != null) {
            this.шаг = срочно;
            this.просилВернуть = false;
            this.сказалСломал = false;
            this.шагС = мир.getGameTime();
            this.trip = -1;
            this.послан = null;
            this.неВышло = 0;
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 {} \u0441\u0440\u0430\u0437\u0443, \u043e\u0442 \u043f\u0435\u0447\u043a\u0438",
                  срочно
               );
            return;
         }

         this.кончил = true;
      }
   }

   private void попросить(BoryaEntity who, ServerLevel мир, long сейчас, Identifier вид, Runnable отметить, String что) {
      Player ты = ДеревянныеВещи.тыРядом(who);
      if (ты != null && who.hasLineOfSight(ты)) {
         if (!this.подойти(who, мир, ты.blockPosition(), 3.5)) {
            if (сейчас - this.шагС > 1200L) {
               this.кончил = true;
            }
         } else {
            who.stop();
            this.trip = -1;
            ЖелезныеВещи.Расклад р = вид.equals(Lines.ЖЕЛЕЗО_ДАЙ) ? ЖелезныеВещи.посчитать(who, мир) : null;
            who.ответить(вид, ты, р != null && р.всего() <= 0 ? Set.of("\u0436\u0435\u043b\u0435\u0437\u0430 \u043d\u0435\u0442") : Set.of());
            отметить.run();
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u043b \u0443 \u0442\u0435\u0431\u044f {}{}",
                  что,
                  р == null
                     ? ""
                     : ", \u0441\u0432\u043e\u0435\u0433\u043e \u0436\u0435\u043b\u0435\u0437\u0430 "
                        + р.всего()
                        + ", \u043d\u0443\u0436\u043d\u043e "
                        + р.нужно
               );
            this.кончил = true;
         }
      } else {
         this.кончил = true;
      }
   }

   private void верни(BoryaEntity who, ServerLevel мир, long сейчас) {
      ЗапасЖелеза ж = who.запасЖелеза();
      if (ж.долг() <= 0) {
         if (this.просилВернуть && this.ты != null) {
            who.ответить(Lines.ПЕЧКА_ВЕРНУЛ, this.ты);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0442\u044b \u0432\u0435\u0440\u043d\u0443\u043b, \u0441\u043f\u0430\u0441\u0438\u0431\u043e"
               );
         }

         this.кончил = true;
      } else {
         Player кто = ж.должник(мир);
         if (кто == null || !кто.isAlive()) {
            this.кончил = true;
         } else if (this.просилВернуть) {
            Gaze.глазами(who, кто.getEyePosition());
            if (сейчас > this.ждётДо) {
               ж.наказать(who, мир, кто instanceof ServerPlayer игрок ? игрок : null);
               this.кончил = true;
            }
         } else {
            boolean рядом = кто.distanceTo(who) <= 6.0 && who.hasLineOfSight(кто);
            if (!рядом && !this.подойти(who, мир, кто.blockPosition(), 3.5)) {
               if (сейчас - this.шагС > 1200L || кто.distanceTo(who) > 32.0) {
                  this.кончил = true;
               }
            } else {
               who.stop();
               this.trip = -1;
               this.ты = кто;
               this.просилВернуть = true;
               this.ждётДо = сейчас + 200L;
               who.ответить(ж.фразаВерни(), кто);
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u043f\u0440\u043e\u0448\u0443 \u0432\u0435\u0440\u043d\u0443\u0442\u044c: {} {}, \u0436\u0434\u0443 {} \u0441",
                     new Object[]{ж.долг(), ж.долгЧто(), 10}
                  );
            }
         }
      }
   }

   private void подобрать(BoryaEntity who, ServerLevel мир, long сейчас) {
      ЗапасЖелеза ж = who.запасЖелеза();
      BlockPos где = ж.сломана();
      if (где == null) {
         this.кончил = true;
      } else if (this.подойти(who, мир, ДеревянныеВещи.гдеВстать(мир, who, где), 1.6)) {
         who.stop();
         this.trip = -1;
         if (!this.сказалСломал) {
            this.сказалСломал = true;
            Player кто = ж.сломалКто(мир);
            if (кто != null && кто.isAlive() && кто.distanceTo(who) <= 16.0 && who.hasLineOfSight(кто)) {
               who.ответить(Lines.ПЕЧКА_СЛОМАЛ, кто);
               return;
            }
         }

         Gaze.глазами(who, Vec3.atCenterOf(где));
         Порт26.swing(who, InteractionHand.MAIN_HAND);
         ж.подобратьСЗемли(who, мир);
         this.кончил = true;
      } else {
         if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0434\u043e \u0441\u043b\u043e\u043c\u0430\u043d\u043d\u043e\u0439 \u043f\u0435\u0447\u043a\u0438 {} \u043d\u0435 \u0434\u043e\u0448\u0451\u043b",
                  где.toShortString()
               );
            ж.сломануЗабыть();
            this.кончил = true;
         }
      }
   }

   private void уличнаяПечка(BoryaEntity who, ServerLevel мир, long сейчас) {
      ЗапасЖелеза ж = who.запасЖелеза();
      if (this.печка == null || Печка.тут(мир, this.печка) == null) {
         ж.печка(null, false);
         this.кончил = true;
      } else if (this.подойти(who, мир, this.печка, 2.5)) {
         who.stop();
         this.trip = -1;
         Gaze.глазами(who, Vec3.atCenterOf(this.печка));
         if (Печка.забрать(who, мир, this.печка)) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0437\u0430\u0431\u0440\u0430\u043b \u0441\u0432\u043e\u044e \u043f\u0435\u0447\u043a\u0443 \u0441 \u0443\u043b\u0438\u0446\u044b {}",
                  this.печка.toShortString()
               );
         }

         ж.печка(null, false);
         this.кончил = true;
      } else {
         if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
            this.кончил = true;
         }
      }
   }

   private void взятьЖелезо(BoryaEntity who, Container ящик) {
      int взял = 0;

      for (int круг = 0; круг < 2 && взял < this.железаНадо; круг++) {
         for (int i = 0; i < ящик.getContainerSize() && взял < this.железаНадо; i++) {
            ItemStack s = ящик.getItem(i);
            if (круг == 0 ? ЖелезныеВещи.слиток(s) : ЖелезныеВещи.сырьё(s)) {
               int n = Math.min(s.getCount(), this.железаНадо - взял);
               ItemStack остаток = who.stow(s.split(n));
               взял += n - остаток.getCount();
               if (!остаток.isEmpty()) {
                  s.grow(остаток.getCount());
                  круг = 2;
                  break;
               }
            }
         }
      }

      int угля = this.взятьУголь(who, ящик, ЖелезныеВещи.угляНа(ЖелезныеВещи.сырьяУНего(who)) - ЖелезныеВещи.угляУНего(who));
      who.запасЖелеза().пересчитать();
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0432\u0437\u044f\u043b \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u0436\u0435\u043b\u0435\u0437\u0430 {} (\u043d\u0443\u0436\u043d\u043e \u0431\u044b\u043b\u043e {}), \u0443\u0433\u043b\u044f {}; \u0443 \u043c\u0435\u043d\u044f \u0441\u043b\u0438\u0442\u043a\u043e\u0432 {}, \u0441\u044b\u0440\u044c\u044f {}",
            new Object[]{взял, this.железаНадо, угля, ЖелезныеВещи.слитковУНего(who), ЖелезныеВещи.сырьяУНего(who)}
         );
   }

   private int взятьУголь(BoryaEntity who, Container ящик, int надо) {
      int взял = 0;

      for (int i = 0; i < ящик.getContainerSize() && взял < надо; i++) {
         ItemStack s = ящик.getItem(i);
         if (ЖелезныеВещи.уголь(s)) {
            int n = Math.min(s.getCount(), надо - взял);
            ItemStack остаток = who.stow(s.split(n));
            взял += n - остаток.getCount();
            if (!остаток.isEmpty()) {
               s.grow(остаток.getCount());
               break;
            }
         }
      }

      return взял;
   }

   private void взятьТопливо(BoryaEntity who, Container ящик) {
      int угля = this.взятьУголь(who, ящик, ЖелезныеВещи.угляНа(this.железаНадо) - ЖелезныеВещи.угляУНего(who));
      int дерева = 0;
      if (ЖелезныеВещи.угляУНего(who) <= 0) {
         int досок = ЖелезныеВещи.досокНаПлавку(this.железаНадо);

         for (int i = 0; i < ящик.getContainerSize() && ДеревянныеВещи.вМешке(who).вДосках() < досок; i++) {
            for (ItemStack s = ящик.getItem(i);
               !s.isEmpty() && (ДеревянныеВещи.бревно(s) || ДеревянныеВещи.доска(s)) && ДеревянныеВещи.вМешке(who).вДосках() < досок;
               дерева++
            ) {
               ItemStack остаток = who.stow(s.split(1));
               if (!остаток.isEmpty()) {
                  s.grow(остаток.getCount());
                  i = ящик.getContainerSize();
                  break;
               }
            }
         }
      }

      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0432\u0437\u044f\u043b \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u0442\u043e\u043f\u043b\u0438\u0432\u043e: \u0443\u0433\u043b\u044f {}, \u0434\u0435\u0440\u0435\u0432\u0430 {} (\u043d\u0430 {} \u0440\u0443\u0434\u044b)",
            new Object[]{угля, дерева, this.железаНадо}
         );
   }

   private void делает(BoryaEntity who, ServerLevel мир) {
      if (this.мастерская == null) {
         this.кончил = true;
      } else if (this.мастерская.тик(who, мир, this)) {
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0437\u0430 \u0432\u0435\u0440\u0441\u0442\u0430\u043a\u043e\u043c {}: \u0441\u0434\u0435\u043b\u0430\u043b {}{}",
               new Object[]{this.мастерская.шаг(), this.мастерская.сделал, this.мастерская.почему.isEmpty() ? "" : ", " + this.мастерская.почему}
            );
         if (this.временный && this.верстак != null) {
            ДеревянныеВещи.забратьВерстак(who, мир, this.верстак);
            this.временный = false;
         }

         this.мастерская = null;
         this.кончил = true;
      }
   }

   private void поход(BoryaEntity who, ServerLevel мир) {
      HomeMemory.Дом дом = who.дом().дом();
      List<ДеревянныеВещи.Заказ> нужны = ДеревянныеВещи.наДерево(who, мир);
      ДеревянныеВещи.Дерево есть = ДеревянныеВещи.своё(who, мир, 0);
      int брёвен = Math.max(1, ДеревянныеВещи.брёвенСебе(who, мир, нужны, 0));
      BlockPos откуда = дом == null ? who.blockPosition() : BlockPos.containing(дом.x(), дом.низ(), дом.z());
      Request р = new Request(who.getUUID(), откуда);
      р.себе = true;
      р.сколько = брёвен;
      р.переменБыло = who.запасДерева().перемен();
      who.дрова(р);
      р.идуОткуда = who.position();
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0438\u0434\u0443 \u0437\u0430 \u0434\u0435\u0440\u0435\u0432\u043e\u043c \u0441\u0435\u0431\u0435: {} \u0431\u0440\u0451\u0432\u0435\u043d (\u043d\u0443\u0436\u043d\u043e {}, \u0435\u0441\u0442\u044c \u0434\u043e\u0441\u043e\u043a {})",
            new Object[]{брёвен, нужны, есть.вДосках()}
         );
      this.кончил = true;
   }

   private void просит(BoryaEntity who, ServerLevel мир, long сейчас) {
      Player ты = ДеревянныеВещи.тыРядом(who);
      if (ты == null) {
         this.кончил = true;
      } else if (!this.подойти(who, мир, ты.blockPosition(), 3.5)) {
         if (сейчас - this.шагС > 1200L) {
            this.кончил = true;
         }
      } else {
         who.stop();
         this.trip = -1;
         who.ответить(Lines.ИНСТР_ДЕРЕВА_НЕТ, ты);
         who.запасДерева().попросилДерево();
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0434\u0435\u0440\u0435\u0432\u044c\u0435\u0432 \u043d\u0435\u0442, \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u043b \u0443 \u0442\u0435\u0431\u044f \u0434\u0435\u0440\u0435\u0432\u043e"
            );
         this.кончил = true;
      }
   }

   private void проситКамень(BoryaEntity who, ServerLevel мир, long сейчас) {
      Player ты = ДеревянныеВещи.тыРядом(who);
      if (ты != null && who.hasLineOfSight(ты)) {
         if (!this.подойти(who, мир, ты.blockPosition(), 3.5)) {
            if (сейчас - this.шагС > 1200L) {
               this.кончил = true;
            }
         } else {
            who.stop();
            this.trip = -1;
            who.ответить(Lines.КАМЕНЬ_ДАЙ, ты);
            who.запасДерева().попросилКамень();
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 {}: \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u043b \u0443 \u0442\u0435\u0431\u044f \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a",
                  Кирка.ступеньКирки() < 1
                     ? "\u043d\u0430\u0432\u044b\u043a\u0430 \u043a\u0438\u0440\u043a\u0438 \u043d\u0435\u0442"
                     : "\u043a\u0430\u043c\u043d\u044f \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442"
               );
            this.кончил = true;
         }
      } else {
         this.кончил = true;
      }
   }

   private void уличный(BoryaEntity who, ServerLevel мир, long сейчас) {
      if (this.верстак == null || !мир.getBlockState(this.верстак).is(Blocks.CRAFTING_TABLE)) {
         who.запасДерева().уличныйВерстак(null);
         this.кончил = true;
      } else if (this.подойти(who, мир, this.верстак, 2.5)) {
         who.stop();
         this.trip = -1;
         Gaze.глазами(who, Vec3.atCenterOf(this.верстак));
         ДеревянныеВещи.забратьВерстак(who, мир, this.верстак);
         who.запасДерева().уличныйВерстак(null);
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0434\u043e\u0431\u044b\u0447\u0430 \u2014 \u0437\u0430\u0431\u0440\u0430\u043b \u0441\u0432\u043e\u0439 \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u0441 \u0443\u043b\u0438\u0446\u044b {}",
               this.верстак.toShortString()
            );
         this.кончил = true;
      } else {
         if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
            this.кончил = true;
         }
      }
   }

   private boolean подойти(BoryaEntity who, ServerLevel мир, BlockPos куда, double близко) {
      double dx = who.getX() - (куда.getX() + 0.5);
      double dz = who.getZ() - (куда.getZ() + 0.5);
      if (Math.hypot(dx, dz) <= близко && Math.abs(who.getY() - куда.getY()) < 2.5) {
         return true;
      } else {
         long сейчас = мир.getGameTime();
         boolean идёт = this.trip >= 0 && who.trip() == this.trip;
         boolean ушла = this.послан == null || this.послан.distSqr(куда) > 9.0;
         if ((!идёт || ушла) && сейчас >= this.идтиНеРаньше) {
            who.вплавь(true);
            if (who.sendTo(куда)) {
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

   private static enum Ставит {
      СДЕЛАТЬ,
      РЕШИТЬ,
      К_ТЕБЕ,
      ЖДЁТ_ОТВЕТ,
      ЖДЁТ_ПОКАЗ,
      ИДТИ,
      ПОСТАВИТЬ;
   }

   static enum Шаг {
      ГОТОВОЕ,
      ДЕРЕВО,
      ВЕРСТАК,
      ДЕЛАЕТ,
      ЛИШНЕЕ,
      ПОХОД,
      ПРОСИТ,
      УЛИЧНЫЙ,
      КАМЕНЬ,
      КАМЕНЬ_ДАЙ,
      НАБОР,
      КОПАТЬ_КАМЕНЬ,
      ЖЕЛЕЗО,
      ТОПЛИВО,
      ЖЕЛЕЗО_ДАЙ,
      ПЕЧКА,
      ПЛАВИТ,
      ВЕРНИ,
      ПОДОБРАТЬ,
      УЛИЧНАЯ,
      ПЕЧКА_КАМЕНЬ;
   }
}
