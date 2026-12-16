package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

/**
 * Дружба, узел «Прикрывает» (friend.прикрывает, 10.12). Злой моб ударил тебя (последние 3 с), Боря не дальше 48 бл —
 * бросает любое обычное дело (рубку, шахту, грядки, «за тобой») и бежит к тебе, встаёт между тобой и мобом.
 * Драку не заменяет: если у Бори открыт «Бой» и он видит моба и уверен в себе, драка (она важнее) перехватывает сама.
 * Без «Боя» или когда драться не решается — просто стоит рядом, загораживая. Прикрывает, пока тебя бьют, и ещё 5 с;
 * не дольше 20 с за раз. Не трогает: огонь, обморок, драку, бегство, работу на высоте (Wood.держит).
 * Опыт дружбе: +2 за подоспел (не чаще раза в минуту). Мультиплеер: только своего хозяина.
 */
public final class Прикрывает implements Task {
    public static final Identifier БЕГУ = McFriend.id("friend_cover");
    static final double ДАЛЬШЕ_НЕТ = 48.0;
    static final int БИЛИ_НЕДАВНО = 60;
    static final int ОТБИЛИСЬ = 100;
    static final int НЕ_ДОЛЬШЕ = 400;
    private final Посылка посылка = new Посылка();
    private boolean кончил;
    private int начал;
    private boolean подоспел;
    private long опытС = Long.MIN_VALUE / 2;

    @Override
    public String name() {
        return "прикрывает тебя";
    }

    @Override
    public int rank() {
        return 54; // ниже бегства (55), драки (56), огня и обморока; выше всех обычных дел
    }

    /** Злой моб, который бил хозяина последние 3 с, или null. */
    static Mob обидчик(Player ты, int недавно) {
        LivingEntity кто = ты.getLastHurtByMob();
        if (!(кто instanceof Mob м) || !м.isAlive() || м.level() != ты.level()) return null;
        if (ты.tickCount - ты.getLastHurtByMobTimestamp() > недавно || !Enemies.злой(м)) return null;
        return м;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (who.tickCount % 5 != 0 || !(who.level() instanceof ServerLevel)) return false;
        if (!who.isAlive() || who.погиб() || who.isSleeping() || who.вОбмороке() || who.ordered() || who.isOnFire()) return false;
        if (who.tasks().current() instanceof Fight || !OpenSkills.открыт("friend", "прикрывает")) return false;
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.isCreative() || ты.distanceTo(who) > ДАЛЬШЕ_НЕТ) return false;
        return обидчик(ты, БИЛИ_НЕДАВНО) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.подоспел = false;
        this.начал = who.tickCount;
        this.посылка.сброс();
        Player ты = Встречает.хозяин(who);
        Mob м = ты == null ? null : обидчик(ты, БИЛИ_НЕДАВНО);
        if (ты == null || м == null) { this.кончил = true; return; }
        McFriend.LOGGER.info("Боря: прикрывает — тебя бьёт {}, я в {} бл, бегу", м.getName().getString(), String.format("%.1f", who.distanceTo(ты)));
        СвоиРеплики.сказать(who, БЕГУ, ты);
        who.hurry(true);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        Player ты = Встречает.хозяин(who);
        if (ты == null || who.isOnFire() || who.tickCount - this.начал > НЕ_ДОЛЬШЕ) { this.кончил = true; return; }
        Mob м = обидчик(ты, ОТБИЛИСЬ);
        if (м == null) {
            McFriend.LOGGER.info("Боря: прикрывает — отбились (тебя не бьют 5 с)");
            this.кончил = true;
            return;
        }
        Vec3 кМобу = м.position().subtract(ты.position());
        double д = кМобу.length();
        Vec3 точка = д < 0.5 ? ты.position() : ты.position().add(кМобу.normalize().scale(Math.min(1.5, д / 2.0)));
        if (who.position().distanceTo(точка) > 2.0) {
            this.посылка.кТебе(who, BlockPos.containing(точка), точка, 1.0);
            return;
        }
        who.stop();
        who.getLookControl().setLookAt(м.getX(), м.getEyeY(), м.getZ());
        if (!this.подоспел) {
            this.подоспел = true;
            McFriend.LOGGER.info("Боря: прикрывает — подоспел, стою между тобой и {} (за {} тиков)", м.getName().getString(), who.tickCount - this.начал);
            if (мир.getGameTime() >= this.опытС) {
                this.опытС = мир.getGameTime() + 1200L;
                UUID чей = Хозяева.хозяин(who);
                Runnable опыт = () -> НовыеВетки.опыт("friend", 2, "прикрыл");
                if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.hurry(false);
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    public boolean подоспел() {
        return this.подоспел;
    }
}
