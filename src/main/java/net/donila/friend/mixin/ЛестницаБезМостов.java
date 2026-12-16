package net.donila.friend.mixin;

import java.util.List;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Terrain;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 12.12, лестницы. Журнал живой игры («юрийная», 00:56): лаз в подвал-склад — лестница (25, 58..66, 315), facing=north.
 * Боря, спускаясь по ней, на перекладине y61 решил сойти вбок на мост: «Ходок: положил блок в 25, 60, 314 (мост)»,
 * потом не смог его разобрать («свой блок … не достать — оставляю»). Поиск пути предлагал мост и столб из любой клетки,
 * где под ногами не заменяемый блок, — а лестница не заменяемая, вот мост с перекладины и выходил дешевле.
 * Теперь с лестницы и стоя на её верхушке (лестница под ногами) мостов и столбов не предлагаем: по лестнице ходят руками.
 * (Выход с верха лестницы на ковёр пробовала — исполнитель хода считает ковёр помехой и срубает его; не стала.)
 */
@Mixin(value = Moves.class, remap = false)
public abstract class ЛестницаБезМостов {
    @Inject(method = "laying", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void наЛестницеНеКласть(BlockGetter level, BlockPos at, Moves.Body body, List<Move> out, CallbackInfo ci) {
        if (Terrain.climbable(level, at) || Terrain.climbable(level, at.below())) ci.cancel();
    }
}
