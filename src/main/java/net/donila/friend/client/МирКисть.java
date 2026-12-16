package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.client.mixin.ТипОтрисовкиДоступ;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Рисование в мире под 26.3 для рендеров, писанных под WorldRenderContext 1.21.1.
 *
 * В 26.3 мир не рисуют «сейчас», а сдают заявки в SubmitNodeCollector. Здесь — кадр с прежними
 * matrixStack()/camera()/consumers(): вершины пишутся в память по типам отрисовки, а в конце кадра
 * сдаются заявками submitCustomGeometry. Плюс замены пропавших помощников: залитая коробка
 * (DebugRenderer.renderFilledBox), надпись над миром (DebugRenderer.renderFloatingText), ломаная линия
 * (RenderType.debugLineStrip) и линии сквозь стены (раньше — RenderSystem.disableDepthTest).
 *
 */
@Environment(EnvType.CLIENT)
public final class МирКисть {
   private static final List<Рисователь> ВСЕ = new ArrayList<>();
   /** линии, которые видно сквозь блоки (как с выключенной проверкой глубины в 1.21.1) */
   public static final RenderType ЛИНИИ_СКВОЗЬ = ТипОтрисовкиДоступ.mcfriend$create(
      "mcfriend_lines_see_through",
      RenderSetup.builder(Кисть.копия(RenderPipelines.LINES_TRANSLUCENT, "lines_see_through", BlendFunction.TRANSLUCENT, true))
         .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
         .createRenderSetup()
   );

   private МирКисть() {
   }

   @FunctionalInterface
   public interface Рисователь {
      void render(МирКисть.Кадр кадр);
   }

   public static void добавить(Рисователь р) {
      if (ВСЕ.isEmpty()) {
         LevelRenderEvents.COLLECT_SUBMITS.register(МирКисть::кадр);
      }
      ВСЕ.add(р);
   }

   private static void кадр(LevelRenderContext ctx) {
      for (Рисователь р : ВСЕ) {
         Кадр к = new Кадр(ctx);
         р.render(к);
         к.буферы.отдать();
      }
   }

   /** позиция камеры (бывшее Camera.getPosition()) */
   public record Камера(Vec3 getPosition) {
   }

   public static final class Кадр {
      private final LevelRenderContext ctx;
      private final PoseStack поза = new PoseStack();
      private final Буферы буферы;

      Кадр(LevelRenderContext ctx) {
         this.ctx = ctx;
         this.буферы = new Буферы(ctx.submitNodeCollector(), ctx.levelState().cameraRenderState);
      }

      /** пустая поза: координаты — от камеры, как в 1.21.1 после translate(-камера) */
      public PoseStack matrixStack() {
         return this.поза;
      }

      public Камера camera() {
         return new Камера(this.ctx.levelState().cameraRenderState.pos);
      }

      public Буферы consumers() {
         return this.буферы;
      }

      public ClientLevel world() {
         return Minecraft.getInstance().level;
      }

      public SubmitNodeCollector сдать() {
         return this.ctx.submitNodeCollector();
      }

      public CameraRenderState камераЦеликом() {
         return this.ctx.levelState().cameraRenderState;
      }
   }

   /** бывший MultiBufferSource: вершины копятся по типам и сдаются в конце */
   public static final class Буферы {
      private final SubmitNodeCollector сдать;
      private final CameraRenderState камера;
      private final Map<RenderType, Запись> записи = new LinkedHashMap<>();
      private float ширина = 2.0F;

      public Буферы(SubmitNodeCollector сдать, CameraRenderState камера) {
         this.сдать = сдать;
         this.камера = камера;
      }

      /** толщина линий, если вершина её не задала (бывший RenderSystem.lineWidth) */
      public void ширинаЛиний(float ширина) {
         this.ширина = ширина;
      }

      public VertexConsumer getBuffer(RenderType тип) {
         return this.записи.computeIfAbsent(тип, t -> new Запись(t));
      }

      /** новая ломаная (бывший RenderType.debugLineStrip(ширина)): каждая следующая точка соединяется с прошлой */
      public VertexConsumer полоса(float ширина) {
         return new Полоса((Запись)this.getBuffer(RenderTypes.linesTranslucent()), ширина);
      }

      public void отдать() {
         for (Запись з : this.записи.values()) {
            if (з.вершины.isEmpty()) {
               continue;
            }
            boolean нужнаШирина = з.тип.format().contains(DefaultVertexFormat.LINE_WIDTH_SEMANTIC_NAME);
            float ширина = this.ширина;
            this.сдать.submitCustomGeometry(new PoseStack(), з.тип, (pose, vc) -> з.повторить(vc, нужнаШирина ? ширина : Float.NaN));
         }
         this.записи.clear();
      }
   }

   /** запись вершин одного типа; повторяется в настоящий VertexConsumer при сдаче */
   public static final class Запись implements VertexConsumer {
      final RenderType тип;
      final List<float[]> вершины = new ArrayList<>();
      private float[] тек;

      /** вершины по 17 чисел (см. ниже); для своих повторов с позой — окно Бори */
      public List<float[]> вершины() {
         return this.вершины;
      }

      public RenderType тип() {
         return this.тип;
      }

      public Запись(RenderType тип) {
         this.тип = тип;
      }

      // ячейки: 0-2 позиция, 3 цвет, 4-5 uv, 6-7 uv1, 8-9 uv2, 10-11 uv3, 12-14 нормаль, 15 ширина, 16 какие заданы
      @Override
      public VertexConsumer addVertex(float x, float y, float z) {
         this.тек = new float[17];
         this.тек[0] = x;
         this.тек[1] = y;
         this.тек[2] = z;
         this.вершины.add(this.тек);
         return this;
      }

      private VertexConsumer пометить(int бит) {
         this.тек[16] = Float.intBitsToFloat(Float.floatToRawIntBits(this.тек[16]) | бит);
         return this;
      }

      @Override
      public VertexConsumer setColor(int r, int g, int b, int a) {
         return this.setColor(a << 24 | r << 16 | g << 8 | b);
      }

      @Override
      public VertexConsumer setColor(int argb) {
         this.тек[3] = Float.intBitsToFloat(argb);
         return this.пометить(1);
      }

      @Override
      public VertexConsumer setUv(float u, float v) {
         this.тек[4] = u;
         this.тек[5] = v;
         return this.пометить(2);
      }

      @Override
      public VertexConsumer setUv1(int u, int v) {
         this.тек[6] = Float.intBitsToFloat(u);
         this.тек[7] = Float.intBitsToFloat(v);
         return this.пометить(4);
      }

      @Override
      public VertexConsumer setUv2(int u, int v) {
         this.тек[8] = Float.intBitsToFloat(u);
         this.тек[9] = Float.intBitsToFloat(v);
         return this.пометить(8);
      }

      @Override
      public VertexConsumer setUv3(float u, float v) {
         this.тек[10] = u;
         this.тек[11] = v;
         return this.пометить(16);
      }

      @Override
      public VertexConsumer setNormal(float x, float y, float z) {
         this.тек[12] = x;
         this.тек[13] = y;
         this.тек[14] = z;
         return this.пометить(32);
      }

      @Override
      public VertexConsumer setLineWidth(float w) {
         this.тек[15] = w;
         return this.пометить(64);
      }

      void повторить(VertexConsumer vc, float ширина) {
         for (float[] в : this.вершины) {
            int м = Float.floatToRawIntBits(в[16]);
            VertexConsumer к = vc.addVertex(в[0], в[1], в[2]);
            к.setColor((м & 1) != 0 ? Float.floatToRawIntBits(в[3]) : -1);
            if ((м & 2) != 0) {
               к.setUv(в[4], в[5]);
            }
            if ((м & 4) != 0) {
               к.setUv1(Float.floatToRawIntBits(в[6]), Float.floatToRawIntBits(в[7]));
            }
            if ((м & 8) != 0) {
               к.setUv2(Float.floatToRawIntBits(в[8]), Float.floatToRawIntBits(в[9]));
            }
            if ((м & 16) != 0) {
               к.setUv3(в[10], в[11]);
            }
            if ((м & 32) != 0) {
               к.setNormal(в[12], в[13], в[14]);
            }
            if ((м & 64) != 0) {
               к.setLineWidth(в[15]);
            } else if (!Float.isNaN(ширина)) {
               к.setLineWidth(ширина);
            }
         }
      }
   }

   /** ломаная поверх записи линий: точки превращаются в пары (было LINE_STRIP, в 26.3 — только LINES) */
   static final class Полоса implements VertexConsumer {
      private final Запись линии;
      private final float ширина;
      private float[] было;
      private float[] тек;

      Полоса(Запись линии, float ширина) {
         this.линии = линии;
         this.ширина = ширина;
      }

      private void закрыть() {
         if (this.тек != null) {
            if (this.было != null) {
               this.точка(this.было);
               this.точка(this.тек);
            }
            this.было = this.тек;
            this.тек = null;
         }
      }

      private void точка(float[] в) {
         this.линии.addVertex(в[0], в[1], в[2]).setColor(Float.floatToRawIntBits(в[3])).setNormal(в[4], в[5], в[6]).setLineWidth(this.ширина);
      }

      @Override
      public VertexConsumer addVertex(float x, float y, float z) {
         this.закрыть();
         this.тек = new float[]{x, y, z, Float.intBitsToFloat(-1), 0.0F, 1.0F, 0.0F};
         // точку отдаём, когда закончили её настраивать: при следующей или при сдаче (см. setNormal)
         return this;
      }

      @Override
      public VertexConsumer setColor(int r, int g, int b, int a) {
         return this.setColor(a << 24 | r << 16 | g << 8 | b);
      }

      @Override
      public VertexConsumer setColor(int argb) {
         this.тек[3] = Float.intBitsToFloat(argb);
         return this;
      }

      @Override
      public VertexConsumer setUv(float u, float v) {
         return this;
      }

      @Override
      public VertexConsumer setUv1(int u, int v) {
         return this;
      }

      @Override
      public VertexConsumer setUv2(int u, int v) {
         return this;
      }

      @Override
      public VertexConsumer setUv3(float u, float v) {
         return this;
      }

      @Override
      public VertexConsumer setNormal(float x, float y, float z) {
         this.тек[4] = x;
         this.тек[5] = y;
         this.тек[6] = z;
         // нормаль — последнее, что задают точке ломаной: соединяем сразу
         this.закрыть();
         return this;
      }

      @Override
      public VertexConsumer setLineWidth(float w) {
         return this;
      }
   }

   // ---------- бывшие помощники DebugRenderer ----------

   /** залитая коробка (бывший DebugRenderer.renderFilledBox(поза, буферы, AABB, …)) */
   public static void коробка(PoseStack поза, Буферы буферы, AABB b, float r, float g, float bl, float a) {
      VertexConsumer vc = буферы.getBuffer(RenderTypes.debugFilledBox());
      // как DebugRenderer.renderFilledBox(…, AABB, …) в 1.21.1: координаты в системе позы (камеру вычитает вызывающий)
      Matrix4f m = поза.last().pose();
      float x0 = (float)b.minX, y0 = (float)b.minY, z0 = (float)b.minZ;
      float x1 = (float)b.maxX, y1 = (float)b.maxY, z1 = (float)b.maxZ;
      int c = net.minecraft.util.ARGB.colorFromFloat(a, r, g, bl);
      float[][] грани = {
         {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0},
         {x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0}, {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1},
         {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, {x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1}
      };
      for (float[] г : грани) {
         for (int i = 0; i < 4; i++) {
            vc.addVertex(m, г[i * 3], г[i * 3 + 1], г[i * 3 + 2]).setColor(c);
         }
      }
   }

   /** надпись над миром, всегда лицом к камере (бывший DebugRenderer.renderFloatingText) */
   public static void надпись(Кадр кадр, String текст, double x, double y, double z, int цвет, float масштаб) {
      надпись(кадр.буферы, текст, x, y, z, цвет, масштаб);
   }

   /** то же с прежними аргументами (поза, буферы, …): поза не нужна — надпись сама ставится от камеры */
   public static void надпись(PoseStack поза, Буферы буферы, String текст, double x, double y, double z, int цвет, float масштаб) {
      надпись(буферы, текст, x, y, z, цвет, масштаб);
   }

   public static void надпись(PoseStack поза, Буферы буферы, String текст, double x, double y, double z, int цвет) {
      надпись(буферы, текст, x, y, z, цвет, 0.02F);
   }

   private static void надпись(Буферы буферы, String текст, double x, double y, double z, int цвет, float масштаб) {
      CameraRenderState к = буферы.камера;
      PoseStack p = new PoseStack();
      p.translate((float)(x - к.pos.x), (float)(y - к.pos.y), (float)(z - к.pos.z));
      p.rotate(к.orientation);
      p.scale(масштаб, -масштаб, масштаб);
      Font шрифт = Minecraft.getInstance().font;
      float w = шрифт.width(текст) / 2.0F;
      буферы.сдать
         .submitText(p, -w, 0.0F, Component.literal(текст).getVisualOrderText(), false, Font.DisplayMode.SEE_THROUGH, 15728880, Кисть.непрозр(цвет), 0, 0);
   }

   public static void надпись(Кадр кадр, String текст, double x, double y, double z, int цвет) {
      надпись(кадр, текст, x, y, z, цвет, 0.02F);
   }
}
