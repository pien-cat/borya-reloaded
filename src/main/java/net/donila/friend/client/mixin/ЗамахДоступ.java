package net.donila.friend.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 26.3: взмах руки ушёл из полей LivingEntity (attackAnim, oAttackAnim, swingingArm) в LivingEntity.SwingState.
 * Копиям существ в окне Бори взмах приходит с сервера готовым числом — ставим его напрямую.
 *
 */
@Environment(EnvType.CLIENT)
@Mixin(LivingEntity.SwingState.class)
public interface ЗамахДоступ {
   @Accessor("oldAnimation")
   void mcfriend$было(float было);

   @Accessor("animation")
   float mcfriend$сейчас();

   @Accessor("animation")
   void mcfriend$сейчас(float сейчас);

   @Accessor("currentSwing")
   void mcfriend$взмах(LivingEntity.SwingDescription взмах);
}
