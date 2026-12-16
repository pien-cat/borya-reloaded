package net.donila.friend.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Поесть;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Живая игра 08.12: «Найди еды» приносил 5–8 — охота кончалась на запасе 10 сытости,
 * рядом с игроком зверей искал в 16 бл. По «Найди еды» — до 24 и в 32 бл. Свой голод — как было.
 */
@Mixin(value = Поесть.class, remap = false)
public abstract class ЕдыПобольше {
    @ModifyConstant(method = "/^\\u043e\\u0445\\u043e\\u0442\\u0430\\u0414\\u0430\\u043b\\u044c\\u0448\\u0435$/", constant = @Constant(doubleValue = 10.0), remap = false, require = 1)
    private double запасДляТебя(double было, @Local(argsOnly = true) BoryaEntity who) {
        return who.найдиЕды() != null ? 24.0 : было;
    }

    @ModifyConstant(method = "/^\\u043e\\u0445\\u043e\\u0442\\u0430\\u0414\\u0430\\u043b\\u044c\\u0448\\u0435$/", constant = @Constant(intValue = 16), remap = false, require = 1)
    private int дальДляТебя(int было, @Local(argsOnly = true) BoryaEntity who) {
        return who.найдиЕды() != null ? 32 : было;
    }
}
