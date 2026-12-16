package net.donila.friend.mixin;

import net.donila.friend.client.ОбращениеЭкран;
import net.donila.friend.client.okno.ОкноБориScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Окно Бори (H): в левом верхнем углу экрана кнопка «Настройки» — открывает «Настройки Бори» (там же обращение).
 * Окно рисует себя само и super.render не зовёт, поэтому кнопку рисуем здесь; клики до неё доходят через
 * super.mouseClicked. После смены размера окна Screen.init чистит детей — кнопку добавляем заново.
 */
@Mixin(value = ОкноБориScreen.class, remap = false)
public abstract class ОбращениеВОкне extends Screen {
    @Shadow private long закр;
    @Unique private Button mcfriend$обращение;

    protected ОбращениеВОкне(Component заголовок) {
        super(заголовок);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"), remap = false)
    private void кнопка(GuiGraphicsExtractor g, int mouseX, int mouseY, float доля, CallbackInfo ci) {
        if (this.закр >= 0L) return;
        if (this.mcfriend$обращение == null || !this.children().contains(this.mcfriend$обращение)) {
            this.mcfriend$обращение = Button.builder(Component.literal("Настройки (J)"), b -> net.donila.friend.client.НастройкиЭкран.открыть())
                    .bounds(4, 4, 96, 16).build();
            this.addRenderableWidget(this.mcfriend$обращение);
        }
        this.mcfriend$обращение.extractRenderState(g, mouseX, mouseY, доля);
    }
}
