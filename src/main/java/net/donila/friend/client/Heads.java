package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class Heads {
   private static final float СТЕРЖЕНЬ = 1.501F;

   private Heads() {
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   public static Vec3 где(Entity кто, float доля) {
      if (!(кто instanceof LivingEntity живой && !живой.isBaby())) {
         return null;
      } else if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(кто) instanceof LivingEntityRenderer живойРисует)) {
         return null;
      } else {
         // 26.3: модель ставится из состояния отрисовки, а не из сущности
         LivingEntityRenderState состояние = (LivingEntityRenderState)живойРисует.createRenderState(живой, доля);
         EntityModel модель = живойРисует.getModel();
         модель.setupAnim(состояние);
         float тело = Mth.rotLerp(доля, живой.yBodyRotO, живой.yBodyRot);
         PoseStack стек = new PoseStack();
         стек.translate(
            Mth.lerp((double)доля, живой.xo, живой.getX()), Mth.lerp((double)доля, живой.yo, живой.getY()), Mth.lerp((double)доля, живой.zo, живой.getZ())
         );
         стек.rotateDegrees(Axis.YP, 180.0F - тело);
         стек.scale(-1.0F, -1.0F, 1.0F);
         стек.scale(живой.getScale(), живой.getScale(), живой.getScale());
         стек.translate(0.0F, -1.501F, 0.0F);
         Heads.Лучший лучший = new Heads.Лучший();
         if (модель instanceof HeadedModel сГоловой) {
            обойти(сГоловой.getHead(), стек, лучший, false);
         } else {
            обойти(модель.root(), стек, лучший, true);
         }

         return лучший.объём < 0.0F ? null : new Vec3(лучший.середина.x(), лучший.середина.y(), лучший.середина.z());
      }
   }

   private static void обойти(ModelPart деталь, PoseStack стек, Heads.Лучший лучший, boolean толькоГолова) {
      деталь.visit(стек, (поза, путь, номер, кубик) -> {
         if (!толькоГолова || путь.contains("head")) {
            float объём = (кубик.maxX - кубик.minX) * (кубик.maxY - кубик.minY) * (кубик.maxZ - кубик.minZ);
            if (!(объём <= лучший.объём)) {
               лучший.объём = объём;
               лучший.середина.set((кубик.minX + кубик.maxX) / 32.0F, (кубик.minY + кубик.maxY) / 32.0F, (кубик.minZ + кубик.maxZ) / 32.0F);
               поза.pose().transformPosition(лучший.середина);
            }
         }
      });
   }

   @Environment(EnvType.CLIENT)
   private static final class Лучший {
      float объём = -1.0F;
      final Vector3f середина = new Vector3f();
   }
}
