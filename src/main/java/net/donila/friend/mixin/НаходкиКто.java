package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Добывает;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.Находки;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** «Находки»: пока идёт Добывает.бить (Боря бьёт руду вместе с тобой), помнить, какой Боря копает. */
@Mixin(value = Добывает.class, remap = false)
public abstract class НаходкиКто {
    @Inject(method = "/^\\u0431\\u0438\\u0442\\u044c$/", at = @At("HEAD"), remap = false, require = 1)
    private void начал(BoryaEntity who, ServerLevel мир, Кирка к, BlockPos б, CallbackInfo ci) {
        Находки.КТО.set(who);
    }

    @Inject(method = "/^\\u0431\\u0438\\u0442\\u044c$/", at = @At("RETURN"), remap = false, require = 1)
    private void кончил(BoryaEntity who, ServerLevel мир, Кирка к, BlockPos б, CallbackInfo ci) {
        Находки.КТО.remove();
    }
}
