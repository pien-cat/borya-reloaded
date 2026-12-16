package net.donila.friend.mixin;

import net.donila.friend.port.Порт26;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.СХозяином;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.entity.Внешность;
import net.minecraft.world.entity.Entity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Мультиплеер, срез 1: хозяин Бори хранится в NBT «хозяин».
 * Карточка 303: раскраска — в DataTracker (клиент рисует по номеру); источник — реестр Появления,
 * раз в секунду тик Бори сверяет с ним раскраску и имя.
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class ХозяинБори implements СХозяином {
    @Unique
    private static final EntityDataAccessor<Integer> РАСКРАСКА = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.INT);

    /** 10.12: хозяин виден и клиенту — чтобы в чат шли фразы только своего Бори. */
    @Unique
    private static final EntityDataAccessor<java.util.Optional<net.minecraft.world.entity.EntityReference<net.minecraft.world.entity.LivingEntity>>> ХОЗЯИН = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);

    @Unique
    private UUID хозяин;

    @Override
    public UUID хозяинБори() {
        if (this.хозяин == null && ((Entity)(Object)this).level().isClientSide())
            return ((Entity)(Object)this).getEntityData().get(ХОЗЯИН).map(net.minecraft.world.entity.EntityReference::getUUID).orElse(null);
        return this.хозяин;
    }

    @Override
    public void хозяинБори(UUID кто) {
        this.хозяин = кто;
        ((Entity)(Object)this).getEntityData().set(ХОЗЯИН, java.util.Optional.ofNullable(кто).map(net.minecraft.world.entity.EntityReference::<net.minecraft.world.entity.LivingEntity>of));
    }

    @Override
    public int раскраскаБори() {
        return ((Entity)(Object)this).getEntityData().get(РАСКРАСКА);
    }

    @Override
    public void раскраскаБори(int номер) {
        ((Entity)(Object)this).getEntityData().set(РАСКРАСКА, номер);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"), remap = false)
    private void раскраскаВТрекер(SynchedEntityData.Builder строитель, CallbackInfo ci) {
        строитель.define(РАСКРАСКА, -1);
        строитель.define(ХОЗЯИН, java.util.Optional.empty());
    }

    @Inject(method = "/^\\u0437\\u0430\\u043f\\u0438\\u0441\\u0430\\u0442\\u044c\\u0422\\u0435\\u0433$/", at = @At("TAIL"), remap = false)
    private void записатьХозяина(CompoundTag тег, CallbackInfo ci) {
        if (this.хозяин != null) Порт26.putUUID(тег, "хозяин", this.хозяин);
    }

    @Inject(method = "/^\\u043f\\u0440\\u043e\\u0447\\u0435\\u0441\\u0442\\u044c\\u0422\\u0435\\u0433$/", at = @At("TAIL"), remap = false)
    private void прочитатьХозяина(CompoundTag тег, CallbackInfo ci) {
        if (Порт26.hasUUID(тег, "хозяин")) this.хозяинБори(Порт26.getUUID(тег, "хозяин"));
    }

    @Inject(method = "tick", at = @At("HEAD"), remap = false)
    private void ничейному(CallbackInfo ci) {
        BoryaEntity б = (BoryaEntity)(Object)this;
        if (б.level().isClientSide()) return;
        if (this.хозяин == null) Хозяева.ничейный(б);
        else if (б.tickCount % 20 == 0) Внешность.сверить(б);
    }
}
