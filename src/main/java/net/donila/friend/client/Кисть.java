package net.donila.friend.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.WeakHashMap;
import java.util.Map;
import java.util.Optional;
import net.donila.friend.McFriend;
import net.donila.friend.client.mixin.ХолстДоступ;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiMetadataSection;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.data.AtlasIds;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * Рисование в интерфейсе 26.3 там, где в 1.21.1 был прямой GL: оттенок вместо RenderSystem.setShaderColor,
 * спрайты и картинки с этим оттенком, произвольные четырёхугольники (вместо Tesselator + BufferUploader)
 * и ножницы, которые эти четырёхугольники тоже уважают.
 *
 * В 26.3 экран не рисует, а складывает «состояние» (GuiRenderState); всё здесь кладёт туда же,
 * так что порядок с остальным интерфейсом сохраняется.
 *
 */
@Environment(EnvType.CLIENT)
public final class Кисть {
   private static float r = 1.0F;
   private static float gr = 1.0F;
   private static float b = 1.0F;
   private static float a = 1.0F;
   /** ножницы, поставленные через {@link #ножницы}, — по холсту, чтобы не путать кадры */
   private static final Map<GuiGraphicsExtractor, Deque<ScreenRectangle>> НОЖНИЦЫ = new WeakHashMap<>();

   private Кисть() {
   }

   /** бывший RenderSystem.setShaderColor / GuiGraphics.setColor: действует на спрайты, картинки, заливки и квадраты отсюда */
   public static void цвет(float r, float g, float b, float a) {
      Кисть.r = r;
      Кисть.gr = g;
      Кисть.b = b;
      Кисть.a = a;
   }

   public static void сброс() {
      цвет(1.0F, 1.0F, 1.0F, 1.0F);
   }

   /** текущий оттенок, умноженный на цвет argb */
   public static int оттенок(int argb) {
      if (r == 1.0F && gr == 1.0F && b == 1.0F && a == 1.0F) {
         return argb;
      }
      return ARGB.color(
         Math.round(ARGB.alpha(argb) * a), Math.round(ARGB.red(argb) * r), Math.round(ARGB.green(argb) * gr), Math.round(ARGB.blue(argb) * b)
      );
   }

   public static int оттенок() {
      return оттенок(-1);
   }

   public static void спрайт(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h) {
      g.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, w, h, оттенок());
   }

   public static void спрайт(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h, int argb) {
      g.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, w, h, оттенок(argb));
   }

   /** бывший blitSprite(id, ширинаСпрайта, высотаСпрайта, u, v, x, y, w, h) — кусок спрайта */
   public static void спрайт(GuiGraphicsExtractor g, Identifier id, int sw, int sh, int u, int v, int x, int y, int w, int h) {
      g.blitSprite(RenderPipelines.GUI_TEXTURED, id, sw, sh, u, v, x, y, w, h, оттенок());
   }

   /** бывший blit(текстура, x, y, u, v, w, h, ширинаТекстуры, высотаТекстуры) */
   public static void картинка(GuiGraphicsExtractor g, Identifier tex, int x, int y, float u, float v, int w, int h, int tw, int th) {
      g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, w, h, tw, th, оттенок());
   }

   /** бывший blit(текстура, x, y, w, h, u, v, srcW, srcH, ширинаТекстуры, высотаТекстуры) */
   public static void картинка(GuiGraphicsExtractor g, Identifier tex, int x, int y, int w, int h, float u, float v, int sw, int sh, int tw, int th) {
      g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, w, h, sw, sh, tw, th, оттенок());
   }

   public static void заливка(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int argb) {
      g.fill(x0, y0, x1, y1, оттенок(argb));
   }

   /** фон меню «в мире» с прозрачностью (в 1.21.1 — setColor + renderMenuBackground); без размытия */
   public static void фонМеню(GuiGraphicsExtractor g, int w, int h, float прозрачность) {
      g.blit(RenderPipelines.GUI_TEXTURED, ФОН_МЕНЮ, 0, 0, 0.0F, 0.0F, w, h, 32, 32, ARGB.white(прозрачность));
   }

   /** 26.3: цвет текста — ARGB, без старшего байта текст невидим. В 1.21.1 игра сама делала такой цвет
    *  непрозрачным (альфа < 4 → 255); повторяем это для всего текста мода. */
   /** 26.3 (SDL): кнопки мыши с 1 — левая 1, средняя 2, правая 3. Код мода писан под GLFW: левая 0, правая 1,
    *  средняя 2. Переводим в старую нумерацию. */
   public static int кнопка(int sdl) {
      return switch (sdl) {
         case 1 -> 0;
         case 3 -> 1;
         case 2 -> 2;
         default -> sdl - 1;
      };
   }

   public static int непрозр(int цвет) {
      return (цвет & 0xFC000000) == 0 ? цвет | 0xFF000000 : цвет;
   }

   private static final java.util.concurrent.atomic.AtomicInteger КУКЛЫ = new java.util.concurrent.atomic.AtomicInteger(-1_000_000);
   private static final Identifier ФОН_МЕНЮ = Identifier.withDefaultNamespace("textures/gui/inworld_menu_background.png");

   /**
    * существо в окошке интерфейса (вместо InventoryScreen.renderEntityInInventory): 26.3 рисует его в свою
    * текстуру размером с рамку x0..y1 и вклеивает. Ноги — в середине рамки плюс сдвигY (в блоках, вниз),
    * масштаб — пикселей интерфейса на блок.
    */
   @SuppressWarnings({"unchecked", "rawtypes"})
   public static void существо(
      GuiGraphicsExtractor g, LivingEntity кто, float доля, int x0, int y0, int x1, int y1, float масштаб, float сдвигY, Quaternionf поворот, @Nullable Quaternionf камера
   ) {
      // 26.3: картинка в картинке с рамкой 0×0 (панель только выезжает) роняет игру — не рисуем.
      if (x1 - x0 < 1 || y1 - y0 < 1 || !(масштаб > 0.0F)) {
         return;
      }
      // 26.3: рендер предметов в руках берёт getId(), а у куклы (создана, но не в мире) ID нет — падение
      // при открытии окна навыков. Даём кукле свой отрицательный номер.
      try {
         кто.getId();
      } catch (IllegalStateException нетНомера) {
         кто.setId(КУКЛЫ.decrementAndGet());
      }
      EntityRenderer рендер = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(кто);
      EntityRenderState с = (EntityRenderState)рендер.createRenderState(кто, доля);
      с.shadowPieces.clear();
      с.outlineColor = 0;
      g.entity(с, масштаб, new Vector3f(0.0F, сдвигY, 0.0F), поворот, камера, x0, y0, x1, y1);
   }

   /** спрайт из атласа интерфейса (в 1.21.1 — Minecraft.getGuiSprites().getSprite) */
   public static TextureAtlasSprite спрайтИнтерфейса(Identifier id) {
      return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(id);
   }

   /** как спрайт растягивается (в 1.21.1 — GuiSpriteManager.getSpriteScaling) */
   public static GuiSpriteScaling растяжка(TextureAtlasSprite sp) {
      return sp.contents().getAdditionalMetadata(GuiMetadataSection.TYPE).orElse(GuiMetadataSection.DEFAULT).scaling();
   }

   /** четырёхугольники с текстурой атласа, где лежит спрайт */
   public static Квады квады(GuiGraphicsExtractor g, TextureAtlasSprite sp) {
      return квады(g, sp.atlasLocation());
   }

   // ---------- ножницы ----------

   public static void ножницы(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
      g.enableScissor(x0, y0, x1, y1);
      ScreenRectangle р = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0).transformAxisAligned(g.pose());
      Deque<ScreenRectangle> стек = НОЖНИЦЫ.computeIfAbsent(g, k -> new ArrayDeque<>());
      ScreenRectangle был = стек.peekLast();
      if (был != null) {
         р = р.intersection(был);
         if (р == null) {
            р = ScreenRectangle.empty();
         }
      }
      стек.addLast(р);
   }

   public static void безНожниц(GuiGraphicsExtractor g) {
      g.disableScissor();
      Deque<ScreenRectangle> стек = НОЖНИЦЫ.get(g);
      if (стек != null) {
         стек.pollLast();
         if (стек.isEmpty()) {
            НОЖНИЦЫ.remove(g);
         }
      }
   }

   private static @Nullable ScreenRectangle ножницы(GuiGraphicsExtractor g) {
      Deque<ScreenRectangle> стек = НОЖНИЦЫ.get(g);
      return стек == null ? null : стек.peekLast();
   }

   // ---------- четырёхугольники ----------

   /** набор вершин: x, y, u, v и цвет; по 4 на четырёхугольник (для треугольника повторить вершину) */
   public static final class Квады {
      private final GuiGraphicsExtractor g;
      private final RenderPipeline конвейер;
      private final TextureSetup текстура;
      private float[] xyuv = new float[64];
      private int[] цвета = new int[16];
      private int n;
      private @Nullable Matrix3x2fc своя;

      private Квады(GuiGraphicsExtractor g, RenderPipeline конвейер, TextureSetup текстура) {
         this.g = g;
         this.конвейер = конвейер;
         this.текстура = текстура;
      }

      /** своя поза вместо текущей g.pose() */
      public Квады поза(Matrix3x2fc поза) {
         this.своя = поза;
         return this;
      }

      public Квады v(float x, float y, int argb) {
         return this.v(x, y, 0.0F, 0.0F, argb);
      }

      public Квады v(float x, float y, float u, float v, int argb) {
         if (this.n == this.цвета.length) {
            this.цвета = java.util.Arrays.copyOf(this.цвета, this.n * 2);
            this.xyuv = java.util.Arrays.copyOf(this.xyuv, this.n * 8);
         }
         this.xyuv[this.n * 4] = x;
         this.xyuv[this.n * 4 + 1] = y;
         this.xyuv[this.n * 4 + 2] = u;
         this.xyuv[this.n * 4 + 3] = v;
         this.цвета[this.n] = оттенок(argb);
         this.n++;
         return this;
      }

      public Квады v(float x, float y, float u, float v, float r, float g, float b, float a) {
         return this.v(x, y, u, v, ARGB.colorFromFloat(a, r, g, b));
      }

      /** положить в кадр; лишние вершины (не кратные 4) отбрасываются */
      public void готово() {
         int всего = this.n - this.n % 4;
         if (всего == 0) {
            return;
         }
         Matrix3x2f поза = new Matrix3x2f(this.своя != null ? this.своя : this.g.pose());
         float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
         org.joml.Vector2f т = new org.joml.Vector2f();
         for (int i = 0; i < всего; i++) {
            поза.transformPosition(this.xyuv[i * 4], this.xyuv[i * 4 + 1], т);
            minX = Math.min(minX, т.x);
            minY = Math.min(minY, т.y);
            maxX = Math.max(maxX, т.x);
            maxY = Math.max(maxY, т.y);
         }
         ScreenRectangle рамка = new ScreenRectangle(
            (int)Math.floor(minX), (int)Math.floor(minY), (int)Math.ceil(maxX) - (int)Math.floor(minX), (int)Math.ceil(maxY) - (int)Math.floor(minY)
         );
         ScreenRectangle н = ножницы(this.g);
         ((ХолстДоступ)this.g).mcfriend$состояние().addGuiElement(
            new Состояние(this.конвейер, this.текстура, поза, java.util.Arrays.copyOf(this.xyuv, всего * 4), java.util.Arrays.copyOf(this.цвета, всего),
               this.текстура != TextureSetup.noTexture(), н, н != null ? н.intersection(рамка) : рамка)
         );
      }
   }

   /** цветные четырёхугольники без текстуры (конвейер GUI) */
   public static Квады квады(GuiGraphicsExtractor g) {
      return new Квады(g, RenderPipelines.GUI, TextureSetup.noTexture());
   }

   /** четырёхугольники с текстурой (конвейер GUI_TEXTURED) */
   public static Квады квады(GuiGraphicsExtractor g, Identifier текстура) {
      AbstractTexture т = Minecraft.getInstance().getTextureManager().getTexture(текстура);
      return new Квады(g, RenderPipelines.GUI_TEXTURED, TextureSetup.singleTexture(т.getTextureView(), т.getSampler()));
   }

   public static Квады квады(GuiGraphicsExtractor g, RenderPipeline конвейер, TextureSetup текстура) {
      return new Квады(g, конвейер, текстура);
   }

   /** копия конвейера с другим смешиванием (в 26.3 смешивание — часть конвейера, а не RenderSystem) */
   public static RenderPipeline смесь(RenderPipeline база, BlendFunction смешать, String имя) {
      return копия(база, имя, смешать, false);
   }

   /** копия конвейера: своё смешивание и, если надо, без проверки глубины (видно сквозь блоки) */
   public static RenderPipeline копия(RenderPipeline база, String имя, BlendFunction смешать, boolean безГлубины) {
      RenderPipeline.Builder b = RenderPipeline.builder().withLocation(McFriend.id("pipeline/" + имя));
      b.withVertexShader(база.getShaders().get(ShaderType.VERTEX));
      b.withFragmentShader(база.getShaders().get(ShaderType.FRAGMENT));
      for (String ф : база.getShaderDefines().flags()) {
         b.withShaderDefine(ф);
      }
      for (BindGroupLayout с : база.getBindGroupLayouts()) {
         b.withBindGroupLayout(с);
      }
      for (int i = 0; i < база.getVertexFormatBindings().size(); i++) {
         if (база.getVertexFormatBinding(i) != null) {
            b.withVertexBinding(i, база.getVertexFormatBinding(i));
         }
      }
      return b.withPrimitiveTopology(база.getPrimitiveTopology())
         .withColorTargetState(new ColorTargetState(смешать))
         .withDepthStencilState(безГлубины ? Optional.empty() : Optional.ofNullable(база.getDepthStencilState()))
         .withCull(база.isCull())
         .withPolygonMode(база.getPolygonMode())
         .withPushConstantSize(база.pushConstantSize())
         .build();
   }

   private record Состояние(
      RenderPipeline pipeline,
      TextureSetup textureSetup,
      Matrix3x2fc поза,
      float[] xyuv,
      int[] цвета,
      boolean сТекстурой,
      @Nullable ScreenRectangle scissorArea,
      @Nullable ScreenRectangle bounds
   ) implements GuiElementRenderState {
      @Override
      public void buildVertices(VertexConsumer vc) {
         for (int i = 0; i < this.цвета.length; i++) {
            VertexConsumer в = vc.addVertexWith2DPose(this.поза, this.xyuv[i * 4], this.xyuv[i * 4 + 1]);
            if (this.сТекстурой) {
               в.setUv(this.xyuv[i * 4 + 2], this.xyuv[i * 4 + 3]);
            }
            в.setColor(this.цвета[i]);
         }
      }
   }
}
