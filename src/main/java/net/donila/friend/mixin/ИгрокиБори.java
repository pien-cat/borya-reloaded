package net.donila.friend.mixin;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Мультиплеер, срез 1: на время тика Бори с хозяином мир отдаёт ему в списке игроков только хозяина
 * (покрывает getClosestPlayer/getPlayers внутри всего поведения Бори).
 */
@Mixin(value = ServerLevel.class, remap = false)
public abstract class ИгрокиБори {
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), remap = false)
    private void тикБориНачало(Entity кто, CallbackInfo ci) {
        if (кто instanceof BoryaEntity б) Хозяева.войти(б);
    }

    @Inject(method = "tickNonPassenger", at = @At("RETURN"), remap = false)
    private void тикБориКонец(Entity кто, CallbackInfo ci) {
        if (кто instanceof BoryaEntity) Хозяева.выйти();
    }

    @Inject(method = "players", at = @At("RETURN"), cancellable = true, remap = false)
    private void толькоХозяин(CallbackInfoReturnable<List<ServerPlayer>> cir) {
        if (Хозяева.тикает() == null) return;
        List<ServerPlayer> свои = Хозяева.толькоХозяин(cir.getReturnValue());
        if (свои != null) cir.setReturnValue(свои);
    }
}
