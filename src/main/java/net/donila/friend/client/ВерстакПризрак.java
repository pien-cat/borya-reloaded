package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import com.mojang.blaze3d.vertex.QuadInstance;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

@Environment(EnvType.CLIENT)
public final class ВерстакПризрак {
   private static final int АЛЬФА = 120;
   private static boolean ждёт;
   private static boolean печка;

   private ВерстакПризрак() {
   }

   public static void показ(boolean on, boolean печь) {
      ждёт = on;
      печка = печь;
   }

   public static void forget() {
      ждёт = false;
   }

   public static void render(МирКисть.Кадр context) {
      if (ждёт) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel мир = context.world();
         МирКисть.Буферы буферы = context.consumers();
         if (мир != null && буферы != null && mc.player != null && mc.hitResult instanceof BlockHitResult прицел && прицел.getType() == Type.BLOCK) {
            BlockPos клетка = мир.getBlockState(прицел.getBlockPos()).canBeReplaced()
               ? прицел.getBlockPos()
               : прицел.getBlockPos().relative(прицел.getDirection());
            BlockState верстак = (печка ? Blocks.FURNACE : Blocks.CRAFTING_TABLE).defaultBlockState();
            BlockStateModel модель = mc.getModelManager().getBlockStateModelSet().get(верстак);
            List<BlockStateModelPart> части = new ArrayList<>();
            модель.collectParts(RandomSource.create(42L), части);
            Vec3 камера = context.camera().getPosition();
            PoseStack стопка = context.matrixStack();
            стопка.pushPose();
            стопка.translate(клетка.getX() - камера.x, клетка.getY() - камера.y, клетка.getZ() - камера.z);
            стопка.translate(0.5F, 0.5F, 0.5F);
            стопка.scale(0.996F, 0.996F, 0.996F);
            стопка.translate(-0.5F, -0.5F, -0.5F);
            // было: обёртка Прозрачно над вершинами; теперь тот же цвет через QuadInstance
            boolean можно = можно(мир, клетка);
            QuadInstance оттенок = new QuadInstance();
            оттенок.setColor(АЛЬФА << 24 | 0xFF0000 | (можно ? 0xFFFF : 0x6666));
            оттенок.setLightCoords(LightCoordsUtil.getLightCoords(мир, клетка));
            оттенок.setOverlayCoords(OverlayTexture.NO_OVERLAY);
            VertexConsumer кисть = буферы.getBuffer(Sheets.translucentBlockItemSheet());
            PoseStack.Pose поза = стопка.last();
            for (BlockStateModelPart часть : части) {
               for (Direction сторона : Direction.values()) {
                  for (BakedQuad квад : часть.getQuads(сторона)) {
                     кисть.putBakedQuad(поза, квад, оттенок);
                  }
               }
               for (BakedQuad квад : часть.getQuads(null)) {
                  кисть.putBakedQuad(поза, квад, оттенок);
               }
            }
            стопка.popPose();
         }
      }
   }

   private static boolean можно(ClientLevel мир, BlockPos p) {
      BlockState там = мир.getBlockState(p);
      return там.canBeReplaced() && там.getFluidState().isEmpty() && мир.getBlockState(p.below()).isFaceSturdy(мир, p.below(), Direction.UP)
         ? мир.getEntitiesOfClass(LivingEntity.class, new AABB(p), e -> e instanceof Player || e instanceof BoryaEntity).isEmpty()
         : false;
   }
}
