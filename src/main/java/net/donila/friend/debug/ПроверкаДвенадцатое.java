package net.donila.friend.debug;

import net.minecraft.world.entity.EntitySpawnReason;
import net.donila.friend.port.Порт26;
import net.minecraft.world.entity.EntityTypes;
import java.lang.reflect.Field;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.OwnLoading;
import net.donila.friend.mind.Settings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ПроверкаДвенадцатое {
   static final int ПОЛЕ_X = 4780;
   static final int ПОЛЕ_Z = -3100;
   static final int СУША_X = 4604;
   static final int СУША_Z = -2876;
   static final int ДАЛЬ_X = 4366;
   static final int ДАЛЬ_Z = -2888;
   static final int У_МОРЯ_X = 1785;
   static final int У_МОРЯ_Z = -626;
   static final int ОЗЕРО_X = 4600;
   static final int ОЗЕРО_Z = -3150;
   static final BlockPos ДЕРЕВО = new BlockPos(1803, 70, -835);
   public static final List<Проверка.Пункт> ПУНКТЫ = List.of(
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430: \u0435\u0434\u0430 \u043e\u0442 \u0442\u0435\u0431\u044f, \u043f\u043e\u043a\u0430 \u0438\u0449\u0435\u0442 \u0437\u0432\u0435\u0440\u044f",
         "\u0411\u043e\u0440\u044f \u0433\u043e\u043b\u043e\u0434\u0435\u043d \u0438 \u0438\u0449\u0435\u0442 \u0437\u0432\u0435\u0440\u044f, \u0437\u0432\u0435\u0440\u0435\u0439 \u0432\u043e\u043a\u0440\u0443\u0433 \u043d\u0435\u0442. \u0423 \u0442\u0435\u0431\u044f 4 \u0436\u0430\u0440\u0435\u043d\u044b\u0435 \u043a\u0443\u0440\u0438\u0446\u044b. \u041f\u043e\u0434\u043e\u0439\u0434\u0438 \u043a \u0411\u043e\u0440\u0435, \u043f\u043e\u043a\u0430 \u043e\u043d \u0438\u0449\u0435\u0442, \u0438 \u043a\u0438\u043d\u044c \u0435\u043c\u0443 \u043e\u0434\u043d\u0443 (Q), \u0433\u043b\u044f\u0434\u044f \u043d\u0430 \u043d\u0435\u0433\u043e, \u0445\u043e\u0442\u044c \u043d\u0430 \u0431\u0435\u0433\u0443.",
         "\u0411\u0440\u043e\u0441\u0430\u0435\u0442 \u0438\u0441\u043a\u0430\u0442\u044c, \u0438\u0434\u0451\u0442 \u043a \u043a\u0443\u0440\u0438\u0446\u0435 \u0438 \u0441\u0440\u0430\u0437\u0443 \u0431\u0435\u0440\u0451\u0442 \u0435\u0451, \u0431\u043b\u0430\u0433\u043e\u0434\u0430\u0440\u0438\u0442 \u0438 \u0435\u0441\u0442. \u041f\u043e\u043a\u0430 \u0442\u044b \u043d\u0435 \u043a\u0438\u043d\u0443\u043b, \u0445\u043e\u0434\u0438\u0442 \u043f\u043e \u043e\u043a\u0440\u0443\u0433\u0435, \u0438\u0449\u0435\u0442 \u0437\u0432\u0435\u0440\u044f.",
         с -> ПроверкаГолод.голодный(с, 4.0, б -> тебе(с, new ItemStack(Items.COOKED_CHICKEN, 4)))
      ),
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430: \u0434\u043e\u043b\u0433\u043e \u0448\u0451\u043b \u043a \u0442\u0435\u0431\u0435",
         "\u0411\u043e\u0440\u044f \u0432 70 \u0431\u043b\u043e\u043a\u0430\u0445 \u043a \u0437\u0430\u043f\u0430\u0434\u0443 \u043e\u0442 \u0442\u0435\u0431\u044f \u0438 \u0431\u0443\u0434\u0442\u043e \u0443\u0436\u0435 10 \u043c\u0438\u043d\u0443\u0442 \u0438\u0434\u0451\u0442 \u043a \u0442\u0435\u0431\u0435. \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u0432\u043a\u043b\u044e\u0447\u0435\u043d\u0430. \u0421\u0442\u043e\u0439 \u043d\u0430 \u043c\u0435\u0441\u0442\u0435 \u0438 \u0436\u0434\u0438, \u043f\u043e\u043a\u0430 \u043e\u043d \u0434\u043e\u0439\u0434\u0451\u0442.",
         "\u0418\u0434\u0451\u0442 \u043a \u0442\u0435\u0431\u0435 (\u043c\u043e\u0436\u0435\u0442 \u043d\u0435\u0437\u0430\u043c\u0435\u0442\u043d\u043e \u043f\u043e\u044f\u0432\u0438\u0442\u044c\u0441\u044f \u043f\u043e\u0431\u043b\u0438\u0436\u0435). \u041f\u043e\u0434\u043e\u0439\u0434\u044f, \u0440\u0430\u0434\u043e\u0441\u0442\u043d\u043e \u0433\u043e\u0432\u043e\u0440\u0438\u0442, \u0447\u0442\u043e \u0434\u043e\u043b\u0433\u043e \u0448\u0451\u043b, \u043d\u0430\u043f\u0440\u0438\u043c\u0435\u0440 \u00ab\u041d\u0430\u043a\u043e\u043d\u0435\u0446-\u0442\u043e \u043c\u044b \u0432\u043c\u0435\u0441\u0442\u0435! \u042f \u0442\u0430\u043a \u0441\u043a\u0443\u0447\u0430\u043b.\u00bb. \u041e\u0434\u0438\u043d \u0440\u0430\u0437.",
         с -> с.поле(4780, -3100, 70).заТобой().через(5, б -> б.разлука().врозь(12040L))
      ),
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430: \u043f\u043e\u0434 \u0434\u0435\u0440\u0435\u0432\u043e\u043c \u043f\u043e\u0441\u043b\u0435 \u0434\u043e\u0436\u0434\u044f",
         "\u0411\u043e\u0440\u044f \u043f\u043e\u0434 \u0442\u0435\u043c \u0441\u0430\u043c\u044b\u043c \u0434\u0435\u0440\u0435\u0432\u043e\u043c \u0438\u0437 \u0438\u0433\u0440\u044b, \u043d\u0430 \u043e\u0441\u0442\u0440\u043e\u0432\u0435. \u0422\u044b \u043d\u0430 \u0431\u0435\u0440\u0435\u0433\u0443 \u0432 210 \u0431\u043b\u043e\u043a\u0430\u0445 \u043a \u044e\u0433\u0443. \u0418\u0434\u0451\u0442 \u0434\u043e\u0436\u0434\u044c, \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u0432\u043a\u043b\u044e\u0447\u0435\u043d\u0430. \u0427\u0435\u0440\u0435\u0437 15 \u0441\u0435\u043a\u0443\u043d\u0434 \u0434\u043e\u0436\u0434\u044c \u043a\u043e\u043d\u0447\u0438\u0442\u0441\u044f. \u041e\u0442\u043a\u0440\u043e\u0439 \u043e\u043a\u043d\u043e \u043d\u0430 H \u0438 \u0441\u043c\u043e\u0442\u0440\u0438.",
         "\u041a\u043e\u043d\u0447\u0438\u043b\u0441\u044f \u0434\u043e\u0436\u0434\u044c, \u0438 \u0411\u043e\u0440\u044f \u0441\u0440\u0430\u0437\u0443 \u0432\u044b\u0445\u043e\u0434\u0438\u0442 \u0438\u0437-\u043f\u043e\u0434 \u0434\u0435\u0440\u0435\u0432\u0430 \u0438 \u0438\u0434\u0451\u0442 \u043a \u0442\u0435\u0431\u0435, \u0434\u0430\u043b\u044c\u0448\u0435 \u043f\u043b\u044b\u0432\u0451\u0442: \u0432 \u043e\u043a\u043d\u0435 \u00ab\u0413\u0434\u0435 \u043e\u043d: \u0432 N \u0431\u043b\u043e\u043a\u0430\u0445 \u043e\u0442 \u0442\u0435\u0431\u044f\u00bb, \u0438 N \u0441\u0442\u0430\u043d\u043e\u0432\u0438\u0442\u0441\u044f \u043c\u0435\u043d\u044c\u0448\u0435. \u041d\u0430 \u043c\u0435\u0441\u0442\u0435 \u043d\u0435 \u0441\u0442\u043e\u0438\u0442.",
         ПроверкаДвенадцатое::подДеревом
      ),
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430: \u043e\u043a\u043d\u043e H, \u0411\u043e\u0440\u044f \u0438\u0437\u0434\u0430\u043b\u0435\u043a\u0430",
         "\u0411\u043e\u0440\u044f \u0432 240 \u0431\u043b\u043e\u043a\u0430\u0445 \u043a \u0437\u0430\u043f\u0430\u0434\u0443 \u0438 \u0438\u0434\u0451\u0442 \u043a \u0442\u0435\u0431\u0435, \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb \u0432\u043a\u043b\u044e\u0447\u0435\u043d\u0430. \u041e\u0442\u043a\u0440\u043e\u0439 \u043e\u043a\u043d\u043e \u043d\u0430 H \u0438 \u0441\u043c\u043e\u0442\u0440\u0438 \u043c\u0438\u043d\u0443\u0442\u0443.",
         "\u0411\u043e\u0440\u044f \u0432 \u043e\u043a\u043d\u0435 \u0438\u0434\u0451\u0442 \u0440\u043e\u0432\u043d\u043e, \u0431\u0435\u0437 \u0440\u044b\u0432\u043a\u043e\u0432. \u0413\u043e\u043b\u043e\u0432\u0430 \u0441\u043c\u043e\u0442\u0440\u0438\u0442 \u0442\u0443\u0434\u0430, \u043a\u0443\u0434\u0430 \u043e\u043d \u0438\u0434\u0451\u0442, \u0430 \u043d\u0435 \u0432 \u0442\u0432\u043e\u044e \u0441\u0442\u043e\u0440\u043e\u043d\u0443. \u0412 \u0440\u0430\u043c\u043a\u0435 \u00ab\u0413\u0434\u0435 \u043e\u043d: \u0432 N \u0431\u043b\u043e\u043a\u0430\u0445 \u043e\u0442 \u0442\u0435\u0431\u044f\u00bb, N \u0441\u0442\u0430\u043d\u043e\u0432\u0438\u0442\u0441\u044f \u043c\u0435\u043d\u044c\u0448\u0435.",
         с -> далеко(с).заТобой().через(3, ПроверкаДвенадцатое::неБылРядом)
      ),
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430: \u043e\u043a\u043d\u043e H, \u0411\u043e\u0440\u044f \u043f\u043e\u0434 \u0432\u043e\u0434\u043e\u0439",
         "\u0411\u043e\u0440\u044f \u043d\u044b\u0440\u043d\u0443\u043b \u0432 \u043e\u0437\u0435\u0440\u043e \u043f\u0440\u044f\u043c\u043e \u0443 \u0442\u0435\u0431\u044f. \u0421\u0440\u0430\u0437\u0443 \u043e\u0442\u043a\u0440\u043e\u0439 \u043e\u043a\u043d\u043e \u043d\u0430 H. \u041f\u043e\u043a\u0430 \u043e\u043d \u0433\u043b\u0443\u0431\u043e\u043a\u043e, \u043a\u0430\u043c\u0435\u0440\u0430 \u043e\u043a\u043d\u0430 \u043f\u043e\u0434 \u0432\u043e\u0434\u043e\u0439; \u0443 \u043f\u043e\u0432\u0435\u0440\u0445\u043d\u043e\u0441\u0442\u0438 \u043e\u043f\u0443\u0441\u0442\u0438 \u0435\u0451 \u043c\u044b\u0448\u044c\u044e.",
         "\u041a\u0430\u043c\u0435\u0440\u0430 \u043e\u043a\u043d\u0430 \u043f\u043e\u0434 \u0432\u043e\u0434\u043e\u0439: \u0432\u0441\u0451 \u0432 \u0441\u0438\u043d\u0435\u0439 \u0434\u044b\u043c\u043a\u0435 \u0446\u0432\u0435\u0442\u0430 \u0432\u043e\u0434\u044b, \u043a\u0430\u043a \u0432 \u0438\u0433\u0440\u0435, \u0432\u0438\u0434\u043d\u043e \u0431\u043b\u0438\u0436\u0435, \u043d\u0435\u0431\u0430 \u043d\u0435\u0442. \u0421\u043f\u0435\u0440\u0432\u0430 \u0442\u0435\u043c\u043d\u0435\u0435 \u0438 \u0433\u0443\u0449\u0435, \u0447\u0435\u0440\u0435\u0437 \u043d\u0435\u0441\u043a\u043e\u043b\u044c\u043a\u043e \u0441\u0435\u043a\u0443\u043d\u0434 \u0441\u0432\u0435\u0442\u043b\u0435\u0435, \u043a\u0430\u043a \u0443 \u0442\u0435\u0431\u044f, \u043a\u043e\u0433\u0434\u0430 \u043d\u044b\u0440\u044f\u0435\u0448\u044c. \u0411\u043e\u0440\u044e \u0432\u0438\u0434\u043d\u043e. \u041a\u0430\u043c\u0435\u0440\u0430 \u043d\u0430\u0434 \u0432\u043e\u0434\u043e\u0439: \u0411\u043e\u0440\u044e \u0432\u0438\u0434\u043d\u043e \u0441\u043a\u0432\u043e\u0437\u044c \u0432\u043e\u0434\u0443, \u043a\u0440\u0443\u0433\u043b\u043e\u0439 \u0434\u044b\u0440\u044b \u0432 \u0432\u043e\u0434\u0435 \u043d\u0435\u0442.",
         с -> с.уОзера(4600, -3150).через(10, б -> {
            int y = рельеф(с.мир, 4600, -3150);
            б.teleportTo(4600.5, y - 4, -3155.5);
         })
      ),
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430: \u043e\u043a\u043d\u043e H, \u0432\u0435\u0449\u0438 \u0440\u044f\u0434\u043e\u043c \u0441 \u0411\u043e\u0440\u0435\u0439",
         "\u0411\u043e\u0440\u044f \u0440\u044f\u0434\u043e\u043c \u0438 \u0436\u0434\u0451\u0442. \u0412\u043e\u043a\u0440\u0443\u0433 \u043d\u0435\u0433\u043e \u0432\u0435\u0449\u0438 \u043d\u0430 \u0437\u0435\u043c\u043b\u0435, \u0441\u0442\u0440\u0435\u043b\u0430, \u043b\u043e\u0434\u043a\u0430, \u0432\u0430\u0433\u043e\u043d\u0435\u0442\u043a\u0430 \u0438 \u0448\u0430\u0440\u0438\u043a\u0438 \u043e\u043f\u044b\u0442\u0430. \u041e\u0442\u043a\u0440\u043e\u0439 \u043e\u043a\u043d\u043e \u043d\u0430 H, \u043f\u043e\u043a\u0440\u0443\u0442\u0438 \u043a\u0430\u043c\u0435\u0440\u0443 \u043c\u044b\u0448\u044c\u044e.",
         "\u0412 \u043e\u043a\u043d\u0435 \u0432\u0438\u0434\u043d\u043e \u0438 \u0432\u0435\u0449\u0438 \u043d\u0430 \u0437\u0435\u043c\u043b\u0435 (\u043a\u0440\u0443\u0442\u044f\u0442\u0441\u044f), \u0438 \u0441\u0442\u0440\u0435\u043b\u0443, \u0438 \u043b\u043e\u0434\u043a\u0443, \u0438 \u0432\u0430\u0433\u043e\u043d\u0435\u0442\u043a\u0443, \u0438 \u0448\u0430\u0440\u0438\u043a\u0438 \u043e\u043f\u044b\u0442\u0430. \u041c\u0438\u0440 \u0432 \u043e\u043a\u043d\u0435 \u0432\u0438\u0434\u0435\u043d \u0434\u0430\u043b\u044c\u0448\u0435, \u0447\u0435\u043c \u0440\u0430\u043d\u044c\u0448\u0435: \u0434\u043e 30 \u0431\u043b\u043e\u043a\u043e\u0432 \u043e\u0442 \u0411\u043e\u0440\u0438, \u043f\u043e\u0442\u043e\u043c \u0434\u044b\u043c\u043a\u0430.",
         с -> рядом(с, 6).подождиМеня().через(20, ПроверкаДвенадцатое::вещиВокруг)
      ),
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430: \u043e\u043a\u043d\u043e H, \u0432\u0435\u0449\u0438 \u0443 \u0411\u043e\u0440\u0438 \u0438\u0437\u0434\u0430\u043b\u0435\u043a\u0430",
         "\u0411\u043e\u0440\u044f \u0432 240 \u0431\u043b\u043e\u043a\u0430\u0445 \u043a \u0437\u0430\u043f\u0430\u0434\u0443, \u0436\u0434\u0451\u0442 \u043d\u0430 \u043c\u0435\u0441\u0442\u0435, \u0432\u043e\u043a\u0440\u0443\u0433 \u043d\u0435\u0433\u043e \u0432\u0435\u0449\u0438 \u043d\u0430 \u0437\u0435\u043c\u043b\u0435, \u0441\u0442\u0440\u0435\u043b\u0430, \u043b\u043e\u0434\u043a\u0430, \u0432\u0430\u0433\u043e\u043d\u0435\u0442\u043a\u0430 \u0438 \u0448\u0430\u0440\u0438\u043a\u0438 \u043e\u043f\u044b\u0442\u0430. \u041e\u0442\u043a\u0440\u043e\u0439 \u043e\u043a\u043d\u043e \u043d\u0430 H.",
         "\u0412\u0441\u0451 \u0442\u043e \u0436\u0435 \u0432\u0438\u0434\u043d\u043e \u0438 \u0438\u0437\u0434\u0430\u043b\u0435\u043a\u0430: \u0432\u0435\u0449\u0438 \u043d\u0430 \u0437\u0435\u043c\u043b\u0435, \u0441\u0442\u0440\u0435\u043b\u0430, \u043b\u043e\u0434\u043a\u0430, \u0432\u0430\u0433\u043e\u043d\u0435\u0442\u043a\u0430, \u0448\u0430\u0440\u0438\u043a\u0438 \u043e\u043f\u044b\u0442\u0430; \u0411\u043e\u0440\u044f \u0441\u0442\u043e\u0438\u0442 \u0440\u043e\u0432\u043d\u043e, \u0431\u0435\u0437 \u0440\u044b\u0432\u043a\u043e\u0432.",
         с -> далеко(с).подождиМеня().через(40, ПроверкаДвенадцатое::вещиВокруг)
      ),
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430: \u043e\u043a\u043d\u043e H, \u0447\u0430\u0441\u0442\u0438\u0446\u044b \u0440\u044f\u0434\u043e\u043c",
         "\u0411\u043e\u0440\u044f \u0440\u044f\u0434\u043e\u043c \u0438 \u0436\u0434\u0451\u0442, \u0432 \u0434\u0432\u0443\u0445 \u0448\u0430\u0433\u0430\u0445 \u043e\u0442 \u043d\u0435\u0433\u043e \u0433\u043e\u0440\u0438\u0442 \u043a\u043e\u0441\u0442\u0451\u0440. \u0412 \u0440\u0443\u043a\u0435 \u0443 \u0442\u0435\u0431\u044f \u043b\u043e\u043f\u0430\u0442\u0430. \u041e\u0442\u043a\u0440\u043e\u0439 \u043e\u043a\u043d\u043e \u043d\u0430 H, \u043f\u043e\u0441\u043c\u043e\u0442\u0440\u0438 \u043d\u0430 \u0434\u044b\u043c, \u043f\u043e\u0442\u043e\u043c \u0437\u0430\u043a\u0440\u043e\u0439 \u043e\u043a\u043d\u043e, \u0432\u0441\u043a\u043e\u043f\u0430\u0439 \u043f\u0430\u0440\u0443 \u0431\u043b\u043e\u043a\u043e\u0432 \u0437\u0435\u043c\u043b\u0438 \u0440\u044f\u0434\u043e\u043c \u0441 \u0411\u043e\u0440\u0435\u0439 \u0438 \u0441\u043d\u043e\u0432\u0430 \u043e\u0442\u043a\u0440\u043e\u0439 \u043e\u043a\u043d\u043e.",
         "\u0412 \u043e\u043a\u043d\u0435 \u0432\u0438\u0434\u0435\u043d \u0434\u044b\u043c \u043a\u043e\u0441\u0442\u0440\u0430. \u041a\u043e\u0433\u0434\u0430 \u043a\u043e\u043f\u0430\u0435\u0448\u044c \u0440\u044f\u0434\u043e\u043c \u0441 \u0411\u043e\u0440\u0435\u0439, \u0432 \u043e\u043a\u043d\u0435 \u0432\u0438\u0434\u043d\u043e, \u043a\u0430\u043a \u043b\u0435\u0442\u044f\u0442 \u043a\u0440\u043e\u0448\u043a\u0438 \u0437\u0435\u043c\u043b\u0438 (\u043e\u0442\u043a\u0440\u043e\u0439 \u043e\u043a\u043d\u043e \u0441\u0440\u0430\u0437\u0443 \u043f\u043e\u0441\u043b\u0435 \u0443\u0434\u0430\u0440\u0430).",
         с -> рядом(с, 4).подождиМеня().вРуку(Items.IRON_SHOVEL).через(20, ПроверкаДвенадцатое::костёр)
      ),
      new Проверка.Пункт(
         "\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430: \u043e\u043a\u043d\u043e H, \u0447\u0430\u0441\u0442\u0438\u0446\u044b \u0443 \u0411\u043e\u0440\u0438 \u0438\u0437\u0434\u0430\u043b\u0435\u043a\u0430",
         "\u0411\u043e\u0440\u044f \u0432 240 \u0431\u043b\u043e\u043a\u0430\u0445 \u043a \u0437\u0430\u043f\u0430\u0434\u0443, \u0442\u044b \u0431\u0443\u0434\u0442\u043e \u043e\u0442\u043f\u0443\u0441\u0442\u0438\u043b \u0435\u0433\u043e \u0442\u0430\u043c \u043a\u043d\u043e\u043f\u043a\u043e\u0439 \u00ab\u041c\u043e\u0436\u0435\u0448\u044c \u043d\u0435 \u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb. \u0423 \u043d\u0435\u0433\u043e \u043c\u0430\u043b\u043e \u0437\u0435\u043c\u043b\u0438, \u0434\u043e\u043c\u0430 \u043d\u0435\u0442: \u043e\u043d \u043a\u043e\u043f\u0430\u0435\u0442 \u0441\u0435\u0431\u0435 \u0437\u0435\u043c\u043b\u044e \u0442\u0443\u0442 \u0436\u0435. \u041e\u0442\u043a\u0440\u043e\u0439 \u043e\u043a\u043d\u043e \u043d\u0430 H \u0438 \u0441\u043c\u043e\u0442\u0440\u0438, \u043f\u043e\u043a\u0430 \u043a\u043e\u043f\u0430\u0435\u0442.",
         "\u0412\u0438\u0434\u043d\u043e, \u043a\u0430\u043a \u043e\u0442 \u0435\u0433\u043e \u043b\u043e\u043f\u0430\u0442\u044b \u043b\u0435\u0442\u044f\u0442 \u043a\u0440\u043e\u0448\u043a\u0438 \u0437\u0435\u043c\u043b\u0438, \u0438 \u043e\u043d\u0438 \u043d\u0435 \u0447\u0451\u0440\u043d\u044b\u0435. \u041f\u0443\u0437\u044b\u0440\u0438 \u0438 \u0431\u0440\u044b\u0437\u0433\u0438 \u0432 \u0432\u043e\u0434\u0435 \u0438\u0437\u0434\u0430\u043b\u0435\u043a\u0430 \u043f\u043e\u043a\u0430 \u043d\u0435 \u0432\u0438\u0434\u043d\u044b: \u0438\u0445 \u0438\u0433\u0440\u0430 \u0434\u0435\u043b\u0430\u0435\u0442 \u0443 \u0441\u0435\u0431\u044f, \u0441\u0435\u0440\u0432\u0435\u0440 \u043f\u0440\u043e \u043d\u0438\u0445 \u043d\u0435 \u0437\u043d\u0430\u0435\u0442.",
         с -> рядом(с, 6).потом(б -> {
            вдаль(с.мир, б, 4366, -2888);
            ПроверкаВторой.блоки(б, 5);
            б.запасБлоков().отпустил();
            неБылРядом(б);
            б.запасБлоков().тик(б);
         })
      )
   );

   private ПроверкаДвенадцатое() {
   }

   static void костёр(BoryaEntity б) {
      if (б.level() instanceof ServerLevel мир) {
         BlockPos var3 = BlockPos.containing(б.getX() + 2.0, б.getY(), б.getZ());
         мир.setBlock(var3, Blocks.CAMPFIRE.defaultBlockState(), 3);
      }
   }

   private static Проверка.Сцена далеко(Проверка.Сцена с) {
      return рядом(с, 6).потом(б -> вдаль(с.мир, б, 4366, -2888));
   }

   private static Проверка.Сцена рядом(Проверка.Сцена с, int даль) {
      прибрать(с.мир, 4601, -2876);
      прибрать(с.мир, 4366, -2888);
      return с.поле(4604, -2876, даль);
   }

   static void прибрать(ServerLevel мир, int x, int z) {
      мир.getChunk(x >> 4, z >> 4);
      AABB вокруг = new AABB(x - 12, мир.getMinY(), z - 12, x + 12, мир.getMaxY(), z + 12);

      for (Entity е : мир.getEntitiesOfClass(
         Entity.class,
         вокруг,
         еx -> еx instanceof ItemEntity || еx instanceof Arrow || еx instanceof Boat || еx instanceof AbstractMinecart || еx instanceof ExperienceOrb
      )) {
         е.discard();
      }

      for (int dx = -10; dx <= 10; dx++) {
         for (int dz = -8; dz <= 8; dz++) {
            int cx = x + dx;
            int cz = z + dz;
            int было = мир.getChunkSource().getGenerator().getBaseHeight(cx, cz, Types.OCEAN_FLOOR_WG, мир, мир.getChunkSource().randomState());
            int стало = рельеф(мир, cx, cz);

            for (int y = стало - 1; y <= стало + 1; y++) {
               BlockPos p = new BlockPos(cx, y, cz);
               if (мир.getBlockState(p).is(Blocks.CAMPFIRE)) {
                  мир.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
               }
            }

            for (int yx = рельеф(мир, cx, cz); yx < было; yx++) {
               мир.setBlock(new BlockPos(cx, yx, cz), yx == было - 1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState(), 3);
            }
         }
      }
   }

   static void вдаль(ServerLevel мир, BoryaEntity б, int x, int z) {
      мир.getChunk(x >> 4, z >> 4);
      б.teleportTo(x + 0.5, рельеф(мир, x, z), z + 0.5);
      б.setDeltaMovement(Vec3.ZERO);
      разбудить(мир, б);
   }

   static void разбудить(ServerLevel мир, BoryaEntity б) {
      ChunkPos кусок = б.chunkPosition();

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            мир.getChunk(кусок.x() + dx, кусок.z() + dz);
         }
      }

      мир.getChunkSource().addTicketWithRadius(OwnLoading.БУДИЛЬНИК, кусок, Settings.get().ownLoading());
   }

   private static void подДеревом(Проверка.Сцена с) {
      ServerLevel мир = с.мир;
      мир.getChunk(ДЕРЕВО.getX() >> 4, ДЕРЕВО.getZ() >> 4);
      мир.getChunk(111, -40);
      с.наМесте(new BlockPos(1785, рельеф(мир, 1785, -626), -626), 180.0F);
      Порт26.setWeatherParameters(мир, 0, 300, true, false);
      с.заТобой().потом(б -> {
         б.teleportTo(ДЕРЕВО.getX() + 0.5, ДЕРЕВО.getY(), ДЕРЕВО.getZ() + 0.5);
         неБылРядом(б);
         разбудить(мир, б);
      });
   }

   static void вещиВокруг(BoryaEntity б) {
      if (б.level() instanceof ServerLevel мир) {
         double var12 = б.getX();
         double z = б.getZ();
         int y = рельеф(мир, (int)Math.floor(var12), (int)Math.floor(z));
         ItemStack[] вещи = new ItemStack[]{
            new ItemStack(Items.COOKED_BEEF, 3), new ItemStack(Items.IRON_INGOT, 2), new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.BONE, 2)
         };

         for (int стрела = 0; стрела < вещи.length; стрела++) {
            double угол = стрела * Math.PI / 2.0;
            ItemEntity вещь = new ItemEntity(мир, var12 + 3.0 * Math.cos(угол), y + 0.5, z + 3.0 * Math.sin(угол), вещи[стрела], 0.0, 0.1, 0.0);
            вещь.setPickUpDelay(12000);
            мир.addFreshEntity(вещь);
         }

         Arrow стрела = new Arrow(EntityTypes.ARROW, мир);
         стрела.setPos(var12 - 4.0, y + 3.0, z + 1.0);
         стрела.setDeltaMovement(0.0, -1.0, 0.0);
         мир.addFreshEntity(стрела);
         Boat лодка = EntityTypes.OAK_BOAT.create(мир, EntitySpawnReason.COMMAND);
         if (лодка != null) {
            лодка.snapTo(var12 + 5.0, y, z - 3.0, 30.0F, 0.0F);
            мир.addFreshEntity(лодка);
         }

         Minecart вагонетка = EntityTypes.MINECART.create(мир, EntitySpawnReason.COMMAND);
         if (вагонетка != null) {
            вагонетка.snapTo(var12 - 5.0, y, z - 3.0, 0.0F, 0.0F);
            мир.addFreshEntity(вагонетка);
         }

         for (int i = 0; i < 4; i++) {
            мир.addFreshEntity(new ExperienceOrb(мир, var12 + 1.5 - i, y + 0.3, z + 4.0, 3 + i * 5));
         }
      }
   }

   static void неБылРядом(BoryaEntity б) {
      try {
         Field поле = BoryaEntity.class.getDeclaredField("\u0431\u044b\u043b\u0420\u044f\u0434\u043e\u043c");
         поле.setAccessible(true);
         поле.setBoolean(б, false);
      } catch (ReflectiveOperationException var2) {
         McFriend.LOGGER
            .warn(
               "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u0431\u044b\u043b\u0420\u044f\u0434\u043e\u043c \u043d\u0435 \u0441\u043d\u044f\u0442\u044c: {}",
               var2.toString()
            );
      }
   }

   private static void тебе(Проверка.Сцена с, ItemStack что) {
      с.ты.getInventory().add(что);
   }

   private static int рельеф(ServerLevel мир, int x, int z) {
      return мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
   }
}
