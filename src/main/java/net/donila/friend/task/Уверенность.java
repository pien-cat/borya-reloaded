package net.donila.friend.task;

import net.minecraft.world.entity.EntityTypes;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

final class Уверенность {
   static final double ЗАПАС = 10.0;
   static final double СЧИТАЕТ = 16.0;
   static final double НА_ТЕБЕ = 5.0;
   static final double НА_ТЕБЕ_НЕ_ИЗ_ТАБЛИЦЫ = 2.0;
   static final double НЕ_ИЗ_ТАБЛИЦЫ = 50.0;
   static final double НИКОГДА = 1000.0;
   private static final float ВЕСЬ_ЗАПАС_ОТ = 0.75F;
   private static final double СЛЕДУЮЩИЙ_ПРИ_РАЗМАХЕ = 0.6666666666666666;
   private static final double КРИПЕР_У_ДОМА = 12.0;
   static final double НЕЙТРАЛЬНЫЙ_ОТ = 5.0;
   static final double УВЕРЕННЫЙ_ОТ = 10.0;

   static double вес(Mob м, boolean незеритВесь) {
      EntityType<?> т = м.getType();
      if (т != EntityTypes.BEE
         && т != EntityTypes.WARDEN
         && т != EntityTypes.WITHER
         && т != EntityTypes.ENDER_DRAGON
         && т != EntityTypes.ELDER_GUARDIAN
         && т != EntityTypes.PHANTOM) {
         if (м instanceof Slime слизень && !(м instanceof MagmaCube)) {
            return слизень.getSize() >= 4 ? 8.0 : 2.0;
         } else if (т == EntityTypes.SILVERFISH || т == EntityTypes.ENDERMITE || т == EntityTypes.GOAT) {
            return 2.0;
         } else if (т == EntityTypes.SPIDER || т == EntityTypes.WOLF) {
            return 4.0;
         } else if (т != EntityTypes.SKELETON && т != EntityTypes.STRAY && т != EntityTypes.BOGGED && т != EntityTypes.PILLAGER) {
            if (т == EntityTypes.DROWNED && м.getMainHandItem().is(Items.TRIDENT)) {
               return незеритВесь ? 15.0 : 1000.0;
            } else if (т == EntityTypes.CREEPER) {
               return Снаряжение.навыкКрипера() ? 12.0 : 1000.0;
            } else if (т != EntityTypes.ZOMBIE && т != EntityTypes.HUSK && т != EntityTypes.ZOMBIE_VILLAGER && т != EntityTypes.DROWNED) {
               if (т == EntityTypes.CAVE_SPIDER) {
                  return 8.0;
               } else if (т == EntityTypes.WITCH
                  || т == EntityTypes.POLAR_BEAR
                  || т == EntityTypes.GUARDIAN
                  || т == EntityTypes.ZOMBIFIED_PIGLIN
                  || т == EntityTypes.VEX) {
                  return 16.0;
               } else {
                  return т != EntityTypes.VINDICATOR && т != EntityTypes.ENDERMAN && т != EntityTypes.EVOKER ? 50.0 : 30.0;
               }
            } else {
               return м instanceof Zombie зомби && зомби.isBaby() ? 8.0 : 6.0;
            }
         } else {
            return Снаряжение.навыкСкелетов() ? 15.0 : 1000.0;
         }
      } else {
         return 1000.0;
      }
   }

   static boolean вплотную(Mob м) {
      EntityType<?> т = м.getType();
      return !Enemies.стрелок(м)
         && т != EntityTypes.WITCH
         && т != EntityTypes.CREEPER
         && т != EntityTypes.GUARDIAN
         && т != EntityTypes.EVOKER
         && (т != EntityTypes.DROWNED || !м.getMainHandItem().is(Items.TRIDENT));
   }

   static double запас(BoryaEntity who) {
      return запас(who, false, null);
   }

   static double запас(BoryaEntity who, boolean стрелки, Mob цель) {
      float доля = who.getHealth() / who.getMaxHealth();
      return (10.0 + Снаряжение.бонус(who, стрелки, цель)) * (доля > 0.75F ? 1.0F : доля);
   }

   static boolean стрелкиВСчёте(BoryaEntity who, Mob цель) {
      if (цель != null && Enemies.стрелок(цель)) {
         return true;
      } else {
         Enemies враги = who.враги();

         for (Mob м : враги.злые()) {
            if (м.isAlive() && м.distanceTo(who) <= 16.0 && враги.знает(м) && Enemies.стрелок(м)) {
               return true;
            }
         }

         return false;
      }
   }

   static double сумма(BoryaEntity who, Mob цель) {
      double сумма = 0.0;
      double самый = цель == null ? 0.0 : сколько(who, цель);
      Enemies враги = who.враги();

      for (Mob м : враги.злые()) {
         if (м.isAlive() && м != цель && !(м.distanceTo(who) > 16.0) && враги.знает(м)) {
            сумма += сколько(who, м);
            самый = Math.max(самый, сколько(who, м));
         }
      }

      сумма = цель == null ? сумма : сумма + сколько(who, цель);
      return Снаряжение.умеетРазмах(who) ? самый + (сумма - самый) * 0.6666666666666666 : сумма;
   }

   private static double сколько(BoryaEntity who, Mob м) {
      double вес = вес(м, Снаряжение.незеритВесь(who));
      return Threat.наКого(м) instanceof Player && вплотную(м) ? вес / (вес == 50.0 ? 2.0 : 5.0) : вес;
   }

   static boolean осилит(BoryaEntity who, Mob цель) {
      boolean стрелки = стрелкиВСчёте(who, цель);
      double сумма = сумма(who, цель);
      double запас = запас(who, стрелки, цель);
      if (сумма <= запас) {
         return true;
      }

      // Толпа злых ближнего боя, а у Бори меч: берётся, пока не ранен, если толпа не больше полутора полных запасов
      // (трое зомби, один из них малыш, — 20 при 19 с железным мечом); драку бросает, как от одного: когда запаса
      // не хватает на самого сильного из них. Иначе после первого удара — «не осилю», бежит к игроку, звери гибнут.
      if (цель == null || !вплотную(цель) || Снаряжение.лучшийМеч(who, цель).isEmpty()) {
         return false;
      }

      boolean вДраке = who.tasks().current() instanceof Fight || who.снаряжение().толькоДрался(who);
      return сумма <= (10.0 + Снаряжение.бонус(who, стрелки, цель)) * 1.5
         && самый(who, цель) <= запас
         && (вДраке || !who.ранен());
   }

   /** вес самого тяжёлого из злых в счёте (цель и знакомые злые в 16 бл) */
   static double самый(BoryaEntity who, Mob цель) {
      double самый = цель == null ? 0.0 : сколько(who, цель);
      Enemies враги = who.враги();

      for (Mob м : враги.злые()) {
         if (м.isAlive() && м != цель && !(м.distanceTo(who) > 16.0) && враги.знает(м)) {
            самый = Math.max(самый, сколько(who, м));
         }
      }

      return самый;
   }

   static Set<String> метки(BoryaEntity who, Mob цель) {
      Set<String> метки = new HashSet<>(Enemies.про(цель));
      Enemies враги = who.враги();
      int ещё = 0;
      boolean разные = false;

      for (Mob м : враги.злые()) {
         if (м.isAlive() && м != цель && м.distanceTo(who) <= 16.0 && враги.знает(м)) {
            ещё++;
            разные |= м.getType() != цель.getType();
         }
      }

      if (ещё > 0) {
         метки.add("\u043c\u043d\u043e\u0433\u043e");
      }

      if (разные) {
         метки.add("\u0440\u0430\u0437\u043d\u044b\u0435");
      }

      if (цель instanceof Drowned) {
         метки.add(цель.isInWater() ? "\u0432 \u0432\u043e\u0434\u0435" : "\u043d\u0430 \u0441\u0443\u0448\u0435");
      }

      if (who.level() instanceof ServerLevel мир && мир.isVillage(who.blockPosition())) {
         метки.add("\u0432 \u0434\u0435\u0440\u0435\u0432\u043d\u0435");
      }

      HomeMemory.Дом дом = who.дом().дом();
      if (цель instanceof Creeper && дом != null && Math.hypot(цель.getX() - дом.x(), цель.getZ() - дом.z()) <= 12.0) {
         метки.add("\u0443 \u0434\u043e\u043c\u0430");
      }

      метки.add(тон(сильнее(who, цель)));
      if (who.getMainHandItem().isEmpty()) {
         метки.add("\u043a\u0443\u043b\u0430\u043a\u0438");
      }

      return метки;
   }

   static double сильнее(BoryaEntity who, Mob цель) {
      return запас(who, стрелкиВСчёте(who, цель), цель) - сумма(who, цель);
   }

   static String тон(double сильнее) {
      return сильнее >= 10.0
         ? "\u0443\u0432\u0435\u0440\u0435\u043d\u043d\u044b\u0439"
         : (
            сильнее >= 5.0
               ? "\u043d\u0435\u0439\u0442\u0440\u0430\u043b\u044c\u043d\u044b\u0439"
               : "\u043d\u0435\u0443\u0432\u0435\u0440\u0435\u043d\u043d\u044b\u0439"
         );
   }

   static String тонДоДраки(BoryaEntity who, Mob цель) {
      boolean дерётся = (Fight.всегда || OpenSkills.бой()) && !who.entityTags().contains("mcfriend.\u0431\u0435\u0437_\u0434\u0440\u0430\u043a\u0438");
      return дерётся ? тон(сильнее(who, цель)) : "\u043d\u0435\u0443\u0432\u0435\u0440\u0435\u043d\u043d\u044b\u0439";
   }

   private Уверенность() {
   }
}
