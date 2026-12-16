package net.donila.friend.client.okno;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.client.МирКисть;
import net.donila.friend.client.mixin.ХолстДоступ;
import net.donila.friend.okno.ОкноБориСостояние;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;

/**
 * Камера окна Бори: маленький мир вокруг Бори, вид из-за плеча, тянется мышью.
 *
 * 1.21.1: свой шейдер okno_mir, сетки секций в VertexBuffer, два TextureTarget (картинка и маска выреза),
 * дождь/снег и частицы прямо в GL. 26.3 так рисовать не даёт: теперь это картинка-в-картинке (ОкноМираРендер),
 * а мир, блок-сущности и существа сдаются заявками в её SubmitNodeStorage, как в настоящем мире.
 * Сохранено: облёт камеры, затухание рывков, фон по небу/биому/погоде/пещере, вода (цвет и дальность),
 * свет не темнее заданного, вырез мира между камерой и Борей (теперь просто не рисуем грани в цилиндре), туман.
 * Пока не перенесено: заливка среза землёй, дождь/снег, частицы, сортировка прозрачного внутри секции.
 *
 */
@Environment(EnvType.CLIENT)
public final class КамераБори {
   static final float ВПОЛОБОРОТА = 40.0F;
   static final float НАКЛОН = 15.0F;
   static final float НАКЛОН_МИН = -10.0F;
   static final float НАКЛОН_МАКС = 80.0F;
   static final float ДАЛЬ = 4.2F;
   static final float ОБЗОР = 50.0F;
   static final float ТУМАН_ОТ = 22.0F;
   static final float ТУМАН_ДО = 30.0F;
   static final float ВЫРЕЗ = 1.25F;
   static final float ВЫРЕЗ_НЕ_ДОХОДЯ = 0.45F;
   static final float ВЫРЕЗ_ВЫШЕ_НОГ = 1.05F;
   static final int СВЕТ_БОРИ = 11;
   static final int СВЕТ_ВЕЩЕЙ = 9;
   static final int СВЕТ_СУЩЕСТВ = 9;
   static final long СТРОИТЬ_НС = 5000000L;
   static final float МЫШЬ_ВБОК = 240.0F;
   static final float МЫШЬ_ВВЕРХ = 120.0F;
   static final float ВОДА_ОТ = -8.0F;
   static final float ВОДА_ДО = 96.0F;
   private static final float ГРАД = (float) (Math.PI / 180.0);
   private static final Long2ObjectOpenHashMap<КамераБори.Сетка> СЕТКИ = new Long2ObjectOpenHashMap<>();
   private static float база = Float.NaN;
   private static float тянутоВбок;
   private static float тянутоВверх;
   private static boolean тянут;
   private static long было;
   private static float небо = Float.NaN;
   private static float водаТиков;
   private static float водаОт;
   private static float водаДо;

   private КамераБори() {
   }

   static boolean можно() {
      return true;
   }

   static void взять() {
      тянут = true;
   }

   static void тянуть(double поШирине, double поВысоте) {
      тянутоВбок += (float)(поШирине * 240.0);
      тянутоВверх = Mth.clamp(тянутоВверх + (float)(поВысоте * 120.0), -25.0F, 65.0F);
   }

   static void отпустить() {
      тянут = false;
   }

   static void закрыть() {
      СЕТКИ.clear();
      МирКопия.ОН.убранные.clear();
      база = Float.NaN;
      небо = Float.NaN;
      водаТиков = 0.0F;
      водаДо = 0.0F;
      водаОт = 0.0F;
      тянутоВбок = 0.0F;
      тянутоВверх = 0.0F;
      тянут = false;
      было = 0L;
   }

   /** x1..y2 — в пикселях окна, как в 1.21.1; картинка-в-картинке живёт в координатах GUI */
   static void рисовать(GuiGraphicsExtractor g, LivingEntity кого, int x1, int y1, int x2, int y2, float доля) {
      double gs = Minecraft.getInstance().getWindow().getGuiScale();
      int gx1 = (int)Math.round(x1 / gs);
      int gy1 = (int)Math.round(y1 / gs);
      int gx2 = (int)Math.round(x2 / gs);
      int gy2 = (int)Math.round(y2 / gs);
      if (gx2 > gx1 && gy2 > gy1) {
         ((ХолстДоступ)g).mcfriend$состояние().addPicturesInPictureState(new ОкноМираСостояние(кого, доля, gx1, gy1, gx2, gy2, null));
      }
   }

   /** всё, что нужно рендеру картинки на этот кадр */
   record Кадр(Vec3 камера, Vec3 середина, Vec3 он, float поворот, float наклон, float[] фон, float туманОт, float туманДо, Matrix4f вид) {
   }

   static Кадр кадр(LivingEntity кого, float доля) {
      long сейчас = Util.getMillis();
      float dt = было == 0L ? 0.0F : Math.min(0.1F, (float)(сейчас - было) / 1000.0F);
      было = сейчас;
      Vec3 он = кого.getPosition(доля);
      float цель = Mth.rotLerp(доля, кого.yBodyRotO, кого.yBodyRot) + 180.0F - 40.0F;
      база = Float.isNaN(база) ? цель : база + Mth.wrapDegrees(цель - база) * (1.0F - (float)Math.exp(-dt / 0.5F));
      if (!тянут) {
         float тает = (float)Math.exp(-dt / 0.25F);
         тянутоВбок *= тает;
         тянутоВверх *= тает;
      }

      float поворот = база + тянутоВбок;
      float наклон = Mth.clamp(15.0F + тянутоВверх, -10.0F, 80.0F);
      Vec3 середина = он.add(0.0, кого.getBbHeight() * 0.55F, 0.0);
      Vec3 камера = середина.subtract(Vec3.directionFromRotation(наклон, поворот).scale(4.2F));
      строить(камера);
      ОкноБориСостояние с = ОкноБориScreen.состояние;
      float солнце = с == null ? 0.0F : с.солнце();
      float дождь = с == null ? 0.0F : с.дождь();
      float гроза = с == null ? 0.0F : с.гроза();
      МирКопия мир = МирКопия.ОН;
      int надГоловой = мир.getBrightness(LightLayer.SKY, BlockPos.containing(он.x, он.y + кого.getEyeHeight(), он.z));
      небо = Float.isNaN(небо) ? надГоловой : небо + (надГоловой - небо) * (1.0F - (float)Math.exp(-dt / 0.6F));
      float[] вода = вода(мир, камера, dt);
      float[] фон = вода != null ? вода : фон(мир, он, солнце, дождь, гроза, небо / 15.0F);
      // 1.21.1 туманил от Бори по горизонтали 22..30; здесь туман от камеры, сдвинутый на её даль (как у частиц)
      float туманОт = водаДо > водаОт ? водаОт : 22.0F + 4.2F;
      float туманДо = водаДо > водаОт ? Math.min(водаДо, 30.0F + 4.2F) : 30.0F + 4.2F;
      Matrix4f вид = new Matrix4f().rotateX(наклон * ГРАД).rotateY((поворот + 180.0F) * ГРАД);
      return new Кадр(камера, середина, он, поворот, наклон, фон, туманОт, туманДо, вид);
   }

   private static float[] фон(МирКопия мир, Vec3 он, float солнце, float дождь, float гроза, float открыто) {
      Biome место = мир.место(Mth.floor(он.x), Mth.floor(он.y), Mth.floor(он.z));
      int цвет = цветМеста(место, EnvironmentAttributes.SKY_COLOR, 7907327);
      float яр = 0.18F + 0.82F * Mth.clamp(Mth.cos(солнце * (float) (Math.PI * 2)) * 2.0F + 0.5F, 0.0F, 1.0F);
      float r = (цвет >> 16 & 0xFF) / 255.0F * яр;
      float g = (цвет >> 8 & 0xFF) / 255.0F * яр;
      float b = (цвет & 0xFF) / 255.0F * яр;
      if (дождь > 0.0F) {
         float серый = (r * 0.3F + g * 0.59F + b * 0.11F) * 0.6F;
         float k = 1.0F - дождь * 0.75F;
         r = r * k + серый * (1.0F - k);
         g = g * k + серый * (1.0F - k);
         b = b * k + серый * (1.0F - k);
      }

      if (гроза > 0.0F) {
         float серый = (r * 0.3F + g * 0.59F + b * 0.11F) * 0.2F;
         float k = 1.0F - гроза * 0.75F;
         r = r * k + серый * (1.0F - k);
         g = g * k + серый * (1.0F - k);
         b = b * k + серый * (1.0F - k);
      }

      float пещера = 0.035F;
      return new float[]{Mth.lerp(открыто, пещера, r), Mth.lerp(открыто, пещера, g), Mth.lerp(открыто, пещера * 1.25F, b)};
   }

   private static float[] вода(МирКопия мир, Vec3 камера, float dt) {
      BlockPos где = BlockPos.containing(камера);
      FluidState в = мир.getFluidState(где);
      boolean вВоде = в.is(FluidTags.WATER) && камера.y < где.getY() + в.getHeight(мир, где);
      float тиков = dt * 20.0F;
      водаТиков = вВоде ? Math.min(600.0F, водаТиков + тиков) : Math.max(0.0F, водаТиков - 10.0F * тиков);
      if (!вВоде) {
         водаДо = 0.0F;
         водаОт = 0.0F;
         return null;
      } else {
         float зрение = водаТиков >= 600.0F
            ? 1.0F
            : Mth.clamp(водаТиков / 100.0F, 0.0F, 1.0F) * 0.6F
               + (водаТиков < 100.0F ? 0.0F : Mth.clamp((водаТиков - 100.0F) / 500.0F, 0.0F, 1.0F)) * 0.39999998F;
         водаОт = -8.0F;
         водаДо = 96.0F * Math.max(0.25F, зрение);
         Biome место = мир.место(где.getX(), где.getY(), где.getZ());
         int цвет = цветМеста(место, EnvironmentAttributes.WATER_FOG_COLOR, 329011);
         float r = (цвет >> 16 & 0xFF) / 255.0F;
         float g = (цвет >> 8 & 0xFF) / 255.0F;
         float b = (цвет & 0xFF) / 255.0F;
         if (r > 0.0F && g > 0.0F && b > 0.0F) {
            float w = Math.min(1.0F / r, Math.min(1.0F / g, 1.0F / b));
            r = r * (1.0F - зрение) + r * w * зрение;
            g = g * (1.0F - зрение) + g * w * зрение;
            b = b * (1.0F - зрение) + b * w * зрение;
         }

         return new float[]{r, g, b};
      }
   }

   private static void строить(Vec3 камера) {
      МирКопия мир = МирКопия.ОН;
      for (long где : мир.убранные.toLongArray()) {
         СЕТКИ.remove(где);
      }

      мир.убранные.clear();
      long начало = System.nanoTime();

      while (!мир.грязные.isEmpty() && System.nanoTime() - начало < 5000000L) {
         long гдеx = ближний(мир.грязные, камера);
         мир.грязные.remove(гдеx);
         СЕТКИ.remove(гдеx);
         КамераБори.Сетка новая = построить(мир, гдеx);
         if (новая != null) {
            СЕТКИ.put(гдеx, новая);
         }
      }
   }

   private static long ближний(LongOpenHashSet какие, Vec3 камера) {
      long лучший = 0L;
      double ближе = Double.MAX_VALUE;
      LongIterator it = какие.iterator();

      while (it.hasNext()) {
         long где = it.nextLong();
         double dx = SectionPos.sectionToBlockCoord(SectionPos.x(где)) + 8 - камера.x;
         double dy = SectionPos.sectionToBlockCoord(SectionPos.y(где)) + 8 - камера.y;
         double dz = SectionPos.sectionToBlockCoord(SectionPos.z(где)) + 8 - камера.z;
         double d = dx * dx + dy * dy + dz * dz;
         if (d < ближе) {
            ближе = d;
            лучший = где;
         }
      }

      return лучший;
   }

   /** 26.3: блоки секции — в записи по слоям (координаты внутри секции), как SectionCompiler, только в память */
   private static КамераБори.Сетка построить(МирКопия мир, long где) {
      LevelChunkSection секция = мир.секция(где);
      if (секция == null || секция.hasOnlyAir()) {
         return null;
      }
      Minecraft игра = Minecraft.getInstance();
      ModelBlockRenderer блоки = new ModelBlockRenderer(игра.options.ambientOcclusion().get(), true, игра.getBlockColors());
      FluidRenderer жидкости = new FluidRenderer(игра.getModelManager().getFluidStateModelSet());
      Map<ChunkSectionLayer, МирКисть.Запись> слои = new EnumMap<>(ChunkSectionLayer.class);
      int ox = SectionPos.sectionToBlockCoord(SectionPos.x(где));
      int oy = SectionPos.sectionToBlockCoord(SectionPos.y(где));
      int oz = SectionPos.sectionToBlockCoord(SectionPos.z(где));
      MutableBlockPos p = new MutableBlockPos();
      List<BlockEntity> вещи = new ArrayList<>();
      PoseStack сдвиг = new PoseStack();
      BlockModelLighter.enableCaching();

      try {
         for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
               for (int x = 0; x < 16; x++) {
                  BlockState блок = секция.getBlockState(x, y, z);
                  if (блок.isAir()) {
                     continue;
                  }
                  p.set(ox + x, oy + y, oz + z);
                  FluidState вода = блок.getFluidState();
                  if (!вода.isEmpty()) {
                     жидкости.tesselate(мир, p, слой -> запись(слои, слой), блок, вода);
                  }

                  RenderShape форма = блок.getRenderShape();
                  if (форма == RenderShape.MODEL) {
                     boolean сплошной = ModelBlockRenderer.forceOpaque(игра.options.cutoutLeaves().get(), блок);
                     блоки.tesselateBlock((qx, qy, qz, квад, как) -> {
                        сдвиг.setIdentity();
                        сдвиг.translate(qx, qy, qz);
                        запись(слои, сплошной ? ChunkSectionLayer.SOLID : квад.materialInfo().layer()).putBakedQuad(сдвиг.last(), квад, как);
                     }, x, y, z, мир, p, блок, игра.getModelManager().getBlockStateModelSet().get(блок), блок.getSeed(p));
                  } else if (блок.hasBlockEntity() && блок.getBlock() instanceof EntityBlock сущ) {
                     BlockEntity вещь = сущ.newBlockEntity(p.immutable(), блок);
                     if (вещь != null) {
                        вещь.setLevel(игра.level);
                        вещи.add(вещь);
                     }
                  }
               }
            }
         }
      } catch (RuntimeException ошибка) {
         // кусок пришёл кривой — пропускаем его целиком, окно не должно ронять игру
         return null;
      } finally {
         BlockModelLighter.clearCache();
      }

      return new КамераБори.Сетка(слои, вещи);
   }

   private static МирКисть.Запись запись(Map<ChunkSectionLayer, МирКисть.Запись> слои, ChunkSectionLayer слой) {
      return слои.computeIfAbsent(слой, с -> new МирКисть.Запись(тип(с)));
   }

   /** слои блоков рисуем типами «двигающегося блока»: тот же блочный шейдер, но без сетки чанков */
   private static RenderType тип(ChunkSectionLayer слой) {
      return switch (слой) {
         case SOLID -> RenderTypes.solidMovingBlock();
         case CUTOUT -> RenderTypes.cutoutMovingBlock();
         default -> RenderTypes.translucentMovingBlock();
      };
   }

   /** сдать мир, вещи, существ и Борю в хранилище заявок картинки; поза пустая, вид — в modelViewStack */
   static void сдать(Кадр к, LivingEntity кого, float доля, SubmitNodeCollector сдать) {
      Minecraft игра = Minecraft.getInstance();
      МирКопия мир = МирКопия.ОН;
      Vec3 камера = к.камера();
      Vec3 вырезК = к.середина().subtract(камера);
      float ноги = (float)(к.он().y - камера.y);
      PoseStack поза = new PoseStack();

      for (Entry<КамераБори.Сетка> е : СЕТКИ.long2ObjectEntrySet()) {
         long где = е.getLongKey();
         float dx = (float)(SectionPos.sectionToBlockCoord(SectionPos.x(где)) - камера.x);
         float dy = (float)(SectionPos.sectionToBlockCoord(SectionPos.y(где)) - камера.y);
         float dz = (float)(SectionPos.sectionToBlockCoord(SectionPos.z(где)) - камера.z);
         for (МирКисть.Запись з : е.getValue().слои().values()) {
            поза.pushPose();
            поза.translate(dx, dy, dz);
            сдать.submitCustomGeometry(поза, з.тип(), (p, vc) -> повторить(з, dx, dy, dz, vc, вырезК, ноги));
            поза.popPose();
         }
      }

      CameraRenderState камераС = new CameraRenderState();
      камераС.pos = камера;
      камераС.initialized = true;
      камераС.orientation = new Quaternionf().rotationYXZ((float) Math.PI - к.поворот() * ГРАД, -к.наклон() * ГРАД, 0.0F);
      BlockEntityRenderDispatcher рисуетВещи = игра.getBlockEntityRenderDispatcher();
      рисуетВещи.prepare(камера);

      for (КамераБори.Сетка с : СЕТКИ.values()) {
         for (BlockEntity вещь : с.вещи()) {
            BlockPos p = вещь.getBlockPos();
            BlockEntityRenderer<BlockEntity, BlockEntityRenderState> р = рисуетВещи.getRenderer(вещь);
            if (р == null || вырезано(Vec3.atCenterOf(p).subtract(камера), вырезК, ноги)) {
               continue;
            }
            try {
               BlockEntityRenderState сост = рисуетВещи.tryExtractRenderState(вещь, доля, null, р.shouldRenderOffScreen());
               if (сост != null) {
                  сост.lightCoords = свет(мир, p, 9);
                  поза.pushPose();
                  поза.translate(p.getX() - камера.x, p.getY() - камера.y, p.getZ() - камера.z);
                  рисуетВещи.submit(сост, поза, сдать, камераС);
                  поза.popPose();
               }
            } catch (RuntimeException var8) {
            }
         }
      }

      EntityRenderDispatcher рисуетСуществ = игра.getEntityRenderDispatcher();
      for (Entity кто : СуществаВОкне.кого()) {
         Vec3 где = кто.getPosition(доля);
         Vec3 серединаКто = где.add(0.0, кто.getBbHeight() * 0.5, 0.0).subtract(камера);
         BlockPos ногиКто = BlockPos.containing(где.x, где.y + 0.1, где.z);
         if (!вырезано(серединаКто, вырезК, ноги) && (!мир.есть(ногиКто) || !мир.getBlockState(ногиКто).isSolidRender())) {
            существо(рисуетСуществ, кто, где, доля, свет(мир, BlockPos.containing(где.x, где.y + кто.getEyeHeight(), где.z), 9), камера, камераС, поза, сдать);
         }
      }

      Vec3 он = к.он();
      существо(рисуетСуществ, кого, он, доля, свет(мир, BlockPos.containing(он.x, он.y + кого.getEyeHeight(), он.z), 11), камера, камераС, поза, сдать);
   }

   private static void существо(
      EntityRenderDispatcher рисует, Entity кто, Vec3 где, float доля, int свет, Vec3 камера, CameraRenderState камераС, PoseStack поза, SubmitNodeCollector сдать
   ) {
      try {
         EntityRenderState с = рисует.extractEntity(кто, доля);
         с.lightCoords = свет;
         с.shadowPieces.clear();
         с.shadowRadius = 0.0F;
         рисует.submit(с, камераС, где.x - камера.x, где.y - камера.y, где.z - камера.z, поза, сдать);
      } catch (RuntimeException var9) {
      }
   }

   /** повтор записи секции со сдвигом; грани внутри выреза между камерой и Борей пропускаются */
   private static void повторить(МирКисть.Запись з, float dx, float dy, float dz, VertexConsumer vc, Vec3 к, float ноги) {
      List<float[]> вершины = з.вершины();
      Vector3f центр = new Vector3f();
      for (int i = 0; i + 3 < вершины.size(); i += 4) {
         центр.set(0.0F);
         for (int j = 0; j < 4; j++) {
            float[] в = вершины.get(i + j);
            центр.add(в[0], в[1], в[2]);
         }
         центр.mul(0.25F).add(dx, dy, dz);
         if (вырезано(new Vec3(центр.x, центр.y, центр.z), к, ноги)) {
            continue;
         }
         for (int j = 0; j < 4; j++) {
            float[] в = вершины.get(i + j);
            int м = Float.floatToRawIntBits(в[16]);
            VertexConsumer v = vc.addVertex(в[0] + dx, в[1] + dy, в[2] + dz);
            v.setColor((м & 1) != 0 ? Float.floatToRawIntBits(в[3]) : -1);
            v.setUv(в[4], в[5]);
            if ((м & 4) != 0) {
               v.setUv1(Float.floatToRawIntBits(в[6]), Float.floatToRawIntBits(в[7]));
            }
            v.setUv2(Float.floatToRawIntBits(в[8]), Float.floatToRawIntBits(в[9]));
            v.setNormal(в[12], в[13], в[14]);
         }
      }
   }

   /** 26.3: цвета неба и воды у биома — атрибуты окружения (поверх общих значений) */
   private static int цветМеста(Biome место, EnvironmentAttribute<Vector3fc> что, int запасной) {
      if (место == null) {
         return запасной;
      }
      Vector3fc база = new Vector3f((запасной >> 16 & 0xFF) / 255.0F, (запасной >> 8 & 0xFF) / 255.0F, (запасной & 0xFF) / 255.0F);
      Vector3fc в = место.getAttributes().applyModifier(что, база);
      return (int)(Mth.clamp(в.x(), 0.0F, 1.0F) * 255.0F) << 16 | (int)(Mth.clamp(в.y(), 0.0F, 1.0F) * 255.0F) << 8 | (int)(Mth.clamp(в.z(), 0.0F, 1.0F) * 255.0F);
   }

   private static int свет(МирКопия мир, BlockPos p, int неТемнее) {
      return LightCoordsUtil.pack(Math.max(мир.getBrightness(LightLayer.BLOCK, p), неТемнее), мир.getBrightness(LightLayer.SKY, p));
   }

   private static boolean вырезано(Vec3 т, Vec3 к, float ноги) {
      double l2 = к.lengthSqr();
      if (!(l2 < 1.0E-4) && !(т.y <= ноги + 1.05F)) {
         double t = т.dot(к) / l2;
         return t > 0.0 && t < 1.0 - 0.45F / Math.sqrt(l2) && т.distanceTo(к.scale(t)) < 1.25;
      } else {
         return false;
      }
   }

   private record Сетка(Map<ChunkSectionLayer, МирКисть.Запись> слои, List<BlockEntity> вещи) {
   }
}
