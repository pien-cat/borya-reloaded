package net.donila.friend.debug;

import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;

final class ПроверкаЛёжа {
   static final int X = -48;
   static final int Z = -240;
   static final List<Проверка.Пункт> ПУНКТЫ = List.of(
      new Проверка.Пункт(
         "\u0411\u0435\u0437 \u0441\u043e\u0437\u043d\u0430\u043d\u0438\u044f: \u043b\u0435\u0436\u0438\u0442, \u043a\u0430\u043a \u0443\u043f\u0430\u043b",
         "\u0411\u043e\u0440\u044f \u0431\u0435\u0437 \u0441\u043e\u0437\u043d\u0430\u043d\u0438\u044f \u0443 \u0442\u0435\u0431\u044f \u043f\u043e\u0434 \u043d\u043e\u0433\u0430\u043c\u0438, \u0432 10 \u0431\u043b\u043e\u043a\u0430\u0445 \u0437\u0430 \u043d\u0438\u043c \u0441\u0442\u043e\u0438\u0442 \u043a\u0430\u0434\u0430\u0432\u0440: \u044d\u0442\u043e \u043e\u043d \u0435\u0433\u043e \u0443\u043b\u043e\u0436\u0438\u043b. \u0423 \u0442\u0435\u0431\u044f \u0432 \u0440\u0443\u043a\u0435 3 \u0430\u043b\u043c\u0430\u0437\u0430 \u0438 \u0434\u043e\u0441\u043a\u0438. \u0411\u0440\u043e\u0441\u044c \u0411\u043e\u0440\u0435 \u0430\u043b\u043c\u0430\u0437 \u0438 \u043f\u0430\u0440\u0443 \u0434\u043e\u0441\u043e\u043a, \u0443\u0434\u0430\u0440\u044c \u0435\u0433\u043e \u043f\u0430\u0440\u0443 \u0440\u0430\u0437, \u043f\u043e\u0445\u043e\u0434\u0438 \u0432\u043e\u043a\u0440\u0443\u0433. \u041f\u043e\u0442\u043e\u043c \u043d\u0430\u043f\u0438\u0448\u0438 /\u0431\u043e\u0440\u044f \u043e\u0447\u043d\u0438\u0441\u044c.",
         "\u041f\u043e\u043a\u0430 \u043b\u0435\u0436\u0438\u0442, \u0442\u0435\u043b\u043e \u0438 \u0433\u043e\u043b\u043e\u0432\u0430 \u043d\u0435 \u043f\u043e\u0432\u043e\u0440\u0430\u0447\u0438\u0432\u0430\u044e\u0442\u0441\u044f \u043d\u0438 \u043a \u043a\u0430\u0434\u0430\u0432\u0440\u0443, \u043d\u0438 \u043d\u0430 \u0431\u0440\u043e\u0448\u0435\u043d\u043d\u043e\u0435, \u043d\u0438 \u043d\u0430 \u0442\u0435\u0431\u044f. \u0420\u0443\u043a\u0438 \u0438 \u043d\u043e\u0433\u0438 \u043d\u0435 \u043f\u043e\u043a\u0430\u0447\u0438\u0432\u0430\u044e\u0442\u0441\u044f. \u0410\u043b\u043c\u0430\u0437 \u0438 \u0434\u043e\u0441\u043a\u0438 \u043b\u0435\u0436\u0430\u0442 \u0440\u044f\u0434\u043e\u043c, \u043e\u043d \u0438\u0445 \u043d\u0435 \u043f\u043e\u0434\u0431\u0438\u0440\u0430\u0435\u0442. \u041e\u0447\u043d\u0443\u043b\u0441\u044f: \u043a\u0430\u0434\u0430\u0432\u0440 \u043f\u0440\u043e\u043f\u0430\u0434\u0430\u0435\u0442, \u0411\u043e\u0440\u044f \u0432\u0441\u0442\u0430\u0451\u0442, \u043e\u0433\u043b\u044f\u0434\u044b\u0432\u0430\u0435\u0442\u0441\u044f \u043a\u0430\u043a \u043e\u0431\u044b\u0447\u043d\u043e \u0438 \u043f\u043e\u0434\u0431\u0438\u0440\u0430\u0435\u0442 \u0430\u043b\u043c\u0430\u0437.",
         ПроверкаЛёжа::лёжа
      )
   );

   private ПроверкаЛёжа() {
   }

   private static int земля(ServerLevel мир, int x, int z) {
      мир.getChunk(x >> 4, z >> 4);
      return мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
   }

   private static Проверка.Сцена лёжа(Проверка.Сцена с) {
      ServerLevel мир = с.мир;
      int y = земля(мир, -45, -240);
      с.наМесте(new BlockPos(-45, y, -240), 90.0F);

      for (Animal зверь : мир.getEntitiesOfClass(Animal.class, new AABB(-72.0, y - 16, -264.0, -24.0, y + 16, -216.0))) {
         зверь.discard();
      }

      с.ты.getInventory().setItem(с.ты.getInventory().getSelectedSlot(), new ItemStack(Items.DIAMOND, 3));
      с.ты.getInventory().add(new ItemStack(Items.OAK_PLANKS, 16));
      Husk[] кадавры = new Husk[]{null};
      return с.потом(б -> б.teleportTo(-47.5, земля(мир, -48, -240), -239.5))
         .когда(
            б -> кадавры[0] != null && !б.погиб(),
            б -> {
               кадавры[0].discard();
               McFriend.LOGGER
                  .info(
                     "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u043b\u0451\u0436\u0430: \u043e\u0447\u043d\u0443\u043b\u0441\u044f \u2014 \u043a\u0430\u0434\u0430\u0432\u0440 \u043f\u0440\u043e\u0447\u044c"
                  );
            }
         )
         .через(
            20,
            б -> {
               Husk кадавр = EntityTypes.HUSK.create(мир, EntitySpawnReason.COMMAND);
               if (кадавр != null) {
                  кадавры[0] = кадавр;
                  кадавр.snapTo(-57.5, земля(мир, -58, -240), -239.5, 270.0F, 0.0F);
                  кадавр.setNoAi(true);
                  кадавр.setSilent(true);
                  мир.addFreshEntity(кадавр);
                  б.setHealth(1.0F);
                  б.hurt(б.damageSources().mobAttack(кадавр), 100.0F);
                  McFriend.LOGGER
                     .info(
                        "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u043b\u0451\u0436\u0430: \u043a\u0430\u0434\u0430\u0432\u0440 \u0443\u043b\u043e\u0436\u0438\u043b \u0411\u043e\u0440\u044e, \u0431\u0435\u0437 \u0441\u043e\u0437\u043d\u0430\u043d\u0438\u044f {}",
                        б.погиб()
                     );
               }
            }
         );
   }
}
