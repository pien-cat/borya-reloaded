package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЧьиБлоки;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;

/** Карточка 358: «ты строишь» — только на свежие блоки хозяина этого Бори. */
@Mixin(value = HomeEvents.class, remap = false)
public abstract class СвояСтройка {
    @WrapMethod(method = "/^\\u043f\\u0443\\u043d\\u043a\\u0442\\u041f\\u0435\\u0440\\u0432\\u044b\\u0439$/", remap = false, require = 1)
    private boolean толькоХозяина(BoryaEntity who, ServerLevel мир, List<HomeGuess.Оценка> рядом, long сейчас, Operation<Boolean> исходно) {
        UUID хозяин = Хозяева.хозяин(who);
        if (хозяин == null) return исходно.call(who, мир, рядом, сейчас);
        return ЧьиБлоки.толькоХозяина(хозяин, мир, () -> исходно.call(who, мир, рядом, сейчас));
    }
}
