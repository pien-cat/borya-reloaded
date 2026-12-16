package net.donila.friend.mixin;

import net.donila.friend.client.БроняБори;
import net.donila.friend.client.ХодокСостояние;
import net.donila.friend.entity.BoryaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Клиент: слой брони (HumanoidArmorLayer) у Бори не рисуется — броня надета и защищает,
 * но на модели её не видно. Кроме окна Бори (БроняБори.вОкне). Игроков и других существ не касается.
 * 26.3: слой рисует из состояния (submit), Борю узнаём по ХодокСостояние.кто.
 */
@Mixin(value = HumanoidArmorLayer.class, remap = false)
public abstract class БроняНевидима {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
        at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void безБрони(PoseStack поза, SubmitNodeCollector сдать, int свет, HumanoidRenderState сост, float a, float b, CallbackInfo ci) {
        if (сост instanceof ХодокСостояние х && х.кто instanceof BoryaEntity && !БроняБори.вОкне()) ci.cancel();
    }
}
