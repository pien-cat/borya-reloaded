package net.donila.friend.mixin;

import java.util.Map;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.НастройкиБори;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.talk.Remark;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Как часто болтает» из «Настроек Бори»: реже — необязательные реплики (Remark.сказать, кроме срочных и боевых)
 * через одну; мысли вслух без дела — см. БолтаетМысли. Обычно и чаще — реплики как в бете.
 */
@Mixin(value = Remark.class, remap = false)
public abstract class БолтаетРеже {
    @Shadow @Final private static Set<Identifier> СРОЧНО;
    @Shadow @Final private static Set<Identifier> ДРАКА;
    @Shadow @Final private static Set<Identifier> В_БОЮ;

    private static int пропуск;

    @Inject(method = "/^\\u0441\\u043a\\u0430\\u0437\\u0430\\u0442\\u044c$/ desc=/^\\(Lnet\\/donila\\/friend\\/entity\\/BoryaEntity;Lnet\\/minecraft\\/resources\\/Identifier;Ljava\\/lang\\/Object;Ljava\\/util\\/Set;Ljava\\/util\\/Set;Ljava\\/util\\/Map;Ljava\\/lang\\/String;Ljava\\/lang\\/String;\\)Z$/",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void реже(BoryaEntity who, Identifier id, Object на, Set<String> a, Set<String> b, Map<String, String> c, String d, String e, CallbackInfoReturnable<Boolean> cir) {
        if (who == null || id == null || СРОЧНО.contains(id) || ДРАКА.contains(id) || В_БОЮ.contains(id)) return;
        if (НастройкиБори.у(who, НастройкиБори.БОЛТАЕТ) != НастройкиБори.БОЛТАЕТ_РЕЖЕ) return;
        if ((++пропуск & 1) == 1) cir.setReturnValue(false);
    }
}
