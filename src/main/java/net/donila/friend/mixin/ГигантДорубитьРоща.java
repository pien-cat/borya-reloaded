package net.donila.friend.mixin;

import net.donila.friend.task.Роща;
import net.donila.friend.wood.Trees;
import net.donila.friend.wood.НачатоеДерево;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Отметка 6 (10.12): начатый гигант при нарублено ≥ сколько — «не гигант», дорубить до конца. Подробно — wood/НачатоеДерево. */
@Mixin(value = Роща.class, remap = false)
public abstract class ГигантДорубитьРоща {
    // public boolean гигант(Trees.Дерево)
    @Inject(method = "/^\\u0433\\u0438\\u0433\\u0430\\u043d\\u0442$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void дорубить(Trees.Дерево д, CallbackInfoReturnable<Boolean> cir) {
        if (НачатоеДерево.дорубать(д)) cir.setReturnValue(false);
    }
}
