package net.donila.friend.mixin;

import net.donila.friend.task.СамПросится;
import net.donila.friend.task.Шахта;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * T25-4: вопрос «пойдём в шахту?» ждал ответа 20 с и сам становился «Нет» — игрок не успевала
 * открыть колесо. Теперь 60 с (1200 тиков), и в Шахте, и в «Сам ходит в шахту».
 * Имя метода кириллическое — шаблон с \\u-кодами.
 */
@Mixin(value = {Шахта.class, СамПросится.class}, remap = false)
public abstract class ВопросДольше {
    // boolean ждётДолго(long)
    @ModifyConstant(method = "/^\\u0436\\u0434\\u0451\\u0442\\u0414\\u043e\\u043b\\u0433\\u043e$/", constant = @Constant(longValue = 400L), remap = false)
    private long дольше(long было) {
        return 1200L;
    }
}
