package net.donila.friend.task;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.vehicle.boat.AbstractChestBoat;

/**
 * Просьба 09.12: «чтоб он сам в лодку садился, если её игрок поставил в воде».
 * Лодка на воде в 16 бл от Бори и в 8 бл от тебя: ты в ней сидишь или только что поставил (меньше 20 с назад),
 * и в ней есть место (обычная — 2, с сундуком — 1) → Боря подходит/подплывает и садится.
 * Ты садишься первым по правилам игры, так что рулишь ты. Ты вылез из лодки → через 1,5 с вылезает и он.
 * Ты так и не сел за 30 с → вылезает сам. Пока сидит в лодке, его не сбивают дела ниже обморока.
 */
public final class ВЛодку implements Task {
    public static final Identifier СЕЛ = McFriend.id("boat_in");
    public static final Identifier ВЫЛЕЗ = McFriend.id("boat_out");
    static final double ИСКАТЬ = 16.0, ОТ_ТЕБЯ = 8.0;
    static final int НОВАЯ = 400, ИДТИ = 400, ЖДАТЬ_ТЕБЯ = 600, ВЫЛЕЗТИ_ЗА = 30, ПАУЗА = 200;

    private AbstractBoat лодка;
    private boolean кончил, тыБыл;
    private int начал, безТебя, стоит;
    private double ближе;
    private long можноСнова = Long.MIN_VALUE / 2;
    private final Посылка посылка = new Посылка();

    @Override public String name() { return who() ? "сидит в лодке" : "садится в лодку"; }
    private boolean сидит;
    private boolean who() { return this.сидит; }

    @Override public int rank() { return 57; }

    @Override public boolean держит(BoryaEntity who) { return who.getVehicle() instanceof AbstractBoat; }

    static int мест(AbstractBoat л) { return л instanceof AbstractChestBoat ? 1 : 2; }

    static boolean наВоде(AbstractBoat л) {
        BlockPos б = л.blockPosition();
        return л.level().getFluidState(б).is(FluidTags.WATER) || л.level().getFluidState(б.below()).is(FluidTags.WATER);
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || мир.getGameTime() < this.можноСнова) return false;
        if (who.isPassenger() || who.ordered() || who.isSleeping() || who.вОбмороке() || who.замуровал() != null || !who.tasks().безДела()) return false;
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.isSpectator() || ты.distanceTo(who) > ИСКАТЬ + ОТ_ТЕБЯ) return false;
        List<AbstractBoat> лодки = мир.getEntitiesOfClass(AbstractBoat.class, new AABB(who.blockPosition()).inflate(ИСКАТЬ), л -> л.isAlive() && наВоде(л) && л.getPassengers().size() < мест(л) && л.distanceTo(ты) <= ОТ_ТЕБЯ && (л.hasPassenger(ты) || л.tickCount < НОВАЯ));
        AbstractBoat лучшая = null;
        for (AbstractBoat л : лодки) if (лучшая == null || л.hasPassenger(ты) && !лучшая.hasPassenger(ты) || л.hasPassenger(ты) == лучшая.hasPassenger(ты) && л.distanceToSqr(who) < лучшая.distanceToSqr(who)) лучшая = л;
        if (лучшая == null) return false;
        this.лодка = лучшая;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        Грядка.загрузить(СЕЛ, ВЫЛЕЗ);
        this.кончил = this.лодка == null;
        this.сидит = false;
        this.тыБыл = false;
        this.безТебя = 0;
        this.стоит = 0;
        this.ближе = Double.MAX_VALUE;
        this.начал = who.tickCount;
        this.посылка.сброс();
        if (!this.кончил) McFriend.LOGGER.info("Боря: лодка — вижу лодку в {} бл, иду садиться", String.format("%.1f", who.distanceTo(this.лодка)));
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил) return;
        Player ты = Встречает.хозяин(who);
        if (!this.лодка.isAlive()) { this.кончил = true; return; }
        if (who.getVehicle() == this.лодка) {
            this.сидит = true;
            boolean тыТут = ты != null && this.лодка.hasPassenger(ты);
            if (ты != null) who.getLookControl().setLookAt(ты.getX(), ты.getEyeY(), ты.getZ());
            if (тыТут) { this.тыБыл = true; this.безТебя = 0; return; }
            this.безТебя++;
            if (this.тыБыл && this.безТебя >= ВЫЛЕЗТИ_ЗА || !this.тыБыл && this.безТебя >= ЖДАТЬ_ТЕБЯ) {
                who.stopRiding();
                who.said().забыть(ВЫЛЕЗ);
                Remark.сказать(who, ВЫЛЕЗ, this);
                McFriend.LOGGER.info("Боря: лодка — {}, вылезаю", this.тыБыл ? "ты вылез" : "ты так и не сел");
                this.кончил = true;
            }
            return;
        }
        if (this.сидит || who.isPassenger()) { this.кончил = true; return; } // выкинуло из лодки / сел во что-то другое
        if (who.tickCount - this.начал > ИДТИ || this.лодка.getPassengers().size() >= мест(this.лодка) || !наВоде(this.лодка)) {
            McFriend.LOGGER.info("Боря: лодка — не добрался или места нет, бросаю");
            this.кончил = true;
            return;
        }
        Vec3 л = this.лодка.position();
        double до = Math.hypot(who.getX() - л.x, who.getZ() - л.z);
        if (до < this.ближе - 0.3) { this.ближе = до; this.стоит = 0; } else this.стоит++;
        // запрыгивает с берега, как ты: в 3 бл сразу, в 5 бл — если дальше не идёт (путь по воде не строится)
        if (до > 3.0 && !(до <= 5.0 && this.стоит >= 30)) {
            who.вплавь(true);
            this.посылка.к(who, this.лодка.blockPosition(), л, 0.5);
            return;
        }
        who.stop();
        if (who.startRiding((Entity) this.лодка, true, true)) {
            this.сидит = true;
            who.said().забыть(СЕЛ);
            Remark.сказать(who, СЕЛ, this);
            McFriend.LOGGER.info("Боря: лодка — сел{}", ты != null && this.лодка.hasPassenger(ты) ? ", ты рулишь" : ", жду тебя");
        } else {
            McFriend.LOGGER.info("Боря: лодка — сесть не вышло");
            this.кончил = true;
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.getVehicle() == this.лодка && this.лодка != null) who.stopRiding();
        who.stop();
        who.вплавь(false);
        this.можноСнова = who.level().getGameTime() + ПАУЗА;
        this.кончил = true;
        this.сидит = false;
        this.лодка = null;
    }

    @Override
    public boolean done(BoryaEntity who) { return this.кончил; }
}
