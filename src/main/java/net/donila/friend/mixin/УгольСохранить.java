package net.donila.friend.mixin;

import net.donila.friend.task.СвояШахта;
import net.donila.friend.task.УгольПоход;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** «Накопай угля» переживает сохранение мира: метка рядом с данными своей шахты. */
@Mixin(value = СвояШахта.class, remap = false)
public abstract class УгольСохранить {
    @Inject(method = "save", at = @At("TAIL"), remap = false, require = 1)
    private void сохранить(CompoundTag tag, CallbackInfo ci) {
        СвояШахта ш = (СвояШахта) (Object) this;
        if (УгольПоход.угольный(ш.поход())) tag.putBoolean(УгольПоход.КЛЮЧ, true);
        else tag.remove(УгольПоход.КЛЮЧ);
    }

    @Inject(method = "load", at = @At("TAIL"), remap = false, require = 1)
    private void загрузить(CompoundTag tag, long сейчас, CallbackInfo ci) {
        СвояШахта ш = (СвояШахта) (Object) this;
        if (ш.поход() != null && tag.getBooleanOr(УгольПоход.КЛЮЧ, false)) УгольПоход.отметитьЗагруженный(ш.поход());
    }
}
