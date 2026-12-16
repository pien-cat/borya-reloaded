package net.donila.friend.mixin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Foe;
import net.donila.friend.task.ЗлойВШахте;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * T17: в своём походе Боря, спрятавшись от стрелы в канаве («сидит в норе», не коробка и не ниша),
 * не выходил никогда: выход требует тишины в 16 блоках, а в тёмной пещере злые не уходят,
 * запасной выход наверх (как из коробки) для канавы не вызывался. Даём канаве тот же запасной
 * выход: через 600 тиков без тишины — выкапывается наверх и домой.
 */
@Mixin(value = Foe.class, remap = false)
public abstract class ИзКанавыНаверх {
    private static Field ШАГ, ТИКОВ, НОРА, КОРОБКА, ЛЁЖА;
    private static Method ТИХО, КОНЧИТЬ;

    private static void готовить() throws ReflectiveOperationException {
        if (ШАГ != null) return;
        ТИКОВ = Foe.class.getDeclaredField("тиков"); ТИКОВ.setAccessible(true);
        НОРА = Foe.class.getDeclaredField("нора"); НОРА.setAccessible(true);
        КОРОБКА = Foe.class.getDeclaredField("коробка"); КОРОБКА.setAccessible(true);
        ЛЁЖА = Foe.class.getDeclaredField("лёжа"); ЛЁЖА.setAccessible(true);
        ТИХО = Foe.class.getDeclaredMethod("тихоУНоры", BoryaEntity.class); ТИХО.setAccessible(true);
        КОНЧИТЬ = Foe.class.getDeclaredMethod("кончить", BoryaEntity.class); КОНЧИТЬ.setAccessible(true);
        Field шаг = Foe.class.getDeclaredField("шаг"); шаг.setAccessible(true);
        ШАГ = шаг;
    }

    @Inject(method = "tick", at = @At("RETURN"), remap = false)
    private void изКанавы(BoryaEntity who, CallbackInfo ci) {
        if (!(who.level() instanceof ServerLevel мир) || who.нораСтоя() || !ЗлойВШахте.свои(who)) return;
        try {
            готовить();
            Object шаг = ШАГ.get(this);
            if (шаг == null || !"В_НОРЕ".equals(((Enum<?>) шаг).name())) return;
            boolean тихо = ТИКОВ.getInt(this) >= 10 && (Boolean) ТИХО.invoke(null, who);
            if (!ЗлойВШахте.изКоробкиНаверх(who, мир, тихо)) return;
            McFriend.LOGGER.info("Боря: своя шахта — из канавы не выпускают, выкапываюсь наверх");
            who.нораОткрыть(List.of());
            КОРОБКА.set(this, null);
            НОРА.set(this, null);
            ЛЁЖА.setBoolean(this, false);
            who.setPose(Pose.STANDING);
            КОНЧИТЬ.invoke(this, who);
        } catch (ReflectiveOperationException | RuntimeException e) {
            McFriend.LOGGER.error("Боря: не удалось выбраться из канавы", e);
        }
    }
}
