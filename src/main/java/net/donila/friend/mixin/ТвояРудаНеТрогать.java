package net.donila.friend.mixin;

import net.donila.friend.task.Кирка;
import net.donila.friend.task.ТвояРуда;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** «Под тобой» → «твоя»: руда рядом с тобой или под твоим взглядом — не его. */
@Mixin(value = Кирка.class, remap = false)
public abstract class ТвояРудаНеТрогать {
    @Inject(method = "/^\\u043f\\u043e\\u0434\\u0422\\u043e\\u0431\\u043e\\u0439$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void твоя(Player ты, BlockPos б, CallbackInfoReturnable<Boolean> cir) {
        if (ТвояРуда.твоя(ты, б)) cir.setReturnValue(true);
    }
}
