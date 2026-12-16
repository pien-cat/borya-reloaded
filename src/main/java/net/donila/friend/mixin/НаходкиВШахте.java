package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.task.Находки;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Находки»: опыт за руду Боре начисляется в Добывает.бить и СамВШахту.бить. Эти методы ставят «кто копает»
 * (mixin НаходкиКто), а здесь, после начисления опыта, бросаем жребий находки. Опыт за руду игрока (Кирка) не считается:
 * там «кто копает» пусто.
 */
@Mixin(value = MineProgress.class, remap = false)
public abstract class НаходкиВШахте {
    @Inject(method = "/^\\u0434\\u043e\\u0431\\u0430\\u0432\\u0438\\u0442\\u044c\\u041e\\u043f\\u044b\\u0442$/", at = @At("RETURN"), remap = false, require = 1)
    private static void жребий(int сколько, CallbackInfoReturnable<Integer> cir) {
        BoryaEntity кто = Находки.КТО.get();
        if (кто == null) return;
        Находки.КТО.remove();
        Находки.руда(кто);
    }
}
