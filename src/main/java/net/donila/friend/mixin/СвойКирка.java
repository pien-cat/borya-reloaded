package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.task.Кирка;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Карточка 305: сломанный игроком блок и добытая руда — только его Борю (уроки кирки, опыт шахты).
 * Опыт пишется в навыки хозяина этого Бори, а не первого хозяина мира, и не по разу на каждого Борю рядом.
 */
@Mixin(value = Кирка.class, remap = false)
public abstract class СвойКирка {
    // номер лямбды javac меняется — берём лямбду подключить() с параметром Player (26.3)
    @WrapOperation(method = "/^lambda\\$\\u043f\\u043e\\u0434\\u043a\\u043b\\u044e\\u0447\\u0438\\u0442\\u044c\\$\\d+$/ desc=/Lnet\\/minecraft\\/world\\/entity\\/player\\/Player;/", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"), remap = false, require = 1)
    private static List<?> толькоСвой(ServerLevel мир, Class<?> тип, AABB где, Operation<List<?>> исходно, @Local(argsOnly = true) Player ты) {
        return Хозяева.безЧужих(исходно.call(мир, тип, где), ты);
    }

    // void тыДобыл(ServerLevel, BoryaEntity, Player, BlockPos, BlockState)
    @WrapMethod(method = "/^\\u0442\\u044b\\u0414\\u043e\\u0431\\u044b\\u043b$/", remap = false, require = 1)
    private void добылДляХозяина(ServerLevel мир, BoryaEntity who, Player ты, BlockPos где, BlockState что, Operation<Void> исходно) {
        if (!Хозяева.свой(who, ты)) return;
        Хозяева.какВТике(who, () -> исходно.call(мир, who, ты, где, что));
    }
}
