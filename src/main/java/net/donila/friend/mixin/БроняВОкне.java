package net.donila.friend.mixin;

import net.donila.friend.client.БроняБори;
import net.donila.friend.client.okno.ОкноБориScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Клиент: пока окно Бори рисует его модель (метод «боря»), броня на модели видна. */
@Mixin(value = ОкноБориScreen.class, remap = false)
public abstract class БроняВОкне {
    @Inject(method = "/^\\u0431\\u043e\\u0440\\u044f$/", at = @At("HEAD"), remap = false, require = 1)
    private void начало(CallbackInfo ci) { БроняБори.окноНачало(); }

    @Inject(method = "/^\\u0431\\u043e\\u0440\\u044f$/", at = @At("RETURN"), remap = false, require = 1)
    private void конец(CallbackInfo ci) { БроняБори.окноКонец(); }
}
