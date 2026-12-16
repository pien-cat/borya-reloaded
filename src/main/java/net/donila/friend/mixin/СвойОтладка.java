package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.item.Call;
import net.donila.friend.item.Exit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Карточка 359: зов и выход (творческий режим) берут своего Борю, а не ближайшего. */
@Mixin(value = {Call.class, Exit.class}, remap = false)
public abstract class СвойОтладка {
    @WrapOperation(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"), remap = false, require = 1)
    private <T> List<T> толькоСвой(Level мир, Class<T> тип, AABB где, Operation<List<T>> исходно, @Local(argsOnly = true) Player игрок) {
        return Хозяева.безЧужих(исходно.call(мир, тип, где), игрок);
    }
}
