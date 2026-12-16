package net.donila.friend.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.Slice;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Terrain;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class ModItems {
   // 26.3: у Item.Properties должен быть id до создания предмета, иначе падение при регистрации
   private static Properties свойства(String имя) {
      return new Properties().setId(ResourceKey.create(Registries.ITEM, McFriend.id(имя)));
   }

   public static final Item WAND = Registry.register(BuiltInRegistries.ITEM, McFriend.id("wand"), new ModItems.Wand(свойства("wand").stacksTo(1)));
   private static final ResourceKey<CreativeModeTab> TOOLS = ResourceKey.create(
      Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("tools_and_utilities")
   );
   public static final Item MARKER = Registry.register(BuiltInRegistries.ITEM, McFriend.id("marker"), new Marker(свойства("marker").stacksTo(1)));
   public static final Item GAUGE = Registry.register(BuiltInRegistries.ITEM, McFriend.id("gauge"), new Gauge(свойства("gauge").stacksTo(1)));
   public static final Item CHISEL = Registry.register(BuiltInRegistries.ITEM, McFriend.id("chisel"), new Chisel(свойства("chisel").stacksTo(1)));
   public static final Item FRAME = Registry.register(BuiltInRegistries.ITEM, McFriend.id("frame"), new Frame(свойства("frame").stacksTo(1)));
   public static final Item STAMP = Registry.register(BuiltInRegistries.ITEM, McFriend.id("stamp"), new Stamp(свойства("stamp").stacksTo(1)));
   public static final Item CALL = Registry.register(BuiltInRegistries.ITEM, McFriend.id("call"), new Call(свойства("call").stacksTo(1)));
   public static final Item EXIT = Registry.register(BuiltInRegistries.ITEM, McFriend.id("exit"), new Exit(свойства("exit").stacksTo(1)));
   public static final Item RECORDER = Registry.register(BuiltInRegistries.ITEM, McFriend.id("recorder"), new Recorder(свойства("recorder").stacksTo(1)));

   public static void register() {
      CreativeModeTabEvents.modifyOutputEvent(TOOLS).register(entries -> {
         entries.accept(WAND);
         entries.accept(MARKER);
         entries.accept(GAUGE);
         entries.accept(CHISEL);
         entries.accept(CALL);
         entries.accept(EXIT);
         entries.accept(RECORDER);
         entries.accept(STAMP);
         entries.accept(FRAME);
      });
   }

   public static class Wand extends Item {
      private static final double SEARCH = 256.0;
      private static final int LOG_MOVES = 80;
      private static final Map<UUID, BlockPos> STARTS = new HashMap<>();
      private static final Map<UUID, ModItems.Wand.Plan> PLANS = new HashMap<>();
      private static float millis;
      private static int cells;

      public static BlockPos[] lastPair(Player player) {
         ModItems.Wand.Plan plan = PLANS.get(player.getUUID());
         return plan == null ? null : new BlockPos[]{plan.from(), plan.to()};
      }

      public static void watchTools(MinecraftServer server) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ModItems.Wand.Plan plan = PLANS.get(player.getUUID());
            if (plan != null) {
               ItemStack now = player.getOffhandItem();
               double mining = player.getAttributeValue(Attributes.MINING_EFFICIENCY);
               if (now.getItem() != plan.tool() || !(Math.abs(mining - plan.mining()) < 1.0E-6)) {
                  replan(player, plan.from(), plan.to());
               }
            }
         }
      }

      private static void replan(ServerPlayer player, BlockPos from, BlockPos to) {
         long began = System.nanoTime();
         ModItems.Wand.Found found = plan(player, from, to);
         double ms = (System.nanoTime() - began) / 1000000.0;
         Route route = found.route();
         remember(player, from, to);
         draw(player, from, to, route);
         ItemStack tool = player.getOffhandItem();
         player.sendOverlayMessage(Component.literal(
               String.format(
                  "[%s \u00b7 %s] %d \u0445\u043e\u0434\u043e\u0432, \u0446\u0435\u043d\u0430 %.0f \u0442\u0438\u043a\u043e\u0432",
                  tool.isEmpty() ? "\u0440\u0443\u043a\u043e\u0439" : tool.getHoverName().getString(),
                  found.run() ? "\u0431\u0435\u0433\u043e\u043c" : "\u0448\u0430\u0433\u043e\u043c",
                  route.size(),
                  route.cost()
               )
            ));
         McFriend.LOGGER
            .info(
               "\u0423\u043a\u0430\u0437\u043a\u0430: \u043f\u0435\u0440\u0435\u043b\u043e\u0436\u0438\u043b\u0430 \u043c\u0430\u0440\u0448\u0440\u0443\u0442 \u043f\u043e\u0434 \u00ab{}\u00bb {} \u2014 {} \u0445\u043e\u0434\u043e\u0432, \u0446\u0435\u043d\u0430 {}, {} \u043c\u0441",
               new Object[]{
                  tool.isEmpty() ? "\u0440\u0443\u043a\u043e\u0439" : tool.getHoverName().getString(),
                  found.run() ? "\u0411\u0415\u0413\u041e\u041c" : "\u0428\u0410\u0413\u041e\u041c",
                  route.size(),
                  String.format("%.1f", route.cost()),
                  String.format("%.1f", ms)
               }
            );
      }

      private static void remember(Player player, BlockPos from, BlockPos to) {
         PLANS.put(
            player.getUUID(), new ModItems.Wand.Plan(from, to, player.getOffhandItem().getItem(), player.getAttributeValue(Attributes.MINING_EFFICIENCY))
         );
      }

      public Wand(Properties properties) {
         super(properties);
      }

      @Override
      public InteractionResult useOn(UseOnContext context) {
         Level level = context.getLevel();
         if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
         } else {
            Player player = context.getPlayer();
            BlockPos spot = Terrain.footing(level, context.getClickedPos().relative(context.getClickedFace()), 1.8);
            return player != null && player.isShiftKeyDown() ? this.plan(context, player, spot) : this.send(context, player, spot);
         }
      }

      @Override
      public InteractionResult use(Level level, Player player, InteractionHand hand) {
         ItemStack held = player.getItemInHand(hand);
         if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
         } else if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
         } else {
            List<WalkerEntity> walkers = level.getEntitiesOfClass(WalkerEntity.class, player.getBoundingBox().inflate(256.0));
            if (walkers.isEmpty()) {
               player.sendOverlayMessage(Component.literal("[\u0445\u043e\u0434\u043e\u043a] \u0425\u043e\u0434\u043e\u043a\u0430 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442"));
               return InteractionResult.FAIL;
            } else {
               walkers.sort(Comparator.comparingDouble(player::distanceToSqr));
               WalkerEntity.Mode became = walkers.get(0).flipMode();
               player.sendOverlayMessage(Component.literal("[\u0445\u043e\u0434\u043e\u043a] \u041f\u043e\u0438\u0441\u043a: " + became.label()));
               return InteractionResult.SUCCESS;
            }
         }
      }

      private InteractionResult plan(UseOnContext context, Player player, BlockPos spot) {
         BlockPos start = STARTS.remove(player.getUUID());
         if (start == null) {
            STARTS.put(player.getUUID(), spot);
            say(
               context,
               "\u041d\u0430\u0447\u0430\u043b\u043e: "
                  + spot.toShortString()
                  + ". \u0422\u043a\u043d\u0438 \u0441 \u0448\u0438\u0444\u0442\u043e\u043c \u0435\u0449\u0451 \u0440\u0430\u0437 \u2014 \u043a\u043e\u043d\u0435\u0446"
            );
            clear(player);
            return InteractionResult.CONSUME;
         } else {
            long began = System.nanoTime();
            ModItems.Wand.Found found = plan(player, start, spot);
            double ms = (System.nanoTime() - began) / 1000000.0;
            Route route = found.route();
            describe(context.getLevel(), start, spot, route, found.body(), ms);
            remember(player, start, spot);
            draw(player, start, spot, route);
            say(
               context,
               route.reached()
                  ? String.format(
                     "\u041c\u0430\u0440\u0448\u0440\u0443\u0442 %s: %d \u0445\u043e\u0434\u043e\u0432, \u0446\u0435\u043d\u0430 %.1f",
                     found.run() ? "\u0431\u0435\u0433\u043e\u043c" : "\u0448\u0430\u0433\u043e\u043c",
                     route.size(),
                     route.cost()
                  )
                  : "\u0414\u043e \u043a\u043e\u043d\u0446\u0430 \u0434\u043e\u0440\u043e\u0433\u0438 \u043d\u0435\u0442. \u0414\u043e\u0442\u044f\u043d\u0443\u043b\u0441\u044f \u043d\u0430 "
                     + route.size()
                     + " \u0445\u043e\u0434\u043e\u0432"
            );
            return InteractionResult.CONSUME;
         }
      }

      private static void describe(Level level, BlockPos start, BlockPos goal, Route route, Moves.Body body, double ms) {
         McFriend.LOGGER.info("=== \u041c\u0410\u0420\u0428\u0420\u0423\u0422 {} -> {} ===", start.toShortString(), goal.toShortString());
         Moves.Digging digs = body.digging();
         McFriend.LOGGER
            .info(
               "\u0442\u0435\u043b\u043e: \u0448\u0430\u0433 \u0431\u043b\u043e\u043a\u0430 {} \u0442\u0438\u043a\u043e\u0432, \u043f\u0435\u0440\u0435\u0441\u0442\u0443\u043f\u0430\u0435\u0442 {}, \u0440\u043e\u0441\u0442 {}, \u043f\u0440\u044b\u0436\u043e\u043a={}, \u043a\u043e\u043f\u0430\u0435\u0442 {}",
               new Object[]{
                  String.format("%.2f", body.walkCost()),
                  String.format("%.2f", body.stepHeight()),
                  String.format("%.2f", body.height()),
                  body.canJump(),
                  !digs.allowed() ? "\u041d\u0415\u0422" : (digs.tool().isEmpty() ? "\u0420\u0423\u041a\u041e\u0419" : digs.tool().getHoverName().getString())
               }
            );
         if (route.isEmpty()) {
            McFriend.LOGGER
               .info(
                  "\u0445\u043e\u0434\u043e\u0432 \u043d\u0435\u0442 \u0432\u043e\u043e\u0431\u0449\u0435. {} | \u043f\u0440\u043e\u0441\u043c\u043e\u0442\u0440\u0435\u043d\u043e {} | \u0437\u0430 {} \u043c\u0441",
                  new Object[]{route.why(), route.visited(), String.format("%.1f", ms)}
               );
         } else {
            int shown = Math.min(route.size(), 80);

            for (int i = 0; i < shown; i++) {
               Move move = route.moves().get(i);
               McFriend.LOGGER
                  .info(
                     "{}. {} -> {}  {}  {} \u0442\u0438\u043a\u043e\u0432",
                     new Object[]{i + 1, move.from().toShortString(), move.to().toShortString(), name(move.kind()), String.format("%.2f", move.cost())}
                  );
               if (move.kind() == Move.Kind.JUMP) {
                  McFriend.LOGGER.info(Slice.overJump(level, move.from(), move.to(), body));
               }
            }

            if (route.size() > shown) {
               McFriend.LOGGER.info("... \u0438 \u0435\u0449\u0451 {} \u0445\u043e\u0434\u043e\u0432", route.size() - shown);
            }

            McFriend.LOGGER
               .info(
                  "\u0438\u0442\u043e\u0433\u043e: {} \u0445\u043e\u0434\u043e\u0432, \u0446\u0435\u043d\u0430 {} \u0442\u0438\u043a\u043e\u0432, \u043f\u043e\u0441\u0447\u0438\u0442\u0430\u043b \u0437\u0430 {} \u043c\u0441",
                  new Object[]{route.size(), String.format("%.1f", route.cost()), String.format("%.1f", ms)}
               );
            McFriend.LOGGER
               .info(
                  "\u041f\u041e\u0427\u0415\u041c\u0423 \u0417\u0410\u041a\u041e\u041d\u0427\u0418\u041b: {} | \u043f\u0440\u043e\u0441\u043c\u043e\u0442\u0440\u0435\u043d\u043e \u043a\u043b\u0435\u0442\u043e\u043a {} | \u0437\u0430 \u0440\u0430\u0434\u0438\u0443\u0441\u043e\u043c {}",
                  new Object[]{route.why(), route.visited(), route.clipped()}
               );
         }
      }

      private static String name(Move.Kind kind) {
         return switch (kind) {
            case WALK -> "\u0448\u0430\u0433     ";
            case DIAGONAL -> "\u043d\u0430\u0438\u0441\u043a\u043e\u0441\u044c";
            case ASCEND -> "\u043f\u043e\u0434\u044a\u0451\u043c  ";
            case DESCEND -> "\u0441\u043f\u0443\u0441\u043a   ";
            case JUMP -> "\u041f\u0420\u042b\u0416\u041e\u041a  ";
            case DROP -> "\u0421\u0425\u041e\u0414    ";
            case DIG -> "\u041f\u0420\u041e\u041a\u041e\u041f\u0410\u0422\u042c";
            case DOOR -> "\u0414\u0412\u0415\u0420\u042c";
            case LADDER -> "\u041b\u0415\u0421\u0422\u041d\u0418\u0426\u0410";
            case SWIM -> "\u041b\u0418\u0424\u0422    ";
            case BRIDGE -> "\u041c\u041e\u0421\u0422    ";
            case PILLAR -> "\u0421\u0422\u041e\u041b\u0411   ";
            case STEP_OUT -> "\u0418\u0417 \u0412\u041e\u0414\u042b ";
            case DRY_SHAFT -> "\u0421\u0423\u0425\u0410\u042f \u0428\u0410\u0425\u0422\u0410";
         };
      }

      private static void draw(Player player, BlockPos start, BlockPos goal, Route route) {
         if (player instanceof ServerPlayer server) {
            List<BlockPos> steps = route.isEmpty() ? List.of(start) : route.positions();
            List<Integer> kinds = new ArrayList<>(route.size());

            for (Move move : route.moves()) {
               kinds.add(move.kind().ordinal());
            }

            ServerPlayNetworking.send(server, new RouteReport(player.getId(), steps, kinds, -1, goal, 1, millis, cells));
         }
      }

      private static void clear(Player player) {
         if (player instanceof ServerPlayer server) {
            ServerPlayNetworking.send(server, new RouteReport(player.getId(), List.of(), List.of(), -1, null, 1));
         }
      }

      private static ModItems.Wand.Found plan(Player player, BlockPos from, BlockPos to) {
         double far = Math.sqrt(from.distSqr(to));
         boolean run = WalkerEntity.runsFrom(far);
         Moves.Body body = bodyOf(player, run);
         long began = System.nanoTime();
         Route route = Router.find(player.level(), from, to, body);
         if (!run && !WalkerEntity.walkFits(route, far, body)) {
            Moves.Body faster = bodyOf(player, true);
            Route again = Router.find(player.level(), from, to, faster);
            millis = (float)((System.nanoTime() - began) / 1000000.0);
            cells = again.visited();
            return new ModItems.Wand.Found(again, faster, true);
         } else {
            millis = (float)((System.nanoTime() - began) / 1000000.0);
            cells = route.visited();
            return new ModItems.Wand.Found(route, body, run);
         }
      }

      public static Moves.Body bodyFor(Player player, boolean run) {
         return bodyOf(player, run);
      }

      private static Moves.Body bodyOf(Player player, boolean run) {
         List<WalkerEntity> walkers = player.level().getEntitiesOfClass(WalkerEntity.class, player.getBoundingBox().inflate(256.0));
         Moves.Digging digs = new Moves.Digging(true, player.getOffhandItem(), Breaking.mining(player), Breaking.haste(player));
         return (walkers.isEmpty() ? WalkerEntity.defaultBody(run) : walkers.get(0).body(run)).jumping().honestly().digging(digs);
      }

      private InteractionResult send(UseOnContext context, Player player, BlockPos destination) {
         AABB around = player != null ? player.getBoundingBox().inflate(256.0) : new AABB(context.getClickedPos()).inflate(256.0);
         List<WalkerEntity> walkers = context.getLevel().getEntitiesOfClass(WalkerEntity.class, around);
         if (walkers.isEmpty()) {
            say(context, "\u0425\u043e\u0434\u043e\u043a\u0430 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442");
            return InteractionResult.FAIL;
         } else {
            walkers.sort(Comparator.comparingDouble(walkerx -> walkerx.distanceToSqr(destination.getX(), destination.getY(), destination.getZ())));
            WalkerEntity walker = walkers.get(0);
            walker.sendTo(destination, context.getPlayer());
            say(context, "\u0414\u0443\u043c\u0430\u044e, \u043a\u0430\u043a \u0434\u043e\u0439\u0442\u0438 \u0434\u043e " + destination.toShortString());
            return InteractionResult.CONSUME;
         }
      }

      private static void say(UseOnContext context, String text) {
         if (context.getPlayer() != null) {
            context.getPlayer().sendOverlayMessage(Component.literal("[\u0445\u043e\u0434\u043e\u043a] " + text));
         }
      }

      private record Found(Route route, Moves.Body body, boolean run) {
      }

      private record Plan(BlockPos from, BlockPos to, Item tool, double mining) {
      }
   }
}
