package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.НочьРядом;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Отметка 1 (08.12): ночью рядом с тобой под крышей Боря без дела не бродит и не ходит «посмотреть» — стоит
 * (новый круг «постоять» вместо afterRest/roam). Подробно — НочьРядом.
 */
@Mixin(value = NothingToDo.class, remap = false)
public abstract class НочьюСпокойно {
    @Shadow(remap = false)
    private void rest(BoryaEntity who) {}

    @Inject(method = "afterRest", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void неРазглядывать(BoryaEntity who, CallbackInfo ci) {
        if (!НочьРядом.спокойно(who)) return;
        НочьРядом.стою(who, "пойти посмотреть");
        rest(who);
        ci.cancel();
    }

    @Inject(method = "roam", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void неБродить(BoryaEntity who, CallbackInfo ci) {
        if (!НочьРядом.спокойно(who)) return;
        НочьРядом.стою(who, "бродить");
        rest(who);
        ci.cancel();
    }
}
