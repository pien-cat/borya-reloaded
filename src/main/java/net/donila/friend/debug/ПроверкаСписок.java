package net.donila.friend.debug;

import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.task.Foe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class ПроверкаСписок {
   public static final String ДОМ_ПО_ДОРОГЕ = "\u041f\u0440\u043e\u0432\u043e\u0434\u044b: \u0434\u043e\u043c \u043f\u043e\u044f\u0432\u0438\u043b\u0441\u044f \u043f\u043e \u0434\u043e\u0440\u043e\u0433\u0435";
   public static final String ДОМ_СЛОМАЛИ = "\u041f\u0440\u043e\u0432\u043e\u0434\u044b: \u0434\u043e\u043c \u0441\u043b\u043e\u043c\u0430\u043b\u0438 \u043f\u043e \u0434\u043e\u0440\u043e\u0433\u0435";
   public static final String ТЫ_ЛЁГ = "\u041f\u0440\u043e\u0432\u043e\u0434\u044b: \u0434\u043e\u043c\u0430 \u043d\u0435\u0442, \u0442\u044b \u043b\u0451\u0433";
   public static final String КРОВАТЬ_ДАЛЕКО = "\u041f\u0440\u043e\u0432\u043e\u0434\u044b: \u0441\u0432\u043e\u044f \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u0434\u0430\u043b\u0435\u043a\u043e";
   public static final String НОРА_ДОМ_БЛИЗКО = "\u041d\u043e\u0440\u0430: \u0434\u043e\u043c \u0431\u043b\u0438\u0437\u043a\u043e, \u0431\u0435\u0436\u0438\u0442 \u0441\u0430\u043c";
   public static final String ПРОВОДЫ_ЗЛОЙ = "\u041f\u0440\u043e\u0432\u043e\u0434\u044b: \u0437\u043b\u043e\u0439 \u0440\u044f\u0434\u043e\u043c";
   public static final String ЖИВЕЕ_СТОИТ = "\u0416\u0438\u0432\u0435\u0435: \u0441\u0442\u043e\u0438\u0442 \u0438 \u043e\u0441\u043c\u0430\u0442\u0440\u0438\u0432\u0430\u0435\u0442\u0441\u044f";
   public static final String ЖИВЕЕ_СТЕНА = "\u0416\u0438\u0432\u0435\u0435: \u043b\u0438\u0446\u043e\u043c \u043a \u0441\u0442\u0435\u043d\u0435";
   private static final String СВОЙ_ЗЛОЙ = "mcfriend_\u0441\u0446\u0435\u043d\u0430_\u0437\u043b\u043e\u0439";
   private static final int X = 4700;
   private static final int Z = -3600;
   private static final int ДОМ1_X = 4696;
   private static final int ДОМ1_Z = -3609;
   private static final int ДОМ2_X = 4672;
   private static final int ДОМ2_Z = -3604;
   private static final double ДОМ_САМ_ИГРЫ = Foe.домСам;
   private static final double ДОМ_САМ_ПРОВОДЫ_ИГРЫ = Foe.домСамПроводы;
   private static final String НОРА = "\u041e\u043d \u0432 \u043d\u043e\u0440\u0435, \u0432 \u043a\u0430\u043c\u0435\u043d\u043d\u043e\u0439 \u0433\u043b\u044b\u0431\u0435 \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439. \u041f\u043e\u0434\u043e\u0439\u0434\u0438 \u043a \u0433\u043b\u044b\u0431\u0435: \u0432\u044b\u043b\u0435\u0437\u0435\u0442 \u0438 ";
   public static final List<Проверка.Пункт> ПУНКТЫ = List.of(
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u043e\u0434\u044b: \u0434\u043e\u043c \u043f\u043e\u044f\u0432\u0438\u043b\u0441\u044f \u043f\u043e \u0434\u043e\u0440\u043e\u0433\u0435",
         "\u041d\u043e\u0447\u044c, \u0434\u043e\u043c\u0430 \u0443 \u0411\u043e\u0440\u0438 \u043d\u0435\u0442. \u041e\u043d \u0432 \u043d\u043e\u0440\u0435, \u0432 \u043a\u0430\u043c\u0435\u043d\u043d\u043e\u0439 \u0433\u043b\u044b\u0431\u0435 \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439. \u041f\u043e\u0434\u043e\u0439\u0434\u0438 \u043a \u0433\u043b\u044b\u0431\u0435: \u0432\u044b\u043b\u0435\u0437\u0435\u0442 \u0438 \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u0441\u044f \u0441 \u0442\u043e\u0431\u043e\u0439. \u041f\u043e\u043a\u0430 \u043e\u043d \u0436\u0434\u0451\u0442 \u043e\u0442\u0432\u0435\u0442\u0430, \u043e\u0442\u043a\u0440\u043e\u0439 \u043a\u043e\u043b\u0435\u0441\u043e R \u0438 \u043f\u043e\u0441\u043c\u043e\u0442\u0440\u0438 \u043d\u0430 \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u0438 \u043f\u0440\u043e\u0441\u044c\u0431\u044b. \u041f\u043e\u0442\u043e\u043c \u0432\u044b\u0431\u0435\u0440\u0438 \u00ab\u041f\u043e\u0448\u043b\u0438\u00bb, \u0435\u0449\u0451 \u0440\u0430\u0437 \u043e\u0442\u043a\u0440\u043e\u0439 \u043a\u043e\u043b\u0435\u0441\u043e \u0438 \u0441\u0442\u043e\u0439 \u043d\u0430 \u043c\u0435\u0441\u0442\u0435, \u043a\u0440\u0443\u0442\u0438 \u0433\u043e\u043b\u043e\u0432\u043e\u0439. \u0427\u0435\u0440\u0435\u0437 10 \u0441\u0435\u043a\u0443\u043d\u0434 \u0441\u043f\u0440\u0430\u0432\u0430 \u043f\u043e\u044f\u0432\u0438\u0442\u0441\u044f \u0434\u043e\u043c\u0438\u043a \u0441 \u043a\u0440\u043e\u0432\u0430\u0442\u044c\u044e \u0411\u043e\u0440\u0438.",
         "\u041f\u043e\u043a\u0430 \u043e\u043d \u043f\u0440\u043e\u0441\u0438\u0442, \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u0438 \u043f\u0440\u043e\u0441\u044c\u0431\u044b \u0441\u0435\u0440\u044b\u0435: \u00ab\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u043e\u0442\u0432\u0435\u0442\u044c \u0411\u043e\u0440\u0435\u00bb. \u041a\u043e\u0433\u0434\u0430 \u043f\u043e\u0448\u043b\u0438, \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u0441\u0435\u0440\u0430\u044f: \u00ab\u0411\u043e\u0440\u044f \u0438 \u0442\u0430\u043a \u0440\u044f\u0434\u043e\u043c\u00bb, \u043f\u0440\u043e\u0441\u044c\u0431\u044b \u0441\u0435\u0440\u044b\u0435: \u00ab\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u043f\u0440\u043e\u0432\u043e\u0434\u0438 \u0411\u043e\u0440\u044e\u00bb. \u0422\u044b \u0441\u0442\u043e\u0438\u0448\u044c \u0438 \u043a\u0440\u0443\u0442\u0438\u0448\u044c \u0433\u043e\u043b\u043e\u0432\u043e\u0439, \u0430 \u043e\u043d \u0441\u0442\u043e\u0438\u0442 \u0440\u044f\u0434\u043e\u043c \u0438 \u043d\u0435 \u0445\u043e\u0434\u0438\u0442 \u0432\u043e\u043a\u0440\u0443\u0433 \u0442\u0435\u0431\u044f. \u0414\u043e\u043c\u043e\u043c \u0434\u043e\u043c\u0438\u043a \u0411\u043e\u0440\u044f \u043f\u0440\u0438\u0437\u043d\u0430\u0451\u0442 \u0441\u0430\u043c, \u043d\u0430 \u044d\u0442\u043e \u0443\u0445\u043e\u0434\u0438\u0442 10\u201320 \u0441\u0435\u043a\u0443\u043d\u0434. \u0414\u043e \u0434\u043e\u043c\u0438\u043a\u0430 \u043c\u0435\u043d\u044c\u0448\u0435 30 \u0431\u043b\u043e\u043a\u043e\u0432, \u043f\u043e\u044d\u0442\u043e\u043c\u0443 \u0411\u043e\u0440\u044f \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0444\u0440\u0430\u0437\u0443 \u00ab\u0434\u0430\u043b\u044c\u0448\u0435 \u044f \u0441\u0430\u043c\u00bb, \u043d\u0430\u043f\u0440\u0438\u043c\u0435\u0440 \u00ab\u0421\u043f\u0430\u0441\u0438\u0431\u043e, \u0447\u0442\u043e \u043f\u0440\u043e\u0432\u043e\u0434\u0438\u043b! \u0414\u0430\u043b\u044c\u0448\u0435 \u044f \u0441\u0430\u043c.\u00bb, \u0431\u0435\u0436\u0438\u0442 \u0432 \u0434\u043e\u043c\u0438\u043a \u0438 \u043b\u043e\u0436\u0438\u0442\u0441\u044f. \u0417\u0430\u0432\u0451\u043b \u0435\u0433\u043e \u0432 \u0434\u043e\u043c\u0438\u043a \u0440\u0430\u043d\u044c\u0448\u0435: \u00ab\u0441\u043f\u0430\u0441\u0438\u0431\u043e, \u0447\u0442\u043e \u043f\u0440\u043e\u0432\u043e\u0434\u0438\u043b\u00bb.",
         ПроверкаСписок::домПоДороге
      ),
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u043e\u0434\u044b: \u0434\u043e\u043c \u0441\u043b\u043e\u043c\u0430\u043b\u0438 \u043f\u043e \u0434\u043e\u0440\u043e\u0433\u0435",
         "\u041d\u043e\u0447\u044c, \u0443 \u0411\u043e\u0440\u0438 \u0435\u0441\u0442\u044c \u0434\u043e\u043c: \u0434\u043e\u043c\u0438\u043a \u0432\u043f\u0435\u0440\u0435\u0434\u0438, \u0437\u0430 \u0433\u043b\u044b\u0431\u043e\u0439. \u041e\u043d \u0432 \u043d\u043e\u0440\u0435, \u0432 \u043a\u0430\u043c\u0435\u043d\u043d\u043e\u0439 \u0433\u043b\u044b\u0431\u0435 \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439. \u041f\u043e\u0434\u043e\u0439\u0434\u0438 \u043a \u0433\u043b\u044b\u0431\u0435: \u0432\u044b\u043b\u0435\u0437\u0435\u0442 \u0438 \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u0442 \u043f\u0440\u043e\u0432\u043e\u0434\u0438\u0442\u044c. \u0412 \u0438\u0433\u0440\u0435 \u043e\u043d \u043f\u0440\u043e\u0441\u0438\u0442 \u0442\u0430\u043a, \u0442\u043e\u043b\u044c\u043a\u043e \u0435\u0441\u043b\u0438 \u0434\u043e\u043c \u0434\u0430\u043b\u044c\u0448\u0435 100 \u0431\u043b\u043e\u043a\u043e\u0432, \u0430 \u0431\u043b\u0438\u0436\u0435 \u0431\u0435\u0436\u0438\u0442 \u0441\u0430\u043c; \u0442\u0443\u0442 \u0434\u043b\u044f \u043f\u0440\u043e\u0432\u0435\u0440\u043a\u0438 \u0434\u043e\u043c \u0431\u043b\u0438\u0437\u043a\u043e. \u041d\u0430\u0436\u043c\u0438 R, \u00ab\u041f\u0440\u043e\u0432\u043e\u0436\u0443\u00bb \u0438 \u0438\u0434\u0438 \u043a \u0434\u043e\u043c\u0438\u043a\u0443. \u041f\u043e \u0434\u043e\u0440\u043e\u0433\u0435 \u0434\u043e\u043c\u0438\u043a \u0438\u0441\u0447\u0435\u0437\u043d\u0435\u0442, \u0431\u0443\u0434\u0442\u043e \u0435\u0433\u043e \u0441\u043b\u043e\u043c\u0430\u043b\u0438. \u0414\u043e\u0439\u0434\u0438 \u0434\u043e \u043c\u0435\u0441\u0442\u0430, \u0433\u0434\u0435 \u043e\u043d \u0441\u0442\u043e\u044f\u043b, \u0438 \u043f\u043e\u0441\u0442\u043e\u0439 \u0442\u0430\u043c.",
         "\u0411\u043e\u0440\u044f \u0438\u0434\u0451\u0442 \u0441 \u0442\u043e\u0431\u043e\u0439 \u0434\u0430\u043b\u044c\u0448\u0435. \u0423 \u0440\u0430\u0437\u0432\u0430\u043b\u0438\u043d \u043d\u0435 \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u00ab\u0441\u043f\u0430\u0441\u0438\u0431\u043e, \u0447\u0442\u043e \u043f\u0440\u043e\u0432\u043e\u0434\u0438\u043b\u00bb \u0438 \u043d\u0435 \u0443\u0445\u043e\u0434\u0438\u0442: \u0434\u043e\u043c\u0430 \u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0435\u0442, \u0438 \u043e\u043d \u0434\u0435\u0440\u0436\u0438\u0442\u0441\u044f \u0440\u044f\u0434\u043e\u043c \u0441 \u0442\u043e\u0431\u043e\u0439 \u0434\u043e \u0443\u0442\u0440\u0430. \u041f\u0440\u043e\u0432\u043e\u0434\u044b \u043a\u043e\u043d\u0447\u0430\u0442\u0441\u044f, \u0435\u0441\u043b\u0438 \u043b\u044f\u0436\u0435\u0448\u044c \u0438\u043b\u0438 \u0443\u0439\u0434\u0451\u0448\u044c \u0434\u0430\u043b\u044c\u0448\u0435 24 \u0431\u043b\u043e\u043a\u043e\u0432.",
         ПроверкаСписок::домСломали
      ),
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u043e\u0434\u044b: \u0434\u043e\u043c\u0430 \u043d\u0435\u0442, \u0442\u044b \u043b\u0451\u0433",
         "\u041d\u043e\u0447\u044c, \u0434\u043e\u043c\u0430 \u0443 \u0411\u043e\u0440\u0438 \u043d\u0435\u0442. \u041e\u043d \u0432 \u043d\u043e\u0440\u0435, \u0432 \u043a\u0430\u043c\u0435\u043d\u043d\u043e\u0439 \u0433\u043b\u044b\u0431\u0435 \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439. \u041f\u043e\u0434\u043e\u0439\u0434\u0438 \u043a \u0433\u043b\u044b\u0431\u0435: \u0432\u044b\u043b\u0435\u0437\u0435\u0442 \u0438 \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u0441\u044f \u0441 \u0442\u043e\u0431\u043e\u0439. \u041d\u0430\u0436\u043c\u0438 R, \u00ab\u041f\u043e\u0448\u043b\u0438\u00bb. \u0421\u043b\u0435\u0432\u0430 \u043e\u0442 \u0442\u0435\u0431\u044f \u0434\u0432\u0435 \u043a\u0440\u043e\u0432\u0430\u0442\u0438: \u043f\u043e\u0434\u043e\u0439\u0434\u0438 \u043a \u043d\u0438\u043c \u0441 \u0411\u043e\u0440\u0435\u0439 \u0438 \u043b\u044f\u0433 \u0432 \u043b\u044e\u0431\u0443\u044e.",
         "\u0422\u044b \u043b\u0451\u0433, \u0438 \u043f\u0440\u043e\u0432\u043e\u0434\u044b \u043a\u043e\u043d\u0447\u0430\u044e\u0442\u0441\u044f. \u0427\u0435\u0440\u0435\u0437 \u043d\u0435\u0441\u043a\u043e\u043b\u044c\u043a\u043e \u0441\u0435\u043a\u0443\u043d\u0434 \u0411\u043e\u0440\u044f \u043b\u043e\u0436\u0438\u0442\u0441\u044f \u0432\u043e \u0432\u0442\u043e\u0440\u0443\u044e \u043a\u0440\u043e\u0432\u0430\u0442\u044c, \u0440\u044f\u0434\u043e\u043c \u0441 \u0442\u043e\u0431\u043e\u0439, \u0438 \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0442\u0435\u0431\u0435 \u0444\u0440\u0430\u0437\u0443 \u043d\u0430 \u043d\u043e\u0447\u044c: \u043a\u0440\u043e\u0432\u0430\u0442\u0438 \u0441\u0442\u043e\u044f\u0442 \u0432\u043f\u043b\u043e\u0442\u043d\u0443\u044e, \u043a\u0430\u043a \u0434\u0432\u043e\u0439\u043d\u0430\u044f, \u043f\u043e\u044d\u0442\u043e\u043c\u0443 \u0444\u0440\u0430\u0437\u0430 \u043f\u0440\u043e \u0441\u043e\u0441\u0435\u0434\u0430. \u041f\u043e\u0442\u043e\u043c \u043d\u043e\u0447\u044c \u043f\u0440\u043e\u0445\u043e\u0434\u0438\u0442.",
         с -> тыЛёг(с, false)
      ),
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u043e\u0434\u044b: \u0441\u0432\u043e\u044f \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u0434\u0430\u043b\u0435\u043a\u043e",
         "\u041d\u043e\u0447\u044c, \u0434\u043e\u043c\u0430 \u0443 \u0411\u043e\u0440\u0438 \u043d\u0435\u0442, \u0430 \u0441\u0432\u043e\u044f \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u0435\u0441\u0442\u044c, \u043d\u043e \u0434\u0430\u043b\u0435\u043a\u043e: \u0432 60 \u0431\u043b\u043e\u043a\u0430\u0445, \u0432\u044b\u0441\u043e\u043a\u043e \u043d\u0430\u0434 \u0442\u043e\u0431\u043e\u0439. \u041e\u043d \u0432 \u043d\u043e\u0440\u0435, \u0432 \u043a\u0430\u043c\u0435\u043d\u043d\u043e\u0439 \u0433\u043b\u044b\u0431\u0435 \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439. \u041f\u043e\u0434\u043e\u0439\u0434\u0438 \u043a \u0433\u043b\u044b\u0431\u0435: \u0432\u044b\u043b\u0435\u0437\u0435\u0442 \u0438 \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u0441\u044f \u0441 \u0442\u043e\u0431\u043e\u0439. \u041d\u0430\u0436\u043c\u0438 R, \u00ab\u041f\u043e\u0448\u043b\u0438\u00bb. \u0421\u043b\u0435\u0432\u0430 \u043e\u0442 \u0442\u0435\u0431\u044f \u0434\u0432\u0435 \u043a\u0440\u043e\u0432\u0430\u0442\u0438: \u043f\u043e\u0434\u043e\u0439\u0434\u0438 \u043a \u043d\u0438\u043c \u0441 \u0411\u043e\u0440\u0435\u0439 \u0438 \u043b\u044f\u0433 \u0432 \u043b\u044e\u0431\u0443\u044e.",
         "\u041a \u0441\u0432\u043e\u0435\u0439 \u0434\u0430\u043b\u0451\u043a\u043e\u0439 \u043a\u0440\u043e\u0432\u0430\u0442\u0438 \u0411\u043e\u0440\u044f \u043d\u0435 \u0438\u0434\u0451\u0442. \u0422\u044b \u043b\u0451\u0433, \u0438 \u0447\u0435\u0440\u0435\u0437 \u043d\u0435\u0441\u043a\u043e\u043b\u044c\u043a\u043e \u0441\u0435\u043a\u0443\u043d\u0434 \u043e\u043d \u043b\u043e\u0436\u0438\u0442\u0441\u044f \u0432\u043e \u0432\u0442\u043e\u0440\u0443\u044e \u043a\u0440\u043e\u0432\u0430\u0442\u044c, \u0440\u044f\u0434\u043e\u043c \u0441 \u0442\u043e\u0431\u043e\u0439, \u0438 \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0442\u0435\u0431\u0435 \u0444\u0440\u0430\u0437\u0443 \u043d\u0430 \u043d\u043e\u0447\u044c.",
         с -> тыЛёг(с, true)
      ),
      new Проверка.Пункт(
         "\u041d\u043e\u0440\u0430: \u0434\u043e\u043c \u0431\u043b\u0438\u0437\u043a\u043e, \u0431\u0435\u0436\u0438\u0442 \u0441\u0430\u043c",
         "\u041d\u043e\u0447\u044c, \u0443 \u0411\u043e\u0440\u0438 \u0435\u0441\u0442\u044c \u0434\u043e\u043c: \u0434\u043e\u043c\u0438\u043a \u0432\u043f\u0435\u0440\u0435\u0434\u0438, \u0437\u0430 \u0433\u043b\u044b\u0431\u043e\u0439, \u0431\u043b\u0438\u0436\u0435 100 \u0431\u043b\u043e\u043a\u043e\u0432. \u041e\u043d \u0432 \u043d\u043e\u0440\u0435, \u0432 \u043a\u0430\u043c\u0435\u043d\u043d\u043e\u0439 \u0433\u043b\u044b\u0431\u0435 \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439. \u041f\u043e\u0434\u043e\u0439\u0434\u0438 \u043a \u0433\u043b\u044b\u0431\u0435 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438 \u043d\u0430 \u0411\u043e\u0440\u044e.",
         "\u041f\u0440\u043e\u0432\u043e\u0434\u0438\u0442\u044c \u043d\u0435 \u043f\u0440\u043e\u0441\u0438\u0442: \u0434\u043e\u043c \u0431\u043b\u0438\u0437\u043a\u043e. \u0412\u044b\u043a\u0430\u043f\u044b\u0432\u0430\u0435\u0442\u0441\u044f, \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0442\u0435\u0431\u0435, \u0447\u0442\u043e \u0441\u0430\u043c \u0434\u043e\u0431\u0435\u0436\u0438\u0442, \u043d\u0430\u043f\u0440\u0438\u043c\u0435\u0440 \u00ab\u0421\u043f\u0430\u0441\u0438\u0431\u043e, \u0447\u0442\u043e \u043f\u0440\u0438\u0448\u0451\u043b! \u042f \u0434\u043e\u043c\u043e\u0439, \u0442\u0443\u0442 \u043d\u0435\u0434\u0430\u043b\u0435\u043a\u043e.\u00bb, \u0438 \u0431\u0435\u0436\u0438\u0442 \u0432 \u0434\u043e\u043c\u0438\u043a. \u041d\u0435 \u00ab\u0441\u043f\u0430\u0441\u0438\u0431\u043e, \u0447\u0442\u043e \u043f\u0440\u043e\u0432\u043e\u0434\u0438\u043b\u00bb: \u0442\u044b \u0435\u0433\u043e \u043d\u0435 \u043f\u0440\u043e\u0432\u043e\u0436\u0430\u043b.",
         ПроверкаСписок::домБлизкоСам
      ),
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u043e\u0434\u044b: \u0437\u043b\u043e\u0439 \u0440\u044f\u0434\u043e\u043c",
         "\u041d\u043e\u0447\u044c, \u0434\u043e\u043c\u0430 \u0443 \u0411\u043e\u0440\u0438 \u043d\u0435\u0442. \u041e\u043d \u0432 \u043d\u043e\u0440\u0435, \u0432 \u043a\u0430\u043c\u0435\u043d\u043d\u043e\u0439 \u0433\u043b\u044b\u0431\u0435 \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439. \u041f\u043e\u0434\u043e\u0439\u0434\u0438 \u043a \u0433\u043b\u044b\u0431\u0435: \u0432\u044b\u043b\u0435\u0437\u0435\u0442 \u0438 \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u0441\u044f \u0441 \u0442\u043e\u0431\u043e\u0439. \u041d\u0430\u0436\u043c\u0438 R, \u00ab\u041f\u043e\u0448\u043b\u0438\u00bb \u0438 \u0438\u0434\u0438. \u0427\u0435\u0440\u0435\u0437 10 \u0441\u0435\u043a\u0443\u043d\u0434 \u0441\u0437\u0430\u0434\u0438 \u043d\u0430 \u0442\u0435\u0431\u044f \u043f\u043e\u0439\u0434\u0451\u0442 \u0437\u043e\u043c\u0431\u0438. \u041c\u043e\u0436\u0435\u0448\u044c \u0435\u0433\u043e \u0443\u0431\u0438\u0442\u044c \u0438\u043b\u0438 \u0436\u0434\u0430\u0442\u044c.",
         "\u0417\u043e\u043c\u0431\u0438 \u0440\u044f\u0434\u043e\u043c, \u0438 \u0411\u043e\u0440\u044f \u0432\u0435\u0434\u0451\u0442 \u0441\u0435\u0431\u044f, \u043a\u0430\u043a \u0432 \u0434\u0440\u0430\u043a\u0435 \u0431\u0435\u0437 \u043f\u0440\u043e\u0432\u043e\u0434\u043e\u0432: \u0435\u0441\u0442\u044c \u043d\u0430\u0432\u044b\u043a \u00ab\u0411\u043e\u0439\u00bb \u0438 \u043e\u043d \u043e\u0441\u0438\u043b\u0438\u0442, \u0434\u0435\u0440\u0451\u0442\u0441\u044f; \u043d\u0435\u0442, \u043f\u0440\u044f\u0447\u0435\u0442\u0441\u044f \u0443 \u0442\u0435\u0431\u044f \u0437\u0430 \u0441\u043f\u0438\u043d\u043e\u0439 \u0438\u043b\u0438 \u043f\u044f\u0442\u0438\u0442\u0441\u044f. \u0417\u043e\u043c\u0431\u0438 \u043d\u0435 \u0441\u0442\u0430\u043b\u043e: \u0411\u043e\u0440\u044f \u0441\u043d\u043e\u0432\u0430 \u0438\u0434\u0451\u0442 \u0440\u044f\u0434\u043e\u043c \u0441 \u0442\u043e\u0431\u043e\u0439, \u043f\u0440\u043e\u0432\u043e\u0434\u044b \u043d\u0435 \u043a\u043e\u043d\u0447\u0438\u043b\u0438\u0441\u044c. \u041d\u0435 \u0441\u0442\u043e\u0438\u0442 \u0441\u0442\u043e\u043b\u0431\u043e\u043c \u0438 \u043d\u0435 \u0443\u0431\u0435\u0433\u0430\u0435\u0442 \u0437\u0430\u0440\u044b\u0432\u0430\u0442\u044c\u0441\u044f.",
         ПроверкаСписок::проводыЗлой
      ),
      new Проверка.Пункт(
         "\u0416\u0438\u0432\u0435\u0435: \u0441\u0442\u043e\u0438\u0442 \u0438 \u043e\u0441\u043c\u0430\u0442\u0440\u0438\u0432\u0430\u0435\u0442\u0441\u044f",
         "\u0414\u0435\u043d\u044c, \u0440\u043e\u0432\u043d\u043e\u0435 \u043f\u043e\u043b\u0435. \u0411\u043e\u0440\u044f \u0432 5 \u0431\u043b\u043e\u043a\u0430\u0445 \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439, \u0435\u043c\u0443 \u043d\u0435\u0447\u0435\u043c \u0437\u0430\u043d\u044f\u0442\u044c\u0441\u044f. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438 \u043d\u0430 \u043d\u0435\u0433\u043e \u043c\u0438\u043d\u0443\u0442\u0443. \u0421\u043c\u043e\u0442\u0440\u0438 \u0447\u0443\u0442\u044c \u043c\u0438\u043c\u043e, \u0435\u043c\u0443 \u043d\u0430 \u043f\u043b\u0435\u0447\u043e: \u0435\u0441\u043b\u0438 \u0441\u043c\u043e\u0442\u0440\u0435\u0442\u044c \u043f\u0440\u044f\u043c\u043e \u0432 \u0433\u043b\u0430\u0437\u0430, \u043e\u043d \u0433\u043b\u044f\u0434\u0438\u0442 \u0432 \u043e\u0442\u0432\u0435\u0442.",
         "\u041f\u043e\u043a\u0430 \u0441\u0442\u043e\u0438\u0442, \u0433\u043e\u043b\u043e\u0432\u0430 \u0434\u0435\u0440\u0436\u0438\u0442 \u0441\u0442\u043e\u0440\u043e\u043d\u0443 \u043e\u0442 2 \u0434\u043e 5 \u0441\u0435\u043a\u0443\u043d\u0434: \u0442\u043e \u0432\u043f\u0440\u0430\u0432\u043e, \u0442\u043e \u0432\u043b\u0435\u0432\u043e \u043e\u0442 \u0442\u0435\u043b\u0430, \u0438\u043d\u043e\u0433\u0434\u0430 \u0447\u0443\u0442\u044c \u0432\u044b\u0448\u0435 \u0438\u043b\u0438 \u043d\u0438\u0436\u0435. \u041f\u043e\u0432\u043e\u0440\u0430\u0447\u0438\u0432\u0430\u0435\u0442\u0441\u044f \u043f\u043b\u0430\u0432\u043d\u043e: \u0442\u0440\u043e\u0433\u0430\u0435\u0442\u0441\u044f \u043c\u044f\u0433\u043a\u043e \u0438 \u0443 \u0446\u0435\u043b\u0438 \u0437\u0430\u043c\u0435\u0434\u043b\u044f\u0435\u0442\u0441\u044f. \u0413\u043b\u0430\u0437\u0430 \u0432 \u044d\u0442\u043e \u0432\u0440\u0435\u043c\u044f \u0431\u0435\u0433\u0430\u044e\u0442. \u0422\u0435\u043b\u043e \u0441\u0442\u043e\u0438\u0442 \u043d\u0430 \u043c\u0435\u0441\u0442\u0435.",
         ПроверкаСписок::живееСтоит
      ),
      new Проверка.Пункт(
         "\u0416\u0438\u0432\u0435\u0435: \u043b\u0438\u0446\u043e\u043c \u043a \u0441\u0442\u0435\u043d\u0435",
         "\u0422\u044b \u0432 \u043a\u0430\u043c\u0435\u043d\u043d\u043e\u0439 \u043a\u043e\u043c\u043d\u0430\u0442\u0435 \u0443 \u0441\u0442\u0435\u043d\u044b. \u0411\u043e\u0440\u044f \u0443 \u0434\u0430\u043b\u044c\u043d\u0435\u0439 \u0441\u0442\u0435\u043d\u044b, \u0441\u0442\u043e\u0438\u0442 \u043a \u043d\u0435\u0439 \u043b\u0438\u0446\u043e\u043c \u0432\u043f\u043b\u043e\u0442\u043d\u0443\u044e. \u0421\u043c\u043e\u0442\u0440\u0438 \u043d\u0430 \u043d\u0435\u0433\u043e. \u041f\u043e\u0442\u043e\u043c \u043f\u043e\u0441\u0442\u043e\u0439 \u043c\u0438\u043d\u0443\u0442\u044b \u0434\u0432\u0435: \u043e\u043d \u0431\u0443\u0434\u0435\u0442 \u0433\u0443\u043b\u044f\u0442\u044c \u043f\u043e \u043a\u043e\u043c\u043d\u0430\u0442\u0435 \u0438 \u0432\u0441\u0442\u0430\u0432\u0430\u0442\u044c \u0433\u0434\u0435 \u043f\u0440\u0438\u0434\u0451\u0442\u0441\u044f.",
         "\u0421\u043f\u0435\u0440\u0432\u0430 \u043e\u0442\u0432\u043e\u0440\u0430\u0447\u0438\u0432\u0430\u0435\u0442\u0441\u044f \u043e\u0442 \u0441\u0442\u0435\u043d\u044b \u0442\u0443\u0434\u0430, \u0433\u0434\u0435 \u043e\u0442\u043a\u0440\u044b\u0442\u043e: \u0433\u043e\u043b\u043e\u0432\u0430 \u043f\u0435\u0440\u0432\u043e\u0439, \u0442\u0435\u043b\u043e \u0437\u0430 \u043d\u0435\u0439. \u041f\u043e\u0442\u043e\u043c \u0441\u0442\u043e\u0438\u0442 \u0438 \u043e\u0441\u043c\u0430\u0442\u0440\u0438\u0432\u0430\u0435\u0442\u0441\u044f. \u0422\u0430\u043a \u0438 \u0434\u0430\u043b\u044c\u0448\u0435: \u0432\u0441\u0442\u0430\u043b \u043b\u0438\u0446\u043e\u043c \u043a \u0441\u0442\u0435\u043d\u0435 \u0432\u043f\u043b\u043e\u0442\u043d\u0443\u044e, \u0447\u0435\u0440\u0435\u0437 \u043f\u0430\u0440\u0443 \u0441\u0435\u043a\u0443\u043d\u0434 \u043e\u0442\u0432\u0435\u0440\u043d\u0443\u043b\u0441\u044f. \u0413\u043e\u043b\u043e\u0432\u043e\u0439 \u0432 \u0441\u0442\u0435\u043d\u0443 \u0432\u043f\u043b\u043e\u0442\u043d\u0443\u044e \u043d\u0435 \u0441\u043c\u043e\u0442\u0440\u0438\u0442.",
         ПроверкаСписок::живееСтена
      )
   );

   private ПроверкаСписок() {
   }

   static void вернуть() {
      Foe.домСам = ДОМ_САМ_ИГРЫ;
      Foe.домСамПроводы = ДОМ_САМ_ПРОВОДЫ_ИГРЫ;
   }

   private static void домПоДороге(Проверка.Сцена с) {
      int[] y = new int[]{0};
      с.ночью().поле(4700, -3600, 6).потом(боря -> y[0] = вНору(с, боря));
      безЗлых(с);
      int[] проводов = new int[]{0};
      с.когда(боря -> боря.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ && ++проводов[0] > 200, боря -> {
         домик(с, 4696, y[0], -3609, Direction.SOUTH);
         боря.кровать().назначить(боря, кровать(с, 4697, y[0], -3610));
      });
   }

   private static void домСломали(Проверка.Сцена с) {
      int[] y = new int[]{0};
      с.ночью()
         .поле(4700, -3600, 6)
         .потом(
            боря -> {
               y[0] = вНору(с, боря);
               Foe.домСам = 15.0;
               Foe.домСамПроводы = 10.0;
               домик(с, 4672, y[0], -3604, Direction.EAST);
               боря.дом()
                  .поставить(
                     new HomeMemory.Дом(
                        4672.5,
                        -3603.5,
                        y[0],
                        y[0] + 3,
                        new float[]{4670.0F, 4675.0F, 4675.0F, 4670.0F},
                        new float[]{-3606.0F, -3606.0F, -3601.0F, -3601.0F},
                        HomeGuess.Ступень.ДОМ,
                        0.9,
                        false,
                        0L,
                        с.ты.getUUID()
                     )
                  );
            }
         );
      безЗлых(с);
      с.когда(боря -> боря.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ, боря -> Foe.домСам = ДОМ_САМ_ИГРЫ);
      с.когда(
         боря -> боря.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ && Math.hypot(боря.getX() - 4672.5, боря.getZ() - -3603.5) < 15.0,
         боря -> сломать(с, 4672, y[0], -3604)
      );
   }

   private static void тыЛёг(Проверка.Сцена с, boolean своя) {
      с.ночью().поле(4700, -3600, 6).потом(боря -> {
         int y = вНору(с, боря);
         кровать(с, 4698, y, -3596);
         кровать(с, 4699, y, -3596);
         if (своя) {
            for (int x = 4697; x <= 4700; x++) {
               for (int z = -3601; z <= -3599; z++) {
                  с.мир.setBlock(new BlockPos(x, y + 59, z), Blocks.STONE.defaultBlockState(), 2);
               }
            }

            боря.кровать().назначить(боря, кровать(с, 4699, y + 60, -3600));
         }
      });
      безЗлых(с);
   }

   private static int площадка(Проверка.Сцена с) {
      int y = с.ты.getBlockY();

      for (int x = 4666; x <= 4704; x++) {
         for (int z = -3614; z <= -3593; z++) {
            for (int h = y - 4; h <= y - 2; h++) {
               с.мир.setBlock(new BlockPos(x, h, z), Blocks.DIRT.defaultBlockState(), 2);
            }

            с.мир.setBlock(new BlockPos(x, y - 1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);

            for (int h = y; h <= y + 16; h++) {
               с.мир.setBlock(new BlockPos(x, h, z), Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }

      for (int x = 4696; x <= 4701; x++) {
         for (int z = -3602; z <= -3598; z++) {
            for (int h = y + 59; h <= y + 61; h++) {
               с.мир.setBlock(new BlockPos(x, h, z), Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }

      return y;
   }

   private static int вНору(Проверка.Сцена с, BoryaEntity боря) {
      int y = площадка(с);

      for (int x = 4691; x <= 4694; x++) {
         for (int h = 0; h <= 2; h++) {
            for (int z = -3601; z <= -3599; z++) {
               с.мир.setBlock(new BlockPos(x, y + h, z), Blocks.STONE.defaultBlockState(), 2);
            }
         }
      }

      for (int x = 4692; x <= 4693; x++) {
         for (int h = 0; h <= 1; h++) {
            с.мир.setBlock(new BlockPos(x, y + h, -3600), Blocks.AIR.defaultBlockState(), 2);
         }
      }

      BlockPos лаз = new BlockPos(4694, y, -3600);
      с.мир.setBlock(лаз, Blocks.DIRT.defaultBlockState(), 2);
      с.мир.setBlock(лаз.above(), Blocks.DIRT.defaultBlockState(), 2);
      боря.teleportTo(4693.5, y, -3599.5);
      боря.setPose(Pose.SLEEPING);
      боря.нораОткрыть(List.of(лаз, лаз.above()));
      боря.tasks().прервать(боря, "\u043f\u0440\u043e\u0432\u0435\u0440\u043a\u0430: \u0432 \u043d\u043e\u0440\u0443");
      return y;
   }

   private static void домик(Проверка.Сцена с, int cx, int y, int cz, Direction куда) {
      Placed.ставитНачал();

      try {
         стройДомик(с, cx, y, cz, куда);
      } finally {
         Placed.ставитКончил();
      }
   }

   private static void стройДомик(Проверка.Сцена с, int cx, int y, int cz, Direction куда) {
      BlockState доска = Blocks.OAK_PLANKS.defaultBlockState();

      for (int dx = -3; dx <= 3; dx++) {
         for (int dz = -3; dz <= 3; dz++) {
            boolean стена = Math.abs(dx) == 3 || Math.abs(dz) == 3;

            for (int h = 0; h <= 2; h++) {
               с.мир.setBlock(new BlockPos(cx + dx, y + h, cz + dz), стена ? доска : Blocks.AIR.defaultBlockState(), 2);
            }

            с.мир.setBlock(new BlockPos(cx + dx, y + 3, cz + dz), доска, 2);
         }
      }

      BlockPos проём = new BlockPos(cx + 3 * куда.getStepX(), y, cz + 3 * куда.getStepZ());
      BlockState дверь = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, куда);
      с.мир.setBlock(проём, дверь.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 2);
      с.мир.setBlock(проём.above(), дверь.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
      с.мир.setBlock(проём.relative(куда).relative(куда.getClockWise()), Blocks.TORCH.defaultBlockState(), 2);
      с.мир.setBlock(new BlockPos(cx - 2, y, cz - 2), Blocks.FURNACE.defaultBlockState(), 2);
      с.мир.setBlock(new BlockPos(cx + 2, y, cz - 2), Blocks.CHEST.defaultBlockState(), 2);
      с.мир.setBlock(new BlockPos(cx + 2, y, cz + 2), Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
      с.мир.setBlock(new BlockPos(cx - 2, y, cz + 2), Blocks.TORCH.defaultBlockState(), 2);
   }

   private static void сломать(Проверка.Сцена с, int cx, int y, int cz) {
      for (int dx = -3; dx <= 3; dx++) {
         for (int dz = -3; dz <= 3; dz++) {
            for (int h = 0; h <= 3; h++) {
               с.мир.setBlock(new BlockPos(cx + dx, y + h, cz + dz), Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }
   }

   private static BlockPos кровать(Проверка.Сцена с, int x, int y, int z) {
      BlockState кровать = Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
      BlockPos голова = new BlockPos(x, y, z);
      Placed.ставитНачал();

      try {
         с.мир.setBlock(голова.south(), кровать.setValue(BedBlock.PART, BedPart.FOOT), 2);
         с.мир.setBlock(голова, кровать.setValue(BedBlock.PART, BedPart.HEAD), 2);
      } finally {
         Placed.ставитКончил();
      }

      return голова;
   }

   private static void домБлизкоСам(Проверка.Сцена с) {
      int[] y = new int[]{0};
      с.ночью()
         .поле(4700, -3600, 6)
         .потом(
            боря -> {
               y[0] = вНору(с, боря);
               домик(с, 4672, y[0], -3604, Direction.EAST);
               боря.дом()
                  .поставить(
                     new HomeMemory.Дом(
                        4672.5,
                        -3603.5,
                        y[0],
                        y[0] + 3,
                        new float[]{4670.0F, 4675.0F, 4675.0F, 4670.0F},
                        new float[]{-3606.0F, -3606.0F, -3601.0F, -3601.0F},
                        HomeGuess.Ступень.ДОМ,
                        0.9,
                        false,
                        0L,
                        с.ты.getUUID()
                     )
                  );
            }
         );
      безЗлых(с);
   }

   private static void проводыЗлой(Проверка.Сцена с) {
      с.ночью().поле(4700, -3600, 6).потом(боря -> вНору(с, боря));
      безЗлых(с);
      int[] проводов = new int[]{0};
      с.когда(боря -> боря.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ && ++проводов[0] > 200, боря -> {
         Zombie зомби = EntityTypes.ZOMBIE.create(с.мир, EntitySpawnReason.COMMAND);
         if (зомби != null) {
            double x = с.ты.getX() - с.ты.getLookAngle().x * 14.0;
            double z = с.ты.getZ() - с.ты.getLookAngle().z * 14.0;
            int верх = с.мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            зомби.snapTo(x, верх, z, 0.0F, 0.0F);
            зомби.addTag("mcfriend_\u0441\u0446\u0435\u043d\u0430_\u0437\u043b\u043e\u0439");
            зомби.setPersistenceRequired();
            с.мир.addFreshEntity(зомби);
            зомби.setTarget(с.ты);
         }
      });
   }

   private static void живееСтоит(Проверка.Сцена с) {
      с.поле(4700, -3600, 5).потом(боря -> {
         int y = площадка(с);
         боря.teleportTo(4695.5, y, -3599.5);
      });
      безЗлых(с);
   }

   private static void живееСтена(Проверка.Сцена с) {
      с.поле(4700, -3600, 8).потом(боря -> {
         int y = площадка(с);

         for (int x = 4691; x <= 4701; x++) {
            for (int z = -3605; z <= -3595; z++) {
               if (x == 4691 || x == 4701 || z == -3605 || z == -3595) {
                  for (int h = 0; h <= 3; h++) {
                     с.мир.setBlock(new BlockPos(x, y + h, z), Blocks.STONE.defaultBlockState(), 2);
                  }
               }
            }
         }

         боря.snapTo(4692.5, y, -3599.5, 90.0F, 0.0F);
         боря.setYHeadRot(90.0F);
         боря.yHeadRotO = 90.0F;
         боря.yBodyRot = 90.0F;
         боря.yBodyRotO = 90.0F;
      });
      безЗлых(с);
   }

   private static void безЗлых(Проверка.Сцена с) {
      с.когда(
         боря -> {
            if (боря.level().getGameTime() % 20L == 0L) {
               for (Mob злой : с.мир
                  .getEntitiesOfClass(
                     Mob.class,
                     с.ты.getBoundingBox().inflate(48.0),
                     м -> м instanceof Enemy && !м.entityTags().contains("mcfriend_\u0441\u0446\u0435\u043d\u0430_\u0437\u043b\u043e\u0439")
                  )) {
                  злой.discard();
               }
            }

            return false;
         },
         боря -> {}
      );
   }
}
