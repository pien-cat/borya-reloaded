package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.НочьРядом;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Отметка 1 (08.12): ночью рядом с тобой под крышей от стены отворачивается не чаще раза в 30 с. */
@Mixin(targets = "net.donila.friend.task.Survey", remap = false)
public abstract class НочьюНеВертится {
    // private boolean отСтены(BoryaEntity)
    @Inject(method = "/^\\u043e\\u0442\\u0421\\u0442\\u0435\\u043d\\u044b$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void реже(BoryaEntity who, CallbackInfoReturnable<Boolean> cir) {
        if (НочьРядом.недавноОтСтены(who) && НочьРядом.спокойно(who)) cir.setReturnValue(false);
    }

    @Inject(method = "/^\\u043e\\u0442\\u0421\\u0442\\u0435\\u043d\\u044b$/", at = @At("RETURN"), remap = false, require = 1)
    private void запомнить(BoryaEntity who, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) НочьРядом.отвернулся(who);
    }
}
