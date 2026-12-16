package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.task.УгольПоход;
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
 * «Накопай угля» в папке «Попросить…» сразу после «Сходи в шахту» и при тех же условиях (узел «сам»).
 */
@Mixin(value = Wheel.class, remap = false)
public abstract class УгольВКолесе {
    @ModifyReturnValue(method = "/^\\u043e\\u0442\\u0432\\u0435\\u0442\\u044b$/", at = @At("RETURN"), remap = false, require = 1)
    private static List<WheelShow.Ответ> кнопка(List<WheelShow.Ответ> ответы, ServerPlayer игрок, BoryaEntity боря, BlockPos кровать) {
        if (боря == null || игрок == null || !MineProgress.взят("сам")) return ответы;
        int где = -1;
        for (int i = 0; i < ответы.size(); i++) if (ответы.get(i).id().equals(Wheel.В_ШАХТУ)) где = i;
        if (где < 0) return ответы;
        String нельзя = УгольПоход.нельзя(боря);
        String шахта = ответы.get(где).почему();
        if (нельзя.isEmpty() && шахта != null && !шахта.isEmpty()) нельзя = шахта; // «Сначала ответь Боре» и т.п.
        List<WheelShow.Ответ> о = new ArrayList<>(ответы);
        о.add(где + 1, new WheelShow.Ответ(УгольПоход.КНОПКА, "Накопай угля", нельзя.isEmpty(), нельзя, Wheel.ПОПРОСИТЬ));
        return о;
    }

    @Inject(method = "/^\\u0432\\u044b\\u0431\\u0440\\u0430\\u043b$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void выбрал(ServerPlayer игрок, WheelPick выбор, CallbackInfoReturnable<Boolean> cir) {
        if (!выбор.id().equals(УгольПоход.КНОПКА)) return;
        BoryaEntity боря = Wheel.ближний(игрок);
        String нельзя = боря == null ? "нет Бори" : УгольПоход.нельзя(боря);
        if (!нельзя.isEmpty()) {
            McFriend.LOGGER.info("Боря: колесо — «Накопай угля» уже нельзя: {}", нельзя);
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(УгольПоход.пойти(игрок, боря));
    }
}
