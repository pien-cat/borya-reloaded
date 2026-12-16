package net.donila.friend.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** состояние кадра интерфейса — чтобы класть туда свои четырёхугольники (Кисть). */
@Environment(EnvType.CLIENT)
@Mixin(GuiGraphicsExtractor.class)
public interface ХолстДоступ {
   @Accessor("guiRenderState")
   GuiRenderState mcfriend$состояние();
}
