package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Move;
import net.donila.friend.move.Route;
import net.donila.friend.move.Terrain;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 12.12, лестницы. Журнал живой игры («юрийная», 00:56): спускаясь в лаз (лестница 25, 58..66, 315, facing=north,
 * висит на стене z316), Боря шёл к середине клетки лаза, по инерции заезжал на 2 сотых за середину — на верх
 * пластины лестницы (она у южного края клетки, z от 0.8125) — и стоял на ней над дырой. Ходок считал это «стою на
 * нельзя» («ЗАСТРЯЛ в 25, 67, 315 — стою на Лестница, поиску тут стоять нельзя — схожу»), бросал маршрут, отходил
 * в сторону, снова шёл к лазу — и так по кругу, пока «за мной» не сдавалась на телепорт.
 * Теперь:
 *  - в клетку с лестницей ходок целится не в середину, а на 0.2 бл. от пластины (в сторону, куда лестница смотрит):
 *    тело 0.6 бл. проходит в дыру, на пластину не встаёт; лезть по лестнице это не мешает — клетка та же;
 *  - если он всё же встал на верх лестницы, а маршрут и так ведёт вниз по ней, — это не «застрял»: маршрут не
 *    бросаем, ходок сам съезжает в дыру к сдвинутой цели.
 */
@Mixin(value = WalkerEntity.class, remap = false)
public abstract class ЛестницаХодок {
    /** насколько отойти от пластины лестницы: тело 0.6 бл., пластина 3/16 у края клетки */
    private static final double ОТ_ПЛАСТИНЫ = 0.2;

    @Shadow private Route route;
    @Shadow private int step;

    @WrapOperation(method = "drive", remap = false, require = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/control/MoveControl;setWantedPosition(DDDD)V"))
    private void мимоПластины(MoveControl ноги, double x, double y, double z, double скорость, Operation<Void> исходно) {
        if (!this.route.isEmpty() && this.step < this.route.size()) {
            BlockPos клетка = this.route.target(this.step);
            Direction лицо = лицоЛестницы(((WalkerEntity)(Object)this).level(), клетка);
            if (лицо != null && Math.abs(x - (клетка.getX() + 0.5)) < 0.01 && Math.abs(z - (клетка.getZ() + 0.5)) < 0.01) {
                x += лицо.getStepX() * ОТ_ПЛАСТИНЫ;
                z += лицо.getStepZ() * ОТ_ПЛАСТИНЫ;
            }
        }
        исходно.call(ноги, x, y, z, скорость);
    }

    // private BlockPos стоитНаНельзя()
    @Inject(method = "/^\\u0441\\u0442\\u043e\\u0438\\u0442\\u041d\\u0430\\u041d\\u0435\\u043b\\u044c\\u0437\\u044f$/",
        at = @At("RETURN"), cancellable = true, remap = false, require = 1)
    private void наВерхуЛестницы(CallbackInfoReturnable<BlockPos> cir) {
        BlockPos под = cir.getReturnValue();
        if (под == null || this.route.isEmpty() || this.step >= this.route.size()) return;
        BlockGetter мир = ((WalkerEntity)(Object)this).level();
        if (!Terrain.climbSafe(мир, под)) return;
        Move ход = this.route.move(this.step);
        if (ход.kind() == Move.Kind.LADDER || ход.to().equals(под) || Terrain.climbable(мир, ход.to())) cir.setReturnValue(null);
    }

    /** куда смотрит лестница в клетке (от стены, на которой висит), null — не лестница или без стороны (лоза) */
    private static Direction лицоЛестницы(BlockGetter мир, BlockPos клетка) {
        BlockState st = мир.getBlockState(клетка);
        if (!Terrain.climbable(st) || !st.hasProperty(LadderBlock.FACING)) return null;
        return st.getValue(LadderBlock.FACING);
    }
}
