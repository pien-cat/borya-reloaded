package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.ДелаетВещи;
import net.donila.friend.task.ДеревянныеВещи;
import net.donila.friend.task.ЖелезныеВещи;
import net.donila.friend.task.ЗапасДерева;
import net.donila.friend.task.СтанцииБори;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * T14 D4: верстак или печь обложили блоками — Боря «не дошёл», тут же планировал тот же шаг и шёл снова,
 * игроку ни слова. Теперь после неудачи «не дошёл до верстака/печки» он говорит об этом и минуту не планирует
 * шаги ДЕЛАЕТ/ПЛАВИТ у этой станции. Логика — в task/СтанцииБори. Кириллические имена — шаблоном с \\u.
 */
@Mixin(value = ДелаетВещи.class, remap = false)
public abstract class СтанцияНеДоступна {
    // void делает(BoryaEntity, ServerLevel)
    @Inject(method = "/^\\u0434\\u0435\\u043b\\u0430\\u0435\\u0442$/", at = @At("HEAD"), remap = false)
    private void доМастерской(BoryaEntity who, ServerLevel мир, CallbackInfo ci) { СтанцииБори.доСтанции((ДелаетВещи) (Object) this); }

    @Inject(method = "/^\\u0434\\u0435\\u043b\\u0430\\u0435\\u0442$/", at = @At("TAIL"), remap = false)
    private void послеМастерской(BoryaEntity who, ServerLevel мир, CallbackInfo ci) { СтанцииБори.послеСтанции((ДелаетВещи) (Object) this, who, мир); }

    // void плавит(BoryaEntity, ServerLevel)
    @Inject(method = "/^\\u043f\\u043b\\u0430\\u0432\\u0438\\u0442$/", at = @At("HEAD"), remap = false)
    private void доПлавильни(BoryaEntity who, ServerLevel мир, CallbackInfo ci) { СтанцииБори.доСтанции((ДелаетВещи) (Object) this); }

    @Inject(method = "/^\\u043f\\u043b\\u0430\\u0432\\u0438\\u0442$/", at = @At("TAIL"), remap = false)
    private void послеПлавильни(BoryaEntity who, ServerLevel мир, CallbackInfo ci) { СтанцииБори.послеСтанции((ДелаетВещи) (Object) this, who, мир); }

    // Шаг дерево(BoryaEntity, ServerLevel, ЗапасДерева, HomeMemory.Дом, ДеревянныеВещи.Дерево)
    @Inject(method = "/^\\u0434\\u0435\\u0440\\u0435\\u0432\\u043e$/", at = @At("RETURN"), cancellable = true, remap = false)
    private void дереваНеУЗакрытого(BoryaEntity who, ServerLevel мир, ЗапасДерева з, HomeMemory.Дом дом, ДеревянныеВещи.Дерево вМешке, CallbackInfoReturnable<Object> cir) {
        if (СтанцииБори.пропустить((ДелаетВещи) (Object) this, who, cir.getReturnValue())) cir.setReturnValue(null);
    }

    // Шаг железо(BoryaEntity, ServerLevel, ЖелезныеВещи.Расклад, HomeMemory.Дом)
    @Inject(method = "/^\\u0436\\u0435\\u043b\\u0435\\u0437\\u043e$/", at = @At("RETURN"), cancellable = true, remap = false)
    private void железаНеУЗакрытой(BoryaEntity who, ServerLevel мир, ЖелезныеВещи.Расклад р, HomeMemory.Дом дом, CallbackInfoReturnable<Object> cir) {
        if (СтанцииБори.пропустить((ДелаетВещи) (Object) this, who, cir.getReturnValue())) cir.setReturnValue(null);
    }

    // Шаг железоПотом(BoryaEntity, ServerLevel, ЖелезныеВещи.Расклад, HomeMemory.Дом)
    @Inject(method = "/^\\u0436\\u0435\\u043b\\u0435\\u0437\\u043e\\u041f\\u043e\\u0442\\u043e\\u043c$/", at = @At("RETURN"), cancellable = true, remap = false)
    private void железаПотомНеУЗакрытой(BoryaEntity who, ServerLevel мир, ЖелезныеВещи.Расклад р, HomeMemory.Дом дом, CallbackInfoReturnable<Object> cir) {
        if (СтанцииБори.пропустить((ДелаетВещи) (Object) this, who, cir.getReturnValue())) cir.setReturnValue(null);
    }
}
