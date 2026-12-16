package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.ДомКнопкой;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Дом по кнопке (10.12): закреплённый дом не меняется угадыванием — ни постройками рядом, ни ночёвками в другом месте.
 * Закрепление пишется в NBT рядом с домом.
 */
@Mixin(value = HomeMemory.class, remap = false)
public abstract class ДомЗакреплён {
    @Shadow private HomeMemory.Дом дом;
    @Shadow private HomeMemory.Дом ждёт;
    @Unique private HomeMemory.Дом былДом;

    @Inject(method = "/^\\u043f\\u0440\\u043e\\u0432\\u0435\\u0440\\u0438\\u0442\\u044c$/", at = @At("HEAD"), remap = false, require = 1)
    private void доПроверки(BoryaEntity who, ServerPlayer игрок, CallbackInfo ci) {
        this.былДом = this.дом;
    }

    @Inject(method = "/^\\u043f\\u0440\\u043e\\u0432\\u0435\\u0440\\u0438\\u0442\\u044c$/", at = @At("RETURN"), remap = false, require = 1)
    private void послеПроверки(BoryaEntity who, ServerPlayer игрок, CallbackInfo ci) {
        if (ДомКнопкой.закреплён((HomeMemory) (Object) this)) {
            this.дом = this.былДом;
            this.ждёт = null;
        }
        this.былДом = null;
    }

    @Inject(method = "/^\\u0437\\u0430\\u0431\\u044b\\u0442\\u044c$/", at = @At("HEAD"), remap = false, require = 1)
    private void забыл(CallbackInfo ci) {
        ДомКнопкой.закреплён((HomeMemory) (Object) this, false);
    }

    @Inject(method = "save", at = @At("RETURN"), remap = false, require = 1)
    private void записать(CompoundTag tag, CallbackInfo ci) {
        if (ДомКнопкой.закреплён((HomeMemory) (Object) this) && this.дом != null) tag.putBoolean("ДомЗакреплён", true);
    }

    @Inject(method = "load", at = @At("RETURN"), remap = false, require = 1)
    private void прочитать(CompoundTag tag, CallbackInfo ci) {
        ДомКнопкой.закреплён((HomeMemory) (Object) this, this.дом != null && tag.getBooleanOr("ДомЗакреплён", false));
    }
}
