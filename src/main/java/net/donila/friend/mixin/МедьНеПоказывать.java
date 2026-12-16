package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.РудаПоНастройкам;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** «Медь — руда»: медь Боря копает как руду, но показывать её не зовёт (назвал бы железом). */
@Mixin(targets = "net.donila.friend.task.ПоказываетРуду", remap = false)
public abstract class МедьНеПоказывать {
    @Inject(method = "begin", at = @At("HEAD"), remap = false)
    private void до(BoryaEntity who, CallbackInfo ci) {
        РудаПоНастройкам.показывает = true;
    }

    @Inject(method = "begin", at = @At("RETURN"), remap = false)
    private void после(BoryaEntity who, CallbackInfo ci) {
        РудаПоНастройкам.показывает = false;
    }
}
