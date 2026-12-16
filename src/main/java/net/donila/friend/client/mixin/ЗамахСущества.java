package net.donila.friend.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** доступ к LivingEntity.swingState (см. ЗамахДоступ). */
@Environment(EnvType.CLIENT)
@Mixin(LivingEntity.class)
public interface ЗамахСущества {
   @Accessor("swingState")
   LivingEntity.SwingState mcfriend$замах();
}
