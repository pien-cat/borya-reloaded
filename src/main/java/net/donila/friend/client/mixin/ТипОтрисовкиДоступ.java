package net.donila.friend.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** RenderType.create в 26.3 закрыт пакетом — свои типы (линии сквозь стены) делаем через него. */
@Environment(EnvType.CLIENT)
@Mixin(RenderType.class)
public interface ТипОтрисовкиДоступ {
   @Invoker("create")
   static RenderType mcfriend$create(String name, RenderSetup setup) {
      throw new AssertionError();
   }
}
