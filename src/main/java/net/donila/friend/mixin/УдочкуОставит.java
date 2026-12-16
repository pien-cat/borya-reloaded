package net.donila.friend.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Рыбалка;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Рыбалка: Боря теперь умеет рыбачить — подаренную удочку больше не кидает обратно (Инструменты → Toss.подНоги),
 * а кладёт в мешок (реплики gift_rod переписаны: «теперь порыбачу»). Мешок полон — кидает, как раньше.
 * Другие броски удочки (не из разбора подарков-инструментов) не трогает.
 */
@Mixin(value = Toss.class, remap = false)
public abstract class УдочкуОставит {
    @Inject(method = "/^\\u043f\\u043e\\u0434\\u041d\\u043e\\u0433\\u0438$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void оставить(LivingEntity кто, ItemStack что, Vec3 куда, CallbackInfoReturnable<ItemEntity> cir) {
        if (!(кто instanceof BoryaEntity б) || кто.level().isClientSide() || !Рыбалка.удочка(что) || !изПодарка()) return;
        ItemStack остаток = ((SimpleContainer) б.bag()).addItem(что);
        McFriend.LOGGER.info("Боря: подаренную удочку оставил себе{}", остаток.isEmpty() ? "" : " — мешок полон, отдаю");
        if (остаток.isEmpty()) { cir.setReturnValue(null); return; }
        что.setCount(остаток.getCount());
    }

    private static boolean изПодарка() {
        return StackWalker.getInstance().walk(с -> с.limit(6).anyMatch(к -> к.getClassName().equals("net.donila.friend.task.Инструменты")));
    }
}
