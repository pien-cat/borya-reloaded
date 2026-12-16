package net.donila.friend.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.task.ЗапасЖелеза;
import net.donila.friend.task.ПечкаУчёт;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * T13 D2: в ЗапасЖелеза.наказать Боря брал слитков «моё + долг», сколько бы ни отнял у игрока. Если игрок
 * спрятал украденное в сундук, железо удваивалось (было 5, стало 7). Теперь — «моё + отнятое»; остаток
 * долга пропадает, Боря дуется как раньше. Локальные: 4 — отнял, 5 — моё, 6 — слитков (таблицы
 * локальных в классе нет, поэтому по индексу).
 */
@Mixin(value = ЗапасЖелеза.class, remap = false)
public abstract class ПечкаБезДубля {
    @ModifyVariable(method = "/^\\u043d\\u0430\\u043a\\u0430\\u0437\\u0430\\u0442\\u044c$/", at = @At("STORE"), index = 4, remap = false)
    private int запомнитьОтнял(int отнял) { ПечкаУчёт.отнял = отнял; return отнял; }

    @ModifyVariable(method = "/^\\u043d\\u0430\\u043a\\u0430\\u0437\\u0430\\u0442\\u044c$/", at = @At("STORE"), index = 5, remap = false)
    private int запомнитьМоё(int моё) { ПечкаУчёт.моё = моё; return моё; }

    @ModifyVariable(method = "/^\\u043d\\u0430\\u043a\\u0430\\u0437\\u0430\\u0442\\u044c$/", at = @At("STORE"), index = 6, remap = false)
    private int неБольшеОтнятого(int слитков) {
        int моё = ПечкаУчёт.моё;
        if (слитков <= моё) return слитков; // долг за топливо или долга нет
        int честно = моё + Math.min(ПечкаУчёт.отнял, слитков - моё);
        if (честно != слитков)
            McFriend.LOGGER.info("Боря: железо — не вернул: беру не {}, а {} слитков (моё {} + отнял {}), остаток долга пропал",
                    слитков, честно, моё, ПечкаУчёт.отнял);
        return честно;
    }
}
