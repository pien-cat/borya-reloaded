package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

/** Журнал для mixin'а ЕдаДошла: следит за едой, брошенной игроку, и пишет, если через 5 с она ещё лежит. */
public final class ЕдаБроски {
    public static int было;
    public static ServerPlayer кому;
    private static final List<Бросок> БРОСКИ = new ArrayList<>();
    private static boolean подключено;

    private record Бросок(ItemEntity вещь, ServerPlayer кому, long когда, Vec3 откуда, boolean видел) {}

    private ЕдаБроски() {}

    public static void следить(ItemEntity вещь, ServerPlayer кому, long когда, Vec3 откуда, boolean видел) {
        БРОСКИ.add(new Бросок(вещь, кому, когда, откуда, видел));
        if (!подключено) { подключено = true; ServerTickEvents.END_SERVER_TICK.register(с -> проверить()); }
    }

    private static void проверить() {
        if (БРОСКИ.isEmpty()) return;
        БРОСКИ.removeIf(б -> {
            if (б.вещь().isRemoved()) return true;
            long сейчас = б.вещь().level().getGameTime();
            if (сейчас - б.когда() < 100) return false;
            McFriend.LOGGER.info("Боря: «Найди еды» — еда не дошла: {} ×{} лежит в {}, ты в {} (бросал из {}, видел тебя={})",
                б.вещь().getItem().getHoverName().getString(), б.вещь().getItem().getCount(), т(б.вещь().position()),
                т(б.кому().position()), т(б.откуда()), б.видел());
            return true;
        });
    }

    private static String т(Vec3 v) { return String.format(Locale.ROOT, "%.1f %.1f %.1f", v.x, v.y, v.z); }
}
