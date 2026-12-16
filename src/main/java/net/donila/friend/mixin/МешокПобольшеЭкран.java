package net.donila.friend.mixin;

import net.donila.friend.client.BoryaBagScreen;
import net.donila.friend.entity.ЯчейкаПобольше;
import net.minecraft.world.inventory.Slot;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.donila.friend.client.Кисть;

/**
 * «Мешок побольше» (borya.мешок2), окно мешка Бори: справа плашка «ещё» с сеткой 3×3 под 9 новых ячеек.
 * Плашка видна, когда новые ячейки видны (узел взят или в них что-то лежит); щелчок по плашке — не «мимо окна».
 */
@Mixin(value = BoryaBagScreen.class, remap = false)
public abstract class МешокПобольшеЭкран {
    private static final Identifier СУНДУК = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final String ЕЩЁ = "ещё";
    private static final int Л = ЯчейкаПобольше.X - 8;
    private static final int П = ЯчейкаПобольше.X + 3 * 18 + 6;
    private static final int В = 0;
    private static final int Н = ЯчейкаПобольше.Y + 3 * 18 + 7;

    private boolean видно() {
        for (Slot я : ((AbstractContainerScreen<?>) (Object) this).getMenu().slots) {
            if (я instanceof ЯчейкаПобольше && я.isActive()) return true;
        }
        return false;
    }

    private int x() {
        return (((Screen) (Object) this).width - 176) / 2;
    }

    private int y() {
        return (((Screen) (Object) this).height - 204) / 2;
    }

    // 26.3: renderBg → extractBackground(g, mouseX, mouseY, partialTick)
    @Inject(method = "extractBackground", at = @At("TAIL"), remap = false, require = 1)
    private void плашка(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!this.видно()) return;
        int x = this.x(), y = this.y();
        int л = x + Л, в = y + В, п = x + П, н = y + Н;
        g.fill(л, в, п, н, -16777216);
        g.fill(л + 1, в + 1, п - 1, н - 1, -3750202);
        g.fill(л + 1, в + 1, п - 2, в + 2, -1);
        g.fill(л + 1, в + 1, л + 2, н - 2, -1);
        g.fill(л + 2, н - 2, п - 1, н - 1, -11184811);
        g.fill(п - 2, в + 2, п - 1, н - 1, -11184811);
        for (int i = 0; i < 9; ++i) {
            Кисть.картинка(g, СУНДУК, x + ЯчейкаПобольше.X + (i % 3) * 18 - 1, y + ЯчейкаПобольше.Y + (i / 3) * 18 - 1, 7, 17, 18, 18, 256, 256);
        }
    }

    @Inject(method = "extractLabels", at = @At("TAIL"), remap = false, require = 1)
    private void подпись(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        if (!this.видно()) return;
        var шрифт = Minecraft.getInstance().font;
        int ширина = шрифт.width(ЕЩЁ);
        g.text(шрифт, ЕЩЁ, (Л + П) / 2 - ширина / 2, 7, net.donila.friend.client.Кисть.непрозр(-12566464), false);
    }

    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void наПлашке(double mouseX, double mouseY, int guiLeft, int guiTop, CallbackInfoReturnable<Boolean> cir) {
        if (!this.видно()) return;
        if (mouseX >= guiLeft + Л && mouseX < guiLeft + П && mouseY >= guiTop + В && mouseY < guiTop + Н) cir.setReturnValue(false);
    }
}
