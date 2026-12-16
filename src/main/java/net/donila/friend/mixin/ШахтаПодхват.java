package net.donila.friend.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.Привычки;
import net.donila.friend.task.Шахта;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Привычки, подхват шахты: ты копаешь под землёй, а Боря при спуске был занят (поэтому не попросился) и теперь освободился —
 * просится с тобой сейчас, как при спуске (дальше всё как в бете: идёт к тебе, ждёт «Пошли»/«Нет» колесом).
 * Не просится, если уже с тобой, уже просился, недавно сказали «Нет» (5 мин) или навыка шахты нет.
 */
@Mixin(value = Шахта.class, remap = false)
public abstract class ШахтаПодхват implements Привычки.ПроситсяСам {
    @Shadow private boolean внизу;
    @Shadow private boolean просится;
    @Shadow private boolean ждётОтвета;
    @Shadow private boolean вместе;
    @Shadow private long непроситьДо;

    @Override
    public boolean попроситьсяСейчас(BoryaEntity who) {
        if (!this.внизу || this.просится || this.вместе || !OpenSkills.шахта()) return false;
        if (who.level().getGameTime() < this.непроситьДо) return false;
        this.просится = true;
        this.ждётОтвета = false;
        McFriend.LOGGER.info("Боря: привычки — ты копаешь под землёй, я освободился — попрошусь с тобой");
        return true;
    }
}
