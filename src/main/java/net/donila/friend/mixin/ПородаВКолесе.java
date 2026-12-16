package net.donila.friend.mixin;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.donila.friend.wood.Request;
import net.donila.friend.wood.ПородыДров;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Решение 09.12 («а»): выбор породы в «Добудь дерева». */
@Mixin(value = Wheel.class, remap = false)
public abstract class ПородаВКолесе {
    // ModifyReturnValue, а не Inject+setReturnValue: отмена в Inject глушит остальные RETURN-инжекторы (ГрядкаВКолесе).
    @ModifyReturnValue(method = "/^\\u043e\\u0442\\u0432\\u0435\\u0442\\u044b$/", at = @At("RETURN"), remap = false, require = 1)
    private static List<WheelShow.Ответ> породы(List<WheelShow.Ответ> ответы, ServerPlayer игрок, BoryaEntity боря, BlockPos кровать) {
        if (ПородыДров.КАК_ЕСТЬ.get()) return ответы;
        return ПородыДров.вПороды(ответы, игрок.level(), игрок.blockPosition(), боря);
    }

    @Inject(method = "/^\\u0432\\u044b\\u0431\\u0440\\u0430\\u043b$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void выбралПороду(ServerPlayer игрок, WheelPick выбор, CallbackInfoReturnable<Boolean> cir) {
        if (!выбор.id().startsWith(ПородыДров.ID)) return;
        BoryaEntity боря = Wheel.ближний(игрок);
        boolean есть = боря != null && Wheel.ответы(игрок, боря, null).stream().anyMatch(о -> о.id().equals(выбор.id()) && о.можно());
        if (!есть) { McFriend.LOGGER.info("Боря: колесо — «{}» уже нельзя", выбор.id()); cir.setReturnValue(false); return; }
        Object[] что = ПородыДров.разобрать(выбор.id());
        Request было = боря.дрова();
        boolean ок;
        ПородыДров.КАК_ЕСТЬ.set(true);
        ПородыДров.ВЫБИРАЮТ.set((Block) что[0]); // отметка 5: поиск может кончиться внутри выбрал — агент marks
        try { ок = Wheel.выбрал(игрок, new WheelPick((String) что[1], выбор.кровать())); }
        finally { ПородыДров.КАК_ЕСТЬ.set(false); ПородыДров.ВЫБИРАЮТ.remove(); }
        Request р = боря.дрова();
        if (что[0] != null && р != null && р.идёт() && !р.себе && (р != было || ПородыДров.порода(р) == null)) {
            ПородыДров.запомнить(р, (Block) что[0]);
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева»: только {}", ПородыДров.имя((Block) что[0]));
        }
        cir.setReturnValue(ок);
    }
}
