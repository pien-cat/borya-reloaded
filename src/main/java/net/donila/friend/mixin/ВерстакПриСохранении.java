package net.donila.friend.mixin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Wood;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Верстак, который Боря сам поставил для топора в лесу, живёт только в объекте занятия «дрова».
 * После перезагрузки он считался чужим и оставался в мире навсегда. Сохраняем его позицию
 * и после загрузки отдаём штатному механизму «уличный верстак — заберу потом».
 */
@Mixin(BoryaEntity.class)
public abstract class ВерстакПриСохранении {
    private static final String КЛЮЧ = "McFriendWoodOwnTable";

    @Inject(method = "/^\\u0437\\u0430\\u043f\\u0438\\u0441\\u0430\\u0442\\u044c\\u0422\\u0435\\u0433$/", at = @At("RETURN"), remap = false)
    private void сохранитьВерстак(CompoundTag тег, CallbackInfo ci) {
        try {
            Wood дрова = ((BoryaEntity)(Object)this).tasks().найти(Wood.class);
            if (дрова == null) return;
            Field f = Wood.class.getDeclaredField("свойВерстак");
            f.setAccessible(true);
            BlockPos где = (BlockPos) f.get(дрова);
            if (где != null) тег.putLong(КЛЮЧ, где.asLong());
        } catch (ReflectiveOperationException | RuntimeException e) {
            McFriend.LOGGER.error("Боря: не удалось сохранить свой верстак", e);
        }
    }

    @Inject(method = "/^\\u043f\\u0440\\u043e\\u0447\\u0435\\u0441\\u0442\\u044c\\u0422\\u0435\\u0433$/", at = @At("RETURN"), remap = false)
    private void вернутьВерстак(CompoundTag тег, CallbackInfo ci) {
        if (!тег.contains(КЛЮЧ)) return;
        try {
            BlockPos где = BlockPos.of(тег.getLongOr(КЛЮЧ, 0L));
            Object запас = ((BoryaEntity)(Object)this).запасДерева();
            Method m = запас.getClass().getDeclaredMethod("уличныйВерстак", BlockPos.class);
            m.setAccessible(true);
            m.invoke(запас, где);
            McFriend.LOGGER.info("Боря: после загрузки — свой верстак {} заберу потом", где.toShortString());
        } catch (ReflectiveOperationException | RuntimeException e) {
            McFriend.LOGGER.error("Боря: не удалось вернуть свой верстак", e);
        }
    }
}
