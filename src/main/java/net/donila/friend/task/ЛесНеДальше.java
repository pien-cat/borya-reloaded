package net.donila.friend.task;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wood.Request;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * T25-3: «Добудь дерева» — рядом всё вырублено, Боря шёл к лесу за 140 бл; по пути «сперва наверх»
 * затирал путь к лесу, и нетДеревьев() решал «деревьев нет и в 256 блоках». Теперь:
 *  - лес запоминается, потерянный путь к нему строится заново (не больше 3 раз, пока не вышло время похода);
 *  - по просьбе игрока Боря не идёт к лесу дальше 96 бл от игрока — честно говорит, что деревьев нет.
 * Вызывается из mixin/ЛесНеДальше в начале Wood.нетДеревьев.
 */
public final class ЛесНеДальше {
    static final double ОТ_ТЕБЯ = 96.0;
    static final int ПОВТОРОВ = 3;
    private static final Map<Wood, BlockPos> ЛЕС = new WeakHashMap<>();
    private static final Map<Wood, Integer> ПОВТОРЫ = new WeakHashMap<>();
    private static Field trip, идтиДо, паузаДо;
    private static Method послать;

    private ЛесНеДальше() {
    }

    /** true — дело решено здесь, оригинал не выполнять. */
    public static boolean перехватить(Wood w, BoryaEntity who, ServerLevel мир, Request р) {
        try {
            if (!р.далеко) {
                ПОВТОРЫ.remove(w);
                ЛЕС.remove(w);
                boolean себеБезДома = р.себе && who.дом().дом() == null;
                if (себеБезДома) return false;
                BlockPos лес = Wood.лесПоКарте(мир, р.откуда);
                if (лес == null) return false;
                ServerPlayer ты = р.себе ? null : Wood.игрок(мир, р);
                if (ты != null) {
                    double даль = Math.hypot(ты.getX() - лес.getX() - 0.5, ты.getZ() - лес.getZ() - 0.5);
                    if (даль > ОТ_ТЕБЯ) {
                        McFriend.LOGGER.info("Боря: дрова — ближайший лес у {} в {} бл от тебя — так далеко не пойду", лес.toShortString(), (int)даль);
                        р.бросил = "лес далеко";
                        р.шаг = Request.Шаг.ОТДАТЬ;
                        return true;
                    }
                }
                ЛЕС.put(w, лес);
                return false;
            }
            BlockPos лес = ЛЕС.get(w);
            if (лес == null) return false;
            поля();
            long сейчас = мир.getGameTime();
            if (сейчас >= идтиДо.getLong(w)) return false;
            int t = trip.getInt(w);
            if (t >= 0 && who.trip() == t) return false;
            if (who.blockPosition().distSqr(лес) <= 24 * 24) return false;
            int n = ПОВТОРЫ.merge(w, 1, Integer::sum);
            if (n > ПОВТОРОВ) return false;
            if (!(boolean)послать.invoke(w, who, лес)) return false;
            паузаДо.setLong(w, сейчас + 40L);
            McFriend.LOGGER.info("Боря: дрова — путь к лесу у {} потерялся, иду снова ({} из {})", лес.toShortString(), n, ПОВТОРОВ);
            return true;
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.warn("Боря: дрова — ЛесНеДальше не сработал", e);
            return false;
        }
    }

    private static void поля() throws ReflectiveOperationException {
        if (послать != null) return;
        trip = Wood.class.getDeclaredField("trip");
        идтиДо = Wood.class.getDeclaredField("идтиДо");
        паузаДо = Wood.class.getDeclaredField("паузаДо");
        Method м = Wood.class.getDeclaredMethod("послать", BoryaEntity.class, BlockPos.class);
        trip.setAccessible(true);
        идтиДо.setAccessible(true);
        паузаДо.setAccessible(true);
        м.setAccessible(true);
        послать = м;
    }
}
