package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.ДомКнопкой;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Кнопка колеса «Здесь наш дом» (10.12): закрепляет дом там, где стоит хозяин. */
@Mixin(value = Wheel.class, remap = false)
public abstract class ДомВКолесе {
    @ModifyReturnValue(method = "/^\\u043e\\u0442\\u0432\\u0435\\u0442\\u044b$/", at = @At("RETURN"), remap = false, require = 1)
    private static List<WheelShow.Ответ> кнопка(List<WheelShow.Ответ> ответы, ServerPlayer игрок, BoryaEntity боря, BlockPos кровать) {
        if (боря == null || игрок == null || ДомКнопкой.ужеЗдесь(боря, игрок)) return ответы;
        List<WheelShow.Ответ> о = new ArrayList<>(ответы);
        о.add(new WheelShow.Ответ("наш_дом", "Здесь наш дом", true, "", ""));
        return о;
    }

    @Inject(method = "/^\\u0432\\u044b\\u0431\\u0440\\u0430\\u043b$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void выбрал(ServerPlayer игрок, WheelPick выбор, CallbackInfoReturnable<Boolean> cir) {
        if (!выбор.id().equals("наш_дом")) return;
        BoryaEntity боря = Wheel.ближний(игрок);
        cir.setReturnValue(боря != null && ДомКнопкой.закрепить(боря, игрок));
    }
}
