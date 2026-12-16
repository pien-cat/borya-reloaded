package net.donila.friend.task;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

/**
 * Дружба, узел «Встречает» (friend.встречает): тебя не было рядом (дальше 48 бл или не в игре) 5+ минут,
 * ты вернулась в 24 бл и Боря тебя видит — бросает безделье, бежит навстречу, прыгает, сердечки, радуется.
 * Опыт дружбе: +3 за встречу. Сама разлука считается в Разлука.tick (mixin ДружбаРазлука).
 */
public final class Встречает implements Task {
    public static final Identifier ВСТРЕЧА = McFriend.id("friend_meet");
    static final long РАЗЛУКА = 6000L;
    static final double ДАЛЕКО = 48.0;
    static final double ВИДНО = 24.0;
    static final long ЗАБЫТЬ = 3600L;
    /** Когда хозяин последний раз был рядом (≤ 48 бл). */
    private static final Map<BoryaEntity, Long> БЫЛ_РЯДОМ = Collections.synchronizedMap(new WeakHashMap<>());
    /** Когда хозяин вернулся после долгой разлуки (ждём встречи не дольше 3 мин). */
    private static final Map<BoryaEntity, Long> ВЕРНУЛСЯ = Collections.synchronizedMap(new WeakHashMap<>());
    private final Посылка посылка = new Посылка();
    private boolean кончил;
    private int начал;
    private int радуется = -1;

    static Player хозяин(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир)) return null;
        UUID х = Хозяева.хозяин(who);
        Player ты = х != null ? Хозяева.безФильтра(() -> мир.getPlayerByUUID(х)) : мир.getNearestPlayer(who, ДАЛЕКО);
        if (ты == null || !ты.isAlive() || ты.isSpectator() || ты.level() != мир) return null;
        return ты;
    }

    /** Раз в секунду (из Разлука.tick): помнить, когда ты была рядом. */
    public static void отметить(BoryaEntity who) {
        if (who.tickCount % 20 != 0 || !(who.level() instanceof ServerLevel мир)) return;
        long сейчас = мир.getGameTime();
        Player ты = хозяин(who);
        Long был = БЫЛ_РЯДОМ.get(who);
        if (был == null) { БЫЛ_РЯДОМ.put(who, сейчас); return; }
        boolean рядом = ты != null && ты.distanceTo(who) <= ДАЛЕКО;
        if (!рядом) { ВЕРНУЛСЯ.remove(who); return; }
        if (сейчас - был < РАЗЛУКА) { БЫЛ_РЯДОМ.put(who, сейчас); return; }
        Long с = ВЕРНУЛСЯ.putIfAbsent(who, сейчас);
        if (с != null && сейчас - с > ЗАБЫТЬ) { // встречи так и не вышло — забыть
            БЫЛ_РЯДОМ.put(who, сейчас);
            ВЕРНУЛСЯ.remove(who);
        }
    }

    /** Уже встретились иначе (РеакцииИгрока: «давно тебя не было») — второй встречи не надо. */
    static void уже(BoryaEntity who) {
        БЫЛ_РЯДОМ.put(who, who.level().getGameTime());
        ВЕРНУЛСЯ.remove(who);
    }

    public static void реплики() {
        if (Lines.сколько(ВСТРЕЧА) > 0) return;
        String файл = "assets/mcfriend/lines/" + ВСТРЕЧА.getPath() + ".md";
        try (InputStream in = Lines.class.getClassLoader().getResourceAsStream(файл)) {
            if (in == null) { McFriend.LOGGER.warn("Боря: нет файла реплик {}", файл); return; }
            List<String> строки = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList();
            Method м = Lines.class.getDeclaredMethod("разобрать", Identifier.class, List.class);
            м.setAccessible(true);
            м.invoke(null, ВСТРЕЧА, строки);
        } catch (Exception e) {
            McFriend.LOGGER.warn("Боря: реплики {} не разобрались: {}", файл, e.toString());
        }
    }

    @Override
    public String name() {
        return "встречает тебя";
    }

    @Override
    public int rank() {
        return 10;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !ВЕРНУЛСЯ.containsKey(who)) return false;
        if (!who.tasks().безДела() || who.isSleeping() || who.вОбмороке() || who.isInWater()) return false;
        if (!OpenSkills.открыт("friend", "встречает")) return false;
        Player ты = хозяин(who);
        Long был = БЫЛ_РЯДОМ.get(who);
        return ты != null && был != null && мир.getGameTime() - был >= РАЗЛУКА && ты.distanceTo(who) <= ВИДНО && Sights.видитТебя((Entity) who, (Entity) ты);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.начал = who.tickCount;
        this.радуется = -1;
        this.посылка.сброс();
        Long был = БЫЛ_РЯДОМ.get(who);
        long минут = был == null ? 0 : (who.level().getGameTime() - был) / 1200L;
        McFriend.LOGGER.info("Боря: встречает — тебя не было {} мин, бегу навстречу", минут);
        long сейчас = who.level().getGameTime();
        БЫЛ_РЯДОМ.put(who, сейчас);
        ВЕРНУЛСЯ.remove(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        Player ты = хозяин(who);
        if (ты == null || who.tickCount - this.начал > 400) {
            this.кончил = true;
            return;
        }
        who.getLookControl().setLookAt(ты.getX(), ты.getEyeY(), ты.getZ());
        if (this.радуется < 0) {
            if (ты.distanceTo(who) > 3.0) {
                this.посылка.кТебе(who, ты.blockPosition(), ты.position(), 2.0);
                return;
            }
            who.stop();
            this.радуется = who.tickCount;
            Встречает.реплики();
            Remark.сказать(who, ВСТРЕЧА, this);
            UUID чей = Хозяева.хозяин(who);
            Runnable опыт = () -> НовыеВетки.опыт("friend", 3, "встреча");
            if (чей != null) Хозяева.дляНавыков(чей, опыт);
            else опыт.run();
        }
        int т = who.tickCount - this.радуется;
        if (т % 12 == 0 && т <= 36) {
            who.getJumpControl().jump();
            мир.sendParticles(ParticleTypes.HEART, who.getX(), who.getY() + 2.0, who.getZ(), 2, 0.4, 0.3, 0.4, 0.05);
        }
        if (т > 50) this.кончил = true;
    }

    @Override
    public void end(BoryaEntity who) {
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
