package net.donila.friend.mixin;

import java.util.List;
import net.donila.friend.entity.Хозяева;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Мультиплеер, срез 1: список игроков сервера во время тика Бори — только хозяин; на сервер не больше 4 игроков. */
@Mixin(value = PlayerList.class, remap = false)
public abstract class ИгрокиСервераБори {
    @Inject(method = "getPlayers", at = @At("RETURN"), cancellable = true, remap = false)
    private void толькоХозяин(CallbackInfoReturnable<List<ServerPlayer>> cir) {
        if (Хозяева.тикает() == null) return;
        List<ServerPlayer> свои = Хозяева.толькоХозяин(cir.getReturnValue());
        if (свои != null) cir.setReturnValue(свои);
    }

    @Inject(method = "getMaxPlayers", at = @At("RETURN"), cancellable = true, remap = false)
    private void неБольшеЧетырёх(CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValueI() > Хозяева.МАКС_ИГРОКОВ) cir.setReturnValue(Хозяева.МАКС_ИГРОКОВ);
    }
}
