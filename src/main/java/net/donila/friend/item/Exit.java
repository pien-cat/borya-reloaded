package net.donila.friend.item;

import net.minecraft.world.InteractionResult;
import java.util.Comparator;
import java.util.List;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Surface;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class Exit extends Item {
   private static final double SEARCH = 256.0;

   public Exit(Properties properties) {
      super(properties);
   }

   @Override
   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      } else {
         List<WalkerEntity> walkers = level.getEntitiesOfClass(WalkerEntity.class, player.getBoundingBox().inflate(256.0));
         if (walkers.isEmpty()) {
            say(player, "\u0425\u043e\u0434\u043e\u043a\u0430 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442");
            return InteractionResult.FAIL;
         } else {
            walkers.sort(Comparator.comparingDouble(player::distanceToSqr));
            WalkerEntity walker = walkers.get(0);
            BlockPos where = walker.blockPosition();
            if (Surface.outside((ServerLevel)level, where)) {
               say(
                  player,
                  "\u041e\u043d \u0438 \u0442\u0430\u043a \u043f\u043e\u0434 \u043e\u0442\u043a\u0440\u044b\u0442\u044b\u043c \u043d\u0435\u0431\u043e\u043c"
               );
               return InteractionResult.FAIL;
            } else {
               Surface.Exit exit = Surface.near((ServerLevel)level, where);
               if (exit != null) {
                  go(walker, player, where, exit);
                  return InteractionResult.SUCCESS;
               } else {
                  say(
                     player,
                     "\u0420\u044f\u0434\u043e\u043c \u0432\u044b\u0445\u043e\u0434\u0430 \u043d\u0435\u0442 \u2014 \u0438\u0449\u0443 \u0441\u0443\u0448\u0443 \u043f\u043e \u043a\u0430\u0440\u0442\u0435 \u043c\u0438\u0440\u0430\u2026"
                  );
                  Surface.farLater((ServerLevel)level, where)
                     .thenAcceptAsync(
                        far -> {
                           if (walker.isAlive() && !player.isRemoved()) {
                              if (far == null) {
                                 say(
                                    player,
                                    "\u0412\u044b\u0445\u043e\u0434\u0430 \u043d\u0430\u0432\u0435\u0440\u0445 \u043d\u0435 \u043d\u0430\u0448\u0451\u043b \u0434\u0430\u0436\u0435 \u043f\u043e \u043a\u0430\u0440\u0442\u0435 \u043c\u0438\u0440\u0430 \u2014 \u0432\u043e\u043a\u0440\u0443\u0433 \u0432\u043e\u0434\u0430"
                                 );
                              } else {
                                 go(walker, player, where, far);
                              }
                           }
                        },
                        ((ServerLevel)level).getServer()
                     );
                  return InteractionResult.SUCCESS;
               }
            }
         }
      }
   }

   private static void go(WalkerEntity walker, Player player, BlockPos where, Surface.Exit exit) {
      BlockPos top = exit.feet();
      walker.sendTo(top, player);
      say(
         player,
         "\u041d\u0430\u0432\u0435\u0440\u0445, \u0434\u043e "
            + top.toShortString()
            + " ("
            + (top.getY() - where.getY())
            + " \u0431\u043b\u043e\u043a\u043e\u0432 \u0432\u0432\u0435\u0440\u0445, "
            + exit.how()
            + ")"
      );
   }

   private static void say(Player player, String text) {
      player.sendOverlayMessage(Component.literal("[\u0432\u044b\u0445\u043e\u0434] " + text));
   }
}
