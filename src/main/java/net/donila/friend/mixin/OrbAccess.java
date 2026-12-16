package net.donila.friend.mixin;

import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({ExperienceOrb.class})
public interface OrbAccess {
   /** 26.3: поле value убрано, опыт живёт в DATA_VALUE — пишем через приватный setValue */
   @Invoker("setValue")
   void mcfriend$опыт(int var1);
}
