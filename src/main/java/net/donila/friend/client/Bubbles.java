package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Sounds;
import net.donila.friend.talk.Speaks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;

@Environment(EnvType.CLIENT)
public final class Bubbles {
   private static final float ВЫШЕ = 0.5F;
   private static final double ДАЛЕКО = 24.0;
   private static final double СЛЫШНО = 32.0;
   private static final int ШИРИНА = 140;
   private static final int СТРОК = 3;
   private static final int ФОН = Integer.MIN_VALUE;
   private static final int БЕЛЫЙ = -1;
   private static final int ПУСТО = 0;
   private static final int ЯРКО = 15728880;
   private static final Map<Integer, Integer> СКАЗАННОЕ = new HashMap<>();

   private Bubbles() {
   }

   /** облачко над головой; в 26.3 — заявкой submitText в кадр сущности */
   public static void draw(Entity who, EntityRenderState состояние, PoseStack pose, SubmitNodeCollector сдать, CameraRenderState камера) {
      if (who instanceof Speaks говорящий && !who.isInvisible()) {
         Bubble облако = говорящий.bubble();
         String текст = облако.текст();
         if (текст != null && !текст.isEmpty()) {
            Minecraft игра = Minecraft.getInstance();
            if (!(камера.pos.distanceToSqr(who.position()) > 576.0)) {
               Font шрифт = игра.font;
               List<FormattedCharSequence> строки = шрифт.split(Component.literal(текст), 140);
               if (!строки.isEmpty()) {
                  int всего = Math.min(3, строки.size());
                  pose.pushPose();
                  pose.translate(0.0F, who.getBbHeight() + 0.5F, 0.0F);
                  pose.rotate(камера.orientation);
                  pose.scale(0.025F, -0.025F, 0.025F);
                  int высота = всего * 9;

                  for (int i = 0; i < всего; i++) {
                     FormattedCharSequence строка = строки.get(i);
                     float слева = -шрифт.width(строка) / 2.0F;
                     float сверху = i * 9 - высота;
                     сдать.submitText(pose, слева, сверху, строка, false, DisplayMode.NORMAL, 15728880, 0xFF000000, Integer.MIN_VALUE, 0);
                     сдать.submitText(pose, слева, сверху, строка, true, DisplayMode.NORMAL, 15728880, -1, 0, 0);
                  }

                  pose.popPose();
               }
            }
         }
      }
   }

   public static void слушать(Minecraft игра) {
      if (игра.player != null && игра.level != null) {
         for (Entity рядом : игра.level.entitiesForRendering()) {
            if (рядом instanceof Speaks говорит && !(рядом.distanceToSqr(игра.player) > 1024.0)) {
               Bubble облако = говорит.bubble();
               int номер = облако.номер();
               Integer было = СКАЗАННОЕ.put(рядом.getId(), номер);
               if (было != null && было != номер && (!облако.текст().isEmpty() || "\u043c\u0443\u0440\u0447\u0438\u0442".equals(облако.настроение()))) {
                  Sounds.мяу(рядом, облако.настроение());
               }
            }
         }
      }
   }
}
