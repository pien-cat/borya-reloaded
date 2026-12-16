package net.donila.friend.task;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Временная цель зверя от Бори — единственный способ, которым Боря двигает чужих зверей: обычная цель в
 * {@code goalSelector} самого моба (публичный API), без миксинов в классы модов. В мир не сохраняется:
 * после перезагрузки «Ручные» ставят её заново по данным мира.
 *
 * <p>Два слоя: база (её каждую секунду выставляют «Ручные»: за Борей / жди тут / у дома) и короткое задание
 * поверх («посиди рядом», пока Боря дремлет; «за мной» на прогулке). Приоритет 0 и флаг MOVE: пока цель
 * работает, родные «за хозяином» мода не запускаются — значит, и их телепорт к хозяину тоже.
 */
public final class ЦельЗверя extends Goal {
    public enum Как { ЗА, К_ТОЧКЕ, СТОЯТЬ, ГУЛЯТЬ }

    /** что делать: за кем/к какой точке, ближе — где остановиться, начать — с какой дали трогаться; держать — занимать
     *  MOVE, даже когда дошёл (зверь ждёт и не бродит) */
    public record Задание(Как как, Entity за, Vec3 точка, double ближе, double начать, double скорость, boolean держать) {
        static Задание за(Entity кто, double ближе, double начать, double скорость) { return new Задание(Как.ЗА, кто, null, ближе, начать, скорость, false); }
        /** за Борей и не отпускать: рядом — бродит вокруг него (родные «за хозяином» с телепортом не запускаются) */
        static Задание рядом(Entity кто, double ближе, double скорость) { return new Задание(Как.ЗА, кто, null, ближе, ближе, скорость, true); }
        /** гулять у точки в радиусе (у дома, в доме) — тоже держит MOVE */
        static Задание гулять(Vec3 точка, double радиус) { return new Задание(Как.ГУЛЯТЬ, null, точка, радиус, радиус, 1.0, true); }
        static Задание к(Vec3 точка, double ближе, boolean держать) { return new Задание(Как.К_ТОЧКЕ, null, точка, ближе, ближе + 2.0, 1.0, держать); }
        static Задание стоять(Vec3 где) { return new Задание(Как.СТОЯТЬ, null, где, 1.5, 3.0, 1.0, true); }
    }

    private static final Map<UUID, ЦельЗверя> ЦЕЛИ = new HashMap<>();

    final Mob моб;
    private Задание база, поверх;
    private long поверхДо;
    private int шаг;
    /** тиков подряд без продвижения к цели, когда далеко */
    int застрял;
    private double былоДо = Double.MAX_VALUE;

    private ЦельЗверя(Mob моб) {
        this.моб = моб;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    /** цель этого моба (ставит в goalSelector при первом обращении) */
    static ЦельЗверя у(Mob моб) {
        ЦельЗверя ц = ЦЕЛИ.get(моб.getUUID());
        if (ц != null && ц.моб == моб) return ц;
        if (ц != null) ц.моб.getGoalSelector().removeGoal(ц);
        ц = new ЦельЗверя(моб);
        моб.getGoalSelector().addGoal(0, ц);
        ЦЕЛИ.put(моб.getUUID(), ц);
        return ц;
    }

    static ЦельЗверя есть(Mob моб) {
        ЦельЗверя ц = ЦЕЛИ.get(моб.getUUID());
        return ц != null && ц.моб == моб ? ц : null;
    }

    static void снять(Mob моб) {
        ЦельЗверя ц = ЦЕЛИ.remove(моб.getUUID());
        if (ц != null) {
            ц.моб.getGoalSelector().removeGoal(ц);
            ц.моб.getNavigation().stop();
        }
    }

    /** выгруженные/убранные — из памяти */
    static void подчистить() {
        ЦЕЛИ.values().removeIf(ц -> ц.моб.isRemoved());
    }

    void база(Задание з) {
        this.база = з;
    }

    Задание база() {
        return this.база;
    }

    void поверх(Задание з, int тиков) {
        this.поверх = з;
        this.поверхДо = this.моб.level().getGameTime() + тиков;
    }

    boolean занятПоверх() {
        return this.поверх != null && this.моб.level().getGameTime() < this.поверхДо;
    }

    void снятьПоверх() {
        this.поверх = null;
    }

    Задание сейчас() {
        return this.занятПоверх() ? this.поверх : this.база;
    }

    private Vec3 куда(Задание з) {
        if (з.как() == Как.ЗА) return з.за() == null || з.за().isRemoved() || з.за().level() != this.моб.level() ? null : з.за().position();
        return з.точка();
    }

    double доЦели() {
        Задание з = this.сейчас();
        Vec3 к = з == null ? null : this.куда(з);
        return к == null ? -1.0 : this.моб.position().distanceTo(к);
    }

    private boolean можно() {
        return this.моб.isAlive() && !this.моб.isLeashed() && !this.моб.isPassenger() && this.сейчас() != null;
    }

    @Override
    public boolean canUse() {
        if (!this.можно()) return false;
        Задание з = this.сейчас();
        double д = this.доЦели();
        return д >= 0 && (з.держать() || д > з.начать());
    }

    @Override
    public boolean canContinueToUse() {
        if (!this.можно()) return false;
        Задание з = this.сейчас();
        double д = this.доЦели();
        return д >= 0 && (з.держать() || д > з.ближе());
    }

    @Override
    public void start() {
        this.шаг = 0;
        this.застрял = 0;
        this.былоДо = Double.MAX_VALUE;
    }

    @Override
    public void tick() {
        Задание з = this.сейчас();
        if (з == null) return;
        Vec3 к = this.куда(з);
        if (к == null) return;
        if (з.как() == Как.ЗА) this.моб.getLookControl().setLookAt(з.за(), 10.0F, (float) this.моб.getMaxHeadXRot());
        double д = this.моб.position().distanceTo(к);
        if (--this.шаг <= 0) {
            this.шаг = 10;
            разбудить(this.моб);
            if (д > з.ближе()) {
                this.моб.getNavigation().moveTo(к.x, к.y, к.z, з.скорость());
                if (д > this.былоДо - 0.3) this.застрял += 10; else this.застрял = 0;
                this.былоДо = д;
            } else if (з.держать() && (з.как() == Как.ГУЛЯТЬ || з.как() == Как.ЗА)) {
                // дошёл — бродит рядом, не стоит столбом
                this.застрял = 0;
                this.былоДо = д;
                if (this.моб.getNavigation().isDone() && this.моб.getRandom().nextInt(10) == 0) {
                    double r = Math.max(1.0, з.ближе());
                    double x = к.x + (this.моб.getRandom().nextDouble() * 2 - 1) * r, z = к.z + (this.моб.getRandom().nextDouble() * 2 - 1) * r;
                    this.моб.getNavigation().moveTo(x, к.y, z, 0.8);
                }
            } else {
                this.моб.getNavigation().stop();
                this.застрял = 0;
                this.былоДо = д;
            }
        }
    }

    /** спящая лиса не ходит (днём лисы спят) — разбудить; сидящих поднять */
    static void разбудить(Mob м) {
        if (м instanceof net.minecraft.world.entity.animal.fox.Fox л) {
            if (л.isSleeping()) {
                try {
                    java.lang.reflect.Method м2 = net.minecraft.world.entity.animal.fox.Fox.class.getDeclaredMethod("setSleeping", boolean.class);
                    м2.setAccessible(true);
                    м2.invoke(л, false);
                } catch (ReflectiveOperationException | RuntimeException ignored) { }
            }
            if (л.isSitting()) л.setSitting(false);
        }
        if (м instanceof net.minecraft.world.entity.TamableAnimal т && т.isInSittingPose() && !т.isOrderedToSit()) т.setInSittingPose(false);
    }

    @Override
    public void stop() {
        this.моб.getNavigation().stop();
    }
}
