package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Лишнее;
import net.donila.friend.task.МешокПобольше;
import net.donila.friend.task.ЗапасБори;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Свой запас еды Бори — не лишнее: до 24 шт. лучшей еды и до 16 шт. сырья для готовки остаются в мешке, в разгрузку
 * и в «выкинуть» не идут (см. task/ЗапасБори). Оба счёта «своего»: бета (27 ячеек) и «мешок побольше» (36).
 */
@Mixin(value = {Лишнее.class, МешокПобольше.class}, remap = false)
public abstract class ЗапасЕдыВМешке {
    @Inject(method = "/^\\u0441\\u0432\\u043e\\u0451$/", at = @At("RETURN"), remap = false, require = 1)
    private static void запас(BoryaEntity who, CallbackInfoReturnable<int[]> cir) {
        ЗапасБори.добавить(who, cir.getReturnValue());
    }
}
