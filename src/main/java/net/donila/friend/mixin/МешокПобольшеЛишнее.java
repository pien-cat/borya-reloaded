package net.donila.friend.mixin;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Лишнее;
import net.donila.friend.task.МешокПобольше;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Мешок побольше» (borya.мешок2): «лишнее» Бори считается по всем 36 общим ячейкам, а не по 27.
 * Пока новые ячейки не в деле (узел не взят и они пусты) — код беты без изменений.
 */
@Mixin(value = Лишнее.class, remap = false)
public abstract class МешокПобольшеЛишнее {
    @Inject(method = "/^\\u0441\\u0432\\u043e\\u0451$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void своё(BoryaEntity who, CallbackInfoReturnable<int[]> cir) {
        if (МешокПобольше.вДеле(who)) cir.setReturnValue(МешокПобольше.своё(who));
    }

    @Inject(method = "/^\\u043c\\u0435\\u0441\\u0442$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void мест(BoryaEntity who, CallbackInfoReturnable<Integer> cir) {
        if (МешокПобольше.вДеле(who)) cir.setReturnValue(МешокПобольше.мест(who));
    }

    @Inject(method = "/^\\u0437\\u0430\\u0431\\u0438\\u0442$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void забит(BoryaEntity who, CallbackInfoReturnable<Boolean> cir) {
        if (МешокПобольше.больше(who)) cir.setReturnValue(МешокПобольше.забит(who));
    }

    @Inject(method = "/^\\u0432\\u044b\\u043a\\u0438\\u043d\\u0443\\u0442\\u044c$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void выкинуть(BoryaEntity who, CallbackInfoReturnable<ItemStack> cir) {
        if (МешокПобольше.вДеле(who)) cir.setReturnValue(МешокПобольше.выкинуть(who));
    }

    @Inject(method = "/^\\u043b\\u0438\\u0448\\u043d\\u0435\\u0435$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void лишнее(BoryaEntity who, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (МешокПобольше.вДеле(who)) cir.setReturnValue(МешокПобольше.лишнее(who));
    }

    @Inject(method = "/^\\u043f\\u043e\\u043b\\u043e\\u0436\\u0438\\u0442\\u044c$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void положить(BoryaEntity who, Container ящик, CallbackInfoReturnable<Integer> cir) {
        if (МешокПобольше.вДеле(who)) cir.setReturnValue(МешокПобольше.положить(who, ящик));
    }
}
