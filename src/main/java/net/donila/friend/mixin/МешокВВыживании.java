package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокНараспашку;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Мешок нараспашку»: Shift+удар открывает мешок Бори и в выживании, если навык взят;
 * окно живёт, пока Боря жив и ближе 8 блоков. Творческий — как было.
 */
@Mixin(value = BoryaBag.class, remap = false)
public abstract class МешокВВыживании {
    @Inject(method = "/^\\u043c\\u043e\\u0436\\u043d\\u043e$/", at = @At("HEAD"), cancellable = true, remap = false)
    private static void можноИВВыживании(Player игрок, CallbackInfoReturnable<Boolean> cir) {
        if (игрок.isShiftKeyDown() && !игрок.isSpectator() && !игрок.getAbilities().instabuild && МешокНараспашку.открыт()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "stillValid", at = @At("RETURN"), cancellable = true, remap = false)
    private void держатьОткрытым(Player игрок, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || игрок.getAbilities().instabuild) return;
        BoryaEntity боря = МешокНараспашку.чей((BoryaBag)(Object)this);
        if (МешокНараспашку.можноСмотреть(игрок, боря)) cir.setReturnValue(true);
    }
}
