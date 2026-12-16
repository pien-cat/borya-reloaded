package net.donila.friend.item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Terrain;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;

public class Marker extends Item {
   private static final int MAX_POINTS = 16;
   public static final int CHANNEL = 2;
   private static final Map<UUID, List<BlockPos>> POINTS = new HashMap<>();

   public Marker(Properties properties) {
      super(properties);
   }

   @Override
   public InteractionResult useOn(UseOnContext context) {
      if (context.getLevel().isClientSide()) {
         return InteractionResult.SUCCESS;
      } else {
         Player player = context.getPlayer();
         if (player == null) {
            return InteractionResult.PASS;
         } else {
            BlockPos spot = Terrain.footing(context.getLevel(), context.getClickedPos().relative(context.getClickedFace()), 1.8);
            return player.isShiftKeyDown() ? this.finish(player) : this.add(player, spot);
         }
      }
   }

   private InteractionResult add(Player player, BlockPos spot) {
      List<BlockPos> points = POINTS.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
      if (points.size() >= 16) {
         say(player, "\u0422\u043e\u0447\u0435\u043a \u0443\u0436\u0435 16. \u0417\u0430\u0432\u0435\u0440\u0448\u0438 \u0448\u0438\u0444\u0442\u043e\u043c");
         return InteractionResult.FAIL;
      } else {
         points.add(spot);
         draw(player, points);
         say(
            player,
            "\u0422\u043e\u0447\u043a\u0430 "
               + points.size()
               + ": "
               + spot.toShortString()
               + " (\u0448\u0438\u0444\u0442 \u2014 \u0437\u0430\u043a\u043e\u043d\u0447\u0438\u0442\u044c)"
         );
         return InteractionResult.CONSUME;
      }
   }

   private InteractionResult finish(Player player) {
      List<BlockPos> points = POINTS.remove(player.getUUID());
      if (points != null && !points.isEmpty()) {
         if (points.size() < 2) {
            say(player, "\u041d\u0443\u0436\u043d\u043e \u0445\u043e\u0442\u044f \u0431\u044b \u0434\u0432\u0435 \u0442\u043e\u0447\u043a\u0438");
            draw(player, List.of());
            return InteractionResult.FAIL;
         } else {
            report(player, points);
            say(
               player,
               "\u0420\u0430\u0437\u043c\u0435\u0442\u043a\u0430 \u0438\u0437 "
                  + points.size()
                  + " \u0442\u043e\u0447\u0435\u043a \u2014 \u0440\u0430\u0437\u0431\u043e\u0440 \u0432 \u043b\u043e\u0433\u0435"
            );
            return InteractionResult.CONSUME;
         }
      } else {
         say(player, "\u0420\u0430\u0437\u043c\u0435\u0442\u043a\u0430 \u043f\u0443\u0441\u0442\u0430");
         return InteractionResult.FAIL;
      }
   }

   private static void report(Player player, List<BlockPos> points) {
      Moves.Body body = WalkerEntity.defaultBody().jumping();
      McFriend.LOGGER
         .info(
            "=== \u0420\u0410\u0417\u041c\u0415\u0422\u041a\u0410 \u0427\u0415\u041b\u041e\u0412\u0415\u041a\u0410: {} \u0442\u043e\u0447\u0435\u043a ===",
            points.size()
         );

      for (int i = 0; i < points.size(); i++) {
         McFriend.LOGGER.info("\u0442\u043e\u0447\u043a\u0430 {}: {}", i + 1, points.get(i).toShortString());
      }

      McFriend.LOGGER.info("--- \u043f\u0440\u043e\u0432\u0435\u0440\u043a\u0430 \u043f\u043e \u043e\u0442\u0440\u0435\u0437\u043a\u0430\u043c ---");
      int passed = 0;
      double total = 0.0;

      for (int i = 0; i + 1 < points.size(); i++) {
         BlockPos from = points.get(i);
         BlockPos to = points.get(i + 1);
         Route leg = Router.find(player.level(), from, to, body);
         if (leg.reached()) {
            passed++;
            total += leg.cost();
         }

         McFriend.LOGGER
            .info(
               "\u043e\u0442\u0440\u0435\u0437\u043e\u043a {} ({} -> {}): {} | {} \u0445\u043e\u0434\u043e\u0432, \u0446\u0435\u043d\u0430 {}, \u043a\u043b\u0435\u0442\u043e\u043a {}",
               new Object[]{i + 1, from.toShortString(), to.toShortString(), leg.why(), leg.size(), String.format("%.1f", leg.cost()), leg.visited()}
            );
      }

      int legs = points.size() - 1;
      McFriend.LOGGER
         .info(
            "\u0418\u0422\u041e\u0413 \u0420\u0410\u0417\u041c\u0415\u0422\u041a\u0418: \u043f\u0440\u043e\u0448\u043b\u043e {} \u043e\u0442\u0440\u0435\u0437\u043a\u043e\u0432 \u0438\u0437 {}, \u0441\u0443\u043c\u043c\u0430\u0440\u043d\u0430\u044f \u0446\u0435\u043d\u0430 {} \u0442\u0438\u043a\u043e\u0432",
            new Object[]{passed, legs, String.format("%.1f", total)}
         );
      if (passed == legs) {
         McFriend.LOGGER
            .info(
               "\u0412\u042b\u0412\u041e\u0414: \u043f\u043e \u0447\u0430\u0441\u0442\u044f\u043c \u0434\u043e\u0440\u043e\u0433\u0430 \u0435\u0441\u0442\u044c \u0432\u0441\u044f. \u0417\u043d\u0430\u0447\u0438\u0442 \u0446\u0435\u043b\u0438\u043a\u043e\u043c \u0435\u0451 \u043d\u0435 \u043d\u0430\u0445\u043e\u0434\u0438\u0442 \u0441\u0430\u043c \u041f\u041e\u0418\u0421\u041a, \u0430 \u043d\u0435 \u043c\u0438\u0440."
            );
      } else {
         McFriend.LOGGER
            .info(
               "\u0412\u042b\u0412\u041e\u0414: {} \u043e\u0442\u0440\u0435\u0437\u043a\u043e\u0432 \u043d\u0435 \u043f\u0440\u043e\u0445\u043e\u0434\u044f\u0442\u0441\u044f \u0438 \u043f\u043e \u043e\u0442\u0434\u0435\u043b\u044c\u043d\u043e\u0441\u0442\u0438. \u0417\u043d\u0430\u0447\u0438\u0442 \u0434\u0435\u043b\u043e \u0432 \u043a\u0430\u0442\u0430\u043b\u043e\u0433\u0435 \u0445\u043e\u0434\u043e\u0432, \u0430 \u043d\u0435 \u0432 \u043f\u043e\u0438\u0441\u043a\u0435.",
               legs - passed
            );
      }
   }

   private static void draw(Player player, List<BlockPos> points) {
      if (player instanceof ServerPlayer server) {
         ServerPlayNetworking.send(server, new RouteReport(player.getId(), List.copyOf(points), List.of(), -1, null, 2));
      }
   }

   private static void say(Player player, String text) {
      player.sendOverlayMessage(Component.literal("[\u0440\u0430\u0437\u043c\u0435\u0442\u043a\u0430] " + text));
   }
}
