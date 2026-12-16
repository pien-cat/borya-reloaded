package net.donila.friend.debug;

import net.donila.friend.port.Порт26;
import net.minecraft.world.entity.EntityTypes;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;

public final class ПроверкаСтройка {
   private static final BlockPos ДОМИК = new BlockPos(4423, 0, -3103);
   private static final int X = 4650;
   private static final int Z = -3075;
   private static final int ЯМА_X = 4560;
   private static final int ЯМА_Z = -3100;
   private static final int ЛЕТ_X = 4520;
   private static final int ЛЕТ_Z = -3100;
   private static final int ЛАВА_X = 4480;
   private static final int ЛАВА_Z = -3075;
   private static final int СЛЕЗ_X = 4560;
   private static final int СЛЕЗ_Z = -3070;
   public static final List<Проверка.Пункт> ПУНКТЫ = List.of(
      new Проверка.Пункт(
         "\u0421\u0442\u0440\u043e\u0439\u043a\u0430: \u043a\u043e\u0440\u043e\u0432\u0430 \u043d\u0430 \u043a\u0440\u044b\u0448\u0435",
         "\u041e\u043d \u0433\u043e\u043b\u043e\u0434\u0435\u043d. \u041d\u0430 \u043a\u0440\u044b\u0448\u0435 \u0435\u0433\u043e \u0434\u043e\u043c\u0438\u043a\u0430 \u043a\u043e\u0440\u043e\u0432\u0430. \u0423 \u043d\u0435\u0433\u043e 16 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a\u0430 \u0438 \u043a\u0430\u043c\u0435\u043d\u043d\u0430\u044f \u043a\u0438\u0440\u043a\u0430. \u0414\u0440\u0443\u0433\u0438\u0445 \u0437\u0432\u0435\u0440\u0435\u0439 \u0432\u043e\u043a\u0440\u0443\u0433 \u043d\u0435\u0442. \u0421\u043c\u043e\u0442\u0440\u0438. \u0415\u0441\u043b\u0438 \u0441\u043f\u0440\u043e\u0441\u0438\u0442 \u0435\u0434\u0443: R, \u00ab\u041d\u0435\u0442\u00bb.",
         "\u0421\u0442\u0430\u0432\u0438\u0442 \u0441\u0442\u043e\u043b\u0431 \u0443 \u0441\u0442\u0435\u043d\u044b, \u0437\u0430\u043b\u0435\u0437\u0430\u0435\u0442, \u0431\u044c\u0451\u0442 \u043a\u043e\u0440\u043e\u0432\u0443, \u0435\u0441\u0442. \u041f\u043e\u0442\u043e\u043c \u0443\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0432\u043e\u0439 \u0441\u0442\u043e\u043b\u0431 \u0441\u043d\u0430\u0440\u0443\u0436\u0438, \u0441\u043a\u0432\u043e\u0437\u044c \u0441\u0442\u0435\u043d\u0443 \u0438\u0437 \u0434\u043e\u043c\u0430 \u043d\u0435 \u043b\u043e\u043c\u0430\u0435\u0442. \u0411\u0443\u043b\u044b\u0436\u043d\u0438\u043a \u0441\u043d\u043e\u0432\u0430 \u0443 \u043d\u0435\u0433\u043e.",
         с -> с.домик(ДОМИК).поле(ДОМИК.getX() + 14, ДОМИК.getZ(), 5).через(1, б -> {
            б.meters().set("\u0441\u044b\u0442\u043e\u0441\u0442\u044c", 4.0);
            безЗверей(б, 160.0);
            б.bag().setItem(0, new ItemStack(Items.COBBLESTONE, 16));
            б.bag().setItem(1, new ItemStack(Items.STONE_PICKAXE));
            HomeMemory.Дом дом = б.дом().дом();
            if (дом != null) {
               EntityTypes.COW.spawn((ServerLevel)б.level(), new BlockPos(ДОМИК.getX(), дом.верх() + 1, ДОМИК.getZ()), EntitySpawnReason.COMMAND);
            }
         })
      ),
      new Проверка.Пункт(
         "\u0421\u0442\u0440\u043e\u0439\u043a\u0430: \u0442\u044b \u043d\u0430 \u0441\u043a\u0430\u043b\u0435",
         "\u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430. \u0422\u044b \u043d\u0430 \u043a\u0430\u043c\u0435\u043d\u043d\u043e\u043c \u0441\u0442\u043e\u043b\u0431\u0435 \u0432 6 \u0431\u043b\u043e\u043a\u043e\u0432, \u043c\u0435\u0441\u0442\u0430 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442. \u0423 \u043d\u0435\u0433\u043e 16 \u0437\u0435\u043c\u043b\u0438. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0421\u0442\u0430\u0432\u0438\u0442 \u0441\u0442\u043e\u043b\u0431 \u0438\u0437 \u0437\u0435\u043c\u043b\u0438 \u0432\u043f\u043b\u043e\u0442\u043d\u0443\u044e \u043a \u0442\u0432\u043e\u0435\u043c\u0443 \u0438 \u043f\u043e\u0434\u043d\u0438\u043c\u0430\u0435\u0442\u0441\u044f \u043a \u0442\u0435\u0431\u0435 \u0440\u0430\u043d\u044c\u0448\u0435 15 \u0441\u0435\u043a\u0443\u043d\u0434. \u041d\u0435 \u043f\u0435\u0440\u0435\u043d\u043e\u0441\u0438\u0442\u0441\u044f.",
         с -> с.поле(4650, -3075, 8).заТобой().через(1, б -> {
            ServerLevel мир = (ServerLevel)б.level();
            int y = мир.getChunkSource().getGenerator().getBaseHeight(4650, -3075, Types.OCEAN_FLOOR_WG, мир, мир.getChunkSource().randomState());

            for (int dx = -3; dx <= 3; dx++) {
               for (int dz = -3; dz <= 3; dz++) {
                  for (int h = 0; h <= 14; h++) {
                     мир.setBlock(new BlockPos(4650 + dx, y + h, -3075 + dz), Blocks.AIR.defaultBlockState(), 2);
                  }
               }
            }

            Порт26.teleportTo(с.ты, мир, 4650.5, y + 6, -3074.5, 90.0F, 10.0F);
            с.ты.resetFallDistance();

            for (int h = 0; h < 6; h++) {
               мир.setBlock(new BlockPos(4650, y + h, -3075), Blocks.STONE.defaultBlockState(), 2);
            }

            б.bag().setItem(0, new ItemStack(Items.DIRT, 16));
         })
      ),
      new Проверка.Пункт(
         "\u0421\u0442\u0440\u043e\u0439\u043a\u0430: \u0443 \u0434\u043e\u043c\u0430 \u0443\u0431\u0438\u0440\u0430\u0435\u0442",
         "\u0423 \u0435\u0433\u043e \u0434\u043e\u043c\u0438\u043a\u0430 \u0434\u0432\u0430 \u0441\u0442\u043e\u043b\u0431\u0430 \u0438\u0437 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a\u0430 \u043f\u043e 4 \u0431\u043b\u043e\u043a\u0430. \u0411\u043b\u0438\u0436\u043d\u0438\u0439 \u043a \u0434\u043e\u043c\u0443 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u043b \u043e\u043d, \u0434\u0430\u043b\u044c\u043d\u0438\u0439 \u0442\u0432\u043e\u0439. \u0423 \u043d\u0435\u0433\u043e \u043a\u0430\u043c\u0435\u043d\u043d\u0430\u044f \u043a\u0438\u0440\u043a\u0430. \u0421\u043c\u043e\u0442\u0440\u0438.",
         "\u041f\u043e\u0434\u0445\u043e\u0434\u0438\u0442 \u043a \u0441\u0432\u043e\u0435\u043c\u0443 \u0441\u0442\u043e\u043b\u0431\u0443 \u0438 \u0440\u0430\u0437\u0431\u0438\u0440\u0430\u0435\u0442 \u0435\u0433\u043e \u0441\u0432\u0435\u0440\u0445\u0443 \u0432\u043d\u0438\u0437, \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a \u0437\u0430\u0431\u0438\u0440\u0430\u0435\u0442. \u0422\u0432\u043e\u0439 \u043d\u0435 \u0442\u0440\u043e\u0433\u0430\u0435\u0442.",
         с -> с.домик(ДОМИК).поле(ДОМИК.getX() + 14, ДОМИК.getZ(), 5).через(1, б -> {
            ServerLevel мир = (ServerLevel)б.level();
            б.bag().setItem(0, new ItemStack(Items.STONE_PICKAXE));

            for (int dz : new int[]{0, 4}) {
               int x = ДОМИК.getX() + 6;
               int z = ДОМИК.getZ() + dz;
               int y = мир.getChunkSource().getGenerator().getBaseHeight(x, z, Types.OCEAN_FLOOR_WG, мир, мир.getChunkSource().randomState());

               for (int h = 0; h < 8; h++) {
                  BlockPos где = new BlockPos(x, y + h, z);
                  мир.setBlock(где, h < 4 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                  if (h < 4 && dz == 0) {
                     б.постройка().положил(где);
                  }
               }
            }
         })
      ),
      new Проверка.Пункт(
         "\u0421\u0442\u0440\u043e\u0439\u043a\u0430: \u044f\u043c\u0430 \u043c\u0435\u0436\u0434\u0443 \u0432\u0430\u043c\u0438",
         "\u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430. \u041c\u0435\u0436\u0434\u0443 \u0432\u0430\u043c\u0438 \u0433\u043b\u0443\u0431\u043e\u043a\u0430\u044f \u044f\u043c\u0430 \u0432 3 \u0431\u043b\u043e\u043a\u0430 \u0448\u0438\u0440\u0438\u043d\u043e\u0439, \u043e\u0431\u0445\u043e\u0434\u0438\u0442\u044c \u0435\u0451 \u0434\u0430\u043b\u0435\u043a\u043e. \u0423 \u043d\u0435\u0433\u043e 16 \u0437\u0435\u043c\u043b\u0438. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0427\u0435\u0440\u0435\u0437 \u044f\u043c\u0443 \u043d\u0435 \u043f\u0440\u044b\u0433\u0430\u0435\u0442: \u043a\u043b\u0430\u0434\u0451\u0442 \u043c\u043e\u0441\u0442 \u0438 \u0438\u0434\u0451\u0442 \u043f\u043e \u043d\u0435\u043c\u0443 \u043a \u0442\u0435\u0431\u0435. \u041d\u0435 \u043f\u0430\u0434\u0430\u0435\u0442.",
         с -> с.поле(4560, -3100, 9).заТобой().через(1, б -> {
            ServerLevel мир = (ServerLevel)б.level();
            расчистить(мир, 4555, -3100, 8);

            for (int x = 4554; x <= 4556; x++) {
               for (int z = -3124; z <= -3076; z++) {
                  int y = земля(мир, x, z);

                  for (int h = -8; h <= 3; h++) {
                     мир.setBlock(new BlockPos(x, y + h, z), Blocks.AIR.defaultBlockState(), 2);
                  }
               }
            }

            б.bag().setItem(0, new ItemStack(Items.DIRT, 16));
         })
      ),
      new Проверка.Пункт(
         "\u0421\u0442\u0440\u043e\u0439\u043a\u0430: \u0442\u044b \u043b\u0435\u0442\u0430\u0435\u0448\u044c",
         "\u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430, \u0443 \u043d\u0435\u0433\u043e 16 \u0437\u0435\u043c\u043b\u0438. \u0422\u044b \u0432 \u0442\u0432\u043e\u0440\u0447\u0435\u0441\u043a\u043e\u043c \u0440\u0435\u0436\u0438\u043c\u0435 \u0432\u0438\u0441\u0438\u0448\u044c \u0432 \u0432\u043e\u0437\u0434\u0443\u0445\u0435, \u043d\u0430 6 \u0431\u043b\u043e\u043a\u043e\u0432 \u0432\u044b\u0448\u0435 \u0437\u0435\u043c\u043b\u0438. \u041d\u0435 \u0434\u0432\u0438\u0433\u0430\u0439\u0441\u044f 20 \u0441\u0435\u043a\u0443\u043d\u0434.",
         "\u0411\u0430\u0448\u043d\u044e \u043a \u0442\u0435\u0431\u0435 \u043d\u0435 \u0441\u0442\u0440\u043e\u0438\u0442, \u0437\u0435\u043c\u043b\u044e \u043d\u0435 \u0442\u0440\u0430\u0442\u0438\u0442: \u0441\u0442\u043e\u0438\u0442 \u043f\u043e\u0434 \u0442\u043e\u0431\u043e\u0439.",
         с -> с.поле(4520, -3100, 6).заТобой().через(1, б -> {
            ServerLevel мир = (ServerLevel)б.level();
            int y = земля(мир, 4520, -3100);
            с.ты.setGameMode(GameType.CREATIVE);
            с.ты.getAbilities().flying = true;
            с.ты.onUpdateAbilities();
            Порт26.teleportTo(с.ты, мир, 4520.5, y + 6, -3099.5, 90.0F, 10.0F);
            б.bag().setItem(0, new ItemStack(Items.DIRT, 16));
         })
      ),
      new Проверка.Пункт(
         "\u0421\u0442\u0440\u043e\u0439\u043a\u0430: \u043b\u0430\u0432\u0430 \u0443 \u0441\u043a\u0430\u043b\u044b",
         "\u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430. \u0422\u044b \u043d\u0430 \u043a\u0430\u043c\u0435\u043d\u043d\u043e\u0439 \u0441\u043a\u0430\u043b\u0435, \u0432\u043e\u043a\u0440\u0443\u0433 \u043d\u0435\u0451 \u0440\u043e\u0432 \u0441 \u043b\u0430\u0432\u043e\u0439. \u0423 \u043d\u0435\u0433\u043e 16 \u0437\u0435\u043c\u043b\u0438. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0423 \u043b\u0430\u0432\u044b \u043d\u0435 \u0441\u0442\u0440\u043e\u0438\u0442 \u0438 \u043d\u0435 \u0433\u043e\u0440\u0438\u0442. \u041a \u0442\u0435\u0431\u0435 \u043d\u0430\u0432\u0435\u0440\u0445 \u043f\u043e\u043f\u0430\u0434\u0430\u0435\u0442 \u0441\u0430\u043c, \u0432 \u0441\u0442\u043e\u0440\u043e\u043d\u0435 \u043e\u0442 \u043b\u0430\u0432\u044b, \u0438\u043b\u0438 \u0447\u0435\u0440\u0435\u0437 15 \u0441\u0435\u043a\u0443\u043d\u0434 \u043d\u0435\u0437\u0430\u043c\u0435\u0442\u043d\u043e \u043f\u0435\u0440\u0435\u043d\u043e\u0441\u0438\u0442\u0441\u044f.",
         с -> с.поле(4480, -3075, 10).заТобой().через(1, б -> {
            ServerLevel мир = (ServerLevel)б.level();
            расчистить(мир, 4480, -3075, 5);
            int y = земля(мир, 4480, -3075);
            Порт26.teleportTo(с.ты, мир, 4480.5, y + 5, -3074.5, 90.0F, 10.0F);
            с.ты.resetFallDistance();

            for (int dx = -2; dx <= 2; dx++) {
               for (int dz = -2; dz <= 2; dz++) {
                  if (Math.max(Math.abs(dx), Math.abs(dz)) == 2) {
                     мир.setBlock(new BlockPos(4480 + dx, y - 2, -3075 + dz), Blocks.STONE.defaultBlockState(), 2);
                     мир.setBlock(new BlockPos(4480 + dx, y - 1, -3075 + dz), Blocks.LAVA.defaultBlockState(), 2);
                  } else {
                     for (int h = 0; h < 5; h++) {
                        мир.setBlock(new BlockPos(4480 + dx, y + h, -3075 + dz), Blocks.STONE.defaultBlockState(), 2);
                     }
                  }
               }
            }

            б.bag().setItem(0, new ItemStack(Items.DIRT, 16));
         })
      ),
      new Проверка.Пункт(
         "\u0421\u0442\u0440\u043e\u0439\u043a\u0430: \u0441\u043b\u0435\u0437 \u0441\u043e \u0441\u0432\u043e\u0435\u0433\u043e \u0441\u0442\u043e\u043b\u0431\u0430",
         "\u041e\u043d \u0433\u043e\u043b\u043e\u0434\u0435\u043d, \u0434\u043e\u043c\u0430 \u0443 \u043d\u0435\u0433\u043e \u043d\u0435\u0442. \u041d\u0430 \u043a\u0440\u044b\u0448\u0435 \u0434\u043e\u043c\u0438\u043a\u0430 \u0438\u0437 \u0434\u043e\u0441\u043e\u043a \u043a\u043e\u0440\u043e\u0432\u0430, \u0434\u0440\u0443\u0433\u0438\u0445 \u0437\u0432\u0435\u0440\u0435\u0439 \u043d\u0435\u0442. \u0423 \u043d\u0435\u0433\u043e 16 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a\u0430 \u0438 \u043a\u0430\u043c\u0435\u043d\u043d\u0430\u044f \u043a\u0438\u0440\u043a\u0430. \u0421\u043c\u043e\u0442\u0440\u0438. \u0415\u0441\u043b\u0438 \u0441\u043f\u0440\u043e\u0441\u0438\u0442 \u0435\u0434\u0443: R, \u00ab\u041d\u0435\u0442\u00bb.",
         "\u0417\u0430\u043b\u0435\u0437\u0430\u0435\u0442 \u0441\u0442\u043e\u043b\u0431\u043e\u043c, \u0434\u043e\u0431\u044b\u0432\u0430\u0435\u0442 \u043a\u043e\u0440\u043e\u0432\u0443. \u041d\u0430\u0432\u0435\u0440\u0445\u0443 \u043d\u0435 \u043e\u0441\u0442\u0430\u0451\u0442\u0441\u044f: \u0441\u043b\u0435\u0437\u0430\u0435\u0442, \u0440\u0430\u0437\u0431\u0438\u0440\u0430\u044f \u0441\u0432\u043e\u0439 \u0441\u0442\u043e\u043b\u0431 \u043f\u043e\u0434 \u0441\u043e\u0431\u043e\u0439.",
         с -> с.поле(4574, -3070, 10).через(1, б -> {
            ServerLevel мир = (ServerLevel)б.level();
            расчистить(мир, 4560, -3070, 5);
            int y = земля(мир, 4560, -3070);

            for (int dx = -2; dx <= 2; dx++) {
               for (int dz = -2; dz <= 2; dz++) {
                  for (int h = 0; h < 5; h++) {
                     boolean доска = h == 4 || Math.abs(dx) == 2 || Math.abs(dz) == 2;
                     мир.setBlock(new BlockPos(4560 + dx, y + h, -3070 + dz), доска ? Blocks.OAK_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                  }
               }
            }

            б.meters().set("\u0441\u044b\u0442\u043e\u0441\u0442\u044c", 4.0);
            безЗверей(б, 160.0);
            б.bag().setItem(0, new ItemStack(Items.COBBLESTONE, 16));
            б.bag().setItem(1, new ItemStack(Items.STONE_PICKAXE));
            EntityTypes.COW.spawn(мир, new BlockPos(4560, y + 5, -3070), EntitySpawnReason.COMMAND);
         })
      ),
      new Проверка.Пункт(
         "\u0421\u0442\u0440\u043e\u0439\u043a\u0430: \u0441\u043f\u0443\u0441\u043a \u043f\u043e \u0441\u0432\u043e\u0435\u043c\u0443 \u0441\u0442\u043e\u043b\u0431\u0443",
         "\u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430. \u041e\u043d \u043d\u0430\u0432\u0435\u0440\u0445\u0443 \u0441\u0432\u043e\u0435\u0433\u043e \u0441\u0442\u043e\u043b\u0431\u0430 \u0438\u0437 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a\u0430 \u0432 6 \u0431\u043b\u043e\u043a\u043e\u0432, \u0443 \u043d\u0435\u0433\u043e \u043a\u0430\u043c\u0435\u043d\u043d\u0430\u044f \u043a\u0438\u0440\u043a\u0430. \u0422\u044b \u0432\u043d\u0438\u0437\u0443 \u0432 6 \u0431\u043b\u043e\u043a\u0430\u0445. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0421\u043b\u0435\u0437\u0430\u0435\u0442, \u043b\u043e\u043c\u0430\u044f \u0441\u0442\u043e\u043b\u0431 \u043f\u043e\u0434 \u0441\u043e\u0431\u043e\u0439, \u0431\u043b\u043e\u043a \u0437\u0430 \u0431\u043b\u043e\u043a\u043e\u043c; \u043f\u043e\u0441\u043b\u0435\u0434\u043d\u0438\u0435 2\u20133 \u0431\u043b\u043e\u043a\u0430 \u043c\u043e\u0436\u0435\u0442 \u0441\u043f\u0440\u044b\u0433\u043d\u0443\u0442\u044c. \u041d\u0435 \u043f\u0435\u0440\u0435\u043d\u043e\u0441\u0438\u0442\u0441\u044f \u0438 \u043d\u0435 \u0443\u0448\u0438\u0431\u0430\u0435\u0442\u0441\u044f.",
         с -> с.поле(4650, -3075, 6).заТобой().через(1, б -> {
            ServerLevel мир = (ServerLevel)б.level();
            расчистить(мир, 4647, -3075, 6);
            Порт26.teleportTo(с.ты, мир, 4650.5, земля(мир, 4650, -3075), -3074.5, 90.0F, 10.0F);
            с.ты.resetFallDistance();
            int y = земля(мир, 4644, -3075);

            for (int h = 0; h < 6; h++) {
               BlockPos где = new BlockPos(4644, y + h, -3075);
               мир.setBlock(где, Blocks.COBBLESTONE.defaultBlockState(), 2);
               б.постройка().положил(где);
            }

            б.teleportTo(4644.5, y + 6, -3074.5);
            б.resetFallDistance();
            б.bag().setItem(0, new ItemStack(Items.STONE_PICKAXE));
         })
      )
   );

   private ПроверкаСтройка() {
   }

   private static int земля(ServerLevel мир, int x, int z) {
      return мир.getChunkSource().getGenerator().getBaseHeight(x, z, Types.OCEAN_FLOOR_WG, мир, мир.getChunkSource().randomState());
   }

   private static void расчистить(ServerLevel мир, int x0, int z0, int r) {
      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            int y = земля(мир, x0 + dx, z0 + dz);

            for (int h = 0; h <= 14; h++) {
               мир.setBlock(new BlockPos(x0 + dx, y + h, z0 + dz), Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }
   }

   private static void безЗверей(BoryaEntity б, double даль) {
      for (Animal зверь : б.level().getEntitiesOfClass(Animal.class, new AABB(б.blockPosition()).inflate(даль))) {
         зверь.discard();
      }
   }
}
