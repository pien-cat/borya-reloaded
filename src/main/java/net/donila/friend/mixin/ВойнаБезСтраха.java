package net.donila.friend.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Воюет;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Повоюем»: от обычных злых Боря не прячется и не убегает (Foe не берётся). Берётся, как раньше, только
 * если крипер шипит в 8 бл, Боря ранен (отступает), он уже в норе/коробке или идут проводы.
 */
@Mixin(value = Foe.class, remap = false)
public abstract class ВойнаБезСтраха {
    @Inject(method = "claims", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void неБоится(BoryaEntity who, CallbackInfoReturnable<Boolean> cir) {
        if (!Воюет.идёт(who) || who.ранен() || !who.нораОткрыть().isEmpty() || who.проводить() != BoryaEntity.Проводить.НЕТ) return;
        if (who.враги().шипит(who, 8.0) != null) return;
        if (who.tasks().current() instanceof Foe) return;
        if (who.tickCount % 100 == 0 && who.враги().ближний(who, 16.0) != null) McFriend.LOGGER.info("Боря: «Повоюем» — злые рядом, но не прячусь");
        cir.setReturnValue(false);
    }
}
