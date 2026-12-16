package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.БойУзлы;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Новые узлы боя и шахты (11.12): раз в секунду — «Стойкость», «Факелы» и подключение событий БойУзлы/ШахтаУзлы. */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class БойУзлыБори {
    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private void бойУзлы(CallbackInfo ci) {
        BoryaEntity б = (BoryaEntity)(Object)this;
        if (б.tickCount % 20 != 11 || б.level().isClientSide()) return;
        БойУзлы.тик(б);
        net.donila.friend.task.ШахтаУзлы.тик(б);
    }
}
