package net.donila.friend.client.okno;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/** заявка на картинку окна Бори: кого показываем и где. */
@Environment(EnvType.CLIENT)
record ОкноМираСостояние(LivingEntity кого, float доля, int x0, int y0, int x1, int y1, @Nullable ScreenRectangle scissorArea)
   implements PictureInPictureRenderState {
   @Override
   public float scale() {
      return 1.0F;
   }

   @Override
   public ScreenRectangle bounds() {
      return PictureInPictureRenderState.getBounds(this.x0, this.y0, this.x1, this.y1, this.scissorArea);
   }
}
