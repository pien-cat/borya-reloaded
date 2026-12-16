package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.СвоиРеплики;
import net.donila.friend.task.Teleport;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Дружба, узел «Свисток» (friend.свисток, 09.12): в колесе кнопка «Ко мне», когда Боря дальше 12 бл.
 * Боря появляется рядом с тобой там, где ты не смотришь (как обычный телепорт к тебе). Если места нет — говорит, что бежит сам.
 */
@Mixin(value = Wheel.class, remap = false)
public abstract class СвистокВКолесе {
    @ModifyReturnValue(method = "/^\\u043e\\u0442\\u0432\\u0435\\u0442\\u044b$/", at = @At("RETURN"), remap = false, require = 1)
    private static List<WheelShow.Ответ> свисток(List<WheelShow.Ответ> ответы, ServerPlayer игрок, BoryaEntity боря, BlockPos кровать) {
        if (боря == null || игрок == null || боря.distanceTo(игрок) <= 12.0 || !СвистокВКолесе.открыт(игрок)) return ответы;
        List<WheelShow.Ответ> о = new ArrayList<>(ответы);
        о.add(new WheelShow.Ответ("свисток", "Ко мне", true, "", ""));
        return о;
    }

    @Inject(method = "/^\\u0432\\u044b\\u0431\\u0440\\u0430\\u043b$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void свистнул(ServerPlayer игрок, WheelPick выбор, CallbackInfoReturnable<Boolean> cir) {
        if (!выбор.id().equals("свисток")) return;
        BoryaEntity боря = Wheel.ближний(игрок);
        if (боря == null || !СвистокВКолесе.открыт(игрок)) { cir.setReturnValue(false); return; }
        boolean прыгнул = Teleport.поближе(боря, игрок) || СвистокВКолесе.прямо(боря, игрок);
        if (прыгнул && боря.level() instanceof ServerLevel мир)
            мир.sendParticles(ParticleTypes.HEART, боря.getX(), боря.getY() + 1.0, боря.getZ(), 5, 0.4, 0.4, 0.4, 0.0);
        СвоиРеплики.сказать(боря, McFriend.id(прыгнул ? "friend_whistle" : "friend_whistle_run"), игрок);
        McFriend.LOGGER.info("Боря: свисток — {}", прыгнул ? "прибежал к тебе" : "рядом места нет или ты видишь меня, иду сам");
        cir.setReturnValue(true);
    }

    /** Ты смотришь на Борю — обычный телепорт «чтобы ты не видел» не годится; по свистку можно и так: место рядом с тобой. */
    private static boolean прямо(BoryaEntity боря, ServerPlayer игрок) {
        if (!(боря.level() instanceof ServerLevel мир) || игрок.level() != мир) return false;
        try {
            var м = Teleport.class.getDeclaredMethod("кТебе", ServerLevel.class, BoryaEntity.class, net.minecraft.world.entity.player.Player.class);
            м.setAccessible(true);
            BlockPos куда = (BlockPos) м.invoke(null, мир, боря, игрок);
            if (куда == null) return false;
            боря.stop();
            боря.teleportTo(куда.getX() + 0.5, net.donila.friend.move.Terrain.footHeight(мир, куда), куда.getZ() + 0.5);
            боря.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            return true;
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.warn("Боря: свисток — {}", e.toString());
            return false;
        }
    }

    private static boolean открыт(ServerPlayer игрок) {
        boolean[] да = {false};
        Хозяева.дляНавыков(игрок.getUUID(), () -> да[0] = OpenSkills.открыт("friend", "свисток"));
        return да[0];
    }
}
