package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.СвояШахта;
import net.donila.friend.task.УгольПоход;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** «Накопай угля»: в счёт похода только уголь; ниже нуля норму не переносит — домой с тем, что накопал. */
@Mixin(targets = "net.donila.friend.task.СвояШахта$Поход", remap = false)
public abstract class УгольВСчёт {
    @ModifyReturnValue(method = "/^\\u0432\\u0421\\u0447\\u0451\\u0442$/", at = @At("RETURN"), remap = false, require = 1)
    private boolean толькоУголь(boolean было, int пояс, ПодЗемлёй.Руда какая) {
        СвояШахта.Поход п = (СвояШахта.Поход) (Object) this;
        return УгольПоход.угольный(п) ? УгольПоход.вСчёт(п, пояс, какая) : было;
    }

    @Inject(method = "/^\\u043f\\u0435\\u0440\\u0435\\u043d\\u0435\\u0441\\u0442\\u0438\\u0412\\u043d\\u0438\\u0437$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void неВниз(int пояс, CallbackInfo ci) {
        СвояШахта.Поход п = (СвояШахта.Поход) (Object) this;
        if (!УгольПоход.угольный(п)) return;
        УгольПоход.нижеНуля(п, пояс);
        ci.cancel();
    }
}
