package net.donila.friend.debug;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.move.Moves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Slice {
   private static final int WIDE = 4;
   private static final int DOWN = 2;
   private static final int UP = 5;

   private Slice() {
   }

   public static void dump(Player player, BlockPos centre) {
      Level level = player.level();
      Direction look = player.getDirection();
      boolean alongX = look.getAxis() == Axis.X;
      Map<String, String> found = new LinkedHashMap<>();
      McFriend.LOGGER
         .info(
            "=== \u0421\u0420\u0415\u0417 \u0432\u043e\u043a\u0440\u0443\u0433 {} \u00b7 \u0432\u0434\u043e\u043b\u044c {} \u00b7 \u0441\u043c\u043e\u0442\u0440\u0438\u0448\u044c \u043d\u0430 {} ===",
            new Object[]{centre.toShortString(), alongX ? "X" : "Z", side(look)}
         );
      StringBuilder head = new StringBuilder("        ");

      for (int d = -4; d <= 4; d++) {
         head.append(String.format("%4d", (alongX ? centre.getX() : centre.getZ()) + d));
      }

      McFriend.LOGGER.info(head.toString());

      for (int y = centre.getY() + 5; y >= centre.getY() - 2; y--) {
         StringBuilder row = new StringBuilder(String.format("%6d  ", y));

         for (int d = -4; d <= 4; d++) {
            BlockPos pos = alongX ? new BlockPos(centre.getX() + d, y, centre.getZ()) : new BlockPos(centre.getX(), y, centre.getZ() + d);
            BlockState state = level.getBlockState(pos);
            String mark = mark(level, pos, state);
            if (!state.isAir()) {
               found.putIfAbsent(mark + " " + state.getBlock().getName().getString(), describe(level, pos, state));
            }

            boolean hit = d == 0 && y == centre.getY();
            row.append(String.format(hit ? " [%s]" : "  %s ", mark));
         }

         McFriend.LOGGER.info(row.toString());
      }

      McFriend.LOGGER
         .info(
            "        \u043d\u0435\u043f\u043e\u0434\u0432\u0438\u0436\u043d\u0430\u044f \u043e\u0441\u044c: {} = {}",
            alongX ? "z" : "x",
            alongX ? centre.getZ() : centre.getX()
         );
      layers(level, centre, found);
      McFriend.LOGGER.info("--- \u0447\u0442\u043e \u0441\u0442\u043e\u0438\u0442 ---");

      for (Entry<String, String> e : found.entrySet()) {
         McFriend.LOGGER.info("{}  {}", e.getKey(), e.getValue());
      }

      if (found.isEmpty()) {
         McFriend.LOGGER.info("\u043f\u0443\u0441\u0442\u043e, \u043e\u0434\u0438\u043d \u0432\u043e\u0437\u0434\u0443\u0445");
      }

      McFriend.LOGGER.info("--- \u0437\u043d\u0430\u043a\u0438 ---");
      McFriend.LOGGER
         .info(
            ".  \u0432\u043e\u0437\u0434\u0443\u0445    ~ \u043f\u0440\u043e\u0445\u043e\u0434\u0438\u043c\u043e, \u043d\u043e \u043d\u0435 \u0432\u043e\u0437\u0434\u0443\u0445    # \u043f\u043e\u043b\u043d\u044b\u0439 \u0431\u043b\u043e\u043a"
         );
      McFriend.LOGGER
         .info(
            "=  \u0432\u0435\u0440\u0445 0,5..1    _ \u043d\u0438\u0437\u043a\u0438\u0439, \u0434\u043e 0,5    ^ \u0432\u0438\u0441\u0438\u0442 \u0441\u0432\u0435\u0440\u0445\u0443    T \u0432\u044b\u0448\u0435 \u0441\u0432\u043e\u0435\u0439 \u043a\u043b\u0435\u0442\u043a\u0438"
         );
      player.sendOverlayMessage(Component.literal(
            "[\u0441\u0440\u0435\u0437 \u0432\u043e\u043a\u0440\u0443\u0433 " + centre.toShortString() + " \u2014 \u0432 \u043b\u043e\u0433\u0435]"
         ));
   }

   private static void layers(Level level, BlockPos centre, Map<String, String> found) {
      McFriend.LOGGER.info("--- \u0442\u043e \u0436\u0435 \u0441\u043b\u043e\u044f\u043c\u0438, \u0432\u0438\u0434 \u0441\u0432\u0435\u0440\u0445\u0443 ---");
      McFriend.LOGGER
         .info(
            "\u0441\u0442\u043e\u043b\u0431\u0446\u044b: x \u043e\u0442 {} \u0434\u043e {} \u00b7 \u0441\u0442\u0440\u043e\u043a\u0438: z \u043e\u0442 {} \u0434\u043e {}",
            new Object[]{centre.getX() - 4, centre.getX() + 4, centre.getZ() - 4, centre.getZ() + 4}
         );

      for (int y = centre.getY() + 5; y >= centre.getY() - 2; y--) {
         McFriend.LOGGER.info("\u0441\u043b\u043e\u0439 y={}:", y);

         for (int z = centre.getZ() - 4; z <= centre.getZ() + 4; z++) {
            StringBuilder row = new StringBuilder("  ");

            for (int x = centre.getX() - 4; x <= centre.getX() + 4; x++) {
               BlockPos pos = new BlockPos(x, y, z);
               BlockState state = level.getBlockState(pos);
               String sign = mark(level, pos, state);
               if (!state.isAir()) {
                  found.putIfAbsent(sign + " " + state.getBlock().getName().getString(), describe(level, pos, state));
               }

               row.append(' ').append(sign);
            }

            McFriend.LOGGER.info(row.toString());
         }
      }
   }

   private static String mark(Level level, BlockPos pos, BlockState state) {
      if (state.isAir()) {
         return ".";
      } else {
         VoxelShape shape = state.getCollisionShape(level, pos);
         if (shape.isEmpty()) {
            return "~";
         } else {
            double top = shape.max(Axis.Y);
            double bottom = shape.min(Axis.Y);
            if (top > 1.0) {
               return "T";
            } else if (bottom > 0.01) {
               return "^";
            } else if (top >= 0.999) {
               return "#";
            } else {
               return top > 0.5 ? "=" : "_";
            }
         }
      }
   }

   private static String describe(Level level, BlockPos pos, BlockState state) {
      VoxelShape shape = state.getCollisionShape(level, pos);
      return shape.isEmpty()
         ? String.format(
            "\u043f\u0440\u043e\u0447\u043d %.2f \u00b7 \u043d\u0435 \u0434\u0435\u0440\u0436\u0438\u0442 \u0438 \u043d\u0435 \u043c\u0435\u0448\u0430\u0435\u0442",
            state.getDestroySpeed(level, pos)
         )
         : String.format(
            "\u043f\u0440\u043e\u0447\u043d %.2f \u00b7 \u0432\u0435\u0440\u0445 %.2f \u00b7 \u043d\u0438\u0437 %.2f%s",
            state.getDestroySpeed(level, pos),
            shape.max(Axis.Y),
            shape.min(Axis.Y),
            state.getDestroySpeed(level, pos) < 0.0 ? " \u00b7 \u041d\u0415 \u0421\u041b\u041e\u041c\u0410\u0422\u042c" : ""
         );
   }

   public static String overJump(Level level, BlockPos from, BlockPos to, Moves.Body body) {
      List<BlockPos> blocked = new ArrayList<>(4);
      Moves.corridor(level, from, to, body.height(), body.width(), blocked);
      if (blocked.isEmpty()) {
         return "   \u043a\u043e\u0440\u0438\u0434\u043e\u0440 \u0447\u0438\u0441\u0442";
      } else {
         double price = Moves.clearing(level, from, to, body);
         StringBuilder sb = new StringBuilder();

         for (BlockPos cell : blocked) {
            sb.append(sb.length() == 0 ? "" : " \u00b7 ")
               .append(level.getBlockState(cell).getBlock().getName().getString())
               .append(' ')
               .append(cell.toShortString());
         }

         return String.format(
            "   \u043a\u043e\u0440\u0438\u0434\u043e\u0440: %d \u043f\u043e\u043c\u0435\u0445, \u0443\u0431\u0440\u0430\u0442\u044c %s \u2014 %s",
            blocked.size(),
            price >= 1000000.0
               ? "\u041d\u0415\u041b\u042c\u0417\u042f (\u043d\u0435 \u043b\u043e\u043c\u0430\u0435\u0442\u0441\u044f \u0438\u043b\u0438 \u043d\u0435 \u0434\u043e\u0442\u044f\u043d\u0443\u0442\u044c\u0441\u044f)"
               : String.format("%.1f \u0442\u0438\u043a\u043e\u0432", price),
            sb
         );
      }
   }

   private static String side(Direction look) {
      return switch (look) {
         case NORTH -> "\u0441\u0435\u0432\u0435\u0440";
         case SOUTH -> "\u044e\u0433";
         case WEST -> "\u0437\u0430\u043f\u0430\u0434";
         default -> "\u0432\u043e\u0441\u0442\u043e\u043a";
      };
   }
}
