package net.donila.friend.mixin;

import java.util.Locale;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.СвоиРеплики;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Боря окопался (нора или коробка), когда вы были вместе (ты в 16 бл сейчас или была в 16 бл за последние
 * 20 с — пока он убегал от злого — и сейчас не дальше 32 бл), а потом ты убежала дальше 48 бл
 * (или пропала из вида и дальше 32 бл) — Боря вылезает (нору открывает, блоки подбирает, как при обычном
 * выходе из занятия) и прыгает к тебе туда, где ты не видишь (как обычный телепорт к тебе), с репликой.
 * Окопался, когда тебя рядом не было, — всё как раньше: сидит, пока не стихнет.
 *
 * «Вместе» — и когда ты была в 16 бл за последние 20 с, как бы далеко ни убежала к моменту норы (раньше
 * ещё требовалось «сейчас не дальше 32» — Боря окопался от крипера, пока ты убегала, решил, что один,
 * и сидел в коробке за 300 бл от тебя, телепорт к тебе не мог: «занят врагом»).
 * Окопался один, а ты дальше 60 бл (там, где обычно сам прыгает к тебе) — через 30 с в норе вылезает
 * к тебе; кроме «живёт у дома без тебя» и походов в шахту.
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class НораКТебе {
    @Unique private static final double ВМЕСТЕ = 16.0;
    @Unique private static final double УБЕЖАЛА = 48.0;
    @Unique private static final double ПРОПАЛА = 32.0;
    @Unique private boolean норы$был;
    @Unique private UUID норы$сКем;
    @Unique private int норы$неВышлоВ = -1000;
    @Unique private static final int НЕДАВНО = 400;
    @Unique private int норы$рядомВ = -100000;
    @Unique private int норы$сВ;
    @Unique private static final int ОДИН_ЖДЁТ = 600;
    @Unique private static final double ДАЛЕКО = 60.0;

    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private void кТебеИзНоры(CallbackInfo ci) {
        BoryaEntity б = (BoryaEntity)(Object)this;
        if (б.tickCount % 10 != 3 || !(б.level() instanceof ServerLevel мир)) return;
        boolean нора = б.isAlive() && Foe.вНоре(б);
        Player хоз = НораКТебе.хозяин(б, мир);
        if (хоз != null && хоз.distanceTo((Entity)б) <= ВМЕСТЕ) this.норы$рядомВ = б.tickCount;
        if (!нора) {
            this.норы$был = false;
            this.норы$сКем = null;
            return;
        }
        if (!this.норы$был) {
            this.норы$был = true;
            Player ты = хоз;
            double даль = ты == null ? Double.MAX_VALUE : ты.distanceTo((Entity)б);
            int давно = б.tickCount - this.норы$рядомВ;
            boolean вместе = ты != null && (даль <= ВМЕСТЕ || давно <= НЕДАВНО);
            this.норы$сВ = б.tickCount;
            this.норы$сКем = вместе ? ты.getUUID() : null;
            McFriend.LOGGER.info("Боря: окопался — {}", вместе ? String.format(Locale.ROOT, "мы были вместе (сейчас %.1f бл, рядом был %.1f с назад): убежишь — прыгну к тебе", даль, давно / 20.0) : "тебя рядом не было, сижу как обычно");
            return;
        }
        if (this.норы$сКем == null) {
            if (хоз == null || б.tickCount - this.норы$сВ < ОДИН_ЖДЁТ || хоз.distanceTo((Entity)б) <= ДАЛЕКО) return;
            if (б.уДома() || б.свояШахта().вПоходе() || б.шахта().нельзяЗаТобой()) return;
            this.норы$сКем = хоз.getUUID();
            McFriend.LOGGER.info("Боря: сижу в норе один {} с, а ты в {} бл — пойду к тебе", (б.tickCount - this.норы$сВ) / 20, String.format(Locale.ROOT, "%.0f", хоз.distanceTo((Entity)б)));
        }
        UUID кто = this.норы$сКем;
        Player ты = Хозяева.безФильтра(() -> мир.getPlayerByUUID(кто));
        if (ты == null || !ты.isAlive() || ты.isSpectator() || ты.level() != мир) return;
        double даль = ты.distanceTo((Entity)б);
        boolean невидно = !ты.hasLineOfSight((Entity)б);
        if (!(даль > УБЕЖАЛА || даль > ПРОПАЛА && невидно)) return;
        BlockPos куда = НораКТебе.место(мир, б, ты);
        if (куда == null) {
            if (б.tickCount - this.норы$неВышлоВ >= 200) {
                this.норы$неВышлоВ = б.tickCount;
                McFriend.LOGGER.info("Боря: ты убежала ({} бл) — к тебе прыгнуть некуда (ты смотришь или места нет), сижу", String.format(Locale.ROOT, "%.0f", даль));
            }
            return;
        }
        this.норы$сКем = null;
        this.норы$был = false;
        б.tasks().прервать(б, "ты убежала — вылезаю к тебе");
        б.stop();
        б.teleportTo(куда.getX() + 0.5, Terrain.footHeight(мир, куда), куда.getZ() + 0.5);
        б.setDeltaMovement(Vec3.ZERO);
        б.resetFallDistance();
        мир.sendParticles(ParticleTypes.HEART, б.getX(), б.getY() + 1.0, б.getZ(), 5, 0.4, 0.4, 0.4, 0.0);
        McFriend.LOGGER.info("Боря: из норы к тебе — ты была в {} бл{}, стал в {} бл, {}", String.format(Locale.ROOT, "%.0f", даль), невидно ? " и не видела меня" : "", String.format(Locale.ROOT, "%.1f", ты.distanceTo((Entity)б)), куда.toShortString());
        СвоиРеплики.сказать(б, McFriend.id("wheel_burrow_jump"), null);
    }

    @Unique
    private static Player хозяин(BoryaEntity б, ServerLevel мир) {
        UUID х = Хозяева.хозяин(б);
        Player ты = х != null ? Хозяева.безФильтра(() -> мир.getPlayerByUUID(х)) : null;
        if (ты == null) ты = мир.getNearestPlayer(б.getX(), б.getY(), б.getZ(), -1.0, к -> EntitySelector.NO_SPECTATORS.test(к) && к.isAlive());
        return ты != null && ты.isAlive() && !ты.isSpectator() ? ты : null;
    }

    /** Место рядом с тобой, где ты не видишь (Teleport.куда; ты под землёй и такого нет — Teleport.кТебе). */
    @Unique
    private static BlockPos место(ServerLevel мир, BoryaEntity б, Player ты) {
        try {
            var куда = Teleport.class.getDeclaredMethod("куда", ServerLevel.class, BoryaEntity.class, Player.class);
            куда.setAccessible(true);
            BlockPos м = (BlockPos) куда.invoke(null, мир, б, ты);
            if (м != null || !net.donila.friend.diary.Where.подЗемлёй(мир, ты.blockPosition())) return м;
            var кТебе = Teleport.class.getDeclaredMethod("кТебе", ServerLevel.class, BoryaEntity.class, Player.class);
            кТебе.setAccessible(true);
            return (BlockPos) кТебе.invoke(null, мир, б, ты);
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.warn("Боря: из норы к тебе — {}", e.toString());
            return null;
        }
    }
}
