package net.donila.friend.mixin;

import java.util.List;
import net.donila.friend.entity.ЧьиБлоки;
import net.donila.friend.home.Placed;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Карточка 358: Placed.свежие внутри «ты строишь» отсеивает блоки других игроков. */
@Mixin(value = Placed.class, remap = false)
public abstract class СвежиеПоХозяину {
    @Inject(method = "/^\\u0441\\u0432\\u0435\\u0436\\u0438\\u0435$/", at = @At("RETURN"), cancellable = true, remap = false, require = 1)
    private void отсеять(BlockPos центр, int радиус, long сЧего, CallbackInfoReturnable<List<BlockPos>> cir) {
        cir.setReturnValue(ЧьиБлоки.отсеять(cir.getReturnValue()));
    }
}
