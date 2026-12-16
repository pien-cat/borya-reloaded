package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Воюет;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;

/**
 * «Повоюем»: Боря берётся за любого злого, пока не ранен (здоровье ≥ половины); ранен — «не осилю»,
 * драку бросает и отступает, как обычно.
 */
@Mixin(targets = "net.donila.friend.task.Уверенность", remap = false)
public abstract class ВойнаСмелее {
    @WrapMethod(method = "/^\\u043e\\u0441\\u0438\\u043b\\u0438\\u0442$/", remap = false, require = 1)
    private static boolean осилит(BoryaEntity who, Mob цель, Operation<Boolean> исходно) {
        if (Воюет.идёт(who)) return !who.ранен();
        return исходно.call(who, цель);
    }
}
