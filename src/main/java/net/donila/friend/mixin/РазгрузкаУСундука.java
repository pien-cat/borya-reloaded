package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Склад;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * КСундуку (поход «положить лишнее»): на время тика Склад знает, у какого сундука Боря, — Лишнее.вЯщик кладёт
 * туда только запланированное (см. РазгрузкаПоСкладу). За один поход — до 8 сундуков (в бете 4): по складу вещи
 * расходятся по категориям, и с четырьмя остаток ждал бы, пока мешок снова наберёт 9 лишних мест.
 */
@Mixin(targets = "net.donila.friend.task.КСундуку", remap = false)
public abstract class РазгрузкаУСундука {
    @Shadow(remap = false) private BlockPos сундук;

    // Итог тик(BoryaEntity, ServerLevel, long)
    @Inject(method = "/^\\u0442\\u0438\\u043a$/", at = @At("HEAD"), remap = false, require = 1)
    private void уСундука(BoryaEntity who, ServerLevel мир, long сейчас, CallbackInfoReturnable<Object> cir) {
        Склад.разгружаюУ(who, this.сундук);
    }

    @Inject(method = "/^\\u0442\\u0438\\u043a$/", at = @At("RETURN"), remap = false, require = 1)
    private void отСундука(BoryaEntity who, ServerLevel мир, long сейчас, CallbackInfoReturnable<Object> cir) {
        Склад.разгрузилУ(who);
    }

    // private boolean следующий(BoryaEntity, ServerLevel, long): if (this.сундуков >= 4 ...)
    @ModifyConstant(method = "/^\\u0441\\u043b\\u0435\\u0434\\u0443\\u044e\\u0449\\u0438\\u0439$/", constant = @Constant(intValue = 4), remap = false, require = 1)
    private int большеСундуков(int было) {
        return 8;
    }
}
