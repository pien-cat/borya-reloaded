package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;

@Environment(EnvType.CLIENT)
public class WalkerRenderer extends HumanoidMobRenderer<WalkerEntity, AvatarRenderState, PlayerModel> {
   private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/player/slim/alex.png");
   private final Identifier skin;

   public WalkerRenderer(Context context) {
      this(context, TEXTURE);
   }

   protected WalkerRenderer(Context context, Identifier skin) {
      this(context, skin, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true));
   }

   protected WalkerRenderer(Context context, Identifier skin, PlayerModel модель) {
      super(context, модель, 0.5F);
      this.skin = skin;
   }

   @Override
   public AvatarRenderState createRenderState() {
      return new ХодокСостояние();
   }

   @Override
   public void extractRenderState(WalkerEntity who, AvatarRenderState s, float доля) {
      super.extractRenderState(who, s, доля);
      if (s instanceof ХодокСостояние х) {
         х.кто = who;
         х.доля = доля;
         х.спит = who.hasPose(Pose.SLEEPING);
         х.леваяВперёд = who instanceof BoryaEntity боря && боря.показывает()
            || цветок(who.getOffhandItem())
            || who.getOffhandItem().is(ItemTags.FISHES)
            || who.getOffhandItem().is(ItemTags.SWORDS)
            || who.getOffhandItem().is(ItemTags.AXES);
      }
   }

   /** в 26.3 нет ItemTags.FLOWERS: цветок — предмет-блок из BlockTags.FLOWERS */
   private static boolean цветок(ItemStack вещь) {
      return вещь.getItem() instanceof BlockItem блок && блок.getBlock().defaultBlockState().is(BlockTags.FLOWERS);
   }

   @Override
   public Identifier getTextureLocation(AvatarRenderState s) {
      return this.skin;
   }

   /** плавание: как у игрока (в 26.3 HumanoidMobRenderer этого не делает) */
   @Override
   protected void setupRotations(AvatarRenderState s, PoseStack stack, float bodyRot, float scale) {
      super.setupRotations(s, stack, bodyRot, scale);
      float swim = s.swimAmount;
      if (swim > 0.0F) {
         float lie = s.isInWater ? -90.0F - s.xRot : -90.0F;
         stack.rotateDegrees(Axis.XP, Mth.lerp(swim, 0.0F, lie));
         if (s.isVisuallySwimming) {
            stack.translate(0.0F, -1.0F, 0.3F);
         }
      }
   }
}
