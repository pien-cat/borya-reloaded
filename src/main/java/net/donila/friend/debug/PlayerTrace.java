package net.donila.friend.debug;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public final class PlayerTrace {
   private static final DateTimeFormatter ИМЯ = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
   private static final DateTimeFormatter ЧАСЫ = DateTimeFormatter.ofPattern("HH:mm:ss");
   private static final Map<UUID, BufferedWriter> ПИШЕМ = new HashMap<>();

   private PlayerTrace() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)Commands.literal("\u0437\u0430\u043f\u0438\u0441\u044c").executes(c -> {
                  ServerPlayer кто = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                  ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal(переключить(кто)), false);
                  return 1;
               })
            )
         );
      ServerTickEvents.END_SERVER_TICK.register(PlayerTrace::тик);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)сервер -> закрытьВсё());
      ServerPlayConnectionEvents.JOIN.register((Join)(связь, отправитель, сервер) -> {
         if (!ПИШЕМ.containsKey(связь.getPlayer().getUUID())) {
            начать(связь.getPlayer());
         }
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(связь, сервер) -> {
         BufferedWriter был = ПИШЕМ.remove(связь.getPlayer().getUUID());
         if (был != null) {
            закрыть(был);
         }
      });
      PlayerBlockBreakEvents.AFTER
         .register(
            (After)(мир, игрок, где, что, блок) -> {
               if (игрок instanceof ServerPlayer кто) {
                  строка(
                     кто,
                     String.format(
                        Locale.ROOT,
                        "\u043b\u043e\u043c\u0430\u0435\u0442 %d %d %d %d %s",
                        кто.level().getGameTime(),
                        где.getX(),
                        где.getY(),
                        где.getZ(),
                        имя(что.getBlock())
                     )
                  );
               }
            }
         );
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(игрок, мир, рука, удар) -> {
               if (!мир.isClientSide() && игрок instanceof ServerPlayer кто) {
                  BlockPos где = удар.getBlockPos();
                  строка(
                     кто,
                     String.format(
                        Locale.ROOT,
                        "\u0441\u0442\u0430\u0432\u0438\u0442 %d %s | \u043d\u0430\u0436\u0430\u043b %d %d %d %s | \u0442\u0430\u043c %s",
                        кто.level().getGameTime(),
                        предмет(игрок.getItemInHand(рука)),
                        где.getX(),
                        где.getY(),
                        где.getZ(),
                        удар.getDirection().getName(),
                        имя(мир.getBlockState(где).getBlock())
                     )
                  );
               }

               return InteractionResult.PASS;
            }
         );
      UseItemCallback.EVENT.register((UseItemCallback)(игрок, мир, рука) -> {
         if (!мир.isClientSide() && игрок instanceof ServerPlayer кто) {
            строка(кто, String.format(Locale.ROOT, "\u0436\u043c\u0451\u0442 %d %s", кто.level().getGameTime(), предмет(игрок.getItemInHand(рука))));
         }

         return InteractionResult.PASS;
      });
   }

   private static String переключить(ServerPlayer кто) {
      BufferedWriter был = ПИШЕМ.remove(кто.getUUID());
      if (был != null) {
         закрыть(был);
         return "\u0417\u0430\u043f\u0438\u0441\u044c \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d\u0430.";
      } else {
         String файл = начать(кто);
         return файл.startsWith("\u041d\u0435 \u0432\u044b\u0448\u043b\u043e")
            ? файл
            : "\u0417\u0430\u043f\u0438\u0441\u044c \u0432\u043a\u043b\u044e\u0447\u0435\u043d\u0430: "
               + файл
               + ". \u0412\u044b\u043a\u043b\u044e\u0447\u0438\u0442\u044c \u2014 /\u0437\u0430\u043f\u0438\u0441\u044c.";
      }
   }

   private static String начать(ServerPlayer кто) {
      try {
         Path папка = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("\u0438\u0433\u0440\u043e\u043a");
         Files.createDirectories(папка);
         Path файл = папка.resolve(LocalDateTime.now().format(ИМЯ) + ".txt");
         BufferedWriter в = Files.newBufferedWriter(файл, StandardCharsets.UTF_8);
         в.write(
            "# \u0437\u0430\u043f\u0438\u0441\u044c \u0438\u0433\u0440\u043e\u043a\u0430 "
               + кто.getName().getString()
               + ", \u043c\u0438\u0440 "
               + кто.level().dimension().identifier()
               + ", \u043d\u0430\u0447\u0430\u043b\u043e "
               + LocalDateTime.now()
               + "\n"
         );
         ПИШЕМ.put(кто.getUUID(), в);
         McFriend.LOGGER.info("\u0417\u0430\u043f\u0438\u0441\u044c \u0438\u0433\u0440\u043e\u043a\u0430: {}", файл);
         return файл.getFileName().toString();
      } catch (IOException var4) {
         return "\u041d\u0435 \u0432\u044b\u0448\u043b\u043e \u0437\u0430\u0432\u0435\u0441\u0442\u0438 \u0444\u0430\u0439\u043b \u0437\u0430\u043f\u0438\u0441\u0438: "
            + var4.getMessage();
      }
   }

   private static void тик(MinecraftServer сервер) {
      if (!ПИШЕМ.isEmpty() && сервер.getTickCount() % 2 == 0) {
         for (ServerPlayer кто : сервер.getPlayerList().getPlayers()) {
            if (ПИШЕМ.containsKey(кто.getUUID())) {
               строка(
                  кто,
                  String.format(
                     Locale.ROOT,
                     "\u0442 %d %.2f %.2f %.2f %.0f %.0f | \u0432\u043e\u0434\u0430 %s \u0433\u043e\u043b\u043e\u0432\u0430 %s \u0432\u043e\u0437\u0434\u0443\u0445 %d \u0437\u0435\u043c\u043b\u044f %s \u043a\u0440\u0430\u0434\u0451\u0442\u0441\u044f %s \u0431\u0435\u0436\u0438\u0442 %s \u043f\u043b\u044b\u0432\u0451\u0442 %s | \u0445\u043f %.1f | %s",
                     кто.level().getGameTime(),
                     кто.getX(),
                     кто.getY(),
                     кто.getZ(),
                     кто.getYRot(),
                     кто.getXRot(),
                     да(кто.isInWater()),
                     да(кто.isEyeInFluid(FluidTags.WATER)),
                     кто.getAirSupply(),
                     да(кто.onGround()),
                     да(кто.isShiftKeyDown()),
                     да(кто.isSprinting()),
                     да(кто.isSwimming()),
                     кто.getHealth(),
                     предмет(кто.getMainHandItem())
                  )
               );
            }
         }
      }
   }

   private static void строка(ServerPlayer кто, String текст) {
      BufferedWriter в = ПИШЕМ.get(кто.getUUID());
      if (в != null) {
         try {
            в.write(LocalTime.now().format(ЧАСЫ));
            в.write(32);
            в.write(текст);
            в.write(10);
            в.flush();
         } catch (IOException var4) {
            ПИШЕМ.remove(кто.getUUID());
            закрыть(в);
         }
      }
   }

   private static void закрытьВсё() {
      for (BufferedWriter в : ПИШЕМ.values()) {
         закрыть(в);
      }

      ПИШЕМ.clear();
   }

   private static void закрыть(BufferedWriter в) {
      try {
         в.close();
      } catch (IOException var2) {
      }
   }

   private static String да(boolean б) {
      return б ? "\u0434\u0430" : "\u043d\u0435\u0442";
   }

   private static String имя(Block блок) {
      return BuiltInRegistries.BLOCK.getKey(блок).getPath();
   }

   private static String предмет(ItemStack что) {
      return что.isEmpty() ? "\u043f\u0443\u0441\u0442\u043e" : BuiltInRegistries.ITEM.getKey(что.getItem()).getPath() + "\u00d7" + что.getCount();
   }
}
