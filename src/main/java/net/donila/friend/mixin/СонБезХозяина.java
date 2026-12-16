package net.donila.friend.mixin;

import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЖдётХозяина;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Meter;
import net.donila.friend.meter.Meters;
import net.donila.friend.meter.Tiredness;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Хозяин Бори не в игре (LAN-гость вышел, на сервере никого) — его Боря ждёт дома:
 * - дела не берёт, сытость и энергию не тратит, от голода не страдает, ни на что не обижается
 *   (весь ИИ Бори — тик customServerAiStep — стоит; работает только ходок, пока идёт к кровати);
 * - есть своя кровать — идёт к ней (не дошёл за 30 с — ложится сразу) и спит, во сне сил прибывает как ночью;
 *   кровати нет, но есть дом — идёт домой и стоит; ничего нет — стоит на месте;
 * - неуязвим (кроме /kill и пустоты), его не толкают;
 * - засыпая, голодного поднимает до половины сытости, без сил — до «устал», при смерти — до половины здоровья,
 *   чтобы проснувшись не упал в обморок;
 * - лежит без сознания (здоровье кончилось) — так и лежит, только всё стоит (очнуть — дело хозяина);
 * - хозяин вошёл — просыпается и живёт как обычно.
 * Чтобы вход в мир не будил/укладывал Борю зря, ждёт 10 с без хозяина; после перезапуска мира (метка в NBT) — сразу.
 * Ничейного Борю (без UUID хозяина) не касается.
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class СонБезХозяина implements ЖдётХозяина {
    @Unique private static final int ЖДАТЬ_ТИКОВ = 200;
    @Unique private static final int ИДТИ_НЕ_ДОЛЬШЕ = 600;
    @Unique private static final byte ЖИВЁТ = 0, К_КРОВАТИ = 1, ДОМОЙ = 2, СПИТ = 3, СТОИТ = 4, ЛЕЖИТ = 5;
    @Unique private static final String[] КАК = {"живёт", "идёт к кровати", "идёт домой", "спит", "стоит", "лежит без сознания"};

    @Unique private byte безХозяина$фаза;
    @Unique private int безХозяина$тиков;
    @Unique private int безХозяина$с;
    @Unique private BlockPos безХозяина$куда;
    @Unique private boolean безХозяина$изNbt;

    @Override
    public boolean ждётХозяина() {
        return this.безХозяина$фаза != ЖИВЁТ;
    }

    @Override
    public String ждётХозяинаКак() {
        return КАК[this.безХозяина$фаза];
    }

    @Unique
    private static boolean хозяинНеВИгре(BoryaEntity б, ServerLevel мир) {
        UUID х = Хозяева.хозяин(б);
        return х != null && мир.getServer().getPlayerList().getPlayer(х) == null;
    }

    @Inject(method = "customServerAiStep", at = @At("HEAD"), cancellable = true, remap = false)
    private void безХозяина$до(CallbackInfo ci) {
        BoryaEntity б = (BoryaEntity)(Object)this;
        if (!(б.level() instanceof ServerLevel мир)) return;
        boolean изNbt = this.безХозяина$изNbt;
        this.безХозяина$изNbt = false;
        if (!хозяинНеВИгре(б, мир)) {
            this.безХозяина$тиков = 0;
            if (this.безХозяина$фаза != ЖИВЁТ) this.безХозяина$проснуться(б);
            return;
        }
        if (this.безХозяина$фаза == ЖИВЁТ) {
            if (!изNbt && ++this.безХозяина$тиков < ЖДАТЬ_ТИКОВ) return;
            this.безХозяина$уснуть(б, мир);
        }
        if (this.безХозяина$фаза == К_КРОВАТИ || this.безХозяина$фаза == ДОМОЙ) return; // ходок работает, остальное — после него
        this.безХозяина$держать(б, мир);
        ci.cancel();
    }

    /** Идёт к кровати или домой: ходок своё сделал, остальной ИИ Бори стоит. */
    @Inject(method = "customServerAiStep", at = @At(value = "INVOKE", target = "Lnet/donila/friend/entity/WalkerEntity;customServerAiStep(Lnet/minecraft/server/level/ServerLevel;)V", shift = At.Shift.AFTER), cancellable = true, remap = false)
    private void безХозяина$послеХодока(CallbackInfo ci) {
        if (this.безХозяина$фаза != К_КРОВАТИ && this.безХозяина$фаза != ДОМОЙ) return;
        BoryaEntity б = (BoryaEntity)(Object)this;
        if (б.level() instanceof ServerLevel мир) this.безХозяина$идти(б, мир);
        ci.cancel();
    }

    @Unique
    private void безХозяина$уснуть(BoryaEntity б, ServerLevel мир) {
        McFriend.LOGGER.info("Боря: хозяина нет в игре — дела бросаю, жду его дома (хозяин {})", Хозяева.хозяин(б));
        Meters м = б.meters();
        if (м.value(Meters.СЫТОСТЬ) < 5.0) {
            McFriend.LOGGER.info("Боря: голодный засыпаю — сытость {} → 5", String.format(java.util.Locale.ROOT, "%.1f", м.value(Meters.СЫТОСТЬ)));
            м.set(Meters.СЫТОСТЬ, 5.0);
        }
        if (б.погиб()) {
            // без сознания (здоровье кончилось) — так и лежит до хозяина: «очнуться» — дело хозяина, тут только всё стоит
            this.безХозяина$фаза = ЛЕЖИТ;
            this.безХозяина$с = б.tickCount;
            McFriend.LOGGER.info("Боря: лежу без сознания — жду хозяина, ничего не трачу");
            return;
        }
        б.tasks().прервать(б, "хозяин вышел из игры");
        б.stop();
        б.bubble().замолчать();
        if (м.value(Meters.ЭНЕРГИЯ) < Tiredness.УСТАЛ) м.set(Meters.ЭНЕРГИЯ, Tiredness.УСТАЛ);
        б.обморокСохранён(false);
        if (б.getHealth() < б.getMaxHealth() / 2.0f) б.setHealth(б.getMaxHealth() / 2.0f);
        this.безХозяина$с = б.tickCount;
        BlockPos кровать = б.кровать().где();
        if (кровать != null && BoryaBed.изголовье(мир, кровать)) {
            this.безХозяина$куда = кровать;
            if (б.isSleeping() && кровать.equals(б.getSleepingPos().orElse(null))) {
                this.безХозяина$фаза = СПИТ;
            } else if (близко(б, кровать, 2.0) || !б.sendTo(кровать)) {
                this.безХозяина$лечь(б, мир);
            } else {
                this.безХозяина$фаза = К_КРОВАТИ;
                McFriend.LOGGER.info("Боря: иду к своей кровати {} — спать, пока тебя нет", кровать.toShortString());
            }
            return;
        }
        HomeMemory.Дом дом = б.дом().дом();
        if (дом != null) {
            this.безХозяина$куда = net.donila.friend.home.ПолДома.точка(б, дом);  // не низ коробки: у дома с подвалом это стена
            if (!близко(б, this.безХозяина$куда, 3.0) && б.sendTo(this.безХозяина$куда)) {
                this.безХозяина$фаза = ДОМОЙ;
                McFriend.LOGGER.info("Боря: кровати нет — иду домой {} и жду там", this.безХозяина$куда.toShortString());
                return;
            }
        }
        this.безХозяина$стоять(б, "кровати и дома нет — жду на месте");
    }

    @Unique
    private static boolean близко(BoryaEntity б, BlockPos где, double даль) {
        double dx = б.getX() - (где.getX() + 0.5), dz = б.getZ() - (где.getZ() + 0.5);
        return dx * dx + dz * dz <= даль * даль && Math.abs(б.getY() - где.getY()) < 2.5;
    }

    @Unique
    private void безХозяина$идти(BoryaEntity б, ServerLevel мир) {
        boolean долго = б.tickCount - this.безХозяина$с > ИДТИ_НЕ_ДОЛЬШЕ;
        if (this.безХозяина$фаза == К_КРОВАТИ) {
            if (близко(б, this.безХозяина$куда, 2.0) || долго) {
                if (долго) McFriend.LOGGER.info("Боря: до кровати не дошёл за {} с — ложусь сразу", ИДТИ_НЕ_ДОЛЬШЕ / 20);
                this.безХозяина$лечь(б, мир);
            }
        } else if (близко(б, this.безХозяина$куда, 3.0) || долго) {
            this.безХозяина$стоять(б, долго ? "домой не дошёл — жду тут" : "дошёл домой — жду тут");
        }
    }

    @Unique
    private void безХозяина$лечь(BoryaEntity б, ServerLevel мир) {
        BlockPos кровать = this.безХозяина$куда;
        б.stop();
        BlockState s = кровать == null ? null : мир.getBlockState(кровать);
        if (s == null || !BoryaBed.изголовье(мир, кровать) || (Boolean)s.getValue((Property)BedBlock.OCCUPIED)) {
            this.безХозяина$стоять(б, "кровать занята или пропала — жду рядом");
            return;
        }
        б.startSleeping(кровать);
        б.bubble().спит(true);
        this.безХозяина$фаза = СПИТ;
        McFriend.LOGGER.info("Боря: лёг в свою кровать {} — сплю, пока тебя нет", кровать.toShortString());
    }

    @Unique
    private void безХозяина$стоять(BoryaEntity б, String почему) {
        б.stop();
        this.безХозяина$фаза = СТОИТ;
        McFriend.LOGGER.info("Боря: {}", почему);
    }

    /** Каждый тик, пока спит или стоит: на месте, во сне сил прибывает. */
    @Unique
    private void безХозяина$держать(BoryaEntity б, ServerLevel мир) {
        if (this.безХозяина$фаза == СПИТ) {
            if (!б.isSleeping()) {
                if (this.безХозяина$куда != null && BoryaBed.изголовье(мир, this.безХозяина$куда)) this.безХозяина$лечь(б, мир);
                else this.безХозяина$стоять(б, "кровати больше нет — жду на месте");
                return;
            }
            б.getSleepingPos().ifPresent(к -> {
                б.setPos(к.getX() + 0.5, к.getY() + 0.6875, к.getZ() + 0.5);
                б.setDeltaMovement(Vec3.ZERO);
            });
            Meter энергия = б.meters().get(Meters.ЭНЕРГИЯ);
            if (энергия != null) энергия.add(Tiredness.ЗА_ТИК_СНА);
            if (б.getHealth() < б.getMaxHealth()) б.heal(б.getMaxHealth() / (float)Tiredness.НОЧЬ_ТИКОВ);
            return;
        }
        б.getNavigation().stop();
        Vec3 v = б.getDeltaMovement();
        б.setDeltaMovement(0.0, v.y, 0.0);
    }

    @Unique
    private void безХозяина$проснуться(BoryaEntity б) {
        McFriend.LOGGER.info("Боря: хозяин в игре — просыпаюсь (был: {})", КАК[this.безХозяина$фаза]);
        boolean лежал = this.безХозяина$фаза == ЛЕЖИТ;
        this.безХозяина$фаза = ЖИВЁТ;
        this.безХозяина$тиков = 0;
        this.безХозяина$куда = null;
        if (лежал) return;
        б.stop();
        if (б.isSleeping()) б.stopSleeping();
        б.bubble().спит(false);
    }

    /** Ждёт хозяина — неуязвим: ни злые мобы, ни огонь, ни голод (кроме /kill и пустоты). */
    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true, remap = false)
    private void безХозяина$неБольно(ServerLevel мирУдара, DamageSource откуда, float сколько, CallbackInfoReturnable<Boolean> cir) {
        if (this.безХозяина$фаза != ЖИВЁТ && !откуда.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) cir.setReturnValue(false);
    }

    @Inject(method = "isInvulnerableTo", at = @At("HEAD"), cancellable = true, remap = false)
    private void безХозяина$неуязвим(ServerLevel мирУдара, DamageSource откуда, CallbackInfoReturnable<Boolean> cir) {
        if (this.безХозяина$фаза != ЖИВЁТ && !откуда.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) cir.setReturnValue(true);
    }

    /** Ждёт хозяина — не толкается и не запоминает, кто толкнул. */
    @Inject(method = "push", at = @At("HEAD"), cancellable = true, remap = false)
    private void безХозяина$неТолкать(Entity кто, CallbackInfo ci) {
        if (this.безХозяина$фаза != ЖИВЁТ) ci.cancel();
    }

    @Inject(method = "/^\\u0437\\u0430\\u043f\\u0438\\u0441\\u0430\\u0442\\u044c\\u0422\\u0435\\u0433$/", at = @At("TAIL"), remap = false) // 26.3: тег Бори пишет записатьТег
    private void безХозяина$записать(CompoundTag тег, CallbackInfo ci) {
        if (this.безХозяина$фаза != ЖИВЁТ) тег.putBoolean("ждётХозяина", true);
    }

    @Inject(method = "/^\\u043f\\u0440\\u043e\\u0447\\u0435\\u0441\\u0442\\u044c\\u0422\\u0435\\u0433$/", at = @At("TAIL"), remap = false)
    private void безХозяина$прочитать(CompoundTag тег, CallbackInfo ci) {
        this.безХозяина$изNbt = тег.getBooleanOr("ждётХозяина", false);
    }
}
