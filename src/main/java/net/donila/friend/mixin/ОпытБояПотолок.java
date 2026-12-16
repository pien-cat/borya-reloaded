package net.donila.friend.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Опыт боя за одного моба: было до 50 (крипер, сильный скелет — сразу несколько уровней), стало до 15.
 * Зомби по-прежнему 6, скелет 15, паук 4. Отметка 11.12 «очки боя копит как ненормальный».
 */
@Mixin(targets = "net.donila.friend.task.Fight", remap = false)
public abstract class ОпытБояПотолок {
    @ModifyConstant(method = "/^\\u043e\\u043f\\u044b\\u0442$/", constant = @Constant(doubleValue = 50.0), remap = false, require = 1)
    private static double потолок(double было) {
        return 15.0;
    }
}
