package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.task.Fight;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Карточка 305: опыт боя за убитого (стрелой, огнём, добил игрок — вне тика Бори) идёт в навыки хозяина
 * этого Бори, а сообщение «новый уровень» — только хозяину.
 */
@Mixin(value = Fight.class, remap = false)
public abstract class СвойОпытБоя {
    // private static void опыт(BoryaEntity, Mob)
    @WrapMethod(method = "/^\\u043e\\u043f\\u044b\\u0442$/", remap = false, require = 1)
    private static void опытХозяину(BoryaEntity who, Mob м, Operation<Void> исходно) {
        Хозяева.какВТике(who, () -> исходно.call(who, м));
    }
}
