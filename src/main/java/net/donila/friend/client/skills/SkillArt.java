package net.donila.friend.client.skills;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.donila.friend.client.Кисть;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.joml.Matrix3x2f;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

@Environment(EnvType.CLIENT)
final class SkillArt implements AutoCloseable {
   private final List<SkillArt.Своя> мои = new ArrayList<>();
   private final Map<String, SkillArt.Текстура> текстуры = new HashMap<>();
   private final Map<String, SkillArt.Картинка> картинки = new HashMap<>();
   private static final double КОС = Math.cos(0.17453292);
   private static final double СИН = Math.sin(0.17453292);

   SkillArt.Картинка картинка(Identifier где) {
      String ключ = где.toString();
      if (this.картинки.containsKey(ключ)) {
         return this.картинки.get(ключ);
      } else {
         SkillArt.Картинка к = null;
         Optional<Resource> r = Minecraft.getInstance().getResourceManager().getResource(где);
         if (r.isPresent()) {
            try (
               InputStream in = r.get().open();
               NativeImage im = NativeImage.read(in);
            ) {
               int w = im.getWidth();
               int h = im.getHeight();
               int[] p = new int[w * h];

               for (int y = 0; y < h; y++) {
                  for (int x = 0; x < w; x++) {
                     p[y * w + x] = im.getPixel(x, y);
                  }
               }

               к = new SkillArt.Картинка(w, h, p);
            } catch (IOException var17) {
               к = null;
            }
         }

         this.картинки.put(ключ, к);
         return к;
      }
   }

   SkillArt.Текстура текстура(String ключ, SkillArt.Картинка к, int крупно, int поле, boolean гладко) {
      SkillArt.Текстура т = this.текстуры.get(ключ);
      if (т == null && к != null) {
         т = this.новая(к, крупно, поле, гладко);
         this.текстуры.put(ключ, т);
      }

      return т;
   }

   SkillArt.Текстура новая(SkillArt.Картинка к, int крупно, int поле, boolean гладко) {
      int w = к.w() * крупно + 2 * поле;
      int h = к.h() * крупно + 2 * поле;
      SkillArt.Своя т = new SkillArt.Своя(w, h, гладко ? уровней(Math.min(w, h)) + 1 : 1, гладко);
      this.мои.add(т);
      SkillArt.Текстура тек = new SkillArt.Текстура(т, (float)поле / (к.w() * крупно));
      this.залить(тек, к, крупно, поле, гладко);
      return тек;
   }

   private static int уровней(int n) {
      int k = 0;

      while (n >> k + 1 > 0) {
         k++;
      }

      return k;
   }

   void залить(SkillArt.Текстура т, SkillArt.Картинка к, int крупно, int поле, boolean гладко) {
      this.залить(т.т(), к, крупно, поле, гладко);
   }

   private void залить(SkillArt.Своя своя, SkillArt.Картинка к, int крупно, int поле, boolean гладко) {
      int w = к.w() * крупно + 2 * поле;
      int h = к.h() * крупно + 2 * поле;
      NativeImage im = new NativeImage(w, h, true);

      try {
         for (int y = 0; y < к.h(); y++) {
            for (int x = 0; x < к.w(); x++) {
               int c = к.p()[y * к.w() + x];
               int a = c >>> 24;
               if (a != 0) {
                  int r = (c >> 16 & 0xFF) * a / 255;
                  int g = (c >> 8 & 0xFF) * a / 255;
                  int b = (c & 0xFF) * a / 255;
                  int abgr = a << 24 | b << 16 | g << 8 | r;

                  for (int j = 0; j < крупно; j++) {
                     for (int i = 0; i < крупно; i++) {
                        im.setPixelABGR(поле + x * крупно + i, поле + y * крупно + j, abgr);
                     }
                  }
               }
            }
         }

         своя.залить(im);
      } catch (Throwable var20) {
         try {
            im.close();
         } catch (Throwable var19) {
            var20.addSuppressed(var19);
         }

         throw var20;
      }

      im.close();
   }

   /** холст текущего кадра: квады ниже кладутся в него (ставят экраны навыков в начале extractRenderState) */
   static GuiGraphicsExtractor холст;
   /** смешивание как в 1.21.1: обычное (премноженная альфа), сложение и умножение */
   private static final RenderPipeline ОБЫЧНО = RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA;
   private static final RenderPipeline СЛОЖИТЬ = Кисть.смесь(RenderPipelines.GUI_TEXTURED, BlendFunction.ADDITIVE, "skills_add");
   private static final RenderPipeline УМНОЖИТЬ = Кисть.смесь(
      RenderPipelines.GUI_TEXTURED, new BlendFunction(BlendFactor.DST_COLOR, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ZERO, BlendFactor.ONE), "skills_mul"
   );

   static void квад(Matrix3x2f м, SkillArt.Текстура т, float x0, float y0, float x1, float y1, float r, float g, float b, float a, boolean сложить) {
      квад(м, т, x0, y0, x1, y1, r, g, b, a, сложить ? 1 : 0);
   }

   static void квадУмножить(Matrix3x2f м, SkillArt.Текстура т, float x0, float y0, float x1, float y1) {
      квад(м, т, x0, y0, x1, y1, 1.0F, 1.0F, 1.0F, 1.0F, 2);
   }

   private static void квад(Matrix3x2f м, SkillArt.Текстура т, float x0, float y0, float x1, float y1, float r, float g, float b, float a, int смесь) {
      if (холст == null || т == null) {
         return;
      }
      float пx = (x1 - x0) * т.поле();
      float пy = (y1 - y0) * т.поле();
      x0 -= пx;
      x1 += пx;
      y0 -= пy;
      y1 += пy;
      RenderPipeline конвейер = смесь == 1 ? СЛОЖИТЬ : (смесь == 2 ? УМНОЖИТЬ : ОБЫЧНО);
      Кисть.квады(холст, конвейер, TextureSetup.singleTexture(т.т().getTextureView(), т.т().getSampler()))
         .поза(м)
         .v(x0, y0, 0.0F, 0.0F, r, g, b, a)
         .v(x0, y1, 0.0F, 1.0F, r, g, b, a)
         .v(x1, y1, 1.0F, 1.0F, r, g, b, a)
         .v(x1, y0, 1.0F, 0.0F, r, g, b, a)
         .готово();
   }

   static SkillArt.Картинка тусклее(SkillArt.Картинка к, double k, double серость) {
      int[] p = new int[к.p().length];

      for (int i = 0; i < p.length; i++) {
         int c = к.p()[i];
         int r = c >> 16 & 0xFF;
         int g = c >> 8 & 0xFF;
         int b = c & 0xFF;
         double m = (r + g + b) / 3.0;
         p[i] = c & 0xFF000000 | (int)((r + (m - r) * серость) * k) << 16 | (int)((g + (m - g) * серость) * k) << 8 | (int)((b + (m - b) * серость) * k);
      }

      return new SkillArt.Картинка(к.w(), к.h(), p);
   }

   static SkillArt.Картинка белая(SkillArt.Картинка к) {
      int[] p = new int[к.p().length];

      for (int i = 0; i < p.length; i++) {
         p[i] = к.p()[i] & 0xFF000000 | 16777215;
      }

      return new SkillArt.Картинка(к.w(), к.h(), p);
   }

   @Override
   public void close() {
      for (SkillArt.Своя т : this.мои) {
         т.close();
      }

      this.мои.clear();
      this.текстуры.clear();
      this.картинки.clear();
   }

   static int[] подготовитьБлеск(SkillArt.Картинка т) {
      int[] out = new int[т.w() * т.h()];

      for (int i = 0; i < out.length; i++) {
         int c = т.p()[i];
         int r = (int)(Math.pow((c >> 16 & 0xFF) * 0.75, 2.0) / 255.0);
         int g = (int)(Math.pow((c >> 8 & 0xFF) * 0.75, 2.0) / 255.0);
         int b = (int)(Math.pow((c & 0xFF) * 0.75, 2.0) / 255.0);
         out[i] = 0xFF000000 | r << 16 | g << 8 | b;
      }

      return out;
   }

   static void блеск(int[] текстура, int T, boolean[] маска, float[] цвет, long now, int[] out) {
      long l = now * 4L;
      double ox = -T * (l % 110000L / 110000.0);
      double oy = T * (l % 30000L / 30000.0);
      int j = 0;

      for (int i = 0; j < 32; j++) {
         for (int k = 0; k < 32; i++) {
            if (!маска[i]) {
               out[i] = 0;
            } else {
               double px = (k + 0.5) / 2.0;
               double py = (j + 0.5) / 2.0;
               double u = КОС * px - СИН * py + ox - 0.5;
               double v = СИН * px + КОС * py + oy - 0.5;
               int u0 = (int)Math.floor(u);
               int v0 = (int)Math.floor(v);
               double fu = u - u0;
               double fv = v - v0;
               int x0 = Math.floorMod(u0, T);
               int y0 = Math.floorMod(v0, T);
               int x1 = (x0 + 1) % T;
               int y1 = (y0 + 1) % T;
               int[] к = new int[3];
               int c = 0;

               for (int сдв = 16; c < 3; сдв -= 8) {
                  double a = текстура[y0 * T + x0] >> сдв & 0xFF;
                  double b1 = текстура[y0 * T + x1] >> сдв & 0xFF;
                  double c1 = текстура[y1 * T + x0] >> сдв & 0xFF;
                  double d1 = текстура[y1 * T + x1] >> сдв & 0xFF;
                  к[c] = байт((a * (1.0 - fu) + b1 * fu) * (1.0 - fv) + (c1 * (1.0 - fu) + d1 * fu) * fv);
                  c++;
               }

               if (цвет != null) {
                  double y = (к[0] + к[1] + к[2]) / 3.0;

                  for (int cx = 0; cx < 3; cx++) {
                     к[cx] = байт(y * цвет[cx]);
                  }
               }

               out[i] = 0xFF000000 | к[0] << 16 | к[1] << 8 | к[2];
            }

            k++;
         }
      }
   }

   private static int байт(double v) {
      return (int)Math.max(0.0, Math.min(255.0, Math.rint(v)));
   }

   static SkillArt.Картинка трещины(SkillArt.Картинка значок, SkillArt.Картинка стадия) {
      int w = значок.w();
      int h = значок.h();
      int[] p = new int[w * h];

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int c = значок.p()[y * w + x];
            int a = c >>> 24;
            if (a != 0) {
               int t = стадия.p()[y * стадия.h() / h * стадия.w() + x * стадия.w() / w];
               double ta = (t >>> 24) / 255.0 * 0.9;
               int r = (int)Math.round((t >> 16 & 0xFF) * ta + (c >> 16 & 0xFF) * (1.0 - ta));
               int g = (int)Math.round((t >> 8 & 0xFF) * ta + (c >> 8 & 0xFF) * (1.0 - ta));
               int b = (int)Math.round((t & 0xFF) * ta + (c & 0xFF) * (1.0 - ta));
               p[y * w + x] = a << 24 | r << 16 | g << 8 | b;
            }
         }
      }

      return new SkillArt.Картинка(w, h, p);
   }

   static SkillArt.Картинка трещиныКруга(SkillArt.Картинка стадия, SkillArt.Картинка медальон) {
      int w = медальон.w();
      int h = медальон.h();
      int[] p = new int[w * h];

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int t = стадия.p()[y % стадия.h() * стадия.w() + x % стадия.w()];
            int a = (t >>> 24) * (медальон.p()[y * w + x] >>> 24) / 255;
            if (a != 0) {
               int r = Math.min(255, 2 * (t >> 16 & 0xFF));
               int g = Math.min(255, 2 * (t >> 8 & 0xFF));
               int b = Math.min(255, 2 * (t & 0xFF));
               p[y * w + x] = a << 24 | r << 16 | g << 8 | b;
            }
         }
      }

      return new SkillArt.Картинка(w, h, p);
   }

   static SkillArt.Картинка круг(int n) {
      int[] p = new int[n * n];
      double r = n / 2.0;

      for (int y = 0; y < n; y++) {
         for (int x = 0; x < n; x++) {
            double d = Math.hypot(x + 0.5 - r, y + 0.5 - r);
            double a = Math.max(0.0, Math.min(1.0, r - d + 0.5));
            p[y * n + x] = (int)Math.round(a * 255.0) << 24 | 16777215;
         }
      }

      return new SkillArt.Картинка(n, n, p);
   }

   static boolean[] маска32(SkillArt.Картинка к) {
      boolean[] м = new boolean[1024];

      for (int j = 0; j < 32; j++) {
         for (int k = 0; k < 32; k++) {
            м[j * 32 + k] = к.p()[j * к.h() / 32 * к.w() + k * к.w() / 32] >>> 24 > 127;
         }
      }

      return м;
   }

   @Environment(EnvType.CLIENT)
   record Картинка(int w, int h, int[] p) {
   }

   @Environment(EnvType.CLIENT)
   record Текстура(SkillArt.Своя т, float поле) {
   }

   /** своя текстура на GPU 26.3 (вместо TextureUtil.generateTextureId), с мипмапами для «гладких» */
   @Environment(EnvType.CLIENT)
   static final class Своя extends AbstractTexture {
      private final int уровней;

      Своя(int w, int h, int уровней, boolean гладко) {
         GpuDevice device = RenderSystem.getDevice();
         this.уровней = уровней;
         this.texture = device.createTexture("mcfriend skills", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, w, h, 1, уровней);
         this.textureView = device.createTextureView(this.texture);
         this.sampler = гладко
            ? RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, true)
            : RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
      }

      /** залить уровень 0 и посчитать остальные уменьшением вдвое */
      void залить(NativeImage im) {
         var enc = RenderSystem.getDevice().createCommandEncoder();
         enc.writeToTexture(this.texture, im, 0, 0, 0, 0);
         NativeImage было = im;
         for (int ур = 1; ур < this.уровней; ур++) {
            int w = Math.max(1, было.getWidth() / 2);
            int h = Math.max(1, было.getHeight() / 2);
            NativeImage м = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) {
               for (int x = 0; x < w; x++) {
                  м.setPixel(x, y, среднее(было, x * 2, y * 2));
               }
            }
            enc.writeToTexture(this.texture, м, ур, 0, 0, 0);
            if (было != im) {
               было.close();
            }
            было = м;
         }
         if (было != im) {
            было.close();
         }
      }

      private static int среднее(NativeImage im, int x, int y) {
         int x1 = Math.min(x + 1, im.getWidth() - 1);
         int y1 = Math.min(y + 1, im.getHeight() - 1);
         int[] c = {im.getPixel(x, y), im.getPixel(x1, y), im.getPixel(x, y1), im.getPixel(x1, y1)};
         int out = 0;
         for (int сдв = 0; сдв < 32; сдв += 8) {
            int s = 0;
            for (int v : c) {
               s += v >>> сдв & 0xFF;
            }
            out |= (s + 2) / 4 << сдв;
         }
         return out;
      }
   }
}
