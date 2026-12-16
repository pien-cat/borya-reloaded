package net.donila.friend.client.skills;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.skills.MineProgress;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling.Stretch;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.client.input.MouseButtonEvent;
import org.joml.Matrix3x2fStack;
import net.donila.friend.client.Кисть;

@Environment(EnvType.CLIENT)
public class MineScreen extends Screen {
   static final int ОШ = 376;
   static final int ОВ = 250;
   static final int F = 12;
   static final int ШП = 40;
   static final int КОЛ = 70;
   static final int ШАГ = 46;
   static final int IW = 352;
   static final int IH = 226;
   static final int ЗАПАС = 128;
   static final int ВЕРХ = 52;
   static final int ДХ = 13;
   static final int НИЗ = 238;
   static final int ТАБЛ_Ш = 144;
   static final int ТАБЛ_В = 26;
   static final int УГОЛОК = 30;
   static final int СЖАТО = 14;
   static final int ЦЕПЬ_ПОДНЯТА = 16;
   static final int СКОБА = 7;
   static final int ВЫСТУП_ВЕРХ = 6;
   static final int ПОЛКА = 25;
   static final int РЕЛЬСЫ_СВЕРХУ = 4;
   static final int РЕЛЬСЫ_ПОЛЕ = 4;
   static final int РЕЛЬСЫ_ОТ_КРАЯ = 74;
   static final double РЕЛЬСЫ_ТЕНЬ_ДХ = 1.0;
   static final float CX = 188.0F;
   static final float CY = 125.0F;
   private static final Map<String, Identifier> КАРТИНКИ = new HashMap<>();
   static final Identifier РАМКА = т("frame");
   static final Identifier РАМКА_ШИРЕ = т("frame_wide");
   static final Identifier ТАБЛ = т("plaque");
   static final Identifier ТАБЛ_БУКВЫ = т("plaque_letters");
   static final Identifier ТАБЛ_ТЕНЬ = т("plaque_shadow");
   static final Identifier ШАПКА = т("header");
   static final Identifier СТУПЕНИ = т("steps");
   static final Identifier ТЕНЬ_ОКНА = т("window_shadow");
   static final Identifier СКОБА_СТОЙКА = т("bracket_post");
   static final Identifier СКОБА_БАЛКА = т("bracket_beam");
   static final Identifier РЕЛЬСЫ_Л = т("rails_left");
   static final Identifier РЕЛЬСЫ_П = т("rails_right");
   static final Identifier ТЕНЬ_РЕЛЬСОВ_Л = т("rails_shadow_left");
   static final Identifier ТЕНЬ_РЕЛЬСОВ_П = т("rails_shadow_right");
   static final Identifier ВЫСТУП_НИЗ = т("ledge_low");
   static final Identifier ВЫСТУП_ДОСКА = т("ledge_top");
   static final Identifier ФОНАРЬ = т("lantern");
   static final Identifier РУЧКА = т("lantern_handle");
   static final Identifier КОРПУС = т("lantern_body");
   static final Identifier КРЮК_Л = т("hook_left");
   static final Identifier КРЮК_П = т("hook_right");
   static final Identifier ЗВЕНО = т("chain_link");
   static final Identifier РЕБРО = т("chain_edge");
   static final Identifier СВЕТ = т("lantern_light");
   static final Identifier ЯДРО = т("lantern_core");
   static final Identifier ЦЕПЬ = бой("chain");
   static final Identifier ТРОЛЛЬ = бой("troll");
   static final Identifier ЗАТЕМНЕНИЕ = бой("backdrop");
   static final Identifier ЗАМОК_НОЛЬ = бой("lock_wall_0");
   private static final Identifier[] УГОЛКИ = new Identifier[]{т("corner_tl"), т("corner_tr"), т("corner_bl"), т("corner_br")};
   private static final Identifier ЗАМОК = Identifier.withDefaultNamespace("container/cartography_table/locked");
   private static final Identifier ТЕНЬ_КРУЖКА = McFriend.id("skills/branch_shadow");
   private static final Identifier ОПЫТ_ФОН = Identifier.withDefaultNamespace("hud/experience_bar_background");
   private static final Identifier ОПЫТ = Identifier.withDefaultNamespace("hud/experience_bar_progress");
   private static final int ТЕНЬ_Ш = 832;
   private static final int ТЕНЬ_В = 580;
   static final List<MineScreen.Узел> УЗЛЫ = List.of(
      кирка(
         "\u043a1",
         1,
         "wooden_pickaxe",
         List.of(),
         "\u0414\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u0430\u044f \u043a\u0438\u0440\u043a\u0430",
         "\u0421\u0442\u0430\u0440\u0430\u044f \u043a\u0438\u0440\u043a\u0430 \u0432\u0435\u0434\u044c\u043c\u044b \u0442\u0430\u043a \u0438 \u043b\u0435\u0436\u0430\u043b\u0430 \u0443 \u0411\u043e\u0440\u0438 \u0431\u0435\u0437 \u0434\u0435\u043b\u0430. \u0411\u043e\u0440\u044f \u043f\u043e\u0441\u043c\u043e\u0442\u0440\u0435\u043b, \u043a\u0430\u043a \u0442\u044b \u043a\u043e\u043f\u0430\u0435\u0448\u044c, \u0438 \u0440\u0435\u0448\u0438\u043b \u043f\u043e\u043f\u0440\u043e\u0431\u043e\u0432\u0430\u0442\u044c \u0441\u0430\u043c!",
         "\u0411\u043e\u0440\u044f \u043d\u0430\u0443\u0447\u0438\u0442\u0441\u044f \u043f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u0442\u044c\u0441\u044f \u0434\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u043e\u0439 \u043a\u0438\u0440\u043a\u043e\u0439."
      ),
      кирка(
         "\u043a2",
         2,
         "stone_pickaxe",
         List.of(new MineScreen.Веер("golden_pickaxe", -32.0F)),
         "\u041a\u0430\u043c\u0435\u043d\u043d\u0430\u044f \u0438 \u0437\u043e\u043b\u043e\u0442\u0430\u044f \u043a\u0438\u0440\u043a\u0430",
         "\u041a\u0430\u043c\u0435\u043d\u043d\u0430\u044f \u043a\u0438\u0440\u043a\u0430 \u043a\u0440\u0435\u043f\u0447\u0435 \u0441\u0442\u0430\u0440\u043e\u0439 \u0438 \u0431\u0435\u0440\u0451\u0442 \u0443\u0436\u0435 \u0436\u0435\u043b\u0435\u0437\u043e! \u0417\u043e\u043b\u043e\u0442\u0430\u044f \u043a\u043e\u043f\u0430\u0435\u0442 \u0431\u044b\u0441\u0442\u0440\u0435\u0435 \u0432\u0441\u0435\u0445, \u043d\u043e \u043b\u043e\u043c\u0430\u0435\u0442\u0441\u044f \u043f\u043e\u0447\u0442\u0438 \u0441\u0440\u0430\u0437\u0443.",
         "\u0411\u043e\u0440\u044f \u043d\u0430\u0443\u0447\u0438\u0442\u0441\u044f \u043f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u0442\u044c\u0441\u044f \u043a\u0430\u043c\u0435\u043d\u043d\u043e\u0439 \u0438 \u0437\u043e\u043b\u043e\u0442\u043e\u0439 \u043a\u0438\u0440\u043a\u043e\u0439."
      ),
      кирка(
         "\u043a3",
         3,
         "iron_pickaxe",
         List.of(),
         "\u0416\u0435\u043b\u0435\u0437\u043d\u0430\u044f \u043a\u0438\u0440\u043a\u0430",
         "\u041d\u0430\u0441\u0442\u043e\u044f\u0449\u0430\u044f \u043a\u0438\u0440\u043a\u0430 \u0448\u0430\u0445\u0442\u0451\u0440\u0430! \u0421 \u043d\u0435\u0439 \u0411\u043e\u0440\u0435 \u043f\u043e \u0441\u0438\u043b\u0430\u043c \u0438 \u0437\u043e\u043b\u043e\u0442\u043e, \u0438 \u0430\u043b\u043c\u0430\u0437\u044b. \u0413\u043b\u0430\u0432\u043d\u043e\u0435, \u043d\u0435 \u043a\u0440\u0438\u0447\u0430\u0442\u044c \u043e\u0442 \u0440\u0430\u0434\u043e\u0441\u0442\u0438 \u043d\u0430 \u0432\u0441\u044e \u043f\u0435\u0449\u0435\u0440\u0443, \u043a\u043e\u0433\u0434\u0430 \u0443\u0432\u0438\u0434\u0438\u0448\u044c \u044d\u0442\u0438 \u0441\u0430\u043c\u044b\u0435 \u0430\u043b\u043c\u0430\u0437\u044b.",
         "\u0411\u043e\u0440\u044f \u043d\u0430\u0443\u0447\u0438\u0442\u0441\u044f \u043f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u0442\u044c\u0441\u044f \u0436\u0435\u043b\u0435\u0437\u043d\u043e\u0439 \u043a\u0438\u0440\u043a\u043e\u0439."
      ),
      кирка(
         "\u043a4",
         4,
         "diamond_pickaxe",
         List.of(),
         "\u0410\u043b\u043c\u0430\u0437\u043d\u0430\u044f \u043a\u0438\u0440\u043a\u0430",
         "\u041a\u0438\u0440\u043a\u0430 \u0438\u0437 \u0430\u043b\u043c\u0430\u0437\u043e\u0432, \u0447\u0442\u043e\u0431\u044b \u0434\u043e\u0431\u044b\u0432\u0430\u0442\u044c \u0430\u043b\u043c\u0430\u0437\u044b! \u0411\u043e\u0440\u044f \u0442\u0430\u043a \u0438 \u043d\u0435 \u043f\u043e\u043d\u044f\u043b, \u043a\u0430\u043a \u044d\u0442\u043e \u0440\u0430\u0431\u043e\u0442\u0430\u0435\u0442. \u041d\u043e \u043a\u043e\u043f\u0430\u0442\u044c \u0435\u0439 \u043e\u0434\u043d\u043e \u0443\u0434\u043e\u0432\u043e\u043b\u044c\u0441\u0442\u0432\u0438\u0435.",
         "\u0411\u043e\u0440\u044f \u043d\u0430\u0443\u0447\u0438\u0442\u0441\u044f \u043f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u0442\u044c\u0441\u044f \u0430\u043b\u043c\u0430\u0437\u043d\u043e\u0439 \u043a\u0438\u0440\u043a\u043e\u0439."
      ),
      кирка(
         "\u043a5",
         5,
         "netherite_pickaxe",
         List.of(),
         "\u041d\u0435\u0437\u0435\u0440\u0438\u0442\u043e\u0432\u0430\u044f \u043a\u0438\u0440\u043a\u0430",
         "\u0421\u0430\u043c\u0430\u044f \u043a\u0440\u0435\u043f\u043a\u0430\u044f \u043a\u0438\u0440\u043a\u0430 \u043d\u0430 \u0441\u0432\u0435\u0442\u0435, \u0435\u0451 \u043d\u0435 \u0431\u0435\u0440\u0451\u0442 \u0434\u0430\u0436\u0435 \u043b\u0430\u0432\u0430! \u0421\u0430\u043c \u0411\u043e\u0440\u044f \u0442\u0430\u043a\u0443\u044e \u043d\u0438\u043a\u043e\u0433\u0434\u0430 \u043d\u0435 \u0441\u043a\u0440\u0430\u0444\u0442\u0438\u0442. \u0422\u043e\u043b\u044c\u043a\u043e \u0435\u0441\u043b\u0438 \u0442\u044b \u043f\u043e\u0434\u0430\u0440\u0438\u0448\u044c.",
         "\u0411\u043e\u0440\u044f \u043d\u0430\u0443\u0447\u0438\u0442\u0441\u044f \u043f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u0442\u044c\u0441\u044f \u043d\u0435\u0437\u0435\u0440\u0438\u0442\u043e\u0432\u043e\u0439 \u043a\u0438\u0440\u043a\u043e\u0439."
      ),
      вещь(
         "\u0441\u0430\u043c",
         2,
         3,
         "lantern",
         "\u043a3",
         "\u0421\u0430\u043c \u0445\u043e\u0434\u0438\u0442 \u0432 \u0448\u0430\u0445\u0442\u0443",
         "\u0411\u043e\u0440\u044f \u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0435 \u0431\u043e\u0438\u0442\u0441\u044f \u0442\u0435\u043c\u043d\u043e\u0442\u044b! \u0422\u0435\u043f\u0435\u0440\u044c \u043e\u043d \u0441\u0430\u043c \u0445\u043e\u0434\u0438\u0442 \u0432 \u0448\u0430\u0445\u0442\u0443, \u043a\u043e\u0433\u0434\u0430 \u0435\u043c\u0443 \u043d\u0443\u0436\u043d\u0430 \u0440\u0443\u0434\u0430. \u0418\u043b\u0438 \u043a\u043e\u0433\u0434\u0430 \u0442\u044b \u043e\u0447\u0435\u043d\u044c \u043f\u043e\u043f\u0440\u043e\u0441\u0438\u0448\u044c.",
         "\u0411\u043e\u0440\u044f \u043d\u0430\u0443\u0447\u0438\u0442\u0441\u044f \u0445\u043e\u0434\u0438\u0442\u044c \u0432 \u0448\u0430\u0445\u0442\u0443 \u0431\u0435\u0437 \u0442\u0435\u0431\u044f, \u0441\u0430\u043c \u0438\u043b\u0438 \u043f\u043e \u0442\u0432\u043e\u0435\u0439 \u043f\u0440\u043e\u0441\u044c\u0431\u0435."
      ),
      вещь(
         "\u0443\u0434\u0430\u0447\u04301",
         0,
         3,
         "rabbit_foot",
         "\u0423\u0434\u0430\u0447\u0430 I",
         "\u0417\u0430\u0447\u0430\u0440\u043e\u0432\u0430\u043d\u0438\u0435 \u00ab\u0423\u0434\u0430\u0447\u0430\u00bb \u043d\u0430 \u0411\u043e\u0440\u044e \u043f\u043e\u0447\u0435\u043c\u0443-\u0442\u043e \u043d\u0435 \u0440\u0430\u0431\u043e\u0442\u0430\u0435\u0442. \u041d\u043e \u0411\u043e\u0440\u044f \u043a\u043e\u0442, \u043f\u043e\u044d\u0442\u043e\u043c\u0443 \u0443 \u043d\u0435\u0433\u043e \u0435\u0441\u0442\u044c \u0441\u0432\u043e\u044f \u0443\u0434\u0430\u0447\u0430. \u041d\u0435 \u0441\u043f\u0440\u0430\u0448\u0438\u0432\u0430\u0439, \u043a\u0430\u043a \u044d\u0442\u043e \u0440\u0430\u0431\u043e\u0442\u0430\u0435\u0442.",
         "\u0411\u043e\u0440\u044f \u043d\u0430\u0443\u0447\u0438\u0442\u0441\u044f \u0438\u043d\u043e\u0433\u0434\u0430 \u0434\u043e\u0431\u044b\u0432\u0430\u0442\u044c \u0441 \u0431\u043b\u043e\u043a\u0430 \u0431\u043e\u043b\u044c\u0448\u0435 \u0440\u0443\u0434\u044b."
      ),
      вещь(
         "\u0443\u0434\u0430\u0447\u04302",
         0,
         4,
         "rabbit_foot",
         "\u0423\u0434\u0430\u0447\u0430 II",
         "\u0423\u0434\u0430\u0447\u0430 \u0411\u043e\u0440\u0438 \u0440\u0430\u0441\u0442\u0451\u0442! \u0420\u0443\u0434\u0430 \u0431\u0443\u0434\u0442\u043e \u0441\u0430\u043c\u0430 \u043f\u0440\u043e\u0441\u0438\u0442\u0441\u044f \u043a \u043d\u0435\u043c\u0443 \u0432 \u043b\u0430\u043f\u044b.",
         "\u0411\u043e\u0440\u044f \u0431\u0443\u0434\u0435\u0442 \u0447\u0430\u0449\u0435 \u0434\u043e\u0431\u044b\u0432\u0430\u0442\u044c \u0441 \u0431\u043b\u043e\u043a\u0430 \u0431\u043e\u043b\u044c\u0448\u0435 \u0440\u0443\u0434\u044b."
      ),
      вещь(
         "\u0443\u0434\u0430\u0447\u04303",
         0,
         5,
         "rabbit_foot",
         "\u0423\u0434\u0430\u0447\u0430 III",
         "\u0421\u0430\u043c\u044b\u0439 \u0432\u0435\u0437\u0443\u0447\u0438\u0439 \u043a\u043e\u0442 \u0432\u043e \u0432\u0441\u0435\u0439 \u0448\u0430\u0445\u0442\u0435! \u0420\u0443\u0434\u0430 \u0443 \u043d\u0435\u0433\u043e \u0432\u044b\u043f\u0430\u0434\u0430\u0435\u0442 \u0434\u0432\u043e\u0439\u043d\u043e\u0439 \u0442\u0430\u043a \u0447\u0430\u0441\u0442\u043e, \u0447\u0442\u043e \u0411\u043e\u0440\u044f \u043f\u0435\u0440\u0435\u0441\u0442\u0430\u043b \u0443\u0434\u0438\u0432\u043b\u044f\u0442\u044c\u0441\u044f.",
         "\u0411\u043e\u0440\u044f \u0431\u0443\u0434\u0435\u0442 \u0435\u0449\u0451 \u0447\u0430\u0449\u0435 \u0434\u043e\u0431\u044b\u0432\u0430\u0442\u044c \u0441 \u0431\u043b\u043e\u043a\u0430 \u0431\u043e\u043b\u044c\u0448\u0435 \u0440\u0443\u0434\u044b."
      ),
      вещь(
         "\u043d\u0430\u0445\u043e\u0434\u043a\u0438",
         2,
         4,
         "enchanted_book",
         "\u041d\u0430\u0445\u043e\u0434\u043a\u0438",
         "\u0412\u0441\u0435 \u043a\u043e\u0442\u044b \u043d\u043e\u0441\u044f\u0442 \u0434\u0440\u0443\u0437\u044c\u044f\u043c \u043f\u043e\u0434\u0430\u0440\u043a\u0438. \u0422\u043e\u043b\u044c\u043a\u043e \u0411\u043e\u0440\u044f \u0432\u043c\u0435\u0441\u0442\u043e \u043c\u044b\u0448\u0435\u0439 \u0442\u0430\u0449\u0438\u0442 \u0438\u0437 \u0448\u0430\u0445\u0442\u044b \u043a\u043e\u0435-\u0447\u0442\u043e \u043f\u043e\u0438\u043d\u0442\u0435\u0440\u0435\u0441\u043d\u0435\u0435!",
         "\u0411\u043e\u0440\u044f \u043d\u0430\u0443\u0447\u0438\u0442\u0441\u044f \u043f\u0440\u0438\u043d\u043e\u0441\u0438\u0442\u044c \u0438\u0437 \u0448\u0430\u0445\u0442\u044b \u043d\u0430\u0445\u043e\u0434\u043a\u0438: \u0437\u0430\u0447\u0430\u0440\u043e\u0432\u0430\u043d\u043d\u044b\u0435 \u043a\u043d\u0438\u0433\u0438, \u0437\u043e\u043b\u043e\u0442\u044b\u0435 \u044f\u0431\u043b\u043e\u043a\u0438 \u0438 \u043f\u043b\u0430\u0441\u0442\u0438\u043d\u043a\u0438."
      )
   );
   private static final Set<Integer> БЕЗ_СВЯЗЕЙ = Set.of(3);
   private final Set<Integer> показСтенки = new HashSet<>();
   private final Set<String> показУзлы = new HashSet<>();
   private boolean киркаВспышка;
   private static final double ФОН_МС = 300.0;
   private static final double УГОЛКИ_МС = 320.0;
   private static final double ПЕРЕЛЁТ = 1.4;
   private static final double ТАБЛ_С = 250.0;
   private static final double ТАБЛ_МС = 420.0;
   private static final double СТУП_С = 330.0;
   private static final double СТУП_МЕЖДУ = 70.0;
   private static final double СТУП_МС = 180.0;
   private static final double КРУЖКИ_С = 420.0;
   private static final double КРУЖКИ_МЕЖДУ = 80.0;
   private static final double РЯДЫ_МЕЖДУ = 30.0;
   private static final double КРУЖКИ_МС = 600.0;
   private static final double УПРУГОСТЬ = 1.25;
   private static final double ПЕРИОД = 0.8;
   private static final double ГРОМ_УГОЛКИ = 0.25;
   private static final double ГРОМ_ТАБЛ = 0.25;
   private static final double ГРОМ_КРУЖКИ = 0.1;
   private static final double ГРОМ_ЗАМОК = 0.25;
   private static final double ТРЯСКА_МС = 450.0;
   private static final double ТРЯСКА_СИЛА = 1.5;
   private static final double ЛОМКА_МС = 900.0;
   private static final double ПОДЪЁМ_МС = 900.0;
   private static final double ЦЕПЬ_РАЗГОН = 0.45;
   private static final double ЦЕПЬ_УПРУГОСТЬ = 1.0;
   private static final double ЦЕПЬ_ПЕРИОД = 0.45;
   private static final double СВЕТЛЕЕТ_МС = 400.0;
   private static final double ПОДЪЁМ_С = 530.0;
   private static final double СВЕТ_С = 750.0;
   private static final double УЗЛЫ_С = 1150.0;
   private static final double ТРЯСКА_УЗЛА = 250.0;
   private static final double МЕЖДУ_ЗАМКАМИ = 300.0;
   private static final double МЕЖДУ_ВЗЯТЫМ = 150.0;
   private static final double ТЯЖЕСТЬ = 900.0;
   private static final double[] ТЕМНЕЕ = new double[]{0.0, 0.45, 0.65, 0.8, 0.9};
   private static final double ВСПЫШКА_МС = 760.0;
   private static final String[] ЗАМОК_КЛЕТКИ = new String[]{".###.", "#####", "##.##", "#####", "#####", "#####", "#####"};
   private static final List<List<MineScreen.Осколок>> ОСКОЛКИ_СТЕНОК = new ArrayList<>();
   private static final List<List<MineScreen.Осколок>> ОСКОЛКИ_УЗЛА = new ArrayList<>();
   private final SkillsScreen родитель;
   private static final long НАЧАТЬ = Long.MIN_VALUE;
   private long откр = Long.MIN_VALUE;
   private final Set<String> былоОткр = new HashSet<>();
   private boolean назад;
   private MineScreen.Отпир отпир;
   private MineScreen.Взятие взятие;
   private float k = 1.0F;
   private float x0;
   private float y0;
   private double п = 1.0;
   private double мышьX = -1.0;
   private double мышьY = -1.0;
   private static final int ВЫЕЗД = 160;
   private static final int ВОЗВРАТ = 120;
   private static final int ПОДСКАЗКА_МС = 160;
   private final Map<String, MineScreen.Ход> ход = new HashMap<>();
   private MineScreen.Узел под;
   private long подсказкаС = -1L;
   private static final double ВНУТРЬ = 0.015625;
   private static List<MineScreen.Связь> связиВсе;
   private static final double РОСТ_ЗНАЧКА = 0.12;
   private static final MineScreen.Звено[] ЗВЕНЬЯ_ВЕРХ;
   private static final MineScreen.Звено[] ЗВЕНЬЯ_БОК;
   private static final double ФОНАРЬ_У_УГЛА = 36.0;
   private static final double ФОНАРЬ_G = 1000.0;
   private static final double ФОНАРЬ_ЗАТУХ = 1.4;
   private static final double ФОНАРЬ_ОТ_ОКНА = 0.12;
   private static final int ФОНАРЬ_ПРОХОДОВ = 12;
   private static final double РУКА_ПРЕДЕЛ = Math.PI * 5.0 / 9.0;
   private static final double БРОСОК_ПРЕДЕЛ = Math.PI * 2.0 / 3.0;
   private static final double ХВОСТ_ОТ = 1.5;
   private static final double ХВОСТ_ЗАТУХ = 7.0;
   private final MineScreen.Фонарь[] фонари = new MineScreen.Фонарь[]{
      new MineScreen.Фонарь(), new MineScreen.Фонарь(), new MineScreen.Фонарь(), new MineScreen.Фонарь()
   };
   private long фонариT = -1L;
   private int хват = -1;
   private static final int ПЕРЕНОС = 190;

   private static Identifier т(String имя) {
      return КАРТИНКИ.computeIfAbsent(имя, и -> McFriend.id("textures/gui/skills/mine/" + и + ".png"));
   }

   private static Identifier бой(String имя) {
      return McFriend.id("textures/gui/skills/fight/" + имя + ".png");
   }

   private static MineScreen.Узел кирка(String id, int ст, String значок, List<MineScreen.Веер> веер, String имя, String шутка, String даёт) {
      return new MineScreen.Узел(id, 1, ст, значок, -1, -2, -11.0F, 13.0F, веер, null, имя, шутка, даёт);
   }

   private static MineScreen.Узел вещь(String id, int ряд, int ст, String значок, String имя, String шутка, String даёт) {
      return вещь(id, ряд, ст, значок, null, имя, шутка, даёт);
   }

   private static MineScreen.Узел вещь(String id, int ряд, int ст, String значок, String нужен, String имя, String шутка, String даёт) {
      return new MineScreen.Узел(id, ряд, ст, значок, 0, 0, 0.0F, 13.0F, List.of(), нужен, имя, шутка, даёт);
   }

   private static boolean кирка(MineScreen.Узел n) {
      return "\u043a1".equals(n.id());
   }

   private static MineScreen.Узел узел(String id) {
      for (MineScreen.Узел n : УЗЛЫ) {
         if (n.id().equals(id)) {
            return n;
         }
      }

      return null;
   }

   private static MineScreen.Узел предыдущий(MineScreen.Узел n) {
      if (n.нужен() != null) {
         return узел(n.нужен());
      } else if (БЕЗ_СВЯЗЕЙ.contains(n.ряд())) {
         return null;
      } else {
         for (MineScreen.Узел m : УЗЛЫ) {
            if (m.ряд() == n.ряд() && m.ст() == n.ст() - 1) {
               return m;
            }
         }

         return null;
      }
   }

   private static boolean толькоСтенка(MineScreen.Узел n) {
      MineScreen.Узел п = предыдущий(n);
      return п == null || MineProgress.взят(п.id());
   }

   private static int взятоДо(int ст) {
      int k = 0;

      for (MineScreen.Узел n : УЗЛЫ) {
         if (n.ст() <= ст && MineProgress.взят(n.id())) {
            k++;
         }
      }

      return k;
   }

   private static int осталось(int после) {
      return Math.max(0, MineProgress.НУЖНО[после - 1] - взятоДо(после));
   }

   private static boolean стенкаОткрыта(int после) {
      return осталось(после) == 0;
   }

   private static boolean доступен(MineScreen.Узел n) {
      if (MineProgress.взят(n.id())) {
         return false;
      } else {
         for (int с = 1; с < n.ст(); с++) {
            if (!стенкаОткрыта(с)) {
               return false;
            }
         }

         return толькоСтенка(n);
      }
   }

   private boolean закрыта(int после) {
      return !this.показСтенки.contains(после);
   }

   private boolean заСтенкой(int ст) {
      for (int с = 1; с < ст; с++) {
         if (this.закрыта(с)) {
            return true;
         }
      }

      return false;
   }

   private MineScreen.Вид вид(MineScreen.Узел n) {
      if (this.взятие != null && this.взятие.n == n && !this.взятие.вспыхнул) {
         return MineScreen.Вид.МОЖНО;
      } else if (this.киркаВспышка && кирка(n)) {
         return MineScreen.Вид.МОЖНО;
      } else if (MineProgress.взят(n.id())) {
         return MineScreen.Вид.ЕСТЬ;
      } else {
         return this.показУзлы.contains(n.id()) ? MineScreen.Вид.МОЖНО : MineScreen.Вид.НЕТ;
      }
   }

   private boolean открыт(MineScreen.Узел n) {
      return this.вид(n) != MineScreen.Вид.НЕТ;
   }

   private void запомнитьПоказ() {
      MineProgress.показать(new ArrayList<>(this.показСтенки), new ArrayList<>(this.показУзлы));
   }

   private static double зажать(double x, double a, double b) {
      return Math.max(a, Math.min(b, x));
   }

   private static double сПерелётом(double t, double c1) {
      double c3 = c1 + 1.0;
      return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
   }

   private static double сПерелётом(double t) {
      return сПерелётом(t, 1.70158);
   }

   private static double плавно(double t) {
      return t * t * (3.0 - 2.0 * t);
   }

   private static double упруго(double t, double a, double п) {
      if (t <= 0.0) {
         return 0.0;
      } else if (t >= 1.0) {
         return 1.0;
      } else {
         a = Math.max(1.0, a);
         double s = п / (Math.PI * 2) * Math.asin(1.0 / a);
         return a * Math.pow(2.0, -10.0 * t) * Math.sin((t - s) * 2.0 * Math.PI / п) + 1.0;
      }
   }

   private static double ход(double t, double t0, double t1) {
      double p = зажать((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
      return p >= 1.0 ? 1.0 : сПерелётом(p, 1.4);
   }

   private static double[] размерОкна(double t) {
      double ex = ход(t, 0.0, 192.0);
      double ey = ход(t, 128.0, 320.0);
      return new double[]{14.0 + 174.0 * ex, 14.0 + 111.0 * ey};
   }

   private static double началоКружка(int ст, int ряд) {
      return 420.0 + (ст - 1) * 80.0 + ряд * 30.0;
   }

   private static double конецОткрытия() {
      double t = Math.max(Math.max(300.0, 320.0), Math.max(670.0, 790.0));
      t = Math.max(t, 530.0);

      for (MineScreen.Узел n : УЗЛЫ) {
         t = Math.max(t, началоКружка(n.ст(), n.ряд()) + 600.0);
      }

      return t;
   }

   private static double цепьХод(double p) {
      if (p <= 0.0) {
         return 0.0;
      } else if (p >= 1.0) {
         return 1.0;
      } else {
         double a = зажать(0.45, 0.05, 0.95);
         if (p < a) {
            double q = p / a;
            return q * q;
         } else {
            double τ = (p - a) / (1.0 - a);
            double ω = (Math.PI * 2) / Math.max(0.05, 0.45);
            double v0 = 2.0 * (1.0 - a) / a;
            return 1.0 + 1.0 * v0 / ω * Math.exp(-5.0 * τ) * Math.sin(ω * τ);
         }
      }
   }

   private static List<MineScreen.Осколок> осколки(int кус, long зерно) {
      FightScreen.Случай с = new FightScreen.Случай(зерно);
      List<MineScreen.Осколок> out = new ArrayList<>();
      double Ш = 5 * кус;
      double В = 7 * кус;

      for (int j = 0; j < ЗАМОК_КЛЕТКИ.length; j++) {
         for (int i = 0; i < 5; i++) {
            if (ЗАМОК_КЛЕТКИ[j].charAt(i) == '#') {
               double xx = i * кус;
               double y = j * кус;
               double dx = xx + кус / 2.0 - Ш / 2.0;
               double dy = y + кус / 2.0 - В / 2.0;
               double дл = Math.hypot(dx, dy);
               if (дл == 0.0) {
                  дл = 1.0;
               }

               double ск = (кус == 4 ? 45 : 35) + 50.0 * с.next();
               out.add(
                  new MineScreen.Осколок(
                     i * кус, j * кус, xx - Ш / 2.0, y - В / 2.0, dx / дл * ск + (с.next() - 0.5) * 30.0, dy / дл * ск * 0.5 - 90.0 - 60.0 * с.next()
                  )
               );
            }
         }
      }

      return out;
   }

   private static List<MineScreen.Искра> искры(MineScreen.Узел n) {
      double h = 7.0;

      for (char c : n.id().toCharArray()) {
         h = (h * 31.0 + c) % 2.147483647E9;
      }

      FightScreen.Случай с = new FightScreen.Случай(h);
      int[] ЦВ = new int[]{-1, -7859, -3168};
      List<MineScreen.Искра> out = new ArrayList<>();

      for (int i = 0; i < 12; i++) {
         double у = (-200.0 + 220.0 * (i + с.next()) / 12.0) * Math.PI / 180.0;
         double ск = 55.0 + 50.0 * с.next();
         out.add(
            new MineScreen.Искра(
               13.0 * Math.cos(у),
               13.0 * Math.sin(у),
               Math.cos(у) * ск,
               Math.sin(у) * ск - 50.0 - 60.0 * с.next(),
               520.0 + 240.0 * с.next(),
               с.next() < 0.7 ? 2 : 1,
               ЦВ[i % 3]
            )
         );
      }

      return out;
   }

   public MineScreen(SkillsScreen родитель) {
      super(Component.literal("\u0428\u0430\u0445\u0442\u0430"));
      this.родитель = родитель;
      List<Integer> с = MineProgress.показСтенки();
      List<String> у = MineProgress.показУзлы();
      if (с != null && у != null) {
         this.показСтенки.addAll(с);
         this.показУзлы.addAll(у);
      } else {
         for (int i = 1; i <= 4; i++) {
            if (стенкаОткрыта(i)) {
               this.показСтенки.add(i);
            }
         }

         for (MineScreen.Узел n : УЗЛЫ) {
            if (доступен(n)) {
               this.показУзлы.add(n.id());
            }
         }

         this.запомнитьПоказ();
      }

      this.киркаВспышка = MineProgress.взят("\u043a1") && !MineProgress.киркаПоказана();
      MineProgress.окноШахтыОткрылось();
   }

   @Override
   public void resize(int w, int h) {
      this.родитель.resize(w, h);
      super.resize(w, h);
   }

   @Override
   public void onClose() {
      this.назад = true;
      this.minecraft.gui.setScreen(this.родитель);
   }

   @Override
   public void removed() {
      this.засчитатьВсё();

      if (!this.назад) {
         this.родитель.отпустить();
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private void засчитатьВсё() {
      for (int i = 1; i <= 4; i++) {
         if (стенкаОткрыта(i)) {
            this.показСтенки.add(i);
         }
      }

      for (MineScreen.Узел n : УЗЛЫ) {
         if (доступен(n) || MineProgress.взят(n.id())) {
            this.показУзлы.add(n.id());
         }
      }

      this.отпир = null;
      this.запомнитьПоказ();
      if (MineProgress.взят("\u043a1")) {
         MineProgress.показатьКирку();
         this.киркаВспышка = false;
      }
   }

   private void раскладка() {
      Window окно = this.minecraft.getWindow();
      int p = FightScreen.пикселейНаТочку(окно, 376, 250);
      double gs = окно.getGuiScale();
      this.k = (float)(p / gs);
      this.x0 = (float)(Math.floor((окно.getWidth() - 376 * p) / 2.0) / gs);
      this.y0 = (float)(Math.floor((окно.getHeight() - 250 * p) / 2.0 + 3 * p) / gs);
      this.п = p;
   }

   private double пкс(double v) {
      return Math.round(v * this.п) / this.п;
   }

   private MineScreen.Ход ход(MineScreen.Узел n) {
      return this.ход.computeIfAbsent(n.id(), id -> new MineScreen.Ход());
   }

   private static int рост(double v) {
      return v > 0.66 ? 2 : (v > 0.2 ? 1 : 0);
   }

   private void навести(MineScreen.Узел над, long now) {
      for (MineScreen.Узел n : УЗЛЫ) {
         MineScreen.Ход х = this.ход(n);
         int цель = n == над ? 1 : 0;
         if (х.цель != цель) {
            х.цель = цель;
            х.от = х.v;
            х.t0 = now;
            х.идёт = true;
         }
      }
   }

   private void шаг(long now) {
      for (MineScreen.Ход х : this.ход.values()) {
         if (х.идёт) {
            double t = Math.min(1.0, (double)(now - х.t0) / (х.цель == 1 ? 160 : 120));
            х.v = х.цель == 1 ? х.от + (1.0 - х.от) * сПерелётом(t) : х.от * (1.0 - плавно(t));
            х.идёт = t < 1.0;
         }
      }
   }

   private MineScreen.Узел найти() {
      if (this.откр == -1L && this.отпир == null && this.хват < 0) {
         if (this.под != null && Math.hypot(this.мышьX + 0.5 - this.под.cx(), this.мышьY + 0.5 - this.под.cy()) <= 19.0) {
            return this.под;
         } else {
            for (MineScreen.Узел n : УЗЛЫ) {
               if (Math.hypot(this.мышьX + 0.5 - n.cx(), this.мышьY + 0.5 - n.cy()) <= 16.0) {
                  return n;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private void мышь(double mouseX, double mouseY) {
      this.раскладка();
      this.мышьX = Math.floor((mouseX - this.x0) / this.k);
      this.мышьY = Math.floor((mouseY - this.y0) / this.k);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent событие, boolean двойной) {
      double mouseX = событие.x();
      double mouseY = событие.y();
      int кнопка = net.donila.friend.client.Кисть.кнопка(событие.button());
      if (кнопка == 0) {
         this.мышь(mouseX, mouseY);
         if (this.откр == -1L && this.отпир == null) {
            int i = this.фонарьПодМышью();
            if (i >= 0) {
               this.хват = i;
               this.под = null;
               this.навести(null, Util.getMillis());
               return true;
            }
         }

         MineScreen.Узел n = this.найти();
         if (n != null) {
            this.взять(n);
            return true;
         }
      }

      return super.mouseClicked(событие, двойной);
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent событие, double сдвигX, double сдвигY) {
      double mouseX = событие.x();
      double mouseY = событие.y();
      int кнопка = net.donila.friend.client.Кисть.кнопка(событие.button());
      double dx = сдвигX;
      double dy = сдвигY;
      if (this.хват >= 0) {
         this.мышь(mouseX, mouseY);
         return true;
      } else {
         return super.mouseDragged(событие, сдвигX, сдвигY);
      }
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent событие) {
      double mouseX = событие.x();
      double mouseY = событие.y();
      int кнопка = net.donila.friend.client.Кисть.кнопка(событие.button());
      if (кнопка == 0 && this.хват >= 0) {
         this.хват = -1;
         return true;
      } else {
         return super.mouseReleased(событие);
      }
   }

   private void взять(MineScreen.Узел n) {
      if (this.откр == -1L && this.отпир == null && this.взятие == null && this.вид(n) == MineScreen.Вид.МОЖНО) {
         if (!кирка(n) && MineProgress.взять(n.id())) {
            this.взятие = new MineScreen.Взятие(n, Util.getMillis());
         } else {
            з(SoundEvents.NOTE_BLOCK_BASS.value(), 0.35, 0.7);
         }
      }
   }

   private void следующее() {
      if (this.откр == -1L && this.отпир == null) {
         int с = 0;

         for (int i = 1; i <= 4; i++) {
            if (this.закрыта(i) && стенкаОткрыта(i)) {
               с = i;
               break;
            }
         }

         List<MineScreen.Узел> кто = new ArrayList<>();

         for (MineScreen.Узел n : УЗЛЫ) {
            if (!this.показУзлы.contains(n.id()) && доступен(n) && (с > 0 ? n.ст() == с + 1 : !this.заСтенкой(n.ст()))) {
               кто.add(n);
            }
         }

         if (с > 0) {
            кто.sort(Comparator.comparingInt(MineScreen.Узел::ряд));
         } else {
            if (кто.isEmpty()) {
               return;
            }

            кто.sort(Comparator.comparingInt(MineScreen.Узел::ст).thenComparingInt(MineScreen.Узел::ряд));
         }

         List<MineScreen.Ломается> ломаются = new ArrayList<>();

         for (int j = 0; j < кто.size(); j++) {
            ломаются.add(new MineScreen.Ломается(кто.get(j), (с > 0 ? 1150.0 : 150.0) + j * 300.0));
         }

         this.под = null;
         this.навести(null, Util.getMillis());
         this.отпир = new MineScreen.Отпир(с, ломаются);
      }
   }

   private double конецОтпирания() {
      double t = this.отпир.с > 0 ? Math.max(1350.0, Math.max(1430.0, 1150.0)) : 0.0;

      for (MineScreen.Ломается л : this.отпир.ломаются) {
         t = Math.max(t, л.t() + 250.0 + 900.0);
      }

      return t;
   }

   private void отперто() {
      MineScreen.Отпир о = this.отпир;
      this.отпир = null;
      if (о.с > 0 && стенкаОткрыта(о.с)) {
         this.показСтенки.add(о.с);
      }

      for (MineScreen.Ломается л : о.ломаются) {
         if (доступен(л.n()) || MineProgress.взят(л.n().id())) {
            this.показУзлы.add(л.n().id());
         }
      }

      this.запомнитьПоказ();
      this.следующее();
   }

   private static void раз(Set<String> было, String ключ, double когда, double t, Runnable что) {
      if (t >= когда && было.add(ключ)) {
         что.run();
      }
   }

   private static void з(SoundEvent з, double громкость, double высота) {
      SkillSounds.звук(з, громкость, высота);
   }

   private static double разброс(double k) {
      return 1.0 + SkillSounds.разброс() * k;
   }

   private void звукЗахода() {
      з(SoundEvents.NOTE_BLOCK_HAT.value(), 0.15, 1.6 * разброс(0.05));
   }

   private void звукиОткрытия(double t) {
      раз(this.былоОткр, "\u0443\u0433\u043e\u043b\u043a\u0438", 0.0, t, () -> з(SoundEvents.VAULT_OPEN_SHUTTER, 0.25, 1.0));
      раз(this.былоОткр, "\u0442\u0430\u0431\u043b\u0438\u0447\u043a\u0430", 250.0, t, () -> з(SoundEvents.ITEM_PICKUP, 0.15, 0.8));

      for (int i = 0; i < 5; i++) {
         int ii = i;
         раз(this.былоОткр, "\u043a\u0440\u0443\u0436\u043a\u0438" + i, 420.0 + i * 80.0, t, () -> з(SoundEvents.ITEM_PICKUP, 0.05, 1.0 + 0.1 * ii));
      }
   }

   private void звукиОтпирания(double тз) {
      MineScreen.Отпир о = this.отпир;
      if (о.с > 0) {
         раз(о.было, "\u0442\u0440\u044f\u0441\u043a\u0430", 0.0, тз, () -> з(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.25, разброс(0.05)));
         раз(о.было, "\u043f\u043e\u043b\u043e\u043c\u043a\u0430", 450.0, тз, () -> з(SoundEvents.ITEM_BREAK.value(), 0.25, 0.9));
         раз(о.было, "\u0446\u0435\u043f\u044c", 530.0, тз, () -> з(SoundEvents.VAULT_OPEN_SHUTTER, 0.25, 1.0));
      }

      for (int j = 0; j < о.ломаются.size(); j++) {
         MineScreen.Ломается л = о.ломаются.get(j);
         int jj = j;
         раз(
            о.было, "\u0443\u0437\u0435\u043b-\u0442\u0440\u044f\u0441\u043a\u0430" + j, л.t(), тз, () -> з(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.125, 1.25)
         );
         раз(о.было, "\u0443\u0437\u0435\u043b-\u043b\u043e\u043c\u043a\u0430" + j, л.t() + 250.0, тз, () -> з(SoundEvents.ITEM_BREAK.value(), 0.15, 1.15 + 0.1 * jj));
      }
   }

   private void звукиВзятия(double т) {
      MineScreen.Взятие в = this.взятие;
      раз(в.было, "\u0432\u0437\u044f\u043b", 0.0, т, () -> з(SoundEvents.SMITHING_TABLE_USE, 0.4, разброс(0.05)));
      раз(в.было, "\u043e\u0447\u043a\u043e", 30.0, т, () -> з(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.22, 1.1));
   }

   private void часы(long now) {
      if (this.откр == Long.MIN_VALUE) {
         this.откр = now;
      }

      if (this.откр != -1L) {
         double t = now - this.откр;
         this.звукиОткрытия(t);
         if (t >= конецОткрытия()) {
            this.откр = -1L;
            if (this.киркаВспышка) {
               this.киркаВспышка = false;
               MineProgress.показатьКирку();
               this.взятие = new MineScreen.Взятие(узел("\u043a1"), now);
            } else {
               this.следующее();
            }
         }
      } else if (this.взятие != null) {
         double т = now - this.взятие.t0;
         this.звукиВзятия(т);
         this.взятие.вспыхнул = true;
         if (т >= 760.0) {
            this.взятие = null;
            this.следующее();
         }
      } else if (this.отпир != null) {
         if (this.отпир.t0 < 0L) {
            this.отпир.t0 = now;
         }

         double тз = now - this.отпир.t0;
         this.звукиОтпирания(тз);
         if (тз >= this.конецОтпирания()) {
            this.отперто();
         }
      }

      MineScreen.Узел н = this.найти();
      if (н != this.под) {
         this.под = н;
         this.навести(н, now);
         if (н != null) {
            this.звукЗахода();
            this.подсказкаС = now;
         }
      }

      this.шаг(now);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      SkillArt.холст = g;
      long now = Util.getMillis();
      this.раскладка();
      if (this.хват < 0) {
         this.мышьX = Math.floor((mouseX - this.x0) / this.k);
         this.мышьY = Math.floor((mouseY - this.y0) / this.k);
      }

      this.часы(now);
      this.фонариШаг(now);
      double t = this.откр == -1L ? Double.POSITIVE_INFINITY : now - this.откр;
      double тз = this.отпир != null && this.отпир.t0 >= 0L ? now - this.отпир.t0 : -1.0;
      double аф = Double.isInfinite(t) ? 1.0 : плавно(зажать(t / 300.0, 0.0, 1.0));
      this.фон(g, partialTick, аф);
      Matrix3x2fStack pose = g.pose();
      pose.pushMatrix();
      pose.translate(this.x0, this.y0);
      pose.scale(this.k, this.k);
      this.сцена(g, t, тз, now);
      if (Double.isInfinite(t) && this.отпир == null && this.под != null) {
         this.подсказка(g, this.под, now, (this.width - this.x0) / this.k, -this.y0 / this.k);
      }

      pose.popMatrix();
      сброситьЦвет();
   }

   private void фон(GuiGraphicsExtractor g, float partialTick, double аф) {
      // 1.21.1: под шахтой — экран навыков, всё это размыто, сверху затемнение, а при открытии резкая
      // картинка таяла за 300 мс. 26.3 размывает один раз за кадр и целым слоем: мир и экран навыков
      // кладём в нижние слои и размываем их вместе, когда появление закончилось.
      Кисть.фонМеню(g, this.width, this.height, 1.0F);
      g.nextStratum();
      this.родитель.extractRenderState(g, -10000, -10000, partialTick);
      g.nextStratum();
      if (аф >= 1.0 && this.minecraft.options.getMenuBackgroundBlurriness() >= 1) {
         g.blurBeforeThisStratum();
      }

      картинка(g, ЗАТЕМНЕНИЕ, 0.0, 0.0, this.width, this.height, 0, 0, 512, 288, 512, 288);
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      // фон рисует фон() внутри extractRenderState: он зависит от появления и экрана навыков под нами
   }

   private static void кусок(
      GuiGraphicsExtractor g, Identifier tex, double x0, double y0, double x1, double y1, double u0, double v0, double u1, double v1, int tw, int th
   ) {
      if (!(x1 <= x0) && !(y1 <= y0)) {
         квадрат(Кисть.квады(g, tex), x0, y0, x1, y1, (float)(u0 / tw), (float)(v0 / th), (float)(u1 / tw), (float)(v1 / th));
      }
   }

   private static void квадрат(Кисть.Квады к, double x0, double y0, double x1, double y1, float a0, float b0, float a1, float b1) {
      к.v((float)x0, (float)y0, a0, b0, -1)
         .v((float)x0, (float)y1, a0, b1, -1)
         .v((float)x1, (float)y1, a1, b1, -1)
         .v((float)x1, (float)y0, a1, b0, -1)
         .готово();
   }

   private static void картинка(GuiGraphicsExtractor g, Identifier tex, double x, double y, double w, double h, int u, int v, int uw, int vh, int tw, int th) {
      кусок(g, tex, x, y, x + w, y + h, u, v, u + uw, v + vh, tw, th);
   }

   private static void целиком(GuiGraphicsExtractor g, Identifier tex, double x, double y, int w, int h) {
      картинка(g, tex, x, y, w, h, 0, 0, w, h, w, h);
   }

   private static void свет(GuiGraphicsExtractor g, Identifier tex, double x0, double y0, double x1, double y1) {
      квадрат(Кисть.квады(g, tex), x0, y0, x1, y1, 0.0F, 0.0F, 1.0F, 1.0F);
   }

   private static void спрайт(GuiGraphicsExtractor g, Identifier s, int x, int y, int w, int h) {
      TextureAtlasSprite sp = Кисть.спрайтИнтерфейса(s);
      if (!(Кисть.растяжка(sp) instanceof Stretch)) {
         Кисть.спрайт(g, s, x, y, w, h);
      } else {
         double du = (sp.getU1() - sp.getU0()) / sp.contents().width() * 0.015625;
         double dv = (sp.getV1() - sp.getV0()) / sp.contents().height() * 0.015625;
         кусок(g, sp.atlasLocation(), x, y, x + w, y + h, sp.getU0() + du, sp.getV0() + dv, sp.getU1() - du, sp.getV1() - dv, 1, 1);
      }
   }

   private static void спрайтСлева(GuiGraphicsExtractor g, Identifier s, int x, int y, int w, int h, int часть) {
      TextureAtlasSprite sp = Кисть.спрайтИнтерфейса(s);
      double du = (sp.getU1() - sp.getU0()) / sp.contents().width() * 0.015625;
      double dv = (sp.getV1() - sp.getV0()) / sp.contents().height() * 0.015625;
      double u1 = часть >= w ? sp.getU1() - du : sp.getU0() + (sp.getU1() - sp.getU0()) * часть / w;
      кусок(g, sp.atlasLocation(), x, y, x + Math.min(часть, w), y + h, sp.getU0() + du, sp.getV0() + dv, u1, sp.getV1() - dv, 1, 1);
   }

   private static void заливка(GuiGraphicsExtractor g, double x0, double y0, double x1, double y1, int argb) {
      if (!(x1 <= x0) && !(y1 <= y0)) {
         Matrix3x2fStack pose = g.pose();
         pose.pushMatrix();
         pose.translate((float)(x0), (float)(y0));
         pose.scale((float)(x1 - x0), (float)(y1 - y0));
         g.fill(0, 0, 1, 1, argb);
         pose.popMatrix();
      }
   }

   private static int сАльфой(int argb, double a) {
      int aa = (int)Math.round((argb >>> 24 & 0xFF) * зажать(a, 0.0, 1.0));
      return aa << 24 | argb & 16777215;
   }

   private static void цвет(double r, double gg, double b, double a) {
      Кисть.цвет((float)r, (float)gg, (float)b, (float)a);
   }

   private static void сброситьЦвет() {
      Кисть.цвет(1.0F, 1.0F, 1.0F, 1.0F);
   }

   private void ножницы(GuiGraphicsExtractor g, double x0, double y0, double x1, double y1) {
      // 26.3: ножницы задаются в координатах интерфейса с текущей позой; пересечение со старыми — внутри
      Кисть.ножницы(g, (int)Math.floor(x0), (int)Math.floor(y0), (int)Math.ceil(x1), (int)Math.ceil(y1));
   }

   private void безНожниц(GuiGraphicsExtractor g) {
      Кисть.безНожниц(g);
   }



   private void текст(GuiGraphicsExtractor g, String s, double x, double y, int argb, boolean тень) {
      if (argb >>> 24 >= 4) {
         Matrix3x2fStack pose = g.pose();
         pose.pushMatrix();
         pose.translate((float)(x), (float)(y));
         g.text(this.font, s, 0, 0, net.donila.friend.client.Кисть.непрозр(argb), тень);
         pose.popMatrix();
      }
   }

   private void обвести(GuiGraphicsExtractor g, String s, double x, double y, int argb, double a) {
      int чёрный = сАльфой(-16777216, a);
      this.текст(g, s, x + 1.0, y, чёрный, false);
      this.текст(g, s, x - 1.0, y, чёрный, false);
      this.текст(g, s, x, y + 1.0, чёрный, false);
      this.текст(g, s, x, y - 1.0, чёрный, false);
      this.текст(g, s, x, y, сАльфой(argb, a), false);
   }

   private void сцена(GuiGraphicsExtractor g, double t, double тз, long now) {
      boolean открыто = Double.isInfinite(t);
      double[] пол = открыто ? new double[]{188.0, 125.0} : размерОкна(t);
      double X = 188.0 - пол[0];
      double Y = 125.0 - пол[1];
      double w = 2.0 * пол[0];
      double h = 2.0 * пол[1];
      Matrix3x2fStack pose = g.pose();
      pose.pushMatrix();
      pose.translate(188.0F, 125.0F);
      pose.scale((float)(пол[0] / 188.0), (float)(пол[1] / 125.0));
      картинка(g, ТЕНЬ_ОКНА, -208.0, -145.0, 416.0, 290.0, 0, 0, 832, 580, 832, 580);
      pose.popMatrix();
      double вx = X + 12.0;
      double вy = Y + 12.0;
      double вw = w - 24.0;
      double вh = h - 24.0;
      if (вw > 0.0 && вh > 0.0) {
         заливка(g, this.пкс(вx), this.пкс(вy), this.пкс(вx + вw), this.пкс(вy + вh), -15856624);
         this.ножницы(g, вx, вy, вx + вw, вy + вh);
         картинка(g, ШАПКА, -116.0, this.пкс(вy), 608.0, 40.0, 0, 0, 608, 40, 608, 40);
         this.рельсыВШапке(g, X, w, вx, вy, вw, Math.min(вh, 40.0));
         this.выступыШапки(g, вy);

         for (int i = 0; i < 5; i++) {
            double а = плавно(зажать((t - 330.0 - i * 70.0) / 180.0, 0.0, 1.0));
            if (!(а <= 0.0)) {
               int xa = i == 0 ? 0 : 1 + i * 70;
               int xb = i == 4 ? 352 : 1 + (i + 1) * 70;
               цвет(1.0, 1.0, 1.0, а);
               картинка(g, СТУПЕНИ, 12 + xa, 52.0, xb - xa, 186.0, xa * 4, 0, (xb - xa) * 4, 744, 1408, 744);
               сброситьЦвет();
            }
         }

         this.безНожниц(g);
      }

      if (w == 376.0 && h == 250.0) {
         картинка(g, РАМКА, this.пкс(X - 2.0), this.пкс(Y - 2.0), 380.0, 254.0, 0, 0, 380, 254, 380, 254);
      } else {
         double РШ = 632.0;
         double РВ = 506.0;
         double Б = 14.0;
         double Бт = Б + 2.0;
         double дw = Math.min(w + 2.0, РШ + 2.0);
         double дh = Math.min(h + 2.0, РВ + 2.0);
         this.полоса(g, 1.0, 2.0 + РВ / 2.0 - дh / 2.0, Бт, дh, X - 1.0, 125.0 - дh / 2.0);
         this.полоса(g, 2.0 + РШ - 12.0 - 1.0, 2.0 + РВ / 2.0 - дh / 2.0, Б, дh, X + w - 12.0 - 1.0, 125.0 - дh / 2.0);
         this.полоса(g, 2.0 + РШ / 2.0 - дw / 2.0, 1.0, дw, Бт, 188.0 - дw / 2.0, Y - 1.0);
         this.полоса(g, 2.0 + РШ / 2.0 - дw / 2.0, 2.0 + РВ - 12.0 - 1.0, дw, Б, 188.0 - дw / 2.0, Y + h - 12.0 - 1.0);
      }

      this.скобы(g, X, Y, w, h);
      this.уголок(g, 0, X - 2.0, Y - 2.0);
      this.уголок(g, 1, X + w + 2.0 - 30.0, Y - 2.0);
      this.уголок(g, 2, X - 2.0, Y + h + 2.0 - 30.0);
      this.уголок(g, 3, X + w + 2.0 - 30.0, Y + h + 2.0 - 30.0);
      double ао = плавно(зажать((t - 330.0) / 200.0, 0.0, 1.0));
      if (ао > 0.0) {
         this.опыт(g, ао);
      }

      this.связи(g, t);
      List<MineScreen.Узел> видны = new ArrayList<>();
      Map<MineScreen.Узел, double[]> мера = new HashMap<>();

      for (MineScreen.Узел n : УЗЛЫ) {
         double q = открыто ? 1.0 : (t - началоКружка(n.ст(), n.ряд())) / 600.0;
         double м = q <= 0.0 ? 0.0 : (q >= 1.0 ? 1.0 : упруго(q, 1.25, 0.8));
         if (Math.abs(м - 1.0) < 0.005) {
            м = 1.0;
         }

         if (м > 0.001) {
            видны.add(n);
            мера.put(n, new double[]{м, зажать(q * 4.0, 0.0, 1.0)});
         }
      }

      MineScreen.Узел берётся = this.взятие != null && открыто ? this.взятие.n : null;

      for (MineScreen.Узел n : видны) {
         if (n != берётся) {
            double[] ма = мера.get(n);
            pose.pushMatrix();
            pose.translate(n.cx(), n.cy() + 2.0F);
            pose.scale((float)ма[0], (float)ма[0]);
            цвет(1.0, 1.0, 1.0, ма[1]);
            спрайт(g, ТЕНЬ_КРУЖКА, -26, -26, 52, 52);
            сброситьЦвет();
            pose.popMatrix();
         }
      }

      for (MineScreen.Узел nx : видны) {
         if (nx != берётся) {
            double мx = мера.get(nx)[0];
            pose.pushMatrix();
            pose.translate(nx.cx(), nx.cy());
            pose.scale((float)мx, (float)мx);
            спрайт(g, this.кольцо(nx, открыто ? рост(this.ход(nx).v) : 0, false), -24, -24, 48, 48);
            pose.popMatrix();
         }
      }

      List<MineScreen.Узел> поПорядку = new ArrayList<>(видны);
      поПорядку.sort(Comparator.comparingDouble(nxx -> this.ход(nxx).v));
      int слой = 0;

      for (MineScreen.Узел nxx : поПорядку) {
         pose.pushMatrix();
         pose.translate(0.0F, 0.0F);
         double мx = мера.get(nxx)[0];
         if (nxx == берётся) {
            this.взятиеКадр(g, nxx, now);
         } else if (мx < 1.0) {
            pose.pushMatrix();
            pose.translate(nxx.cx(), nxx.cy());
            pose.scale((float)мx, (float)мx);
            pose.translate(-nxx.cx(), -nxx.cy());
            this.значокВПокое(g, nxx);
            this.замок(g, nxx, тз);
            pose.popMatrix();
         } else {
            this.инструменты(g, nxx, открыто ? this.ход(nxx).v : 0.0);
            this.замок(g, nxx, тз);
         }

         pose.popMatrix();
      }

      pose.pushMatrix();
      pose.translate(0.0F, 0.0F);
      this.завеса(g, t, тз, X, Y, w, h);
      this.рисоватьФонари(g, X, Y, w, h);
      double pt = открыто ? 1.0 : (t - 250.0) / 420.0;
      if (pt > 0.0) {
         double мx = pt >= 1.0 ? 1.0 : упруго(pt, 1.25, 0.8);
         if (Math.abs(мx - 1.0) < 0.005) {
            мx = 1.0;
         }

         double тx = 116.0;
         double тy = Y - 7.0;
         if (мx == 1.0) {
            this.табличка(g, this.пкс(тx), this.пкс(тy));
         } else if (мx > 0.001) {
            pose.pushMatrix();
            pose.translate((float)(тx + 72.0), (float)(тy + 13.0));
            pose.scale((float)мx, (float)мx);
            this.табличка(g, -72.0, -13.0);
            pose.popMatrix();
         }
      }

      if (тз >= 0.0) {
         this.осколкиЗамка(g, тз);
      }

      pose.popMatrix();
   }

   private void полоса(GuiGraphicsExtractor g, double sx, double sy, double sw, double sh, double dx, double dy) {
      if (sw > 0.0 && sh > 0.0) {
         кусок(g, РАМКА_ШИРЕ, this.пкс(dx), this.пкс(dy), this.пкс(dx + sw), this.пкс(dy + sh), sx, sy, sx + sw, sy + sh, 636, 510);
      }
   }

   private void уголок(GuiGraphicsExtractor g, int i, double x, double y) {
      картинка(g, УГОЛКИ[i], this.пкс(x), this.пкс(y), 30.0, 30.0, 0, 0, 30, 30, 30, 30);
   }

   private void скобы(GuiGraphicsExtractor g, double X, double Y, double w, double h) {
      int пол = 3;

      for (double sy : new double[]{Y + 12.0 + 40.0 - пол, Y + 12.0 + 40.0 + Math.floor((h - 24.0 - 40.0) / 2.0) - пол}) {
         if (sy > Y + 30.0 && sy + 7.0 < Y + h - 30.0) {
            целиком(g, СКОБА_СТОЙКА, this.пкс(X - 2.0), this.пкс(sy - 1.0), 16, 9);
            целиком(g, СКОБА_СТОЙКА, this.пкс(X + w - 12.0 - 2.0), this.пкс(sy - 1.0), 16, 9);
         }
      }

      for (double sx : new double[]{X + Math.floor(w / 4.0) - пол, X + Math.floor(3.0 * w / 4.0) - пол}) {
         if (sx > X + 30.0 && sx + 7.0 < X + w - 30.0) {
            целиком(g, СКОБА_БАЛКА, this.пкс(sx - 1.0), this.пкс(Y - 2.0), 9, 16);
            целиком(g, СКОБА_БАЛКА, this.пкс(sx - 1.0), this.пкс(Y + h - 12.0 - 2.0), 9, 16);
         }
      }
   }

   private void рельсыВШапке(GuiGraphicsExtractor g, double X, double w, double вx, double вy, double вw, double шh) {
      if (!(шh <= 0.0)) {
         this.ножницы(g, вx, вy, вx + вw, вy + шh);
         double тw = 64.0;
         double тh = 34.0;
         double y = вy + 4.0;

         for (int сторона = 0; сторона < 2; сторона++) {
            double cx = сторона == 0 ? X + 74.0 : X + w - 74.0;
            double x = Math.round(cx - 28.0);
            double тx = сторона == 0 ? x - 4.0 : x - 4.0 + 2.0;
            картинка(g, сторона == 0 ? ТЕНЬ_РЕЛЬСОВ_Л : ТЕНЬ_РЕЛЬСОВ_П, тx, y - 4.0, тw, тh, 0, 0, 256, 136, 256, 136);
            целиком(g, сторона == 0 ? РЕЛЬСЫ_Л : РЕЛЬСЫ_П, this.пкс(x), this.пкс(y), 56, 26);
         }

         this.безНожниц(g);
      }
   }

   private void выступыШапки(GuiGraphicsExtractor g, double вy) {
      картинка(g, ВЫСТУП_НИЗ, -116.0, this.пкс(вy + 25.0), 608.0, 13.0, 0, 0, 608, 13, 608, 13);
      картинка(g, ВЫСТУП_ДОСКА, -116.0, this.пкс(вy), 608.0, 9.0, 0, 0, 608, 9, 608, 9);
   }

   private void табличка(GuiGraphicsExtractor g, double x, double y) {
      картинка(g, ТАБЛ, x, y, 144.0, 26.0, 0, 0, 144, 26, 144, 26);
      картинка(g, ТАБЛ_ТЕНЬ, x, y, 144.0, 26.0, 0, 0, 576, 104, 576, 104);
      картинка(g, ТАБЛ_БУКВЫ, x, y, 144.0, 26.0, 0, 0, 144, 26, 144, 26);
   }

   private void опыт(GuiGraphicsExtractor g, double а) {
      int ox = 188;
      int oy = 43;
      цвет(1.0, 1.0, 1.0, а);
      спрайт(g, ОПЫТ_ФОН, ox - 91, oy, 182, 5);
      int пw = (int)Math.floor(182.0F * MineProgress.доля());
      if (пw > 0) {
         спрайтСлева(g, ОПЫТ, ox - 91, oy, 182, 5, пw);
      }

      сброситьЦвет();
      String ур = String.valueOf(MineProgress.уровень());
      this.обвести(g, ур, ox - this.font.width(ур) / 2 + 1, oy - 9, -8323296, а);
      int очки = MineProgress.очки();
      if (очки > 0) {
         String тк = "\u041e\u0447\u043a\u0438: " + очки;
         this.текст(g, тк, 356 - this.font.width(тк), oy - 2, сАльфой(-8323296, а), true);
      }
   }

   private static List<int[]> точкиПути(int[][] p) {
      List<int[]> out = new ArrayList<>();

      for (int k = 1; k < p.length; k++) {
         int x0 = p[k - 1][0];
         int y0 = p[k - 1][1];
         int x1 = p[k][0];
         int y1 = p[k][1];
         int dx = Integer.signum(x1 - x0);
         int dy = Integer.signum(y1 - y0);
         int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));

         for (int i = k == 1 ? 0 : 1; i <= n; i++) {
            out.add(new int[]{x0 + dx * i, y0 + dy * i});
         }
      }

      return out;
   }

   private static List<MineScreen.Связь> связи() {
      if (связиВсе != null) {
         return связиВсе;
      } else {
         List<MineScreen.Связь> все = new ArrayList<>();

         for (int r = 0; r < 4; r++) {
            if (!БЕЗ_СВЯЗЕЙ.contains(r)) {
               List<MineScreen.Узел> ряд = new ArrayList<>();

               for (MineScreen.Узел n : УЗЛЫ) {
                  if (n.ряд() == r) {
                     ряд.add(n);
                  }
               }

               ряд.sort(Comparator.comparingInt(MineScreen.Узел::ст));

               for (int k = 1; k < ряд.size(); k++) {
                  MineScreen.Узел a = ряд.get(k - 1);
                  MineScreen.Узел b = ряд.get(k);
                  все.add(new MineScreen.Связь(a, b, точкиПути(new int[][]{{(int)a.cx(), (int)a.cy()}, {(int)b.cx(), (int)b.cy()}})));
               }
            }
         }

         for (MineScreen.Узел nx : УЗЛЫ) {
            if (nx.нужен() != null) {
               MineScreen.Узел a = узел(nx.нужен());
               int ax = (int)a.cx();
               int ay = (int)a.cy();
               int bx = (int)nx.cx();
               int by = (int)nx.cy();
               int d = 4;
               int x = ax - 26;
               int вн = by == ay ? 1 : Integer.signum(by - ay);
               все.add(new MineScreen.Связь(a, nx, точкиПути(new int[][]{{ax, ay}, {x + d, ay}, {x, ay + вн * d}, {x, by - вн * d}, {x + d, by}, {bx, by}})));
            }
         }

         связиВсе = все;
         return все;
      }
   }

   private void связи(GuiGraphicsExtractor g, double t) {
      boolean открыто = Double.isInfinite(t);
      List<MineScreen.Связь> все = связи();
      int[] сколько = new int[все.size()];

      for (int i = 0; i < все.size(); i++) {
         MineScreen.Связь с = все.get(i);
         double доля = 1.0;
         if (!открыто) {
            double t0 = началоКружка(с.a().ст(), с.a().ряд()) + 150.0;
            double t1 = началоКружка(с.b().ст(), с.b().ряд()) + 150.0;
            доля = зажать((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
         }

         сколько[i] = (int)Math.ceil(с.точки().size() * доля);
      }

      {
         for (int ixx = 0; ixx < все.size(); ixx++) {
            for (int j = 0; j < сколько[ixx]; j++) {
               int[] p = все.get(ixx).точки().get(j);
               g.fill(p[0] - 1, p[1] - 1, p[0] + 2, p[1] + 2, -956301312);
            }
         }

         for (int ix = 0; ix < все.size(); ix++) {
            MineScreen.Связь сx = все.get(ix);
            int c = this.открыт(сx.a()) && this.открыт(сx.b()) ? -1 : -8224120;

            for (int j = 0; j < сколько[ix]; j++) {
               int[] p = сx.точки().get(j);
               g.fill(p[0], p[1], p[0] + 1, p[1] + 1, c);
            }
         }
      }
   }

   private Identifier кольцо(MineScreen.Узел n, int рост, boolean белое) {
      return McFriend.id("skills/fight/ring_" + n.ст() + "_" + рост + (белое ? "_white" : (this.вид(n) == MineScreen.Вид.ЕСТЬ ? "" : "_dark")));
   }

   private void предмет(GuiGraphicsExtractor g, String имя, float рукX, float рукY, double x, double y, double мас, double угол, boolean тёмный, double тень, double a) {
      if (!(a <= 0.001)) {
         Matrix3x2fStack pose = g.pose();
         pose.pushMatrix();
         double px = рукX * мас;
         double py = рукY * мас;
         pose.translate((float)(x + px), (float)(y + py));
         if (угол != 0.0) {
            pose.rotate((float)Math.toRadians((float)угол));
         }

         pose.translate((float)(-16.0 * мас - px), (float)(-16.0 * мас - py));
         Identifier tex = т("icon_" + имя + (тёмный && тень <= 0.0 ? "_dark" : ""));
         if (тень > 0.0) {
            цвет(0.0, 0.0, 0.0, тень * a);
         } else {
            цвет(1.0, 1.0, 1.0, a);
         }

         картинка(g, tex, 0.0, 0.0, 32.0 * мас, 32.0 * мас, 0, 0, 128, 128, 128, 128);
         сброситьЦвет();
         pose.popMatrix();
      }
   }

   private void значокВПокое(GuiGraphicsExtractor g, MineScreen.Узел n) {
      boolean тёмный = this.вид(n) != MineScreen.Вид.ЕСТЬ;
      double x = n.cx() + n.sx();
      double y = n.cy() + n.sy();
      this.предмет(g, n.значок(), n.рукX(), n.рукY(), x, y + 2.0, 1.0, 0.0, false, 0.6, 1.0);
      this.предмет(g, n.значок(), n.рукX(), n.рукY(), x, y, 1.0, 0.0, тёмный, 0.0, 1.0);
   }

   private void инструменты(GuiGraphicsExtractor g, MineScreen.Узел n, double f) {
      if (f <= 0.001) {
         this.значокВПокое(g, n);
      } else {
         MineScreen.Вид в = this.вид(n);
         boolean тёмный = в != MineScreen.Вид.ЕСТЬ;
         double свет = в == MineScreen.Вид.МОЖНО ? Math.min(1.0, Math.max(0.0, f)) : 0.0;
         double cx = n.cx() + n.sx();
         double cy = n.cy() + n.sy() - f;
         double к = 1.0 + 0.12 * f;
         double кт = 1.0 + 0.04 * f;
         double сдв = 2.0 + f;
         double ал = Math.min(1.0, Math.max(0.0, f * 4.0));
         double тень = 0.6 - 0.1 * f;
         boolean пара = n.веер().size() == 1;
         double своё = пара ? -n.веер().get(0).угол() / 2.0F : 0.0;

         for (MineScreen.Веер вр : n.веер()) {
            double угол = (пара ? вр.угол() / 2.0F : вр.угол()) * f;
            this.предмет(g, вр.значок(), n.рукX(), n.рукY(), cx, cy + сдв, кт, угол, false, тень, ал);
         }

         this.предмет(g, n.значок(), n.рукX(), n.рукY(), cx, cy + сдв, кт, своё * f, false, тень, 1.0);

         for (MineScreen.Веер вр : n.веер()) {
            double угол = (пара ? вр.угол() / 2.0F : вр.угол()) * f;
            this.предмет(g, вр.значок(), n.рукX(), n.рукY(), cx, cy, к, угол, тёмный, 0.0, ал);
            if (свет > 0.0) {
               this.предмет(g, вр.значок(), n.рукX(), n.рукY(), cx, cy, к, угол, false, 0.0, ал * свет);
            }
         }

         this.предмет(g, n.значок(), n.рукX(), n.рукY(), cx, cy, к, своё * f, тёмный, 0.0, 1.0);
         if (свет > 0.0) {
            this.предмет(g, n.значок(), n.рукX(), n.рукY(), cx, cy, к, своё * f, false, 0.0, свет);
         }
      }
   }

   private void замок(GuiGraphicsExtractor g, MineScreen.Узел n, double тз) {
      if (this.вид(n) == MineScreen.Вид.НЕТ) {
         double dx = 0.0;
         double dy = 0.0;
         if (this.отпир != null && тз >= 0.0) {
            for (MineScreen.Ломается л : this.отпир.ломаются) {
               if (л.n() == n) {
                  if (тз >= л.t() + 250.0) {
                     return;
                  }

                  if (тз >= л.t()) {
                     double τ = тз - л.t();
                     dx = 0.8 * Math.sin(τ / 40.0 * 2.0 * Math.PI);
                     dy = 0.3 * Math.sin(τ / 33.0 * 2.0 * Math.PI);
                  }
               }
            }
         }

         Matrix3x2fStack pose = g.pose();
         pose.pushMatrix();
         pose.translate((float)(n.cx() - 5.0F + dx), (float)(n.cy() - 7.0F + dy));
         цвет(0.0, 0.0, 0.0, 0.7);
         спрайт(g, ЗАМОК, 1, 1, 10, 14);
         сброситьЦвет();
         спрайт(g, ЗАМОК, 0, 0, 10, 14);
         pose.popMatrix();
      }
   }

   private double тусклость(int ст, double тз) {
      int k = 0;
      boolean сОтпиром = false;

      for (int с = 1; с < ст; с++) {
         if (this.закрыта(с)) {
            k++;
            if (this.отпир != null && this.отпир.с == с) {
               сОтпиром = true;
            }
         }
      }

      if (k == 0) {
         return 0.0;
      } else if (сОтпиром && тз >= 0.0) {
         double p = плавно(зажать((тз - 750.0) / 400.0, 0.0, 1.0));
         return ТЕМНЕЕ[k] + (ТЕМНЕЕ[k - 1] - ТЕМНЕЕ[k]) * p;
      } else {
         return ТЕМНЕЕ[k];
      }
   }

   private void завеса(GuiGraphicsExtractor g, double t, double тз, double X, double Y, double w, double h) {
      boolean открыто = Double.isInfinite(t);
      double x0 = 12.0;
      double y0 = 12.0;
      double x1 = 364.0;
      double y1 = 238.0;
      if (!открыто) {
         x0 = Math.max(x0, X + 12.0);
         x1 = Math.max(x0, Math.min(x1, X + w - 12.0));
         y0 = Math.max(y0, Y + 12.0);
         y1 = Math.max(y0, Math.min(y1, Y + h - 12.0));
      }

      this.ножницы(g, x0, y0, x1, y1);

      for (int i = 1; i < 5; i++) {
         double тс = this.тусклость(i + 1, тз);
         if (!(тс <= 0.0)) {
            double а = открыто ? 1.0 : плавно(зажать((t - 330.0 - i * 70.0) / 180.0, 0.0, 1.0));
            if (!(а <= 0.0)) {
               int xa = 1 + i * 70;
               int xb = i == 4 ? 352 : 1 + (i + 1) * 70;
               g.fill(12 + xa, 52, 12 + xb, 238, сАльфой(-16251382, тс));
            }
         }
      }

      this.стенки(g, t, тз);
      this.безНожниц(g);
      this.замкиСтенок(g, t, тз);
   }

   private void стенки(GuiGraphicsExtractor g, double t, double тз) {
      boolean открыто = Double.isInfinite(t);
      int поднята = 68;
      int вц = (int)Math.ceil(19.5) * 12;

      for (int с = 1; с <= 4; с++) {
         double а = открыто ? 1.0 : плавно(зажать((t - 330.0 - с * 70.0) / 180.0, 0.0, 1.0));
         if (!(а <= 0.0)) {
            double конец = this.закрыта(с) ? 238.0 : поднята;
            if (this.отпир != null && тз >= 0.0 && this.отпир.с == с) {
               конец = 238.0 - (238 - поднята) * цепьХод((тз - 530.0) / 900.0);
            }

            double вид = конец - 52.0;
            if (!(вид <= 0.0)) {
               int шов = 13 + с * 70;
               double ys = 52.0 - (вц - вид) % 12.0;

               for (int тень = 1; тень >= 0; тень--) {
                  this.ножницы(g, шов - 3 + тень, 52 + тень, шов + 3 + тень, 52 + тень + вид);
                  if (тень == 1) {
                     цвет(0.0, 0.0, 0.0, 0.5 * а);
                  } else {
                     цвет(1.0, 1.0, 1.0, а);
                  }

                  for (double y = ys; y < 52.0 + вид; y += 12.0) {
                     картинка(g, ЦЕПЬ, шов - 3 + тень, y + тень, 6.0, 12.0, 0, 0, 6, 12, 6, 12);
                  }

                  сброситьЦвет();
                  this.безНожниц(g);
               }
            }
         }
      }
   }

   private void замкиСтенок(GuiGraphicsExtractor g, double t, double тз) {
      boolean открыто = Double.isInfinite(t);
      double сер = 145.0;
      Matrix3x2fStack pose = g.pose();

      for (int с = 1; с <= 4; с++) {
         boolean отпир = this.отпир != null && тз >= 0.0 && this.отпир.с == с;
         if ((this.закрыта(с) || отпир) && (!отпир || !(тз >= 450.0))) {
            double q = открыто ? 1.0 : (t - началоКружка(с + 1, 0)) / 600.0;
            double м = q <= 0.0 ? 0.0 : (q >= 1.0 ? 1.0 : упруго(q, 1.25, 0.8));
            if (Math.abs(м - 1.0) < 0.005) {
               м = 1.0;
            }

            if (!(м <= 0.001)) {
               double dx = 0.0;
               double dy = 0.0;
               if (отпир) {
                  double сила = 1.5 * Math.min(1.0, 0.35 + тз / 450.0);
                  dx = сила * Math.sin(тз / 45.0 * 2.0 * Math.PI);
                  dy = 0.35 * сила * Math.sin(тз / 37.0 * 2.0 * Math.PI);
               }

               String число = String.valueOf(отпир ? 0 : осталось(с));
               pose.pushMatrix();
               pose.translate((float)(13 + с * 70 + dx), (float)(сер + dy));
               pose.scale((float)м, (float)м);
               pose.translate(-10.0F, -14.0F);
               pose.pushMatrix();
               pose.scale(2.0F, 2.0F);
               цвет(0.0, 0.0, 0.0, 0.48999999999999994);
               спрайт(g, ЗАМОК, 1, 1, 10, 14);
               сброситьЦвет();
               спрайт(g, ЗАМОК, 0, 0, 10, 14);
               pose.popMatrix();
               this.обвести(g, число, Math.round(10.0 - (this.font.width(число) - 1) / 2.0), 17.0, -1, 1.0);
               pose.popMatrix();
            }
         }
      }
   }

   private void осколкиЗамка(GuiGraphicsExtractor g, double тз) {
      if (this.отпир != null) {
         double T = 0.9;
         this.ножницы(g, 12.0, 12.0, 364.0, 238.0);
         if (this.отпир.с > 0) {
            this.груда(g, ОСКОЛКИ_СТЕНОК.get(this.отпир.с - 1), 13 + this.отпир.с * 70, 145.0, (тз - 450.0) / 1000.0, 4, T);
         }

         for (int j = 0; j < this.отпир.ломаются.size(); j++) {
            MineScreen.Ломается л = this.отпир.ломаются.get(j);
            this.груда(g, ОСКОЛКИ_УЗЛА.get(j % ОСКОЛКИ_УЗЛА.size()), л.n().cx(), л.n().cy(), (тз - л.t() - 250.0) / 1000.0, 2, T);
         }

         this.безНожниц(g);
      }
   }

   private void груда(GuiGraphicsExtractor g, List<MineScreen.Осколок> куски, double x0, double y0, double τ, int кус, double T) {
      if (!(τ < 0.0) && !(τ > T)) {
         double а = τ < T * 0.66 ? 1.0 : Math.max(0.0, 1.0 - (τ - T * 0.66) / (T * 0.34));
         Matrix3x2fStack pose = g.pose();
         цвет(1.0, 1.0, 1.0, а);

         for (MineScreen.Осколок о : куски) {
            double x = this.пкс(x0 + о.x0() + о.vx() * τ);
            double y = this.пкс(y0 + о.y0() + о.vy() * τ + 450.0 * τ * τ);
            if (кус == 4) {
               картинка(g, ЗАМОК_НОЛЬ, x, y, 4.0, 4.0, о.u(), о.v(), 4, 4, 20, 28);
            } else {
               pose.pushMatrix();
               pose.translate((float)(x), (float)(y));
                     Кисть.спрайт(g, ЗАМОК, 10, 14, о.u(), о.v(), 0, 0, 2, 2);
               pose.popMatrix();
            }
         }

         сброситьЦвет();
      }
   }

   private void взятиеКадр(GuiGraphicsExtractor g, MineScreen.Узел n, long now) {
      double т = now - this.взятие.t0;
      double s = т < 70.0 ? 1.0 + 0.16 * (1.0 - Math.pow(1.0 - т / 70.0, 2.0)) : 1.0 + FightScreen.качание((т - 70.0) / 1000.0, 0.16, 9.0, 24.1660973353061);
      if (Math.abs(s - 1.0) < 0.004) {
         s = 1.0;
      }

      double бел = т < 260.0 ? 0.9 * Math.pow(1.0 - т / 260.0, 2.0) : 0.0;
      double f = this.ход(n).v;
      int р = рост(f);
      float cx = n.cx();
      float cy = n.cy();
      Matrix3x2fStack pose = g.pose();
      pose.pushMatrix();
      pose.translate(cx, cy);
      pose.scale((float)s, (float)s);
      pose.translate(-cx, -cy);
      спрайт(g, ТЕНЬ_КРУЖКА, (int)cx - 26, (int)cy - 24, 52, 52);
      спрайт(g, this.кольцо(n, р, false), (int)cx - 24, (int)cy - 24, 48, 48);
      if (бел > 0.0) {
         цвет(1.0, 1.0, 1.0, бел);
         спрайт(g, this.кольцо(n, р, true), (int)cx - 24, (int)cy - 24, 48, 48);
         сброситьЦвет();
      }

      this.инструменты(g, n, f);
      pose.popMatrix();
      this.ножницы(g, 12.0, 12.0, 364.0, 238.0);

      for (MineScreen.Искра и : this.взятие.искры) {
         if (!(т > и.жизнь())) {
            double τ = т / 1000.0;
            double q = т / и.жизнь();
            double x = this.пкс(cx + и.x0() + и.vx() * τ);
            double y = this.пкс(cy + и.y0() + и.vy() * τ + 450.0 * τ * τ);
            double а = q < 0.7 ? 1.0 : Math.max(0.0, 1.0 - (q - 0.7) / 0.3);
            заливка(g, x, y, x + и.р(), y + и.р(), сАльфой(и.цв(), а));
         }
      }

      this.безНожниц(g);
   }

   private static MineScreen.Место[] местаФонарей(double X, double Y, double w, double h) {
      MineScreen.Место[] все = new MineScreen.Место[4];
      int пол = 3;
      if (w >= 104.0 && h >= 64.0) {
         double пy = Y + 12.0 + 1.0 + 6.0;
         все[0] = new MineScreen.Место(X + 36.0, пy, 0, ЗВЕНЬЯ_ВЕРХ, 1, null, 0.0, 0.0);
         все[1] = new MineScreen.Место(X + w - 36.0, пy, 0, ЗВЕНЬЯ_ВЕРХ, 1, null, 0.0, 0.0);
      }

      double sy = Y + 12.0 + 40.0 + Math.floor((h - 24.0 - 40.0) / 2.0) - пол;
      if (sy > Y + 30.0 && sy + 50.0 < Y + h - 30.0) {
         int цепь = 12;
         все[2] = new MineScreen.Место(X + 12.0 + 7.0, sy + 7.0, цепь, ЗВЕНЬЯ_БОК, 2, КРЮК_Л, X + 12.0 - 1.0, sy);
         все[3] = new MineScreen.Место(X + w - 12.0 - 8.0, sy + 7.0, цепь, ЗВЕНЬЯ_БОК, 2, КРЮК_П, X + w - 12.0 - 10.0, sy);
      }

      return все;
   }

   private static double длина(MineScreen.Место м) {
      double s = 0.0;

      for (MineScreen.Звено з : м.звенья()) {
         s += з.L();
      }

      return s;
   }

   private static double[][] точкиФонаря(MineScreen.Место м, double[] углы) {
      int n = м.звенья().length;
      double[] xs = new double[n];
      double[] ys = new double[n];
      double x = м.px();
      double y = м.py();

      for (int k = 0; k < n; k++) {
         double а = углы != null ? углы[k] : 0.0;
         x += м.звенья()[k].L() * Math.sin(а);
         y += м.звенья()[k].L() * Math.cos(а);
         xs[k] = x;
         ys[k] = y;
      }

      return new double[][]{xs, ys};
   }

   private static double[] углыФонаря(MineScreen.Место м, MineScreen.Фонарь ф) {
      int n = м.звенья().length;
      double[] out = new double[n];
      double x = м.px();
      double y = м.py();

      for (int k = 0; k < n; k++) {
         out[k] = Math.atan2(ф.x[k] - x, ф.y[k] - y);
         x = ф.x[k];
         y = ф.y[k];
      }

      return out;
   }

   private static double[] стеклоФонаря(MineScreen.Место м, MineScreen.Фонарь ф) {
      double[][] т = ф != null && ф.x != null && ф.x.length == м.звенья().length ? точкиФонаря(м, углыФонаря(м, ф)) : точкиФонаря(м, null);
      int n = т[0].length;
      return new double[]{т[0][n - 1], т[1][n - 1]};
   }

   private double[] цельРуки(MineScreen.Место м, MineScreen.Фонарь ф) {
      double R = 0.0;

      for (int k = 0; k <= м.хватЗа(); k++) {
         R += м.звенья()[k].L();
      }

      double смX = ф.смещение ? ф.смX : 0.0;
      double смY = ф.смещение ? ф.смY : 0.0;
      double x = this.мышьX + 0.5 + смX - м.px();
      double y = this.мышьY + 0.5 + смY - м.py();
      double а = Math.max(-Math.PI * 5.0 / 9.0, Math.min(Math.PI * 5.0 / 9.0, Math.atan2(x, y)));
      double r = Math.max(3.0, Math.min(R - 0.05, Math.hypot(x, y)));
      return new double[]{м.px() + r * Math.sin(а), м.py() + r * Math.cos(а)};
   }

   private double[] окноСейчас(long now) {
      if (this.откр != -1L && this.откр != Long.MIN_VALUE) {
         double[] пол = размерОкна(now - this.откр);
         return new double[]{188.0 - пол[0], 125.0 - пол[1], 2.0 * пол[0], 2.0 * пол[1]};
      } else {
         return new double[]{0.0, 0.0, 376.0, 250.0};
      }
   }

   private void фонариШаг(long now) {
      double dt = this.фонариT < 0L ? 0.0 : Math.min((now - this.фонариT) / 1000.0, 0.03333333333333333);
      this.фонариT = now;
      double[] о = this.окноСейчас(now);
      MineScreen.Место[] места = местаФонарей(о[0], о[1], о[2], о[3]);

      for (int i = 0; i < 4; i++) {
         MineScreen.Место м = места[i];
         MineScreen.Фонарь ф = this.фонари[i];
         if (м == null) {
            ф.x = null;
         } else {
            MineScreen.Звено[] зв = м.звенья();
            int n = зв.length;
            int с = n - 1;
            double R = длина(м);
            boolean схвачен = this.хват == i;
            if (ф.x == null || ф.x.length != n) {
               double[][] т = точкиФонаря(м, null);
               ф.x = т[0];
               ф.y = т[1];
               ф.хп = (double[])т[0].clone();
               ф.уп = (double[])т[1].clone();
               ф.x0 = м.px();
               ф.y0 = м.py();
               ф.покой = true;
               ф.держали = false;
               ф.размах = 0.0;
               if (this.откр != -1L && м.крюк() != null) {
                  for (int k = 0; k < n; k++) {
                     double д = (ф.y[k] - м.py()) / R;
                     ф.хп[k] = ф.хп[k] + (i == 2 ? 1 : -1) * 0.8 * д * д;
                  }

                  ф.покой = false;
               }
            }

            if (!ф.покой || схвачен || м.px() != ф.x0 || м.py() != ф.y0) {
               double нос = 0.88;
               double dx = (м.px() - ф.x0) * нос;
               double dy = (м.py() - ф.y0) * нос;
               ф.x0 = м.px();
               ф.y0 = м.py();

               for (int k = 0; k < n; k++) {
                  ф.x[k] = ф.x[k] + dx;
                  ф.y[k] = ф.y[k] + dy;
                  ф.хп[k] = ф.хп[k] + dx;
                  ф.уп[k] = ф.уп[k] + dy;
               }

               if (dt > 0.0) {
                  if (ф.держали && !схвачен) {
                     double запас = Math.max(0.0, ф.y[с] - (м.py() + R * Math.cos(Math.PI * 2.0 / 3.0)));
                     double можно = dt * Math.sqrt(2000.0 * запас);
                     double v = Math.hypot(ф.x[с] - ф.хп[с], ф.y[с] - ф.уп[с]);
                     if (v > можно) {
                        double к = можно / v;

                        for (int k = 0; k < n; k++) {
                           ф.хп[k] = ф.x[k] - (ф.x[k] - ф.хп[k]) * к;
                           ф.уп[k] = ф.y[k] - (ф.y[k] - ф.уп[k]) * к;
                        }
                     }
                  }

                  double хвост = !схвачен && this.откр == -1L ? Math.max(0.0, 1.0 - ф.размах / 1.5) : 0.0;
                  double зат = Math.exp(-(1.4 + 7.0 * хвост) * dt);
                  double gg = 1000.0 * dt * dt;

                  for (int k = 0; k < n; k++) {
                     double vx = (ф.x[k] - ф.хп[k]) * зат;
                     double vy = (ф.y[k] - ф.уп[k]) * зат;
                     ф.хп[k] = ф.x[k];
                     ф.уп[k] = ф.y[k];
                     ф.x[k] = ф.x[k] + vx;
                     ф.y[k] = ф.y[k] + (vy + gg);
                  }

                  int h = м.хватЗа();
                  if (схвачен && !ф.держали) {
                     double[][] по = точкиФонаря(м, углыФонаря(м, ф));
                     ф.смещение = h != n - 1;
                     if (ф.смещение) {
                        ф.смX = по[0][h] - this.мышьX - 0.5;
                        ф.смY = по[1][h] - this.мышьY - 0.5;
                     }
                  }

                  if (схвачен) {
                     double[] р = this.цельРуки(м, ф);
                     ф.x[h] = р[0];
                     ф.y[h] = р[1];
                  }

                  double[] обр = new double[n];

                  for (int k = 0; k < n; k++) {
                     обр[k] = схвачен && k == h ? 0.0 : 1.0 / зв[k].m();
                  }

                  for (int проход = 0; проход < 12; проход++) {
                     for (int j = 0; j < n; j++) {
                        int k = проход % 2 == 1 ? n - 1 - j : j;
                        double ax = k > 0 ? ф.x[k - 1] : м.px();
                        double ay = k > 0 ? ф.y[k - 1] : м.py();
                        double wa = k > 0 ? обр[k - 1] : 0.0;
                        double wb = обр[k];
                        if (wa + wb != 0.0) {
                           double ex = ф.x[k] - ax;
                           double ey = ф.y[k] - ay;
                           double d = Math.hypot(ex, ey);
                           if (d == 0.0) {
                              d = 1.0E-6;
                           }

                           double разн = (d - зв[k].L()) / d / (wa + wb);
                           if (k > 0) {
                              ф.x[k - 1] = ф.x[k - 1] + ex * разн * wa;
                              ф.y[k - 1] = ф.y[k - 1] + ey * разн * wa;
                           }

                           ф.x[k] = ф.x[k] - ex * разн * wb;
                           ф.y[k] = ф.y[k] - ey * разн * wb;
                        }
                     }
                  }
               }

               double[][] т = точкиФонаря(м, null);
               double[][] по = точкиФонаря(м, углыФонаря(м, ф));
               double откл = 0.0;
               double скор = 0.0;

               for (int k = 0; k < n; k++) {
                  откл = Math.max(откл, Math.hypot(по[0][k] - т[0][k], по[1][k] - т[1][k]));
                  скор = Math.max(скор, Math.hypot(ф.x[k] - ф.хп[k], ф.y[k] - ф.уп[k]));
               }

               ф.держали = схвачен;
               if (!схвачен && откл < 0.1 && скор < 0.02) {
                  ф.x = т[0];
                  ф.y = т[1];
                  ф.хп = (double[])т[0].clone();
                  ф.уп = (double[])т[1].clone();
                  ф.покой = true;
                  ф.размах = 0.0;
               } else {
                  ф.покой = false;
                  if (dt > 0.0) {
                     double v = Math.hypot(ф.x[с] - ф.хп[с], ф.y[с] - ф.уп[с]) / dt;
                     double H = Math.max(0.0, т[1][с] - ф.y[с]) + v * v / 2000.0;
                     ф.размах = Math.sqrt(2.0 * R * H);
                  }
               }
            }
         }
      }
   }

   private void рисоватьФонари(GuiGraphicsExtractor g, double X, double Y, double w, double h) {
      MineScreen.Место[] места = местаФонарей(X, Y, w, h);

      for (int i = 0; i < 4; i++) {
         MineScreen.Место м = места[i];
         if (м != null) {
            double[] с = стеклоФонаря(м, this.фонари[i]);
            свет(g, СВЕТ, с[0] - 26.0, с[1] - 26.0, с[0] + 26.0, с[1] + 26.0);
            свет(g, ЯДРО, с[0] - 9.0, с[1] - 9.0, с[0] + 9.0, с[1] + 9.0);
         }
      }

      Matrix3x2fStack pose = g.pose();

      for (int ix = 0; ix < 4; ix++) {
         MineScreen.Место м = места[ix];
         if (м != null) {
            MineScreen.Фонарь ф = this.фонари[ix];
            if (м.крюк() != null) {
               целиком(g, м.крюк(), this.пкс(м.кx()), this.пкс(м.кy()), 11, 8);
            }

            if (ф.x != null && !ф.покой && ф.x.length == м.звенья().length) {
               double[] углы = углыФонаря(м, ф);
               double x = м.px();
               double y = м.py();

               for (int k = 0; k < м.звенья().length; k++) {
                  MineScreen.Звено з = м.звенья()[k];
                  pose.pushMatrix();
                  pose.translate((float)(x), (float)(y));
                  pose.rotate((float)(-углы[k]));
                  картинка(g, з.tex(), з.ox(), з.oy(), з.w(), з.h(), 0, 0, з.w(), з.h(), з.w(), з.h());
                  pose.popMatrix();
                  x += з.L() * Math.sin(углы[k]);
                  y += з.L() * Math.cos(углы[k]);
               }
            } else {
               if (м.цепь() > 0) {
                  целиком(g, ЦЕПЬ, this.пкс(м.px() - 3.0), this.пкс(м.py()), 6, 12);
               }

               целиком(g, ФОНАРЬ, this.пкс(м.px() - 16.0), this.пкс(м.py() + м.цепь() - 2.0), 32, 32);
            }
         }
      }
   }

   private int фонарьПодМышью() {
      if (this.откр == -1L && this.отпир == null) {
         MineScreen.Место[] места = местаФонарей(0.0, 0.0, 376.0, 250.0);

         for (int i = 0; i < 4; i++) {
            MineScreen.Место м = места[i];
            if (м != null) {
               double[] с = стеклоФонаря(м, this.фонари[i]);
               if (Math.hypot(this.мышьX + 0.5 - с[0], this.мышьY + 0.5 - с[1]) <= 11.0) {
                  return i;
               }
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   private List<String> перенос(String текст) {
      List<String> вышло = new ArrayList<>();
      String т = "";

      for (String слово : текст.split(" ")) {
         String н = т.isEmpty() ? слово : т + " " + слово;
         if (!т.isEmpty() && this.font.width(н) > 190) {
            вышло.add(т);
            т = слово;
         } else {
            т = н;
         }
      }

      if (!т.isEmpty()) {
         вышло.add(т);
      }

      return вышло;
   }

   private List<FightScreen.Строка> строки(MineScreen.Узел n) {
      List<FightScreen.Строка> стр = new ArrayList<>();
      стр.add(new FightScreen.Строка(n.имя(), 16777215));

      for (String s : this.перенос(n.шутка())) {
         стр.add(new FightScreen.Строка(s, 11184810));
      }

      for (String s : this.перенос(n.даёт())) {
         стр.add(new FightScreen.Строка(s, 5636095));
      }

      if ("\u0441\u0430\u043c".equals(n.id())) {
         стр.add(
            new FightScreen.Строка(
               "\u041f\u043e\u043a\u0430 \u043e\u0447\u0435\u043d\u044c \u0437\u0430\u0431\u0430\u0433\u043e\u0432\u0430\u043d\u043e", 16733525
            )
         );
      }

      MineScreen.Вид в = this.вид(n);
      if (в != MineScreen.Вид.ЕСТЬ && (this.взятие == null || this.взятие.n != n)) {
         if (кирка(n)) {
            стр.add(
               new FightScreen.Строка(
                  "\u041e\u0442\u043a\u0440\u043e\u0435\u0442\u0441\u044f \u0441\u0430\u043c\u0430, \u0432 \u0448\u0430\u0445\u0442\u0435 \u0441 \u0442\u043e\u0431\u043e\u0439",
                  9079434
               )
            );
         } else if (MineProgress.скоро(n.id())) {
            стр.add(new FightScreen.Строка("\u0421\u043a\u043e\u0440\u043e", 9079434));
         } else if (в == MineScreen.Вид.МОЖНО) {
            FightScreen.Строка s = new FightScreen.Строка(
               "\u041c\u043e\u0436\u043d\u043e \u0432\u0437\u044f\u0442\u044c \u2014 \u043d\u0443\u0436\u043d\u043e \u043e\u0447\u043a\u043e", 16755200
            );
            s.хвост = "\u0442\u0432\u043e\u0435";
            s.хвост2 = ". \u041d\u0430\u0433\u0438\u0431\u0430\u0439\u0441\u044f";
            стр.add(s);
         } else {
            if (this.заСтенкой(n.ст())) {
               стр.add(new FightScreen.Строка("\u041e\u0442\u043a\u0440\u043e\u0435\u0442\u0441\u044f \u043f\u043e\u0437\u0436\u0435", 9079434));
            }

            MineScreen.Узел п = предыдущий(n);
            if (п != null && !MineProgress.взят(п.id())) {
               стр.add(
                  new FightScreen.Строка(
                     "\u0422\u0440\u0435\u0431\u0443\u0435\u0442\u0441\u044f \u043d\u0430\u0432\u044b\u043a: \u00ab" + п.имя() + "\u00bb", 9079434
                  )
               );
            }
         }
      } else {
         стр.add(new FightScreen.Строка("\u0412\u0437\u044f\u0442\u043e", 5635925));
      }

      return стр;
   }

   private int ширина(FightScreen.Строка s) {
      int w = this.font.width(s.t);
      if (s.хвост != null && s.шире > 0.0) {
         w += (int)Math.round((4 + this.font.width(s.хвост)) * s.шире);
      }

      if (s.хвост2 != null && s.шире2 > 0.0) {
         w += (int)Math.round((this.font.width(s.хвост2) + 4 + FightScreen.КАРТИНКА_Ш) * s.шире2);
      }

      return w;
   }

   private void подсказка(GuiGraphicsExtractor g, MineScreen.Узел n, long now, float справа, float сверху) {
      List<FightScreen.Строка> строки = this.строки(n);
      double τ = this.подсказкаС < 0L ? -1.0 : now - this.подсказкаС - 6000.0;

      for (FightScreen.Строка s : строки) {
         if (s.хвост != null) {
            s.шире = зажать(τ / 300.0, 0.0, 1.0);
            s.хвостА = плавно(зажать((τ - 300.0) / 2500.0, 0.0, 1.0));
            double τ2 = τ - 7800.0;
            s.шире2 = зажать(τ2 / 300.0, 0.0, 1.0);
            s.хвост2А = плавно(зажать((τ2 - 300.0) / 2500.0, 0.0, 1.0));
         }
      }

      int w = 0;

      for (FightScreen.Строка sx : строки) {
         w = Math.max(w, this.ширина(sx));
      }

      int h = строки.size() == 1 ? 8 : строки.size() * 10;
      int cx = (int)n.cx();
      int cy = (int)n.cy();
      boolean вниз = cy - 12 - h - 4 < сверху + 4.0F;
      int ay = вниз ? cy + 12 : cy - 12;
      boolean вправо = cx + 12 + w + 8 <= справа;
      int ox = вправо ? cx + 12 : cx - 12;
      int x = вправо ? ox + 4 : ox - w - 4;
      int y = вниз ? ay + 4 : ay - h - 4;
      double p = Math.min(1.0, (now - this.подсказкаС) / 160.0);
      double м = Math.max(0.0, сПерелётом(p));
      if (!(м <= 0.01)) {
         Matrix3x2fStack pose = g.pose();
         pose.pushMatrix();
         pose.translate((float)ox, (float)ay);
         pose.scale((float)м, (float)м);
         pose.translate((float)(-ox), (float)(-ay));
         TooltipRenderUtil.extractTooltipBackground(g, x, y, w, h, null);
         int yy = y;

         for (int i = 0; i < строки.size(); i++) {
            FightScreen.Строка sx = строки.get(i);
            int c = 0xFF000000 | sx.c;
            this.текст(g, sx.t, x, yy, c, true);
            if (sx.хвост != null) {
               this.текст(g, sx.хвост, x + this.font.width(sx.t) + 4, yy, сАльфой(c, sx.хвостА), true);
            }

            if (sx.хвост2 != null && sx.хвост2А > 0.0) {
               int x2 = x + this.font.width(sx.t) + 4 + this.font.width(sx.хвост);
               this.текст(g, sx.хвост2, x2, yy, сАльфой(c, sx.хвост2А), true);
               цвет(1.0, 1.0, 1.0, sx.хвост2А);
               картинка(g, ТРОЛЛЬ, x2 + this.font.width(sx.хвост2) + 4, yy + 4 - 6.0, FightScreen.КАРТИНКА_Ш, 12.0, 0, 0, 68, 64, 68, 64);
               сброситьЦвет();
            }

            yy += 10 + (i == 0 ? 2 : 0);
         }

         pose.popMatrix();
      }
   }

   static {
      for (int i = 0; i < 4; i++) {
         ОСКОЛКИ_СТЕНОК.add(осколки(4, 7 + 13 * i));
         ОСКОЛКИ_УЗЛА.add(осколки(2, 101 + 17 * i));
      }

      ЗВЕНЬЯ_ВЕРХ = new MineScreen.Звено[]{new MineScreen.Звено(8.0, 1.0, РУЧКА, 32, 10, -16, -2), new MineScreen.Звено(10.0, 4.0, КОРПУС, 32, 22, -16, 0)};
      ЗВЕНЬЯ_БОК = new MineScreen.Звено[]{
         new MineScreen.Звено(8.0, 1.0, ЗВЕНО, 6, 8, -3, 0),
         new MineScreen.Звено(4.0, 1.0, РЕБРО, 6, 4, -3, 0),
         new MineScreen.Звено(8.0, 1.0, РУЧКА, 32, 10, -16, -2),
         new MineScreen.Звено(10.0, 2.0, КОРПУС, 32, 22, -16, 0)
      };
   }

   @Environment(EnvType.CLIENT)
   record Веер(String значок, float угол) {
   }

   @Environment(EnvType.CLIENT)
   private static final class Взятие {
      final MineScreen.Узел n;
      final long t0;
      boolean вспыхнул;
      final Set<String> было = new HashSet<>();
      final List<MineScreen.Искра> искры;

      Взятие(MineScreen.Узел n, long t0) {
         this.n = n;
         this.t0 = t0;
         this.искры = MineScreen.искры(n);
      }
   }

   @Environment(EnvType.CLIENT)
   static enum Вид {
      ЕСТЬ,
      МОЖНО,
      НЕТ;
   }

   @Environment(EnvType.CLIENT)
   private record Звено(double L, double m, Identifier tex, int w, int h, int ox, int oy) {
   }

   @Environment(EnvType.CLIENT)
   private record Искра(double x0, double y0, double vx, double vy, double жизнь, int р, int цв) {
   }

   @Environment(EnvType.CLIENT)
   private record Ломается(MineScreen.Узел n, double t) {
   }

   @Environment(EnvType.CLIENT)
   private record Место(double px, double py, int цепь, MineScreen.Звено[] звенья, int хватЗа, Identifier крюк, double кx, double кy) {
   }

   @Environment(EnvType.CLIENT)
   private record Осколок(int u, int v, double x0, double y0, double vx, double vy) {
   }

   @Environment(EnvType.CLIENT)
   private static final class Отпир {
      final int с;
      final List<MineScreen.Ломается> ломаются;
      long t0 = -1L;
      final Set<String> было = new HashSet<>();

      Отпир(int с, List<MineScreen.Ломается> ломаются) {
         this.с = с;
         this.ломаются = ломаются;
      }
   }

   @Environment(EnvType.CLIENT)
   private record Связь(MineScreen.Узел a, MineScreen.Узел b, List<int[]> точки) {
   }

   @Environment(EnvType.CLIENT)
   record Узел(
      String id,
      int ряд,
      int ст,
      String значок,
      int sx,
      int sy,
      float рукX,
      float рукY,
      List<MineScreen.Веер> веер,
      String нужен,
      String имя,
      String шутка,
      String даёт
   ) {
      float cx() {
         return 13 + this.ст * 70 - 35.0F;
      }

      float cy() {
         return 75.0F + this.ряд * 46;
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Фонарь {
      double[] x;
      double[] y;
      double[] хп;
      double[] уп;
      double x0;
      double y0;
      double размах;
      double смX;
      double смY;
      boolean покой = true;
      boolean держали;
      boolean смещение;
   }

   @Environment(EnvType.CLIENT)
   private static final class Ход {
      int цель;
      double от;
      double v;
      long t0;
      boolean идёт;
   }
}
