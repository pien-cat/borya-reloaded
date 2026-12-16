package net.donila.friend.mixin;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Загон;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Загон (herd.загон): ответы «Ставь загон» / «Не тут», пока Боря показывает место. */
@Mixin(value = Wheel.class, remap = false)
public abstract class ЗагонВКолесе {
    @ModifyReturnValue(method = "/^\\u043e\\u0442\\u0432\\u0435\\u0442\\u044b$/", at = @At("RETURN"), remap = false, require = 1)
    private static List<WheelShow.Ответ> кнопкиЗагона(List<WheelShow.Ответ> ответы, ServerPlayer игрок, BoryaEntity боря, BlockPos кровать) {
        if (!Загон.ждёт(боря)) return ответы;
        List<WheelShow.Ответ> о = new ArrayList<>(ответы);
        о.add(0, new WheelShow.Ответ("загон_да", "Ставь загон", true, "", ""));
        о.add(1, new WheelShow.Ответ("загон_нет", "Не тут", true, "", ""));
        return о;
    }

    @Inject(method = "/^\\u0432\\u044b\\u0431\\u0440\\u0430\\u043b$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void ответЗагона(ServerPlayer игрок, WheelPick выбор, CallbackInfoReturnable<Boolean> cir) {
        if (!выбор.id().startsWith("загон_")) return;
        BoryaEntity боря = Wheel.ближний(игрок);
        if (боря == null || !Загон.ждёт(боря)) { cir.setReturnValue(false); return; }
        Загон.ответ(боря, игрок, выбор.id().equals("загон_да"));
        cir.setReturnValue(true);
    }
}
