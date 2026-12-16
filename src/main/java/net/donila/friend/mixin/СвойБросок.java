package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.task.Броски;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Карточка 305: «бросок — подарок или мусор» Боря судит только для вещей своего хозяина. Раньше чужой игрок
 * кидал вещь к ногам чужого Бори — тот судил её как подарок «от тебя» и шёл поднимать.
 */
@Mixin(value = Броски.class, remap = false)
public abstract class СвойБросок {
    // public void тик(BoryaEntity)
    @WrapOperation(method = "/^\\u0442\\u0438\\u043a$/", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"), remap = false, require = 1)
    private List<?> толькоОтХозяина(ServerLevel мир, Class<?> тип, AABB где, Predicate<?> отбор, Operation<List<?>> исходно, @Local(argsOnly = true) BoryaEntity who) {
        List<?> все = исходно.call(мир, тип, где, отбор);
        List<Object> свои = new ArrayList<>(все.size());
        for (Object о : все) if (!(о instanceof ItemEntity e && e.getOwner() instanceof Player игрок && !Хозяева.свой(who, игрок))) свои.add(о);
        return свои;
    }
}
