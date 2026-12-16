package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Воюет;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * «Повоюем»: драке (Fight) некого бить — даём ей злого рядом с тобой (Воюет.цель). Дальше Fight сам:
 * достаёт лучшее оружие из мешка, подходит, бьёт, с крипером — «бей и беги».
 */
@Mixin(value = Fight.class, remap = false)
public abstract class ВойнаВДраке {
    @ModifyReturnValue(method = "/^\\u043a\\u043e\\u0433\\u043e$/", at = @At("RETURN"), remap = false, require = 1)
    private Mob кого(Mob был, BoryaEntity who) {
        if (был != null || !Воюет.идёт(who)) return был;
        return Воюет.цель(who);
    }
}
