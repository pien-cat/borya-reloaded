package net.donila.friend.mixin;

import net.donila.friend.client.ХодокСостояние;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Наше состояние отрисовки запоминает, какой рендер его собрал (см. РендерХодока). */
@Mixin(value = EntityRenderer.class, remap = false)
public abstract class РендерХодокаСоздание {
    @Inject(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("RETURN"), remap = false, require = 1)
    private void запомнить(Entity кто, float доля, CallbackInfoReturnable<EntityRenderState> ci) {
        if (ci.getReturnValue() instanceof ХодокСостояние х) х.рендер = (EntityRenderer<?, ?>) (Object) this;
    }
}
