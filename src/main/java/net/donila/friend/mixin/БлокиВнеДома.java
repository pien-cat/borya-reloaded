package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.НастройкиБори;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Ставить блоки по пути» в «Настройках Бори». В бете Боря без просьбы кладёт столбы и мосты сам (WalkerEntity.стелитьВообще:
 * не по просьбе — да, по просьбе — как в конфиге мода, Settings.lay). «Выкл» — без просьбы не кладёт; просьбы не трогаем.
 * В доме он и так не кладёт (ДомНеКопать). Факелы, кровать, печь, грядки — не путь.
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class БлокиВнеДома {
    @Inject(method = "/^\\u0441\\u0442\\u0435\\u043b\\u0438\\u0442\\u044c\\u0412\\u043e\\u043e\\u0431\\u0449\\u0435$/", at = @At("RETURN"), cancellable = true, remap = false, require = 1)
    private void поНастройке(CallbackInfoReturnable<Boolean> cir) {
        BoryaEntity who = (BoryaEntity)(Object)this;
        if (who.ordered() || who.level().isClientSide()) return;
        int з = НастройкиБори.у(who, НастройкиБори.БЛОКИ);
        if (з == 0) cir.setReturnValue(false);
    }
}
