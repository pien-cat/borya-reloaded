package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.entity.ЯчейкаПобольше;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Мешок побольше» (borya.мешок2): в окне мешка Бори ещё 9 ячеек (мешок 44–52) — справа, сеткой 3×3.
 * Добавляются в конец окна (после твоего инвентаря), чтобы номера старых ячеек окна не съехали.
 * Shift+щелчок по ним (творческий) — в твой инвентарь. В выживании щелчок — просьба, как по общему мешку (МешокПросьба).
 */
@Mixin(value = BoryaBag.class, remap = false)
public abstract class МешокПобольшеОкно extends AbstractContainerMenu {
    protected МешокПобольшеОкно(MenuType<?> тип, int id) {
        super(тип, id);
    }

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/Container;Lnet/minecraft/world/Container;Lnet/minecraft/world/Container;Lnet/donila/friend/entity/BoryaEntity;)V", at = @At("TAIL"), remap = false, require = 1)
    private void ещё9(int id, Inventory твой, Container мешок, Container рука, Container броня, BoryaEntity боря, CallbackInfo ci) {
        if (мешок.getContainerSize() < МешокБори.ВСЕГО) return;
        for (int i = 0; i < МешокБори.ДОП; ++i) {
            this.addSlot(new ЯчейкаПобольше(мешок, МешокБори.ДОП_С + i, ЯчейкаПобольше.X + (i % 3) * 18, ЯчейкаПобольше.Y + (i / 3) * 18));
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void вТвойИнвентарь(Player игрок, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (index < 0 || index >= this.slots.size()) return;
        Slot место = this.slots.get(index);
        if (!(место instanceof ЯчейкаПобольше) || !место.hasItem()) return;
        ItemStack s = место.getItem();
        ItemStack было = s.copy();
        if (!this.moveItemStackTo(s, BoryaBag.БОРИНЫХ, BoryaBag.БОРИНЫХ + 36, true)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        if (s.isEmpty()) место.setByPlayer(ItemStack.EMPTY); else место.setChanged();
        cir.setReturnValue(было);
    }
}
