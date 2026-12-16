package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.BoryaBed;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Карточка 305: «кровати игроков» Боря обходит. В тике Бори список игроков урезан до хозяина, и чужие
 * кровати казались свободными — Боря мог занять кровать другого игрока. Здесь нужен полный список.
 */
@Mixin(value = BoryaBed.class, remap = false)
public abstract class ЧужиеКровати {
    @WrapOperation(method = "/^\\u043a\\u0440\\u043e\\u0432\\u0430\\u0442\\u0438\\u0418\\u0433\\u0440\\u043e\\u043a\\u043e\\u0432$/", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;getPlayers()Ljava/util/List;"), remap = false, require = 1)
    private static List<?> всеИгроки(PlayerList игроки, Operation<List<?>> исходно) {
        return Хозяева.безФильтра(() -> исходно.call(игроки));
    }
}
