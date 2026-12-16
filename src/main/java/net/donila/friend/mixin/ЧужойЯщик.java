package net.donila.friend.mixin;

import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЧьиЯщики;
import net.donila.friend.entity.Хозяева;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Карточка 305: в тике Бори ящик, поставленный другим игроком, — «не ящик» (Box.at → null). Все задачи
 * (разгрузка, руда, саженцы, «берёт из сундука», ChestWords) выбирают сундук через Box.at — фильтр один на всех.
 */
@Mixin(value = Box.class, remap = false)
public abstract class ЧужойЯщик {
    @Inject(method = "at", at = @At("RETURN"), cancellable = true, remap = false, require = 1)
    private static void чужойНеТрогать(Level мир, BlockPos где, CallbackInfoReturnable<Container> cir) {
        if (cir.getReturnValue() == null) return;
        BoryaEntity б = Хозяева.тикает();
        if (б != null && ЧьиЯщики.чужой(мир, где, б)) cir.setReturnValue(null);
    }
}
