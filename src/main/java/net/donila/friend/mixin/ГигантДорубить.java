package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Wood;
import net.donila.friend.wood.Request;
import net.donila.friend.wood.НачатоеДерево;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;

/** Отметка 6 (10.12): пока идёт Wood.рубить — помечает, чей это рубка (для ГигантДорубитьРоща). Подробно — wood/НачатоеДерево. */
@Mixin(value = Wood.class, remap = false)
public abstract class ГигантДорубить {
    // private void рубить(BoryaEntity, ServerLevel, Request)
    @WrapMethod(method = "/^\\u0440\\u0443\\u0431\\u0438\\u0442\\u044c$/", remap = false)
    private void пометить(BoryaEntity who, ServerLevel мир, Request р, Operation<Void> исходно) {
        НачатоеДерево.рубит(who, р);
        try {
            исходно.call(who, мир, р);
        } finally {
            НачатоеДерево.кончил();
        }
    }
}
