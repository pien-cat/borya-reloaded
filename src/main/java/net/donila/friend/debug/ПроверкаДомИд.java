package net.donila.friend.debug;

import net.minecraft.world.entity.EntitySpawnReason;
import net.donila.friend.port.Порт26;
import net.minecraft.world.entity.EntityTypes;
import java.util.List;
import java.util.function.Consumer;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Presence;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.Teleport;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class ПроверкаДомИд {
   static final BlockPos ДОМИК = new BlockPos(4423, 0, -3103);
   static final int X = 4650;
   static final int Z = -3100;
   static final BlockPos НОВЫЙ = new BlockPos(4658, 0, -3086);
   static final BlockPos НОВЫЙ_БЫЛ = new BlockPos(4658, 0, -3114);
   static final BlockPos ПЕЩЕРА = new BlockPos(4643, 30, -3103);
   static final BlockPos РУЧЕЙ_НИЗ = new BlockPos(4686, 2, -3025);
   static final BlockPos РУЧЕЙ_ВЕРХ = new BlockPos(4674, 17, -3040);
   static final int[][] ЗАГОНЫ = new int[][]{{4642, -3100}, {4575, -3100}};
   static final int[][] КРОВАТИ = new int[][]{{4648, -3098}, {4646, -3098}, {4625, -3097}};
   private static BlockPos пруд;
   static final List<Проверка.Пункт> ПУНКТЫ = List.of(
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u043a\u043d\u043e\u043f\u043a\u0430",
         "\u041d\u0430\u0436\u043c\u0438 R.",
         "\u0412 \u043a\u043e\u043b\u0435\u0441\u0435 \u0435\u0441\u0442\u044c \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb, \u043a\u043d\u043e\u043f\u043a\u0430 \u043d\u0435 \u0441\u0435\u0440\u0430\u044f.",
         с -> далеко(с, 5)
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u0442\u044b \u0441\u0442\u043e\u0438\u0448\u044c \u0440\u044f\u0434\u043e\u043c",
         "\u041d\u0430\u0436\u043c\u0438 R, \u043f\u043e\u0442\u043e\u043c \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb. \u0421\u0442\u043e\u0439 \u043d\u0430 \u043c\u0435\u0441\u0442\u0435.",
         "\u0411\u043e\u0440\u044f \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0444\u0440\u0430\u0437\u0443 \u0438 \u0443\u0445\u043e\u0434\u0438\u0442 \u0434\u043e\u043c\u043e\u0439, \u0445\u043e\u0442\u044c \u0442\u044b \u0438 \u0440\u044f\u0434\u043e\u043c.",
         с -> далеко(с, 5)
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u043f\u0435\u0448\u043a\u043e\u043c, \u0431\u0435\u0437 \u043f\u0435\u0440\u0435\u043d\u043e\u0441\u0430",
         "\u041d\u0430\u0436\u043c\u0438 R, \u043f\u043e\u0442\u043e\u043c \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb. \u0423\u0431\u0435\u0433\u0438 \u043d\u0430 \u0432\u043e\u0441\u0442\u043e\u043a \u0434\u0430\u043b\u044c\u0448\u0435 150 \u0431\u043b\u043e\u043a\u043e\u0432 \u0438 \u043e\u0442\u043a\u0440\u043e\u0439 H.",
         "\u0412 \u043e\u043a\u043d\u0435 H \u0411\u043e\u0440\u044f \u0438\u0434\u0451\u0442 \u0434\u043e\u043c\u043e\u0439 \u0441\u0430\u043c, \u043d\u0435 \u043f\u0435\u0440\u0435\u043d\u043e\u0441\u0438\u0442\u0441\u044f.",
         с -> далеко(с, 5)
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u0441\u043d\u043e\u0432\u0430 \u0441 \u0442\u043e\u0431\u043e\u0439",
         "\u041d\u0430\u0436\u043c\u0438 R, \u043f\u043e\u0442\u043e\u043c \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb. \u0416\u0434\u0438. \u0421\u0446\u0435\u043d\u0430 \u0441\u0430\u043c\u0430 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442 \u0442\u0435\u0431\u044f \u0443 \u043d\u0435\u0433\u043e \u043d\u0430 \u0434\u043e\u0440\u043e\u0433\u0435.",
         "\u0411\u043e\u0440\u044f \u0434\u043e\u0431\u0435\u0433\u0430\u0435\u0442 \u0434\u043e \u0442\u0435\u0431\u044f \u043d\u0430 20 \u0431\u043b\u043e\u043a\u043e\u0432 \u0438 \u0434\u0430\u043b\u044c\u0448\u0435 \u0434\u043e\u043c\u043e\u0439 \u043d\u0435 \u0438\u0434\u0451\u0442. \u041e\u043d \u0441\u043d\u043e\u0432\u0430 \u0441 \u0442\u043e\u0431\u043e\u0439.",
         с -> далеко(с, 5).через(20, ПроверкаДомИд::когдаУшёл)
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u043d\u043e\u0447\u044c, \u0437\u043e\u043c\u0431\u0438",
         "\u041d\u043e\u0447\u044c. \u041d\u0430\u0436\u043c\u0438 R, \u043f\u043e\u0442\u043e\u043c \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb. \u0421\u043c\u043e\u0442\u0440\u0438 \u0438\u0437\u0434\u0430\u043b\u0438.",
         "\u041d\u0430 \u0434\u043e\u0440\u043e\u0433\u0435 \u0434\u0432\u0430 \u0437\u043e\u043c\u0431\u0438. \u0411\u043e\u0440\u044f \u043e\u0431\u0445\u043e\u0434\u0438\u0442 \u0438\u0445 \u0441\u0442\u043e\u0440\u043e\u043d\u043e\u0439 \u0438 \u0431\u0435\u0436\u0438\u0442 \u0434\u043e\u043c\u043e\u0439.",
         с -> далеко(с, 5).ночью().через(20, послеКнопки(40, б -> {
            зверь(б, EntityTypes.ZOMBIE, -20, 0);
            зверь(б, EntityTypes.ZOMBIE, -24, 2);
         }))
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u0434\u043e\u0436\u0434\u044c",
         "\u0418\u0434\u0451\u0442 \u0434\u043e\u0436\u0434\u044c. \u041f\u043e\u0441\u0442\u043e\u0439 10 \u0441\u0435\u043a\u0443\u043d\u0434. \u041f\u043e\u0442\u043e\u043c \u043e\u0442\u043e\u0439\u0434\u0438 \u043d\u0430 20 \u0431\u043b\u043e\u043a\u043e\u0432.",
         "\u0422\u044b \u0441\u0442\u043e\u0438\u0448\u044c: \u0411\u043e\u0440\u044f \u043f\u0440\u044f\u0447\u0435\u0442\u0441\u044f \u043f\u043e\u0434 \u043a\u0440\u044b\u0448\u0443 \u0440\u044f\u0434\u043e\u043c. \u0422\u044b \u043f\u043e\u0448\u0451\u043b: \u043e\u043d \u0438\u0434\u0451\u0442 \u0437\u0430 \u0442\u043e\u0431\u043e\u0439.",
         с -> далеко(с, 5).через(1, ПроверкаДомИд::дождь)
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u0443\u0441\u0442\u0430\u043b, \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u043f\u043e \u043f\u0443\u0442\u0438",
         "\u041d\u0430\u0436\u043c\u0438 R, \u043f\u043e\u0442\u043e\u043c \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb.",
         "\u0411\u043e\u0440\u044f \u0443\u0441\u0442\u0430\u043b: \u043b\u043e\u0436\u0438\u0442\u0441\u044f \u0432 \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u043f\u043e \u0434\u043e\u0440\u043e\u0433\u0435, \u043e\u0442\u0434\u044b\u0445\u0430\u0435\u0442 \u0438 \u0438\u0434\u0451\u0442 \u0434\u043e\u043c\u043e\u0439.",
         с -> далеко(с, 5).через(1, б -> {
            б.meters().set("\u044d\u043d\u0435\u0440\u0433\u0438\u044f", 2.0);
            ServerLevel мир = (ServerLevel)б.level();
            кровать(мир, КРОВАТИ[2][0], рельеф(мир, КРОВАТИ[2][0], КРОВАТИ[2][1]), КРОВАТИ[2][1]);
         })
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u0433\u043e\u043b\u043e\u0434\u0435\u043d",
         "\u0411\u043e\u0440\u044f \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u0442 \u0435\u0434\u044b: \u043e\u0442\u0432\u0435\u0442\u044c \u00ab\u041d\u0435\u0442\u00bb. \u041f\u043e\u0442\u043e\u043c \u043d\u0430\u0436\u043c\u0438 R \u0438 \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb.",
         "\u0418\u0434\u0451\u0442 \u0434\u043e\u043c\u043e\u0439. \u0417\u0432\u0435\u0440\u044c \u0431\u043b\u0438\u0436\u0435 16 \u0431\u043b\u043e\u043a\u043e\u0432: \u043f\u043e\u043e\u0445\u043e\u0442\u0438\u0442\u0441\u044f. \u041a\u0440\u0443\u0433\u0430\u043c\u0438 \u043d\u0435 \u0445\u043e\u0434\u0438\u0442.",
         с -> далеко(с, 5).через(1, б -> ПроверкаГолод.сытость(б, 2.5))
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u0437\u0430\u0441\u0442\u0440\u044f\u043b \u0432 \u0437\u0430\u0433\u043e\u043d\u0435",
         "\u041e\u0442\u043e\u0439\u0434\u0438 \u043d\u0430 \u0432\u043e\u0441\u0442\u043e\u043a \u0434\u0430\u043b\u044c\u0448\u0435 60 \u0431\u043b\u043e\u043a\u043e\u0432. \u041d\u0430 \u0437\u0430\u0433\u043e\u043d \u043d\u0435 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0427\u0435\u0440\u0435\u0437 15\u201330 \u0441\u0435\u043a\u0443\u043d\u0434 \u0411\u043e\u0440\u044f \u043d\u0435 \u0432 \u0437\u0430\u0433\u043e\u043d\u0435: \u043e\u043d \u0431\u043b\u0438\u0436\u0435 \u043a \u0434\u043e\u043c\u0443 \u0438 \u0438\u0434\u0451\u0442 \u0441\u0430\u043c.",
         с -> далеко(с, 8).через(1, б -> {
            загон(б);
            б.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
            б.домой();
         })
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u0437\u0430\u0441\u0442\u0440\u044f\u043b \u043f\u043e\u0434 \u0437\u0435\u043c\u043b\u0451\u0439",
         "\u041e\u0442\u043a\u0440\u043e\u0439 H: \u0411\u043e\u0440\u044f \u0432 \u043f\u0435\u0449\u0435\u0440\u0435 \u043f\u043e\u0434 \u0437\u0435\u043c\u043b\u0451\u0439. \u0417\u0430\u043a\u0440\u043e\u0439 H. \u0421\u043c\u043e\u0442\u0440\u0438 \u043d\u0430 \u0437\u0435\u043c\u043b\u044e \u043f\u0435\u0440\u0435\u0434 \u0441\u043e\u0431\u043e\u0439 10 \u0441\u0435\u043a\u0443\u043d\u0434. \u041f\u043e\u0442\u043e\u043c \u043e\u0442\u0432\u0435\u0440\u043d\u0438\u0441\u044c \u043d\u0430 5 \u0441\u0435\u043a\u0443\u043d\u0434 \u0438 \u043f\u043e\u0432\u0435\u0440\u043d\u0438\u0441\u044c \u043e\u0431\u0440\u0430\u0442\u043d\u043e.",
         "\u041f\u043e\u043a\u0430 \u0441\u043c\u043e\u0442\u0440\u0438\u0448\u044c, \u0411\u043e\u0440\u044f \u043d\u0435 \u043f\u043e\u044f\u0432\u043b\u044f\u0435\u0442\u0441\u044f. \u041f\u043e\u0432\u0435\u0440\u043d\u0443\u043b\u0441\u044f \u043e\u0431\u0440\u0430\u0442\u043d\u043e: \u043e\u043d \u043d\u0430\u0432\u0435\u0440\u0445\u0443 \u0438 \u0431\u0435\u0436\u0438\u0442 \u043d\u0430 \u0437\u0430\u043f\u0430\u0434, \u043a \u0434\u043e\u043c\u0443.",
         с -> далеко(с, 8).через(1, б -> {
            вПещеру(б);
            б.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
            б.домой();
         }).через(3, ПроверкаДомИд::послеОкна)
      ),
      new Проверка.Пункт(
         "\u041e\u043a\u043d\u043e H: \u043f\u0435\u0440\u0435\u043d\u043e\u0441 \u043a \u0442\u0435\u0431\u0435",
         "\u0412 \u043d\u0430\u0447\u0430\u043b\u0435 \u0411\u043e\u0440\u044f \u0441\u0442\u043e\u0438\u0442 \u0440\u044f\u0434\u043e\u043c \u0441 \u0442\u043e\u0431\u043e\u0439, \u043d\u0430 \u0437\u0435\u043c\u043b\u0435. \u041e\u0442\u043a\u0440\u043e\u0439 H \u0438 \u0434\u0435\u0440\u0436\u0438 20 \u0441\u0435\u043a\u0443\u043d\u0434. \u041f\u043e\u0442\u043e\u043c \u0437\u0430\u043a\u0440\u043e\u0439.",
         "\u0427\u0435\u0440\u0435\u0437 2 \u0441\u0435\u043a\u0443\u043d\u0434\u044b \u043f\u043e\u0441\u043b\u0435 \u043e\u0442\u043a\u0440\u044b\u0442\u0438\u044f \u0411\u043e\u0440\u044f \u0432 \u043e\u043a\u043d\u0435 \u043e\u043a\u0430\u0437\u044b\u0432\u0430\u0435\u0442\u0441\u044f \u0432 \u0437\u0430\u0433\u043e\u043d\u0435 \u0434\u0430\u043b\u0435\u043a\u043e \u043e\u0442 \u0442\u0435\u0431\u044f \u0438 \u0441\u0442\u043e\u0438\u0442 \u0442\u0430\u043c. \u0417\u0430\u043a\u0440\u044b\u043b \u043e\u043a\u043d\u043e: \u0447\u0435\u0440\u0435\u0437 \u043f\u0430\u0440\u0443 \u0441\u0435\u043a\u0443\u043d\u0434 \u043e\u043d \u0440\u044f\u0434\u043e\u043c \u0441 \u0442\u043e\u0431\u043e\u0439.",
         с -> чисто(с).домик(ДОМИК).поле(4650, -3100, 5).через(1, ПроверкаДомИд::ждатьОкно)
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u043c\u0430 \u0431\u0435\u0437 \u0442\u0435\u0431\u044f: \u0436\u0438\u0437\u043d\u044c",
         "\u041e\u0442\u043a\u0440\u043e\u0439 H \u0438 \u0441\u043c\u043e\u0442\u0440\u0438 \u043c\u0438\u043d\u0443\u0442\u0443.",
         "\u0411\u043e\u0440\u044f \u0443 \u0441\u0432\u043e\u0435\u0433\u043e \u0434\u043e\u043c\u0430: \u0431\u0440\u043e\u0434\u0438\u0442, \u0441\u043c\u043e\u0442\u0440\u0438\u0442 \u043d\u0430 \u043a\u043e\u0440\u043e\u0432 \u0438 \u043d\u0430 \u0441\u043e\u043b\u043d\u0446\u0435. \u0421\u0442\u043e\u043b\u0431\u043e\u043c \u043d\u0435 \u0441\u0442\u043e\u0438\u0442.",
         с -> далеко(с, 5).через(1, б -> {
            уДома(б);
            зверь(б, EntityTypes.COW, 6, 6);
            зверь(б, EntityTypes.COW, 8, 4);
         })
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u043c\u0430 \u0431\u0435\u0437 \u0442\u0435\u0431\u044f: \u043d\u043e\u0447\u044c",
         "\u041d\u043e\u0447\u044c. \u041b\u044f\u0433 \u0432 \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u0440\u044f\u0434\u043e\u043c \u0441 \u0442\u043e\u0431\u043e\u0439.",
         "\u041d\u043e\u0447\u044c \u043f\u0440\u043e\u043f\u0443\u0441\u043a\u0430\u0435\u0442\u0441\u044f. \u0423\u0442\u0440\u043e\u043c \u043e\u0442\u043a\u0440\u043e\u0439 H: \u0411\u043e\u0440\u044f \u0443 \u0441\u0432\u043e\u0435\u0433\u043e \u0434\u043e\u043c\u0430.",
         с -> чисто(с).домик(ДОМИК).кровати().поле(4650, -3100, 5).ночью().через(1, б -> {
            уДома(б);
            ServerLevel мир = (ServerLevel)б.level();
            кровать(мир, КРОВАТИ[0][0], рельеф(мир, КРОВАТИ[0][0], КРОВАТИ[0][1]), КРОВАТИ[0][1]);
         })
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u043c\u0430 \u0431\u0435\u0437 \u0442\u0435\u0431\u044f: \u043f\u0447\u0435\u043b\u0430",
         "\u041e\u0442\u043a\u0440\u043e\u0439 H \u0438 \u0441\u043c\u043e\u0442\u0440\u0438 30 \u0441\u0435\u043a\u0443\u043d\u0434.",
         "\u0411\u043e\u0440\u044f \u0443 \u0441\u0432\u043e\u0435\u0433\u043e \u0434\u043e\u043c\u0430. \u0427\u0435\u0440\u0435\u0437 2 \u0441\u0435\u043a\u0443\u043d\u0434\u044b \u0440\u044f\u0434\u043e\u043c \u0441 \u043d\u0438\u043c \u043f\u043e\u044f\u0432\u043b\u044f\u0435\u0442\u0441\u044f \u043f\u0447\u0435\u043b\u0430. \u041e\u043d \u043f\u0443\u0433\u0430\u0435\u0442\u0441\u044f \u0438 \u0443\u0431\u0435\u0433\u0430\u0435\u0442 \u043e\u0442 \u043d\u0435\u0451. \u041f\u043e\u0442\u043e\u043c \u0432\u043e\u0437\u0432\u0440\u0430\u0449\u0430\u0435\u0442\u0441\u044f \u043a \u0434\u043e\u043c\u0443. \u041f\u043e\u043a\u0430 \u043f\u0447\u0435\u043b\u0430 \u0442\u0430\u043c, \u043f\u0443\u0433\u0430\u0435\u0442\u0441\u044f \u0441\u043d\u043e\u0432\u0430.",
         с -> далеко(с, 5).через(1, б -> {
            уДома(б);
            пчелаПослеОкна(б);
         })
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u043c\u0430 \u0431\u0435\u0437 \u0442\u0435\u0431\u044f: \u0434\u043e\u0436\u0434\u044c",
         "\u0418\u0434\u0451\u0442 \u0434\u043e\u0436\u0434\u044c. \u041e\u0442\u043a\u0440\u043e\u0439 H.",
         "\u0411\u043e\u0440\u044f \u0441\u0438\u0434\u0438\u0442 \u0432 \u0434\u043e\u043c\u0435 \u0438\u043b\u0438 \u043f\u043e\u0434 \u043a\u0440\u044b\u0448\u0435\u0439. \u041f\u043e \u0434\u0432\u043e\u0440\u0443 \u043d\u0435 \u0431\u0435\u0433\u0430\u0435\u0442.",
         с -> далеко(с, 5).через(1, б -> {
            уДома(б);
            дождь(б);
         })
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u043c: \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u0432 \u043f\u043e\u043b\u0435 \u043d\u0430 \u043e\u0434\u043d\u0443 \u043d\u043e\u0447\u044c",
         "\u041d\u043e\u0447\u044c. \u041b\u044f\u0433 \u0432 \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u0438 \u043f\u0440\u043e\u0441\u043f\u0438 \u0434\u043e \u0443\u0442\u0440\u0430. \u0423\u0442\u0440\u043e\u043c \u043d\u0430\u0436\u043c\u0438 F9.",
         "F9 \u043f\u043e\u043a\u0430\u0437\u044b\u0432\u0430\u0435\u0442 \u0434\u043e\u043c \u0411\u043e\u0440\u0438 \u043d\u0430 \u043f\u0440\u0435\u0436\u043d\u0435\u043c \u043c\u0435\u0441\u0442\u0435, \u0430 \u043d\u0435 \u0443 \u044d\u0442\u0438\u0445 \u043a\u0440\u043e\u0432\u0430\u0442\u0435\u0439.",
         с -> далеко(с, 5).ночью().через(1, б -> {
            ServerLevel мир = (ServerLevel)б.level();
            кровать(мир, КРОВАТИ[0][0], рельеф(мир, КРОВАТИ[0][0], КРОВАТИ[0][1]), КРОВАТИ[0][1]);
            кровать(мир, КРОВАТИ[1][0], рельеф(мир, КРОВАТИ[1][0], КРОВАТИ[1][1]), КРОВАТИ[1][1]);
         })
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u043c: \u043f\u0435\u0440\u0435\u0435\u0437\u0434 \u0437\u0430 \u0434\u0432\u0435 \u043d\u043e\u0447\u0438",
         "\u041d\u043e\u0432\u044b\u0439 \u0434\u043e\u043c\u0438\u043a \u0441\u0442\u043e\u0438\u0442 \u043d\u0430 \u0441\u0443\u0448\u0435 \u0432 16 \u0431\u043b\u043e\u043a\u0430\u0445 \u0441\u043b\u0435\u0432\u0430 \u043f\u043e\u0437\u0430\u0434\u0438 \u0442\u0435\u0431\u044f. \u041f\u0440\u043e\u0441\u043f\u0438 \u0432 \u043d\u0451\u043c \u0434\u0432\u0435 \u043d\u043e\u0447\u0438 \u043f\u043e\u0434\u0440\u044f\u0434. \u041f\u043e\u0441\u043b\u0435 \u043a\u0430\u0436\u0434\u043e\u0439 \u043d\u0430\u0436\u043c\u0438 F9. \u0412\u0442\u043e\u0440\u0443\u044e \u043d\u043e\u0447\u044c \u043c\u043e\u0436\u043d\u043e \u0443\u0441\u043a\u043e\u0440\u0438\u0442\u044c: /time add 12000.",
         "\u041f\u043e\u0441\u043b\u0435 \u043f\u0435\u0440\u0432\u043e\u0439 \u043d\u043e\u0447\u0438 \u0434\u043e\u043c \u0411\u043e\u0440\u0438 \u0441\u0442\u0430\u0440\u044b\u0439. \u041f\u043e\u0441\u043b\u0435 \u0432\u0442\u043e\u0440\u043e\u0439: \u044d\u0442\u043e\u0442 \u043d\u043e\u0432\u044b\u0439.",
         с -> {
            с.домик(НОВЫЙ);
            чисто(с).домик(ДОМИК).поле(4650, -3100, 5).ночью().через(1, б -> {
               ServerLevel мир = (ServerLevel)б.level();
               int y = рельеф(мир, НОВЫЙ.getX(), НОВЫЙ.getZ());
               кровать(мир, НОВЫЙ.getX() - 1, y, НОВЫЙ.getZ());
               кровать(мир, НОВЫЙ.getX() + 1, y, НОВЫЙ.getZ());
               обжить(мир, НОВЫЙ);
               Presence.of(мир).побыть(с.ты.getUUID(), ДОМИК.atY(y), 600.0, мир.getGameTime() - 80000L);
            });
         }
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u0437\u043b\u0438\u0442\u0441\u044f",
         "\u041d\u0430\u0436\u043c\u0438 R, \u043f\u043e\u0442\u043e\u043c \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb.",
         "\u0411\u043e\u0440\u044f \u0437\u043e\u043b: \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0437\u043b\u0443\u044e \u0444\u0440\u0430\u0437\u0443 \u0438 \u0432\u0441\u0451 \u0440\u0430\u0432\u043d\u043e \u0438\u0434\u0451\u0442 \u0434\u043e\u043c\u043e\u0439.",
         с -> далеко(с, 5).через(1, б -> б.обиделсяДо(б.level().getGameTime() + 2400L))
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u0431\u0435\u0437 \u0441\u0438\u043b",
         "\u041d\u0430\u0436\u043c\u0438 R, \u043f\u043e\u0442\u043e\u043c \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb.",
         "\u0411\u043e\u0440\u044f \u0431\u0435\u0437 \u0441\u0438\u043b: \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0443\u0441\u0442\u0430\u043b\u0443\u044e \u0444\u0440\u0430\u0437\u0443 \u0438 \u0438\u0434\u0451\u0442 \u0434\u043e\u043c\u043e\u0439 \u0448\u0430\u0433\u043e\u043c.",
         с -> далеко(с, 5).через(1, б -> б.meters().set("\u044d\u043d\u0435\u0440\u0433\u0438\u044f", 1.0))
      ),
      new Проверка.Пункт(
         "\u0417\u043b\u044b\u0435 \u0432\u043e\u043a\u0440\u0443\u0433 \u0411\u043e\u0440\u0438 \u0431\u0435\u0437 \u0442\u0435\u0431\u044f",
         "\u041d\u043e\u0447\u044c. \u041e\u0442\u043a\u0440\u043e\u0439 H \u0438 \u0441\u043c\u043e\u0442\u0440\u0438 2 \u043c\u0438\u043d\u0443\u0442\u044b.",
         "\u0412\u043e\u043a\u0440\u0443\u0433 \u0435\u0433\u043e \u0434\u043e\u043c\u0430 \u043f\u043e\u044f\u0432\u043b\u044f\u044e\u0442\u0441\u044f \u0437\u043e\u043c\u0431\u0438, \u0441\u043a\u0435\u043b\u0435\u0442\u044b, \u043f\u0430\u0443\u043a\u0438.",
         с -> далеко(с, 5).ночью().через(1, ПроверкаДомИд::уДома)
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u0437\u043e\u043c\u0431\u0438 \u0431\u044c\u0451\u0442, \u0435\u0441\u0442\u044c \u043c\u0435\u0447",
         "\u041d\u043e\u0447\u044c. \u041d\u0430\u0436\u043c\u0438 R, \u043f\u043e\u0442\u043e\u043c \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb.",
         "\u0417\u043e\u043c\u0431\u0438 \u0431\u044c\u0451\u0442 \u0411\u043e\u0440\u044e. \u0423 \u0411\u043e\u0440\u0438 \u043c\u0435\u0447: \u043e\u043d \u043e\u0442\u0431\u0438\u0432\u0430\u0435\u0442\u0441\u044f \u0438 \u0438\u0434\u0451\u0442 \u0434\u043e\u043c\u043e\u0439.",
         с -> {
            Проверка.Сцена сц = далеко(с, 5);
            OpenSkills.открыть("borya", "\u0431\u043e\u0439");

            for (String н : List.of("\u043c1", "\u043c2", "\u043c3", "\u043c4", "\u04311", "\u04312", "\u04313")) {
               OpenSkills.открыть("fight", н);
            }

            сц.ночью().через(1, ПроверкаДомИд::вооружить).через(20, послеКнопки(40, ПроверкаДомИд::бьёт));
         }
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u0437\u043e\u043c\u0431\u0438 \u0441\u0431\u0438\u043b \u0432 \u0432\u043e\u0434\u0443",
         "\u041d\u0430\u0436\u043c\u0438 R, \u043f\u043e\u0442\u043e\u043c \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb.",
         "\u0417\u043e\u043c\u0431\u0438 \u0441\u0431\u0438\u0432\u0430\u0435\u0442 \u0411\u043e\u0440\u044e \u0432 \u043f\u0440\u0443\u0434. \u041e\u043d \u0432\u044b\u043b\u0435\u0437\u0430\u0435\u0442 \u043d\u0430 \u0431\u0435\u0440\u0435\u0433 \u043f\u043e\u0434\u0430\u043b\u044c\u0448\u0435 \u043e\u0442 \u0437\u043e\u043c\u0431\u0438.",
         с -> далеко(с, 5).через(20, послеКнопки(40, ПроверкаДомИд::вПруд))
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u043c: \u0441\u0432\u043e\u0439 \u0431\u043b\u043e\u043a \u0432 \u044f\u043c\u0435",
         "\u0421\u0442\u043e\u0439 \u043d\u0430 \u043c\u0435\u0441\u0442\u0435 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438 \u043d\u0430 \u044f\u043c\u0443 \u043f\u0435\u0440\u0435\u0434 \u0441\u043e\u0431\u043e\u0439. \u0416\u0434\u0438 \u043c\u0438\u043d\u0443\u0442\u0443.",
         "\u0411\u043e\u0440\u044f \u0432 \u044f\u043c\u0435 \u043d\u0430 \u0441\u0432\u043e\u0451\u043c \u0431\u043b\u043e\u043a\u0435. \u041e\u043d \u0432\u044b\u043b\u0435\u0437\u0430\u0435\u0442, \u043b\u043e\u043c\u0430\u0435\u0442 \u0431\u043b\u043e\u043a \u0441 \u043a\u0440\u0430\u044f \u044f\u043c\u044b \u0438 \u043e\u0441\u0442\u0430\u0451\u0442\u0441\u044f \u043d\u0430\u0432\u0435\u0440\u0445\u0443. \u0412 \u044f\u043c\u0435 \u043d\u0435 \u0441\u0438\u0434\u0438\u0442.",
         с -> чисто(с).домик(ДОМИК).поле(ПроверкаДомИд.ЯМА_БЛОК.getX() + 7, ПроверкаДомИд.ЯМА_БЛОК.getZ(), 7).через(1, ПроверкаДомИд::вЯме)
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u0441\u043a\u0435\u043b\u0435\u0442 \u0441\u0442\u0440\u0435\u043b\u044f\u0435\u0442",
         "\u041d\u0430\u0436\u043c\u0438 R, \u043f\u043e\u0442\u043e\u043c \u00ab\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439\u00bb. \u0421\u043c\u043e\u0442\u0440\u0438 \u0411\u043e\u0440\u0435 \u0432\u0441\u043b\u0435\u0434.",
         "\u0421\u043f\u0440\u0430\u0432\u0430 \u0441\u0442\u043e\u0438\u0442 \u0441\u043a\u0435\u043b\u0435\u0442. \u0412 \u0411\u043e\u0440\u044e \u0434\u0432\u0430\u0436\u0434\u044b \u043f\u043e\u043f\u0430\u0434\u0430\u0435\u0442 \u0441\u0442\u0440\u0435\u043b\u0430. \u041e\u043d \u043d\u0435 \u043e\u0441\u0442\u0430\u043d\u0430\u0432\u043b\u0438\u0432\u0430\u0435\u0442\u0441\u044f \u0438 \u0431\u0435\u0436\u0438\u0442 \u0434\u0430\u043b\u044c\u0448\u0435 \u0434\u043e\u043c\u043e\u0439.",
         с -> далеко(с, 5).через(20, послеКнопки(10, ПроверкаДомИд::когдаБежит))
      ),
      new Проверка.Пункт(
         "\u0422\u0435\u0447\u0435\u043d\u0438\u0435: \u043f\u0435\u0449\u0435\u0440\u043d\u044b\u0439 \u0440\u0443\u0447\u0435\u0439",
         "\u0421\u0442\u043e\u0439 \u043d\u0430 \u043c\u0435\u0441\u0442\u0435 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438 \u0432\u043d\u0438\u0437 \u043f\u043e \u0440\u0443\u0447\u044c\u044e.",
         "\u0422\u044b \u0432 \u043f\u0435\u0449\u0435\u0440\u0435 \u0443 \u0438\u0441\u0442\u043e\u043a\u0430 \u0440\u0443\u0447\u044c\u044f, \u0411\u043e\u0440\u044f \u0432\u043d\u0438\u0437\u0443. \u041f\u0440\u0438\u043c\u0435\u0440\u043d\u043e \u0437\u0430 20 \u0441\u0435\u043a\u0443\u043d\u0434 \u043e\u043d \u043f\u043e\u0434\u043d\u0438\u043c\u0430\u0435\u0442\u0441\u044f \u043a \u0442\u0435\u0431\u0435 \u043f\u043e \u0440\u0443\u0447\u044c\u044e, \u043f\u0440\u043e\u0442\u0438\u0432 \u0442\u0435\u0447\u0435\u043d\u0438\u044f.",
         с -> {
            Проверка.Сцена сц = чисто(с).домик(ДОМИК).поле(4650, -3100, 5).заТобой();
            сц.через(1, б -> вРучей(сц, б));
         }
      ),
      new Проверка.Пункт(
         "\u0418\u0434\u0438 \u0434\u043e\u043c\u043e\u0439: \u043f\u043e\u0434 \u0437\u0435\u043c\u043b\u0451\u0439, \u0442\u044b \u043d\u0435 \u0441\u043c\u043e\u0442\u0440\u0438\u0448\u044c",
         "\u0422\u044b \u0441\u0442\u043e\u0438\u0448\u044c \u0441\u043f\u0438\u043d\u043e\u0439 \u043a \u0411\u043e\u0440\u0435, \u043e\u043d \u0432 \u043f\u0435\u0449\u0435\u0440\u0435 \u043f\u043e\u0434 \u0437\u0435\u043c\u043b\u0451\u0439. \u041f\u043e\u0434\u043e\u0436\u0434\u0438 5 \u0441\u0435\u043a\u0443\u043d\u0434 \u0438 \u043f\u043e\u0432\u0435\u0440\u043d\u0438\u0441\u044c \u043d\u0430\u0437\u0430\u0434.",
         "\u0411\u043e\u0440\u044f \u0443\u0436\u0435 \u043d\u0430\u0432\u0435\u0440\u0445\u0443 \u0438 \u0431\u0435\u0436\u0438\u0442 \u043d\u0430 \u0437\u0430\u043f\u0430\u0434, \u043a \u0434\u043e\u043c\u0443. \u041d\u0430 \u043c\u0435\u0441\u0442\u0435 \u043d\u0435 \u0441\u0442\u043e\u0438\u0442.",
         с -> {
            Проверка.Сцена сц = далеко(с, 8);
            сц.через(1, б -> {
               Порт26.teleportTo(сц.ты, (ServerLevel)б.level(), сц.ты.getX(), сц.ты.getY(), сц.ты.getZ(), -90.0F, 0.0F);
               сц.ты.setYHeadRot(-90.0F);
               вПещеру(б);
               б.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
               б.домой();
            });
         }
      )
   );
   static final BlockPos ЯМА_БЛОК = new BlockPos(4422, 65, -3109);

   private ПроверкаДомИд() {
   }

   private static int рельеф(ServerLevel мир, int x, int z) {
      return мир.getChunkSource().getGenerator().getBaseHeight(x, z, Types.OCEAN_FLOOR_WG, мир, мир.getChunkSource().randomState());
   }

   static void безСледов(ServerLevel мир) {
      if (пруд != null) {
         for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
               for (int dy = -2; dy <= -1; dy++) {
                  BlockPos где = пруд.offset(dx, dy, dz);
                  if (!мир.getFluidState(где).isEmpty()) {
                     мир.setBlock(где, Blocks.DIRT.defaultBlockState(), 2);
                  }
               }
            }
         }

         пруд = null;
      }

      for (int[] з : ЗАГОНЫ) {
         int y = рельеф(мир, з[0], з[1]);

         for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
               for (int h = -1; h <= 4; h++) {
                  BlockPos где = new BlockPos(з[0] + dx, y + h, з[1] + dz);
                  if (мир.getBlockState(где).is(Blocks.BEDROCK)) {
                     мир.setBlock(где, h < 0 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                  }
               }
            }
         }

         for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
               for (int hx = 0; hx <= 4; hx++) {
                  BlockPos где = new BlockPos(з[0] + dx, y + hx, з[1] + dz);
                  if (мир.getBlockState(где).is(Blocks.STONE)) {
                     мир.setBlock(где, Blocks.AIR.defaultBlockState(), 2);
                  }
               }
            }
         }
      }

      for (int[] к : КРОВАТИ) {
         int y = рельеф(мир, к[0], к[1]);

         for (int hxx = -1; hxx <= 3; hxx++) {
            for (int dz = -1; dz <= 0; dz++) {
               BlockPos где = new BlockPos(к[0], y + hxx, к[1] + dz);
               if (мир.getBlockState(где).getBlock() instanceof BedBlock) {
                  мир.setBlock(где, Blocks.AIR.defaultBlockState(), 2);
               }
            }
         }
      }

      int[] к = ЗАГОНЫ[0];
      int верх = рельеф(мир, к[0], к[1]);

      for (int dx = -2; dx <= 2; dx++) {
         for (int dzx = -2; dzx <= 2; dzx++) {
            for (int вy = мир.getMinY() + 5; вy < верх; вy++) {
               BlockPos где = new BlockPos(к[0] + dx, вy, к[1] + dzx);
               if (мир.getBlockState(где).is(Blocks.BEDROCK)) {
                  мир.setBlock(где, Blocks.STONE.defaultBlockState(), 2);
               }
            }
         }
      }

      for (BlockPos домик : List.of(НОВЫЙ, НОВЫЙ_БЫЛ)) {
         int y = рельеф(мир, домик.getX(), домик.getZ());

         for (int dx = -3; dx <= 3; dx++) {
            for (int dzx = -3; dzx <= 4; dzx++) {
               for (int hxx = 0; hxx <= 6; hxx++) {
                  BlockPos где = new BlockPos(домик.getX() + dx, y + hxx, домик.getZ() + dzx);
                  BlockState что = мир.getBlockState(где);
                  if (что.is(Blocks.OAK_PLANKS)
                     || что.is(Blocks.OAK_DOOR)
                     || что.getBlock() instanceof BedBlock
                     || что.is(Blocks.CHEST)
                     || что.is(Blocks.CRAFTING_TABLE)
                     || что.is(Blocks.FURNACE)
                     || что.is(Blocks.TORCH)) {
                     мир.setBlock(где, Blocks.AIR.defaultBlockState(), домик == НОВЫЙ_БЫЛ ? 3 : 2);
                  }
               }
            }
         }
      }
   }

   private static Проверка.Сцена далеко(Проверка.Сцена с, int даль) {
      return чисто(с).домик(ДОМИК).поле(4650, -3100, даль).заТобой().через(1, BoryaEntity::заМнойДалекоСразу);
   }

   private static Проверка.Сцена чисто(Проверка.Сцена с) {
      if (OpenSkills.открыт("borya", "\u0431\u043e\u0439")) {
         OpenSkills.переключить("borya", "\u0431\u043e\u0439");
      }

      OpenSkills.закрытьВетку("fight");
      MineProgress.сброс();
      с.ты.removeEffect(MobEffects.NIGHT_VISION);
      return с;
   }

   private static int земля(ServerLevel мир, int x, int z) {
      return мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
   }

   private static void уДома(BoryaEntity б) {
      HomeMemory.Дом дом = б.дом().дом();
      б.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
      б.teleportTo(дом.x(), дом.низ(), дом.z());
      б.домой();
   }

   private static void кровать(ServerLevel мир, int x, int y, int z) {
      BlockState к = Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
      мир.setBlock(new BlockPos(x, y, z), к.setValue(BedBlock.PART, BedPart.FOOT), 2);
      мир.setBlock(new BlockPos(x, y, z - 1), к.setValue(BedBlock.PART, BedPart.HEAD), 2);
      Placed.of(мир).отметить(new BlockPos(x, y, z));
      Placed.of(мир).отметить(new BlockPos(x, y, z - 1));
   }

   private static void поставить(ServerLevel мир, BlockPos где, BlockState что) {
      мир.setBlock(где, что, 2);
      Placed.of(мир).отметить(где);
   }

   private static void обжить(ServerLevel мир, BlockPos центр) {
      int x = центр.getX();
      int z = центр.getZ();
      int y = рельеф(мир, x, z);

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            for (int h = 0; h <= 4; h++) {
               BlockPos где = new BlockPos(x + dx, y + h, z + dz);
               BlockState что = мир.getBlockState(где);
               if (что.is(Blocks.OAK_PLANKS) || что.is(Blocks.OAK_DOOR)) {
                  Placed.of(мир).отметить(где);
               }
            }
         }
      }

      поставить(мир, new BlockPos(x - 1, y, z + 1), Blocks.CHEST.defaultBlockState());
      поставить(мир, new BlockPos(x + 1, y, z + 1), Blocks.CRAFTING_TABLE.defaultBlockState());
      поставить(мир, new BlockPos(x, y, z - 1), Blocks.FURNACE.defaultBlockState());
      поставить(мир, new BlockPos(x, y + 1, z - 1), Blocks.TORCH.defaultBlockState());
   }

   private static void загон(BoryaEntity б) {
      ServerLevel мир = (ServerLevel)б.level();
      BlockPos у = new BlockPos(б.getBlockX(), рельеф(мир, б.getBlockX(), б.getBlockZ()), б.getBlockZ());
      б.teleportTo(у.getX() + 0.5, у.getY(), у.getZ() + 0.5);

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            мир.setBlock(у.offset(dx, -1, dz), Blocks.BEDROCK.defaultBlockState(), 2);
            boolean стена = Math.abs(dx) == 2 || Math.abs(dz) == 2;

            for (int h = 0; h <= 2; h++) {
               мир.setBlock(у.offset(dx, h, dz), стена ? Blocks.BEDROCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }
   }

   private static void вПещеру(BoryaEntity б) {
      ServerLevel мир = (ServerLevel)б.level();
      BlockPos лучше = null;
      double ближе = Double.MAX_VALUE;

      for (BlockPos к : BlockPos.betweenClosed(ПЕЩЕРА.offset(-4, -3, -4), ПЕЩЕРА.offset(4, 3, 4))) {
         boolean пол = !мир.getBlockState(к.below()).getCollisionShape(мир, к.below()).isEmpty() && мир.getFluidState(к.below()).isEmpty();
         boolean пусто = мир.getBlockState(к).isAir() && мир.getBlockState(к.above()).isAir();
         if (пол && пусто && к.distSqr(ПЕЩЕРА) < ближе) {
            ближе = к.distSqr(ПЕЩЕРА);
            лучше = к.immutable();
         }
      }

      BlockPos тут = лучше == null ? ПЕЩЕРА : лучше;
      б.teleportTo(тут.getX() + 0.5, тут.getY(), тут.getZ() + 0.5);
      б.setDeltaMovement(Vec3.ZERO);
   }

   private static void послеОкна(BoryaEntity б) {
      Проверка.ждать(кто -> !кто.isAlive() || Teleport.окноОткрыто(кто), кто -> Проверка.ждать(к -> !к.isAlive() || !Teleport.окноОткрыто(к), к -> {
         if (к.isAlive() && к.getY() < к.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, к.getBlockX(), к.getBlockZ()) - 5) {
            к.tasks().прервать(к, "\u043e\u043a\u043d\u043e H \u0437\u0430\u043a\u0440\u044b\u0442\u043e");
         }
      }));
   }

   private static void скелет(BoryaEntity б) {
      ServerLevel мир = (ServerLevel)б.level();
      Mob м = EntityTypes.SKELETON.create(мир, EntitySpawnReason.COMMAND);
      int x = б.getBlockX() + 4;
      int z = б.getBlockZ() - 12;
      м.snapTo(x + 0.5, земля(мир, x, z), z + 0.5, 0.0F, 0.0F);
      м.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
      м.setNoAi(true);
      м.setPersistenceRequired();
      мир.addFreshEntity(м);
      м.lookAt(Anchor.EYES, б.position());
      стрела(б, м);
      Проверка.через(50, кто -> {
         if (кто.isAlive() && м.isAlive()) {
            стрела(кто, м);
         }
      });
   }

   private static void когдаБежит(BoryaEntity б) {
      double x = б.getX();
      double z = б.getZ();
      Проверка.ждать(кто -> !кто.isAlive() || Math.hypot(кто.getX() - x, кто.getZ() - z) >= 10.0, кто -> {
         if (кто.isAlive()) {
            скелет(кто);
         }
      });
   }

   private static void стрела(BoryaEntity б, Mob стрелок) {
      ServerLevel мир = (ServerLevel)б.level();
      Arrow а = EntityTypes.ARROW.create(мир, EntitySpawnReason.COMMAND);
      Vec3 от = стрелок.position().subtract(б.position()).multiply(1.0, 0.0, 1.0).normalize();
      Vec3 цель = б.position().add(б.getDeltaMovement()).add(0.0, б.getBbHeight() * 0.6, 0.0);
      Vec3 старт = цель.add(от.scale(2.0));
      а.setOwner(стрелок);
      а.setPos(старт.x, старт.y, старт.z);
      а.setBaseDamage(1.0);
      а.shoot(-от.x, 0.0, -от.z, 2.2F, 0.0F);
      мир.addFreshEntity(а);
   }

   private static void пчела(BoryaEntity б) {
      ServerLevel мир = (ServerLevel)б.level();
      Mob м = EntityTypes.BEE.create(мир, EntitySpawnReason.COMMAND);
      м.snapTo(б.getX() + 1.5, б.getY() + 1.0, б.getZ(), 0.0F, 0.0F);
      м.setPersistenceRequired();
      мир.addFreshEntity(м);
   }

   private static void пчелаПослеОкна(BoryaEntity б) {
      if (б.isAlive()) {
         if (!Teleport.окноОткрыто(б)) {
            Проверка.через(5, ПроверкаДомИд::пчелаПослеОкна);
         } else {
            Проверка.через(40, кто -> {
               if (кто.isAlive()) {
                  пчела(кто);
               }
            });
         }
      }
   }

   private static void вРучей(Проверка.Сцена с, BoryaEntity б) {
      ServerLevel мир = (ServerLevel)б.level();
      мир.getChunk(РУЧЕЙ_НИЗ.getX() >> 4, РУЧЕЙ_НИЗ.getZ() >> 4);
      мир.getChunk(РУЧЕЙ_ВЕРХ.getX() >> 4, РУЧЕЙ_ВЕРХ.getZ() >> 4);
      float поворот = (float)Math.toDegrees(Math.atan2(-(РУЧЕЙ_НИЗ.getX() - РУЧЕЙ_ВЕРХ.getX()), РУЧЕЙ_НИЗ.getZ() - РУЧЕЙ_ВЕРХ.getZ()));
      Порт26.teleportTo(с.ты, мир, РУЧЕЙ_ВЕРХ.getX() + 0.5, РУЧЕЙ_ВЕРХ.getY(), РУЧЕЙ_ВЕРХ.getZ() + 0.5, поворот, 25.0F);
      с.ты.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400, 0, false, false));
      б.teleportTo(РУЧЕЙ_НИЗ.getX() + 0.5, РУЧЕЙ_НИЗ.getY(), РУЧЕЙ_НИЗ.getZ() + 0.5);
      б.setDeltaMovement(Vec3.ZERO);
      б.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", true);
   }

   private static void зверь(BoryaEntity б, EntityType<? extends Mob> вид, int dx, int dz) {
      ServerLevel мир = (ServerLevel)б.level();
      Mob м = вид.create(мир, EntitySpawnReason.COMMAND);
      int x = б.getBlockX() + dx;
      int z = б.getBlockZ() + dz;
      м.snapTo(x + 0.5, земля(мир, x, z), z + 0.5, 0.0F, 0.0F);
      м.setPersistenceRequired();
      мир.addFreshEntity(м);
   }

   private static Consumer<BoryaEntity> послеКнопки(int тиков, Consumer<BoryaEntity> что) {
      return new Consumer<BoryaEntity>() {
         public void accept(BoryaEntity б) {
            if (б.isAlive()) {
               if (б.домойПоКнопке()) {
                  Проверка.через(тиков, что);
               } else {
                  Проверка.через(5, this);
               }
            }
         }
      };
   }

   private static void тыВпереди(BoryaEntity б) {
      ServerLevel мир = (ServerLevel)б.level();
      HomeMemory.Дом дом = б.дом().дом();
      ServerPlayer ты = мир.getServer().getPlayerList().getPlayers().stream().findFirst().orElse(null);
      if (дом != null && ты != null && б.домойПоКнопке()) {
         double dx = дом.x() - б.getX();
         double dz = дом.z() - б.getZ();
         double до = Math.hypot(dx, dz);
         if (!(до < 40.0)) {
            int x = (int)Math.floor(б.getX() + dx / до * 30.0);
            int z = (int)Math.floor(б.getZ() + dz / до * 30.0);

            label41:
            for (int r = 0; r <= 6; r++) {
               for (int ax = -r; ax <= r; ax++) {
                  for (int az = -r; az <= r; az++) {
                     мир.getChunk(x + ax >> 4, z + az >> 4);
                     BlockPos к = new BlockPos(x + ax, земля(мир, x + ax, z + az), z + az);
                     if (мир.getFluidState(к).isEmpty() && мир.getFluidState(к.below()).isEmpty()) {
                        x += ax;
                        z += az;
                        break label41;
                     }
                  }
               }
            }

            float поворот = (float)Math.toDegrees(Math.atan2(-(б.getX() - (x + 0.5)), б.getZ() - (z + 0.5)));
            Порт26.teleportTo(ты, мир, x + 0.5, земля(мир, x, z), z + 0.5, поворот, 0.0F);
         }
      }
   }

   private static void когдаУшёл(BoryaEntity б) {
      if (б.isAlive()) {
         ServerPlayer ты = ((ServerLevel)б.level()).getServer().getPlayerList().getPlayers().stream().findFirst().orElse(null);
         if (б.домойПоКнопке() && ты != null && б.distanceTo(ты) > 65.0) {
            тыВпереди(б);
         } else {
            Проверка.через(10, ПроверкаДомИд::когдаУшёл);
         }
      }
   }

   private static void ждатьОкно(BoryaEntity б) {
      if (б.isAlive()) {
         if (!Teleport.окноОткрыто(б)) {
            Проверка.через(5, ПроверкаДомИд::ждатьОкно);
         } else {
            Проверка.через(40, кто -> {
               ServerLevel мир = (ServerLevel)кто.level();
               int x = 4575;
               кто.teleportTo(x + 0.5, земля(мир, x, -3100), -3099.5);
               загон(кто);
               кто.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", true);
            });
         }
      }
   }

   private static void бьёт(BoryaEntity б) {
      ServerLevel мир = (ServerLevel)б.level();
      Mob з = EntityTypes.ZOMBIE.create(мир, EntitySpawnReason.COMMAND);
      int x = б.getBlockX() - 2;
      int z = б.getBlockZ();
      з.snapTo(x + 0.5, земля(мир, x, z), z + 0.5, 0.0F, 0.0F);
      з.setPersistenceRequired();
      мир.addFreshEntity(з);
      б.hurt(б.damageSources().mobAttack(з), 2.0F);
   }

   private static void вооружить(BoryaEntity б) {
      б.bag().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
      б.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
      б.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
      б.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
      б.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
   }

   private static void вПруд(BoryaEntity б) {
      ServerLevel мир = (ServerLevel)б.level();
      int bx = б.getBlockX();
      int bz = б.getBlockZ();
      int y = земля(мир, bx, bz + 5);
      BlockPos ц = new BlockPos(bx, y, bz + 5);
      пруд = ц;

      for (int dx = -4; dx <= 4; dx++) {
         for (int dz = -4; dz <= 4; dz++) {
            for (int dy = -2; dy <= 3; dy++) {
               мир.setBlock(ц.offset(dx, dy, dz), dy < 0 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }

      Mob первый = null;

      for (int dx : new int[]{-1, 1}) {
         Mob м = EntityTypes.ZOMBIE.create(мир, EntitySpawnReason.COMMAND);
         int x = bx + dx;
         int z = bz - 2;
         м.snapTo(x + 0.5, земля(мир, x, z), z + 0.5, 0.0F, 0.0F);
         м.setPersistenceRequired();
         мир.addFreshEntity(м);
         первый = первый == null ? м : первый;
      }

      б.teleportTo(bx + 0.5, y - 1, bz + 2.5);
      б.hurt(б.damageSources().mobAttack(первый), 3.0F);
   }

   private static void дождь(BoryaEntity б) {
      MinecraftServer сервер = б.level().getServer();
      Порт26.setWeatherParameters(сервер.overworld(), 0, 24000, true, false);
      Проверка.погодаТебе(сервер, true);
   }

   private static void вЯме(BoryaEntity б) {
      ServerLevel мир = (ServerLevel)б.level();
      мир.setBlock(ЯМА_БЛОК, Blocks.COBBLESTONE.defaultBlockState(), 3);
      б.постройка().положил(ЯМА_БЛОК);
      б.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
      б.teleportTo(ЯМА_БЛОК.getX() + 0.5, ЯМА_БЛОК.getY() + 1.0, ЯМА_БЛОК.getZ() + 0.5);
      б.домой();
   }
}
