package net.donila.friend.debug;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.КопаетКамень;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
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

final class ПроверкаКамень {
   static final BlockPos ДОМ = ПроверкаДерево.ДОМ;
   static final int R = 3;
   static final int ПОЛЕ_X = 4491;
   static final int ПОЛЕ_Z = -3002;
   private static final Map<BlockPos, BlockState> ВЫКОПАЛ = new LinkedHashMap<>();
   private static final String[][] ВСЕ = new String[][]{
      {"borya", "\u0434\u043e\u0431\u044b\u0447\u0430"},
      {"borya", "\u04381"},
      {"borya", "\u04382"},
      {"fight", "\u043c1"},
      {"fight", "\u043c2"},
      {"mine", "\u043a1"},
      {"mine", "\u043a2"},
      {"mine", "\u043a3"},
      {"mine", "\u043a4"},
      {"mine", "\u043a5"}
   };
   static final List<Проверка.Пункт> ПУНКТЫ = List.of(
      new Проверка.Пункт(
         "\u041a\u0430\u043c\u0435\u043d\u044c: \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430",
         "\u0422\u044b \u0432 \u0434\u043e\u043c\u0438\u043a\u0435 \u0443 \u0432\u0445\u043e\u0434\u0430. \u041e\u0442\u043a\u0440\u043e\u0439 H. \u0412\u0441\u0435 \u043d\u0430\u0432\u044b\u043a\u0438 \u043d\u0430 \u043a\u0430\u043c\u0435\u043d\u043d\u044b\u0435 \u043e\u0442\u043a\u0440\u044b\u0442\u044b, \u0443 \u0411\u043e\u0440\u0438 \u0432\u0441\u0435 \u043f\u044f\u0442\u044c \u0434\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u044b\u0445, \u0432 \u0441\u0443\u043d\u0434\u0443\u043a\u0435 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0412 H \u00ab\u0411\u0435\u0440\u0451\u0442 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430\u00bb, \u043f\u043e\u0442\u043e\u043c \u0443 \u0432\u0435\u0440\u0441\u0442\u0430\u043a\u0430 \u0434\u0435\u043b\u0430\u0435\u0442 \u043a\u0430\u043c\u0435\u043d\u043d\u044b\u0435 \u043c\u0435\u0447, \u043a\u0438\u0440\u043a\u0443, \u0442\u043e\u043f\u043e\u0440, \u043b\u043e\u043f\u0430\u0442\u0443, \u043c\u043e\u0442\u044b\u0433\u0443, \u0432 H \u0437\u043d\u0430\u0447\u043e\u043a \u043a\u0430\u043c\u0435\u043d\u043d\u043e\u0439 \u0432\u0435\u0449\u0438. \u00ab\u0421\u0434\u0435\u043b\u0430\u043b\u00bb \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u043e\u0434\u0438\u043d \u0440\u0430\u0437. \u0414\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u044b\u0435 \u043e\u0441\u0442\u0430\u044e\u0442\u0441\u044f \u0443 \u043d\u0435\u0433\u043e \u0432 \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u0435, \u0432 \u0437\u0430\u043f\u0430\u0441\u043d\u044b\u0445 \u044f\u0447\u0435\u0439\u043a\u0430\u0445.",
         с -> дома(
            основа(с, "\u0434\u043e\u0431\u044b\u0447\u0430", "\u04381", "\u04382", "\u043c1", "\u043c2", "\u043a1", "\u043a2"),
            8,
            16,
            вещь(Items.WOODEN_SWORD),
            вещь(Items.WOODEN_PICKAXE),
            вещь(Items.WOODEN_AXE),
            вещь(Items.WOODEN_SHOVEL),
            вещь(Items.WOODEN_HOE)
         )
      ),
      new Проверка.Пункт(
         "\u041a\u0430\u043c\u0435\u043d\u044c: \u0438\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442\u044b \u0435\u0441\u0442\u044c, \u043a\u0438\u0440\u043a\u0438 \u0438 \u0431\u043e\u044f \u043d\u0435\u0442",
         "\u0422\u044b \u0432 \u0434\u043e\u043c\u0438\u043a\u0435 \u0443 \u0432\u0445\u043e\u0434\u0430, \u0432 \u0440\u0443\u043a\u0435 6 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a\u043e\u0432. \u041e\u0442\u043a\u0440\u043e\u0439 H. \u041e\u0442\u043a\u0440\u044b\u0442\u044b \u00ab\u0414\u043e\u0431\u044b\u0447\u0430\u00bb \u0438 \u043a\u0430\u043c\u0435\u043d\u043d\u044b\u0435 \u0438\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442\u044b, \u043a\u0438\u0440\u043a\u0438 \u0438 \u0431\u043e\u044f \u043d\u0435\u0442. \u041a\u043e\u0433\u0434\u0430 \u0411\u043e\u0440\u044f \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u0442 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a, \u043a\u0438\u043d\u044c \u0435\u043c\u0443 \u0432\u0441\u0435 (Ctrl+Q).",
         "\u0414\u0435\u043b\u0430\u0435\u0442 \u0434\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u044b\u0435 \u0442\u043e\u043f\u043e\u0440, \u043b\u043e\u043f\u0430\u0442\u0443 \u0438 \u043c\u043e\u0442\u044b\u0433\u0443. \u041a\u0438\u0440\u043a\u0443 \u0438 \u043c\u0435\u0447 \u043d\u0435 \u0434\u0435\u043b\u0430\u0435\u0442, \u0432 H \u0438\u0445 \u0437\u043d\u0430\u0447\u043a\u043e\u0432 \u043d\u0435\u0442. \u041f\u0440\u043e\u0441\u0438\u0442 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a \u043e\u0434\u0438\u043d \u0440\u0430\u0437. \u0422\u044b \u043a\u0438\u043d\u0443\u043b: \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0441\u043f\u0430\u0441\u0438\u0431\u043e \u0438 \u0434\u0435\u043b\u0430\u0435\u0442 \u043a\u0430\u043c\u0435\u043d\u043d\u044b\u0435 \u0442\u043e\u043f\u043e\u0440, \u043b\u043e\u043f\u0430\u0442\u0443, \u043c\u043e\u0442\u044b\u0433\u0443.",
         с -> дома(основа(с, "\u0434\u043e\u0431\u044b\u0447\u0430", "\u04381", "\u04382"), 8, 0)
            .через(1, б -> с.ты.getInventory().setItem(с.ты.getInventory().getSelectedSlot(), new ItemStack(Items.COBBLESTONE, 6)))
      ),
      new Проверка.Пункт(
         "\u041a\u0430\u043c\u0435\u043d\u044c: \u043a\u043e\u043f\u0430\u0435\u0442 \u0441\u0430\u043c",
         "\u0422\u044b \u0432 \u0434\u043e\u043c\u0438\u043a\u0435 \u0443 \u0432\u0445\u043e\u0434\u0430. \u041e\u0442\u043a\u0440\u043e\u0439 H. \u0423 \u0411\u043e\u0440\u0438 \u0434\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u044b\u0435 \u043a\u0438\u0440\u043a\u0430, \u0442\u043e\u043f\u043e\u0440, \u043b\u043e\u043f\u0430\u0442\u0430, \u043c\u043e\u0442\u044b\u0433\u0430; \u0432 \u0441\u0443\u043d\u0434\u0443\u043a\u0435 \u043a\u0430\u043c\u043d\u044f \u043d\u0435\u0442. \u0421\u0442\u043e\u0439, \u043f\u043e\u0442\u043e\u043c \u0432\u044b\u0439\u0434\u0438 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438, \u043a\u0443\u0434\u0430 \u043e\u043d \u0443\u0448\u0451\u043b.",
         "\u0423\u0445\u043e\u0434\u0438\u0442, \u0443\u0436\u0435 \u043d\u0430 \u0431\u0435\u0433\u0443 \u0433\u043e\u0432\u043e\u0440\u0438\u0442, \u0447\u0442\u043e \u0438\u0434\u0451\u0442 \u0437\u0430 \u043a\u0430\u043c\u043d\u0435\u043c. \u0412 H \u00ab\u0418\u0434\u0451\u0442 \u0437\u0430 \u043a\u0430\u043c\u043d\u0435\u043c\u00bb, \u043f\u043e\u0442\u043e\u043c \u00ab\u041a\u043e\u043f\u0430\u0435\u0442 \u0441\u0435\u0431\u0435 \u043a\u0430\u043c\u0435\u043d\u044c\u00bb: \u043d\u0430 \u0441\u0432\u043e\u0451\u043c \u043c\u0435\u0441\u0442\u0435 \u0437\u0430 \u0434\u043e\u043c\u043e\u043c \u043a\u043e\u043f\u0430\u0435\u0442 \u043b\u0435\u0441\u0435\u043d\u043a\u0443 \u0432\u043d\u0438\u0437 \u0434\u043e \u043a\u0430\u043c\u043d\u044f, \u043d\u0435\u0433\u043b\u0443\u0431\u043e\u043a\u043e. \u0412\u043e\u0437\u0432\u0440\u0430\u0449\u0430\u0435\u0442\u0441\u044f \u0438 \u0434\u0435\u043b\u0430\u0435\u0442 \u043a\u0430\u043c\u0435\u043d\u043d\u044b\u0435 \u0442\u043e\u043f\u043e\u0440, \u043b\u043e\u043f\u0430\u0442\u0443, \u043c\u043e\u0442\u044b\u0433\u0443.",
         с -> дома(
            основа(с, "\u0434\u043e\u0431\u044b\u0447\u0430", "\u04381", "\u04382", "\u043a1"),
            8,
            0,
            вещь(Items.WOODEN_PICKAXE),
            вещь(Items.WOODEN_AXE),
            вещь(Items.WOODEN_SHOVEL),
            вещь(Items.WOODEN_HOE)
         )
      ),
      new Проверка.Пункт(
         "\u041a\u0430\u043c\u0435\u043d\u044c: \u0431\u0435\u0437 \u0434\u043e\u043c\u0430, \u0440\u044f\u0434\u043e\u043c \u0441 \u0442\u043e\u0431\u043e\u0439",
         "\u0414\u043e\u043c\u0430 \u043d\u0435\u0442, \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430. \u0423 \u0411\u043e\u0440\u0438 \u0434\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u044b\u0435 \u043a\u0438\u0440\u043a\u0430, \u0442\u043e\u043f\u043e\u0440, \u043b\u043e\u043f\u0430\u0442\u0430, \u043c\u043e\u0442\u044b\u0433\u0430 \u0438 8 \u0431\u0440\u0451\u0432\u0435\u043d. \u0421\u0442\u043e\u0439 \u0440\u044f\u0434\u043e\u043c. \u041a\u043e\u0433\u0434\u0430 \u043e\u043d \u043d\u0430\u0447\u043d\u0451\u0442 \u043a\u043e\u043f\u0430\u0442\u044c, \u043f\u043e\u0445\u043e\u0434\u0438 \u0440\u044f\u0434\u043e\u043c \u0441 \u044f\u043c\u043e\u0439 \u0438 \u043f\u043e\u0434\u043e\u0439\u0434\u0438 \u043a \u043d\u0435\u0439 \u043f\u043e\u0441\u043c\u043e\u0442\u0440\u0435\u0442\u044c. \u041f\u043e\u0442\u043e\u043c \u043e\u0442\u043e\u0439\u0434\u0438 \u043d\u0430 15 \u0431\u043b\u043e\u043a\u043e\u0432 \u0438 \u0441\u043d\u043e\u0432\u0430 \u0441\u0442\u043e\u0439.",
         "\u041f\u043e\u0441\u0442\u043e\u044f\u043b \u0442\u044b: \u0433\u043e\u0432\u043e\u0440\u0438\u0442, \u0447\u0442\u043e \u043d\u0430\u043a\u043e\u043f\u0430\u0435\u0442 \u043a\u0430\u043c\u043d\u044f, \u043a\u043e\u043f\u0430\u0435\u0442 \u0440\u044f\u0434\u043e\u043c \u043b\u0435\u0441\u0435\u043d\u043a\u0443 \u0432\u043d\u0438\u0437. \u0425\u043e\u0434\u0438\u0448\u044c \u0440\u044f\u0434\u043e\u043c, \u043f\u043e\u0434\u0445\u043e\u0434\u0438\u0448\u044c \u043a \u044f\u043c\u0435: \u043a\u043e\u043f\u0430\u0435\u0442 \u0434\u0430\u043b\u044c\u0448\u0435. \u0422\u044b \u0443\u0448\u0451\u043b \u043d\u0430 15: \u0431\u0440\u043e\u0441\u0430\u0435\u0442, \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u0441\u0432\u043e\u0451 \u0438 \u0438\u0434\u0451\u0442 \u0437\u0430 \u0442\u043e\u0431\u043e\u0439, \u044f\u043c\u043a\u0430 \u043e\u0441\u0442\u0430\u0451\u0442\u0441\u044f. \u0422\u044b \u0432\u0441\u0442\u0430\u043b: \u043a\u043e\u043f\u0430\u0435\u0442 \u0441\u043d\u043e\u0432\u0430 \u0440\u044f\u0434\u043e\u043c, \u043f\u043e\u0442\u043e\u043c \u0441\u0442\u0430\u0432\u0438\u0442 \u0432\u0435\u0440\u0441\u0442\u0430\u043a, \u0434\u0435\u043b\u0430\u0435\u0442 \u043a\u0430\u043c\u0435\u043d\u043d\u044b\u0435 \u0432\u0435\u0449\u0438 \u0438 \u0437\u0430\u0431\u0438\u0440\u0430\u0435\u0442 \u0432\u0435\u0440\u0441\u0442\u0430\u043a.",
         с -> {
            основа(с, "\u0434\u043e\u0431\u044b\u0447\u0430", "\u04381", "\u04382", "\u043a1");
            int y = земля(с.мир, 4491, -3002);
            с.наМесте(new BlockPos(4491, y, -3002), 0.0F);
            с.заТобой();
            с.потом(б -> {
               инвентарь(
                  б, вещь(Items.WOODEN_PICKAXE), вещь(Items.WOODEN_AXE), вещь(Items.WOODEN_SHOVEL), вещь(Items.WOODEN_HOE), new ItemStack(Items.OAK_LOG, 8)
               );
               б.teleportTo(4493.5, земля(с.мир, 4493, -3002), -3001.5);
            });
         }
      ),
      new Проверка.Пункт(
         "\u041a\u0430\u043c\u0435\u043d\u044c: \u043a\u0438\u0440\u043a\u0430 \u0441\u043b\u043e\u043c\u0430\u043b\u0430\u0441\u044c",
         "\u0423 \u0411\u043e\u0440\u0438 \u0434\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u0430\u044f \u043a\u0438\u0440\u043a\u0430, \u0435\u0439 \u043e\u0441\u0442\u0430\u043b\u043e\u0441\u044c 5 \u0443\u0434\u0430\u0440\u043e\u0432, \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u0438 \u043f\u0430\u043b\u043a\u0438 \u0441 \u0441\u043e\u0431\u043e\u0439, \u043a\u0430\u043c\u043d\u044f \u043d\u0435\u0442, \u043d\u0430\u0432\u044b\u043a \u00ab\u0428\u0430\u0445\u0442\u0430\u00bb \u043e\u0442\u043a\u0440\u044b\u0442. \u041e\u0442\u043a\u0440\u043e\u0439 H, \u0438\u0434\u0438 \u0437\u0430 \u043d\u0438\u043c \u0438 \u0441\u0442\u043e\u0439 \u0443 \u0435\u0433\u043e \u043b\u0435\u0441\u0435\u043d\u043a\u0438, \u043f\u043e\u043a\u0430 \u043e\u043d \u043a\u043e\u043f\u0430\u0435\u0442 \u043a\u0430\u043c\u0435\u043d\u044c.",
         "\u041f\u044f\u0442\u044b\u0439 \u043a\u0430\u043c\u0435\u043d\u044c \u043b\u043e\u043c\u0430\u0435\u0442 \u043a\u0438\u0440\u043a\u0443. \u0421\u0442\u0430\u0432\u0438\u0442 \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u0440\u044f\u0434\u043e\u043c, \u0433\u043e\u0432\u043e\u0440\u0438\u0442 \u043f\u0440\u043e \u043a\u0438\u0440\u043a\u0443, \u0434\u0435\u043b\u0430\u0435\u0442 \u043d\u043e\u0432\u0443\u044e \u043a\u0430\u043c\u0435\u043d\u043d\u0443\u044e, \u0432\u0435\u0440\u0441\u0442\u0430\u043a \u0437\u0430\u0431\u0438\u0440\u0430\u0435\u0442 \u0438 \u043a\u043e\u043f\u0430\u0435\u0442 \u0434\u0430\u043b\u044c\u0448\u0435. \u0422\u044b \u0441\u0442\u043e\u0438\u0448\u044c \u0443 \u043b\u0435\u0441\u0435\u043d\u043a\u0438: \u043e\u043d \u043a\u043e\u043f\u0430\u0435\u0442, \u043a \u0442\u0435\u0431\u0435 \u0442\u0443\u0434\u0430-\u0441\u044e\u0434\u0430 \u043d\u0435 \u0445\u043e\u0434\u0438\u0442. \u041f\u043e\u0442\u043e\u043c \u0434\u043e\u043c\u0430 \u0434\u0435\u043b\u0430\u0435\u0442 \u043a\u0430\u043c\u0435\u043d\u043d\u044b\u0435 \u0442\u043e\u043f\u043e\u0440, \u043b\u043e\u043f\u0430\u0442\u0443, \u043c\u043e\u0442\u044b\u0433\u0443.",
         с -> {
            дома(
               основа(с, "\u0434\u043e\u0431\u044b\u0447\u0430", "\u04381", "\u04382", "\u043a1", "\u043a2"),
               8,
               0,
               кирка(Items.WOODEN_PICKAXE, 5),
               вещь(Items.WOODEN_AXE),
               вещь(Items.WOODEN_SHOVEL),
               вещь(Items.WOODEN_HOE),
               вещь(Items.CRAFTING_TABLE),
               new ItemStack(Items.STICK, 2)
            );
            открытьЕщё(с.мир, "borya", "\u0448\u0430\u0445\u0442\u0430");
         }
      ),
      new Проверка.Пункт(
         "\u041a\u0430\u043c\u0435\u043d\u044c: \u0441 \u043d\u0443\u043b\u044f",
         "\u0422\u044b \u0432 \u0434\u043e\u043c\u0438\u043a\u0435 \u0443 \u0432\u0445\u043e\u0434\u0430. \u041e\u0442\u043a\u0440\u043e\u0439 H. \u0412\u0441\u0435 \u043d\u0430\u0432\u044b\u043a\u0438 \u043d\u0430 \u043a\u0430\u043c\u0435\u043d\u043d\u044b\u0435 \u043e\u0442\u043a\u0440\u044b\u0442\u044b, \u0443 \u0411\u043e\u0440\u0438 \u043d\u0435\u0442 \u043d\u0438 \u043e\u0434\u043d\u043e\u0439 \u0432\u0435\u0449\u0438, \u0441\u0443\u043d\u0434\u0443\u043a \u043f\u0443\u0441\u0442. \u0418\u0434\u0438 \u0437\u0430 \u043d\u0438\u043c \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0423\u0445\u043e\u0434\u0438\u0442 \u0432 \u0440\u043e\u0449\u0443 \u0438 \u0440\u0443\u0431\u0438\u0442 \u0440\u0443\u043a\u0430\u043c\u0438, \u0442\u043e\u043f\u043e\u0440 \u0442\u0430\u043c \u043d\u0435 \u0434\u0435\u043b\u0430\u0435\u0442. \u0414\u043e\u043c\u0430 \u0434\u0435\u043b\u0430\u0435\u0442 \u043e\u0434\u043d\u0443 \u0434\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u0443\u044e \u043a\u0438\u0440\u043a\u0443. \u0423\u0445\u043e\u0434\u0438\u0442 \u0437\u0430 \u043a\u0430\u043c\u043d\u0435\u043c, \u043a\u043e\u043f\u0430\u0435\u0442 \u0435\u0433\u043e \u0438 \u0434\u043e\u043c\u0430 \u0434\u0435\u043b\u0430\u0435\u0442 \u043a\u0430\u043c\u0435\u043d\u043d\u044b\u0435 \u043c\u0435\u0447, \u043a\u0438\u0440\u043a\u0443, \u0442\u043e\u043f\u043e\u0440, \u043b\u043e\u043f\u0430\u0442\u0443, \u043c\u043e\u0442\u044b\u0433\u0443. \u0414\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u044b\u0445 \u043c\u0435\u0447\u0430, \u0442\u043e\u043f\u043e\u0440\u0430, \u043b\u043e\u043f\u0430\u0442\u044b \u0438 \u043c\u043e\u0442\u044b\u0433\u0438 \u043d\u0435 \u0434\u0435\u043b\u0430\u0435\u0442. \u0421\u0434\u0435\u043b\u0430\u043b \u043a\u0430\u043c\u0435\u043d\u043d\u0443\u044e \u043a\u0438\u0440\u043a\u0443: \u0432 H \u0432 \u044f\u0447\u0435\u0439\u043a\u0435 \u043a\u0438\u0440\u043a\u0438 \u0441\u0440\u0430\u0437\u0443 \u043e\u043d\u0430, \u043d\u0435 \u0434\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u0430\u044f.",
         с -> {
            for (int[] д : ПроверкаДерево.РОЩА) {
               с.деревоНаЗемле(д[0], д[1]);
            }

            дома(основа(с, "\u0434\u043e\u0431\u044b\u0447\u0430", "\u04381", "\u04382", "\u043c1", "\u043c2", "\u043a1", "\u043a2"), 0, 0);
         }
      )
   );

   private ПроверкаКамень() {
   }

   static void безСледов(ServerLevel мир) {
      Path файл = файлНавыков(мир);
      if (Files.exists(файл)) {
         try {
            for (String строка : Files.readAllLines(файл)) {
               String[] вк = строка.strip().split(" ");
               if (вк.length == 2 && OpenSkills.открыт(вк[0], вк[1])) {
                  OpenSkills.переключить(вк[0], вк[1]);
               }
            }

            Files.delete(файл);
         } catch (IOException var7) {
            McFriend.LOGGER
               .warn(
                  "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u043a\u0430\u043c\u0435\u043d\u044c: \u043d\u0430\u0432\u044b\u043a\u0438 \u043d\u0435 \u0432\u0435\u0440\u043d\u0443\u043b",
                  var7
               );
         }
      }

      КопаетКамень.копнул = null;
      List<Entry<BlockPos, BlockState>> было = new ArrayList<>(ВЫКОПАЛ.entrySet());
      Collections.reverse(было);

      for (Entry<BlockPos, BlockState> к : было) {
         мир.getChunk(к.getKey());
         мир.setBlock(к.getKey(), к.getValue(), 18);
      }

      for (BlockPos p : ВЫКОПАЛ.keySet()) {
         for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(4.0))) {
            e.discard();
         }

         for (BlockPos в : BlockPos.betweenClosed(p.offset(-3, -2, -3), p.offset(3, 3, 3))) {
            if (мир.getBlockState(в).is(Blocks.CRAFTING_TABLE)) {
               мир.setBlock(в, Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }

      if (!ВЫКОПАЛ.isEmpty()) {
         McFriend.LOGGER
            .info(
               "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u043a\u0430\u043c\u0435\u043d\u044c: \u0437\u0430\u0441\u044b\u043f\u0430\u043b {} \u043a\u043b\u0435\u0442\u043e\u043a \u043b\u0435\u0441\u0435\u043d\u043a\u0438",
               ВЫКОПАЛ.size()
            );
      }

      ВЫКОПАЛ.clear();
      int y = ПроверкаДерево.рельеф(мир, 4491, -3002);

      for (BlockPos p : BlockPos.betweenClosed(4467, y - 4, -3026, 4515, y + 10, -2978)) {
         if (мир.getBlockState(p).is(Blocks.CRAFTING_TABLE)) {
            мир.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
         }
      }

      for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, new AABB(4465.0, y - 8, -3028.0, 4517.0, y + 20, -2976.0))) {
         e.discard();
      }
   }

   private static Path файлНавыков(ServerLevel мир) {
      return мир.getServer().getWorldPath(LevelResource.ROOT).resolve("\u043a\u0430\u043c\u0435\u043d\u044c-\u043d\u0430\u0432\u044b\u043a\u0438.txt");
   }

   private static void открытьЕщё(ServerLevel мир, String ветка, String узел) {
      if (!OpenSkills.открыт(ветка, узел)) {
         OpenSkills.открыть(ветка, узел);

         try {
            Files.write(файлНавыков(мир), List.of(ветка + " " + узел), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
         } catch (IOException var4) {
            McFriend.LOGGER
               .warn(
                  "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u043a\u0430\u043c\u0435\u043d\u044c: \u043d\u0430\u0432\u044b\u043a {} \u043d\u0435 \u0437\u0430\u043f\u0438\u0441\u0430\u043b",
                  узел,
                  var4
               );
         }
      }
   }

   private static void навыки(ServerLevel мир, String... ид) {
      List<String> открыл = new ArrayList<>();
      List<String> нужны = List.of(ид);

      for (String[] вк : ВСЕ) {
         boolean нужен = нужны.contains(вк[1]);
         if (нужен && !OpenSkills.открыт(вк[0], вк[1])) {
            OpenSkills.открыть(вк[0], вк[1]);
            открыл.add(вк[0] + " " + вк[1]);
         } else if (!нужен && OpenSkills.открыт(вк[0], вк[1])) {
            OpenSkills.переключить(вк[0], вк[1]);
         }
      }

      try {
         Files.write(файлНавыков(мир), открыл);
      } catch (IOException var9) {
         McFriend.LOGGER
            .warn(
               "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u043a\u0430\u043c\u0435\u043d\u044c: \u0441\u043f\u0438\u0441\u043e\u043a \u043d\u0430\u0432\u044b\u043a\u043e\u0432 \u043d\u0435 \u0437\u0430\u043f\u0438\u0441\u0430\u043b",
               var9
            );
      }
   }

   private static int земля(ServerLevel мир, int x, int z) {
      мир.getChunk(x >> 4, z >> 4);
      return мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
   }

   private static Проверка.Сцена основа(Проверка.Сцена с, String... навыки) {
      навыки(с.мир, навыки);
      КопаетКамень.копнул = (где, что) -> ВЫКОПАЛ.putIfAbsent(где, что);
      return с;
   }

   private static void инвентарь(BoryaEntity б, ItemStack... вещи) {
      б.bag().clearContent();
      б.bag().setItem(35, new ItemStack(Items.DIRT, 64));
      б.bag().setItem(36, new ItemStack(Items.DIRT, 64));

      for (ItemStack s : вещи) {
         ItemStack остаток = б.stow(s);
         if (!остаток.isEmpty()) {
            McFriend.LOGGER
               .warn(
                  "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u043a\u0430\u043c\u0435\u043d\u044c: \u0432 \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u043d\u0435 \u0432\u043b\u0435\u0437\u043b\u043e {}",
                  остаток
               );
         }
      }

      б.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
      б.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
      б.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
   }

   private static Проверка.Сцена дома(Проверка.Сцена с, int брёвен, int камня, ItemStack... вещи) {
      ServerLevel мир = с.мир;
      int x = ДОМ.getX();
      int z = ДОМ.getZ();
      int y = ПроверкаДерево.рельеф(мир, x, z);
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
         мир.setBlock(new BlockPos(x + 2, y, z + 2), Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
      } finally {
         Placed.ставитКончил();
      }

      Container ящик = Box.at(мир, сундук);
      if (ящик != null) {
         if (брёвен > 0) {
            ящик.setItem(0, new ItemStack(Items.OAK_LOG, брёвен));
         }

         if (камня > 0) {
            ящик.setItem(1, new ItemStack(Items.COBBLESTONE, камня));
         }
      }

      с.наМесте(new BlockPos(x - 1, y, z + 1), -135.0F);
      BlockPos кроватьБори = new BlockPos(x - 2, y, z - 2);
      return с.потом(б -> {
         инвентарь(б, вещи);
         б.teleportTo(x + 0.5, y, z + 0.5);
         б.кровать().назначить(б, кроватьБори);
      });
   }

   private static ItemStack вещь(Item что) {
      return new ItemStack(что);
   }

   private static ItemStack кирка(Item какая, int ударов) {
      ItemStack к = new ItemStack(какая);
      к.setDamageValue(к.getMaxDamage() - ударов);
      return к;
   }
}
