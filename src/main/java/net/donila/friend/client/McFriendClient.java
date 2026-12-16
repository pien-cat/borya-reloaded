package net.donila.friend.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.donila.friend.McFriend;
import net.donila.friend.client.okno.ОкноБориКлиент;
import net.donila.friend.client.skills.SkillsScreen;
import net.donila.friend.client.wheel.WheelScreen;
import net.donila.friend.debug.BoxReport;
import net.donila.friend.debug.ChiselMode;
import net.donila.friend.debug.HoldKeys;
import net.donila.friend.debug.PathReport;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.TraceMode;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.face.Peepers;
import net.donila.friend.home.BoryaBeds;
import net.donila.friend.home.HomeZones;
import net.donila.friend.home.PlacedMarks;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.ОкноШахты;
import net.donila.friend.task.ВерстакПоказ;
import net.donila.friend.wheel.WheelAsk;
import net.donila.friend.wheel.WheelShow;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;

@Environment(EnvType.CLIENT)
public class McFriendClient implements ClientModInitializer {
   private static KeyMapping toggleEyes;
   private static KeyMapping togglePaths;
   private static KeyMapping toggleRoute;
   private static KeyMapping togglePlaced;
   private static KeyMapping openSkills;
   private static KeyMapping openWheel;
   private static KeyMapping openMark;

   /** раздел в настройках управления; в 26.3 — Category с id, подпись — key.category.mcfriend.main */
   public static final KeyMapping.Category КАТЕГОРИЯ = KeyMapping.Category.register(McFriend.id("main"));

   public void onInitializeClient() {
      EntityRendererRegistry.register(ModEntities.FRIEND, FriendRenderer::new);
      EntityRendererRegistry.register(ModEntities.WALKER, WalkerRenderer::new);
      EntityRendererRegistry.register(ModEntities.BORYA, BoryaRenderer::new);
      MenuScreens.register(BoryaBag.ТИП, BoryaBagScreen::new);
      EntityRendererRegistry.register(Peepers.PEEPER, PeeperRenderer::new);
      if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
         toggleEyes = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mcfriend.toggle_eyes", Type.KEYBOARD, InputConstants.KEY_F6, КАТЕГОРИЯ));
         togglePaths = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mcfriend.toggle_paths", Type.KEYBOARD, InputConstants.KEY_F7, КАТЕГОРИЯ));
         toggleRoute = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mcfriend.toggle_route", Type.KEYBOARD, InputConstants.KEY_F8, КАТЕГОРИЯ));
         togglePlaced = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mcfriend.toggle_placed", Type.KEYBOARD, InputConstants.KEY_F9, КАТЕГОРИЯ));
      }

      openSkills = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mcfriend.skills", Type.KEYBOARD, InputConstants.KEY_K, КАТЕГОРИЯ));
      SkillsScreen.клавиша = openSkills;
      openWheel = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mcfriend.wheel", Type.KEYBOARD, InputConstants.KEY_R, КАТЕГОРИЯ));
      WheelScreen.клавиша = openWheel;
      ПроверкаКлиент.register();
      openMark = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mcfriend.mark", Type.KEYBOARD, InputConstants.KEY_B, КАТЕГОРИЯ));
      ОкноБориКлиент.register();
      ClientPlayNetworking.registerGlobalReceiver(ОкноШахты.TYPE, (payload, context) -> context.client().execute(() -> SkillsScreen.шахтуСразу = true));
      ClientPlayNetworking.registerGlobalReceiver(WheelShow.TYPE, (payload, context) -> context.client().execute(() -> {
         if (context.client().gui.screen() == null) {
            context.client().gui.setScreen(new WheelScreen(payload));
         }
      }));
      ClientPlayNetworking.registerGlobalReceiver(PathReport.TYPE, (payload, context) -> PathDebugRenderer.accept(payload));
      ClientPlayNetworking.registerGlobalReceiver(RouteReport.TYPE, (payload, context) -> RouteDebugRenderer.accept(payload));
      ClientPlayNetworking.registerGlobalReceiver(ChiselMode.TYPE, (payload, context) -> context.client().execute(() -> ChiselRenderer.showing(payload.on())));
      ClientPlayNetworking.registerGlobalReceiver(
         TraceMode.TYPE, (payload, context) -> context.client().execute(() -> Tracer.set(context.client(), payload.on()))
      );
      ClientPlayNetworking.registerGlobalReceiver(BoxReport.TYPE, (payload, context) -> context.client().execute(() -> BoxRenderer.accept(payload)));
      ClientPlayNetworking.registerGlobalReceiver(PlacedMarks.TYPE, (payload, context) -> context.client().execute(() -> PlacedRenderer.accept(payload)));
      ClientPlayNetworking.registerGlobalReceiver(BoryaBeds.TYPE, (payload, context) -> context.client().execute(() -> BedPawRenderer.accept(payload)));
      ClientPlayNetworking.registerGlobalReceiver(
         ВерстакПоказ.TYPE, (payload, context) -> context.client().execute(() -> ВерстакПризрак.показ(payload.on(), payload.печка()))
      );
      ClientPlayNetworking.registerGlobalReceiver(HomeZones.TYPE, (payload, context) -> context.client().execute(() -> PlacedRenderer.accept(payload)));
      ClientPlayNetworking.registerGlobalReceiver(HoldKeys.TYPE, (payload, context) -> {
         Minecraft client = Minecraft.getInstance();
         client.options.keyUp.setDown(payload.forward());
         client.options.keySprint.setDown(payload.sprint());
         client.options.keyJump.setDown(payload.jump());
         if (client.player != null) {
            client.player.setSprinting(payload.sprint());
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         PathDebugRenderer.forget();
         RouteDebugRenderer.forget();
         BoxRenderer.forget();
         PlacedRenderer.forget();
         BedPawRenderer.forget();
         ВерстакПризрак.forget();
         client.options.keyUp.setDown(false);
         client.options.keySprint.setDown(false);
         client.options.keyJump.setDown(false);
      });
      ClientTickEvents.END_CLIENT_TICK.register(Bubbles::слушать);
      ClientTickEvents.END_CLIENT_TICK.register(МирЗагруженКлиент::тик);
      КамераПовтора.init();
      HudElementRegistry.addLast(McFriend.id("bubbles"), (холст, доля) -> BubbleHud.draw(холст));
      ClientTickEvents.END_CLIENT_TICK
         .register(
            (EndTick)client -> {
               WalkerWatch.tick(client);
               Tracer.tick(client);
               boolean можно = SkillsScreen.можноОткрыть(client);

               while (openSkills.consumeClick()) {
                  if (можно && client.gui.screen() == null) {
                     client.gui.setScreen(new SkillsScreen());
                  }
               }

               if (client.gui.screen() == null && client.player != null) {
                  MineProgress.вИгре();
               }

               if (SkillsScreen.шахтуСразу && client.player != null) {
                  if (client.gui.screen() == null) {
                     client.gui.setScreen(new SkillsScreen());
                  } else if (client.gui.screen() instanceof SkillsScreen главный) {
                     главный.шахтуЕслиМожно();
                  }
               }

               while (openMark.consumeClick()) {
                  if (client.gui.screen() == null && client.player != null) {
                     MarkScreen.открыть(client);
                  }
               }

               boolean колесоМожно = WheelScreen.можноОткрыть(client);

               while (openWheel.consumeClick()) {
                  if (колесоМожно && client.gui.screen() == null && client.player != null) {
                     long смотрю = client.hitResult instanceof BlockHitResult блок && блок.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                        ? блок.getBlockPos().asLong()
                        : Long.MIN_VALUE;
                     ClientPlayNetworking.send(new WheelAsk(смотрю));
                  }
               }

               while (togglePlaced != null && togglePlaced.consumeClick()) {
                  int режим = PlacedRenderer.toggle();
                  if (client.player != null) {
                     client.player
                        .sendOverlayMessage(Component.literal(
                              switch (режим) {
                                 case 1 -> "[\u0434\u043e\u043c] \u043f\u043e\u0441\u0442\u0430\u0432\u043b\u0435\u043d\u043d\u043e\u0435 \u0438\u0433\u0440\u043e\u043a\u043e\u043c";
                                 case 2 -> "[\u0434\u043e\u043c] \u043f\u0440\u0438\u043c\u0435\u0440\u043d\u0430\u044f \u0437\u043e\u043d\u0430";
                                 default -> "[\u0434\u043e\u043c] \u0441\u043a\u0440\u044b\u0442\u043e";
                              }
                           ));
                  }
               }

               PlacedRenderer.tick(client);

               while (toggleRoute != null && toggleRoute.consumeClick()) {
                  int mode = RouteDebugRenderer.cycle();
                  FaceLayer.lasers(mode != 0);
                  if (client.player != null) {
                     client.player
                        .sendOverlayMessage(Component.literal(
                              switch (mode) {
                                 case 1 -> "[\u043c\u0430\u0440\u0448\u0440\u0443\u0442] \u043f\u043b\u0438\u0442\u043a\u0438";
                                 case 2 -> "[\u043c\u0430\u0440\u0448\u0440\u0443\u0442] \u043f\u043b\u0438\u0442\u043a\u0438 \u0441 \u043d\u043e\u043c\u0435\u0440\u0430\u043c\u0438";
                                 default -> "[\u043c\u0430\u0440\u0448\u0440\u0443\u0442] \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d\u043e";
                              }
                           ));
                  }
               }

               while (togglePaths != null && togglePaths.consumeClick()) {
                  PathDebugRenderer.toggle();
                  if (client.player != null) {
                     client.player
                        .sendOverlayMessage(Component.literal(
                              PathDebugRenderer.isEnabled()
                                 ? "[\u043c\u0430\u0440\u0448\u0440\u0443\u0442\u044b] \u043f\u043e\u043a\u0430\u0437 \u0432\u043a\u043b\u044e\u0447\u0451\u043d"
                                 : "[\u043c\u0430\u0440\u0448\u0440\u0443\u0442\u044b] \u043f\u043e\u043a\u0430\u0437 \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d"
                           ));
                  }
               }

               while (toggleEyes != null && toggleEyes.consumeClick()) {
                  EyesDebugRenderer.toggle();
                  if (client.player != null) {
                     client.player
                        .sendOverlayMessage(Component.literal(
                              EyesDebugRenderer.isEnabled()
                                 ? "[\u0433\u043b\u0430\u0437\u0430] \u043f\u043e\u043a\u0430\u0437 \u0444\u0438\u043b\u044c\u0442\u0440\u043e\u0432 \u0432\u043a\u043b\u044e\u0447\u0451\u043d"
                                 : "[\u0433\u043b\u0430\u0437\u0430] \u043f\u043e\u043a\u0430\u0437 \u0444\u0438\u043b\u044c\u0442\u0440\u043e\u0432 \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d"
                           ));
                  }
               }
            }
         );
      МирКисть.добавить(FrameMeter::frame);
      МирКисть.добавить(ChiselRenderer::render);
      МирКисть.добавить(EyesDebugRenderer::render);
      МирКисть.добавить(PathDebugRenderer::render);
      МирКисть.добавить(BoxRenderer::render);
      МирКисть.добавить(RouteDebugRenderer::render);
      МирКисть.добавить(PlacedRenderer::render);
      МирКисть.добавить(BedPawRenderer::render);
      МирКисть.добавить(ВерстакПризрак::render);
   }
}
