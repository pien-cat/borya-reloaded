package net.donila.friend.mixin;

import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.ЗоныВДеле;
import net.donila.friend.task.Грядка;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Огород из «Настроек Бори»: свою грядку не копает. */
// Селектор только по имени: в Mixin 0.8.7 при «/имя/ desc=/…/» имя не учитывается, решает один desc.
@Mixin(value = Грядка.class, remap = false)
public abstract class ОгородИгрока {
    @Inject(method = "/^\\u043d\\u0430\\u0439\\u0442\\u0438$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void неКопать(ServerLevel мир, HomeMemory.Дом дом, CallbackInfoReturnable<BlockPos> cir) {
        if (ЗоныВДеле.естьОгород()) cir.setReturnValue(null);
    }
}
