package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.ЗоныВДеле;
import net.donila.friend.task.Урожай;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Огород из «Настроек Бори»: спелое там Боря тоже собирает. */
@Mixin(value = Урожай.class, remap = false)
public abstract class УрожайИзОгорода {
    @ModifyReturnValue(method = "/^\\u043d\\u0430\\u0439\\u0442\\u0438$/", at = @At("RETURN"), remap = false, require = 1)
    private static List<BlockPos> изОгорода(List<BlockPos> было, ServerLevel мир, HomeMemory.Дом дом, BoryaEntity who) {
        return ЗоныВДеле.урожай(было, мир, who);
    }
}
