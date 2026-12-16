package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.ПечкаУчёт;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * T13 D1: задачи Бори тикают раньше ЗапасЖелеза.тик. Если игрок взял из печи в тот же тик, когда Плавильня
 * забирает слитки или кончает плавку, ЗапасЖелеза.снять перезаписывал снимок печи и кража терялась:
 * долга нет, возвращённое уже «не его», плавка брошена. Теперь Плавильня.тик сперва сверяет печь
 * (ЗапасЖелеза.проверить → следить), и уже имеющаяся ветка «ж.долг() > 0» срабатывает.
 */
@Mixin(targets = "net.donila.friend.task.Плавильня", remap = false)
public abstract class ПечкаСначалаСверить {
    // boolean тик(BoryaEntity, ServerLevel, Object)
    @Inject(method = "/^\\u0442\\u0438\\u043a$/", at = @At("HEAD"), remap = false)
    private void сначалаСверитьПечь(BoryaEntity who, ServerLevel мир, Object чья, CallbackInfoReturnable<Boolean> cir) {
        ПечкаУчёт.сверить(who, мир);
    }
}
