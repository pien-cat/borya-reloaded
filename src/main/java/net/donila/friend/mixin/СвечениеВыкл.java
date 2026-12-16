package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЦветСвеченияБори;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Клиент: «Свечение — выкл» в настройках хозяина Бори — контур не рисуется (в норе и пока ведёт к алмазам).
 */
@Mixin(value = Minecraft.class, remap = false)
public abstract class СвечениеВыкл {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true, remap = false)
    private void безКонтура(Entity сущность, CallbackInfoReturnable<Boolean> cir) {
        if (сущность instanceof BoryaEntity && ((ЦветСвеченияБори)(Object)сущность).цветСвечения() < 0) cir.setReturnValue(false);
    }
}
