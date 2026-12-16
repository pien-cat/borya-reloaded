package net.donila.friend.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Environment(EnvType.CLIENT)
@Mixin({Hud.class}) // 26.3: поля переехали из Gui в Hud
public interface GuiTexts {
   @Accessor("toolHighlightTimer")
   int mcfriend$таймерИмени();

   @Accessor("lastToolHighlight")
   ItemStack mcfriend$предметИмени();

   @Accessor("overlayMessageTime")
   int mcfriend$таймерСтроки();
}
