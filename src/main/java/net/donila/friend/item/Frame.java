package net.donila.friend.item;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.debug.BoxReport;
import net.donila.friend.debug.Cut;
import net.donila.friend.move.Moves;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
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

public class Frame extends Item {
   private static final Map<UUID, BlockPos[]> BOXES = new HashMap<>();

   public Frame(Properties properties) {
      super(properties);
   }

   @Override
   public InteractionResult useOn(UseOnContext context) {
      Player player = context.getPlayer();
      if (!context.getLevel().isClientSide() && player instanceof ServerPlayer server) {
         if (player.isShiftKeyDown()) {
            BOXES.remove(player.getUUID());
            show(server);
            say(server, "\u0432\u044b\u0434\u0435\u043b\u0435\u043d\u0438\u0435 \u0441\u0431\u0440\u043e\u0448\u0435\u043d\u043e");
            return InteractionResult.CONSUME;
         } else {
            BlockPos[] box = BOXES.computeIfAbsent(player.getUUID(), key -> new BlockPos[2]);
            BlockPos at = context.getClickedPos();
            if (box[0] != null && box[1] == null) {
               box[1] = at;
               say(
                  server,
                  String.format("\u0443\u0433\u043e\u043b B: %s \u00b7 \u043a\u043e\u0440\u043e\u0431\u043a\u0430 %s", at.toShortString(), size(box[0], box[1]))
               );
            } else {
               box[0] = at;
               box[1] = null;
               say(server, "\u0443\u0433\u043e\u043b A: " + at.toShortString());
            }

            show(server);
            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   @Override
   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (!level.isClientSide() && player instanceof ServerPlayer server) {
         this.save(server);
         return InteractionResult.CONSUME;
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   private void save(ServerPlayer player) {
      BlockPos[] box = BOXES.get(player.getUUID());
      if (box != null && box[0] != null && box[1] != null) {
         BlockPos[] pair = ModItems.Wand.lastPair(player);
         if (pair == null) {
            say(
               player,
               "\u0441\u043f\u0435\u0440\u0432\u0430 \u043f\u0440\u043e\u043b\u043e\u0436\u0438 \u043c\u0430\u0440\u0448\u0440\u0443\u0442 \u0423\u043a\u0430\u0437\u043a\u043e\u0439: \u0448\u0438\u0444\u0442-\u0442\u044b\u0447\u043e\u043a \u043d\u0430\u0447\u0430\u043b\u043e, \u0448\u0438\u0444\u0442-\u0442\u044b\u0447\u043e\u043a \u043a\u043e\u043d\u0435\u0446"
            );
         } else {
            long cells = Cut.cells(box[0], box[1]);
            if (cells > 2000000L) {
               say(
                  player,
                  String.format(
                     "\u043a\u043e\u0440\u043e\u0431\u043a\u0430 \u0432\u0435\u043b\u0438\u043a\u043e\u0432\u0430\u0442\u0430: %d \u043a\u043b\u0435\u0442\u043e\u043a, \u0431\u043e\u043b\u044c\u0448\u0435 %d \u043d\u0435\u043b\u044c\u0437\u044f",
                     cells,
                     2000000L
                  )
               );
            } else if (inside(box, pair[0]) && inside(box, pair[1])) {
               Moves.Body body = ModItems.Wand.bodyFor(player, true);
               String tool = player.getOffhandItem().isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(player.getOffhandItem().getItem()).toString();
               String name = "\u0441\u0440\u0435\u0437-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM-dd-HH-mm-ss"));

               try {
                  Cut.Done done = Cut.write(player.level(), box[0], box[1], pair[0], pair[1], body, tool, name);
                  say(
                     player,
                     String.format(
                        "\u0437\u0430\u043f\u0438\u0441\u0430\u043d\u043e: %s \u00b7 %d \u0431\u043b\u043e\u043a\u043e\u0432 \u0438\u0437 %d \u043a\u043b\u0435\u0442\u043e\u043a",
                        done.name(),
                        done.blocks(),
                        done.cells()
                     )
                  );
                  McFriend.LOGGER
                     .info(
                        "\u0420\u0430\u043c\u043a\u0430: \u0437\u0430\u043f\u0438\u0441\u0430\u043d \u0441\u0440\u0435\u0437 {} \u2014 {} \u0431\u043b\u043e\u043a\u043e\u0432, \u043a\u043e\u0440\u043e\u0431\u043a\u0430 {} \u043a\u043b\u0435\u0442\u043e\u043a, \u043d\u0430\u0447\u0430\u043b\u043e {}, \u0446\u0435\u043b\u044c {}",
                        new Object[]{done.name(), done.blocks(), done.cells(), pair[0].toShortString(), pair[1].toShortString()}
                     );
               } catch (IOException var10) {
                  say(player, "\u043d\u0435 \u0437\u0430\u043f\u0438\u0441\u0430\u043b\u043e\u0441\u044c: " + var10.getMessage());
                  McFriend.LOGGER.warn("\u0420\u0430\u043c\u043a\u0430: \u043d\u0435 \u0437\u0430\u043f\u0438\u0441\u0430\u043b\u043e\u0441\u044c", var10);
               }
            } else {
               say(
                  player,
                  "\u043d\u0430\u0447\u0430\u043b\u043e \u0438\u043b\u0438 \u0446\u0435\u043b\u044c \u0432\u043d\u0435 \u0440\u0430\u043c\u043a\u0438 \u2014 \u0440\u0430\u0441\u0448\u0438\u0440\u044c \u0435\u0451"
               );
            }
         }
      } else {
         say(
            player,
            "\u0441\u043f\u0435\u0440\u0432\u0430 \u043e\u0431\u0432\u0435\u0434\u0438 \u043e\u0431\u043b\u0430\u0441\u0442\u044c: \u0434\u0432\u0430 \u0442\u044b\u0447\u043a\u0430 \u043f\u043e \u0431\u043b\u043e\u043a\u0430\u043c"
         );
      }
   }

   private static boolean inside(BlockPos[] box, BlockPos at) {
      return at.getX() >= Math.min(box[0].getX(), box[1].getX())
         && at.getX() <= Math.max(box[0].getX(), box[1].getX())
         && at.getY() >= Math.min(box[0].getY(), box[1].getY())
         && at.getY() <= Math.max(box[0].getY(), box[1].getY())
         && at.getZ() >= Math.min(box[0].getZ(), box[1].getZ())
         && at.getZ() <= Math.max(box[0].getZ(), box[1].getZ());
   }

   private static String size(BlockPos a, BlockPos b) {
      return String.format(
         "%d\u00d7%d\u00d7%d = %d \u043a\u043b\u0435\u0442\u043e\u043a",
         Math.abs(a.getX() - b.getX()) + 1,
         Math.abs(a.getY() - b.getY()) + 1,
         Math.abs(a.getZ() - b.getZ()) + 1,
         Cut.cells(a, b)
      );
   }

   private static void show(ServerPlayer player) {
      BlockPos[] box = BOXES.get(player.getUUID());
      BoxReport report = box == null
         ? BoxReport.none()
         : new BoxReport(box[0] != null, box[0] == null ? BlockPos.ZERO : box[0], box[1] != null, box[1] == null ? BlockPos.ZERO : box[1]);
      ServerPlayNetworking.send(player, report);
   }

   private static void say(ServerPlayer player, String text) {
      player.sendOverlayMessage(Component.literal("[\u0440\u0430\u043c\u043a\u0430] " + text));
   }
}
