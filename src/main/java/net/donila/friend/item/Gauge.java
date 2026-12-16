package net.donila.friend.item;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.debug.JumpTest;
import net.donila.friend.debug.SpeedTest;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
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

public class Gauge extends Item {
   private static final Map<UUID, BlockPos> STARTS = new HashMap<>();
   private static final Map<UUID, BlockPos> FINISHES = new HashMap<>();

   public Gauge(Properties properties) {
      super(properties);
   }

   @Override
   public InteractionResult useOn(UseOnContext context) {
      if (context.getLevel().isClientSide()) {
         return InteractionResult.SUCCESS;
      } else if (context.getPlayer() instanceof ServerPlayer player) {
         BlockPos var4 = Terrain.footing(context.getLevel(), context.getClickedPos().relative(context.getClickedFace()), 1.8);
         return player.isShiftKeyDown() ? this.begin(player) : this.mark(player, var4);
      } else {
         return InteractionResult.PASS;
      }
   }

   private InteractionResult mark(Player player, BlockPos spot) {
      UUID id = player.getUUID();
      if (STARTS.get(id) == null) {
         STARTS.put(id, spot);
         FINISHES.remove(id);
         say(
            player,
            "\u0421\u0442\u0430\u0440\u0442: "
               + spot.toShortString()
               + ". \u0422\u0435\u043f\u0435\u0440\u044c \u0442\u043a\u043d\u0438 \u0432 \u043a\u043e\u043d\u0435\u0446"
         );
         return InteractionResult.CONSUME;
      } else if (FINISHES.get(id) == null) {
         FINISHES.put(id, spot);
         double length = Math.sqrt(STARTS.get(id).distSqr(spot));
         say(
            player,
            "\u0424\u0438\u043d\u0438\u0448: "
               + spot.toShortString()
               + ", \u0434\u043b\u0438\u043d\u0430 "
               + String.format("%.0f", length)
               + " \u0431\u043b. \u0428\u0438\u0444\u0442 \u2014 \u043f\u043e\u0435\u0445\u0430\u043b\u0438"
         );
         return InteractionResult.CONSUME;
      } else {
         STARTS.put(id, spot);
         FINISHES.remove(id);
         say(player, "\u041d\u0430\u0447\u0438\u043d\u0430\u044e \u0437\u0430\u043d\u043e\u0432\u043e. \u0421\u0442\u0430\u0440\u0442: " + spot.toShortString());
         return InteractionResult.CONSUME;
      }
   }

   private InteractionResult begin(ServerPlayer player) {
      if (SpeedTest.running()) {
         SpeedTest.stop();
         say(player, "\u041f\u0440\u0435\u0436\u043d\u0438\u0439 \u0437\u0430\u043c\u0435\u0440 \u043e\u0431\u043e\u0440\u0432\u0430\u043d");
         return InteractionResult.CONSUME;
      } else {
         BlockPos start = STARTS.get(player.getUUID());
         BlockPos finish = FINISHES.get(player.getUUID());
         if (start != null && finish != null) {
            SpeedTest.start(player, start, finish);
            return InteractionResult.CONSUME;
         } else {
            say(
               player,
               "\u041d\u0443\u0436\u043d\u044b \u043e\u0431\u0435 \u0442\u043e\u0447\u043a\u0438: \u0442\u043a\u043d\u0438 \u0432 \u043d\u0430\u0447\u0430\u043b\u043e, \u043f\u043e\u0442\u043e\u043c \u0432 \u043a\u043e\u043d\u0435\u0446"
            );
            return InteractionResult.FAIL;
         }
      }
   }

   @Override
   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (!level.isClientSide() && player instanceof ServerPlayer server) {
         if (player.isShiftKeyDown()) {
            WalkerEntity.tracing = !WalkerEntity.tracing;
            say(
               player,
               WalkerEntity.tracing
                  ? "\u0421\u043b\u0435\u0434 \u0432\u043a\u043b\u044e\u0447\u0451\u043d \u2014 \u0442\u0435\u043f\u0435\u0440\u044c \u043a\u0430\u0436\u0434\u044b\u0439 \u0442\u0438\u043a \u043f\u0438\u0448\u0435\u0442\u0441\u044f \u0432 \u043b\u043e\u0433"
                  : "\u0421\u043b\u0435\u0434 \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d"
            );
            return InteractionResult.CONSUME;
         } else if (JumpTest.running()) {
            JumpTest.stop();
            say(
               player,
               "\u041f\u0440\u0435\u0436\u043d\u0438\u0439 \u0437\u0430\u043c\u0435\u0440 \u043f\u0440\u044b\u0436\u043a\u0430 \u043e\u0431\u043e\u0440\u0432\u0430\u043d"
            );
            return InteractionResult.CONSUME;
         } else {
            BlockPos start = STARTS.get(player.getUUID());
            BlockPos line = FINISHES.get(player.getUUID());
            if (start != null && line != null) {
               JumpTest.start(server, start, line);
               return InteractionResult.CONSUME;
            } else {
               say(
                  player,
                  "\u041d\u0443\u0436\u043d\u044b \u043e\u0431\u0435 \u0442\u043e\u0447\u043a\u0438: \u043d\u0430\u0447\u0430\u043b\u043e \u0440\u0430\u0437\u0431\u0435\u0433\u0430 \u0438 \u0447\u0435\u0440\u0442\u0430, \u0441 \u043a\u043e\u0442\u043e\u0440\u043e\u0439 \u043f\u0440\u044b\u0433\u0430\u0442\u044c"
               );
               return InteractionResult.FAIL;
            }
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   private static void say(Player player, String text) {
      player.sendOverlayMessage(Component.literal("[\u043c\u0435\u0440\u043a\u0430] " + text));
   }
}
