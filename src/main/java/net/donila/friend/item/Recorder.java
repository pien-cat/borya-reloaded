package net.donila.friend.item;

import net.donila.friend.McFriend;
import net.donila.friend.debug.TraceMode;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class Recorder extends Item {
   private static boolean writing;

   public Recorder(Properties properties) {
      super(properties);
   }

   @Override
   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (!level.isClientSide()) {
         toggle(player);
      }

      return InteractionResult.SUCCESS;
   }

   @Override
   public InteractionResult useOn(UseOnContext context) {
      Player player = context.getPlayer();
      if (!context.getLevel().isClientSide() && player != null) {
         toggle(player);
      }

      return InteractionResult.SUCCESS;
   }

   private static void toggle(Player player) {
      writing = !writing;
      String line = writing
         ? "\u0441\u0430\u043c\u043e\u043f\u0438\u0441\u0435\u0446: \u043f\u0438\u0448\u0443 \u043a\u0430\u0436\u0434\u044b\u0439 \u0442\u0438\u043a \u2014 \u0438\u0434\u0438 \u0438 \u043f\u0440\u044b\u0433\u0430\u0439"
         : "\u0441\u0430\u043c\u043e\u043f\u0438\u0441\u0435\u0446: \u043e\u0441\u0442\u0430\u043d\u043e\u0432\u043b\u0435\u043d, \u0438\u0442\u043e\u0433 \u0432 \u043b\u043e\u0433\u0435";
      McFriend.LOGGER.info(line);
      player.sendOverlayMessage(Component.literal(line));
      if (player instanceof ServerPlayer server) {
         ServerPlayNetworking.send(server, new TraceMode(writing));
      }
   }
}
