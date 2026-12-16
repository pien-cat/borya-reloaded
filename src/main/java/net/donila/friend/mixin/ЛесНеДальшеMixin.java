package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Wood;
import net.donila.friend.wood.Request;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * T25-3: путь к далёкому лесу не теряется, и по просьбе игрока Боря не уходит к лесу дальше 96 бл от игрока.
 * Логика — в task/ЛесНеДальше. Имя метода кириллическое — шаблон с \\u-кодами.
 */
@Mixin(value = Wood.class, remap = false)
public abstract class ЛесНеДальшеMixin {
    // private void нетДеревьев(BoryaEntity, ServerLevel, Request)
    @Inject(method = "/^\\u043d\\u0435\\u0442\\u0414\\u0435\\u0440\\u0435\\u0432\\u044c\\u0435\\u0432$/", at = @At("HEAD"), cancellable = true, remap = false)
    private void лес(BoryaEntity who, ServerLevel мир, Request р, CallbackInfo ci) {
        if (net.donila.friend.task.ЛесНеДальше.перехватить((Wood)(Object)this, who, мир, р)) ci.cancel();
    }
}
