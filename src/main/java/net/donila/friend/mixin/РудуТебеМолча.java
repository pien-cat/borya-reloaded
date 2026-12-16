package net.donila.friend.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Отметка 1 (12.12, 02:08): «сказал железо не отдаст, хотя я не просила». Ты просила руду («Отдай мне руду»), а не железо:
 * 2 сырого железа он оставляет себе на железные вещи, как и раньше, но вслух об этом больше не объявляет. Реплика mine_ore_keep
 * звучит только из РудуТебе, поэтому глушим её в самом Remark.сказать.
 */
@Mixin(value = Remark.class, remap = false)
public abstract class РудуТебеМолча {
    @Inject(method = "/^\\u0441\\u043a\\u0430\\u0437\\u0430\\u0442\\u044c$/ desc=/^\\(.*Identifier;Ljava\\/lang\\/Object;\\)Z$/",
        at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void безЖелеза(BoryaEntity who, Identifier вид, Object чья, CallbackInfoReturnable<Boolean> cir) {
        if (Lines.ШАХТА_ОСТАВИЛ_СЕБЕ.equals(вид)) {
            McFriend.LOGGER.info("Боря: «Отдай мне руду» — железо оставил себе молча (про железо ты не спрашивала)");
            cir.setReturnValue(false);
        }
    }
}
