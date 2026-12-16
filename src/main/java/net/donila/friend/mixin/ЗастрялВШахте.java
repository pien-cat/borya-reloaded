package net.donila.friend.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.СамВШахту;
import net.donila.friend.task.СвояШахта;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Своя шахта: Боря застрял (10.12, живая игра). Докопал жилу в яме у лавы на y=-56, дороги назад нет
 * (4 клетки), «жар» обрывает дело каждые полсекунды, а begin() обнуляет счёт неудач — до «выбраться
 * наверх» он не доходил никогда, а перенос к хозяину отказывал «в походе в свою шахту».
 * Сторож: считаем перезапуски дела на одном и том же блоке. 20 подряд — выбирается наверх сам
 * (наверхСам переживает перезапуски). Если и через 2 минуты на том же блоке — бросает поход,
 * тогда обычный перенос к хозяину снова работает.
 */
@Mixin(value = СамВШахту.class, remap = false)
public abstract class ЗастрялВШахте {
    @Unique private static final int НАВЕРХ_ПОСЛЕ = 20;
    @Unique private static final int БРОСИТЬ_ЧЕРЕЗ = 2400;
    @Unique private BlockPos былГде;
    @Unique private int былКогда = Integer.MIN_VALUE;
    @Unique private int раз;
    @Unique private int сТика;

    @Inject(method = "begin", at = @At("RETURN"), remap = false, require = 1)
    private void сторож(BoryaEntity who, CallbackInfo ci) {
        BlockPos я = who.blockPosition().immutable();
        int сейчас = who.tickCount;
        if (я.equals(this.былГде) && сейчас - this.былКогда >= 0 && сейчас - this.былКогда <= 100) {
            this.раз++;
        } else {
            this.раз = 0;
            this.сТика = сейчас;
        }
        this.былГде = я;
        this.былКогда = сейчас;
        СвояШахта ш = who.свояШахта();
        if (!ш.вПоходе()) return;
        if (this.раз == НАВЕРХ_ПОСЛЕ && !ш.наверхСам()) {
            ш.наверхСам(true);
            McFriend.LOGGER.info("Боря: своя шахта — застрял: {} раз подряд начинаю дело в {} и не схожу с места; выбираюсь наверх сам", this.раз, я.toShortString());
        }
        if (this.раз >= НАВЕРХ_ПОСЛЕ && сейчас - this.сТика >= БРОСИТЬ_ЧЕРЕЗ) {
            ш.кончить(false);
            this.раз = 0;
            this.сТика = сейчас;
            McFriend.LOGGER.info("Боря: своя шахта — застрял в {} больше 2 минут, наверх не выбрался: бросаю поход, пусть перенесёт к хозяину", я.toShortString());
        }
    }
}
