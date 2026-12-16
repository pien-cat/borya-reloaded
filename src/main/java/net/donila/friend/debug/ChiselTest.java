package net.donila.friend.debug;

import java.util.HashMap;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.move.Breaking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class ChiselTest {
   private static boolean measuring;
   private static final Map<String, Long> STARTED = new HashMap<>();
   private static final Item[] SAMPLE = new Item[]{
      null,
      Items.WOODEN_PICKAXE,
      Items.STONE_PICKAXE,
      Items.IRON_PICKAXE,
      Items.DIAMOND_PICKAXE,
      Items.NETHERITE_PICKAXE,
      Items.DIAMOND_SHOVEL,
      Items.DIAMOND_AXE
   };

   private ChiselTest() {
   }

   public static boolean measuring() {
      return measuring;
   }

   public static boolean toggle(Player player) {
      measuring = !measuring;
      STARTED.clear();
      say(
         player,
         measuring
            ? "\u0437\u0443\u0431\u0438\u043b\u043e: \u0437\u0430\u043c\u0435\u0440 \u0432\u043a\u043b\u044e\u0447\u0451\u043d \u2014 \u0431\u0435\u0439 \u0431\u043b\u043e\u043a\u0438 \u0447\u0435\u043c \u0443\u0433\u043e\u0434\u043d\u043e"
            : "\u0437\u0443\u0431\u0438\u043b\u043e: \u0437\u0430\u043c\u0435\u0440 \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d"
      );
      if (player instanceof ServerPlayer server) {
         ServerPlayNetworking.send(server, new ChiselMode(measuring));
      }

      return measuring;
   }

   private static void tell(Player player, String line) {
      McFriend.LOGGER.info(line);
      player.sendSystemMessage(Component.literal(line));
   }

   private static void say(Player player, String text) {
      player.sendOverlayMessage(Component.literal("[" + text + "]"));
   }

   private static String key(Player player, BlockPos pos) {
      return player.getUUID() + "@" + pos.asLong();
   }

   public static void began(Player player, Level level, BlockPos pos) {
      if (measuring && !level.isClientSide()) {
         STARTED.put(key(player, pos), level.getGameTime());
      }
   }

   public static void broke(Player player, Level level, BlockPos pos, BlockState state) {
      if (measuring && !level.isClientSide()) {
         Long began = STARTED.remove(key(player, pos));
         ItemStack tool = player.getMainHandItem();
         double hardness = state.getDestroySpeed(level, pos);
         double speed = tool.isEmpty() ? 1.0 : tool.getDestroySpeed(state);
         boolean needs = state.requiresCorrectToolForDrops();
         boolean fits = !needs || !tool.isEmpty() && tool.isCorrectToolForDrops(state);
         double predicted = Breaking.ticks(level, pos, state, player);
         long actual = began == null ? -1L : level.getGameTime() - began;
         tell(
            player,
            String.format(
               "=== %s \u00b7 %s ===",
               state.getBlock().getName().getString(),
               tool.isEmpty() ? "\u0440\u0443\u043a\u043e\u0439" : tool.getHoverName().getString()
            )
         );
         double bonus = player.getAttributeValue(Attributes.MINING_EFFICIENCY);
         tell(
            player,
            String.format(
               "\u043f\u0440\u043e\u0447\u043d\u043e\u0441\u0442\u044c %.2f | \u0441\u043a\u043e\u0440\u043e\u0441\u0442\u044c \u043f\u0440\u0435\u0434\u043c\u0435\u0442\u0430 %.1f%s | \u0442\u0440\u0435\u0431\u0443\u0435\u0442 \u0438\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442: %s | \u0433\u043e\u0434\u0438\u0442\u0441\u044f: %s",
               hardness,
               speed,
               bonus > 0.0 ? String.format(" + %.0f \u0437\u0430 \u0447\u0430\u0440\u044b", bonus) : "",
               needs ? "\u0434\u0430" : "\u043d\u0435\u0442",
               fits ? "\u0434\u0430" : "\u041d\u0415\u0422, \u0434\u0435\u043b\u0438\u0442\u0435\u043b\u044c \u0448\u0442\u0440\u0430\u0444\u043d\u043e\u0439"
            )
         );
         if (predicted >= 1000000.0) {
            tell(
               player,
               "\u041f\u0420\u0415\u0414\u0421\u041a\u0410\u0417\u0410\u041d\u041e: \u0441\u043b\u043e\u043c\u0430\u0442\u044c \u043d\u0435\u043b\u044c\u0437\u044f"
            );
         } else if (actual < 0L) {
            tell(
               player,
               String.format(
                  "\u041f\u0420\u0415\u0414\u0421\u041a\u0410\u0417\u0410\u041d\u041e %.2f \u0442\u0438\u043a\u043e\u0432 | \u043d\u0430\u0447\u0430\u043b\u043e \u0443\u0434\u0430\u0440\u0430 \u043d\u0435 \u043f\u043e\u0439\u043c\u0430\u043d\u043e",
                  predicted
               )
            );
         } else {
            double off = actual - predicted;
            tell(
               player,
               String.format(
                  "\u041f\u0420\u0415\u0414\u0421\u041a\u0410\u0417\u0410\u041d\u041e %.2f | \u0432\u044b\u0448\u043b\u043e %d | \u0440\u0430\u0441\u0445\u043e\u0436\u0434\u0435\u043d\u0438\u0435 %+.2f (%s)",
                  predicted,
                  actual,
                  off,
                  predicted < 0.01 ? "\u043c\u0433\u043d\u043e\u0432\u0435\u043d\u043d\u044b\u0439" : String.format("%+.0f%%", off / predicted * 100.0)
               )
            );
         }

         table(player, level, pos, state);
      }
   }

   private static void table(Player player, Level level, BlockPos pos, BlockState state) {
      tell(player, "--- \u0447\u0435\u043c \u043b\u043e\u043c\u0430\u0442\u044c \u044d\u0442\u043e\u0442 \u0431\u043b\u043e\u043a ---");

      for (Item item : SAMPLE) {
         ItemStack stack = item == null ? ItemStack.EMPTY : new ItemStack(item);
         double t = Breaking.ticks(level, pos, state, stack);
         tell(
            player,
            String.format(
               "%-20s %s",
               item == null ? "\u0440\u0443\u043a\u043e\u0439" : stack.getHoverName().getString(),
               t >= 1000000.0 ? "\u043d\u0435\u043b\u044c\u0437\u044f" : String.format("%7.2f \u0442\u0438\u043a\u0430 = %.2f \u0441\u0435\u043a", t, t / 20.0)
            )
         );
      }
   }
}
