package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.drop.Drops;
import net.donila.friend.task.Извинения;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Карточка 293: цветок или вкусное, брошенные злому Боре, — извинение; поклон (3 приседания) — тоже.
 * Подарок проверяется после подбора (RETURN «взял»), чтобы цветок не завёл свою фразу поверх.
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class ИзвиненияПодарком {
    @Inject(method = "/^\\u0432\\u0437\\u044f\\u043b$/", at = @At("RETURN"), remap = false)
    private void извинениеПодарком(Drops.Taken взято, CallbackInfo ci) {
        Извинения.подарок((BoryaEntity)(Object)this, взято);
    }

    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private void извинениеПоклоном(CallbackInfo ci) {
        Извинения.тик((BoryaEntity)(Object)this);
    }
}
