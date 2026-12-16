package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Встречает;
import net.donila.friend.task.Разлука;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Дружба, «Встречает»: каждый тик Бори отмечаем, был ли хозяин рядом. */
@Mixin(value = Разлука.class, remap = false)
public abstract class ДружбаРазлука {
    @Inject(method = "tick", at = @At("HEAD"), remap = false, require = 1)
    private void отметить(BoryaEntity who, CallbackInfo ci) {
        Встречает.отметить(who);
    }
}
