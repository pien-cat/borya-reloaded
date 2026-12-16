package net.donila.friend.mixin;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Move;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * T03: если на текущем ходу появился блок, поставленный игроком, которого план не собирался ломать
 * (заложили проход стеной), ходок раньше молча ломал его руками, не ища обход. Теперь он
 * помечает ход неудачным и пересчитывает путь; если новый план решит ломать — это будет плановое решение.
 */
@Mixin(value = WalkerEntity.class, remap = false)
public abstract class ХодокЧужойБлок {
    @Shadow private BlockPos digging;
    @Shadow @Final private List<BlockPos> breaking;
    @Shadow private void blame(Move move, String why) {}
    @Shadow private void carryOn(String why) {}

    @Inject(method = "mine", cancellable = true, remap = false, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/donila/friend/move/Moves;broken(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;DDLnet/donila/friend/move/Move$Kind;Ljava/util/List;)V"))
    private void чужойБлок(Move move, CallbackInfoReturnable<Boolean> cir) {
        if (this.digging != null || this.breaking.isEmpty()) return;
        if (!(((WalkerEntity)(Object)this).level() instanceof ServerLevel мир)) return;
        Placed поставил = Placed.of(мир);
        for (BlockPos блок : this.breaking) {
            if (move.breaks().contains(блок) || !поставил.есть(блок)) continue;
            McFriend.LOGGER.info("Ходок: на ходу {} -> {} появился твой блок {} — план его не ломал, ищу другой путь",
                move.from().toShortString(), move.to().toShortString(), блок.toShortString());
            this.blame(move, "новый блок на пути");
            this.carryOn("новый блок на пути");
            cir.setReturnValue(true);
            return;
        }
    }
}
