package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.УгольПоход;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** «Накопай угля»: пока Кирка ищет руду для угольного похода, годится только уголь. */
@Mixin(value = Кирка.class, remap = false)
public abstract class УгольВКирке {
    @Inject(method = "/^\\u0438\\u0441\\u043a\\u0430\\u0442\\u044c$/", at = @At("HEAD"), remap = false, require = 1)
    private void начало(ServerLevel мир, BoryaEntity who, CallbackInfoReturnable<BlockPos> cir) {
        УгольПоход.искать(who);
    }

    @Inject(method = "/^\\u0438\\u0441\\u043a\\u0430\\u0442\\u044c$/", at = @At("RETURN"), remap = false, require = 1)
    private void конец(ServerLevel мир, BoryaEntity who, CallbackInfoReturnable<BlockPos> cir) {
        УгольПоход.нашёл();
    }

    @ModifyReturnValue(method = "/^\\u043f\\u043e\\u041d\\u0430\\u0432\\u044b\\u043a\\u0443$/", at = @At("RETURN"), remap = false, require = 1)
    private static boolean толькоУголь(boolean можно, BlockState s) {
        return можно && !УгольПоход.неУголь(s);
    }
}
