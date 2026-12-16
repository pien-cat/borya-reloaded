package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.МешокНараспашку;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * «Мешок нараспашку», выживание: щелчок по вещи Бори — просьба (отдаст или откажет),
 * положить в мешок через окно нельзя (подарки — бросать), двойной щелчок не сгребает его вещи.
 * Творческий режим не трогается.
 */
@Mixin(value = AbstractContainerMenu.class, remap = false)
public abstract class МешокПросьба {
    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true, remap = false)
    private void просьба(int ячейка, int кнопка, ContainerInput как, Player игрок, CallbackInfo ci) {
        if (!((Object)this instanceof BoryaBag окно) || игрок.getAbilities().instabuild) return;
        if (как == ContainerInput.PICKUP_ALL) { // PICKUP_ALL
            ci.cancel();
            return;
        }
        boolean доп = ячейка >= BoryaBag.БОРИНЫХ && ячейка < окно.slots.size()
                && net.donila.friend.entity.ЯчейкаПобольше.вМешке(окно.getSlot(ячейка)) >= 0; // «Мешок побольше»
        if (ячейка >= BoryaBag.БОРИНЫХ && !доп) {
            if (как == ContainerInput.QUICK_MOVE) ci.cancel(); // QUICK_MOVE из своего — в мешок нельзя
            return;
        }
        if (ячейка < 0) return;
        boolean кладёт = как == ContainerInput.SWAP && (кнопка == 40 || кнопка >= 0 && кнопка < 9)
                && !игрок.getInventory().getItem(кнопка).isEmpty(); // SWAP с цифры
        МешокНараспашку.щелчок(окно, ячейка, игрок, кладёт);
        ci.cancel();
    }
}
