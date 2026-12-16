package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЧьиЯщики;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.task.Печка;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Карточка 305: печи Боря берёт мимо Box.at — через Печка.тут (своя, «свободная рядом», плавильня).
 * В тике Бори печь, поставленная другим игроком, — «не печь».
 */
@Mixin(value = Печка.class, remap = false)
public abstract class ЧужаяПечь {
    @Inject(method = "/^\\u0442\\u0443\\u0442$/", at = @At("RETURN"), cancellable = true, remap = false, require = 1)
    private static void чужуюНеТрогать(ServerLevel мир, BlockPos где, CallbackInfoReturnable<AbstractFurnaceBlockEntity> cir) {
        if (cir.getReturnValue() == null) return;
        BoryaEntity б = Хозяева.тикает();
        if (б != null && ЧьиЯщики.чужой(мир, где, б)) cir.setReturnValue(null);
    }
}
