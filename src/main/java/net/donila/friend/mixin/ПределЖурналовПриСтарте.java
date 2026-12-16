package net.donila.friend.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.debug.ПределЖурналов;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** T23: включить ротацию журналов Бори при запуске мода; выбор «медь — руда» (МедьРуда); склад (Склад). */
@Mixin(value = McFriend.class, remap = false)
public abstract class ПределЖурналовПриСтарте {
    @Inject(method = "onInitialize", at = @At("RETURN"), remap = false)
    private void пределЖурналов(CallbackInfo ci) {
        ПределЖурналов.register();
        net.donila.friend.task.МедьРуда.register();
        net.donila.friend.task.Склад.register();  // сортировка: выключатель, ответы про сундуки — агент сортировки
        net.donila.friend.home.АдминПоСети.register();
    }
}
