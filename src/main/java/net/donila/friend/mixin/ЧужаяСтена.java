package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЧьиБлоки;
import net.donila.friend.entity.ЧужиеСтены;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Замурован;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Решение 08.12: чужого Борю замуровать можно, но Боря ругается на того, кто замуровал,
 * не обижается на хозяина, а блоки чужого не идут в предупреждение и уход.
 */
@Mixin(value = Замурован.class, remap = false)
public abstract class ЧужаяСтена {
    @WrapMethod(method = "begin", remap = false, require = 1)
    private void кто(BoryaEntity who, Operation<Void> исходно) {
        BlockPos блок = who.замуровал();
        if (блок != null && who.level() instanceof ServerLevel мир) {
            UUID чей = ЧьиБлоки.чей(мир, блок);
            UUID хозяин = Хозяева.хозяин(who);
            if (чей != null && хозяин != null && !чей.equals(хозяин)) {
                if (!чей.equals(ЧужиеСтены.запомнить(who, чей))) McFriend.LOGGER.info("Боря: замуровал чужой игрок {} — на хозяина не обижаюсь", чей);
            } else {
                ЧужиеСтены.забыть(who);
            }
        }
        исходно.call(who);
    }

    @WrapMethod(method = "end", remap = false, require = 1)
    private void забыть(BoryaEntity who, Operation<Void> исходно) {
        исходно.call(who);
        if (who.замуровал() == null) ЧужиеСтены.забыть(who);
    }

    /** ворчать(who, вид): чужому — свои фразы и ему в лицо. */
    @WrapMethod(method = "/^\\u0432\\u043e\\u0440\\u0447\\u0430\\u0442\\u044c$/", remap = false, require = 1)
    private void наЧужого(BoryaEntity who, Identifier вид, Operation<Void> исходно) {
        UUID чужой = ЧужиеСтены.чужой(who);
        if (чужой == null || !Lines.ЗАМУРОВАН_ЗАЧЕМ.equals(вид) || !(who.level() instanceof ServerLevel мир)) {
            исходно.call(who, вид);
            return;
        }
        ЧужиеСтены.реплики();
        Player он = Хозяева.безФильтра(() -> мир.getPlayerByUUID(чужой));
        if (он != null && он.isAlive() && он.distanceTo(who) <= 32.0) who.ворчать(ЧужиеСтены.ЗАЧЕМ, Set.of(), он);
        else who.ворчатьНеГлядя(ЧужиеСтены.ЗАЧЕМ);
    }

    /** Предупреждение и уход — только за блоки хозяина (и ничьи). */
    @WrapMethod(method = "/^\\u0437\\u0430\\u043a\\u043b\\u0430\\u0434\\u0417\\u0430\\u043c\\u0435\\u0442\\u0438\\u043b$/", remap = false, require = 1)
    private boolean безЧужихБлоков(BoryaEntity who, ServerLevel мир, Operation<Boolean> исходно) {
        UUID хозяин = Хозяева.хозяин(who);
        if (хозяин == null) return исходно.call(who, мир);
        return ЧьиБлоки.толькоХозяина(хозяин, мир, () -> исходно.call(who, мир));
    }
}
