package net.donila.friend.item;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.donila.friend.McFriend;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class Stamp extends Item {
   private static final Path FOLDER = Path.of("Z:/polygon/\u0441\u043b\u0435\u0434\u044b");
   private static final Map<UUID, Integer> PICKED = new HashMap<>();
   private static final int MAX_BLOCKS = 20000;

   public Stamp(Properties properties) {
      super(properties);
   }

   @Override
   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      Player player = context.getPlayer();
      if (!level.isClientSide() && player != null) {
         List<Path> worlds = worlds(player);
         if (worlds.isEmpty()) {
            return InteractionResult.SUCCESS;
         } else if (player.isShiftKeyDown()) {
            next(player, worlds);
            return InteractionResult.SUCCESS;
         } else {
            this.put(level, player, worlds.get(pick(player, worlds)), context.getClickedPos().above());
            return InteractionResult.SUCCESS;
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   @Override
   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      } else {
         List<Path> worlds = worlds(player);
         if (worlds.isEmpty()) {
            return InteractionResult.SUCCESS;
         } else {
            int now = pick(player, worlds);
            say(player, "\u041e\u0442\u0442\u0438\u0441\u043a. \u0412\u044b\u0431\u0440\u0430\u043d: " + name(worlds.get(now)), ChatFormatting.GOLD);

            for (int i = 0; i < worlds.size(); i++) {
               say(player, (i == now ? "  > " : "    ") + name(worlds.get(i)), i == now ? ChatFormatting.YELLOW : ChatFormatting.GRAY);
            }

            say(
               player,
               "\u0442\u044b\u0447\u043e\u043a \u043f\u043e \u0431\u043b\u043e\u043a\u0443 \u2014 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442\u044c, \u0448\u0438\u0444\u0442-\u0442\u044b\u0447\u043e\u043a \u2014 \u0441\u043b\u0435\u0434\u0443\u044e\u0449\u0438\u0439",
               ChatFormatting.DARK_GRAY
            );
            return InteractionResult.SUCCESS;
         }
      }
   }

   private void put(Level level, Player player, Path file, BlockPos where) {
      JsonObject root;
      try {
         root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
      } catch (IOException var21) {
         say(player, "\u043d\u0435 \u043f\u0440\u043e\u0447\u0451\u043b\u0441\u044f \u0444\u0430\u0439\u043b: " + var21.getMessage(), ChatFormatting.RED);
         return;
      }

      JsonArray blocks = root.getAsJsonObject("\u043c\u0438\u0440").getAsJsonArray("\u0431\u043b\u043e\u043a\u0438");
      if (blocks.size() > 20000) {
         say(
            player,
            "\u0441\u043b\u0438\u0448\u043a\u043e\u043c \u0431\u043e\u043b\u044c\u0448\u043e\u0439 \u043c\u0438\u0440: "
               + blocks.size()
               + " \u0431\u043b\u043e\u043a\u043e\u0432, \u043f\u0440\u0435\u0434\u0435\u043b 20000",
            ChatFormatting.RED
         );
      } else {
         int lowX = Integer.MAX_VALUE;
         int lowY = Integer.MAX_VALUE;
         int lowZ = Integer.MAX_VALUE;

         for (JsonElement each : blocks) {
            JsonArray at = each.getAsJsonObject().getAsJsonArray("\u043c");
            lowX = Math.min(lowX, at.get(0).getAsInt());
            lowY = Math.min(lowY, at.get(1).getAsInt());
            lowZ = Math.min(lowZ, at.get(2).getAsInt());
         }

         int shiftX = where.getX() - lowX;
         int shiftY = where.getY() - lowY;
         int shiftZ = where.getZ() - lowZ;
         int placed = 0;
         int failed = 0;

         for (JsonElement each : blocks) {
            JsonObject block = each.getAsJsonObject();
            JsonArray at = block.getAsJsonArray("\u043c");
            BlockPos to = new BlockPos(at.get(0).getAsInt() + shiftX, at.get(1).getAsInt() + shiftY, at.get(2).getAsInt() + shiftZ);
            BlockState state = state(block);
            if (state == null) {
               failed++;
            } else {
               level.setBlock(to, state, 3);
               placed++;
            }
         }

         mark(level, root, "\u0441\u0442\u0430\u0440\u0442", shiftX, shiftY, shiftZ, Blocks.STAINED_GLASS.lime());
         mark(level, root, "\u0446\u0435\u043b\u044c", shiftX, shiftY, shiftZ, Blocks.STAINED_GLASS.red());
         say(
            player,
            "\u041f\u043e\u0441\u0442\u0430\u0432\u043b\u0435\u043d \u00ab"
               + name(file)
               + "\u00bb: \u0431\u043b\u043e\u043a\u043e\u0432 "
               + placed
               + (failed > 0 ? ", \u043d\u0435 \u043f\u043e\u043d\u044f\u043b " + failed : ""),
            ChatFormatting.GREEN
         );
         say(
            player,
            "\u0437\u0435\u043b\u0451\u043d\u044b\u0439 \u0441\u0442\u043e\u043b\u0431\u0438\u043a \u2014 \u043d\u0430\u0447\u0430\u043b\u043e, \u043a\u0440\u0430\u0441\u043d\u044b\u0439 \u2014 \u0446\u0435\u043b\u044c",
            ChatFormatting.GRAY
         );
         McFriend.LOGGER
            .info("\u041e\u0442\u0442\u0438\u0441\u043a: {} \u2014 {} \u0431\u043b\u043e\u043a\u043e\u0432 \u0432 {}", new Object[]{name(file), placed, where});
      }
   }

   private static BlockState state(JsonObject block) {
      if (block.has("\u0441\u043e\u0441\u0442\u043e\u044f\u043d\u0438\u0435")) {
         try {
            return BlockStateParser.parseForBlock(
                  BuiltInRegistries.BLOCK, block.get("\u0441\u043e\u0441\u0442\u043e\u044f\u043d\u0438\u0435").getAsString(), false
               )
               .blockState();
         } catch (Exception var2) {
            return null;
         }
      } else if (!block.has("id")) {
         return null;
      } else {
         Optional<Block> found = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(block.get("id").getAsString()));
         return found.map(Block::defaultBlockState).orElse(null);
      }
   }

   private static void mark(Level level, JsonObject root, String which, int shiftX, int shiftY, int shiftZ, Block glass) {
      JsonObject search = root.getAsJsonObject("\u043f\u043e\u0438\u0441\u043a");
      if (search != null && search.has(which)) {
         JsonArray at = search.getAsJsonArray(which);
         BlockPos to = new BlockPos(at.get(0).getAsInt() + shiftX, at.get(1).getAsInt() + shiftY, at.get(2).getAsInt() + shiftZ);

         for (int up = 0; up < 3; up++) {
            BlockPos cell = to.above(up);
            if (level.getBlockState(cell).isAir()) {
               level.setBlock(cell, glass.defaultBlockState(), 3);
            }
         }
      }
   }

   private static List<Path> worlds(Player player) {
      List<Path> out = new ArrayList<>();

      try (Stream<Path> list = Files.list(FOLDER)) {
         list.filter(each -> {
            String name = each.getFileName().toString();
            return name.startsWith("\u0441\u043b\u0435\u0434-") && name.endsWith(".json");
         }).sorted().forEach(out::add);
      } catch (IOException var7) {
         say(
            player,
            "\u043d\u0435 \u0447\u0438\u0442\u0430\u0435\u0442\u0441\u044f \u043f\u0430\u043f\u043a\u0430 " + FOLDER + ": " + var7.getMessage(),
            ChatFormatting.RED
         );
      }

      if (out.isEmpty()) {
         say(
            player,
            "\u0432 " + FOLDER + " \u043d\u0435\u0442 \u043d\u0438 \u043e\u0434\u043d\u043e\u0433\u043e \u0441\u043b\u0435\u0434\u0430",
            ChatFormatting.RED
         );
      }

      return out;
   }

   private static int pick(Player player, List<Path> worlds) {
      return PICKED.getOrDefault(player.getUUID(), 0) % worlds.size();
   }

   private static void next(Player player, List<Path> worlds) {
      int now = (pick(player, worlds) + 1) % worlds.size();
      PICKED.put(player.getUUID(), now);
      say(player, "\u041e\u0442\u0442\u0438\u0441\u043a: \u0432\u044b\u0431\u0440\u0430\u043d \u00ab" + name(worlds.get(now)) + "\u00bb", ChatFormatting.YELLOW);
   }

   private static String name(Path file) {
      String full = file.getFileName().toString();
      return full.substring("\u0441\u043b\u0435\u0434-".length(), full.length() - ".json".length());
   }

   private static void say(Player player, String what, ChatFormatting colour) {
      player.sendSystemMessage(Component.literal(what).withStyle(colour));
   }
}
