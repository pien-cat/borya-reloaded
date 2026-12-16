package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.ЕдаБроски;
import net.donila.friend.task.Поесть;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.component.DataComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * T09: в одном прогоне «Найди еды» еда не дошла до игрока (Боря сказал «принёс тебе 7», игрок ничего не получил),
 * причину повторить не удалось (food2: 8 из 8 дошли). Только журнал, поведение не меняется: после броска
 * еды игроку (Поесть.отложенное) ЕдаБроски следит за брошенным и пишет, если через 5 с оно ещё лежит.
 * Состояние — в ЕдаБроски: поля mixin'а не должны совпадать по имени с полями Поесть.
 * Имя метода кириллическое — шаблон с \\u-кодами.
 */
@Mixin(value = Поесть.class, remap = false)
public abstract class ЕдаДошла {
    // отложенное(BoryaEntity)
    @Inject(method = "/^\\u043e\\u0442\\u043b\\u043e\\u0436\\u0435\\u043d\\u043d\\u043e\\u0435$/", at = @At("HEAD"), remap = false)
    private void доБроскаЕды(BoryaEntity who, CallbackInfo ci) {
        ЕдаБроски.было = 0; ЕдаБроски.кому = null;
        try {
            var f = Поесть.class.getDeclaredField("отложено"); f.setAccessible(true); ЕдаБроски.было = f.getInt(this);
            var k = Поесть.class.getDeclaredField("отложеноКому"); k.setAccessible(true); ЕдаБроски.кому = (ServerPlayer) k.get(this);
        } catch (ReflectiveOperationException e) { ЕдаБроски.было = 0; }
    }

    @Inject(method = "/^\\u043e\\u0442\\u043b\\u043e\\u0436\\u0435\\u043d\\u043d\\u043e\\u0435$/", at = @At("TAIL"), remap = false)
    private void послеБроскаЕды(BoryaEntity who, CallbackInfo ci) {
        ServerPlayer ты = ЕдаБроски.кому;
        if (ЕдаБроски.было == 0 || ты == null) return;
        ЕдаБроски.было = 0; ЕдаБроски.кому = null;
        try { var f = Поесть.class.getDeclaredField("отложено"); f.setAccessible(true); if (f.getInt(this) != 0) return; }
        catch (ReflectiveOperationException e) { return; }
        var мир = who.level();
        long сейчас = мир.getGameTime();
        boolean видел = who.hasLineOfSight(ты);
        for (ItemEntity в : мир.getEntitiesOfClass(ItemEntity.class, who.getBoundingBox().inflate(1.5),
                e -> e.tickCount <= 1 && e.getItem().get(DataComponents.FOOD) != null))
            ЕдаБроски.следить(в, ты, сейчас, who.position(), видел);
    }
}
