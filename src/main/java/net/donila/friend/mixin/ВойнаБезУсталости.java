package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.task.Воюет;
import org.spongepowered.asm.mixin.Mixin;

/**
 * «Повоюем»: сама позвала — Боря не бросает драку «устал» (пока совсем не без сил, энергия ≤ 1).
 */
@Mixin(value = Tiredness.class, remap = false)
public abstract class ВойнаБезУсталости {
    @WrapMethod(method = "/^\\u0443\\u0441\\u0442\\u0430\\u043b$/", remap = false, require = 1)
    private static boolean устал(BoryaEntity who, Operation<Boolean> исходно) {
        if (Воюет.бодр(who)) return false;
        return исходно.call(who);
    }
}
