package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.ЕдаТебе;
import net.donila.friend.task.Поесть;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Найди еды»: «Поесть.заказ» нёс, как только в мешке 4–7 штук еды — хоть 4 сырые курицы (жалоба 12.12).
 * Теперь в заказе «хватит» — это {@value ЕдаТебе#ХВАТИТ} сытости игрока (сырое — как пожаренное; пожарит «ЕдаТебе»).
 * Только внутри заказа: в «отдать» счёт штук для фразы «принёс N» прежний.
 */
@Mixin(value = Поесть.class, remap = false)
public abstract class НайдиЕдыСытно {
    private static final ThreadLocal<Boolean> ВЗАКАЗЕ = ThreadLocal.withInitial(() -> false);

    @Inject(method = "/^\\u0437\\u0430\\u043a\\u0430\\u0437$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void заказНачат(BoryaEntity who, net.minecraft.server.level.ServerLevel мир, CallbackInfoReturnable<Boolean> cir) {
        // «ЕдаТебе» только что кончила шаг и, может, ещё жарит/печёт — дать ей взяться первой
        if (ЕдаТебе.подождать(who)) { cir.setReturnValue(false); return; }
        ЕдаТебе.запас(who); // свой запас Бори — снять в начале заказа
        ВЗАКАЗЕ.set(true);
    }

    @Inject(method = "/^\\u0437\\u0430\\u043a\\u0430\\u0437$/", at = @At("RETURN"), remap = false, require = 1)
    private void заказКончен(BoryaEntity who, net.minecraft.server.level.ServerLevel мир, CallbackInfoReturnable<Boolean> cir) {
        ВЗАКАЗЕ.set(false);
    }

    @Inject(method = "/^\\u0435\\u0434\\u044b$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void сытостьВместоШтук(BoryaEntity who, CallbackInfoReturnable<Integer> cir) {
        if (ВЗАКАЗЕ.get()) cir.setReturnValue(ЕдаТебе.хватит(who) ? 1000 : 0);
        else if (who.найдиЕды() != null) cir.setReturnValue(ЕдаТебе.штукОтдаст(who)); // «принёс тебе N» — без своего запаса
    }

    @Shadow(remap = false) private net.minecraft.world.item.ItemStack еда;

    /** съел своё — запас на заказ меньше на штуку (иначе съеденное из запаса уменьшило бы порцию игрока) */
    @Inject(method = "/^\\u0435\\u0441\\u0442\\u044c$/", at = @At(value = "INVOKE", target = "Lnet/donila/friend/food/Food;eat(Lnet/minecraft/world/Container;Lnet/minecraft/world/item/ItemStack;)D", remap = false), remap = false, require = 1)
    private void съелСвоё(BoryaEntity who, CallbackInfo ci) {
        if (this.еда != null && !this.еда.isEmpty()) ЕдаТебе.съелСвоё(who, this.еда.getItem());
    }

    @Shadow(remap = false) @org.spongepowered.asm.mixin.Final private static java.util.regex.Pattern СЛОВО_ОТДАТЬ;
    @Shadow(remap = false) private int отложено;
    @Shadow(remap = false) private net.minecraft.server.level.ServerPlayer отложеноКому;
    @Shadow(remap = false) private long отложеноС;

    /** «Найди еды» отдаёт: порция без своего запаса Бори, готовое лучше сырого (живая игра 12.12: «отдал свою») */
    @Inject(method = "/^\\u043e\\u0442\\u043b\\u043e\\u0436\\u0435\\u043d\\u043d\\u043e\\u0435$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void порциейБезЗапаса(BoryaEntity who, CallbackInfo ci) {
        if (this.отложено >= 0 || this.отложеноКому == null || !ЕдаТебе.естьЗапас(who)) return;
        long сейчас = who.level().getGameTime();
        String текст = who.bubble().текст();
        boolean слово = текст != null && СЛОВО_ОТДАТЬ.matcher(текст.toLowerCase(java.util.Locale.ROOT)).find();
        if (сейчас - this.отложеноС < 5L || !слово && who.bubble().говорит() && сейчас - this.отложеноС < 100L) { ci.cancel(); return; }
        ЕдаТебе.отдатьПорцию(who, this.отложеноКому.position());
        this.отложено = 0;
        this.отложеноКому = null;
        ci.cancel();
    }
}
