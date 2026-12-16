package net.donila.friend.mixin;

import net.donila.friend.client.McFriendClient;
import net.donila.friend.client.ВыборВнешности;
import net.donila.friend.entity.Внешность;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Карточка 303, клиент: вопрос сервера «какой ты, Боря» открывает экран выбора. */
@Mixin(value = McFriendClient.class, remap = false)
public abstract class ВнешностьКлиент {
    @Inject(method = "onInitializeClient", at = @At("HEAD"), remap = false)
    private void внешность(CallbackInfo ci) {
        ClientPlayNetworking.registerGlobalReceiver(Внешность.Спросить.TYPE, (вопрос, контекст) -> контекст.client().execute(() -> ВыборВнешности.пришло(вопрос)));
        ClientTickEvents.END_CLIENT_TICK.register(ВыборВнешности::тик);
        ClientPlayConnectionEvents.DISCONNECT.register((связь, игра) -> игра.execute(ВыборВнешности::сброс));
        // обращение к игроку: что выбрано на сервере
        ClientPlayNetworking.registerGlobalReceiver(net.donila.friend.entity.Обращение.Сейчас.TYPE, (с, контекст) -> контекст.client().execute(() -> net.donila.friend.client.ОбращениеЭкран.пришло(с)));
        ClientPlayConnectionEvents.DISCONNECT.register((связь, игра) -> игра.execute(net.donila.friend.client.ОбращениеЭкран::сброс));
    }
}
