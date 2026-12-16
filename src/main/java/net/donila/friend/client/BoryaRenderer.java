package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.entity.СХозяином;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public class BoryaRenderer extends WalkerRenderer {
   private static final Identifier SKIN = McFriend.id("textures/entity/borya2.png");

   public BoryaRenderer(Context context) {
      super(context, SKIN, new BoryaModel(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
      this.addLayer(new FaceLayer<>(this));
      this.addLayer(
         new HumanoidArmorLayer<>(
            this,
            ArmorModelSet.bake(ModelLayers.PLAYER_SLIM_ARMOR, context.getModelSet(), часть -> new PlayerModel(часть, true)),
            context.getEquipmentRenderer()
         )
      );
   }

   /** лук — в правой, щит — в левой; остальное как у ходока (руки опущены) */
   @Override
   protected ArmPose getArmPose(WalkerEntity who, HumanoidArm рука) {
      if (рука == HumanoidArm.RIGHT) {
         return who.isUsingItem() && who.getUseItem().is(Items.BOW) ? ArmPose.BOW_AND_ARROW : ArmPose.EMPTY;
      }
      return who.isUsingItem() && who.getUsedItemHand() == InteractionHand.OFF_HAND && who.getUseItem().is(Items.SHIELD) ? ArmPose.BLOCK : ArmPose.EMPTY;
   }

   @Override
   public void extractRenderState(WalkerEntity who, AvatarRenderState s, float доля) {
      super.extractRenderState(who, s, доля);
      if (s instanceof ХодокСостояние х) {
         // карточка 303: своя раскраска Бори (раньше — миксин РаскраскаБори на getTextureLocation)
         х.раскраска = who instanceof BoryaEntity ? ((СХозяином)who).раскраскаБори() : -1;
      }
   }

   @Override
   public Identifier getTextureLocation(AvatarRenderState s) {
      if (s instanceof ХодокСостояние х && х.раскраска >= 0 && х.раскраска < 10) {
         return ВыборВнешности.скин(х.раскраска);
      }
      return super.getTextureLocation(s);
   }

   @Override
   public Vec3 getRenderOffset(AvatarRenderState s) {
      return s.isCrouching ? new Vec3(0.0, -0.125, 0.0) : super.getRenderOffset(s);
   }

   @Override
   public void submit(AvatarRenderState s, PoseStack поза, SubmitNodeCollector сдать, CameraRenderState камера) {
      super.submit(s, поза, сдать, камера);
      if (BubbleHud.надГоловой() && ВыводРеплик.наЭкран() && s instanceof ХодокСостояние х && х.кто != null) {
         Bubbles.draw(х.кто, s, поза, сдать, камера);
      }
   }
}
