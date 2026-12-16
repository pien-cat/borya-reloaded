package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.wheel.Wheel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Мультиплеер, срез 1: колесо (R) управляет только своим Борей (или ничейным, пока своего нет). */
@Mixin(value = Wheel.class, remap = false)
public abstract class СвойБоряКолесо {
    @Inject(method = "/^\\u0431\\u043b\\u0438\\u0436\\u043d\\u0438\\u0439$/", at = @At("HEAD"), cancellable = true, remap = false)
    private static void свой(ServerPlayer игрок, CallbackInfoReturnable<BoryaEntity> cir) {
        cir.setReturnValue(Хозяева.свойБоря(игрок, 128.0));
    }
}
