package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.OpenSkills;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.donila.friend.skills.УсталостьКто;

/**
 * Навыки «Выносливость I/II» (ветка Бори): скорость убывания энергии ×0.8 (I) и ×0.64 (I+II);
 * сон и отдых восстанавливают энергию ×1.25 (II); III — голодный теряет силы вдвое меньше лишнего. Ноль остаётся нулём.
 */
@Mixin(value = Tiredness.class, remap = false)
public abstract class ВыносливостьБори {
    @Inject(method = "tick", at = @At("HEAD"), remap = false)
    private void кто(BoryaEntity who, CallbackInfo ci) {
        УсталостьКто.КТО.set(who);
    }

    @ModifyArg(method = "tick", remap = false, at = @At(value = "INVOKE", target = "Lnet/donila/friend/meter/Meter;speed(D)V"))
    private double медленнее(double скорость) {
        BoryaEntity who = УсталостьКто.КТО.get();
        double к = 1.0;
        // III (09.12): голодный устаёт вдвое меньше лишнего — множитель голода 2.0 → 1.5, 1.2 → 1.1
        if (who != null && OpenSkills.открыт("borya", "выносл3")) {
            double сытость = who.meters().value("сытость");
            double голод = сытость < 2.0 ? 2.0 : (сытость < 5.0 ? 1.2 : 1.0);
            к *= (1.0 + (голод - 1.0) * 0.5) / голод;
        }
        if (OpenSkills.открыт("borya", "выносл1")) к *= 0.8;
        if (OpenSkills.открыт("borya", "выносл2")) к *= 0.8;
        return скорость * к;
    }

    @ModifyArg(method = "tick", remap = false, at = @At(value = "INVOKE", target = "Lnet/donila/friend/meter/Meter;add(D)V"))
    private double быстрееВысыпается(double сколько) {
        return OpenSkills.открыт("borya", "выносл2") && сколько > 0 ? сколько * 1.25 : сколько;
    }
}
