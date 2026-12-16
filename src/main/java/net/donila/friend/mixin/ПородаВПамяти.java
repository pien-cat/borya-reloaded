package net.donila.friend.mixin;

import net.donila.friend.wood.ПородыДров;
import net.donila.friend.wood.Request;
import net.minecraft.world.level.block.Block;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Порода дерева в просьбе «Добудь дерева» переживает перезаход мира: пишется в NBT просьбы ключом "species". */
@Mixin(value = Request.class, remap = false)
public abstract class ПородаВПамяти {
    @Inject(method = "save", at = @At("RETURN"), remap = false, require = 1)
    private void записать(CallbackInfoReturnable<CompoundTag> cir) {
        Block п = ПородыДров.порода((Request) (Object) this);
        if (п != null) cir.getReturnValue().putString("species", ПородыДров.id(п));
    }

    @Inject(method = "load", at = @At("RETURN"), remap = false, require = 1)
    private static void прочитать(CompoundTag t, CallbackInfoReturnable<Request> cir) {
        if (cir.getReturnValue() == null || !t.contains("species")) return;
        Block п = ПородыДров.изId(t.getStringOr("species", ""));
        if (п != null) ПородыДров.запомнить(cir.getReturnValue(), п);
    }
}
