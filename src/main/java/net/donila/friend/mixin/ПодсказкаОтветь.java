package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wheel.Wheel;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * T25-4: подсказки «Боря ждёт ответа: нажми R», обещанной в инструкции, в моде не было — вопрос
 * было видно только по пузырю на 5 с. Теперь, когда Боря начинает ждать ответа колесом (любой вопрос:
 * шахта, проводы, дерево, еда, снаряжение), игрокам ближе 48 бл приходит строка в чат — её можно
 * перечитать по T. Повторно — только для следующего вопроса.
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class ПодсказкаОтветь {
    @Unique private boolean mcfriend$ждал;

    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private void подсказка(CallbackInfo ci) {
        BoryaEntity б = (BoryaEntity)(Object)this;
        if (б.tickCount % 10 != 0 || !(б.level() instanceof ServerLevel мир)) return;
        boolean ждёт = б.isAlive() && Wheel.ждётОтвета(б);
        if (ждёт && !this.mcfriend$ждал) {
            for (ServerPlayer ты : мир.players()) {
                if (ты.distanceToSqr((Entity)б) > 48 * 48) continue;
                ты.sendSystemMessage(Component.literal("§eБоря ждёт ответа — нажми R§r"));
            }
        }
        this.mcfriend$ждал = ждёт;
    }
}
