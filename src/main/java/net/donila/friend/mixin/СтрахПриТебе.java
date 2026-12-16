package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Threat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Живая игра 08.12 / решение 09.12 («а»).
 * 1. Коробку «пробили», а злых нет — не окапываться снова (было: перекапывался по кругу).
 * 2. Из коробки вылезает, когда злые у коробки в него не целятся и он их не видит (было: любой злой в 16 бл, в пещере — вечно).
 * 3. Хозяин рядом (12 бл) и Боря не ранен — не окапывается и не зарывается, держится за спиной хозяина;
 *    исключение — шипящий крипер вплотную.
 */
@Mixin(value = Foe.class, remap = false)
public abstract class СтрахПриТебе {

    private static Player хозяинРядом(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир)) return null;
        UUID х = Хозяева.хозяин(who);
        Player ты = х != null ? Хозяева.безФильтра(() -> мир.getPlayerByUUID(х)) : мир.getNearestPlayer(who, 12.0);
        if (ты == null || !ты.isAlive() || ты.isSpectator() || ты.level() != мир || ты.distanceTo(who) > 12.0) return null;
        return ты;
    }

    private static boolean приТебе(BoryaEntity who) {
        return !who.ранен() && who.враги().шипит(who, 4.0) == null && хозяинРядом(who) != null;
    }

    /** Журнал коробки — только при смене ответа или не чаще раза в 10 с (было ~20 строк в секунду в бою). */
    @Unique private static final java.util.Map<UUID, String> коробка$чтоБыло = new java.util.HashMap<>();
    @Unique private static final java.util.Map<UUID, Integer> коробка$когдаБыло = new java.util.HashMap<>();

    @Unique
    private static void коробка$журнал(BoryaEntity who, String строка) {
        UUID id = who.getUUID();
        Integer когда = коробка$когдаБыло.get(id);
        if (строка.equals(коробка$чтоБыло.get(id)) && когда != null && who.tickCount - когда >= 0 && who.tickCount - когда < 200) return;
        коробка$чтоБыло.put(id, строка);
        коробка$когдаБыло.put(id, who.tickCount);
        McFriend.LOGGER.info(строка);
    }

    @WrapMethod(method = "/^\\u0432\\u041a\\u043e\\u0440\\u043e\\u0431\\u043a\\u0443$/", remap = false, require = 1)
    private boolean коробка(BoryaEntity who, ServerLevel мир, Mob от, boolean говорить, Operation<Boolean> исходно) {
        if (от == null && who.враги().нацелился(who) == null) {
            коробка$журнал(who, "Боря: коробка — злых нет, снова не окапываюсь");
            return false;
        }
        if (приТебе(who)) {
            коробка$журнал(who, "Боря: коробка — ты рядом и я цел, не окапываюсь, держусь за тобой");
            return false;
        }
        return исходно.call(who, мир, от, говорить);
    }

    @WrapMethod(method = "/^\\u0437\\u0430\\u0440\\u044b\\u0442\\u044c\\u0441\\u044f$/", remap = false, require = 1)
    private boolean нора(BoryaEntity who, ServerLevel мир, boolean говорить, Operation<Boolean> исходно) {
        if (приТебе(who)) {
            McFriend.LOGGER.info("Боря: нора — ты рядом и я цел, не зарываюсь");
            return false;
        }
        return исходно.call(who, мир, говорить);
    }

    /** Стрела на бегу к хозяину: было «прячусь на месте», если хозяин дальше 8 бл; теперь бежит дальше, пока хозяин в 12. */
    @WrapMethod(method = "/^\\u0441\\u0442\\u0440\\u0435\\u043b\\u0430\\u041d\\u0430\\u0411\\u0435\\u0433\\u0443$/", remap = false, require = 1)
    private boolean стрела(BoryaEntity who, Operation<Boolean> исходно) {
        if (приТебе(who)) return false;
        return исходно.call(who);
    }

    @WrapMethod(method = "/^\\u0437\\u043b\\u043e\\u0439\\u0423\\u041a\\u043e\\u0440\\u043e\\u0431\\u043a\\u0438$/", remap = false, require = 1)
    private static boolean злойУКоробки(BoryaEntity who, Operation<Boolean> исходно) {
        if (!исходно.call(who)) return false;
        Enemies враги = who.враги();
        if (враги.нацелился(who) != null) return true;
        for (Mob м : враги.злые()) {
            if (м.isAlive() && м.distanceTo(who) <= 16.0 && (Threat.наКого(м) == who || враги.видит(м))) return true;
        }
        return false;
    }
}
