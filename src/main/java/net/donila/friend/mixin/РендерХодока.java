package net.donila.friend.mixin;

import net.donila.friend.client.ХодокСостояние;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 26.3: EntityRenderDispatcher.getRenderer(state) любое AvatarRenderState отдаёт рендеру игрока
 * по state.skin — и Боря, ходок, лупоглазыч рисовались Стивом с ванильной моделью.
 * Наше состояние помнит свой рендер (ставит РендерХодокаСоздание) — его и отдаём.
 */
@Mixin(value = EntityRenderDispatcher.class, remap = false)
public abstract class РендерХодока {
    @Inject(method = "getRenderer(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;)Lnet/minecraft/client/renderer/entity/EntityRenderer;", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void свойРендер(EntityRenderState s, CallbackInfoReturnable<EntityRenderer<?, ?>> ci) {
        if (s instanceof ХодокСостояние х && х.рендер != null) ci.setReturnValue(х.рендер);
    }
}
