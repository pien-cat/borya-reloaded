package net.donila.friend.task;

import java.lang.reflect.Field;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

/**
 * После загрузки мира восстанавливает уход домой с собственной рудой.
 * До сохранения Боря шёл домой потому, что «был занят» (поход); этот признак
 * не сохраняется, и после загрузки он вместо дома шёл за далёким игроком.
 * Срабатывает один раз, только в первые секунды после загрузки, и возвращает
 * признак «был занят» — дальше работает обычная логика «освободился без тебя»,
 * а не режим кнопки «Иди домой».
 */
public final class ДомойСРудой implements Task {
    private static final long ОКНО_ПОСЛЕ_ЗАГРУЗКИ = 100L;
    private static final Field БЫЛ_ЗАНЯТ;
    static {
        Field f = null;
        try {
            f = BoryaEntity.class.getDeclaredField("былЗанят");
            f.setAccessible(true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            McFriend.LOGGER.error("Боря: нет поля «былЗанят», возврат с рудой после загрузки отключён", e);
        }
        БЫЛ_ЗАНЯТ = f;
    }

    private long первыйТик = -1L;
    private boolean сделано;

    public String name() { return "возвращается с рудой"; }
    public int rank() { return 11; }

    public boolean claims(BoryaEntity who) {
        long сейчас = who.level().getGameTime();
        if (this.первыйТик < 0L) this.первыйТик = сейчас;
        if (this.сделано || БЫЛ_ЗАНЯТ == null || сейчас - this.первыйТик > ОКНО_ПОСЛЕ_ЗАГРУЗКИ) return false;
        Task current = who.tasks().current();
        return (current == null || current instanceof Follow || current instanceof NothingToDo)
            && !who.ordered() && !who.уДома() && !who.switched("ходить за мной")
            && !who.свояШахта().вПоходе() && who.дом().дом() != null
            && !who.кирка().своя(who).isEmpty()
            && who.level().getNearestPlayer(who, 60.0) == null;
    }

    public void begin(BoryaEntity who) {
        this.сделано = true;
        try {
            БЫЛ_ЗАНЯТ.setBoolean(who, true);
            McFriend.LOGGER.info("Боря: после загрузки с рудой, тебя рядом нет — пойду к дому");
        } catch (IllegalAccessException e) {
            McFriend.LOGGER.error("Боря: не удалось восстановить возврат с рудой", e);
        }
    }
    public void tick(BoryaEntity who) { }
    public boolean done(BoryaEntity who) { return true; }
    public void end(BoryaEntity who) { }
}
