package net.donila.friend.home;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.task.Sleep;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.entity.EntityTypeTest;

/**
 * Пропуск ночи, пока Боря не спит. Копия класса беты.
 * Карточка 305: учитываются Бори, чей хозяин сейчас в этом мире (и ничейные); Бори ушедших игроков
 * ночь не держат. Надпись «Боря злится / не нашёл кровать / идёт / засыпает» каждый спящий видит про своего
 * Борю (если своего нет — про всех). «Проверить кровать» идёт как в тике Бори — «ты» его хозяин.
 */
public final class NightSkip {
    static final int НАДПИСЬ_КАЖДЫЕ = 20;
    public static final String ИДЁТ = "mcfriend.sleep.borya_going";
    public static final String ЗАСЫПАЕТ = "mcfriend.sleep.borya_falling_asleep";
    public static final String ЗЛИТСЯ = "mcfriend.sleep.borya_angry";
    public static final String НЕ_НАШЁЛ = "mcfriend.sleep.borya_no_bed";
    public static volatile String надпись;
    public static volatile long надписьКогда = -1L;

    private NightSkip() {
    }

    public static boolean можно(ServerLevel мир) {
        List<ServerPlayer> игроки = Хозяева.безФильтра(() -> new ArrayList<>(мир.players()));
        List<BoryaEntity> бори = new ArrayList<>();
        for (BoryaEntity б : мир.getEntities(EntityTypeTest.forClass(BoryaEntity.class), LivingEntity::isAlive)) {
            UUID х = Хозяева.хозяин(б);
            if (х == null || игроки.stream().anyMatch(и -> х.equals(и.getUUID()))) бори.add(б);
        }
        if (бори.isEmpty()) return true;
        boolean спятВсе = true;
        for (BoryaEntity боря : бори) {
            if (Sleep.спитДолго(боря) || боря.вОбмороке()) continue;
            спятВсе = false;
        }
        if (спятВсе) return true;
        if (мир.getGameTime() % 20L == 0L) {
            String общий = null;
            for (ServerPlayer игрок : игроки) {
                if (!игрок.isSleeping()) continue;
                List<BoryaEntity> свои = new ArrayList<>();
                for (BoryaEntity б : бори) if (игрок.getUUID().equals(Хозяева.хозяин(б))) свои.add(б);
                String ключ = NightSkip.ключ(мир, свои.isEmpty() ? бори : свои);
                игрок.sendOverlayMessage(Component.translatable(ключ));
                if (общий == null) общий = ключ;
            }
            надпись = общий != null ? общий : NightSkip.ключ(мир, бори);
            надписьКогда = мир.getGameTime();
        }
        return false;
    }

    private static String ключ(ServerLevel мир, List<BoryaEntity> бори) {
        boolean ненашёл = false, идёт = false, злится = false;
        for (BoryaEntity боря : бори) {
            if (Sleep.спитДолго(боря) || боря.isSleeping() || боря.вОбмороке()) continue;
            if (мир.getGameTime() < боря.обиделсяДо()) { злится = true; continue; }
            Хозяева.какВТике(боря, () -> боря.кровать().проверить(боря));
            if (Sleep.идётСпать(боря)) { идёт = true; continue; }
            ненашёл = true;
        }
        return злится ? ЗЛИТСЯ : (ненашёл ? НЕ_НАШЁЛ : (идёт ? ИДЁТ : ЗАСЫПАЕТ));
    }
}
