package net.donila.friend.debug;

import java.nio.file.Path;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Ротация клиентского журнала действий — на потоке клиента, где он и пишется. */
final class ПределЖурналовКлиент {
    private static int тиков;

    static void register(Path корень) {
        ClientTickEvents.END_CLIENT_TICK.register(клиент -> {
            if (++тиков % 200 != 0) return;
            try {
                if (ПределЖурналов.большой(корень.resolve("действия").resolve("клиент")))
                    ПределЖурналов.сменить(ActionLog.class, "писательКлиента", "действия/клиент");
            } catch (Exception беда) {
                McFriend.LOGGER.warn("Предел журналов Бори (клиент): {}", беда.toString());
            }
        });
    }
}
