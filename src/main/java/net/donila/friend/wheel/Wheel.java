package net.donila.friend.wheel;

import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.Появление;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Wood;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.РудуТебе;
import net.donila.friend.task.СвояШахта;
import net.donila.friend.wood.Axes;
import net.donila.friend.wood.Chops;
import net.donila.friend.wood.Request;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

public final class Wheel {
   public static final String ИДИ = "\u0438\u0434\u0438";
   public static final String НЕ_ХОДИ = "\u043d\u0435_\u0445\u043e\u0434\u0438";
   public static final String ДОМОЙ = "\u0434\u043e\u043c\u043e\u0439";
   public static final String КРОВАТЬ = "\u043a\u0440\u043e\u0432\u0430\u0442\u044c";
   public static final String РАЗБУДИТЬ = "\u0440\u0430\u0437\u0431\u0443\u0434\u0438\u0442\u044c";
   public static final String ДЕРЕВО = "\u0434\u0435\u0440\u0435\u0432\u043e";
   public static final String ЕДЫ = "\u0435\u0434\u044b";
   public static final String ПРОВОЖУ = "\u043f\u0440\u043e\u0432\u043e\u0436\u0443";
   public static final String НЕ_ПРОВОЖУ = "\u043d\u0435_\u043f\u0440\u043e\u0432\u043e\u0436\u0443";
   public static final String ШАХТА_ПОШЛИ = "\u0448\u0430\u0445\u0442\u0430_\u043f\u043e\u0448\u043b\u0438";
   public static final String ШАХТА_НЕТ = "\u0448\u0430\u0445\u0442\u0430_\u043d\u0435\u0442";
   public static final String ОТДАЙ_РУДУ = "\u043e\u0442\u0434\u0430\u0439_\u0440\u0443\u0434\u0443";
   public static final String В_ШАХТУ = "\u0432_\u0448\u0430\u0445\u0442\u0443";
   public static final String ПОПРОСИТЬ = "\u041f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u044c\u2026";
   public static final double РАЗБУДИТЬ_РЯДОМ = 4.0;
   public static final double БОРЯ_ДАЛЬШЕ = 128.0;
   public static final double РУКА = 6.0;
   static final String ПОКАЖИ_МЕСТО = "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u043f\u043e\u043a\u0430\u0436\u0438 \u043c\u0435\u0441\u0442\u043e";
   public static final String ВЕРСТАК_ПОКАЖУ = "\u0432\u0435\u0440\u0441\u0442\u0430\u043a_\u043f\u043e\u043a\u0430\u0436\u0443";
   public static final String ВЕРСТАК_ГДЕ_ХОЧЕШЬ = "\u0432\u0435\u0440\u0441\u0442\u0430\u043a_\u0433\u0434\u0435_\u0445\u043e\u0447\u0435\u0448\u044c";
   public static final String ПОКА_ТАК = "\u0441\u043d\u0430\u0440\u044f\u0436\u0435\u043d\u0438\u0435_\u043f\u043e\u043a\u0430";
   public static final String ЕДА_НЕТ = "\u0435\u0434\u0430_\u043d\u0435\u0442";
   public static final String ЭТО_ТЕБЕ = "\u044d\u0442\u043e_\u0442\u0435\u0431\u0435";
   public static final String ХВАТИТ = "\u0434\u0440\u043e\u0432\u0430_\u0445\u0432\u0430\u0442\u0438\u0442";
   public static final String РУКАМИ = "\u0434\u0440\u043e\u0432\u0430_\u0440\u0443\u043a\u0430\u043c\u0438";
   public static final String МОЖНО = "\u0434\u0440\u043e\u0432\u0430_\u043c\u043e\u0436\u043d\u043e";
   public static final String НЕЛЬЗЯ = "\u0434\u0440\u043e\u0432\u0430_\u043d\u0435\u043b\u044c\u0437\u044f";
   public static final String ОТДАЙ = "\u0434\u0440\u043e\u0432\u0430_\u043e\u0442\u0434\u0430\u0439";
   public static final String ПУСТЬ = "\u0434\u0440\u043e\u0432\u0430_\u043f\u0443\u0441\u0442\u044c";
   public static final String НЕ_НАДО = "\u0434\u0440\u043e\u0432\u0430_\u043d\u0435_\u043d\u0430\u0434\u043e";
   static final String В_ШАХТУ_УЖЕ = "\u0411\u043e\u0440\u044f \u0438 \u0442\u0430\u043a \u0443\u0436\u0435 \u044d\u0442\u043e \u0434\u0435\u043b\u0430\u0435\u0442";
   static final String В_ШАХТУ_ПОСЛЕ_ДОЖДЯ = "\u041f\u043e\u0439\u0434\u0451\u0442 \u043f\u043e\u0441\u043b\u0435 \u0434\u043e\u0436\u0434\u044f";
   static final String В_ШАХТУ_РАНЕН = "\u0411\u043e\u0440\u044f \u0440\u0430\u043d\u0435\u043d";
   static final String ЕДЫ_УЖЕ = "\u0411\u043e\u0440\u044f \u0438 \u0442\u0430\u043a \u0443\u0436\u0435 \u044d\u0442\u043e \u0434\u0435\u043b\u0430\u0435\u0442";
   private static final String ПРОВОДЫ_ОТВЕТЬ = "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u043e\u0442\u0432\u0435\u0442\u044c \u0411\u043e\u0440\u0435";
   static final String ШАХТА_ЗАПЕРТА = "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0432\u044b\u0439\u0434\u0438\u0442\u0435 \u0438\u0437 \u0448\u0430\u0445\u0442\u044b";
   static final String ДАЛЕКО_ОТ_ДОМА = "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0432\u0435\u0440\u043d\u0438\u0442\u0435\u0441\u044c \u043a \u0434\u043e\u043c\u0443";
   static final long ПРОСЬБЫ_ПОСЛЕ = 3600L;
   static final String[] ПРОСЬБЫ_РАНО = new String[]{
      "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0441\u0430\u043c \u0445\u043e\u0442\u044c \u0447\u0442\u043e-\u043d\u0438\u0431\u0443\u0434\u044c \u0441\u0434\u0435\u043b\u0430\u0439",
      "\u0422\u043e\u043b\u044c\u043a\u043e \u043f\u0440\u0438\u0448\u0451\u043b, \u0430 \u0443\u0436\u0435 \u043f\u0440\u043e\u0441\u0438\u0448\u044c?",
      "\u041f\u0430\u0440\u0443 \u043c\u0438\u043d\u0443\u0442 \u043f\u043e\u0438\u0433\u0440\u0430\u0439 \u0441\u0430\u043c",
      "\u041d\u0430\u0447\u043d\u0438 \u0441\u0430\u043c, \u043f\u0440\u043e\u0441\u044c\u0431\u044b \u043f\u043e\u0434\u043e\u0436\u0434\u0443\u0442",
      "\u0411\u043e\u0440\u044f \u043f\u043e\u043a\u0430 \u043f\u043e\u0441\u043c\u043e\u0442\u0440\u0438\u0442, \u043a\u0430\u043a \u0442\u044b \u0441\u0430\u043c",
      "\u0422\u044b \u0442\u0443\u0442 \u0433\u043b\u0430\u0432\u043d\u044b\u0439, \u0432\u043e\u0442 \u0438 \u043d\u0430\u0447\u043d\u0438",
      "\u0420\u0443\u043a\u0438 \u0435\u0441\u0442\u044c? \u0412\u043e\u0442 \u0438 \u043d\u0430\u0447\u043d\u0438",
      "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u043f\u043e\u043a\u0430\u0436\u0438, \u043a\u0430\u043a \u0442\u044b \u0443\u043c\u0435\u0435\u0448\u044c",
      "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0434\u043e\u043a\u0430\u0436\u0438, \u0447\u0442\u043e \u0442\u044b \u043d\u0435 \u043b\u0435\u043d\u0442\u044f\u0439",
      "\u0425\u043e\u0442\u044c \u043f\u0430\u0440\u0443 \u043c\u0438\u043d\u0443\u0442 \u0431\u0435\u0437 \u043f\u0440\u043e\u0441\u044c\u0431",
      "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0442\u044b, \u043f\u043e\u0442\u043e\u043c \u0411\u043e\u0440\u044f"
   };
   public static boolean первыеМинутыНаСтенде;
   private static final boolean НА_СТЕНДЕ = System.getProperty("fabric-api.gametest") != null;
   static final String ГЛУБОКО_В_ШАХТЕ = "\u041c\u044b \u0433\u043b\u0443\u0431\u043e\u043a\u043e \u0432 \u0448\u0430\u0445\u0442\u0435";

   private Wheel() {
   }

   public static BoryaEntity ближний(ServerPlayer игрок) {
      return игрок.level()
         .getEntities(ModEntities.BORYA, б -> б.isAlive() && б.distanceToSqr(игрок) <= 16384.0)
         .stream()
         .min(Comparator.comparingDouble(игрок::distanceToSqr))
         .orElse(null);
   }

   public static BlockPos кровать(ServerPlayer игрок, long смотрю) {
      if (смотрю == Long.MIN_VALUE) {
         return null;
      } else {
         BlockPos где = BlockPos.of(смотрю);
         ServerLevel мир = игрок.level();
         if (мир.isLoaded(где) && !(игрок.getEyePosition().distanceTo(Vec3.atCenterOf(где)) > 6.0)) {
            BlockState s = мир.getBlockState(где);
            if (!(s.getBlock() instanceof BedBlock)) {
               return null;
            } else {
               return s.getValue(BedBlock.PART) == BedPart.HEAD ? где : где.relative(s.getValue(BedBlock.FACING));
            }
         } else {
            return null;
         }
      }
   }

   public static List<WheelShow.Ответ> ответы(ServerPlayer игрок, BoryaEntity боря, BlockPos кровать) {
      List<WheelShow.Ответ> ответы = new ArrayList<>();
      String ждёшь = ждёшь(боря);
      if (боря.switched("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439")) {
         boolean заперта = боря.шахта().заперта();
         boolean далеко = боря.заМнойДалеко();
         if (далеко) {
            boolean спит = боря.isSleeping();
            boolean обморок = боря.вОбмороке();
            boolean замурован = боря.замуровал() != null;
            ответы.add(
               new WheelShow.Ответ(
                  "\u0434\u043e\u043c\u043e\u0439",
                  "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439",
                  !заперта && !спит && !обморок && !замурован && ждёшь.isEmpty(),
                  заперта
                     ? "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0432\u044b\u0439\u0434\u0438\u0442\u0435 \u0438\u0437 \u0448\u0430\u0445\u0442\u044b"
                     : (
                        замурован
                           ? "\u0411\u043e\u0440\u044f \u0437\u0430\u043c\u0443\u0440\u043e\u0432\u0430\u043d"
                           : (
                              обморок
                                 ? "\u0411\u043e\u0440\u044f \u0432 \u043e\u0431\u043c\u043e\u0440\u043e\u043a\u0435"
                                 : (спит ? "\u0411\u043e\u0440\u044f \u0441\u043f\u0438\u0442" : ждёшь)
                           )
                     )
               )
            );
         } else {
            ответы.add(
               new WheelShow.Ответ(
                  "\u043d\u0435_\u0445\u043e\u0434\u0438",
                  "\u041c\u043e\u0436\u0435\u0448\u044c \u043d\u0435 \u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439",
                  !заперта && ждёшь.isEmpty(),
                  заперта
                     ? "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0432\u044b\u0439\u0434\u0438\u0442\u0435 \u0438\u0437 \u0448\u0430\u0445\u0442\u044b"
                     : ждёшь
               )
            );
         }
      } else if (!Появление.первыеДни(боря.level())) {
         boolean спит = боря.isSleeping();
         boolean обморок = боря.вОбмороке();
         boolean отказал = Tiredness.отдыхает(боря) && боря.усталость().отказалЗаМной() && Sleep.естьГдеЛечь(боря);
         boolean злой = боря.злится() && боря.злойОтказал();
         boolean провожаешь = боря.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ;
         boolean просит = !ждёшь.isEmpty();
         boolean замурован = боря.замуровал() != null;
         ответы.add(
            new WheelShow.Ответ(
               "\u0438\u0434\u0438",
               "\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439",
               !спит && !обморок && !отказал && !злой && !провожаешь && !просит && !замурован,
               замурован
                  ? "\u0411\u043e\u0440\u044f \u0437\u0430\u043c\u0443\u0440\u043e\u0432\u0430\u043d"
                  : (
                     обморок
                        ? "\u0411\u043e\u0440\u044f \u0432 \u043e\u0431\u043c\u043e\u0440\u043e\u043a\u0435"
                        : (
                           спит
                              ? "\u0411\u043e\u0440\u044f \u0441\u043f\u0438\u0442"
                              : (
                                 злой
                                    ? "\u0411\u043e\u0440\u044f \u0437\u043b\u0438\u0442\u0441\u044f"
                                    : (
                                       отказал
                                          ? "\u0411\u043e\u0440\u044f \u0431\u0435\u0437 \u0441\u0438\u043b"
                                          : (провожаешь ? "\u0411\u043e\u0440\u044f \u0438 \u0442\u0430\u043a \u0440\u044f\u0434\u043e\u043c" : ждёшь)
                                    )
                              )
                        )
                  )
            )
         );
      }

      if (Кирка.умеет() && боря.шахта().заперта()) {
         boolean есть = !боря.кирка().своя(боря).isEmpty();
         boolean спит = боря.isSleeping();
         boolean обморок = боря.вОбмороке();
         ответы.add(
            new WheelShow.Ответ(
               "\u043e\u0442\u0434\u0430\u0439_\u0440\u0443\u0434\u0443",
               "\u041e\u0442\u0434\u0430\u0439 \u043c\u043d\u0435 \u0440\u0443\u0434\u0443",
               есть && !спит && !обморок && ждёшь.isEmpty(),
               обморок
                  ? "\u0411\u043e\u0440\u044f \u0432 \u043e\u0431\u043c\u043e\u0440\u043e\u043a\u0435"
                  : (
                     спит
                        ? "\u0411\u043e\u0440\u044f \u0441\u043f\u0438\u0442"
                        : (!есть ? "\u0423 \u0411\u043e\u0440\u0438 \u043d\u0435\u0442 \u0440\u0443\u0434\u044b" : ждёшь)
                  )
            )
         );
      }

      if (боря.isSleeping()) {
         String нельзя = игрок.distanceTo(боря) > 4.0 ? "\u041f\u043e\u0434\u043e\u0439\u0434\u0438 \u043a \u043d\u0435\u043c\u0443" : ждёшь;
         ответы.add(
            new WheelShow.Ответ(
               "\u0440\u0430\u0437\u0431\u0443\u0434\u0438\u0442\u044c",
               "\u0420\u0430\u0437\u0431\u0443\u0434\u0438\u0442\u044c \u0411\u043e\u0440\u044e",
               нельзя.isEmpty(),
               нельзя
            )
         );
      }

      if (кровать != null) {
         HomeMemory.Дом дом = боря.дом().дом();
         String нельзя = "";
         if (дом == null) {
            нельзя = "\u0414\u043e\u043c\u0430 \u043d\u0435\u0442";
         } else if (!BoryaBed.вДоме(дом, кровать)) {
            нельзя = "\u041a\u0440\u043e\u0432\u0430\u0442\u044c \u043d\u0435 \u0432 \u0434\u043e\u043c\u0435";
         } else if (кровать.equals(боря.кровать().где())) {
            нельзя = "\u041e\u043d\u0430 \u0438 \u0442\u0430\u043a \u0435\u0433\u043e";
         } else {
            нельзя = ждёшь;
         }

         ответы.add(
            new WheelShow.Ответ(
               "\u043a\u0440\u043e\u0432\u0430\u0442\u044c",
               "\u042d\u0442\u043e \u0442\u0432\u043e\u044f \u043a\u0440\u043e\u0432\u0430\u0442\u044c",
               нельзя.isEmpty(),
               нельзя
            )
         );
      }

      String пойти = боря.дом().дом() != null ? "\u041f\u0440\u043e\u0432\u043e\u0436\u0443" : "\u041f\u043e\u0448\u043b\u0438";
      if (боря.шахта().ждётОтвета()) {
         ответы.add(new WheelShow.Ответ("\u0448\u0430\u0445\u0442\u0430_\u043f\u043e\u0448\u043b\u0438", "\u041f\u043e\u0448\u043b\u0438", true, ""));
         ответы.add(new WheelShow.Ответ("\u0448\u0430\u0445\u0442\u0430_\u043d\u0435\u0442", "\u041d\u0435\u0442", true, ""));
      }

      if (боря.проводить() == BoryaEntity.Проводить.ПРОСИТ) {
         ответы.add(new WheelShow.Ответ("\u043f\u0440\u043e\u0432\u043e\u0436\u0443", пойти, true, ""));
         ответы.add(new WheelShow.Ответ("\u043d\u0435_\u043f\u0440\u043e\u0432\u043e\u0436\u0443", "\u041d\u0435\u0442", true, ""));
      } else if (Foe.вНоре(боря) && игрок.level().isDarkOutside() && игрок.distanceTo(боря) <= 6.0) {
         ответы.add(new WheelShow.Ответ("\u043f\u0440\u043e\u0432\u043e\u0436\u0443", пойти, ждёшь.isEmpty(), ждёшь));
      }

      if (боря.снаряжение().ждёт()) {
         ответы.add(
            new WheelShow.Ответ(
               "\u0441\u043d\u0430\u0440\u044f\u0436\u0435\u043d\u0438\u0435_\u043f\u043e\u043a\u0430",
               боря.снаряжение().ждётБроню()
                  ? "\u041f\u043e\u043a\u0430 \u0442\u0430\u043a"
                  : "\u041f\u043e\u043a\u0430 \u043a\u0443\u043b\u0430\u043a\u0430\u043c\u0438",
               true,
               ""
            )
         );
      }

      if (боря.голод().ждётОтвета()) {
         ответы.add(new WheelShow.Ответ("\u0435\u0434\u0430_\u043d\u0435\u0442", "\u041d\u0435\u0442", true, ""));
      }

      if (боря.запасДерева().ждётТвоегоОтвета()) {
         ответы.add(
            new WheelShow.Ответ(
               "\u0432\u0435\u0440\u0441\u0442\u0430\u043a_\u043f\u043e\u043a\u0430\u0436\u0443",
               "\u0421\u0435\u0439\u0447\u0430\u0441 \u043f\u043e\u043a\u0430\u0436\u0443",
               true,
               ""
            )
         );
         ответы.add(
            new WheelShow.Ответ(
               "\u0432\u0435\u0440\u0441\u0442\u0430\u043a_\u0433\u0434\u0435_\u0445\u043e\u0447\u0435\u0448\u044c",
               "\u0421\u0442\u0430\u0432\u044c \u0433\u0434\u0435 \u0445\u043e\u0447\u0435\u0448\u044c",
               true,
               ""
            )
         );
      }

      if (боря.броски().мусорРядом(игрок, боря)) {
         ответы.add(new WheelShow.Ответ("\u044d\u0442\u043e_\u0442\u0435\u0431\u0435", "\u042d\u0442\u043e \u0442\u0435\u0431\u0435", ждёшь.isEmpty(), ждёшь));
      }

      дрова(боря, ответы, ждёшь);
      return ответы;
   }

   static String ждёшь(BoryaEntity боря) {
      return ждётОтвета(боря)
         ? "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u043e\u0442\u0432\u0435\u0442\u044c \u0411\u043e\u0440\u0435"
         : (
            боря.запасДерева().показЖдёт()
               ? "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u043f\u043e\u043a\u0430\u0436\u0438 \u043c\u0435\u0441\u0442\u043e"
               : ""
         );
   }

   public static boolean ждётОтвета(BoryaEntity боря) {
      Request р = боря.дрова();
      return боря.проводить() == BoryaEntity.Проводить.ПРОСИТ
         || р != null && !р.вопрос.isEmpty() && р.ответ.isEmpty()
         || боря.снаряжение().ждёт()
         || боря.голод().ждётОтвета()
         || боря.шахта().ждётОтвета()
         || боря.запасДерева().ждётТвоегоОтвета();
   }

   private static void дрова(BoryaEntity боря, List<WheelShow.Ответ> ответы, String ждёшь) {
      Request р = боря.дрова();
      if (р != null && р.идёт() && !р.себе) {
         ответы.add(
            new WheelShow.Ответ(
               "\u0434\u0435\u0440\u0435\u0432\u043e",
               "\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430",
               !р.ужеГоворил && ждёшь.isEmpty(),
               р.ужеГоворил
                  ? "\u041e\u0442\u0441\u0442\u0430\u043d\u044c \u043e\u0442 \u0411\u043e\u0440\u0438, \u043e\u043d \u0438 \u0442\u0430\u043a \u0443\u0436\u0435 \u044d\u0442\u043e \u0434\u0435\u043b\u0430\u0435\u0442"
                  : ждёшь,
               "\u041f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u044c\u2026"
            )
         );
         ответы.add(
            р.помощь
               ? new WheelShow.Ответ("\u0434\u0440\u043e\u0432\u0430_\u043d\u0435_\u043d\u0430\u0434\u043e", "\u041d\u0435 \u043d\u0430\u0434\u043e", true, "")
               : new WheelShow.Ответ("\u0434\u0440\u043e\u0432\u0430_\u0445\u0432\u0430\u0442\u0438\u0442", "\u0425\u0432\u0430\u0442\u0438\u0442", true, "")
         );
         if ("\u0442\u043e\u043f\u043e\u0440".equals(р.вопрос)) {
            ответы.add(
               new WheelShow.Ответ(
                  "\u0434\u0440\u043e\u0432\u0430_\u0440\u0443\u043a\u0430\u043c\u0438",
                  "\u0420\u0443\u0431\u0438 \u0440\u0443\u043a\u0430\u043c\u0438",
                  true,
                  ""
               )
            );
         }

         if ("\u0442\u0432\u043e\u0451".equals(р.вопрос)) {
            ответы.add(
               new WheelShow.Ответ(
                  "\u0434\u0440\u043e\u0432\u0430_\u043c\u043e\u0436\u043d\u043e",
                  "\u041c\u043e\u0436\u043d\u043e \u0440\u0443\u0431\u0438\u0442\u044c",
                  true,
                  ""
               )
            );
            ответы.add(
               new WheelShow.Ответ(
                  "\u0434\u0440\u043e\u0432\u0430_\u043d\u0435\u043b\u044c\u0437\u044f", "\u041d\u0435 \u0442\u0440\u043e\u0433\u0430\u0439", true, ""
               )
            );
         }

         вШахту(боря, ответы, проводы(боря), ждёшь);
      } else {
         if (р != null && "\u0441\u0443\u043d\u0434\u0443\u043a".equals(р.вопрос)) {
            ответы.add(new WheelShow.Ответ("\u0434\u0440\u043e\u0432\u0430_\u043e\u0442\u0434\u0430\u0439", "\u041e\u0442\u0434\u0430\u0439", true, ""));
            ответы.add(
               new WheelShow.Ответ(
                  "\u0434\u0440\u043e\u0432\u0430_\u043f\u0443\u0441\u0442\u044c", "\u041f\u0443\u0441\u0442\u044c \u043b\u0435\u0436\u0438\u0442", true, ""
               )
            );
         }

         String отказ = боря.дроваОтказ();
         String проводы = проводы(боря);
         String нельзя = !рано(боря, 0).isEmpty()
            ? рано(боря, 0)
            : (
               !проводы.isEmpty()
                  ? проводы
                  : (
                     боря.шахта().глубоко(боря)
                        ? "\u041c\u044b \u0433\u043b\u0443\u0431\u043e\u043a\u043e \u0432 \u0448\u0430\u0445\u0442\u0435"
                        : (
                           боря.шахта().заперта()
                              ? "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0432\u044b\u0439\u0434\u0438\u0442\u0435 \u0438\u0437 \u0448\u0430\u0445\u0442\u044b"
                              : (
                                 боря.замуровал() != null
                                    ? "\u0411\u043e\u0440\u044f \u0437\u0430\u043c\u0443\u0440\u043e\u0432\u0430\u043d"
                                    : (
                                       боря.вОбмороке()
                                          ? "\u0411\u043e\u0440\u044f \u0432 \u043e\u0431\u043c\u043e\u0440\u043e\u043a\u0435"
                                          : (
                                             боря.isSleeping()
                                                ? "\u0411\u043e\u0440\u044f \u0441\u043f\u0438\u0442"
                                                : (
                                                   боря.злится() && боря.злойОтказал()
                                                      ? "\u0411\u043e\u0440\u044f \u0437\u043b\u0438\u0442\u0441\u044f"
                                                      : (
                                                         "\u0434\u043e\u0436\u0434\u044c".equals(отказ)
                                                            ? "\u0418\u0434\u0451\u0442 \u0434\u043e\u0436\u0434\u044c"
                                                            : (
                                                               "\u0443\u0441\u0442\u0430\u043b".equals(отказ)
                                                                  ? "\u0411\u043e\u0440\u044f \u0443\u0441\u0442\u0430\u043b"
                                                                  : ждёшь
                                                            )
                                                      )
                                                )
                                          )
                                    )
                              )
                        )
                  )
            );
         int ступень = Axes.ступеньУ(боря);
         if (нельзя.isEmpty() && ступень >= 4) {
            for (int сколько : ступень >= 5 ? new int[]{16, 32, 64, 128} : new int[]{16, 32, 64}) {
               ответы.add(
                  new WheelShow.Ответ(
                     "\u0434\u0435\u0440\u0435\u0432\u043e:" + сколько,
                     String.valueOf(сколько),
                     true,
                     "",
                     "\u041f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u044c\u2026/\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430"
                  )
               );
            }

            ответы.add(еды(боря, проводы, ждёшь));
            вШахту(боря, ответы, проводы, ждёшь);
         } else {
            ответы.add(
               new WheelShow.Ответ(
                  "\u0434\u0435\u0440\u0435\u0432\u043e",
                  "\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430",
                  нельзя.isEmpty(),
                  нельзя,
                  "\u041f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u044c\u2026"
               )
            );
            ответы.add(еды(боря, проводы, ждёшь));
            вШахту(боря, ответы, проводы, ждёшь);
         }
      }
   }

   private static void вШахту(BoryaEntity боря, List<WheelShow.Ответ> ответы, String проводы, String ждёшь) {
      if (MineProgress.взят("\u0441\u0430\u043c")) {
         String нельзя = !проводы.isEmpty() ? проводы : вШахтуНельзя(боря);
         if (нельзя.isEmpty()) {
            нельзя = боря.свояШахта().ждётДождя()
               ? "\u041f\u043e\u0439\u0434\u0451\u0442 \u043f\u043e\u0441\u043b\u0435 \u0434\u043e\u0436\u0434\u044f"
               : ждёшь;
         }

         ответы.add(
            new WheelShow.Ответ(
               "\u0432_\u0448\u0430\u0445\u0442\u0443",
               "\u0421\u0445\u043e\u0434\u0438 \u0432 \u0448\u0430\u0445\u0442\u0443",
               нельзя.isEmpty(),
               нельзя,
               "\u041f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u044c\u2026"
            )
         );
      }
   }

   public static String вШахтуНельзя(BoryaEntity боря) {
      String проводы = проводы(боря);
      return !проводы.isEmpty()
         ? проводы
         : (
            боря.шахта().заперта()
               ? "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0432\u044b\u0439\u0434\u0438\u0442\u0435 \u0438\u0437 \u0448\u0430\u0445\u0442\u044b"
               : (
                  боря.замуровал() != null
                     ? "\u0411\u043e\u0440\u044f \u0437\u0430\u043c\u0443\u0440\u043e\u0432\u0430\u043d"
                     : (
                        боря.вОбмороке()
                           ? "\u0411\u043e\u0440\u044f \u0432 \u043e\u0431\u043c\u043e\u0440\u043e\u043a\u0435"
                           : (
                              боря.isSleeping()
                                 ? "\u0411\u043e\u0440\u044f \u0441\u043f\u0438\u0442"
                                 : (
                                    боря.злится()
                                       ? "\u0411\u043e\u0440\u044f \u0437\u043b\u0438\u0442\u0441\u044f"
                                       : (
                                          боря.свояШахта().вПоходе()
                                             ? "\u0411\u043e\u0440\u044f \u0438 \u0442\u0430\u043a \u0443\u0436\u0435 \u044d\u0442\u043e \u0434\u0435\u043b\u0430\u0435\u0442"
                                             : (
                                                !боря.естьКирка()
                                                   ? "\u0423 \u0411\u043e\u0440\u0438 \u043d\u0435\u0442 \u043a\u0438\u0440\u043a\u0438"
                                                   : (
                                                      Tiredness.устал(боря)
                                                         ? "\u0411\u043e\u0440\u044f \u0443\u0441\u0442\u0430\u043b"
                                                         : (
                                                            боря.getHealth() <= боря.getMaxHealth() / 2.0F
                                                               ? "\u0411\u043e\u0440\u044f \u0440\u0430\u043d\u0435\u043d"
                                                               : ""
                                                         )
                                                   )
                                             )
                                       )
                                 )
                           )
                     )
               )
         );
   }

   private static boolean вШахтуНачать(ServerPlayer игрок, BoryaEntity боря) {
      ServerLevel мир = игрок.level();
      if (Wood.дождь(мир, боря)) {
         боря.свояШахта().послеДождя(игрок.getUUID(), мир.getGameTime());
         боря.ответить(Lines.САМ_В_ШАХТУ_ПОСЛЕ_ДОЖДЯ, игрок);
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0421\u0445\u043e\u0434\u0438 \u0432 \u0448\u0430\u0445\u0442\u0443\u00bb \u0432 \u0434\u043e\u0436\u0434\u044c: \u043f\u043e\u0434\u043e\u0436\u0434\u0443 \u0438 \u043f\u043e\u0439\u0434\u0443 \u0441\u0430\u043c, \u043a\u043e\u0433\u0434\u0430 \u043a\u043e\u043d\u0447\u0438\u0442\u0441\u044f"
            );
         return true;
      } else {
         вШахтуПойти(боря, игрок.getUUID(), мир.getGameTime());
         боря.ответить(Lines.САМ_В_ШАХТУ_ИДУ, игрок);
         return true;
      }
   }

   public static void вШахтуПойти(BoryaEntity боря, UUID чей, long сейчас) {
      boolean заМной = боря.switched("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439");
      if (заМной) {
         боря.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
      }

      СвояШахта ш = боря.свояШахта();
      if (ш.есть()) {
         double до = Math.hypot(ш.вход().getX() + 0.5 - боря.getX(), ш.вход().getZ() + 0.5 - боря.getZ());
         if (до > 200.0) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 \u043e\u0441\u0442\u0430\u043b\u0430\u0441\u044c \u0434\u0430\u043b\u0435\u043a\u043e ({} \u0431\u043b, \u0432\u0445\u043e\u0434 {}): \u0432\u044b\u043a\u043e\u043f\u0430\u044e \u043d\u043e\u0432\u0443\u044e",
                  (int)до,
                  ш.вход().toShortString()
               );
            ш.забыть();
         }
      }

      int норма = СвояШахта.норма(MineProgress.уровень(), MineProgress.ПОСЛЕДНИЙ);
      ш.начать(чей, сейчас, норма, заМной);
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0421\u0445\u043e\u0434\u0438 \u0432 \u0448\u0430\u0445\u0442\u0443\u00bb: \u043d\u043e\u0440\u043c\u0430 {} \u0431\u043b\u043e\u043a\u043e\u0432 \u0440\u0443\u0434\u044b, \u0441\u0432\u043e\u044f \u0448\u0430\u0445\u0442\u0430 {}",
            норма,
            ш.есть() ? "\u0435\u0441\u0442\u044c" : "\u0435\u0449\u0451 \u043d\u0435 \u0432\u044b\u043a\u043e\u043f\u0430\u043d\u0430"
         );
   }

   private static WheelShow.Ответ еды(BoryaEntity боря, String проводы, String ждёшь) {
      String нельзя = !рано(боря, 1).isEmpty()
         ? рано(боря, 1)
         : (
            !проводы.isEmpty()
               ? проводы
               : (
                  боря.шахта().глубоко(боря)
                     ? "\u041c\u044b \u0433\u043b\u0443\u0431\u043e\u043a\u043e \u0432 \u0448\u0430\u0445\u0442\u0435"
                     : (
                        боря.шахта().заперта()
                           ? "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0432\u044b\u0439\u0434\u0438\u0442\u0435 \u0438\u0437 \u0448\u0430\u0445\u0442\u044b"
                           : (
                              боря.замуровал() != null
                                 ? "\u0411\u043e\u0440\u044f \u0437\u0430\u043c\u0443\u0440\u043e\u0432\u0430\u043d"
                                 : (
                                    боря.вОбмороке()
                                       ? "\u0411\u043e\u0440\u044f \u0432 \u043e\u0431\u043c\u043e\u0440\u043e\u043a\u0435"
                                       : (
                                          боря.isSleeping()
                                             ? "\u0411\u043e\u0440\u044f \u0441\u043f\u0438\u0442"
                                             : (
                                                боря.злится() && боря.злойОтказал()
                                                   ? "\u0411\u043e\u0440\u044f \u0437\u043b\u0438\u0442\u0441\u044f"
                                                   : (
                                                      "\u0434\u043e\u0436\u0434\u044c".equals(боря.едаОтказ())
                                                         ? "\u0418\u0434\u0451\u0442 \u0434\u043e\u0436\u0434\u044c"
                                                         : (
                                                            "\u0443\u0441\u0442\u0430\u043b".equals(боря.едаОтказ())
                                                               ? "\u0411\u043e\u0440\u044f \u0443\u0441\u0442\u0430\u043b"
                                                               : (
                                                                  боря.найдиЕды() != null
                                                                     ? "\u0411\u043e\u0440\u044f \u0438 \u0442\u0430\u043a \u0443\u0436\u0435 \u044d\u0442\u043e \u0434\u0435\u043b\u0430\u0435\u0442"
                                                                     : ждёшь
                                                               )
                                                         )
                                                   )
                                             )
                                       )
                                 )
                           )
                     )
               )
         );
      return new WheelShow.Ответ(
         "\u0435\u0434\u044b",
         "\u041d\u0430\u0439\u0434\u0438 \u0435\u0434\u044b",
         нельзя.isEmpty(),
         нельзя,
         "\u041f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u044c\u2026"
      );
   }

   private static String проводы(BoryaEntity боря) {
      return боря.проводить() != BoryaEntity.Проводить.ПРОСИТ && !боря.шахта().ждётОтвета()
         ? (
            боря.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ
               ? "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u043f\u0440\u043e\u0432\u043e\u0434\u0438 \u0411\u043e\u0440\u044e"
               : ""
         )
         : "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u043e\u0442\u0432\u0435\u0442\u044c \u0411\u043e\u0440\u0435";
   }

   static String рано(BoryaEntity боря, int какая) {
      return (!НА_СТЕНДЕ || первыеМинутыНаСтенде) && боря.level() instanceof ServerLevel мир && мир.getGameTime() < 3600L ? подпись(мир.getSeed(), какая) : "";
   }

   public static String подпись(long зерно, int какая) {
      return ПРОСЬБЫ_РАНО[Math.floorMod(Long.hashCode(зерно) + какая, ПРОСЬБЫ_РАНО.length)];
   }

   private static boolean дроваНачать(ServerPlayer игрок, BoryaEntity боря, int выбрано) {
      if (боря.замуровал() != null) {
         return true;
      } else {
         Request р = боря.дрова();
         if (р != null && р.идёт() && !р.себе) {
            р.ужеГоворил = true;
            боря.ответить(р.помощь ? Lines.ДРОВА_УЖЕ_ПОМОГАЮ : Lines.ДРОВА_УЖЕ, игрок);
            return true;
         } else if (Foe.рядомОпасно(боря)) {
            боря.ответить(Lines.БОЙ_ОПАСНО, игрок, Foe.тонОтказа(боря));
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430\u00bb, \u0430 \u0440\u044f\u0434\u043e\u043c \u0437\u043b\u043e\u0439: \u0441\u0435\u0439\u0447\u0430\u0441 \u043e\u043f\u0430\u0441\u043d\u043e"
               );
            return true;
         } else if (боря.злится()) {
            боря.злойОтказал(боря.обиделсяДо());
            боря.ворчать(
               боря.злитсяЗаСтену()
                  ? Lines.ЗАМУРОВАН_ДРОВА_ЗЛЮСЬ
                  : (
                     боря.злитсяЗаДобычу()
                        ? Lines.ДОБЫЧА_ДРОВА_ЗЛЮСЬ
                        : (боря.злитсяЗаПечку() ? Lines.ПЕЧКА_ДРОВА_ЗЛЮСЬ : (боря.злитсяЗаВоду() ? Lines.ВОДА_ДРОВА_ЗЛЮСЬ : Lines.ДРОВА_ЗЛЮСЬ))
                  ),
               Set.of(),
               игрок
            );
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430\u00bb, \u0430 \u043e\u043d \u0437\u043b\u0438\u0442\u0441\u044f: \u043d\u0435 \u043f\u043e\u0439\u0434\u0443"
               );
            return true;
         } else if (Tiredness.устал(боря)) {
            боря.ответить(Lines.ДРОВА_БЕЗ_СИЛ, игрок);
            боря.дроваОтказ("\u0443\u0441\u0442\u0430\u043b");
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430\u00bb, \u0430 \u0441\u0438\u043b \u043d\u0435\u0442: \u043f\u043e\u043a\u0430 \u043d\u0435 \u043e\u0442\u0434\u043e\u0445\u043d\u0451\u0442, \u043a\u043d\u043e\u043f\u043a\u0430 \u0441\u0435\u0440\u0430\u044f"
               );
            return true;
         } else {
            ServerLevel мир = игрок.level();
            if (Wood.дождь(мир, боря)) {
               боря.ответить(Lines.ДРОВА_ДОЖДЬ, игрок);
               боря.дроваОтказ("\u0434\u043e\u0436\u0434\u044c");
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430\u00bb, \u0430 \u043d\u0430 \u0443\u043b\u0438\u0446\u0435 \u0434\u043e\u0436\u0434\u044c: \u0434\u043e \u043a\u043e\u043d\u0446\u0430 \u0434\u043e\u0436\u0434\u044f \u043a\u043d\u043e\u043f\u043a\u0430 \u0441\u0435\u0440\u0430\u044f"
                  );
               return true;
            } else {
               boolean старыеВСундуке = р != null && р.шаг == Request.Шаг.ДОЛОЖИТЬ && р.вСундуке > 0;
               Request новая;
               if (р != null && р.себе) {
                  новая = р;
                  Wood.себеВТвою(боря, р, игрок, выбрано);
               } else {
                  новая = new Request(игрок.getUUID(), игрок.blockPosition());
                  новая.выбрано = выбрано;
               }

               новая.заМной = боря.switched("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439");
               if (новая.заМной) {
                  боря.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
               }

               боря.дрова(новая);
               if (старыеВСундуке) {
                  боря.ответить(Lines.ДРОВА_ЕЩЁ_А_В_СУНДУКЕ, игрок);
               } else if (!Wood.будетПроситьТопор(боря) && (мир.isBrightOutside() || !боря.ответить(Lines.ДРОВА_НОЧЬЮ, игрок))) {
                  боря.ответить(Lines.ДРОВА_ИДУ, игрок);
               }

               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430\u00bb{}",
                     выбрано > 0 ? " (" + выбрано + ")" : ""
                  );
               return true;
            }
         }
      }
   }

   private static boolean едыНачать(ServerPlayer игрок, BoryaEntity боря) {
      if (боря.замуровал() != null) {
         return true;
      } else if (боря.злится()) {
         боря.злойОтказал(боря.обиделсяДо());
         боря.ворчать(
            боря.злитсяЗаСтену()
               ? Lines.НАЙДИ_ЗЛЮСЬ_СТЕНА
               : (
                  боря.злитсяЗаДобычу()
                     ? Lines.НАЙДИ_ЗЛЮСЬ_ДОБЫЧА
                     : (боря.злитсяЗаПечку() ? Lines.НАЙДИ_ЗЛЮСЬ_ПЕЧКА : (боря.злитсяЗаВоду() ? Lines.НАЙДИ_ЗЛЮСЬ_ВОДА : Lines.НАЙДИ_ЗЛЮСЬ_УДАРЫ))
               ),
            Set.of(),
            игрок
         );
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u041d\u0430\u0439\u0434\u0438 \u0435\u0434\u044b\u00bb, \u0430 \u043e\u043d \u0437\u043b\u0438\u0442\u0441\u044f: \u043d\u0435 \u043f\u043e\u0439\u0434\u0443"
            );
         return true;
      } else {
         ServerLevel мир = игрок.level();
         if (Wood.дождь(мир, боря)) {
            боря.ответить(Lines.НАЙДИ_ДОЖДЬ, игрок, Set.of("\u043e\u0445\u043e\u0442\u0430"));
            боря.едаОтказ("\u0434\u043e\u0436\u0434\u044c");
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u041d\u0430\u0439\u0434\u0438 \u0435\u0434\u044b\u00bb, \u0430 \u043d\u0430 \u0443\u043b\u0438\u0446\u0435 \u0434\u043e\u0436\u0434\u044c: \u043d\u0435 \u043f\u043e\u0439\u0434\u0443, \u0434\u043e \u043a\u043e\u043d\u0446\u0430 \u0434\u043e\u0436\u0434\u044f \u043a\u043d\u043e\u043f\u043a\u0430 \u0441\u0435\u0440\u0430\u044f"
               );
            return true;
         } else if (Tiredness.устал(боря)) {
            боря.ответить(Lines.НАЙДИ_УСТАЛ, игрок, Set.of("\u043e\u0445\u043e\u0442\u0430"));
            боря.едаОтказ("\u0443\u0441\u0442\u0430\u043b");
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u041d\u0430\u0439\u0434\u0438 \u0435\u0434\u044b\u00bb, \u0430 \u0441\u0438\u043b \u043d\u0435\u0442: \u043f\u043e\u043a\u0430 \u043d\u0435 \u043e\u0442\u0434\u043e\u0445\u043d\u0451\u0442, \u043a\u043d\u043e\u043f\u043a\u0430 \u0441\u0435\u0440\u0430\u044f"
               );
            return true;
         } else {
            boolean заМной = боря.switched("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439");
            if (заМной) {
               боря.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
            }

            боря.найдиЕды(игрок.getUUID(), мир.getGameTime(), заМной);
            боря.ответить(Lines.НАЙДИ_ИДУ, игрок, Set.of("\u043e\u0445\u043e\u0442\u0430"));
            McFriend.LOGGER
               .info("\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u041d\u0430\u0439\u0434\u0438 \u0435\u0434\u044b\u00bb");
            return true;
         }
      }
   }

   public static void открыть(ServerPlayer игрок, WheelAsk просьба) {
      BoryaEntity боря = ближний(игрок);
      if (боря == null) {
         игрок.sendOverlayMessage(Component.literal("\u0411\u043e\u0440\u0438 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442"));
      } else {
         BlockPos кровать = кровать(игрок, просьба.смотрю());
         ServerPlayNetworking.send(
            игрок, new WheelShow(боря.getName().getString(), ответы(игрок, боря, кровать), кровать == null ? Long.MIN_VALUE : кровать.asLong())
         );
      }
   }

   public static boolean выбрал(ServerPlayer игрок, WheelPick выбор) {
      BoryaEntity боря = ближний(игрок);
      if (боря == null) {
         return false;
      } else {
         BlockPos кровать = выбор.кровать() == Long.MIN_VALUE ? null : кровать(игрок, выбор.кровать());
         WheelShow.Ответ ответ = ответы(игрок, боря, кровать).stream().filter(о -> о.id().equals(выбор.id())).findFirst().orElse(null);
         if (ответ != null && ответ.можно()) {
            String var5 = ответ.id();
            switch (var5) {
               case "\u0438\u0434\u0438":
                  if (боря.шахта().нельзяЗаТобой() && !OpenSkills.шахта()) {
                     боря.said().забыть(Lines.ШАХТА_НЕ_ПОЛЕЗУ);
                     боря.ворчать(Lines.ШАХТА_НЕ_ПОЛЕЗУ, Set.of(), игрок);
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb, \u0430 \u0442\u044b \u0432 \u0448\u0430\u0445\u0442\u0435 \u0438 \u043d\u0430\u0432\u044b\u043a\u0430 \u0448\u0430\u0445\u0442\u044b \u043d\u0435\u0442: \u043d\u0435 \u043f\u043e\u043b\u0435\u0437\u0443"
                        );
                     return true;
                  }

                  if (боря.злится()) {
                     боря.злойОтказал(боря.обиделсяДо());
                     Identifier злюсь = боря.злитсяЗаСтену()
                        ? Lines.ЗАМУРОВАН_ЗЛЮСЬ
                        : (
                           боря.злитсяЗаДобычу()
                              ? Lines.ДОБЫЧА_ЗЛЮСЬ
                              : (боря.злитсяЗаПечку() ? Lines.ПЕЧКА_ЗЛЮСЬ : (боря.злитсяЗаВоду() ? Lines.ВОДА_ЗЛЮСЬ : Lines.ЗЛЮСЬ))
                        );
                     боря.said().забыть(злюсь);
                     боря.ворчать(злюсь, Set.of(), игрок);
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb, \u0430 \u043e\u043d \u0437\u043b\u0438\u0442\u0441\u044f: \u043d\u0435 \u043f\u043e\u0439\u0434\u0443"
                        );
                     return true;
                  }

                  if (Tiredness.отдыхает(боря) && Sleep.естьГдеЛечь(боря)) {
                     боря.усталость().отказалЗаМной(true);
                     боря.said().забыть(Lines.НЕ_ПОЙДУ);
                     Remark.сказать(боря, Lines.НЕ_ПОЙДУ, null);
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb, \u0430 \u0441\u0438\u043b \u043d\u0435\u0442: \u043d\u0435 \u043f\u043e\u0439\u0434\u0443, \u043f\u043e\u043a\u0430 \u043d\u0435 \u043e\u0442\u0434\u043e\u0445\u043d\u0443"
                        );
                     return true;
                  }

                  if (боря.свояШахта().вПоходе()) {
                     СвояШахта.Поход поход = боря.свояШахта().поход();
                     поход.заМной = true;
                     if (поход.бросил.isEmpty()) {
                        поход.бросил = "\u0437\u0430 \u043c\u043d\u043e\u0439";
                     }

                     боря.ответить(Lines.ИДУ_ЗА_ТОБОЙ, игрок);
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043f\u043e\u0441\u0440\u0435\u0434\u0438 \u043f\u043e\u0445\u043e\u0434\u0430 \u0432 \u0448\u0430\u0445\u0442\u0443: \u043f\u043e\u0434\u043d\u0438\u043c\u0443\u0441\u044c, \u043e\u0442\u0434\u0430\u043c, \u0447\u0442\u043e \u043d\u0430\u043a\u043e\u043f\u0430\u043b, \u0438 \u043f\u043e\u0439\u0434\u0443 ({} \u0438\u0437 {})",
                           поход.всего(),
                           поход.норма
                        );
                     return true;
                  }

                  Request р = боря.дрова();
                  if (р != null && р.себе) {
                     Wood.себеБросить(боря);
                  } else if (р != null && (р.идёт() || р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ)) {
                     р.заМной = true;
                     р.неРаньше = -1L;
                     if (р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ) {
                        р.шаг = Request.Шаг.ОТДАТЬ;
                     }

                     if (р.бросил.isEmpty() || "\u0442\u043e\u043f\u043e\u0440".equals(р.бросил)) {
                        р.бросил = "\u0437\u0430 \u043c\u043d\u043e\u0439";
                     }

                     боря.шахта().позвал(боря);
                     боря.ответить(Lines.ИДУ_ЗА_ТОБОЙ, игрок);
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043f\u043e\u0441\u0440\u0435\u0434\u0438 \u0434\u0440\u043e\u0432: \u043e\u0442\u0434\u0430\u043c, \u0447\u0442\u043e \u0443\u0441\u043f\u0435\u043b, \u0438 \u043f\u043e\u0439\u0434\u0443 ({}/{})",
                           р.нарублено,
                           р.сколько
                        );
                     return true;
                  }

                  if (боря.найдиЕды() != null) {
                     боря.найдиЕдыПозвать();
                     боря.шахта().позвал(боря);
                     боря.ответить(Lines.ИДУ_ЗА_ТОБОЙ, игрок);
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043f\u043e\u0441\u0440\u0435\u0434\u0438 \u00ab\u041d\u0430\u0439\u0434\u0438 \u0435\u0434\u044b\u00bb: \u043e\u0442\u0434\u0430\u043c, \u0447\u0442\u043e \u0434\u043e\u0431\u044b\u043b, \u0438 \u043f\u043e\u0439\u0434\u0443"
                        );
                     return true;
                  }

                  боря.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", true);
                  боря.шахта().позвал(боря);
                  Remark.сказать(боря, боря.кровать().несёт() ? Lines.НЕСУ_А_ТЫ_ЗОВЁШЬ : Lines.ИДУ_ЗА_ТОБОЙ, null);
                  break;
               case "\u0434\u043e\u043c\u043e\u0439":
                  боря.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
                  боря.запасБлоков().отпустил();
                  боря.домой();
                  if (боря.злится()) {
                     боря.said().забыть(Lines.ДОМОЙ_ЗЛОЙ);
                     боря.ворчать(Lines.ДОМОЙ_ЗЛОЙ, Set.of(), игрок);
                  } else if (Tiredness.отдыхает(боря)) {
                     боря.ответить(Lines.ДОМОЙ_БЕЗ_СИЛ, игрок);
                  } else {
                     боря.ответить(Lines.ДОМОЙ_ИДУ, игрок);
                  }

                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb"
                     );
                  break;
               case "\u043d\u0435_\u0445\u043e\u0434\u0438":
                  боря.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
                  боря.запасБлоков().отпустил();
                  break;
               case "\u043a\u0440\u043e\u0432\u0430\u0442\u044c":
                  boolean новая = !кровать.equals(боря.кровать().где());
                  боря.кровать().назначить(боря, кровать);
                  if (новая) {
                     Remark.сказать(боря, Lines.НОВАЯ_КРОВАТЬ, null, Set.of("\u043a\u043e\u043b\u0435\u0441\u043e\u043c"));
                  }
                  break;
               case "\u0440\u0430\u0437\u0431\u0443\u0434\u0438\u0442\u044c":
                  Sleep.разбудить(боря, игрок);
                  break;
               case "\u043f\u0440\u043e\u0432\u043e\u0436\u0443":
               case "\u043d\u0435_\u043f\u0440\u043e\u0432\u043e\u0436\u0443":
                  боря.ответПроводить(ответ.id());
                  break;
               case "\u0448\u0430\u0445\u0442\u0430_\u043f\u043e\u0448\u043b\u0438":
                  боря.шахта().ответ(боря, true);
                  break;
               case "\u0448\u0430\u0445\u0442\u0430_\u043d\u0435\u0442":
                  боря.шахта().ответ(боря, false);
                  break;
               case "\u043e\u0442\u0434\u0430\u0439_\u0440\u0443\u0434\u0443":
                  РудуТебе.нажал(боря, игрок);
                  break;
               case "\u0432_\u0448\u0430\u0445\u0442\u0443":
                  return вШахтуНачать(игрок, боря);
               case "\u0434\u0435\u0440\u0435\u0432\u043e":
                  return дроваНачать(игрок, боря, 0);
               case "\u0435\u0434\u044b":
                  return едыНачать(игрок, боря);
               case "\u0434\u0440\u043e\u0432\u0430_\u0445\u0432\u0430\u0442\u0438\u0442":
                  боря.дрова().бросил = "\u0445\u0432\u0430\u0442\u0438\u0442";
                  break;
               case "\u0434\u0440\u043e\u0432\u0430_\u043d\u0435_\u043d\u0430\u0434\u043e":
                  боря.дрова().бросил = "\u043d\u0435 \u043d\u0430\u0434\u043e";
                  боря.помощьНеНадо(Chops.серия(игрок.getUUID()));
                  break;
               case "\u0441\u043d\u0430\u0440\u044f\u0436\u0435\u043d\u0438\u0435_\u043f\u043e\u043a\u0430":
                  боря.снаряжение().покаТак(боря, игрок);
                  break;
               case "\u0435\u0434\u0430_\u043d\u0435\u0442":
                  боря.голод().ответНет(игрок);
                  break;
               case "\u0432\u0435\u0440\u0441\u0442\u0430\u043a_\u043f\u043e\u043a\u0430\u0436\u0443":
                  боря.запасДерева().ответил("\u043f\u043e\u043a\u0430\u0436\u0443");
                  break;
               case "\u0432\u0435\u0440\u0441\u0442\u0430\u043a_\u0433\u0434\u0435_\u0445\u043e\u0447\u0435\u0448\u044c":
                  боря.запасДерева().ответил("\u0433\u0434\u0435 \u0445\u043e\u0447\u0435\u0448\u044c");
                  break;
               case "\u044d\u0442\u043e_\u0442\u0435\u0431\u0435":
                  боря.броски().этоТебе(игрок, боря);
                  break;
               case "\u0434\u0440\u043e\u0432\u0430_\u0440\u0443\u043a\u0430\u043c\u0438":
                  боря.дрова().ответ = "\u0440\u0443\u043a\u0430\u043c\u0438";
                  break;
               case "\u0434\u0440\u043e\u0432\u0430_\u043c\u043e\u0436\u043d\u043e":
                  боря.дрова().ответ = "\u043c\u043e\u0436\u043d\u043e";
                  break;
               case "\u0434\u0440\u043e\u0432\u0430_\u043d\u0435\u043b\u044c\u0437\u044f":
                  боря.дрова().ответ = "\u043d\u0435\u043b\u044c\u0437\u044f";
                  break;
               case "\u0434\u0440\u043e\u0432\u0430_\u043e\u0442\u0434\u0430\u0439":
                  боря.дрова().ответ = "\u043e\u0442\u0434\u0430\u0439";
                  break;
               case "\u0434\u0440\u043e\u0432\u0430_\u043f\u0443\u0441\u0442\u044c":
                  боря.дрова().ответ = "\u043f\u0443\u0441\u0442\u044c";
                  break;
               default:
                  if (ответ.id().startsWith("\u0434\u0435\u0440\u0435\u0432\u043e:")) {
                     return дроваНачать(игрок, боря, Integer.parseInt(ответ.id().substring("\u0434\u0435\u0440\u0435\u0432\u043e".length() + 1)));
                  }

                  return false;
            }

            McFriend.LOGGER.info("\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab{}\u00bb", ответ.текст());
            return true;
         } else {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u043a\u043e\u043b\u0435\u0441\u043e \u2014 \u00ab{}\u00bb \u0443\u0436\u0435 \u043d\u0435\u043b\u044c\u0437\u044f",
                  выбор.id()
               );
            return false;
         }
      }
   }
}
