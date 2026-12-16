package net.donila.friend.mixin;

import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Добывает;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * T16: кирка сломалась → Добывает.claims бросал жилу через Кирка.бросить, а тот запрещает её блоки на 3600 тиков.
 * Игрок давал новую кирку — Боря ~2 минуты стоял у той же жилы. Если копать просто нечем, отпускаем жилу без
 * запрета (как бросить, но без неТрогать). Другие причины бросить жилу не трогаем.
 */
@Mixin(value = Добывает.class, remap = false)
public abstract class КиркаБезЗапрета {
    @Inject(method = "claims", at = @At("HEAD"), remap = false)
    private void нечем(BoryaEntity who, CallbackInfoReturnable<Boolean> cir) {
        try {
            Object к = who.кирка();
            var жилаF = к.getClass().getDeclaredField("жила");
            жилаF.setAccessible(true);
            Object жила = жилаF.get(к);
            if (жила == null) return;
            var образецF = жила.getClass().getDeclaredField("образец");
            образецF.setAccessible(true);
            var естьЧем = к.getClass().getDeclaredMethod("естьЧем", BoryaEntity.class, net.minecraft.world.level.block.state.BlockState.class);
            естьЧем.setAccessible(true);
            if ((boolean) естьЧем.invoke(null, who, образецF.get(жила))) return;
            var отложеныF = к.getClass().getDeclaredField("отложены");
            отложеныF.setAccessible(true);
            ((Map<?, ?>) отложеныF.get(к)).clear();
            жилаF.set(к, null);
            McFriend.LOGGER.info("Боря: добыча — копать нечем, жилу отпускаю без запрета: будет кирка — докопаю");
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.warn("Боря: добыча — не отпустить жилу: {}", e.toString());
        }
    }
}
