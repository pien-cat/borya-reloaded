package net.donila.friend.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Навык «Ловкость» (ветка Бори): +15% к скорости движения (атрибут, от него считает шаг Ходок).
 * Модификатор ставится/снимается раз в секунду по состоянию навыка.
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class ЛовкостьБори {
    private static final Identifier ЛОВКОСТЬ = McFriend.id("lovkost");

    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private void ловкость(CallbackInfo ci) {
        BoryaEntity б = (BoryaEntity)(Object)this;
        if (б.tickCount % 20 != 7 || б.level().isClientSide()) return;
        AttributeInstance скорость = б.getAttribute(Attributes.MOVEMENT_SPEED);
        if (скорость == null) return;
        boolean надо = OpenSkills.открыт("borya", "ловк");
        if (надо == скорость.hasModifier(ЛОВКОСТЬ)) return;
        if (надо) скорость.addTransientModifier(new AttributeModifier(ЛОВКОСТЬ, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        else скорость.removeModifier(ЛОВКОСТЬ);
    }
}
