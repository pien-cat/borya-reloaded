package net.donila.friend.mixin;

import net.donila.friend.client.McFriendClient;
import net.donila.friend.client.НастройкиЭкран;
import net.donila.friend.entity.НастройкиБори;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Клиент: клавиша J (между H — окно Бори и K — навыки) открывает «Настройки Бори»; приём настроек с сервера.
 */
@Mixin(value = McFriendClient.class, remap = false)
public abstract class НастройкиКлиент {
    @Unique
    private static KeyMapping клавиша;

    @Inject(method = "onInitializeClient", at = @At("HEAD"), remap = false)
    private void настройки(CallbackInfo ci) {
        клавиша = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mcfriend.settings", InputConstants.Type.KEYBOARD, InputConstants.KEY_J, McFriendClient.КАТЕГОРИЯ));
        ClientPlayNetworking.registerGlobalReceiver(НастройкиБори.Сейчас.TYPE, (с, контекст) -> контекст.client().execute(() -> НастройкиЭкран.пришло(с)));
        ClientPlayConnectionEvents.DISCONNECT.register((связь, игра) -> игра.execute(НастройкиЭкран::сброс));
        ClientPlayNetworking.registerGlobalReceiver(net.donila.friend.task.Привычки.Сейчас.TYPE, (с, контекст) -> контекст.client().execute(() -> НастройкиЭкран.пришлиПривычки(с)));
        ClientPlayNetworking.registerGlobalReceiver(net.donila.friend.entity.ЗоныИгрока.Сейчас.TYPE, (з, контекст) -> контекст.client().execute(() -> net.donila.friend.client.ЗоныКлиент.пришло(з)));
        ClientPlayConnectionEvents.DISCONNECT.register((связь, игра) -> игра.execute(net.donila.friend.client.ЗоныКлиент::сброс));
        net.donila.friend.client.ЗоныКлиент.регистрация();
        ClientPlayNetworking.registerGlobalReceiver(net.donila.friend.task.ЗвериДрузья.Список.TYPE, (с, контекст) -> контекст.client().execute(() -> НастройкиЭкран.пришлиЗвери(с)));
        ClientPlayNetworking.registerGlobalReceiver(net.donila.friend.task.СкладИзОкна.СундукСейчас.TYPE, (с, контекст) -> контекст.client().execute(() -> net.donila.friend.client.НастройкиЭкран.пришлоПроСундук(с)));
        net.donila.friend.client.МирКисть.добавить(net.donila.friend.client.ЗоныКлиент::рисовать);
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(net.donila.friend.McFriend.id("zones_hint"), net.donila.friend.client.ЗоныКлиент::подсказка);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (клавиша.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) НастройкиЭкран.открыть();
            }
        });
    }
}
