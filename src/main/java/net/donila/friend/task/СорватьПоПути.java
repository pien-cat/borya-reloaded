package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeMemory;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;

/**
 * По пути с хозяином (10.12): Боря идёт за тобой и видит в 6 блоках дикую культуру мода или спелый виноградный
 * куст — отбегает, срывает и догоняет. Только пока ты рядом (до 10 блоков) и не у дома (у дома — свои грядки).
 * 12.12 (игрок: «не видела, чтобы Боря собирал еду из модов, пока гуляем» — а он срывал, 14 раз за час, молча и в 6 бл):
 * видит в 12 бл (по высоте ±4 — на склонах), ты до 16 бл, цель не дальше 20 бл от тебя; не только «за мной»,
 * но и когда просто болтается рядом с тобой вдали от дома; говорит, что сорвёт (не чаще раза в минуту).
 */
public final class СорватьПоПути implements Task {
    static final int ВИДИТ = 12, ВЫШЕ = 4;
    static final double ТЫ_РЯДОМ = 16.0, ОТ_ТЕБЯ = 20.0;
    static final long ГОВОРИТ_НЕ_ЧАЩЕ = 1200L;
    private static final String[] ФРАЗЫ = {"О, дикое растёт — сорву!", "Погоди, тут еда, сейчас сорву.", "Ух ты, съедобное! Секунду.", "Сорву вот это — пригодится."};
    /** тест: что сказал последним */
    public static volatile String ПОСЛЕДНЯЯ = "";
    private long сказалВ = Long.MIN_VALUE / 2;
    private final Посылка посылка = new Посылка();
    private BlockPos цель;
    private long смотрелВ = Long.MIN_VALUE / 2;
    private long сорвалВ = Long.MIN_VALUE / 2;
    private int начал;
    private boolean кончил = true;

    @Override
    public String name() {
        return "срывает по пути";
    }

    @Override
    public int rank() {
        // выше «за тобой» (10), иначе не перебить
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !(who.tasks().current() instanceof Follow || who.tasks().безДела())) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < 20 || сейчас - this.сорвалВ < 60) return false;
        this.смотрелВ = сейчас;
        UUID чей = Хозяева.хозяин(who);
        Player ты = чей == null ? null : мир.getPlayerByUUID(чей);
        if (ты == null || ты.distanceTo(who) > ТЫ_РЯДОМ || Урожай.свободныхЯчеек(who.bag()) == 0) return false;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) < 32) return false;
        BlockPos от = who.blockPosition();
        BlockPos лучше = null;
        double даль = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(от.getX() - ВИДИТ, от.getY() - ВЫШЕ, от.getZ() - ВИДИТ, от.getX() + ВИДИТ, от.getY() + ВЫШЕ, от.getZ() + ВИДИТ)) {
            if (!ЕдаМодов.дикая(мир, p) || ты.distanceToSqr(p.getX() + 0.5, p.getY(), p.getZ() + 0.5) > ОТ_ТЕБЯ * ОТ_ТЕБЯ) continue;
            double d = p.distSqr(от);
            if (d < даль) { даль = d; лучше = p.immutable(); }
        }
        if (лучше == null) return false;
        this.цель = лучше;
        McFriend.LOGGER.info("Боря: по пути — вижу {} на {}, сорву", ЕдаМодов.id(мир.getBlockState(лучше).getBlock()), лучше.toShortString());
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.начал = who.tickCount;
        this.кончил = this.цель == null;
        long сейчас = who.level().getGameTime();
        if (!this.кончил && сейчас - this.сказалВ >= ГОВОРИТ_НЕ_ЧАЩЕ) {
            this.сказалВ = сейчас;
            ПОСЛЕДНЯЯ = ФРАЗЫ[who.getRandom().nextInt(ФРАЗЫ.length)];
            who.bubble().сказать(ПОСЛЕДНЯЯ, "радостно", null);
        }
        this.посылка.сброс();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        if (who.tickCount - this.начал > 200 || !ЕдаМодов.дикая(мир, this.цель)) { this.кончил = true; return; }
        Vec3 ц = Vec3.atCenterOf(this.цель);
        if (Math.hypot(who.getX() - ц.x, who.getZ() - ц.z) <= Урожай.ДОТЯНЕТСЯ && Math.abs(who.getY() - this.цель.getY()) <= 2.5) {
            who.stop();
            who.getLookControl().setLookAt(ц.x, this.цель.getY() + 0.2, ц.z);
            String что = ЕдаМодов.id(мир.getBlockState(this.цель).getBlock()).toString();
            int n = ЕдаМодов.сорвать(мир, who, this.цель, false);
            Порт26.swing(who, InteractionHand.MAIN_HAND);
            McFriend.LOGGER.info("Боря: по пути — сорвал {} ({} шт.)", что, n);
            this.кончил = true;
            return;
        }
        this.посылка.к(who, this.цель, ц, 1.0);
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        this.сорвалВ = who.level().getGameTime();
        this.кончил = true;
        this.цель = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
