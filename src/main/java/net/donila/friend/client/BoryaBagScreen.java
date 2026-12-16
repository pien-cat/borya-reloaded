package net.donila.friend.client;

import net.donila.friend.entity.BoryaBag;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

@Environment(EnvType.CLIENT)
public final class BoryaBagScreen extends AbstractContainerScreen<BoryaBag> {
   private static final Identifier СУНДУК = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
   private static final String ПОДПИСЬ = "\u0432 \u0440\u0443\u043a\u0435";
   private static final String БРОНЯ = "\u0431\u0440\u043e\u043d\u044f";
   private static final int ВЛЕВО = 12;
   private static final int ВВЕРХ = 18;
   private static final int ВПРАВО = 28;
   private static final int ВНИЗ = 107;

   public BoryaBagScreen(BoryaBag menu, Inventory твой, Component title) {
      super(menu, твой, title, 176, 204);
      this.inventoryLabelY = this.imageHeight - 94;
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      super.extractBackground(g, mouseX, mouseY, partialTick);
      int x = (this.width - this.imageWidth) / 2;
      int y = (this.height - this.imageHeight) / 2;
      int рядов = 5;
      Кисть.картинка(g, СУНДУК, x, y, 0, 0, this.imageWidth, рядов * 18 + 17, 256, 256);
      Кисть.картинка(g, СУНДУК, x, y + рядов * 18 + 17, 0, 126, this.imageWidth, 96, 256, 256);
      g.fill(x + 7 + 144, y + 17 + 54, x + 7 + 162, y + 17 + 72, -3750202);
      int sx = x + -30;
      int sy = y + 18;
      int л = sx - 12;
      int в = sy - 18;
      int п = sx + 28;
      int н = sy + 107;
      g.fill(л, в, п, н, -16777216);
      g.fill(л + 1, в + 1, п - 1, н - 1, -3750202);
      g.fill(л + 1, в + 1, п - 2, в + 2, -1);
      g.fill(л + 1, в + 1, л + 2, н - 2, -1);
      g.fill(л + 2, н - 2, п - 1, н - 1, -11184811);
      g.fill(п - 2, в + 2, п - 1, н - 1, -11184811);
      Кисть.картинка(g, СУНДУК, sx - 1, sy - 1, 7, 17, 18, 18, 256, 256);

      for (int i = 0; i < 4; i++) {
         Кисть.картинка(g, СУНДУК, sx - 1, y + 48 + i * 18 - 1, 7, 17, 18, 18, 256, 256);
      }
   }

   @Override
   protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
      super.extractLabels(g, mouseX, mouseY);
      int ширина = this.font.width("\u0432 \u0440\u0443\u043a\u0435");
      g.text(this.font, "\u0432 \u0440\u0443\u043a\u0435", -22 - ширина / 2, 7, net.donila.friend.client.Кисть.непрозр(-12566464), false);
      ширина = this.font.width("\u0431\u0440\u043e\u043d\u044f");
      g.text(this.font, "\u0431\u0440\u043e\u043d\u044f", -22 - ширина / 2, 38, net.donila.friend.client.Кисть.непрозр(-12566464), false);
   }

   @Override
   protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop) {
      int sx = guiLeft + -30;
      int sy = guiTop + 18;
      boolean наПлашке = mouseX >= sx - 12 && mouseX < sx + 28 && mouseY >= sy - 18 && mouseY < sy + 107;
      return !наПлашке && super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop);
   }
}
