package net.donila.friend.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Wood;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * T09: отдавая брёвна, Боря считал, что дошёл, как только был в 2,5 бл от игрока — даже за стеной или дверью.
 * Бросал в дверь, брёвна не долетали; после трёх попыток уносил их обратно. Теперь «дошёл до тебя» — только
 * если тебя видно; иначе идёт дальше к тебе (Wood.послать раз в секунду). Если пути нет, срабатывает
 * прежняя ветка «до тебя не дойти». Имя метода кириллическое — шаблон с \\u-кодами.
 */
@Mixin(value = Wood.class, remap = false)
public abstract class ДроваНаВиду {
    // подойти(BoryaEntity, BlockPos, double)
    @Inject(method = "/^\\u043f\\u043e\\u0434\\u043e\\u0439\\u0442\\u0438$/", at = @At("HEAD"), cancellable = true, remap = false)
    private void виден(BoryaEntity who, BlockPos куда, double близко, CallbackInfoReturnable<Boolean> cir) {
        if (куда == null) return;
        Player ты = null;
        for (Player p : who.level().players()) if (p.blockPosition().equals(куда)) { ты = p; break; }
        if (ты == null || ты.isSpectator()) return;
        if (Math.hypot(who.getX() - (куда.getX() + 0.5), who.getZ() - (куда.getZ() + 0.5)) > близко) return;
        if (who.hasLineOfSight(ты)) return;
        cir.setReturnValue(false);
        if (who.tickCount % 20 != 0) return;
        try {
            var послать = Wood.class.getDeclaredMethod("послать", BoryaEntity.class, BlockPos.class);
            послать.setAccessible(true);
            послать.invoke(this, who, куда);
            McFriend.LOGGER.info("Боря: дрова — тебя не видно за стеной, подхожу ближе");
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.warn("Боря: дрова — не подойти ближе: {}", e.toString());
        }
    }
}
