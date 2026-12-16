package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.ЗлыеТише;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * T25-2: «Боря прячется, а никого нет». Звук злого сквозь камень (дальше 8 бл или по высоте больше 4,
 * не видно ни точки) больше не считается «услышал» — раньше Боря останавливался и оборачивался на
 * мобов в пещере под ногами. Занятый делом Боря замечает новых злых только ближе 20 бл (было 32).
 * Логика — в task/ЗлыеТише. Имена методов кириллические — шаблоны с \\u-кодами.
 */
@Mixin(value = Enemies.class, remap = false)
public abstract class ЗлыеСквозьКамень {
    // public Mob услышан(BoryaEntity)
    @Inject(method = "/^\\u0443\\u0441\\u043b\\u044b\\u0448\\u0430\\u043d$/", at = @At("RETURN"), cancellable = true, remap = false)
    private void неСквозьКамень(BoryaEntity who, CallbackInfoReturnable<Mob> cir) {
        if (ЗлыеТише.глухо(who, cir.getReturnValue())) cir.setReturnValue(null);
    }

    // public Mob новый(BoryaEntity)
    @Inject(method = "/^\\u043d\\u043e\\u0432\\u044b\\u0439$/", at = @At("RETURN"), cancellable = true, remap = false)
    private void занятомуБлиже(BoryaEntity who, CallbackInfoReturnable<Mob> cir) {
        if (ЗлыеТише.занятИДалеко(who, cir.getReturnValue())) cir.setReturnValue(null);
    }
}
