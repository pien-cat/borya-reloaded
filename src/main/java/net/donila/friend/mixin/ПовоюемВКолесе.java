package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.ВедётДомой;
import net.donila.friend.task.Воюет;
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
 * Кнопка колеса «Повоюем» / «Хватит воевать». Видна только ночью в обычном мире и только с открытым
 * навыком «Бой» (borya.бой): без него Fight у Бори не берётся ни за какую драку — звать его воевать
 * бессмысленно. Спит/в обмороке — кнопка серая с причиной. Пока режим идёт — та же кнопка «Хватит воевать».
 */
@Mixin(value = Wheel.class, remap = false)
public abstract class ПовоюемВКолесе {
    private static final String ID = "повоюем";

    @ModifyReturnValue(method = "/^\\u043e\\u0442\\u0432\\u0435\\u0442\\u044b$/", at = @At("RETURN"), remap = false, require = 1)
    private static List<WheelShow.Ответ> кнопка(List<WheelShow.Ответ> ответы, ServerPlayer игрок, BoryaEntity боря, BlockPos кровать) {
        if (боря == null || игрок == null) return ответы;
        List<WheelShow.Ответ> о = new ArrayList<>(ответы);
        if (Воюет.включён(боря)) {
            о.add(new WheelShow.Ответ(ID, "Хватит воевать", true, "", ""));
            return о;
        }
        if (!Воюет.ночь(игрок.level()) || боря.level() != игрок.level() || !бой(игрок)) return ответы;
        String нельзя = боря.isSleeping() ? "Боря спит" : (боря.вОбмороке() ? "Боря в обмороке" : "");
        о.add(new WheelShow.Ответ(ID, "Повоюем", нельзя.isEmpty(), нельзя, ""));
        return о;
    }

    @Inject(method = "/^\\u0432\\u044b\\u0431\\u0440\\u0430\\u043b$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void выбрал(ServerPlayer игрок, WheelPick выбор, CallbackInfoReturnable<Boolean> cir) {
        if (!выбор.id().equals(ID)) return;
        BoryaEntity боря = Wheel.ближний(игрок);
        if (боря == null) { cir.setReturnValue(false); return; }
        if (Воюет.включён(боря)) {
            Воюет.хватит(боря, "«Хватит воевать»", "wheel_war_stop");
            cir.setReturnValue(true);
            return;
        }
        if (!Воюет.ночь(игрок.level()) || !бой(игрок) || боря.isSleeping() || боря.вОбмороке()) {
            McFriend.LOGGER.info("Боря: колесо — «Повоюем» уже нельзя");
            cir.setReturnValue(false);
            return;
        }
        ВедётДомой.отменить(боря, "нажали «Повоюем»", null);
        Воюет.начать(боря, игрок);
        cir.setReturnValue(true);
    }

    private static boolean бой(ServerPlayer игрок) {
        boolean[] да = {false};
        Хозяева.дляНавыков(игрок.getUUID(), () -> да[0] = OpenSkills.бой());
        return да[0];
    }
}
