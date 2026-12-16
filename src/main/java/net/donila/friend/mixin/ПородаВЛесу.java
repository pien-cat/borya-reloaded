package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Wood;
import net.donila.friend.wood.Request;
import net.donila.friend.wood.Trees;
import net.donila.friend.wood.ПородыДров;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Просили породу — из найденных деревьев годятся только её.
 * Отметка 5 (10.12): просили «Тёмный дуб» — Боря говорил «Другое сойдёт?» (wood_other_kind), хотя рубил тёмный дуб:
 * Wood.выбрать сверял с породами, что рубила ты (Chops), а не с просьбой. Порода просьбы важнее — эта фраза не нужна.
 * Нет просимой породы — выбрать получает пустой список и идёт искать дальше, как раньше.
 */
@Mixin(value = Wood.class, remap = false)
public abstract class ПородаВЛесу {
    @WrapMethod(method = "/^\\u0432\\u044b\\u0431\\u0440\\u0430\\u0442\\u044c$/", remap = false)
    private Trees.Дерево толькоЭта(BoryaEntity who, ServerLevel мир, Request р, List<Trees.Дерево> найдено, Operation<Trees.Дерево> исходно) {
        if (р != null && ПородыДров.порода(р) != null) р.другаяСказал = true;
        return исходно.call(who, мир, р, ПородыДров.отобрать(р, найдено));
    }
}
