package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.СвечениеБори;
import net.donila.friend.task.Foe;
import net.donila.friend.task.КАлмазам;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * T25-5: Боря окопался от врага — найти его по координатам из чата трудно. Пока он сидит в норе
 * или коробке: светится контуром сквозь блоки (ванильный Glowing), а раз в секунду над ним
 * поднимается столбик фиолетовой пыли до 10 бл — его видно издалека и сверху над землёй.
 * Вылез — подсветка снимается (и после загрузки мира тоже).
 * 12.12: светится и пока ведёт тебя к алмазам (и ждёт у них); контур золотой с мягким краем
 * (ЗолотоеСвечение и шейдер entity_outline_box_blur). Пыль — только в норе.
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class ПодсветкаВНоре {
    private static final ParticleOptions ПЫЛЬ = пыль();

    /** Фиолетовая пыль; joml нет на пути компиляции — собираем через reflection, на всякий случай есть запасная частица. */
    private static ParticleOptions пыль() {
        try {
            Class<?> v = Class.forName("org.joml.Vector3f");
            Object цвет = v.getConstructor(float.class, float.class, float.class).newInstance(0.75f, 0.35f, 1.0f);
            for (var к : DustParticleOptions.class.getConstructors()) {
                if (к.getParameterCount() == 2 && к.getParameterTypes()[0].isAssignableFrom(v)) return (ParticleOptions)к.newInstance(цвет, 2.0f);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // ниже запасная
        }
        return ParticleTypes.HAPPY_VILLAGER;
    }

    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private void подсветка(CallbackInfo ci) {
        BoryaEntity б = (BoryaEntity)(Object)this;
        if (б.tickCount % 10 != 5 || !(б.level() instanceof ServerLevel мир)) return;
        boolean нора = б.isAlive() && Foe.вНоре(б);
        boolean светить = (нора || б.isAlive() && КАлмазам.ведёт(б)) && СвечениеБори.можно(б);
        if (б.isCurrentlyGlowing() != светить) б.setGlowingTag(светить);
        if (!нора || б.tickCount % 20 != 5) return;
        for (ServerPlayer ты : мир.players()) {
            if (ты.distanceToSqr((Entity)б) > 256 * 256) continue;
            for (int y = 1; y <= 10; y++) {
                мир.sendParticles(ты, ПЫЛЬ, true, true, б.getX(), б.getY() + y, б.getZ(), 2, 0.1, 0.3, 0.1, 0.0);
            }
        }
    }
}
