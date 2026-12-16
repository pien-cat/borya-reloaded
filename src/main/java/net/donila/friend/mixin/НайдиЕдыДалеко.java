package net.donila.friend.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.Поесть;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * «Найди еды» (просьба игрока 12.12: «далеко уходить может, хоть на 300»):
 *  - обход по кругу: радиус 100 бл вокруг тебя (без тебя — 128), второй круг вдвое шире; дальше 150/300 бл от тебя не уходит;
 *  - зверей ищет в 96 бл, а не в 64;
 *  - на заказ 20 минут вместо 10;
 *  - несёт: ты дальше 64 бл — переносится к тебе («поближе», где ты не видишь); не вышло — идёт пешком, через 15 с без дороги —
 *    перенос «нет дороги»; через минуту так и не дошёл — как раньше: носит с собой и отдаст при встрече.
 * Только когда идёт заказ; свой голод — как было. Константы сверены по байткоду (обходить: 64 → предел, 48/64 → радиус).
 */
@Mixin(value = Поесть.class, remap = false)
public abstract class НайдиЕдыДалеко {
    private static final java.util.Map<java.util.UUID, Long> ДАЛЕКО_С = new java.util.concurrent.ConcurrentHashMap<>();

    private static boolean заказ(BoryaEntity who) {
        return who.найдиЕды() != null;
    }

    @ModifyConstant(method = "/^\\u043e\\u0431\\u0445\\u043e\\u0434\\u0438\\u0442\\u044c$/", constant = @Constant(doubleValue = 64.0, ordinal = 0), remap = false, require = 1)
    private double пределОтТебя(double было, @Local(argsOnly = true) BoryaEntity who) {
        return заказ(who) ? 150.0 : было;
    }

    @ModifyConstant(method = "/^\\u043e\\u0431\\u0445\\u043e\\u0434\\u0438\\u0442\\u044c$/", constant = @Constant(doubleValue = 48.0), remap = false, require = 1)
    private double радиусВокругТебя(double было, @Local(argsOnly = true) BoryaEntity who) {
        return заказ(who) ? 100.0 : было;
    }

    @ModifyConstant(method = "/^\\u043e\\u0431\\u0445\\u043e\\u0434\\u0438\\u0442\\u044c$/", constant = @Constant(doubleValue = 64.0, ordinal = 1), remap = false, require = 1)
    private double радиусВокругСебя(double было, @Local(argsOnly = true) BoryaEntity who) {
        return заказ(who) ? 128.0 : было;
    }

    @ModifyConstant(method = "/^\\u0437\\u0430\\u043a\\u0430\\u0437$/", constant = @Constant(intValue = 64), remap = false, require = 1)
    private int зверейВЗаказе(int было, @Local(argsOnly = true) BoryaEntity who) {
        return 96;
    }

    @ModifyConstant(method = "/^\\u043e\\u0445\\u043e\\u0442\\u0430\\u0414\\u0430\\u043b\\u044c\\u0448\\u0435$/", constant = @Constant(intValue = 64), remap = false, require = 1)
    private int зверейДальше(int было, @Local(argsOnly = true) BoryaEntity who) {
        return заказ(who) ? 96 : было;
    }

    @ModifyConstant(method = "/^\\u0437\\u0430\\u043a\\u0430\\u0437$/", constant = @Constant(longValue = 12000L), remap = false, require = 1)
    private long дольшеИскать(long было) {
        return 24000L;
    }

    @ModifyConstant(method = "/^\\u043e\\u0442\\u0434\\u0430\\u0442\\u044c$/", constant = @Constant(doubleValue = 60.0), remap = false, require = 1)
    private double нестиДоТебя(double было, @Local(argsOnly = true) BoryaEntity who) {
        Long с = ДАЛЕКО_С.get(who.getUUID());
        return с != null && who.level().getGameTime() - с > 1200L ? было : 100000.0;
    }

    @Inject(method = "/^\\u043e\\u0442\\u0434\\u0430\\u0442\\u044c$/", at = @At("HEAD"), remap = false, require = 1)
    private void кТебеСЕдой(BoryaEntity who, ServerLevel мир, long сейчас, CallbackInfo ci) {
        if (who.найдиЕды() == null) return;
        ServerPlayer ты = мир.getServer().getPlayerList().getPlayer(who.найдиЕды());
        if (ты == null || ты.level() != мир || who.distanceTo(ты) <= 64.0) { ДАЛЕКО_С.remove(who.getUUID()); return; }
        long с = ДАЛЕКО_С.computeIfAbsent(who.getUUID(), k -> сейчас);
        if (сейчас % 20L != 0L) return;
        if (Teleport.поближе(who, ты)) return;
        if (сейчас - с >= 300L) Teleport.кТебеНетДороги(who, ты, "«Найди еды», несу тебе издалека");
    }
}
