package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Кухня;
import net.donila.friend.task.Поесть;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Поесть» не ест то, что кухня собрала на блюдо (бронь в {@link Кухня}), пока сытость не ниже 2.
 * Нашлась другая еда в мешке — ест её; нет — «Поесть» идёт к сундуку, как с пустым мешком.
 * Тест K 10.12: голодный Боря съел хлеб и говядину, собранные на гамбургер.
 */
@Mixin(value = Поесть.class, remap = false)
public abstract class ЗаготовкуНеЕсть {
    @Inject(method = "/^\\u0432\\u044b\\u0431\\u0440\\u0430\\u0442\\u044c$/", at = @At("RETURN"), cancellable = true, remap = false, require = 1)
    private static void мимоЗаготовки(BoryaEntity who, double сыт, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack s = cir.getReturnValue();
        // «Найди еды» (12.12): несомое игроку сам не ест, пока сытость не ниже 5 — ниже «Поесть» и так добывает себе.
        // Сверх порции — можно себе (игрок: «сам себе пусть тоже оставляет»).
        if (s != null && !s.isEmpty() && who.найдиЕды() != null && сыт >= net.donila.friend.task.ЕдаТебе.САМ_НИЖЕ
            && !net.donila.friend.task.ЕдаТебе.себеМожно(who, s)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        if (s == null || s.isEmpty() || сыт < Кухня.БРОНЬ_ВЫШЕ || !Кухня.забронировано(who, s)) return;
        cir.setReturnValue(Кухня.мимоБрони(who, сыт));
    }
}
