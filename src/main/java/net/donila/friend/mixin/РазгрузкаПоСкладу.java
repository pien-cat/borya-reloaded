package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Лишнее;
import net.donila.friend.task.Склад;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Кладёт лишнее в сундук» и «разгрузиться» — по правилам склада, а не в ближайший сундук с местом.
 * Лишнее.сундук(): сундук из плана (категория, подпись, пустой под новую категорию); Лишнее.вЯщик(): у сундука
 * кладётся только то, что запланировано в него (вЯщик зовут и Лишнее.положить, и МешокПобольше.положить).
 * Подробно — Склад.java, раздел «разгрузка».
 */
@Mixin(value = Лишнее.class, remap = false)
public abstract class РазгрузкаПоСкладу {
    // public static BlockPos сундук(BoryaEntity, ServerLevel, double)
    @Inject(method = "/^\\u0441\\u0443\\u043d\\u0434\\u0443\\u043a$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void поСкладу(BoryaEntity who, ServerLevel мир, double даль, CallbackInfoReturnable<BlockPos> cir) {
        cir.setReturnValue(Склад.сундукДляЛишнего(who, мир, даль));
    }

    // static ItemStack вЯщик(Container, ItemStack) — вернуть, что не легло
    @Inject(method = "/^\\u0432\\u042f\\u0449\\u0438\\u043a$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void толькоСвоё(Container ящик, ItemStack s, CallbackInfoReturnable<ItemStack> cir) {
        if (Склад.неКласть(s)) cir.setReturnValue(s);
    }
}
