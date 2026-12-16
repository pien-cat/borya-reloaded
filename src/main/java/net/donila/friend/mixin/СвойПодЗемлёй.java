package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import java.util.List;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.task.ПодЗемлёй;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Карточка 305: игрок копает/ломает руду и гравий — реагирует только его Боря. Раньше чужой Боря рядом
 * подбирал твою руду «для своего» и комментировал твою добычу.
 */
@Mixin(value = ПодЗемлёй.class, remap = false)
public abstract class СвойПодЗемлёй {
    @WrapOperation(method = {"/^lambda\\$\\u043f\\u043e\\u0434\\u043a\\u043b\\u044e\\u0447\\u0438\\u0442\\u044c\\$0$/", "/^lambda\\$\\u043f\\u043e\\u0434\\u043a\\u043b\\u044e\\u0447\\u0438\\u0442\\u044c\\$1$/"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"), remap = false, require = 3)
    private static List<?> толькоСвой(ServerLevel мир, Class<?> тип, AABB где, Operation<List<?>> исходно, @Local(argsOnly = true) Player ты) {
        return Хозяева.безЧужих(исходно.call(мир, тип, где), ты);
    }

    // реакции Бори: «ты» внутри — его хозяин, как в тике
    @WrapMethod(method = "/^\\u0442\\u044b\\u041b\\u043e\\u043c\\u0430\\u0435\\u0448\\u044c$/", remap = false, require = 1)
    private void ломаешьКакВТике(BoryaEntity who, BlockPos где, Set<BlockPos> жила, Operation<Void> исходно) {
        Хозяева.какВТике(who, () -> исходно.call(who, где, жила));
    }

    @WrapMethod(method = "/^\\u0442\\u044b\\u0421\\u043b\\u043e\\u043c\\u0430\\u043b$/", remap = false, require = 1)
    private void сломалКакВТике(BoryaEntity who, Player ты, BlockPos где, Operation<Void> исходно) {
        Хозяева.какВТике(who, () -> исходно.call(who, ты, где));
    }

    @WrapMethod(method = "/^\\u0433\\u0440\\u0430\\u0432\\u0438\\u0439\\u041d\\u0430\\u0434$/", remap = false, require = 1)
    private void гравийКакВТике(BoryaEntity who, BlockPos где, Operation<Void> исходно) {
        Хозяева.какВТике(who, () -> исходно.call(who, где));
    }
}
