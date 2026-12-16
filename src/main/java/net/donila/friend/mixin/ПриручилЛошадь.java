package net.donila.friend.mixin;

import net.donila.friend.task.Ревнует;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ревность: игрок приручил лошадь, осла, мула, ламу (AbstractHorseEntity.bondWithPlayer). */
@Mixin(value = AbstractHorse.class, remap = false)
public abstract class ПриручилЛошадь {
    @Inject(method = "tameWithName", at = @At("RETURN"), remap = false, require = 1)
    private void приручил(Player игрок, CallbackInfoReturnable<Boolean> cir) {
        if (игрок != null && Boolean.TRUE.equals(cir.getReturnValue()) && !игрок.level().isClientSide()) Ревнует.приручил((AbstractHorse) (Object) this, игрок);
    }
}
