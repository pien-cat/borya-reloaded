package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

/**
 * Дружба, узел «Сторож» (friend.сторож, 10.12). Ночь, ты дома (внутри его дома) и не спишь, Боря свободен
 * (бездельничает, ходит за тобой или только собрался спать) — идёт к двери дома и стоит у неё изнутри, лицом наружу.
 * Ты легла спать, вышла из дома или настало утро — уходит с поста (дальше как обычно: ложится спать, ночь пропускается).
 * Голодный (сытость < 3) — бросает пост, чтобы поесть. Злые подошли — драка важнее (сама перехватит).
 * Дверь — ближайшая к Боре дверь дома, у которой одна сторона внутри дома, другая снаружи; без двери не сторожит.
 * Опыт дружбе: +2 за ночь на посту. Мультиплеер: сторожит только своего хозяина.
 */
public final class Сторож implements Task {
    public static final Identifier ПОСТ = McFriend.id("friend_guard");
    static final int ИСКАТЬ = 16;
    private final Посылка посылка = new Посылка();
    private boolean кончил;
    private boolean наПосту;
    private BlockPos пост;
    private BlockPos дверь;
    private long ночьОпыта = Long.MIN_VALUE;
    private long неИскатьДо;

    @Override
    public String name() {
        return "сторожит дверь";
    }

    @Override
    public String doing() {
        return this.наПосту ? "на посту" : "идёт к двери";
    }

    @Override
    public int rank() {
        return 11; // выше «за тобой» (10) и сна (3), чтобы перебить их; срочные дела и драка — выше
    }

    public BlockPos пост() {
        return this.пост;
    }

    public boolean наПосту() {
        return this.наПосту;
    }

    static boolean свободен(BoryaEntity who) {
        Task дело = who.tasks().current();
        return дело == null || дело instanceof NothingToDo || дело instanceof HomeIdle || дело instanceof Follow || дело instanceof Sleep && !who.isSleeping();
    }

    /** Ночь, ты дома и не спишь. */
    static boolean тыДома(BoryaEntity who, ServerLevel мир, Player ты) {
        HomeMemory.Дом дом = who.дом().дом();
        return дом != null && ты != null && мир.isDarkOutside() && !ты.isSleeping() && BoryaBed.вДоме(дом, ты.blockPosition());
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (who.tickCount % 20 != 0 || !(who.level() instanceof ServerLevel мир)) return false;
        if (!who.isAlive() || who.погиб() || who.isSleeping() || who.вОбмороке() || who.ordered()) return false;
        if (!OpenSkills.открыт("friend", "сторож") || !свободен(who) || who.meters().value("сытость") < 3.0) return false;
        Player ты = Встречает.хозяин(who);
        if (!тыДома(who, мир, ты) || мир.getGameTime() < this.неИскатьДо) return false;
        if (!this.найти(who, мир)) {
            this.неИскатьДо = мир.getGameTime() + 1200L;
            McFriend.LOGGER.info("Боря: сторож — у дома нет двери, сторожить негде");
            return false;
        }
        return true;
    }

    /**
     * Раз в секунду из тика Бори (mixin УзелокБори): Боря уже лёг или идёт спать, а ты дома и не спишь —
     * сон бросить и встать на пост (если не выбился из сил). Из выбора занятий этого не сделать: сон важнее по рангу.
     */
    public static void вместоСна(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир) || !(who.tasks().current() instanceof Sleep)) return;
        if (!OpenSkills.открыт("friend", "сторож")) return;
        Player ты = Встречает.хозяин(who);
        Сторож с = who.tasks().найти(Сторож.class);
        String нет = net.donila.friend.meter.Tiredness.устал(who) ? "устал (энергия " + String.format("%.1f", who.meters().value("энергия")) + ")"
                : who.вОбмороке() || who.ordered() ? "занят" : who.meters().value("сытость") < 3.0 ? "голоден"
                : с == null ? "нет занятия" : !тыДома(who, мир, ты) ? "ты не дома или спишь" : мир.getGameTime() < с.неИскатьДо ? "двери нет (недавно искал)"
                : !с.найти(who, мир) ? "двери нет" : null;
        if (нет != null) {
            if (who.tickCount % 400 == 0) McFriend.LOGGER.info("Боря: сторож — сплю, на пост не встаю: {}", нет);
            return;
        }
        McFriend.LOGGER.info("Боря: сторож — ты дома и не спишь, спать не ложусь — пойду к двери");
        who.tasks().прервать(who, "сторож: ты дома и не спишь");
    }

    /** Ближайшая к Боре дверь дома и клетка изнутри рядом с ней. */
    private boolean найти(BoryaEntity who, ServerLevel мир) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) return false;
        int cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        BlockPos лучшийПост = null, лучшаяДверь = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(cx - ИСКАТЬ, дом.низ() - 1, cz - ИСКАТЬ, cx + ИСКАТЬ, дом.верх(), cz + ИСКАТЬ)) {
            if (!(мир.getBlockState(p).getBlock() instanceof DoorBlock) || мир.getBlockState(p.below()).getBlock() instanceof DoorBlock) continue;
            for (Direction с : Direction.Plane.HORIZONTAL) {
                BlockPos внутри = p.relative(с), снаружи = p.relative(с.getOpposite());
                if (!BoryaBed.вДоме(дом, внутри) || BoryaBed.вДоме(дом, снаружи)) continue;
                if (!стоять(мир, внутри)) continue;
                double д = who.distanceToSqr(Vec3.atCenterOf(внутри));
                if (д < ближе) { ближе = д; лучшийПост = внутри.immutable(); лучшаяДверь = p.immutable(); }
            }
        }
        this.пост = лучшийПост;
        this.дверь = лучшаяДверь;
        return лучшийПост != null;
    }

    static boolean стоять(ServerLevel мир, BlockPos p) {
        return мир.getBlockState(p).getCollisionShape(мир, p).isEmpty() && мир.getBlockState(p.above()).getCollisionShape(мир, p.above()).isEmpty()
                && !мир.getBlockState(p.below()).getCollisionShape(мир, p.below()).isEmpty();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.наПосту = false;
        this.посылка.сброс();
        McFriend.LOGGER.info("Боря: сторож — ночь, ты дома; иду к двери {} (пост {})", this.дверь == null ? "?" : this.дверь.toShortString(), this.пост == null ? "?" : this.пост.toShortString());
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        Player ты = Встречает.хозяин(who);
        String почему = null;
        if (!мир.isDarkOutside()) почему = "утро";
        else if (ты == null) почему = "тебя нет";
        else if (ты.isSleeping()) почему = "ты легла спать";
        else if (!тыДома(who, мир, ты)) почему = "ты вышла из дома";
        else if (who.meters().value("сытость") < 3.0) почему = "проголодался";
        else if (this.пост == null || !(мир.getBlockState(this.дверь).getBlock() instanceof DoorBlock)) почему = "двери больше нет";
        if (почему != null) {
            McFriend.LOGGER.info("Боря: сторож — ухожу с поста: {}", почему);
            this.кончил = true;
            return;
        }
        double д = Math.sqrt(who.distanceToSqr(Vec3.atBottomCenterOf(this.пост)));
        if (д > 0.9) {
            if (this.наПосту && д < 2.0) return; // толкнули — не бегать туда-сюда
            this.наПосту = false;
            this.посылка.к(who, this.пост, Vec3.atBottomCenterOf(this.пост), 0.5);
            return;
        }
        if (!this.наПосту) {
            this.наПосту = true;
            who.stop();
            McFriend.LOGGER.info("Боря: сторож — на посту у двери {}", this.дверь.toShortString());
            СвоиРеплики.сказать(who, ПОСТ, ты);
            long ночь = мир.getOverworldClockTime() / 24000L;
            if (ночь != this.ночьОпыта) {
                this.ночьОпыта = ночь;
                UUID чей = Хозяева.хозяин(who);
                Runnable опыт = () -> НовыеВетки.опыт("friend", 2, "ночь на посту");
                if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
            }
        }
        // смотрит наружу, иногда оглядывается на тебя
        if (who.tickCount % 200 < 160) {
            BlockPos туда = this.дверь.offset(this.дверь.subtract(this.пост).multiply(3));
            who.getLookControl().setLookAt(туда.getX() + 0.5, туда.getY() + 1.5, туда.getZ() + 0.5);
        } else {
            who.getLookControl().setLookAt(ты.getX(), ты.getEyeY(), ты.getZ());
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        this.кончил = true;
        this.наПосту = false;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
