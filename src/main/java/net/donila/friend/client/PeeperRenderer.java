package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.donila.friend.face.Peeper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class PeeperRenderer extends HumanoidMobRenderer<Peeper, AvatarRenderState, PlayerModel> {
   private static final Identifier SKIN = McFriend.id("textures/entity/borya2.png");

   public PeeperRenderer(Context context) {
      super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
      this.addLayer(new FaceLayer<>(this));
   }

   @Override
   public AvatarRenderState createRenderState() {
      return new ХодокСостояние();
   }

   @Override
   public void extractRenderState(Peeper peeper, AvatarRenderState s, float доля) {
      super.extractRenderState(peeper, s, доля);
      if (s instanceof ХодокСостояние х) {
         х.кто = peeper;
         х.доля = доля;
      }
   }

   @Override
   public Identifier getTextureLocation(AvatarRenderState s) {
      return SKIN;
   }
}
