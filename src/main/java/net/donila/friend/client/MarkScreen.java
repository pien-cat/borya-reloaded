package net.donila.friend.client;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.debug.Отметка;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.client.input.KeyEvent;

@Environment(EnvType.CLIENT)
public final class MarkScreen extends Screen {
   private static final int ШИРИНА = 360;
   private static final int ВЫСОТА = 80;
   private final int номер;
   private MultiLineEditBox поле;
   private String набрано = "";

   private MarkScreen(int номер) {
      super(Component.translatable("mcfriend.mark.title"));
      this.номер = номер;
   }

   public static void открыть(Minecraft игра) {
      int номер = Отметка.следующая();
      McFriend.LOGGER
         .info(
            "\u041e\u0422\u041c\u0415\u0422\u041a\u0410 {} | ==== \u043d\u0430\u0436\u0430\u043b \u043a\u043b\u0430\u0432\u0438\u0448\u0443, {} ====",
            номер,
            игра.getFps() + " fps"
         );
      IntegratedServer сервер = игра.getSingleplayerServer();
      if (сервер != null) {
         сервер.execute(() -> Отметка.снимок(сервер, номер));
      }

      игра.gui.setScreen(new MarkScreen(номер));
   }

   @Override
   protected void init() {
      if (this.поле != null) {
         this.набрано = this.поле.getValue();
      }

      int ширина = Math.min(360, this.width - 40);
      int слева = (this.width - ширина) / 2;
      int сверху = this.height / 2 - 40;
      this.поле = MultiLineEditBox.builder().setX(слева).setY(сверху).setPlaceholder(Component.empty()).build(this.font, ширина, 80, this.title);
      this.поле.setCharacterLimit(2000);
      this.поле.setValue(this.набрано);
      this.addRenderableWidget(this.поле);
      this.setInitialFocus(this.поле);
      if (Отчёт.можно()) {
         // две кнопки: отправить разработчику и просто сохранить в лог
         Button отправить = Button.builder(Component.translatable("mcfriend.mark.send"), кнопка -> {
            this.отправить = true;
            this.onClose();
         }).bounds(this.width / 2 - 124, сверху + 80 + 8, 120, 20).build();
         отправить.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("mcfriend.mark.send_hint")));
         this.addRenderableWidget(отправить);
         this.addRenderableWidget(
            Button.builder(Component.translatable("mcfriend.mark.save"), кнопка -> this.onClose()).bounds(this.width / 2 + 4, сверху + 80 + 8, 120, 20).build()
         );
      } else {
         this.addRenderableWidget(
            Button.builder(Component.translatable("mcfriend.mark.save"), кнопка -> this.onClose()).bounds(this.width / 2 - 60, сверху + 80 + 8, 120, 20).build()
         );
      }
   }

   private boolean отправить;

   @Override
   public boolean keyPressed(KeyEvent событие) {
      int клавиша = событие.key();
      int код = событие.keycode();
      int моды = событие.modifiers();
      if (событие.isConfirmation() && !событие.hasShiftDown()) {
         this.onClose();
         return true;
      } else {
         return super.keyPressed(событие);
      }
   }

   @Override
   public void onClose() {
      Отметка.текст(this.номер, this.поле.getValue());
      if (this.minecraft != null && this.minecraft.player != null) {
         this.minecraft.player.sendSystemMessage(Component.translatable("mcfriend.mark.saved", this.номер));
      }

      if (this.отправить) {
         this.отправить = false;
         Отчёт.отправить(this.номер, this.поле.getValue());
      }

      super.onClose();
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor холст, int x, int y, float доля) {
      super.extractRenderState(холст, x, y, доля);
      int сверху = this.поле.getY();
      List<FormattedCharSequence> строки = this.font.split(Component.translatable("mcfriend.mark.hint"), Math.min(360, this.width - 40));
      int где = сверху - 8 - строки.size() * (9 + 1);
      холст.centeredText(this.font, this.title, this.width / 2, где - 9 - 6, net.donila.friend.client.Кисть.непрозр(16777215));

      for (FormattedCharSequence строка : строки) {
         холст.centeredText(this.font, строка, this.width / 2, где, net.donila.friend.client.Кисть.непрозр(12632256));
         где += 9 + 1;
      }
   }
}
