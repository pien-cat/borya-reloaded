package net.donila.friend.mixin;

import net.donila.friend.task.Ревнует;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ревность: игрок приручил волка, кота, попугая (TameableEntity.setOwner(PlayerEntity) — его зовёт ванильное приручение).
 * Разведение (setOwnerUuid) и загрузка мира сюда не попадают.
 */
@Mixin(value = TamableAnimal.class, remap = false)
public abstract class ПриручилЗверя {
    @Inject(method = "tame", at = @At("TAIL"), remap = false, require = 1)
    private void приручил(Player игрок, CallbackInfo ci) {
        if (игрок != null && !игрок.level().isClientSide()) Ревнует.приручил((TamableAnimal) (Object) this, игрок);
    }
}
