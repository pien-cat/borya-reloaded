package net.donila.friend.task;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wheel.Wheel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Просьба из дома «Накопай угля» (12.12): тот же поход в свою шахту, что «Сходи в шахту», но Боря берёт только уголь —
 * ищет и копает только угольные жилы, в счёт похода идёт только уголь, вся норма — на верхнем этаже (y 16, ниже нуля угля почти нет).
 * Шахта ушла ниже нуля, а норма не набрана — возвращается с тем, что есть. Отдельных просьб про железо, алмазы и прочее нет.
 * Кнопка в «Попросить…» рядом с «Сходи в шахту», условия те же (узел «сам», не далеко от дома, не ранен, не замурован…).
 */
public final class УгольПоход {
    public static final String КНОПКА = "уголь";
    public static final Identifier ИДУ = net.donila.friend.McFriend.id("mine_coal_go");
    public static final String КЛЮЧ = "mcfriend_уголь";
    private static final Set<СвояШахта.Поход> УГОЛЬНЫЕ = Collections.newSetFromMap(new WeakHashMap<>());
    /** Кирка ищет руду для угольного похода (на время Кирка.искать). */
    private static boolean ищемУголь;

    private УгольПоход() {}

    public static boolean угольный(СвояШахта.Поход п) {
        return п != null && УГОЛЬНЫЕ.contains(п);
    }

    public static void отметить(СвояШахта.Поход п) {
        if (п == null) return;
        УГОЛЬНЫЕ.add(п);
        // вся норма — на верхний пояс: ниже нуля угля нет
        int всего = 0;
        for (int i = 0; i < п.доля.length; i++) { всего += п.доля[i]; п.доля[i] = 0; }
        п.доля[0] = Math.max(1, всего);
    }

    /** После загрузки мира: доли уже сохранены как надо — только метка. */
    public static void отметитьЗагруженный(СвояШахта.Поход п) {
        if (п != null) УГОЛЬНЫЕ.add(п);
    }

    /** Пояс ниже верхнего, а норма не набрана: угля больше не будет — домой с тем, что есть. */
    public static void нижеНуля(СвояШахта.Поход п, int пояс) {
        if (пояс < 1 || п.доля[0] <= п.добыто[0]) return;
        McFriend.LOGGER.info("Боря: уголь — шахта ушла ниже нуля, угля {} из {}: хватит, иду домой", п.добыто[0], п.доля[0]);
        п.доля[0] = п.добыто[0];
    }

    public static boolean вСчёт(СвояШахта.Поход п, int пояс, ПодЗемлёй.Руда какая) {
        return какая == ПодЗемлёй.Руда.УГОЛЬ && п.надо(пояс);
    }

    public static void искать(BoryaEntity who) {
        ищемУголь = угольный(who.свояШахта().поход());
    }

    public static void нашёл() {
        ищемУголь = false;
    }

    /** Во время поиска для угольного похода — годится только уголь. */
    public static boolean неУголь(BlockState s) {
        return ищемУголь && ПодЗемлёй.руда(s) != ПодЗемлёй.Руда.УГОЛЬ;
    }

    public static String нельзя(BoryaEntity боря) {
        String нельзя = Wheel.вШахтуНельзя(боря);
        if (!нельзя.isEmpty()) return нельзя;
        if (боря.level() instanceof ServerLevel мир && Wood.дождь(мир, боря)) return "Пойдёт после дождя";
        return "";
    }

    /** Кнопка нажата: в поход за углём. */
    public static boolean пойти(ServerPlayer игрок, BoryaEntity боря) {
        ServerLevel мир = игрок.level();
        Wheel.вШахтуПойти(боря, игрок.getUUID(), мир.getGameTime());
        СвояШахта.Поход п = боря.свояШахта().поход();
        if (п == null) return false;
        отметить(п);
        СвоиРеплики.сказать(боря, ИДУ, (Player) игрок);
        McFriend.LOGGER.info("Боря: колесо — «Накопай угля»: только уголь, норма {}", п.доля[0]);
        return true;
    }
}
