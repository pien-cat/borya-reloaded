package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.НастройкиБори;
import net.donila.friend.entity.ЦветСвеченияБори;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Цвет свечения из «Настроек Бори»: раз в секунду сервер сверяет с настройкой хозяина и кладёт в DataTracker —
 * все игроки видят Борю в цвете, который выбрал его хозяин. -1 — светиться не надо (клиент не рисует контур).
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class НастройкиНаБоре implements ЦветСвеченияБори {
    @Unique
    private static final EntityDataAccessor<Integer> ЦВЕТ = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.INT);

    @Override
    public int цветСвечения() {
        return ((Entity)(Object)this).getEntityData().get(ЦВЕТ);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"), remap = false)
    private void цветВТрекер(SynchedEntityData.Builder строитель, CallbackInfo ci) {
        строитель.define(ЦВЕТ, НастройкиБори.ЦВЕТА[0]);
    }

    @Inject(method = "tick", at = @At("HEAD"), remap = false)
    private void сверитьЦвет(CallbackInfo ci) {
        BoryaEntity б = (BoryaEntity)(Object)this;
        if (б.level().isClientSide() || б.tickCount % 20 != 3) return;
        int цвет = НастройкиБори.ЦВЕТА[НастройкиБори.у(б, НастройкиБори.СВЕЧЕНИЕ)];
        if (б.getEntityData().get(ЦВЕТ) != цвет) б.getEntityData().set(ЦВЕТ, цвет);
        if (б.tickCount > 100) net.donila.friend.entity.ЗоныИгрока.расширитьСтарыйДом(б); // старый «дом углами» по полу — до крыши и подвала
    }
}
