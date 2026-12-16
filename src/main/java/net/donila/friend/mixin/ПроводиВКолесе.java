package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.ВедётДомой;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Кнопка колеса «Проводи домой»: ты и Боря под землёй (Where.подЗемлёй — ниже рельефа, как в дневнике),
 * рядом друг с другом и у Бори есть дом. Любая другая кнопка колеса проводы отменяет.
 */
@Mixin(value = Wheel.class, remap = false)
public abstract class ПроводиВКолесе {
    private static final String ID = "проводи_домой";

    @ModifyReturnValue(method = "/^\\u043e\\u0442\\u0432\\u0435\\u0442\\u044b$/", at = @At("RETURN"), remap = false, require = 1)
    private static List<WheelShow.Ответ> кнопка(List<WheelShow.Ответ> ответы, ServerPlayer игрок, BoryaEntity боря, BlockPos кровать) {
        if (боря == null || игрок == null || ВедётДомой.ведёт(боря) || !ВедётДомой.можно(боря, игрок)) return ответы;
        String нельзя = боря.isSleeping() ? "Боря спит" : (боря.вОбмороке() ? "Боря в обмороке" : "");
        List<WheelShow.Ответ> о = new ArrayList<>(ответы);
        о.add(new WheelShow.Ответ(ID, "Проводи домой", нельзя.isEmpty(), нельзя, ""));
        return о;
    }

    @Inject(method = "/^\\u0432\\u044b\\u0431\\u0440\\u0430\\u043b$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void выбрал(ServerPlayer игрок, WheelPick выбор, CallbackInfoReturnable<Boolean> cir) {
        BoryaEntity боря = Wheel.ближний(игрок);
        if (!выбор.id().equals(ID)) {
            if (боря != null) ВедётДомой.отменить(боря, "нажали другую кнопку «" + выбор.id() + "»", null);
            return;
        }
        if (боря == null || ВедётДомой.ведёт(боря) || !ВедётДомой.можно(боря, игрок) || боря.isSleeping() || боря.вОбмороке()) {
            cir.setReturnValue(false);
            return;
        }
        net.donila.friend.task.Воюет.хватит(боря, "нажали «Проводи домой»", null);
        cir.setReturnValue(ВедётДомой.начать(боря, игрок));
    }
}
