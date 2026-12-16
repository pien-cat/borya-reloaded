package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Замер кадров. Было: строка в latest.log на каждый кадр дольше 40 мс, без предела частоты (T23).
 * Стало: построчно — только кадры от 100 мс и не больше 5 строк в минуту; итог за минуту как прежде.
 */
@Environment(value = EnvType.CLIENT)
public final class FrameMeter {
    private static final double LOUD_MS = 40.0;
    private static final double AWFUL_MS = 100.0;
    private static final int СТРОК_В_МИНУТУ = 5;
    private static final long WINDOW_NS = 60_000_000_000L;
    private static long previous;
    private static long windowBegan;
    private static int stalls;
    private static int written;
    private static double worst;

    private FrameMeter() {}

    public static void frame(МирКисть.Кадр context) {
        long now = System.nanoTime();
        if (previous == 0L || now - previous > 1_000_000_000L) {
            previous = now;
            windowBegan = now;
            return;
        }
        double ms = (now - previous) / 1_000_000.0;
        previous = now;
        if (ms >= LOUD_MS) {
            ++stalls;
            worst = Math.max(worst, ms);
            if (ms >= AWFUL_MS && written < СТРОК_В_МИНУТУ) {
                ++written;
                McFriend.LOGGER.warn("КАДР ЗАСТРЯЛ: {} мс — это уже видно невооружённым глазом", String.format("%.0f", ms));
            }
        }
        if (now - windowBegan >= WINDOW_NS) {
            if (stalls > 0) McFriend.LOGGER.warn("ЗА МИНУТУ: застреваний {}, самое долгое {} мс", stalls, String.format("%.0f", worst));
            windowBegan = now;
            stalls = 0;
            written = 0;
            worst = 0.0;
        }
    }
}
