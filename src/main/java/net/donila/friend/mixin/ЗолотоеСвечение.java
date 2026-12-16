package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.СвечениеБори;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 12.12, просьба: контур Бори (когда он светится — в норе и пока ведёт к алмазам) золотой, а не белый.
 * Цвет контура игра берёт из цвета команды (Entity.getTeamColorValue, getTeamColor): у Бори своего метода нет —
 * добавляем свой. Цвет и выключатель — в entity/СвечениеБори (для окна настроек). Мягкий размытый край — в шейдере assets/minecraft/shaders/program/entity_outline_box_blur.fsh.
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class ЗолотоеСвечение {
    public int getTeamColor() {
        return СвечениеБори.цвет((BoryaEntity) (Object) this); // по умолчанию золото 0xFFC83C
    }
}
