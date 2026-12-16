package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Рыбалка;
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
 * Рыбалка: в колесе (папка «Попросить…») кнопка «Порыбачь», когда у Бори в 16 бл есть вода с берегом.
 * Нельзя (ночь, враги, нет удочки и не из чего сделать, спит…) — кнопка серая с причиной.
 */
@Mixin(value = Wheel.class, remap = false)
public abstract class РыбалкаВКолесе {
    @ModifyReturnValue(method = "/^\\u043e\\u0442\\u0432\\u0435\\u0442\\u044b$/", at = @At("RETURN"), remap = false, require = 1)
    private static List<WheelShow.Ответ> кнопка(List<WheelShow.Ответ> ответы, ServerPlayer игрок, BoryaEntity боря, BlockPos кровать) {
        if (боря == null || игрок == null || !Рыбалка.водаРядом(боря)) return ответы;
        String нельзя = Рыбалка.нельзя(боря);
        List<WheelShow.Ответ> о = new ArrayList<>(ответы);
        о.add(new WheelShow.Ответ("рыбалка", "Порыбачь", нельзя.isEmpty(), нельзя, Wheel.ПОПРОСИТЬ));
        return о;
    }

    @Inject(method = "/^\\u0432\\u044b\\u0431\\u0440\\u0430\\u043b$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void выбрал(ServerPlayer игрок, WheelPick выбор, CallbackInfoReturnable<Boolean> cir) {
        if (!выбор.id().equals("рыбалка")) return;
        BoryaEntity боря = Wheel.ближний(игрок);
        if (боря == null || !Рыбалка.водаРядом(боря) || !Рыбалка.нельзя(боря).isEmpty()) {
            McFriend.LOGGER.info("Боря: колесо — «Порыбачь» уже нельзя: {}", боря == null ? "нет Бори" : Рыбалка.нельзя(боря));
            cir.setReturnValue(false);
            return;
        }
        Рыбалка р = боря.tasks().найти(Рыбалка.class);
        if (р == null) { cir.setReturnValue(false); return; }
        р.попросили(боря, игрок);
        cir.setReturnValue(true);
    }
}
