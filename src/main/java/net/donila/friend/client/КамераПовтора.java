package net.donila.friend.client;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class КамераПовтора {
   private static boolean вкл;
   private static double даль = 6.0;

   private КамераПовтора() {
   }

   public static void init() {
      ClientCommandRegistrationCallback.EVENT
         .register(
            (ClientCommandRegistrationCallback)(команды, среда) -> команды.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommands.literal("\u043a\u0430\u043c\u0435\u0440\u0430")
                     .executes(
                        с -> {
                           вкл = !вкл;
                           ((FabricClientCommandSource)с.getSource())
                              .sendFeedback(
                                 Component.literal(
                                    вкл
                                       ? "\u041a\u0430\u043c\u0435\u0440\u0430 \u0437\u0430 \u0425\u043e\u0434\u043e\u043a\u043e\u043c: \u0432\u043a\u043b, "
                                          + (int)даль
                                          + " \u0431\u043b. \u0420\u0435\u0436\u0438\u043c \u043d\u0430\u0431\u043b\u044e\u0434\u0430\u0442\u0435\u043b\u044f: /gamemode spectator"
                                       : "\u041a\u0430\u043c\u0435\u0440\u0430 \u0437\u0430 \u0425\u043e\u0434\u043e\u043a\u043e\u043c: \u0432\u044b\u043a\u043b"
                                 )
                              );
                           return 1;
                        }
                     ))
                  .then(
                     ClientCommands.argument("\u0434\u0430\u043b\u044c", DoubleArgumentType.doubleArg(2.0, 40.0))
                        .executes(
                           с -> {
                              даль = DoubleArgumentType.getDouble(с, "\u0434\u0430\u043b\u044c");
                              вкл = true;
                              ((FabricClientCommandSource)с.getSource())
                                 .sendFeedback(
                                    Component.literal(
                                       "\u041a\u0430\u043c\u0435\u0440\u0430 \u0437\u0430 \u0425\u043e\u0434\u043e\u043a\u043e\u043c: \u0432\u043a\u043b, "
                                          + (int)даль
                                          + " \u0431\u043b"
                                    )
                                 );
                              return 1;
                           }
                        )
                  )
            )
         );
      ClientTickEvents.END_CLIENT_TICK.register(КамераПовтора::тик);
   }

   private static void тик(Minecraft mc) {
      if (вкл && mc.player != null && mc.level != null) {
         Entity актёр = null;
         double ближе = Double.MAX_VALUE;

         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof WalkerEntity && !(e instanceof BoryaEntity)) {
               double д = e.distanceToSqr(mc.player);
               if (д < ближе) {
                  ближе = д;
                  актёр = e;
               }
            }
         }

         if (актёр != null) {
            Vec3 середина = актёр.position().add(0.0, актёр.getBbHeight() * 0.8, 0.0);
            Vec3 глаза = середина.subtract(mc.player.getLookAngle().scale(даль));
            mc.player.setPos(глаза.x, глаза.y - mc.player.getEyeHeight(), глаза.z);
            mc.player.setDeltaMovement(Vec3.ZERO);
         }
      }
   }
}
