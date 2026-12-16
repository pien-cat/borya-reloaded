package net.donila.friend.mixin;

import java.util.Map;
import net.donila.friend.McFriend;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.УчёбаКирки;
import net.donila.friend.talk.Remark;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Учёба кирке: после твоей добычи — «понял, ещё одну» / «это я уже видел».
 * Отметки 3–4 (10.12): засчитывает и без показа; «уже видел» реже; после двух руд — сколько минут осталось, третья — молча.
 */
@Mixin(value = Кирка.class, remap = false)
public abstract class УчёбаКиркиДобыл {
    @Inject(method = "/^\\u0442\\u044b\\u0414\\u043e\\u0431\\u044b\\u043b$/", at = @At("HEAD"), remap = false, require = 1)
    private void до(ServerLevel мир, BoryaEntity who, Player ты, BlockPos где, BlockState что, CallbackInfo ci) {
        УчёбаКирки.БЫЛО.set(MineProgress.рудыУчёбы().size());
    }

    @Inject(method = "/^\\u0442\\u044b\\u0414\\u043e\\u0431\\u044b\\u043b$/", at = @At("RETURN"), remap = false, require = 1)
    private void после(ServerLevel мир, BoryaEntity who, Player ты, BlockPos где, BlockState что, CallbackInfo ci) {
        Integer было = УчёбаКирки.БЫЛО.get();
        УчёбаКирки.БЫЛО.remove();
        if (было == null || !OpenSkills.шахта() || ты.distanceTo(who) > 20.0) return;
        ПодЗемлёй.Руда р = ПодЗемлёй.руда(что);
        if (р == null) return;
        // Отметка 3 (10.12): уголь, добытый при Боре без его показа, не засчитывался. Теперь — любая руда в 20 бл у него на глазах.
        if (!Кирка.умеет() && MineProgress.рудыУчёбы().size() == было && !MineProgress.рудыУчёбы().contains(р.метка) && who.hasLineOfSight(ты)
                && MineProgress.плюсРуда(р.метка)) {
            McFriend.LOGGER.info("Боря: учёба кирке — ты добыл {} при мне (без показа), засчитал (всего {} {})", р.метка, MineProgress.рудыУчёбы().size(), MineProgress.рудыУчёбы());
        }
        int стало = MineProgress.рудыУчёбы().size();
        УчёбаКирки.реплики();
        if (стало > было) {
            boolean пора = Кирка.пораУчиться();
            if (!пора && стало > 2) {
                McFriend.LOGGER.info("Боря: учёба кирке — понял {} ({} руд), про руды уже сказал — молчу, вместе ещё {}", р.метка, стало, УчёбаКирки.осталосьМинут());
                return;
            }
            var вид = пора ? УчёбаКирки.ГОТОВ : (стало >= 2 ? УчёбаКирки.ПОНЯЛ2 : УчёбаКирки.ПОНЯЛ1);
            who.said().забыть(вид);
            String минут = УчёбаКирки.осталосьМинут();
            boolean сказал = Remark.сказать(who, вид, null, Set.of(), Set.of(), Map.of("руда", р.название, "минут", минут, "руд", String.valueOf(стало)));
            McFriend.LOGGER.info("Боря: учёба кирке — понял {} ({} из 2), вместе ещё {}, сказал={}", р.метка, стало, пора ? "0" : минут, сказал);
        } else if (!Кирка.умеет() && MineProgress.рудыУчёбы().contains(р.метка) && стало < 2) {
            if (!УчёбаКирки.ужеМожно(who, где)) {
                McFriend.LOGGER.info("Боря: учёба кирке — {} уже видел, молчу (раз в минуту и раз на жилу)", р.метка);
                return;
            }
            who.said().забыть(УчёбаКирки.УЖЕ);
            boolean сказал = Remark.сказать(who, УчёбаКирки.УЖЕ, null);
            McFriend.LOGGER.info("Боря: учёба кирке — {} уже видел, сказал={}", р.метка, сказал);
        }
    }
}
