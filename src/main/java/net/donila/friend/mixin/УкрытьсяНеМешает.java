package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.Hide;
import net.donila.friend.task.Task;
import net.donila.friend.task.ГрядкиМодов;
import net.donila.friend.task.ЗапасСтаду;
import net.donila.friend.task.Загон;
import net.donila.friend.task.Куры;
import net.donila.friend.task.НаПоводке;
import net.donila.friend.task.Урожай;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Укрыться» не бросает работу во дворе в простой дождь (12.12, лог игрока: «собирает урожай» дважды бросал ради
 * «укрыться», то кончалось само — под крышей в 1 бл, и к грядкам он не возвращался).
 * Урожай, грядки модов, корм, кормёжка, поводок и загон до 60 бл от дома — доделывает; в грозу прячется, как раньше.
 */
@Mixin(value = Hide.class, remap = false)
public abstract class УкрытьсяНеМешает {
    private static long ПИСАЛ = Long.MIN_VALUE / 2;
    @Inject(method = "claims", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void работаВоДворе(BoryaEntity who, CallbackInfoReturnable<Boolean> cir) {
        Task дело = who.tasks().current();
        if (!(дело instanceof Урожай || дело instanceof ГрядкиМодов || дело instanceof ЗапасСтаду || дело instanceof Куры
            || дело instanceof НаПоводке || дело instanceof Загон)) return;
        if (!(who.level() instanceof ServerLevel мир)) return;
        HomeMemory.Дом дом = who.дом().дом();
        String почему = мир.isThundering() ? "гроза" : дом == null ? "дома нет"
            : Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 60.0 ? "от дома " + (int) Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) + " бл" : null;
        if (почему == null) { cir.setReturnValue(false); return; }
        if (мир.getGameTime() >= ПИСАЛ + 200L) {
            ПИСАЛ = мир.getGameTime();
            net.donila.friend.McFriend.LOGGER.info("Боря: «{}» под дождём — укрыться можно: {}", дело.name(), почему);
        }
    }
}
