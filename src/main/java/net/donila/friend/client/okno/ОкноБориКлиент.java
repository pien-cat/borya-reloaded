package net.donila.friend.client.okno;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.donila.friend.okno.ОкноБори;
import net.donila.friend.okno.ОкноБориМир;
import net.donila.friend.okno.ОкноБориОткрыть;
import net.donila.friend.okno.ОкноБориСостояние;
import net.donila.friend.okno.ОкноБориСущества;
import net.donila.friend.okno.ОкноБориФигура;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import java.nio.FloatBuffer;
import net.donila.friend.client.McFriendClient;
import org.lwjgl.sdl.SDLMouse;

@Environment(EnvType.CLIENT)
public final class ОкноБориКлиент {
   static KeyMapping клавиша;
   static boolean зажатаБыла;

   private ОкноБориКлиент() {
   }

   /** 26.3: окно на SDL — мышь по номерам SDL (1 — левая), клавиатура по сканкодам */
   static boolean зажата(Minecraft игра) {
      Key кнопка = KeyMappingHelper.getBoundKeyOf(клавиша);
      int номер = кнопка.getValue();
      if (кнопка.getType() == Type.MOUSE) {
         return switch (номер) {
            case InputConstants.MOUSE_BUTTON_LEFT -> игра.mouseHandler.isLeftPressed();
            case InputConstants.MOUSE_BUTTON_MIDDLE -> игра.mouseHandler.isMiddlePressed();
            case InputConstants.MOUSE_BUTTON_RIGHT -> игра.mouseHandler.isRightPressed();
            default -> номер > 0 && номер <= 32 && (SDLMouse.SDL_GetMouseState((FloatBuffer)null, (FloatBuffer)null) & 1 << номер - 1) != 0;
         };
      }
      return номер != InputConstants.UNKNOWN.getValue() && InputConstants.isKeyDown(номер);
   }

   public static void register() {
      MenuScreens.register(ОкноБори.ТИП, ОкноБориScreen::new);
      клавиша = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mcfriend.borya_window", Type.KEYBOARD, InputConstants.KEY_H, McFriendClient.КАТЕГОРИЯ));
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         boolean было = зажатаБыла;
         зажатаБыла = зажата(client);
         boolean щёлкнули = false;

         while (клавиша.consumeClick()) {
            щёлкнули = true;
         }

         if (щёлкнули && !было && client.gui.screen() == null && client.player != null) {
            ClientPlayNetworking.send(new ОкноБориОткрыть());
         }
      });
      ClientPlayNetworking.registerGlobalReceiver(
         ОкноБориСостояние.TYPE, (состояние, context) -> context.client().execute(() -> ОкноБориScreen.состояние = состояние)
      );
      ClientPlayNetworking.registerGlobalReceiver(ОкноБориФигура.TYPE, (фигура, context) -> context.client().execute(() -> ОкноБориScreen.фигура(фигура)));
      ClientPlayNetworking.registerGlobalReceiver(ОкноБориМир.TYPE, (мир, context) -> context.client().execute(() -> МирКопия.принять(мир)));
      ClientPlayNetworking.registerGlobalReceiver(ОкноБориСущества.TYPE, (кто, context) -> context.client().execute(() -> СуществаВОкне.принять(кто)));
      // свой шейдер окна (okno_mir) в 26.3 не нужен: КамераБори рисует картинкой-в-картинке
      PictureInPictureRendererRegistry.register(контекст -> new ОкноМираРендер());
   }
}
