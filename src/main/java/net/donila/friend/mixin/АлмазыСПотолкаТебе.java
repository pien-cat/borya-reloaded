package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Добывает;
import net.donila.friend.task.КАлмазам;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 12.12: алмазы под потолком (тебе с пола не достать) Боря добывает сам — и добытое сразу кидает тебе. */
@Mixin(value = Добывает.class, remap = false)
public abstract class АлмазыСПотолкаТебе {
    @Inject(method = "begin", at = @At("TAIL"), remap = false, require = 1)
    private void начал(BoryaEntity who, CallbackInfo ci) {
        КАлмазам.добычаНачата(who, (Добывает) (Object) this);
    }

    @Inject(method = "end", at = @At("TAIL"), remap = false, require = 1)
    private void кончил(BoryaEntity who, CallbackInfo ci) {
        КАлмазам.добычаКончена(who, (Добывает) (Object) this);
    }
}
