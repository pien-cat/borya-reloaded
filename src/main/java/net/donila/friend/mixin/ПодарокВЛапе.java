package net.donila.friend.mixin;

import net.donila.friend.port.Порт26;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Получил;
import net.donila.friend.task.ДоПодарка;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Получил.begin кладёт в левую лапу копию подарка, не запомнив, что там было (например, щит);
 * end убирает только инструменты, и прежний предмет пропадал. Запоминаем и возвращаем его.
 * Сохранение во время показа пишет прежний предмет (см. СохранениеПоказа), а не копию подарка.
 */
@Mixin(value = Получил.class, remap = false)
public abstract class ПодарокВЛапе implements ДоПодарка {
    @Unique private ItemStack mcfriend$было;

    @Inject(method = "begin", at = @At("HEAD"), remap = false)
    private void запомнить(BoryaEntity who, CallbackInfo ci) {
        this.mcfriend$было = who.getOffhandItem().copy();
    }

    @Inject(method = "end", at = @At("RETURN"), remap = false)
    private void вернуть(BoryaEntity who, CallbackInfo ci) {
        ItemStack было = this.mcfriend$было;
        this.mcfriend$было = null;
        if (было == null || было.isEmpty()) return;
        ItemStack сейчас = who.getOffhandItem();
        if (сейчас.isEmpty()) {
            who.setItemSlot(EquipmentSlot.OFFHAND, было);
            who.setDropChance(EquipmentSlot.OFFHAND, 0.085f);
        } else if (!ItemStack.isSameItemSameComponents(сейчас, было)) {
            // лапа занята другим (подарок, который не убирается): прежний предмет — в мешок, остаток — на землю
            ItemStack остаток = who.stow(было);
            if (!остаток.isEmpty()) Порт26.spawnAtLocation(who, остаток);
        }
    }

    @Override
    public ItemStack mcfriend$былоВЛевой() {
        return this.mcfriend$было;
    }
}
