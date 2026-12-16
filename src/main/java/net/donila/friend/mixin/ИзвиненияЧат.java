package net.donila.friend.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.task.Извинения;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Карточка 293: слушать чат для «прости»; карточка 304: сеть навыков. */
@Mixin(value = McFriend.class, remap = false)
public abstract class ИзвиненияЧат {
    @Inject(method = "onInitialize", at = @At("TAIL"), remap = false)
    private void слушатьИзвинения(CallbackInfo ci) {
        Извинения.регистрация();
        net.donila.friend.skills.НавыкиСеть.регистрация();
        net.donila.friend.entity.Внешность.регистрация();
        net.donila.friend.entity.Обращение.регистрация();  // обращение к игроку
        net.donila.friend.entity.НастройкиБори.регистрация();  // окно «Настройки Бори»
        net.donila.friend.task.Привычки.регистрация();  // привычки игрока: подхват и веса
        net.donila.friend.entity.ЗоныИгрока.регистрация();  // дом, огород, ферма из окна настроек
        net.donila.friend.task.СкладИзОкна.регистрация();  // сундуки из окна настроек
        net.donila.friend.entity.ЧьиЯщики.регистрация();
        net.donila.friend.task.ЗвериДрузья.регистрация();  // звери-друзья: память, события, окно (милые мобы)
    }
}
