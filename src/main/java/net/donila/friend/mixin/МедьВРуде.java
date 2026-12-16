package net.donila.friend.mixin;

import net.donila.friend.task.МедьРуда;
import net.donila.friend.task.ПодЗемлёй;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Медь считается рудой, если игрок так решил (МедьРуда). Имя метода задано шаблоном: кириллицу Mixin в селекторе не принимает. */
@Mixin(value = ПодЗемлёй.class, remap = false)
public abstract class МедьВРуде {
    @Inject(method = "/^\\u0440\\u0443\\u0434\\u043d\\u043e\\u0435$/", at = @At("HEAD"), cancellable = true, remap = false)
    private static void медь(ItemStack s, CallbackInfoReturnable<Boolean> cir) {
        if (МедьРуда.руда(s)) cir.setReturnValue(true);
    }
}
