package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Мультиплеер, срез 1: мешок открывается только у своего Бори. */
@Mixin(value = BoryaBag.class, remap = false)
public abstract class СвойБоряМешок {
    @Inject(method = "/^\\u043e\\u0442\\u043a\\u0440\\u044b\\u0442\\u044c$/", at = @At("HEAD"), cancellable = true, remap = false)
    private static void свой(Player игрок, BoryaEntity боря, CallbackInfo ci) {
        if (!Хозяева.свой(боря, игрок)) {
            игрок.sendOverlayMessage(Component.literal("Это чужой Боря — мешок у него не открыть"));
            ci.cancel();
        }
    }
}
