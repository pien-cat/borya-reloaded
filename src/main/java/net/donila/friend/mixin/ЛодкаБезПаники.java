package net.donila.friend.mixin;

import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Route;
import net.minecraft.world.entity.vehicle.boat.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Лодка (09.12): севшего в лодку Борю «ходок» считал стоящим в воде и тут же уводил «от опасности» — выкидывал из лодки.
 * В лодке от воды не убегает.
 */
@Mixin(value = WalkerEntity.class, remap = false)
public abstract class ЛодкаБезПаники {
    @Inject(method = "flee(Lnet/donila/friend/move/Route;Ljava/lang/String;)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void неБежатьИзЛодки(Route путь, String почему, CallbackInfoReturnable<Boolean> cir) {
        if (((WalkerEntity) (Object) this).getVehicle() instanceof Boat) cir.setReturnValue(false);
    }

    // побег, начатый ещё на берегу (по пути к лодке), в лодке не считается
    @Inject(method = "fleeing()Z", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void вЛодкеНеБежит(CallbackInfoReturnable<Boolean> cir) {
        if (((WalkerEntity) (Object) this).getVehicle() instanceof Boat) cir.setReturnValue(false);
    }
}
