package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Находки;
import net.donila.friend.task.СамВШахту;
import net.donila.friend.task.СвояШахта;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** «Находки»: то же для своей шахты (СамВШахту.бить). */
@Mixin(value = СамВШахту.class, remap = false)
public abstract class НаходкиКтоСам {
    @Inject(method = "/^\\u0431\\u0438\\u0442\\u044c$/", at = @At("HEAD"), remap = false, require = 1)
    private void начал(BoryaEntity who, ServerLevel мир, СвояШахта.Поход п, BlockPos б, BlockState s, CallbackInfo ci) {
        Находки.КТО.set(who);
    }

    @Inject(method = "/^\\u0431\\u0438\\u0442\\u044c$/", at = @At("RETURN"), remap = false, require = 1)
    private void кончил(BoryaEntity who, ServerLevel мир, СвояШахта.Поход п, BlockPos б, BlockState s, CallbackInfo ci) {
        Находки.КТО.remove();
    }
}
