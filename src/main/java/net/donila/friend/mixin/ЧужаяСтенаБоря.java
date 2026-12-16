package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЧужиеСтены;
import net.donila.friend.talk.Lines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;

/** Замуровал чужой: обиды на хозяина нет, «ломаю сам» — свои фразы. */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class ЧужаяСтенаБоря {
    @WrapMethod(method = "/^\\u043e\\u0431\\u0438\\u0434\\u0435\\u043b\\u0441\\u044f\\u0417\\u0430\\u0421\\u0442\\u0435\\u043d\\u0443$/", remap = false, require = 1)
    private void безОбиды(long когда, Operation<Void> исходно) {
        if (ЧужиеСтены.чужой((BoryaEntity) (Object) this) == null) исходно.call(когда);
    }

    @WrapMethod(method = "/^\\u0432\\u043e\\u0440\\u0447\\u0430\\u0442\\u044c\\u041d\\u0435\\u0413\\u043b\\u044f\\u0434\\u044f$/", remap = false, require = 1)
    private boolean ломаюЧужое(Identifier вид, Operation<Boolean> исходно) {
        if (Lines.ЗАМУРОВАН_ЛОМАЮ.equals(вид) && ЧужиеСтены.чужой((BoryaEntity) (Object) this) != null) {
            ЧужиеСтены.реплики();
            return исходно.call(ЧужиеСтены.ЛОМАЮ);
        }
        return исходно.call(вид);
    }
}
