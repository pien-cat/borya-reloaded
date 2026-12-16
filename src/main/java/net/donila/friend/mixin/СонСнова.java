package net.donila.friend.mixin;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Sleep;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * T09: «не дошёл до кровати» запрещал её до конца суток (Sleep.плохие и BoryaBed.недоступна) — ночь не
 * пропускалась, даже когда проход освободили. Теперь запрет живёт ПОВТОР тиков, потом Боря пробует снова.
 * Имена методов кириллические — выбираем шаблоном с \\u-кодами.
 */
@Mixin(value = Sleep.class, remap = false)
public abstract class СонСнова {
    private static final long ПОВТОР = 1200L;
    private static final Map<Object, Object[]> КОГДА = new WeakHashMap<>();

    // неДошёл(BoryaEntity, String)
    @Inject(method = "/^\\u043d\\u0435\\u0414\\u043e\\u0448\\u0451\\u043b$/", at = @At("TAIL"), remap = false)
    private void недошёл(BoryaEntity who, String почему, CallbackInfo ci) {
        synchronized (КОГДА) { КОГДА.put(this, new Object[]{who, who.level().getGameTime()}); }
    }

    // плохие(ServerLevel)
    @Inject(method = "/^\\u043f\\u043b\\u043e\\u0445\\u0438\\u0435$/", at = @At("HEAD"), remap = false)
    private void плохие(ServerLevel мир, CallbackInfoReturnable<Set<BlockPos>> cir) {
        Object[] з;
        synchronized (КОГДА) { з = КОГДА.get(this); }
        if (з == null || мир.getGameTime() - (long) з[1] < ПОВТОР) return;
        synchronized (КОГДА) { КОГДА.remove(this); }
        try {
            var f = Sleep.class.getDeclaredField("плохие");
            f.setAccessible(true);
            ((Set<?>) f.get(this)).clear();
            BoryaEntity who = (BoryaEntity) з[0];
            Object кровать = who.кровать();
            var н = кровать.getClass().getDeclaredField("ночьНедоступна");
            н.setAccessible(true);
            н.setLong(кровать, -1L);
            McFriend.LOGGER.info("Боря: сон — прошла минута, снова пробую кровати, до которых не дошёл");
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.warn("Боря: сон — не снять запрет кроватей: {}", e.toString());
        }
    }
}
