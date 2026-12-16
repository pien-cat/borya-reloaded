package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЗоныИгрока;
import net.donila.friend.home.ДомКнопкой;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Колесо после «Настроек Бори»:
 * - «Здесь наш дом» — только в первый раз (пока дом не закреплён); потом — в окне настроек (J → «Дом»);
 * - «Проводи домой» не показывается, пока ты в доме (многоугольник дома ± 3 блока, по высоте низ-3..верх+3).
 * Позже прочих миксинов колеса (priority 1500): они добавляют, этот убирает.
 */
@Mixin(value = Wheel.class, remap = false, priority = 1500)
public abstract class ДомВНастройках {
    private static final int ЗАПАС = 3;

    @ModifyReturnValue(method = "/^\\u043e\\u0442\\u0432\\u0435\\u0442\\u044b$/", at = @At("RETURN"), remap = false, require = 1)
    private static List<WheelShow.Ответ> безЛишнего(List<WheelShow.Ответ> ответы, ServerPlayer игрок, BoryaEntity боря, BlockPos кровать) {
        if (боря == null || игрок == null || ответы == null) return ответы;
        boolean закреплён = боря.дом() != null && ДомКнопкой.закреплён(боря.дом());
        boolean дома = ЗоныИгрока.вДоме(боря, игрок.blockPosition(), ЗАПАС);
        if (!закреплён && !дома) return ответы;
        List<WheelShow.Ответ> о = new ArrayList<>(ответы);
        о.removeIf(а -> закреплён && "наш_дом".equals(а.id()) || дома && "проводи_домой".equals(а.id()));
        return о;
    }
}
