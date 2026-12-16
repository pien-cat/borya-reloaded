package net.donila.friend.task;

import net.minecraft.world.item.ToolMaterial;
import net.donila.friend.port.Вещь26;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ПробаПодарка;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class Броски {
   public static final double ПОРОГ = 0.65;
   static final double ОСНОВА = -3.0;
   static final double ВЗГЛЯД = 2.5;
   static final double БЛИЗКО = 1.5;
   static final double УПАЛА = 1.5;
   static final double СТОЯЛ = 1.0;
   static final double УГОЛ_ДА = 15.0;
   static final double УГОЛ_НЕТ = 60.0;
   static final double ДАЛЬ_ДА = 3.0;
   static final double ДАЛЬ_НЕТ = 8.0;
   static final double УПАЛА_ДА = 1.5;
   static final double УПАЛА_НЕТ = 3.5;
   static final double СКОРОСТЬ_ДА = 1.0;
   static final double СКОРОСТЬ_НЕТ = 5.0;
   static final double ЗАМЕЧАЕТ = 16.0;
   static final int ЛЕЧЬ_ДОЛЬШЕ = 30;
   static final int ГЛЯНУТЬ = 20;
   static final double ЗАБЫТЬ_ДАЛЬ = 24.0;
   static final int ЗАБЫТЬ_ПОСЛЕ = 6000;
   static final int СЛЕД = 6;
   private final Map<UUID, Броски.Бросок> все = new LinkedHashMap<>();
   private final Map<UUID, ArrayDeque<Vec3>> следы = new HashMap<>();

   public void тик(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир) {
         long var12 = мир.getGameTime();

         for (Player ты : мир.players()) {
            ArrayDeque<Vec3> след = this.следы.computeIfAbsent(ты.getUUID(), u -> new ArrayDeque<>());
            if (ты.distanceTo(who) > 32.0) {
               след.clear();
            } else {
               след.addLast(ты.position());

               while (след.size() > 6) {
                  след.removeFirst();
               }
            }
         }

         for (ItemEntity e : мир.getEntitiesOfClass(
            ItemEntity.class, who.getBoundingBox().inflate(16.0), в -> в.isAlive() && в.getAge() <= 2 && в.getOwner() instanceof Player
         )) {
            if (!this.все.containsKey(e.getUUID()) && e.getOwner() instanceof Player тыx && !тыx.isSpectator()) {
               Броски.Суд суд = просьба(who, e.getItem(), var12) ? Броски.Суд.ПРОСЬБА : Броски.Суд.ЛЕТИТ;
               this.все.put(e.getUUID(), new Броски.Бросок(e, тыx, угол(тыx, who), тыx.distanceTo(who), this.скорость(тыx), суд, var12));
               if (суд == Броски.Суд.ПРОСЬБА) {
                  boolean ищет = who.tasks().current() instanceof Поесть поесть && !поесть.просит() && поесть.ищетСебе(who);
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: {} \u043e\u0442 \u0442\u0435\u0431\u044f \u2014 {}, \u0431\u0435\u0440\u0443 \u0431\u0435\u0437 \u0441\u0443\u0434\u0430",
                        e.getItem().getHoverName().getString(),
                        ищет
                           ? "\u0433\u043e\u043b\u043e\u0434\u0435\u043d, \u0438\u0449\u0443 \u0435\u0434\u0443"
                           : "\u044d\u0442\u043e \u044f \u0441\u0430\u043c \u043f\u0440\u043e\u0441\u0438\u043b"
                     );
               }
            }
         }

         Iterator<Entry<UUID, Броски.Бросок>> it = this.все.entrySet().iterator();

         while (it.hasNext()) {
            Броски.Бросок б = it.next().getValue();
            ItemEntity ex = б.вещь;
            if (!ex.isAlive() || ex.level() != мир || ex.distanceTo(who) > 24.0 || ex.getAge() > 6000) {
               it.remove();
            } else if (б.суд == Броски.Суд.ЛЕТИТ) {
               boolean легла = ex.onGround()
                  || ex.isInWater()
                  || ex.getAge() > 5 && ex.getDeltaMovement().lengthSqr() < 4.0E-4
                  || ex.getAge() >= 30
                  || !ex.hasPickUpDelay();
               if (легла) {
                  this.судить(who, б, var12);
               }
            }
         }
      }
   }

   private void судить(BoryaEntity who, Броски.Бросок б, long сейчас) {
      double dx = б.вещь.getX() - who.getX();
      double dz = б.вещь.getZ() - who.getZ();
      б.упала = Math.sqrt(dx * dx + dz * dz);
      double взгляд = 2.5 * доля(б.угол, 15.0, 60.0);
      double близко = 1.5 * доля(б.даль, 3.0, 8.0);
      double рядом = 1.5 * доля(б.упала, 1.5, 3.5);
      double стоял = 1.0 * доля(б.скорость, 1.0, 5.0);
      б.процент = 1.0 / (1.0 + Math.exp(-(-3.0 + взгляд + близко + рядом + стоял)));
      б.суд = б.процент >= 0.65 ? Броски.Суд.ПОДАРОК : Броски.Суд.МУСОР;
      б.судилВ = сейчас;
      String что = б.вещь.getItem().getHoverName().getString();
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: {} \u2014 {} {}% (\u043f\u043e\u0432\u0451\u0440\u043d\u0443\u0442 {}\u00b0, \u0442\u044b \u0432 {} \u0431\u043b, \u043b\u0435\u0433\u043b\u0430 \u0432 {} \u0431\u043b, \u0448\u0451\u043b {} \u0431\u043b/\u0441)",
            new Object[]{
               что,
               б.суд == Броски.Суд.ПОДАРОК
                  ? "\u043f\u043e\u0434\u0430\u0440\u043e\u043a"
                  : "\u043c\u0443\u0441\u043e\u0440, \u043d\u0435 \u0431\u0435\u0440\u0443",
               Math.round(б.процент * 100.0),
               String.format(Locale.ROOT, "%.0f", б.угол),
               String.format(Locale.ROOT, "%.1f", б.даль),
               String.format(Locale.ROOT, "%.1f", б.упала),
               String.format(Locale.ROOT, "%.1f", б.скорость)
            }
         );
      if (who.entityTags().contains("mcfriend.proba_podarka")) {
         ПробаПодарка.сказать(б.кто, что, б.процент, б.суд == Броски.Суд.ПОДАРОК, б.угол, взгляд, б.даль, близко, б.упала, рядом, б.скорость, стоял);
      }
   }

   static boolean просьба(BoryaEntity who, ItemStack s, long сейчас) {
      if (!s.has(DataComponents.FOOD)
         || !(who.tasks().current() instanceof Поесть поесть && (поесть.просит() || поесть.ищетСебе(who) && Поесть.можноИзРук(s)))
            && !who.голод().кусочекЖдёт(сейчас)) {
         if (s.is(ItemTags.AXES) && Инструменты.ждётТопор(who)) {
            return true;
         } else if (who.запасДерева().просит(who, s) || who.запасЖелеза().просит(who, s)) {
            return true;
         } else {
            return !who.снаряжение().ждёт() || (who.снаряжение().ждётБроню() ? !(Вещь26.броня(s)) : !s.is(ItemTags.SWORDS))
               ? Рыба.рыба(s) && who.рыба().ждёт(сейчас)
               : true;
         }
      } else {
         return true;
      }
   }

   static double угол(Player ты, Entity к) {
      double dx = к.getX() - ты.getX();
      double dz = к.getZ() - ты.getZ();
      if (dx * dx + dz * dz < 1.0E-4) {
         return 0.0;
      } else {
         double надо = Math.toDegrees(Math.atan2(-dx, dz));
         return Math.abs(Mth.wrapDegrees(ты.getYRot() - надо));
      }
   }

   double скорость(Player ты) {
      ArrayDeque<Vec3> след = this.следы.get(ты.getUUID());
      if (след != null && след.size() >= 2) {
         Vec3 было = след.peekFirst();
         Vec3 стало = след.peekLast();
         double dx = стало.x - было.x;
         double dz = стало.z - было.z;
         return Math.sqrt(dx * dx + dz * dz) * 20.0 / (след.size() - 1);
      } else {
         return 0.0;
      }
   }

   static double доля(double x, double да, double нет) {
      return Mth.clamp((нет - x) / (нет - да), 0.0, 1.0);
   }

   public boolean мусор(ItemEntity e) {
      Броски.Бросок б = this.все.get(e.getUUID());
      return б != null && б.суд == Броски.Суд.МУСОР;
   }

   public boolean ждётСуда(ItemEntity e) {
      Броски.Бросок б = this.все.get(e.getUUID());
      return б != null && б.суд == Броски.Суд.ЛЕТИТ;
   }

   public Boolean судил(ItemEntity e) {
      Броски.Бросок б = this.все.get(e.getUUID());
      return б != null && б.суд != Броски.Суд.ЛЕТИТ ? б.взять() : null;
   }

   public ItemEntity ближнийПодарок(BoryaEntity who, Predicate<ItemStack> какой) {
      ItemEntity ближний = null;

      for (Броски.Бросок б : this.все.values()) {
         ItemEntity e = б.вещь;
         if (б.взять()
            && !б.недойти
            && e.isAlive()
            && какой.test(e.getItem())
            && Pickup.лежит(e)
            && !Pickup.достаёт(who, e)
            && !(e.distanceTo(who) > 8.0)
            && (ближний == null || e.distanceToSqr(who) < ближний.distanceToSqr(who))) {
            ближний = e;
         }
      }

      return ближний;
   }

   public void недойти(ItemEntity e) {
      Броски.Бросок б = this.все.get(e.getUUID());
      if (б != null) {
         б.недойти = true;
      }
   }

   public ItemEntity глядеть(long сейчас) {
      Броски.Бросок последний = null;

      for (Броски.Бросок б : this.все.values()) {
         boolean глядит = б.суд == Броски.Суд.ЛЕТИТ || б.суд == Броски.Суд.ПРОСЬБА && сейчас - б.бросилВ <= 50L || б.судилВ >= 0L && сейчас - б.судилВ <= 20L;
         if (глядит && б.вещь.isAlive() && (последний == null || б.бросилВ >= последний.бросилВ)) {
            последний = б;
         }
      }

      return последний != null ? последний.вещь : null;
   }

   public boolean мусорРядом(Player ты, BoryaEntity who) {
      for (Броски.Бросок б : this.все.values()) {
         if (б.суд == Броски.Суд.МУСОР && б.кто == ты && б.вещь.isAlive() && б.вещь.distanceTo(who) <= 8.0) {
            return true;
         }
      }

      return false;
   }

   public int этоТебе(Player ты, BoryaEntity who) {
      int стало = 0;

      for (Броски.Бросок б : this.все.values()) {
         if (б.суд == Броски.Суд.МУСОР && б.кто == ты && б.вещь.isAlive() && б.вещь.distanceTo(who) <= 8.0) {
            б.суд = Броски.Суд.ПОДАРОК;
            б.недойти = false;
            стало++;
         }
      }

      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u00ab\u042d\u0442\u043e \u0442\u0435\u0431\u0435\u00bb \u2014 {} \u043c\u0443\u0441\u043e\u0440\u043d\u044b\u0445 \u0441\u0442\u0430\u043b\u0438 \u043f\u043e\u0434\u0430\u0440\u043a\u0430\u043c\u0438",
            стало
         );
      return стало;
   }

   public static final class Бросок {
      final ItemEntity вещь;
      final Player кто;
      final double угол;
      final double даль;
      final double скорость;
      Броски.Суд суд;
      double процент = -1.0;
      double упала = -1.0;
      long судилВ = -1L;
      long бросилВ;
      boolean недойти;

      Бросок(ItemEntity вещь, Player кто, double угол, double даль, double скорость, Броски.Суд суд, long бросилВ) {
         this.вещь = вещь;
         this.кто = кто;
         this.угол = угол;
         this.даль = даль;
         this.скорость = скорость;
         this.суд = суд;
         this.бросилВ = бросилВ;
      }

      boolean взять() {
         return this.суд == Броски.Суд.ПОДАРОК || this.суд == Броски.Суд.ПРОСЬБА;
      }
   }

   public static enum Суд {
      ЛЕТИТ,
      ПОДАРОК,
      МУСОР,
      ПРОСЬБА;
   }
}
