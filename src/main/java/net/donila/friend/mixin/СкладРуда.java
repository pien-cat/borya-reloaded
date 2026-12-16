package net.donila.friend.mixin;

import net.donila.friend.entity.РудаПоНастройкам;
import net.donila.friend.task.Склад;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Склад: медь и редстоун при «выкл» в «Настройках Бори» — «прочее», не «руда».
 *  Селектор — только по имени: с «desc=» миксин цеплялся ко всем методам Склада с (ItemStack) — подписьИз и неКласть, —
 *  и сортировка падала с ClassCastException (живая игра 12.12 08:17). Метод «кат» в Складе один. */
@Mixin(value = Склад.class, remap = false)
public abstract class СкладРуда {
    @Inject(method = "/^\\u043a\\u0430\\u0442$/", at = @At("RETURN"), cancellable = true, remap = false, require = 1)
    private static void поНастройке(ItemStack s, CallbackInfoReturnable<Склад.Кат> cir) {
        Склад.Кат к = РудаПоНастройкам.кат(cir.getReturnValue(), s);
        if (к != cir.getReturnValue()) cir.setReturnValue(к);
    }
}
