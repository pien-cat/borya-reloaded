package net.donila.friend.task;

import java.util.Locale;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeMemory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Кнопка колеса «Проводи домой» (ты и Боря под землёй, у Бори есть дом): Боря идёт домой первым и ведёт.
 * Отстала дальше 8 бл — ждёт, оглядывается, зовёт; догнала (5 бл) — идёт дальше. Дороги нет — сперва
 * выбирается наверх своим ходом (ступени/выход из шахты умеет ходок), потом снова к дому.
 * Дома — «Пришли». Отмена: ты дальше 48 бл, другая кнопка колеса, 20 минут без толку.
 */
public final class ВедётДомой implements Task {
    static final int RANK = 16;
    static final double ЖДАТЬ = 8.0;
    static final double ДОГНАЛА = 5.0;
    static final double ПОТЕРЯЛ = 48.0;
    static final double ДОМА = 5.0;
    static final int СНОВА = 40;
    static final int ЗВАТЬ_НЕ_ЧАЩЕ = 200;
    static final int ОГЛЯНУТЬСЯ = 100;
    static final int ВСЕГО = 20 * 60 * 20;

    private boolean идёт;
    private UUID чей;
    private BlockPos дом;
    private int trip = -1;
    private int стоит;
    private int неВышло;
    private boolean ждёт;
    private int звалВ = -1000;
    private int началВ;
    private boolean наверх;
    private boolean пришли;

    @Override
    public String name() {
        return "ведёт домой";
    }

    @Override
    public String doing() {
        return this.ждёт ? "ждёт тебя" : (this.наверх ? "выбирается наверх, потом домой" : "ведёт тебя домой");
    }

    @Override
    public int rank() {
        return RANK;
    }

    public static ВедётДомой у(BoryaEntity who) {
        return who == null || who.tasks() == null ? null : who.tasks().найти(ВедётДомой.class);
    }

    public static boolean ведёт(BoryaEntity who) {
        ВедётДомой в = у(who);
        return в != null && в.идёт;
    }

    public static BlockPos гдеДом(BoryaEntity who) {
        HomeMemory.Дом д = who.дом().дом();
        return д == null ? null : BlockPos.containing(д.x(), д.низ(), д.z());
    }

    /** Ты и Боря под землёй (как считает дневник: ниже рельефа), не дальше 24 бл друг от друга, дом есть. */
    public static boolean можно(BoryaEntity who, Player ты) {
        if (!(who.level() instanceof ServerLevel мир) || ты.level() != мир || гдеДом(who) == null) return false;
        if (who.distanceTo((Entity)ты) > 24.0) return false;
        return Where.подЗемлёй(мир, ты.blockPosition()) && Where.подЗемлёй(мир, who.blockPosition());
    }

    public static boolean начать(BoryaEntity who, Player ты) {
        ВедётДомой в = у(who);
        BlockPos дом = гдеДом(who);
        if (в == null || дом == null) return false;
        в.идёт = true;
        в.чей = ты.getUUID();
        в.дом = дом;
        в.неВышло = 0;
        в.ждёт = false;
        в.наверх = false;
        в.пришли = false;
        в.началВ = who.tickCount;
        McFriend.LOGGER.info("Боря: «Проводи домой» — веду тебя домой, {}, {} бл", дом.toShortString(), String.format(Locale.ROOT, "%.0f", Math.sqrt(who.blockPosition().distSqr(дом))));
        СвоиРеплики.сказать(who, McFriend.id("wheel_lead_start"), null);
        return true;
    }

    public static void отменить(BoryaEntity who, String почему, String реплика) {
        ВедётДомой в = у(who);
        if (в == null || !в.идёт) return;
        в.идёт = false;
        McFriend.LOGGER.info("Боря: «Проводи домой» — бросил: {}", почему);
        if (реплика != null) СвоиРеплики.сказать(who, McFriend.id(реплика), null);
    }

    private Player ты(BoryaEntity who) {
        if (this.чей == null || !(who.level() instanceof ServerLevel мир)) return null;
        UUID кто = this.чей;
        Player ты = Хозяева.безФильтра(() -> мир.getPlayerByUUID(кто));
        return ты != null && ты.isAlive() && !ты.isSpectator() && ты.level() == мир ? ты : null;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!this.идёт) return false;
        if (!who.isAlive() || who.погиб() || who.isSleeping() || who.вОбмороке() || who.ordered()) return false;
        if (this.ты(who) == null) {
            отменить(who, "тебя нет в этом мире", null);
            return false;
        }
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.trip = -1;
        this.стоит = 0;
        this.ждёт = false;
        who.строить(true);
        who.вплавь(true);
        this.пойти(who);
    }

    private void пойти(BoryaEntity who) {
        who.hurry(false);
        boolean вышло;
        if (this.наверх && who.level() instanceof ServerLevel мир && Where.подЗемлёй(мир, who.blockPosition())) {
            вышло = who.выбратьсяНаверх();
        } else {
            this.наверх = false;
            вышло = who.sendTo(this.дом);
        }
        this.trip = вышло ? who.trip() : -1;
        if (!вышло) ++this.неВышло;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.идёт) return;
        Player ты = this.ты(who);
        if (ты == null) {
            отменить(who, "тебя нет в этом мире", null);
            return;
        }
        double даль = who.distanceTo((Entity)ты);
        if (даль > ПОТЕРЯЛ) {
            отменить(who, String.format(Locale.ROOT, "ты ушла далеко (%.0f бл)", даль), "wheel_lead_lost");
            return;
        }
        if (who.tickCount - this.началВ > ВСЕГО) {
            отменить(who, "20 минут не дошли", "wheel_lead_noway");
            return;
        }
        double доДома = Math.hypot(who.getX() - this.дом.getX() - 0.5, who.getZ() - this.дом.getZ() - 0.5);
        boolean дома = доДома <= ДОМА && Math.abs(who.getY() - this.дом.getY()) <= 4.0;
        if (дома) {
            if (this.идёт(who)) who.stop();
            this.trip = -1;
            who.eyes().смотреть((Entity)ты);
            if (даль <= ЖДАТЬ) {
                this.пришли = true;
                отменить(who, String.format(Locale.ROOT, "дошли, ты в %.1f бл", даль), "wheel_lead_home");
            } else if (who.tickCount - this.звалВ >= ЗВАТЬ_НЕ_ЧАЩЕ) {
                this.звалВ = who.tickCount;
                СвоиРеплики.сказать(who, McFriend.id("wheel_lead_wait"), null);
            }
            return;
        }
        if (даль > ЖДАТЬ || this.ждёт && даль > ДОГНАЛА) {
            if (!this.ждёт) {
                this.ждёт = true;
                McFriend.LOGGER.info("Боря: «Проводи домой» — ты отстала ({} бл), жду", String.format(Locale.ROOT, "%.1f", даль));
            }
            if (this.идёт(who)) who.stop();
            this.trip = -1;
            who.eyes().смотреть((Entity)ты);
            if (who.tickCount - this.звалВ >= ЗВАТЬ_НЕ_ЧАЩЕ) {
                this.звалВ = who.tickCount;
                СвоиРеплики.сказать(who, McFriend.id("wheel_lead_wait"), null);
            }
            return;
        }
        if (this.ждёт) {
            this.ждёт = false;
            McFriend.LOGGER.info("Боря: «Проводи домой» — догнала, идём дальше");
            this.пойти(who);
            return;
        }
        if (!this.идёт(who)) {
            if (++this.стоит >= СНОВА) {
                this.стоит = 0;
                if (this.неВышло >= 3 && !this.наверх && who.level() instanceof ServerLevel мир && Where.подЗемлёй(мир, who.blockPosition())) {
                    this.наверх = true;
                    this.неВышло = 0;
                    McFriend.LOGGER.info("Боря: «Проводи домой» — к дому дороги не нашёл, сперва наверх");
                }
                ++this.неВышло;
                this.пойти(who);
            }
        } else {
            this.стоит = 0;
            if (who.tickCount % ОГЛЯНУТЬСЯ == 0) {
                who.eyes().смотреть((Entity)ты);
            }
        }
    }

    private boolean идёт(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip && who.цельХода() != null;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.идёт(who)) who.stop();
        who.строить(false);
        who.вплавь(false);
        who.hurry(false);
        this.trip = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !this.идёт;
    }
}
