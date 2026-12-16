package net.donila.friend.debug;

import net.donila.friend.port.Порт26;
import net.minecraft.world.entity.EntityTypes;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.donila.friend.task.Поесть;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.HolderSet.Named;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class ПроверкаДеревня {
   private static final int X = 4650;
   private static final int Z = -3100;
   private static final int ОТ_СУНДУКА = 13;
   private static final int ДАЛЕКО = 72;
   private static final int ЧИСТИТЬ = 72;
   private static final Map<ResourceKey<Level>, ПроверкаДеревня.Деревня> НАЙДЕНО = new HashMap<>();
   private static final List<BlockPos> СТЕКЛО = new ArrayList<>();
   private static BlockPos яма;
   private static BlockPos твойСундук;
   public static final List<Проверка.Пункт> ПУНКТЫ = List.of(
      new Проверка.Пункт(
         "\u0414\u0435\u0440\u0435\u0432\u043d\u044f: \u0441 \u043a\u043d\u043e\u043f\u043a\u043e\u0439 \u0432\u043e\u0440\u0443\u0435\u0442",
         "\u0422\u044b \u0432 \u043d\u0430\u0441\u0442\u043e\u044f\u0449\u0435\u0439 \u0434\u0435\u0440\u0435\u0432\u043d\u0435, \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439 \u0434\u043e\u043c \u0436\u0438\u0442\u0435\u043b\u044f. \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430, \u0411\u043e\u0440\u044f \u0433\u043e\u043b\u043e\u0434\u0435\u043d, \u0441\u0432\u043e\u0435\u0439 \u0435\u0434\u044b \u0438 \u0437\u0432\u0435\u0440\u0435\u0439 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442. \u0412 \u0441\u0443\u043d\u0434\u0443\u043a\u0435 \u044d\u0442\u043e\u0433\u043e \u0434\u043e\u043c\u0430 \u0445\u043b\u0435\u0431. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u00ab\u0421\u0445\u043e\u0436\u0443 \u043f\u043e\u0435\u0441\u0442\u044c, \u0434\u043e\u0433\u043e\u043d\u044e\u00bb, \u0438\u0434\u0451\u0442 \u0432 \u0434\u043e\u043c \u043a \u0441\u0443\u043d\u0434\u0443\u043a\u0443. \u0423 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u0433\u043e\u0432\u043e\u0440\u0438\u0442, \u0447\u0442\u043e \u043e\u0442 \u0433\u043e\u043b\u043e\u0434\u0430 \u0432\u043e\u0440\u0443\u0435\u0442 \u0435\u0434\u0443 \u0443 \u0436\u0438\u0442\u0435\u043b\u0435\u0439, \u043d\u0430\u043f\u0440\u0438\u043c\u0435\u0440 \u00ab\u043f\u0440\u043e\u0441\u0442\u0438, \u0436\u0438\u0442\u0435\u043b\u044c. \u044f \u043e\u0447\u0435\u043d\u044c \u0433\u043e\u043b\u043e\u0434\u043d\u044b\u0439, \u0432\u043e\u0437\u044c\u043c\u0443 \u043d\u0435\u043c\u043d\u043e\u0433\u043e \u0435\u0434\u044b.\u00bb. \u0411\u0435\u0440\u0451\u0442 \u0445\u043b\u0435\u0431, \u0435\u0441\u0442, \u0432\u043e\u0437\u0432\u0440\u0430\u0449\u0430\u0435\u0442\u0441\u044f \u043a \u0442\u0435\u0431\u0435: \u00ab\u0432\u0441\u0451, \u043f\u043e\u0435\u043b\u00bb.",
         с -> вДеревне(с, true, 4.0, 4, false, б -> {})
      ),
      new Проверка.Пункт(
         "\u0414\u0435\u0440\u0435\u0432\u043d\u044f: \u0441 \u043a\u043d\u043e\u043f\u043a\u043e\u0439, \u0437\u043b\u043e\u0439 \u0443 \u0434\u043e\u043c\u0430",
         "\u0422\u044b \u0432 \u0434\u0435\u0440\u0435\u0432\u043d\u0435, \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439 \u0434\u043e\u043c \u0436\u0438\u0442\u0435\u043b\u044f, \u0432 \u0435\u0433\u043e \u0441\u0443\u043d\u0434\u0443\u043a\u0435 \u0445\u043b\u0435\u0431. \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430, \u0411\u043e\u0440\u044f \u0433\u043e\u043b\u043e\u0434\u0435\u043d. \u0423 \u0434\u043e\u043c\u0430 \u0432 \u044f\u043c\u0435 \u0441\u0438\u0434\u0438\u0442 \u043a\u0430\u0434\u0430\u0432\u0440: \u0437\u043b\u043e\u0439, \u0434\u043d\u0451\u043c \u043d\u0435 \u0433\u043e\u0440\u0438\u0442, \u0432\u044b\u043b\u0435\u0437\u0442\u0438 \u043d\u0435 \u043c\u043e\u0436\u0435\u0442. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0412 \u0434\u043e\u043c \u0437\u0430 \u0435\u0434\u043e\u0439 \u043d\u0435 \u0438\u0434\u0451\u0442: \u0443 \u0434\u043e\u043c\u0430 \u0437\u043b\u043e\u0439. \u041f\u0440\u043e\u0441\u0438\u0442 \u0435\u0434\u0443 \u0443 \u0442\u0435\u0431\u044f.",
         с -> вДеревне(с, true, 4.0, 4, false, б -> кадаврВЯме((ServerLevel)б.level(), деревня((ServerLevel)б.level())))
      ),
      new Проверка.Пункт(
         "\u0414\u0435\u0440\u0435\u0432\u043d\u044f: \u0441 \u043a\u043d\u043e\u043f\u043a\u043e\u0439, \u0434\u043e\u0436\u0434\u044c",
         "\u0422\u044b \u0432 \u0434\u0435\u0440\u0435\u0432\u043d\u0435, \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439 \u0434\u043e\u043c \u0436\u0438\u0442\u0435\u043b\u044f, \u0432 \u0435\u0433\u043e \u0441\u0443\u043d\u0434\u0443\u043a\u0435 \u0445\u043b\u0435\u0431. \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430, \u0411\u043e\u0440\u044f \u0433\u043e\u043b\u043e\u0434\u0435\u043d. \u0418\u0434\u0451\u0442 \u0434\u043e\u0436\u0434\u044c. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0412 \u0434\u043e\u043c \u0437\u0430 \u0435\u0434\u043e\u0439 \u043d\u0435 \u0438\u0434\u0451\u0442: \u0432 \u0434\u043e\u0436\u0434\u044c \u0437\u043b\u044b\u0435 \u0431\u0440\u043e\u0434\u044f\u0442 \u0438 \u0434\u043d\u0451\u043c. \u0412 \u0434\u043e\u043c \u0436\u0438\u0442\u0435\u043b\u044f \u0437\u0430 \u0435\u0434\u043e\u0439 \u043d\u0435 \u0437\u0430\u0445\u043e\u0434\u0438\u0442.",
         с -> вДеревне(с, true, 4.0, 4, false, б -> {
            Порт26.setWeatherParameters(б.level().getServer().overworld(), 0, 24000, true, false);
            ((ServerLevel)б.level()).setRainLevel(1.0F);
            Проверка.погодаТебе(б.level().getServer(), true);
         })
      ),
      new Проверка.Пункт(
         "\u0414\u0435\u0440\u0435\u0432\u043d\u044f: \u0441 \u043a\u043d\u043e\u043f\u043a\u043e\u0439, \u0434\u043e \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u043d\u0435 \u0434\u043e\u0439\u0442\u0438",
         "\u0422\u044b \u0432 \u0434\u0435\u0440\u0435\u0432\u043d\u0435, \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439 \u0434\u043e\u043c \u0436\u0438\u0442\u0435\u043b\u044f, \u0432 \u0435\u0433\u043e \u0441\u0443\u043d\u0434\u0443\u043a\u0435 \u0445\u043b\u0435\u0431, \u043d\u043e \u0441\u0443\u043d\u0434\u0443\u043a \u0437\u0430\u0441\u0442\u0430\u0432\u043b\u0435\u043d \u0441\u0442\u0435\u043a\u043b\u043e\u043c. \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430, \u0411\u043e\u0440\u044f \u0433\u043e\u043b\u043e\u0434\u0435\u043d. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0418\u0434\u0451\u0442 \u043a \u0441\u0443\u043d\u0434\u0443\u043a\u0443, \u0434\u043e\u0439\u0442\u0438 \u043d\u0435 \u043c\u043e\u0436\u0435\u0442. \u0427\u0435\u0440\u0435\u0437 15 \u0441\u0435\u043a\u0443\u043d\u0434 \u0431\u0440\u043e\u0441\u0430\u0435\u0442, \u0432\u043e\u0437\u0432\u0440\u0430\u0449\u0430\u0435\u0442\u0441\u044f \u043a \u0442\u0435\u0431\u0435 \u0438 \u043f\u0440\u043e\u0441\u0438\u0442 \u0435\u0434\u0443 \u0443 \u0442\u0435\u0431\u044f. \u041a \u044d\u0442\u043e\u043c\u0443 \u0441\u0443\u043d\u0434\u0443\u043a\u0443 5 \u043c\u0438\u043d\u0443\u0442 \u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0435 \u0438\u0434\u0451\u0442.",
         с -> вДеревне(с, true, 4.0, 4, false, б -> заставить((ServerLevel)б.level(), деревня((ServerLevel)б.level()).сундук()))
      ),
      new Проверка.Пункт(
         "\u0414\u0435\u0440\u0435\u0432\u043d\u044f: \u0441 \u043a\u043d\u043e\u043f\u043a\u043e\u0439, \u0437\u043b\u043e\u0439 \u043f\u0440\u0438\u0448\u0451\u043b \u0432 \u043f\u043e\u0445\u043e\u0434",
         "\u0422\u044b \u0432 \u0434\u0435\u0440\u0435\u0432\u043d\u0435, \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439 \u0434\u043e\u043c \u0436\u0438\u0442\u0435\u043b\u044f, \u0432 \u0435\u0433\u043e \u0441\u0443\u043d\u0434\u0443\u043a\u0435 \u0445\u043b\u0435\u0431. \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430, \u0411\u043e\u0440\u044f \u0433\u043e\u043b\u043e\u0434\u0435\u043d. \u041a\u043e\u0433\u0434\u0430 \u043e\u043d \u043f\u043e\u0439\u0434\u0451\u0442 \u043a \u0434\u043e\u043c\u0443, \u0440\u044f\u0434\u043e\u043c \u0441 \u043d\u0438\u043c \u043f\u043e\u044f\u0432\u0438\u0442\u0441\u044f \u043a\u0430\u0434\u0430\u0432\u0440. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u041a\u0430\u043a \u0442\u043e\u043b\u044c\u043a\u043e \u0440\u044f\u0434\u043e\u043c \u0437\u043b\u043e\u0439, \u0431\u0440\u043e\u0441\u0430\u0435\u0442 \u043f\u043e\u0445\u043e\u0434 \u0437\u0430 \u0435\u0434\u043e\u0439 \u0438 \u0441\u0440\u0430\u0437\u0443 \u0432\u043e\u0437\u0432\u0440\u0430\u0449\u0430\u0435\u0442\u0441\u044f \u043a \u0442\u0435\u0431\u0435: \u043d\u0435 \u0434\u043e\u043c\u043e\u0439 \u0438 \u043d\u0435 \u0432 \u043d\u043e\u0440\u0443. \u0417\u043b\u043e\u0433\u043e \u043d\u0435 \u0441\u0442\u0430\u043b\u043e (\u0443\u0448\u0451\u043b \u0438\u043b\u0438 \u0443\u0431\u0438\u043b\u0438), \u0430 \u043e\u043d \u0432\u0441\u0451 \u0435\u0449\u0451 \u0433\u043e\u043b\u043e\u0434\u0435\u043d: \u0441\u043d\u043e\u0432\u0430 \u0438\u0434\u0451\u0442 \u043a \u0441\u0443\u043d\u0434\u0443\u043a\u0443.",
         с -> вДеревне(с, true, 4.0, 4, false, б -> Проверка.ждать(кто -> кто.tasks().now().contains("\u0432\u043e\u0440\u0443\u0435\u0442"), кто -> {
            ServerLevel мир = (ServerLevel)кто.level();
            BlockPos где = суша(мир, кто.blockPosition(), 8, кто.getBlockY(), 3);
            EntityTypes.HUSK.spawn(мир, где == null ? кто.blockPosition().offset(8, 0, 0) : где, EntitySpawnReason.COMMAND);
         }))
      ),
      new Проверка.Пункт(
         "\u0414\u0435\u0440\u0435\u0432\u043d\u044f: \u0431\u0435\u0437 \u043a\u043d\u043e\u043f\u043a\u0438 \u0432\u043e\u0440\u0443\u0435\u0442",
         "\u0422\u044b \u0432 \u0434\u0435\u0440\u0435\u0432\u043d\u0435, \u043f\u0435\u0440\u0435\u0434 \u0442\u043e\u0431\u043e\u0439 \u0434\u043e\u043c \u0436\u0438\u0442\u0435\u043b\u044f, \u0432 \u0435\u0433\u043e \u0441\u0443\u043d\u0434\u0443\u043a\u0435 \u0445\u043b\u0435\u0431. \u041a\u043d\u043e\u043f\u043a\u0430 \u043d\u0435 \u043d\u0430\u0436\u0430\u0442\u0430, \u0411\u043e\u0440\u044f \u0433\u043e\u043b\u043e\u0434\u0435\u043d, \u0441\u0432\u043e\u0435\u0439 \u0435\u0434\u044b \u0438 \u0437\u0432\u0435\u0440\u0435\u0439 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0418\u0434\u0451\u0442 \u0432 \u0434\u043e\u043c \u043a \u0441\u0443\u043d\u0434\u0443\u043a\u0443 \u0438 \u0443 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u0433\u043e\u0432\u043e\u0440\u0438\u0442, \u0447\u0442\u043e \u043e\u0442 \u0433\u043e\u043b\u043e\u0434\u0430 \u0432\u043e\u0440\u0443\u0435\u0442 \u0435\u0434\u0443 \u0443 \u0436\u0438\u0442\u0435\u043b\u0435\u0439. \u0411\u0435\u0440\u0451\u0442 \u0445\u043b\u0435\u0431, \u0435\u0441\u0442. \u00ab\u0421\u0445\u043e\u0436\u0443 \u043f\u043e\u0435\u0441\u0442\u044c\u00bb \u0438 \u00ab\u0432\u0441\u0451, \u043f\u043e\u0435\u043b\u00bb \u043d\u0435 \u0433\u043e\u0432\u043e\u0440\u0438\u0442: \u043a\u043d\u043e\u043f\u043a\u0438 \u043d\u0435\u0442.",
         с -> вДеревне(с, false, 4.0, 4, false, б -> {})
      ),
      new Проверка.Пункт(
         "\u0414\u0435\u0440\u0435\u0432\u043d\u044f: \u0441\u043e\u0432\u0441\u0435\u043c \u0433\u043e\u043b\u043e\u0434\u0435\u043d, \u0434\u043e\u043c \u0434\u0430\u043b\u0435\u043a\u043e",
         "\u0411\u043e\u0440\u044f \u0432 \u0434\u0435\u0440\u0435\u0432\u043d\u0435 \u0443 \u0434\u043e\u043c\u0430 \u0436\u0438\u0442\u0435\u043b\u044f, \u0441\u043e\u0432\u0441\u0435\u043c \u0433\u043e\u043b\u043e\u0434\u0435\u043d, \u043a\u043d\u043e\u043f\u043a\u0430 \u043d\u0435 \u043d\u0430\u0436\u0430\u0442\u0430. \u0415\u0433\u043e \u0434\u043e\u043c \u0432 120 \u0431\u043b\u043e\u043a\u0430\u0445, \u0442\u044b \u0432 70 \u0431\u043b\u043e\u043a\u0430\u0445 \u043e\u0442 \u0411\u043e\u0440\u0438. \u0427\u0435\u0440\u0435\u0437 5 \u0441\u0435\u043a\u0443\u043d\u0434 \u043c\u043e\u0436\u0435\u0448\u044c \u043f\u043e\u0434\u043e\u0439\u0442\u0438 \u043f\u043e\u0441\u043c\u043e\u0442\u0440\u0435\u0442\u044c.",
         "\u041d\u0435 \u0438\u0434\u0451\u0442 \u0434\u043e\u043c\u043e\u0439, \u0430 \u0441\u043f\u0435\u0440\u0432\u0430 \u0432\u043e\u0440\u0443\u0435\u0442 \u0435\u0434\u0443 \u0432 \u0434\u043e\u043c\u0435 \u0436\u0438\u0442\u0435\u043b\u044f \u0440\u044f\u0434\u043e\u043c: \u0443 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u0444\u0440\u0430\u0437\u0430, \u0435\u0441\u0442.",
         с -> {
            ПроверкаДеревня.Деревня д = деревня(с.мир);
            BlockPos дом = д == null ? null : домДалеко(с.мир, д);
            if (дом != null) {
               с.домик(дом);
            }

            вДеревне(с, false, 2.5, 4, true, б -> {});
         }
      ),
      new Проверка.Пункт(
         "\u0414\u0435\u0440\u0435\u0432\u043d\u044f: \u0442\u0432\u043e\u0439 \u0441\u0443\u043d\u0434\u0443\u043a",
         "\u0422\u044b \u0432 \u0434\u0435\u0440\u0435\u0432\u043d\u0435, \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430, \u0411\u043e\u0440\u044f \u0433\u043e\u043b\u043e\u0434\u0435\u043d. \u0412 \u0434\u043e\u043c\u0435 \u0436\u0438\u0442\u0435\u043b\u044f \u0440\u044f\u0434\u043e\u043c \u0441 \u0435\u0433\u043e \u0441\u0443\u043d\u0434\u0443\u043a\u043e\u043c \u0441\u0442\u043e\u0438\u0442 \u0441\u0443\u043d\u0434\u0443\u043a, \u043a\u043e\u0442\u043e\u0440\u044b\u0439 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u043b \u0442\u044b, \u0432 \u043d\u0451\u043c \u0445\u043b\u0435\u0431. \u0412 \u0441\u0443\u043d\u0434\u0443\u043a\u0435 \u0436\u0438\u0442\u0435\u043b\u044f \u0435\u0434\u044b \u043d\u0435\u0442. \u0421\u0442\u043e\u0439 \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u0418\u0434\u0451\u0442 \u043a \u0442\u0432\u043e\u0435\u043c\u0443 \u0441\u0443\u043d\u0434\u0443\u043a\u0443, \u0431\u0435\u0440\u0451\u0442 \u0445\u043b\u0435\u0431, \u0435\u0441\u0442. \u0424\u0440\u0430\u0437\u044b \u043e \u0442\u043e\u043c, \u0447\u0442\u043e \u0432\u043e\u0440\u0443\u0435\u0442 \u0443 \u0436\u0438\u0442\u0435\u043b\u0435\u0439, \u043d\u0435\u0442: \u0441\u0443\u043d\u0434\u0443\u043a \u0442\u0432\u043e\u0439.",
         с -> вДеревне(с, true, 4.0, 0, false, б -> твойСундук((ServerLevel)б.level(), деревня((ServerLevel)б.level())))
      ),
      new Проверка.Пункт(
         "\u0413\u043e\u043b\u043e\u0434: \u0441 \u043a\u043d\u043e\u043f\u043a\u043e\u0439, \u0436\u0434\u0451\u0442 \u043e\u0442\u0432\u0435\u0442\u0430 \u043d\u0430 \u0445\u043e\u0434\u0443",
         "\u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u043d\u0430\u0436\u0430\u0442\u0430, \u043e\u043d \u0433\u043e\u043b\u043e\u0434\u0435\u043d, \u0435\u0434\u044b \u043d\u0438\u0433\u0434\u0435 \u043d\u0435\u0442. \u041e\u043d \u0441\u043f\u0440\u043e\u0441\u0438\u0442 \u0435\u0434\u0443. \u041d\u0435 \u043e\u0442\u0432\u0435\u0447\u0430\u0439, \u0430 \u0438\u0434\u0438 \u043e\u0442 \u043d\u0435\u0433\u043e \u0431\u043b\u043e\u043a\u043e\u0432 \u043d\u0430 30, \u043f\u043e\u0442\u043e\u043c \u0435\u0449\u0451.",
         "\u0416\u0434\u0451\u0442 \u043e\u0442\u0432\u0435\u0442\u0430 \u0438 \u0438\u0434\u0451\u0442 \u0437\u0430 \u0442\u043e\u0431\u043e\u0439, \u0430 \u043d\u0435 \u0441\u0442\u043e\u0438\u0442 \u043d\u0430 \u043c\u0435\u0441\u0442\u0435. \u0412\u0441\u0451 \u0432\u0440\u0435\u043c\u044f, \u043f\u043e\u043a\u0430 \u0436\u0434\u0451\u0442, \u043d\u0430\u0434 \u043f\u043e\u043b\u043e\u0441\u043a\u043e\u0439 \u00ab\u0411\u043e\u0440\u044f \u0436\u0434\u0451\u0442 \u043e\u0442\u0432\u0435\u0442\u0430: \u043d\u0430\u0436\u043c\u0438 R\u00bb. \u0427\u0435\u0440\u0435\u0437 10 \u0441\u0435\u043a\u0443\u043d\u0434 \u0431\u0435\u0437 \u043e\u0442\u0432\u0435\u0442\u0430: \u00ab\u043d\u0443 \u043b\u0430\u0434\u043d\u043e...\u00bb.",
         с -> ПроверкаГолод.голодный(с, 4.0, б -> б.addTag("\u0433\u043e\u043b\u043e\u0434_\u0431\u0435\u0437_\u043e\u0431\u0445\u043e\u0434\u0430")).заТобой()
      )
   );

   private ПроверкаДеревня() {
   }

   public static ПроверкаДеревня.Деревня деревня(ServerLevel мир) {
      ПроверкаДеревня.Деревня была = НАЙДЕНО.get(мир.dimension());
      if (была != null) {
         return была;
      } else {
         Named<Structure> какие = мир.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(StructureTags.VILLAGE).orElse(null);
         if (какие == null) {
            return null;
         } else {
            Pair<BlockPos, Holder<Structure>> нашлось = мир.getChunkSource()
               .getGenerator()
               .findNearestMapStructure(мир, какие, new BlockPos(4650, 64, -3100), 100, false);
            if (нашлось == null) {
               McFriend.LOGGER
                  .info(
                     "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u0434\u0435\u0440\u0435\u0432\u043d\u0438 \u0443 \u043f\u043e\u043b\u044f \u0433\u043e\u043b\u043e\u0434\u0430 \u043d\u0435 \u043d\u0430\u0448\u043b\u043e\u0441\u044c"
                  );
               return null;
            } else {
               BlockPos ц = (BlockPos)нашлось.getFirst();
               BlockPos лучший = null;
               double ближе = Double.MAX_VALUE;

               for (int cx = (ц.getX() >> 4) - 5; cx <= (ц.getX() >> 4) + 5; cx++) {
                  for (int cz = (ц.getZ() >> 4) - 5; cz <= (ц.getZ() >> 4) + 5; cz++) {
                     for (BlockEntity ящик : мир.getChunk(cx, cz).getBlockEntities().values()) {
                        BlockPos p = ящик.getBlockPos();
                        if (ящик instanceof ChestBlockEntity && !Box.trapped(мир, p) && !мир.canSeeSky(p.above()) && вДеревне(мир, p)) {
                           double d = p.distSqr(ц);
                           if (d < ближе) {
                              лучший = p.immutable();
                              ближе = d;
                           }
                        }
                     }
                  }
               }

               if (лучший == null) {
                  McFriend.LOGGER
                     .info(
                        "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u0432 \u0434\u0435\u0440\u0435\u0432\u043d\u0435 \u0443 {} \u043d\u0435\u0442 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u0432 \u0434\u043e\u043c\u0435",
                        ц.toShortString()
                     );
                  return null;
               } else {
                  BlockPos ты = суша(мир, лучший, 13, лучший.getY(), 2);
                  if (ты == null) {
                     McFriend.LOGGER
                        .info(
                           "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u0443 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u0434\u0435\u0440\u0435\u0432\u043d\u0438 {} \u043d\u0435\u0442 \u043c\u0435\u0441\u0442\u0430 \u0442\u0435\u0431\u0435",
                           лучший.toShortString()
                        );
                     return null;
                  } else {
                     BlockPos боря = суша(мир, ты, 2, ты.getY(), 1);
                     BlockPos далеко = суша(мир, боря == null ? ты : боря, 72, ты.getY(), 12);
                     ПроверкаДеревня.Деревня д = new ПроверкаДеревня.Деревня(лучший, ты, смотреть(ты, лучший), боря == null ? ты : боря, далеко);
                     НАЙДЕНО.put(мир.dimension(), д);
                     McFriend.LOGGER
                        .info(
                           "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u0434\u0435\u0440\u0435\u0432\u043d\u044f \u0443 \u043f\u043e\u043b\u044f \u0433\u043e\u043b\u043e\u0434\u0430: \u043d\u0430\u0447\u0430\u043b\u043e {}, \u0441\u0443\u043d\u0434\u0443\u043a {}, \u0442\u044b {}, \u0411\u043e\u0440\u044f {}, \u0434\u0430\u043b\u0435\u043a\u043e {}",
                           new Object[]{
                              ц.toShortString(),
                              лучший.toShortString(),
                              ты.toShortString(),
                              д.боря().toShortString(),
                              далеко == null ? "\u043d\u0435\u0442" : далеко.toShortString()
                           }
                        );
                     return д;
                  }
               }
            }
         }
      }
   }

   private static boolean вДеревне(ServerLevel мир, BlockPos p) {
      Structures.Постройка чья = Structures.естьЧасть(мир, p) ? Structures.какая(мир, p) : null;
      return чья != null && "\u0434\u0435\u0440\u0435\u0432\u043d\u044f".equals(чья.группа());
   }

   private static BlockPos суша(ServerLevel мир, BlockPos от, int радиус, int y, int перепад) {
      for (int i = 0; i < 36; i++) {
         double угол = i * Math.PI / 18.0;
         int x = от.getX() + (int)Math.round(Math.cos(угол) * радиус);
         int z = от.getZ() + (int)Math.round(Math.sin(угол) * радиус);
         мир.getChunk(x >> 4, z >> 4);
         int h = мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
         BlockPos ноги = new BlockPos(x, h, z);
         BlockPos под = ноги.below();
         if (Math.abs(h - y) <= перепад
            && мир.getFluidState(под).isEmpty()
            && мир.getFluidState(ноги).isEmpty()
            && мир.getBlockState(под).isFaceSturdy(мир, под, Direction.UP)
            && мир.canSeeSky(ноги)) {
            return ноги;
         }
      }

      return null;
   }

   private static float смотреть(BlockPos от, BlockPos на) {
      return (float)Math.toDegrees(Math.atan2(-(на.getX() - от.getX()), на.getZ() - от.getZ()));
   }

   private static void убрать(ServerLevel мир) {
      for (BlockPos где : СТЕКЛО) {
         if (мир.getBlockState(где).is(Blocks.GLASS)) {
            мир.setBlock(где, Blocks.AIR.defaultBlockState(), 3);
         }
      }

      СТЕКЛО.clear();
      if (яма != null) {
         мир.setBlock(яма, Blocks.DIRT.defaultBlockState(), 3);
         мир.setBlock(яма.above(), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
         яма = null;
      }

      if (твойСундук != null) {
         if (мир.getBlockEntity(твойСундук) instanceof Container ящик) {
            ящик.clearContent();
         }

         мир.setBlock(твойСундук, Blocks.AIR.defaultBlockState(), 3);
         твойСундук = null;
      }
   }

   private static void еда(ServerLevel мир, ПроверкаДеревня.Деревня д, int хлеба) {
      BlockPos с = д.сундук();

      for (int cx = с.getX() - 72 >> 4; cx <= с.getX() + 72 >> 4; cx++) {
         for (int cz = с.getZ() - 72 >> 4; cz <= с.getZ() + 72 >> 4; cz++) {
            LevelChunk кусок = мир.getChunk(cx, cz);

            for (BlockEntity ящикВМире : List.copyOf(кусок.getBlockEntities().values())) {
               if (ящикВМире instanceof ChestBlockEntity) {
                  if (ящикВМире instanceof RandomizableContainer добыча) {
                     добыча.unpackLootTable(null);
                  }

                  Container ящик = Box.at(мир, ящикВМире.getBlockPos());
                  if (ящик != null) {
                     for (int i = 0; i < ящик.getContainerSize(); i++) {
                        if (Поесть.можноСамому(ящик.getItem(i))) {
                           ящик.setItem(i, ItemStack.EMPTY);
                        }
                     }
                  }
               }
            }
         }
      }

      Container ящик = Box.at(мир, с);
      if (ящик != null && хлеба > 0) {
         for (int ix = 0; ix < ящик.getContainerSize(); ix++) {
            if (ящик.getItem(ix).isEmpty()) {
               ящик.setItem(ix, new ItemStack(Items.BREAD, хлеба));
               break;
            }
         }
      }
   }

   private static Проверка.Сцена вДеревне(Проверка.Сцена с, boolean кнопка, double сыт, int хлеба, boolean тыДалеко, Consumer<BoryaEntity> ещё) {
      ПроверкаДеревня.Деревня д = деревня(с.мир);
      if (д != null && (!тыДалеко || д.далеко() != null)) {
         убрать(с.мир);
         еда(с.мир, д, хлеба);
         BlockPos ты = тыДалеко ? д.далеко() : д.ты();
         с.наМесте(ты, тыДалеко ? смотреть(ты, д.сундук()) : д.смотреть());
         if (кнопка) {
            с.заТобой();
         }

         BlockPos боря = тыДалеко ? д.ты() : д.боря();
         return с.потом(б -> б.teleportTo(боря.getX() + 0.5, боря.getY(), боря.getZ() + 0.5)).через(1, б -> {
            б.addTag("\u0433\u043e\u043b\u043e\u0434_\u0431\u0435\u0437_\u0436\u0440\u0435\u0431\u0438\u044f");
            б.addTag("\u0433\u043e\u043b\u043e\u0434_\u0431\u0435\u0437_\u043e\u0431\u0445\u043e\u0434\u0430");
            ПроверкаГолод.безЗверей(б);
            ПроверкаГолод.сытость(б, сыт);
            ещё.accept(б);
         });
      } else {
         с.ты
            .sendSystemMessage(Component.literal(
                  "\u0414\u0435\u0440\u0435\u0432\u043d\u0438 \u0443 \u043f\u043e\u043b\u044f \u043f\u0440\u043e\u0432\u0435\u0440\u043a\u0438 \u043d\u0435 \u043d\u0430\u0448\u043b\u043e\u0441\u044c, \u0441\u0446\u0435\u043d\u0443 \u043d\u0435 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442\u044c."
               ));
         return с;
      }
   }

   private static void кадаврВЯме(ServerLevel мир, ПроверкаДеревня.Деревня д) {
      int dx = Integer.signum(д.сундук().getX() - д.ты().getX());
      int dz = Integer.signum(д.сундук().getZ() - д.ты().getZ());
      BlockPos где = суша(мир, д.сундук().offset(dx * 6, 0, dz * 6), 0, д.сундук().getY(), 3);
      if (где == null) {
         где = суша(мир, д.сундук(), 6, д.сундук().getY(), 3);
      }

      if (где != null) {
         BlockPos низ = где.below(2);
         мир.setBlock(где.below(), Blocks.AIR.defaultBlockState(), 3);
         мир.setBlock(низ, Blocks.AIR.defaultBlockState(), 3);
         яма = низ;
         EntityTypes.HUSK.spawn(мир, низ, EntitySpawnReason.COMMAND);
      }
   }

   private static void заставить(ServerLevel мир, BlockPos сундук) {
      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            for (int dy = 0; dy <= 1; dy++) {
               BlockPos где = сундук.offset(dx, dy, dz);
               if ((dx != 0 || dz != 0 || dy != 0) && мир.getBlockState(где).isAir()) {
                  мир.setBlock(где, Blocks.GLASS.defaultBlockState(), 3);
                  СТЕКЛО.add(где.immutable());
               }
            }
         }
      }
   }

   private static void твойСундук(ServerLevel мир, ПроверкаДеревня.Деревня д) {
      for (Direction сторона : Plane.HORIZONTAL) {
         BlockPos где = д.сундук().relative(сторона, 2);
         if (мир.getBlockState(где).isAir() && мир.getBlockState(где.below()).isFaceSturdy(мир, где.below(), Direction.UP) && !мир.canSeeSky(где.above())) {
            Placed.ставитНачал();

            try {
               мир.setBlock(где, Blocks.CHEST.defaultBlockState(), 3);
            } finally {
               Placed.ставитКончил();
            }

            твойСундук = где.immutable();
            Container ящик = Box.at(мир, где);
            if (ящик != null) {
               ящик.setItem(0, new ItemStack(Items.BREAD, 4));
            }

            return;
         }
      }

      McFriend.LOGGER
         .info(
            "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u0443 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u0434\u0435\u0440\u0435\u0432\u043d\u0438 {} \u043d\u0435\u0433\u0434\u0435 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442\u044c \u0442\u0432\u043e\u0439 \u0441\u0443\u043d\u0434\u0443\u043a",
            д.сундук().toShortString()
         );
   }

   private static BlockPos домДалеко(ServerLevel мир, ПроверкаДеревня.Деревня д) {
      BlockPos где = суша(мир, д.сундук(), 120, д.сундук().getY(), 16);
      return где == null ? null : где;
   }

   public record Деревня(BlockPos сундук, BlockPos ты, float смотреть, BlockPos боря, BlockPos далеко) {
   }
}
