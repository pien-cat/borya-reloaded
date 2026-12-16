package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.okno.ДелоСтрокой;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Task;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * T25-2: окно H писало «Прячется от врага» на любой шаг дела «враг атакует», даже когда Боря
 * просто обернулся на звук на секунду. Теперь для шагов «заметил злого», «оглянулся на звук»,
 * «пятится от злого» подпись честная: «Насторожился» / «Пятится от злого».
 */
@Mixin(value = ДелоСтрокой.class, remap = false)
public abstract class ДелоБезПаники {
    // public static Дело из(BoryaEntity)
    @Inject(method = "/^\\u0438\\u0437$/", at = @At("RETURN"), cancellable = true, remap = false)
    private static void честно(BoryaEntity б, CallbackInfoReturnable<ДелоСтрокой.Дело> cir) {
        if (б.ordered()) return;
        Task дело = б.tasks().current();
        if (!(дело instanceof Foe)) return;
        String шаг = дело.doing();
        String строка = switch (шаг == null ? "" : шаг) {
            case "заметил злого", "оглянулся на звук" -> "Насторожился";
            case "пятится от злого" -> "Пятится от злого";
            default -> null;
        };
        if (строка == null) return;
        ДелоСтрокой.Дело было = cir.getReturnValue();
        cir.setReturnValue(new ДелоСтрокой.Дело(строка, было.значок(), было.особый()));
    }
}
