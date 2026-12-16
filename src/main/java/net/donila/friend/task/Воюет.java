package net.donila.friend.task;

import java.util.Locale;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.food.Food;
import net.donila.friend.meter.Meter;
import net.donila.friend.meter.Tiredness;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Кнопка колеса «Повоюем» (только ночью, в обычном мире, с открытой веткой «Бой»): до рассвета или до
 * «Хватит воевать» Боря держится рядом с тобой, сам выбирает злого в 16 бл от тебя и идёт его бить
 * (саму драку ведёт Fight — оружие из мешка, лук, крипер «бей и беги»; см. mixin/ВойнаВДраке),
 * от обычных злых не прячется (mixin/ВойнаБезСтраха), раненый отступает и ест из мешка.
 * На рассвете говорит и возвращается к обычной жизни.
 */
public final class Воюет implements Task {
    static final int RANK = 16;
    public static final double ОТ_ТЕБЯ = 16.0;
    static final double ДО_ЗЛОГО = 28.0;
    static final double РЯДОМ = 4.0;
    static final double ДАЛЕКО = 40.0;
    static final int ЕСТЬ_НЕ_ЧАЩЕ = 100;
    static final int В_АТАКУ_НЕ_ЧАЩЕ = 300;

    private boolean идёт;
    private UUID чей;
    private int trip = -1;
    private int шёлВ;
    private int прыгалВ = -1000;
    private int елВ = -1000;
    private int вАтакуВ = -1000;
    private UUID последний;
    private int злыхПобито;

    @Override
    public String name() {
        return "воюет";
    }

    @Override
    public String doing() {
        return "рядом с тобой, ищет злых";
    }

    @Override
    public int rank() {
        return RANK;
    }

    /** Занятие этого Бори (null — нет). */
    public static Воюет у(BoryaEntity who) {
        return who == null || who.tasks() == null ? null : who.tasks().найти(Воюет.class);
    }

    public static boolean ночь(Level мир) {
        return мир instanceof ServerLevel с && Sleep.ночь(с) && мир.dimension() == Level.OVERWORLD;
    }

    /** Режим «Повоюем» включён (и ещё ночь). */
    public static boolean идёт(BoryaEntity who) {
        Воюет в = у(who);
        return в != null && в.идёт && ночь(who.level());
    }

    /** Включён ли режим вообще (для кнопки «Хватит воевать»). */
    public static boolean включён(BoryaEntity who) {
        Воюет в = у(who);
        return в != null && в.идёт;
    }

    public static void начать(BoryaEntity who, Player ты) {
        Воюет в = у(who);
        if (в == null) return;
        в.идёт = true;
        в.чей = ты.getUUID();
        в.злыхПобито = 0;
        в.последний = null;
        McFriend.LOGGER.info("Боря: «Повоюем» — до рассвета рядом с тобой бью злых");
        СвоиРеплики.сказать(who, McFriend.id("wheel_war_start"), null);
    }

    public static void хватит(BoryaEntity who, String почему, String реплика) {
        Воюет в = у(who);
        if (в == null || !в.идёт) return;
        в.идёт = false;
        McFriend.LOGGER.info("Боря: «Повоюем» кончилось — {}", почему);
        if (реплика != null) СвоиРеплики.сказать(who, McFriend.id(реплика), null);
    }

    /** Хозяин режима, если он в этом мире и жив. */
    public static Player ты(BoryaEntity who) {
        Воюет в = у(who);
        if (в == null || в.чей == null || !(who.level() instanceof ServerLevel мир)) return null;
        UUID кто = в.чей;
        Player ты = Хозяева.безФильтра(() -> мир.getPlayerByUUID(кто));
        return ты != null && ты.isAlive() && !ты.isSpectator() && ты.level() == мир ? ты : null;
    }

    /** Злой, которого Боря пойдёт бить сам: в 16 бл от тебя, не дальше 28 от Бори, не шипящий крипер. */
    public static Mob цель(BoryaEntity who) {
        if (!идёт(who) || who.ранен() || !who.нораОткрыть().isEmpty()) return null;
        Player ты = ты(who);
        if (ты == null) return null;
        Mob лучший = null;
        double ближе = Double.MAX_VALUE;
        for (Mob м : who.враги().злые()) {
            if (!м.isAlive() || !Enemies.злой(м) || м.level() != who.level()) continue;
            if (м instanceof Creeper && Enemies.шипит(м)) continue;
            double отТебя = м.distanceTo((Entity)ты);
            double отБори = м.distanceTo((Entity)who);
            if (отТебя > ОТ_ТЕБЯ || отБори > ДО_ЗЛОГО) continue;
            if (!who.hasLineOfSight((Entity)м) && отБори > 6.0) continue;
            double цена = отБори + отТебя * 0.5;
            if (цена < ближе) {
                ближе = цена;
                лучший = м;
            }
        }
        if (лучший != null) {
            who.враги().заметил(лучший);
            Воюет в = у(who);
            if (в != null && !лучший.getUUID().equals(в.последний)) {
                в.последний = лучший.getUUID();
                McFriend.LOGGER.info("Боря: «Повоюем» — иду на {} ({} бл от тебя, {} бл от меня)", лучший.getName().getString(), String.format(Locale.ROOT, "%.1f", лучший.distanceTo((Entity)ты)), String.format(Locale.ROOT, "%.1f", лучший.distanceTo((Entity)who)));
                if (who.tickCount - в.вАтакуВ >= В_АТАКУ_НЕ_ЧАЩЕ) {
                    в.вАтакуВ = who.tickCount;
                    СвоиРеплики.сказать(who, McFriend.id("wheel_war_charge"), null);
                }
            }
        }
        return лучший;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!this.идёт) return false;
        if (!this.живИСвободен(who)) return false;
        if (!ночь(who.level())) {
            хватит(who, "рассвело", "wheel_war_dawn");
            return false;
        }
        if (ты(who) == null) {
            хватит(who, "тебя нет рядом в этом мире", null);
            return false;
        }
        return true;
    }

    private boolean живИСвободен(BoryaEntity who) {
        return who.isAlive() && !who.погиб() && !who.isSleeping() && !who.вОбмороке() && !who.ordered();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.trip = -1;
        this.шёлВ = -1000;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.идёт) return;
        if (!ночь(who.level())) {
            хватит(who, "рассвело", "wheel_war_dawn");
            return;
        }
        Player ты = ты(who);
        if (ты == null) {
            хватит(who, "тебя нет рядом в этом мире", null);
            return;
        }
        this.поесть(who);
        double даль = who.distanceTo((Entity)ты);
        if (даль > ДАЛЕКО && who.tickCount - this.прыгалВ >= 40) {
            this.прыгалВ = who.tickCount;
            if (Teleport.поближе(who, ты)) {
                this.trip = -1;
                return;
            }
        }
        if (даль > РЯДОМ) {
            if (!this.шагает(who) || who.tickCount - this.шёлВ >= 20) {
                who.hurry(даль > 8.0);
                if (who.sendTo(ты.blockPosition())) {
                    this.trip = who.trip();
                    this.шёлВ = who.tickCount;
                }
            }
        } else if (this.шагает(who) && даль <= 2.5) {
            who.stop();
            this.trip = -1;
        }
        if (!this.шагает(who) && who.tickCount % 20 == 0) {
            Mob злой = who.враги().ближний(who, 16.0);
            who.eyes().смотреть((Entity)(злой != null ? злой : ты));
        }
    }

    /** Ранен, злых в 8 бл нет — съесть что-нибудь из мешка: сытость и немного здоровья. */
    private void поесть(BoryaEntity who) {
        if (!who.ранен() || who.tickCount - this.елВ < ЕСТЬ_НЕ_ЧАЩЕ || who.враги().ближний(who, 8.0) != null) return;
        Meter сытость = who.meters().get("сытость");
        double сыт = who.meters().value("сытость");
        ItemStack еда = Food.smallest(who.bag());
        if (еда.isEmpty()) return;
        this.елВ = who.tickCount;
        String имя = еда.getHoverName().getString();
        double даёт = Food.eat(who.bag(), еда);
        if (сытость != null) сытость.add(даёт);
        who.heal((float)Math.min(6.0, Math.max(2.0, даёт * 2.0)));
        McFriend.LOGGER.info("Боря: «Повоюем» — ранен, съел {} (сытость {} → {}), здоровье {}", имя, String.format(Locale.ROOT, "%.1f", сыт), String.format(Locale.ROOT, "%.1f", who.meters().value("сытость")), String.format(Locale.ROOT, "%.1f", who.getHealth()));
        СвоиРеплики.сказать(who, McFriend.id("wheel_war_eat"), null);
    }

    private boolean шагает(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip && who.цельХода() != null;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.шагает(who)) who.stop();
        who.hurry(false);
        this.trip = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !this.идёт;
    }

    /** Для mixin усталости: в бою на зов не устаёт, пока совсем не без сил. */
    public static boolean бодр(BoryaEntity who) {
        return идёт(who) && !Tiredness.безСил(who);
    }
}
