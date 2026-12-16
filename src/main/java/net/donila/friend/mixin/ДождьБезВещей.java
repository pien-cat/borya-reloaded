package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.ДелаетВещи;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Живая игра 08.12, 20:13: под дождём каждые 4 с «укрыться» → «дерево из сундука» (сундук под дождём) → снова «укрыться».
 * Пока идёт дождь и Боря под крышей, за вещами не выходит.
 */
@Mixin(value = ДелаетВещи.class, remap = false)
public abstract class ДождьБезВещей {
    @Inject(method = "claims", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void неВДождь(BoryaEntity who, CallbackInfoReturnable<Boolean> cir) {
        if (who.level() instanceof ServerLevel мир && мир.isRaining() && !мир.canSeeSky(who.blockPosition().above())) cir.setReturnValue(false);
    }
}
