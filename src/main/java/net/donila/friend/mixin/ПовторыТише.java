package net.donila.friend.mixin;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Lines;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Отметка 2 (12.12, 02:19): «много повторов одних и тех же фраз». Было: «Бери, у меня такой же получше есть.» 6 раз за 30 с
 * (забирала старые инструменты из мешка), «спасибо, я занят» 3 раза подряд (подарила 4 инструмента).
 * Теперь: та же фраза слово в слово — не чаще раза в минуту; «спасибо за подарок» (разные варианты) — одно на серию в 30 с.
 * Подсказка в строке над хотбаром (мешок) остаётся.
 */
@Mixin(value = Bubble.class, remap = false)
public abstract class ПовторыТише {
    @Unique private static final long ТА_ЖЕ = 1200L;
    @Unique private static final long СЕРИЯ = 600L;
    @Unique private static final Set<String> СЕРИЕЙ = Set.of("gift_busy", "gift_many", "gift_worn", "gift_full");

    @Shadow @Final private Mob who;
    @Unique private final Map<String, Long> сказаноВ = new HashMap<>();

    @Inject(method = "/^\\u0441\\u043a\\u0430\\u0437\\u0430\\u0442\\u044c$/ desc=/^\\(.*ZLjava\\/lang\\/String;\\)V$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void повтор(Lines.Фраза фраза, Object чья, boolean лицо, String место, CallbackInfo ci) {
        if (!(this.who instanceof BoryaEntity) || фраза == null || фраза.куски().isEmpty() || this.who.level() == null) return;
        long сейчас = this.who.level().getGameTime();
        if (this.сказаноВ.size() > 128) this.сказаноВ.values().removeIf(в -> сейчас - в > ТА_ЖЕ);
        String текст = фраза.текст();
        Long было = this.сказаноВ.get("т:" + текст);
        if (было != null && сейчас - было >= 0 && сейчас - было < ТА_ЖЕ) {
            McFriend.LOGGER.info("Боря: фраза не сказана: повтор через {} с — «{}»", (сейчас - было) / 20, текст);
            ci.cancel();
            return;
        }
        if (место != null && СЕРИЕЙ.contains(место)) {
            Long серия = this.сказаноВ.get("с:" + место);
            if (серия != null && сейчас - серия >= 0 && сейчас - серия < СЕРИЯ) {
                McFriend.LOGGER.info("Боря: фраза не сказана: {} уже был {} с назад — «{}»", место, (сейчас - серия) / 20, текст);
                ci.cancel();
                return;
            }
            this.сказаноВ.put("с:" + место, сейчас);
        }
        this.сказаноВ.put("т:" + текст, сейчас);
    }
}
