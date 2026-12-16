package net.donila.friend.mixin;

import net.donila.friend.entity.ЧьиЯщики;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Карточка 305: игрок поставил блок-контейнер — запомнить, кто (контейнер — навсегда, любой блок — пока свежий, карточка 358). */
@Mixin(value = BlockItem.class, remap = false)
public abstract class ЯщикПоставил {
    @Inject(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;", at = @At("RETURN"), remap = false, require = 1)
    private void запомнить(BlockPlaceContext место, CallbackInfoReturnable<InteractionResult> cir) {
        if (cir.getReturnValue().consumesAction() && место.getLevel() instanceof ServerLevel мир && место.getPlayer() != null) {
            ЧьиЯщики.поставил(мир, место.getClickedPos(), место.getPlayer());
            net.donila.friend.entity.ЧьиБлоки.поставил(мир, место.getClickedPos(), место.getPlayer());
        }
    }
}
