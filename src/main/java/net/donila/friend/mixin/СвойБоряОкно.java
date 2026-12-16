package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.okno.ОкноБориСервер;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Мультиплеер, срез 1: окно Бори (H) показывает своего Борю — в своём мире или в любом загруженном. */
@Mixin(value = ОкноБориСервер.class, remap = false)
public abstract class СвойБоряОкно {
    @Inject(method = "/^\\u0447\\u0435\\u0439$/", at = @At("HEAD"), cancellable = true, remap = false)
    private static void свой(ServerPlayer игрок, CallbackInfoReturnable<BoryaEntity> cir) {
        BoryaEntity тут = Хозяева.свойБоря(игрок, -1.0);
        if (тут == null) {
            for (ServerLevel мир : игрок.level().getServer().getAllLevels()) {
                for (BoryaEntity б : мир.getEntities(ModEntities.BORYA, (BoryaEntity б) -> б.isAlive() && игрок.getUUID().equals(Хозяева.хозяин(б)))) {
                    тут = б;
                }
            }
        }
        cir.setReturnValue(тут);
    }
}
