package net.donila.friend.mixin;

import java.util.List;
import net.donila.friend.client.skills.ТекстыБояШахты;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Окно «Шахта»: новые описания узлов в подсказке, без «забаговано» (10.12). Только клиент. */
@Mixin(targets = "net.donila.friend.client.skills.MineScreen", remap = false)
public abstract class ПодсказкиШахты {
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "/^\\u0441\\u0442\\u0440\\u043e\\u043a\\u0438$/", at = @At("RETURN"), cancellable = true, remap = false, require = 1)
    private void новыеСтроки(@Coerce Object узел, CallbackInfoReturnable<List> cir) {
        cir.setReturnValue(ТекстыБояШахты.шахта(cir.getReturnValue(), узел));
    }
}
