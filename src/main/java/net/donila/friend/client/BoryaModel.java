package net.donila.friend.client;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

@Environment(EnvType.CLIENT)
final class BoryaModel extends PlayerModel {
   private static final float РУКА_ВПЕРЁД = -0.8F;

   BoryaModel(ModelPart корень) {
      super(корень, true);
   }

   @Override
   public void setupAnim(AvatarRenderState s) {
      super.setupAnim(s);
      if (!(s instanceof ХодокСостояние х)) {
         return;
      }
      if (х.спит) {
         for (ModelPart часть : List.of(this.rightArm, this.leftArm, this.rightLeg, this.leftLeg)) {
            часть.xRot = 0.0F;
            часть.yRot = 0.0F;
            часть.zRot = 0.0F;
         }
      } else if (х.леваяВперёд) {
         this.leftArm.xRot = РУКА_ВПЕРЁД;
         this.leftArm.yRot = 0.0F;
         this.leftArm.zRot = 0.0F;
      }
   }
}
