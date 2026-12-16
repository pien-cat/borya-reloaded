package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.task.Постройки;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Карточка 305: сломанный игроком спавнер и чешуйница в крепости — реагирует только его Боря. */
@Mixin(value = Постройки.class, remap = false)
public abstract class СвойПостройки {
    // номер лямбды javac меняется — берём лямбду подключить() с параметром Player (26.3)
    @WrapOperation(method = "/^lambda\\$\\u043f\\u043e\\u0434\\u043a\\u043b\\u044e\\u0447\\u0438\\u0442\\u044c\\$\\d+$/ desc=/Lnet\\/minecraft\\/world\\/entity\\/player\\/Player;/", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"), remap = false, require = 1)
    private static List<?> толькоСвой(ServerLevel мир, Class<?> тип, AABB где, Operation<List<?>> исходно, @Local(argsOnly = true) Player ты) {
        return Хозяева.безЧужих(исходно.call(мир, тип, где), ты);
    }

    @WrapMethod(method = "/^\\u0441\\u043f\\u0430\\u0432\\u043d\\u0435\\u0440\\u0421\\u043b\\u043e\\u043c\\u0430\\u043d$/", remap = false, require = 1)
    private void спавнерКакВТике(BoryaEntity who, BlockPos где, String чей, Operation<Void> исходно) {
        Хозяева.какВТике(who, () -> исходно.call(who, где, чей));
    }

    /** Открылся портал: «ты» — только хозяин этого Бори в 16 бл; без хозяина рядом Боря молчит. */
    @WrapMethod(method = "/^\\u043f\\u043e\\u0440\\u0442\\u0430\\u043b$/", remap = false, require = 1)
    private void порталКакВТике(BoryaEntity who, boolean край, BlockPos где, Operation<Void> исходно) {
        Хозяева.какВТике(who, () -> исходно.call(who, край, где));
    }

    @WrapMethod(method = "/^\\u0447\\u0435\\u0448\\u0443\\u0439\\u043d\\u0438\\u0446\\u0430$/", remap = false, require = 1)
    private void чешуйницаКакВТике(BoryaEntity who, Operation<Void> исходно) {
        Хозяева.какВТике(who, () -> исходно.call(who));
    }
}
