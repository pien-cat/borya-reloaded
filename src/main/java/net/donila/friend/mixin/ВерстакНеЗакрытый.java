package net.donila.friend.mixin;

import net.donila.friend.task.ДеревянныеВещи;
import net.donila.friend.task.СтанцииБори;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * T14 D4, доработка: верстак обложили блоками — раньше Боря ждал минуту и снова шёл к тому же верстаку.
 * Теперь поиск «верстак рядом» пропускает закрытые верстаки: есть другой — берёт его, нет — Боря ставит новый.
 * Логика — в task/СтанцииБори. Имя метода кириллическое — шаблон с \\u-кодами.
 */
@Mixin(value = ДеревянныеВещи.class, remap = false)
public abstract class ВерстакНеЗакрытый {
    // static BlockPos верстакРядом(ServerLevel, BlockPos)
    @Inject(method = "/^\\u0432\\u0435\\u0440\\u0441\\u0442\\u0430\\u043a\\u0420\\u044f\\u0434\\u043e\\u043c$/", at = @At("RETURN"), cancellable = true, remap = false)
    private static void неЗакрытый(ServerLevel мир, BlockPos где, CallbackInfoReturnable<BlockPos> cir) {
        BlockPos нашёл = cir.getReturnValue();
        BlockPos другой = СтанцииБори.верстакНеЗакрытый(мир, где, нашёл);
        if (другой != нашёл) cir.setReturnValue(другой);
    }
}
