package net.donila.friend.mixin;

import net.donila.friend.client.McFriendClient;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.skills.НавыкиСеть;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Мультиплеер, срез 3 (карточка 304), клиент: экран навыков читает свой снимок с сервера,
 * а действия (взять узел, отметить показ) пересылает на сервер.
 */
@Mixin(value = McFriendClient.class, remap = false)
public abstract class НавыкиКлиент {
    @Inject(method = "onInitializeClient", at = @At("HEAD"), remap = false)
    private void навыкиПоСети(CallbackInfo ci) {
        WorldSkills.клиентскийПоток = Thread.currentThread();
        НавыкиСеть.ПЕРЕСЫЛКА = д -> {
            if (ClientPlayNetworking.canSend(НавыкиСеть.Действие.TYPE)) ClientPlayNetworking.send(д);
        };
        ClientPlayNetworking.registerGlobalReceiver(НавыкиСеть.Снимок.TYPE, (снимок, контекст) -> контекст.client().execute(() -> WorldSkills.сКлиента(снимок.тег())));
        ClientPlayConnectionEvents.DISCONNECT.register((связь, игра) -> игра.execute(WorldSkills::клиентСброс));
    }
}
