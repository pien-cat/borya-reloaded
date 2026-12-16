package net.donila.friend.debug;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.Wood;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelPick;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

final class ПроверкаДерево {
   static final BlockPos ДОМ = new BlockPos(4505, 0, -3052);
   static final int R = 3;
   static final int[][] РОЩА = new int[][]{
      {4478, -3058}, {4484, -3058}, {4490, -3058}, {4478, -3052}, {4484, -3052}, {4490, -3052}, {4478, -3046}, {4484, -3046}, {4490, -3046}
   };
   static final int У_РОЩИ_X = 4497;
   static final int У_РОЩИ_Z = -3052;
   static final int ПОЛЕ_X = 4498;
   static final int ПОЛЕ_Z = -3041;
   static final int ТОПОР_X = 4491;
   static final int ТОПОР_Z = -3010;
   private static final String[][] НАВЫКИ = new String[][]{
      {"borya", "\u0434\u043e\u0431\u044b\u0447\u0430"}, {"borya", "\u04381"}, {"fight", "\u043c1"}, {"mine", "\u043a1"}
   };
   private static final String[][] ВЫШЕ = new String[][]{
      {"borya", "\u04382"},
      {"borya", "\u04383"},
      {"borya", "\u04384"},
      {"borya", "\u04385"},
      {"fight", "\u043c2"},
      {"fight", "\u043c3"},
      {"fight", "\u043c4"},
      {"fight", "\u043c5"},
      {"mine", "\u043a2"},
      {"mine", "\u043a3"},
      {"mine", "\u043a4"},
      {"mine", "\u043a5"}
   };
   static final List<Проверка.Пункт> ПУНКТЫ = List.of(
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u0434\u043e\u043c\u0430 \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430",
         "\u0422\u044b \u0432 \u0434\u043e\u043c\u0438\u043a\u0435 \u0443 \u0432\u0445\u043e\u0434\u0430. \u0411\u043e\u0440\u044f \u0441\u043f\u0440\u043e\u0441\u0438\u0442, \u0433\u0434\u0435 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442\u044c \u0432\u0435\u0440\u0441\u0442\u0430\u043a: \u043d\u0430\u0436\u043c\u0438 R \u0438 \u043d\u0430\u0432\u0435\u0434\u0438 \u043d\u0430 \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb. \u041f\u043e\u0442\u043e\u043c \u00ab\u0421\u0442\u0430\u0432\u044c \u0433\u0434\u0435 \u0445\u043e\u0447\u0435\u0448\u044c\u00bb \u0438 \u0441\u043d\u043e\u0432\u0430 R.",
         "\u041d\u0430 \u0432\u043e\u043f\u0440\u043e\u0441\u0435 \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u0438 \u043f\u0440\u043e\u0441\u044c\u0431\u044b \u0432 \u00ab\u041f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u044c\u2026\u00bb \u0441\u0435\u0440\u044b\u0435: \u00ab\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u043e\u0442\u0432\u0435\u0442\u044c \u0411\u043e\u0440\u0435\u00bb. \u00ab\u0421\u0435\u0439\u0447\u0430\u0441 \u043f\u043e\u043a\u0430\u0436\u0443\u00bb \u0438 \u00ab\u0421\u0442\u0430\u0432\u044c \u0433\u0434\u0435 \u0445\u043e\u0447\u0435\u0448\u044c\u00bb \u043e\u0431\u044b\u0447\u043d\u044b\u0435. \u041e\u0442\u0432\u0435\u0442\u0438\u043b: \u043a\u043d\u043e\u043f\u043a\u0438 \u0441\u0440\u0430\u0437\u0443 \u0441\u043d\u043e\u0432\u0430 \u043e\u0431\u044b\u0447\u043d\u044b\u0435, \u0445\u043e\u0442\u044c \u043e\u043d \u0435\u0449\u0451 \u0433\u043b\u044f\u0434\u0438\u0442 \u043d\u0430 \u0442\u0435\u0431\u044f.",
         с -> дома(основа(с, true, 0), 8, true)
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u0432\u0435\u0440\u0441\u0442\u0430\u043a, \u00ab\u0421\u0435\u0439\u0447\u0430\u0441 \u043f\u043e\u043a\u0430\u0436\u0443\u00bb",
         "\u0422\u044b \u0432 \u0434\u043e\u043c\u0438\u043a\u0435 \u0443 \u0432\u0445\u043e\u0434\u0430. \u0411\u043e\u0440\u044f \u0441\u043f\u0440\u043e\u0441\u0438\u0442, \u0433\u0434\u0435 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442\u044c \u0432\u0435\u0440\u0441\u0442\u0430\u043a: R, \u00ab\u0421\u0435\u0439\u0447\u0430\u0441 \u043f\u043e\u043a\u0430\u0436\u0443\u00bb, \u0441\u043d\u043e\u0432\u0430 R. \u041f\u043e\u0442\u043e\u043c \u0449\u0451\u043b\u043a\u043d\u0438 \u043f\u0440\u0430\u0432\u043e\u0439 \u043f\u043e \u043f\u043e\u043b\u0443 \u0443 \u0441\u0442\u0435\u043d\u044b \u043d\u0430\u043f\u0440\u043e\u0442\u0438\u0432 \u0432\u0445\u043e\u0434\u0430 \u0438 \u0441\u043d\u043e\u0432\u0430 R.",
         "\u0421\u0440\u0430\u0437\u0443 \u043f\u043e\u0441\u043b\u0435 \u00ab\u0421\u0435\u0439\u0447\u0430\u0441 \u043f\u043e\u043a\u0430\u0436\u0443\u00bb \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u0438 \u043f\u0440\u043e\u0441\u044c\u0431\u044b \u0432 \u00ab\u041f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u044c\u2026\u00bb \u0441\u0435\u0440\u044b\u0435: \u00ab\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u043f\u043e\u043a\u0430\u0436\u0438 \u043c\u0435\u0441\u0442\u043e\u00bb. \u0429\u0451\u043b\u043a\u043d\u0443\u043b: \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u0432\u0441\u0442\u0430\u0451\u0442 \u0442\u0430\u043c, \u043a\u043d\u043e\u043f\u043a\u0438 \u0441\u043d\u043e\u0432\u0430 \u043e\u0431\u044b\u0447\u043d\u044b\u0435.",
         с -> дома(основа(с, true, 0), 8, true)
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u0442\u043e\u043f\u043e\u0440 \u0432 \u043b\u0435\u0441\u0443",
         "\u0421\u0446\u0435\u043d\u0430 \u0441\u0430\u043c\u0430 \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u043b\u0430 \u00ab\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430\u00bb. \u0423 \u0411\u043e\u0440\u0438 \u043d\u0435\u0442 \u0442\u043e\u043f\u043e\u0440\u0430. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0422\u043e\u043f\u043e\u0440 \u043d\u0435 \u043f\u0440\u043e\u0441\u0438\u0442. \u0420\u0443\u0431\u0438\u0442 \u0440\u0443\u043a\u0430\u043c\u0438 3 \u0431\u0440\u0435\u0432\u043d\u0430, \u0441\u0442\u0430\u0432\u0438\u0442 \u0440\u044f\u0434\u043e\u043c \u0432\u0435\u0440\u0441\u0442\u0430\u043a, \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u043f\u0440\u043e \u0442\u043e\u043f\u043e\u0440, \u0441\u0442\u0443\u0447\u0438\u0442, \u0442\u043e\u043f\u043e\u0440 \u0432 \u043b\u0430\u043f\u0435, \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u0437\u0430\u0431\u0438\u0440\u0430\u0435\u0442. \u0414\u0430\u043b\u044c\u0448\u0435 \u0440\u0443\u0431\u0438\u0442 \u0442\u043e\u043f\u043e\u0440\u043e\u043c \u0438 \u043d\u0435\u0441\u0451\u0442 \u0442\u0435\u0431\u0435 16 \u0431\u0440\u0451\u0432\u0435\u043d.",
         с -> уРощи(основа(с, true, 2), безТопора())
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u00ab\u0420\u0443\u0431\u0438 \u0440\u0443\u043a\u0430\u043c\u0438\u00bb",
         "\u0421\u0446\u0435\u043d\u0430 \u0441\u0430\u043c\u0430 \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u043b\u0430 \u00ab\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430\u00bb. \u0411\u043e\u0440\u044f \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u0442 \u0442\u043e\u043f\u043e\u0440: R, \u00ab\u0420\u0443\u0431\u0438 \u0440\u0443\u043a\u0430\u043c\u0438\u00bb.",
         "\u041e\u0442\u0432\u0435\u0447\u0430\u0435\u0442 \u043f\u043e-\u043d\u043e\u0432\u043e\u043c\u0443, \u0447\u0442\u043e \u0441\u0434\u0435\u043b\u0430\u0435\u0442 \u0442\u043e\u043f\u043e\u0440 \u0441\u0430\u043c. \u0420\u0443\u0431\u0438\u0442 \u0440\u0443\u043a\u0430\u043c\u0438 3 \u0431\u0440\u0435\u0432\u043d\u0430, \u0434\u0435\u043b\u0430\u0435\u0442 \u0442\u043e\u043f\u043e\u0440 \u0443 \u0432\u0435\u0440\u0441\u0442\u0430\u043a\u0430, \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u0437\u0430\u0431\u0438\u0440\u0430\u0435\u0442, \u0440\u0443\u0431\u0438\u0442 \u0442\u043e\u043f\u043e\u0440\u043e\u043c.",
         с -> уРощи(основа(с, true, 1), безТопора())
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u0431\u0435\u0437 \u043d\u0430\u0432\u044b\u043a\u0430 \u043f\u0440\u043e\u0441\u0438\u0442 \u0442\u043e\u043f\u043e\u0440",
         "\u041d\u0430\u0432\u044b\u043a\u0430 \u00ab\u0414\u043e\u0431\u044b\u0447\u0430\u00bb \u043d\u0435\u0442. \u0421\u0446\u0435\u043d\u0430 \u0441\u0430\u043c\u0430 \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u043b\u0430 \u00ab\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430\u00bb. \u0411\u043e\u0440\u044f \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u0442 \u0442\u043e\u043f\u043e\u0440: R, \u00ab\u0420\u0443\u0431\u0438 \u0440\u0443\u043a\u0430\u043c\u0438\u00bb.",
         "\u041a\u0430\u043a \u0440\u0430\u043d\u044c\u0448\u0435: \u0441\u0442\u0430\u0440\u0430\u044f \u0444\u0440\u0430\u0437\u0430 \u00ab\u0440\u0443\u043a\u0430\u043c\u0438 \u0442\u0430\u043a \u0440\u0443\u043a\u0430\u043c\u0438\u00bb, \u0440\u0443\u0431\u0438\u0442 \u0440\u0443\u043a\u0430\u043c\u0438, \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u043d\u0435 \u0441\u0442\u0430\u0432\u0438\u0442, \u0442\u043e\u043f\u043e\u0440 \u043d\u0435 \u0434\u0435\u043b\u0430\u0435\u0442.",
         с -> уРощи(основа(с, false, 0), безТопора())
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u043f\u043e\u0445\u043e\u0434 \u0437\u0430 \u0434\u0435\u0440\u0435\u0432\u043e\u043c \u0441\u0435\u0431\u0435",
         "\u0422\u044b \u0443 \u0434\u043e\u043c\u0438\u043a\u0430, \u0443 \u0437\u0430\u043f\u0430\u0434\u043d\u043e\u0433\u043e \u043e\u043a\u043d\u0430. \u041e\u0442\u043a\u0440\u043e\u0439 H. \u041a\u043e\u0433\u0434\u0430 \u0432\u0435\u0440\u043d\u0451\u0442\u0441\u044f \u0438 \u0441\u043f\u0440\u043e\u0441\u0438\u0442 \u043f\u0440\u043e \u0432\u0435\u0440\u0441\u0442\u0430\u043a: R, \u00ab\u0421\u0442\u0430\u0432\u044c \u0433\u0434\u0435 \u0445\u043e\u0447\u0435\u0448\u044c\u00bb.",
         "\u0427\u0435\u0440\u0435\u0437 \u0441\u0435\u043a\u0443\u043d\u0434\u0443-\u0434\u0432\u0435 \u0431\u0435\u0436\u0438\u0442 \u043a \u0440\u043e\u0449\u0435 \u0438 \u0443\u0436\u0435 \u043d\u0430 \u0431\u0435\u0433\u0443 \u0433\u043e\u0432\u043e\u0440\u0438\u0442, \u0447\u0442\u043e \u0441\u0445\u043e\u0434\u0438\u0442 \u0437\u0430 \u0434\u0435\u0440\u0435\u0432\u043e\u043c: \u043d\u0435 \u0432\u0441\u0442\u0430\u0451\u0442, \u043a \u0442\u0435\u0431\u0435 \u043d\u0435 \u043e\u0431\u043e\u0440\u0430\u0447\u0438\u0432\u0430\u0435\u0442\u0441\u044f. \u0412 H \u00ab\u0420\u0443\u0431\u0438\u0442 \u0441\u0435\u0431\u0435 \u0434\u0435\u0440\u0435\u0432\u043e\u00bb. \u0412 \u0440\u043e\u0449\u0435 \u0434\u0435\u043b\u0430\u0435\u0442 \u0442\u043e\u043f\u043e\u0440, \u0440\u0443\u0431\u0438\u0442, \u043d\u0435\u0441\u0451\u0442 \u0434\u043e\u043c\u043e\u0439 \u0438 \u0442\u0430\u043c \u0434\u0435\u043b\u0430\u0435\u0442 \u043e\u0441\u0442\u0430\u043b\u044c\u043d\u043e\u0435.",
         с -> дома(основа(с, true, 0), 0, false)
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u0442\u044b \u043a\u0438\u043d\u0443\u043b \u0434\u0435\u0440\u0435\u0432\u043e",
         "\u0422\u044b \u0432 \u0434\u043e\u043c\u0438\u043a\u0435 \u0443 \u0432\u0445\u043e\u0434\u0430, \u0432 \u0440\u0443\u043a\u0435 20 \u0431\u0440\u0451\u0432\u0435\u043d. \u041a\u0430\u043a \u0442\u043e\u043b\u044c\u043a\u043e \u0411\u043e\u0440\u044f \u0441\u043a\u0430\u0436\u0435\u0442, \u0447\u0442\u043e \u0438\u0434\u0451\u0442 \u0437\u0430 \u0434\u0435\u0440\u0435\u0432\u043e\u043c, \u043a\u0438\u043d\u044c \u0435\u043c\u0443 \u0432\u0441\u0435 \u0431\u0440\u0451\u0432\u043d\u0430 (Ctrl+Q).",
         "\u041f\u043e\u0434\u043d\u0438\u043c\u0430\u0435\u0442, \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0441\u043f\u0430\u0441\u0438\u0431\u043e \u0438 \u0432 \u0440\u043e\u0449\u0443 \u043d\u0435 \u0438\u0434\u0451\u0442: \u0434\u0435\u043b\u0430\u0435\u0442 \u0432\u0435\u0449\u0438 \u0434\u043e\u043c\u0430 \u0438\u0437 \u0442\u0432\u043e\u0438\u0445 \u0431\u0440\u0451\u0432\u0435\u043d. \u00ab\u0421\u0434\u0435\u043b\u0430\u043b \u2026\u00bb \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u043f\u0440\u043e \u0442\u0443 \u0432\u0435\u0449\u044c, \u0447\u0442\u043e \u0434\u0435\u0440\u0436\u0438\u0442 \u0432 \u043b\u0430\u043f\u0435, \u0438 \u0434\u0435\u0440\u0436\u0438\u0442 \u0435\u0451, \u043f\u043e\u043a\u0430 \u043d\u0435 \u0434\u043e\u0433\u043e\u0432\u043e\u0440\u0438\u0442.",
         с -> дома(основа(с, true, 0), 0, true).через(1, б -> с.ты.getInventory().setItem(с.ты.getInventory().getSelectedSlot(), new ItemStack(Items.OAK_LOG, 20)))
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u043f\u043e\u0441\u043b\u0435 \u0442\u0432\u043e\u0438\u0445 \u0440\u0443\u0431\u0438\u0442 \u0441\u0435\u0431\u0435",
         "\u0423 \u0411\u043e\u0440\u0438 \u0434\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u044b\u0439 \u0442\u043e\u043f\u043e\u0440, \u0434\u0440\u0443\u0433\u0438\u0445 \u0432\u0435\u0449\u0435\u0439 \u043d\u0435\u0442, \u0434\u043e\u043c \u0440\u044f\u0434\u043e\u043c. \u0421\u0446\u0435\u043d\u0430 \u0441\u0430\u043c\u0430 \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u043b\u0430 \u00ab\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430\u00bb. \u041e\u0442\u043a\u0440\u043e\u0439 H.",
         "\u0420\u0443\u0431\u0438\u0442 \u0442\u0435\u0431\u0435 16 \u0431\u0440\u0451\u0432\u0435\u043d. \u041f\u043e\u0442\u043e\u043c \u0432 H \u00ab\u0420\u0443\u0431\u0438\u0442 \u0441\u0435\u0431\u0435 \u0434\u0435\u0440\u0435\u0432\u043e\u00bb: \u0440\u0443\u0431\u0438\u0442 \u0435\u0449\u0451 \u0441\u0435\u0431\u0435. \u041d\u0435\u0441\u0451\u0442 \u0442\u0435\u0431\u0435 \u0442\u043e\u043b\u044c\u043a\u043e \u0442\u0432\u043e\u0438, \u0441\u0432\u043e\u0438 \u043e\u0441\u0442\u0430\u0432\u043b\u044f\u0435\u0442.",
         с -> {
            дома(основа(с, true, 0), 0, false);
            с.наМесте(new BlockPos(4497, земля(с.мир, 4497, -3052), -3052), 90.0F);
            BlockPos кровать = new BlockPos(ДОМ.getX() - 2, рельеф(с.мир, ДОМ.getX(), ДОМ.getZ()), ДОМ.getZ() - 2);
            с.потом(б -> {
               мешок(б, вещь(Items.WOODEN_AXE));
               поставить(б, 4495, -3051);
               б.кровать().назначить(б, кровать);
               попросить(с);
            });
         }
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u0431\u0435\u0437 \u0434\u043e\u043c\u0430, \u043f\u0440\u0438 \u0442\u0435\u0431\u0435",
         "\u0414\u043e\u043c\u0430 \u043d\u0435\u0442. \u0423 \u0411\u043e\u0440\u0438 \u0432 \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u0435 8 \u0431\u0440\u0451\u0432\u0435\u043d, \u0432\u0435\u0449\u0435\u0439 \u043d\u0435\u0442. \u0421\u0442\u043e\u0439 \u0440\u044f\u0434\u043e\u043c.",
         "\u0421\u0442\u0430\u0432\u0438\u0442 \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u0440\u044f\u0434\u043e\u043c \u0441 \u0441\u043e\u0431\u043e\u0439, \u0434\u0435\u043b\u0430\u0435\u0442 \u0432\u0435\u0449\u0438, \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u0437\u0430\u0431\u0438\u0440\u0430\u0435\u0442 \u0441 \u0441\u043e\u0431\u043e\u0439.",
         с -> {
            основа(с, true, 0);
            int y = земля(с.мир, 4498, -3041);
            с.наМесте(new BlockPos(4498, y, -3041), 90.0F);
            с.потом(б -> {
               мешок(б, new ItemStack(Items.OAK_LOG, 8));
               поставить(б, 4495, -3041);
            });
         }
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u0440\u0443\u0431\u0438\u043b \u0441\u0435\u0431\u0435, \u0442\u044b \u00ab\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430\u00bb",
         "\u041e\u0442\u043a\u0440\u043e\u0439 H. \u041a\u043e\u0433\u0434\u0430 \u0432 H \u00ab\u0420\u0443\u0431\u0438\u0442 \u0441\u0435\u0431\u0435 \u0434\u0435\u0440\u0435\u0432\u043e\u00bb \u0438 \u043e\u043d \u0441\u0440\u0443\u0431\u0438\u0442 \u043f\u0430\u0440\u0443 \u0431\u0440\u0451\u0432\u0435\u043d: R, \u00ab\u041f\u043e\u043f\u0440\u043e\u0441\u0438\u0442\u044c\u2026\u00bb, \u00ab\u0414\u043e\u0431\u0443\u0434\u044c \u0434\u0435\u0440\u0435\u0432\u0430\u00bb.",
         "\u041d\u0435 \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u00ab\u044f \u0438 \u0442\u0430\u043a \u0440\u0443\u0431\u043b\u044e\u00bb. \u0412 H \u00ab\u0420\u0443\u0431\u0438\u0442 \u0434\u0435\u0440\u0435\u0432\u043e \u0434\u043b\u044f \u0442\u0435\u0431\u044f\u00bb. \u041d\u0435\u0441\u0451\u0442 \u0442\u0435\u0431\u0435 16 \u0431\u0440\u0451\u0432\u0435\u043d, \u0441\u0432\u043e\u0438 \u043e\u0441\u0442\u0430\u0432\u043b\u044f\u0435\u0442.",
         с -> дома(основа(с, true, 0), 0, false)
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u0440\u0443\u0431\u0438\u043b \u0441\u0435\u0431\u0435, \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb",
         "\u041e\u0442\u043a\u0440\u043e\u0439 H. \u041a\u043e\u0433\u0434\u0430 \u0432 H \u00ab\u0420\u0443\u0431\u0438\u0442 \u0441\u0435\u0431\u0435 \u0434\u0435\u0440\u0435\u0432\u043e\u00bb: R, \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb, \u0438 \u043e\u0442\u043e\u0439\u0434\u0438 \u043e\u0442 \u0440\u043e\u0449\u0438.",
         "\u0421\u0440\u0430\u0437\u0443 \u0431\u0440\u043e\u0441\u0430\u0435\u0442 \u0440\u0443\u0431\u0438\u0442\u044c \u0438 \u0438\u0434\u0451\u0442 \u0437\u0430 \u0442\u043e\u0431\u043e\u0439. \u0411\u0440\u0451\u0432\u043d\u0430, \u0447\u0442\u043e \u0443\u0441\u043f\u0435\u043b, \u043e\u0441\u0442\u0430\u044e\u0442\u0441\u044f \u0443 \u043d\u0435\u0433\u043e.",
         с -> дома(основа(с, true, 0), 0, false)
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u0431\u0435\u0437 \u043d\u0430\u0432\u044b\u043a\u0430 \u0434\u043e\u043c\u0430",
         "\u041d\u0430\u0432\u044b\u043a\u0430 \u00ab\u0414\u043e\u0431\u044b\u0447\u0430\u00bb \u043d\u0435\u0442. \u0422\u044b \u0432 \u0434\u043e\u043c\u0438\u043a\u0435 \u0443 \u0432\u0445\u043e\u0434\u0430, \u0432 \u0441\u0443\u043d\u0434\u0443\u043a\u0435 8 \u0431\u0440\u0451\u0432\u0435\u043d. \u041e\u0442\u043a\u0440\u043e\u0439 H \u0438 \u043f\u043e\u0441\u0442\u043e\u0439 20 \u0441\u0435\u043a\u0443\u043d\u0434.",
         "\u0412 H \u0432 \u00ab\u0415\u043c\u0443 \u043d\u0443\u0436\u043d\u043e\u00bb \u043f\u044f\u0442\u044c \u0437\u043d\u0430\u0447\u043a\u043e\u0432: \u043c\u0435\u0447, \u043a\u0438\u0440\u043a\u0430, \u0442\u043e\u043f\u043e\u0440, \u043b\u043e\u043f\u0430\u0442\u0430, \u043c\u043e\u0442\u044b\u0433\u0430. \u0421\u0430\u043c \u043d\u0438\u0447\u0435\u0433\u043e \u043d\u0435 \u0434\u0435\u043b\u0430\u0435\u0442: \u0431\u0440\u0451\u0432\u043d\u0430 \u043d\u0435 \u0431\u0435\u0440\u0451\u0442, \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u043d\u0435 \u0441\u0442\u0430\u0432\u0438\u0442.",
         с -> дома(основа(с, false, 0), 8, true)
      ),
      new Проверка.Пункт(
         "\u0414\u043e\u0431\u044b\u0447\u0430: \u0442\u043e\u043f\u043e\u0440 \u0432 \u043f\u043e\u043b\u0435, \u043f\u043e\u0442\u043e\u043c \u043a \u0440\u043e\u0449\u0435",
         "\u0422\u044b \u0432 \u043f\u043e\u043b\u0435, \u0411\u043e\u0440\u044f \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439, \u0437\u0430 \u043d\u0438\u043c \u0432\u0434\u0430\u043b\u0438 \u0440\u043e\u0449\u0430. \u0423 \u043d\u0435\u0433\u043e 3 \u0431\u0440\u0435\u0432\u043d\u0430 \u0438 \u043d\u0435\u0442 \u0438\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442\u043e\u0432. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0421\u0442\u0430\u0432\u0438\u0442 \u0432\u0435\u0440\u0441\u0442\u0430\u043a, \u0434\u0435\u043b\u0430\u0435\u0442 \u0442\u043e\u043f\u043e\u0440, \u043f\u043e\u043a\u0430\u0437\u044b\u0432\u0430\u0435\u0442 \u0435\u0433\u043e \u0432 \u043b\u0430\u043f\u0435. \u041f\u043e\u0442\u043e\u043c \u0431\u0435\u0436\u0438\u0442 \u043e\u0442 \u0442\u0435\u0431\u044f \u043a \u0440\u043e\u0449\u0435: \u0442\u044b \u0432\u0438\u0434\u0438\u0448\u044c \u0435\u0433\u043e \u0441\u043f\u0438\u043d\u0443, \u043e\u043d \u0441\u043c\u043e\u0442\u0440\u0438\u0442 \u043d\u0430 \u0434\u043e\u0440\u043e\u0433\u0443. \u041b\u0438\u0446\u043e\u043c \u043a \u0442\u0435\u0431\u0435 \u043d\u0435 \u0431\u0435\u0436\u0438\u0442, \u0433\u043e\u043b\u043e\u0432\u0443 \u043d\u0430\u0437\u0430\u0434 \u043d\u0435 \u0434\u0435\u0440\u0436\u0438\u0442, \u043d\u0430 \u043f\u0440\u044b\u0436\u043a\u0430\u0445 \u0435\u0433\u043e \u043d\u0435 \u0440\u0430\u0437\u0432\u043e\u0440\u0430\u0447\u0438\u0432\u0430\u0435\u0442.",
         с -> {
            дома(основа(с, true, 0), 0, false);
            с.наМесте(new BlockPos(4491, земля(с.мир, 4491, -3006), -3006), 180.0F);
            BlockPos кровать = new BlockPos(ДОМ.getX() - 2, рельеф(с.мир, ДОМ.getX(), ДОМ.getZ()), ДОМ.getZ() - 2);
            с.потом(б -> {
               мешок(б, new ItemStack(Items.OAK_LOG, 3));
               поставить(б, 4491, -3010);
               б.кровать().назначить(б, кровать);
            });
         }
      ),
      new Проверка.Пункт(
         "\u0411\u0435\u0437 \u043a\u043d\u043e\u043f\u043a\u0438: \u043d\u0430 \u0431\u0435\u0433\u0443 \u0411\u043e\u0440\u044e \u043a \u0442\u0435\u0431\u0435 \u043d\u0435 \u043f\u0435\u0440\u0435\u043d\u043e\u0441\u0438\u0442",
         "\u0420\u043e\u0432\u043d\u043e\u0435 \u043f\u043e\u043b\u0435, \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d\u0430, \u0411\u043e\u0440\u044f \u0443 \u0442\u0435\u0431\u044f \u0437\u0430 \u0441\u043f\u0438\u043d\u043e\u0439 \u0438 \u0436\u0438\u0432\u0451\u0442 \u0441\u0430\u043c. \u0411\u0435\u0433\u0438 \u043f\u0440\u044f\u043c\u043e \u0432\u043f\u0435\u0440\u0451\u0434 \u0441 \u043f\u0440\u044b\u0436\u043a\u0430\u043c\u0438 5 \u0441\u0435\u043a\u0443\u043d\u0434 \u0438 \u043d\u0435 \u043e\u0433\u043b\u044f\u0434\u044b\u0432\u0430\u0439\u0441\u044f. \u041f\u043e\u0442\u043e\u043c \u043e\u0441\u0442\u0430\u043d\u043e\u0432\u0438\u0441\u044c \u0438 \u043e\u0433\u043b\u044f\u043d\u0438\u0441\u044c.",
         "\u0411\u043e\u0440\u044f \u0434\u0430\u043b\u0435\u043a\u043e \u043f\u043e\u0437\u0430\u0434\u0438: \u0442\u0430\u043c, \u0433\u0434\u0435 \u0431\u044b\u043b, \u0438\u043b\u0438 \u0431\u0435\u0436\u0438\u0442 \u043a \u0442\u0435\u0431\u0435 \u0441\u0430\u043c. \u0417\u0430 \u0441\u043f\u0438\u043d\u043e\u0439 \u0443 \u0442\u0435\u0431\u044f \u043e\u043d \u043d\u0435 \u043f\u043e\u044f\u0432\u0438\u043b\u0441\u044f. \u0420\u0430\u043d\u044c\u0448\u0435 \u0437\u0430 \u044d\u0442\u0438 \u0441\u0435\u043a\u0443\u043d\u0434\u044b \u0435\u0433\u043e \u0443\u0436\u0435 \u043f\u0435\u0440\u0435\u043d\u0435\u0441\u043b\u043e \u0431\u044b \u043a \u0442\u0435\u0431\u0435, \u0432 10\u201315 \u0431\u043b\u043e\u043a\u043e\u0432 \u0437\u0430 \u0441\u043f\u0438\u043d\u0443.",
         с -> {
            int x = 4712;
            int z = -3169;
            с.мир.getChunk(x >> 4, z >> 4);
            ПроверкаКирки.безСледовНаПолосе(с.мир);
            навыки(с.мир, false);
            с.наМесте(new BlockPos(x, земля(с.мир, x, z), z), -90.0F).потом(б -> {
               мешок(б);
               б.teleportTo(x - 2.5, земля(с.мир, x - 3, z), z + 0.5);
            });
         }
      )
   );

   private ПроверкаДерево() {
   }

   static void безСледов(ServerLevel мир) {
      Path файл = файлНавыков(мир);
      if (Files.exists(файл)) {
         try {
            for (String строка : Files.readAllLines(файл)) {
               String[] вк = строка.strip().split(" ");
               if (вк.length == 3 && "+".equals(вк[0])) {
                  if (!OpenSkills.открыт(вк[1], вк[2])) {
                     OpenSkills.переключить(вк[1], вк[2]);
                  }
               } else if (вк.length == 2 && OpenSkills.открыт(вк[0], вк[1])) {
                  OpenSkills.переключить(вк[0], вк[1]);
               }
            }

            Files.delete(файл);
         } catch (IOException var9) {
            McFriend.LOGGER
               .warn(
                  "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u0434\u0435\u0440\u0435\u0432\u043e: \u043d\u0430\u0432\u044b\u043a\u0438 \u043d\u0435 \u0432\u0435\u0440\u043d\u0443\u043b",
                  var9
               );
         }
      }

      Wood.кубикСтенда = 0;

      for (int кx = 279; кx <= 282; кx++) {
         for (int кz = -192; кz <= -188; кz++) {
            мир.getChunk(кx, кz);
         }
      }

      int y = рельеф(мир, ДОМ.getX(), ДОМ.getZ());

      for (int dx = -4; dx <= 4; dx++) {
         for (int dz = -4; dz <= 5; dz++) {
            BlockPos пол = new BlockPos(ДОМ.getX() + dx, y - 1, ДОМ.getZ() + dz);
            if (мир.getBlockState(пол).is(Blocks.COBBLESTONE)) {
               мир.setBlock(пол, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            }

            for (int h = 0; h <= 5; h++) {
               BlockPos где = пол.above(h + 1);
               BlockState б = мир.getBlockState(где);
               if (б.is(Blocks.OAK_PLANKS)
                  || б.is(Blocks.GLASS)
                  || б.is(Blocks.OAK_DOOR)
                  || б.is(Blocks.CHEST)
                  || б.is(Blocks.CRAFTING_TABLE)
                  || б.is(BlockTags.BEDS)) {
                  мир.setBlock(где, Blocks.AIR.defaultBlockState(), 18);
               }
            }
         }
      }

      for (BlockPos p : BlockPos.betweenClosed(4470, y - 4, -3064, 4512, y + 10, -3036)) {
         if (мир.getBlockState(p).is(Blocks.CRAFTING_TABLE)) {
            мир.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
         }
      }

      for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, new AABB(4466.0, y - 8, -3068.0, 4516.0, y + 20, -3032.0))) {
         e.discard();
      }

      int yПоля = рельеф(мир, 4491, -3010);

      for (BlockPos px : BlockPos.betweenClosed(4483, yПоля - 4, -3018, 4499, yПоля + 10, -3002)) {
         if (мир.getBlockState(px).is(Blocks.CRAFTING_TABLE)) {
            мир.setBlock(px, Blocks.AIR.defaultBlockState(), 2);
         }
      }

      for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, new AABB(4481.0, yПоля - 8, -3020.0, 4501.0, yПоля + 20, -3000.0))) {
         e.discard();
      }
   }

   private static Path файлНавыков(ServerLevel мир) {
      return мир.getServer().getWorldPath(LevelResource.ROOT).resolve("\u0434\u0435\u0440\u0435\u0432\u043e-\u043d\u0430\u0432\u044b\u043a\u0438.txt");
   }

   private static void навыки(ServerLevel мир, boolean добыча) {
      List<String> открыл = new ArrayList<>();

      for (String[] вк : НАВЫКИ) {
         boolean нужен = добыча || !"\u0434\u043e\u0431\u044b\u0447\u0430".equals(вк[1]);
         if (нужен && !OpenSkills.открыт(вк[0], вк[1])) {
            OpenSkills.открыть(вк[0], вк[1]);
            открыл.add(вк[0] + " " + вк[1]);
         } else if (!нужен && OpenSkills.открыт(вк[0], вк[1])) {
            OpenSkills.переключить(вк[0], вк[1]);
         }
      }

      for (String[] вкx : ВЫШЕ) {
         if (OpenSkills.открыт(вкx[0], вкx[1])) {
            OpenSkills.переключить(вкx[0], вкx[1]);
            открыл.add("+ " + вкx[0] + " " + вкx[1]);
         }
      }

      try {
         Files.write(файлНавыков(мир), открыл);
      } catch (IOException var8) {
         McFriend.LOGGER
            .warn(
               "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u0434\u0435\u0440\u0435\u0432\u043e: \u0441\u043f\u0438\u0441\u043e\u043a \u043d\u0430\u0432\u044b\u043a\u043e\u0432 \u043d\u0435 \u0437\u0430\u043f\u0438\u0441\u0430\u043b",
               var8
            );
      }
   }

   static int рельеф(ServerLevel мир, int x, int z) {
      return мир.getChunkSource().getGenerator().getBaseHeight(x, z, Types.OCEAN_FLOOR_WG, мир, мир.getChunkSource().randomState());
   }

   private static int земля(ServerLevel мир, int x, int z) {
      мир.getChunk(x >> 4, z >> 4);
      return мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
   }

   private static Проверка.Сцена основа(Проверка.Сцена с, boolean добыча, int кубик) {
      навыки(с.мир, добыча);
      Wood.кубикСтенда = кубик;

      for (int[] д : РОЩА) {
         с.деревоНаЗемле(д[0], д[1]);
      }

      return с;
   }

   private static void мешок(BoryaEntity б, ItemStack... вещи) {
      б.bag().clearContent();
      б.bag().setItem(35, new ItemStack(Items.DIRT, 64));
      б.bag().setItem(36, new ItemStack(Items.DIRT, 64));

      for (int i = 0; i < вещи.length; i++) {
         б.bag().setItem(i, вещи[i]);
      }

      б.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
      б.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
      б.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
   }

   private static void поставить(BoryaEntity б, int x, int z) {
      ServerLevel мир = (ServerLevel)б.level();
      б.teleportTo(x + 0.5, земля(мир, x, z), z + 0.5);
   }

   private static Проверка.Сцена дома(Проверка.Сцена с, int брёвен, boolean внутри, ItemStack... вещи) {
      ServerLevel мир = с.мир;
      int x = ДОМ.getX();
      int z = ДОМ.getZ();
      int y = рельеф(мир, x, z);
      BlockPos сундук = new BlockPos(x + 2, y, z - 2);
      Placed.ставитНачал();

      try {
         с.домик(ДОМ, 3, true);
         мир.setBlock(new BlockPos(x, y + 1, z + 3), Blocks.GLASS.defaultBlockState(), 2);
         мир.setBlock(new BlockPos(x, y, z + 3), Blocks.OAK_PLANKS.defaultBlockState(), 2);
         мир.setBlock(new BlockPos(x - 3, y + 1, z), Blocks.AIR.defaultBlockState(), 2);
         мир.setBlock(new BlockPos(x - 3, y, z), Blocks.AIR.defaultBlockState(), 2);
         BlockState кровать = Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
         мир.setBlock(new BlockPos(x - 2, y, z - 1), кровать.setValue(BedBlock.PART, BedPart.FOOT), 2);
         мир.setBlock(new BlockPos(x - 2, y, z - 2), кровать.setValue(BedBlock.PART, BedPart.HEAD), 2);
         мир.setBlock(сундук, Blocks.CHEST.defaultBlockState(), 2);
      } finally {
         Placed.ставитКончил();
      }

      Container ящик = Box.at(мир, сундук);
      if (ящик != null && брёвен > 0) {
         ящик.setItem(0, new ItemStack(Items.OAK_LOG, брёвен));
      }

      if (внутри) {
         с.наМесте(new BlockPos(x - 1, y, z + 1), -135.0F);
      } else {
         с.наМесте(new BlockPos(x - 3 - 5, земля(мир, x - 3 - 5, z), z), -90.0F);
      }

      BlockPos кроватьБори = new BlockPos(x - 2, y, z - 2);
      return с.потом(б -> {
         мешок(б, вещи);
         б.teleportTo(x + 0.5, y, z + 0.5);
         б.кровать().назначить(б, кроватьБори);
      });
   }

   private static Проверка.Сцена уРощи(Проверка.Сцена с, ItemStack... вещи) {
      int y = земля(с.мир, 4497, -3052);
      с.наМесте(new BlockPos(4497, y, -3052), 90.0F);
      return с.потом(б -> {
         мешок(б, вещи);
         поставить(б, 4495, -3051);
         попросить(с);
      });
   }

   private static void попросить(Проверка.Сцена с) {
      Wheel.выбрал(с.ты, new WheelPick("\u0434\u0435\u0440\u0435\u0432\u043e", Long.MIN_VALUE));
   }

   private static ItemStack вещь(Item что) {
      return new ItemStack(что);
   }

   private static ItemStack[] безТопора() {
      return new ItemStack[]{вещь(Items.WOODEN_PICKAXE), вещь(Items.WOODEN_SHOVEL), вещь(Items.WOODEN_HOE), вещь(Items.WOODEN_SWORD)};
   }
}
