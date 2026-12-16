package net.donila.friend.client.okno;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Optional;
import java.util.OptionalDouble;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4fStack;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

/**
 * Картинка-в-картинке для окна Бори: своя перспектива, свой туман, мир из КамераБори.
 * Стандартный prepare() у PictureInPictureRenderer ставит ортографию — здесь он переписан целиком.
 *
 */
@Environment(EnvType.CLIENT)
public final class ОкноМираРендер extends PictureInPictureRenderer<ОкноМираСостояние> {
   private GpuTexture цвет;
   private GpuTextureView видЦвета;
   private GpuTexture глубина;
   private GpuTextureView видГлубины;
   private final Projection проекция = new Projection();
   private final ProjectionMatrixBuffer буферПроекции = new ProjectionMatrixBuffer("Окно Бори");
   private final SubmitNodeStorage заявки = new SubmitNodeStorage();
   private final MappableRingBuffer туман = new MappableRingBuffer(() -> "Окно Бори: туман", 130, FogRenderer.FOG_UBO_SIZE);

   @Override
   public void prepare(ОкноМираСостояние с, GuiRenderState gui, FeatureRenderDispatcher рисует, int масштаб) {
      int w = (с.x1() - с.x0()) * масштаб;
      int h = (с.y1() - с.y0()) * масштаб;
      if (w <= 0 || h <= 0) {
         return;
      }
      this.текстуры(w, h);
      КамераБори.Кадр к = КамераБори.кадр(с.кого(), с.доля());
      float[] фон = к.фон();
      GpuDevice устройство = RenderSystem.getDevice();
      устройство.createCommandEncoder().clearColorAndDepthTextures(this.цвет, new Vector4f(фон[0], фон[1], фон[2], 1.0F), this.глубина, 0.0);
      this.проекция.setupPerspective(0.05F, 128.0F, КамераБори.ОБЗОР, w, h);
      RenderSystem.setProjectionMatrix(this.буферПроекции.getBuffer(this.проекция), ProjectionType.PERSPECTIVE);
      GpuBufferSlice былТуман = RenderSystem.getShaderFog();
      RenderSystem.setShaderFog(this.туман(фон, к.туманОт(), к.туманДо()));
      Matrix4fStack вид = RenderSystem.getModelViewStack();
      вид.pushMatrix();
      вид.identity();
      вид.mul(к.вид());
      Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.LEVEL);

      try {
         КамераБори.сдать(к, с.кого(), с.доля(), this.заявки);
         try (
            FeatureRenderDispatcher.PreparedFrame кадр = рисует.prepareFrame(this.заявки);
            RenderPass проход = устройство.createCommandEncoder()
               .createRenderPass(() -> "Окно Бори", this.видЦвета, Optional.empty(), this.видГлубины, OptionalDouble.empty());
         ) {
            RenderSystem.bindDefaultUniforms(проход);
            FeatureRenderDispatcher.renderAllFeatures(проход, кадр);
         }
      } finally {
         вид.popMatrix();
         if (былТуман != null) {
            RenderSystem.setShaderFog(былТуман);
         }
         this.туман.rotate();
      }

      gui.addBlitToCurrentLayer(
         new BlitRenderState(
            RenderPipelines.GUI_TEXTURED,
            TextureSetup.singleTexture(this.видЦвета, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
            с.pose(),
            с.x0(),
            с.y0(),
            с.x1(),
            с.y1(),
            0.0F,
            1.0F,
            1.0F,
            0.0F,
            -1,
            с.scissorArea(),
            null
         )
      );
   }

   private GpuBufferSlice туман(float[] фон, float от, float до) {
      GpuBufferSlice кусок = this.туман.currentBuffer().slice(0L, FogRenderer.FOG_UBO_SIZE);
      try (GpuBufferSlice.MappedView v = this.туман.currentBuffer().map(false, true)) {
         Std140Builder.intoBuffer(v.data())
            .putVec4(new Vector4f(фон[0], фон[1], фон[2], 1.0F))
            .putFloat(от)
            .putFloat(до)
            .putFloat(от)
            .putFloat(до)
            .putFloat(до)
            .putFloat(до);
      }
      return кусок;
   }

   private void текстуры(int w, int h) {
      if (this.цвет != null && (this.цвет.getWidth(0) != w || this.цвет.getHeight(0) != h)) {
         this.освободить();
      }
      if (this.цвет == null) {
         GpuDevice устройство = RenderSystem.getDevice();
         this.цвет = устройство.createTexture(() -> "Окно Бори", 13, GpuFormat.RGBA8_UNORM, w, h, 1, 1);
         this.видЦвета = устройство.createTextureView(this.цвет);
         this.глубина = устройство.createTexture(() -> "Окно Бори: глубина", 9, GpuFormat.D32_FLOAT, w, h, 1, 1);
         this.видГлубины = устройство.createTextureView(this.глубина);
      }
   }

   private void освободить() {
      if (this.видЦвета != null) {
         this.видЦвета.close();
         this.цвет.close();
         this.видГлубины.close();
         this.глубина.close();
      }
      this.цвет = null;
      this.видЦвета = null;
      this.глубина = null;
      this.видГлубины = null;
   }

   @Override
   public void close() {
      this.освободить();
      this.туман.close();
      this.буферПроекции.close();
      super.close();
   }

   @Override
   public Class<ОкноМираСостояние> getRenderStateClass() {
      return ОкноМираСостояние.class;
   }

   @Override
   protected void renderToTexture(ОкноМираСостояние с, PoseStack поза, SubmitNodeCollector сдать) {
      // не используется: prepare() переписан
   }

   @Override
   protected String getTextureLabel() {
      return "borya_window";
   }
}
