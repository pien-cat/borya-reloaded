package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.ЗапасЖелеза;
import net.donila.friend.task.СтанцииБори;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * T14 D3: игрок сломал печку Бори и подобрал её — раньше Боря просил только руду («Положи руду обратно
 * в печку», хотя печки нет), а печку назад не просил и садился просить булыжник. Теперь просит вернуть печку
 * и берёт её, если игрок бросит; руду просит без слов про печку. Логика — в task/СтанцииБори.
 */
@Mixin(value = ЗапасЖелеза.class, remap = false)
public abstract class ПечкуВерни {
    // void подобратьСЗемли(BoryaEntity, ServerLevel)
    @Inject(method = "/^\\u043f\\u043e\\u0434\\u043e\\u0431\\u0440\\u0430\\u0442\\u044c\\u0421\\u0417\\u0435\\u043c\\u043b\\u0438$/", at = @At("HEAD"), remap = false)
    private void доПодбора(BoryaEntity who, ServerLevel мир, CallbackInfo ci) { СтанцииБори.доПодбора((ЗапасЖелеза) (Object) this); }

    @Inject(method = "/^\\u043f\\u043e\\u0434\\u043e\\u0431\\u0440\\u0430\\u0442\\u044c\\u0421\\u0417\\u0435\\u043c\\u043b\\u0438$/", at = @At("TAIL"), remap = false)
    private void послеПодбора(BoryaEntity who, ServerLevel мир, CallbackInfo ci) { СтанцииБори.послеПодбора((ЗапасЖелеза) (Object) this, who, мир); }

    // Identifier фразаВерни()
    @Inject(method = "/^\\u0444\\u0440\\u0430\\u0437\\u0430\\u0412\\u0435\\u0440\\u043d\\u0438$/", at = @At("RETURN"), cancellable = true, remap = false)
    private void фразаБезПечки(CallbackInfoReturnable<Identifier> cir) {
        cir.setReturnValue(СтанцииБори.фразаВерни((ЗапасЖелеза) (Object) this, cir.getReturnValue()));
    }
}
