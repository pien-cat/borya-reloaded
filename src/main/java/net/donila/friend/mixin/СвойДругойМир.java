package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.task.ДругойМир;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.entity.EntityTypeTest;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Карточка 305: переход игрока в Незер/Край касается только его Бори (раньше все Бори на сервере
 * выключали «за мной» и шли домой). «Дракон убит» — только Борям, чей хозяин сейчас в Крае.
 */
@Mixin(value = ДругойМир.class, remap = false)
public abstract class СвойДругойМир {
    // номер лямбды javac меняется — выбираем по параметрам (26.3)
    @WrapOperation(method = "/^lambda\\$\\u043f\\u043e\\u0434\\u043a\\u043b\\u044e\\u0447\\u0438\\u0442\\u044c\\$\\d+$/ desc=/^\\(Lnet\\/minecraft\\/server\\/level\\/ServerPlayer;/", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Ljava/util/function/Predicate;)Ljava/util/List;"), remap = false, require = 1)
    private static List<?> толькоСвой(ServerLevel мир, EntityTypeTest<?, ?> тип, Predicate<?> отбор, Operation<List<?>> исходно, @Local(argsOnly = true) ServerPlayer ты) {
        return Хозяева.безЧужих(исходно.call(мир, тип, отбор), ты);
    }

    @WrapOperation(method = "/^lambda\\$\\u043f\\u043e\\u0434\\u043a\\u043b\\u044e\\u0447\\u0438\\u0442\\u044c\\$\\d+$/ desc=/^\\(Lnet\\/minecraft\\/world\\/entity\\/Entity;/", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Ljava/util/function/Predicate;)Ljava/util/List;"), remap = false, require = 1)
    private static List<?> хозяинВКрае(ServerLevel мир, EntityTypeTest<?, ?> тип, Predicate<?> отбор, Operation<List<?>> исходно, @Local(argsOnly = true) ServerLevel край) {
        List<?> все = исходно.call(мир, тип, отбор);
        List<Object> там = new ArrayList<>();
        for (Object о : все) {
            UUID х = о instanceof BoryaEntity б ? Хозяева.хозяин(б) : null;
            if (х == null) { там.add(о); continue; }
            for (Player и : край.players()) if (х.equals(и.getUUID())) { там.add(о); break; }
        }
        return там;
    }

    // public void тыПерешёл(BoryaEntity, Мир, Мир): «ты» внутри — хозяин, как в тике
    @WrapMethod(method = "/^\\u0442\\u044b\\u041f\\u0435\\u0440\\u0435\\u0448\\u0451\\u043b$/", remap = false, require = 1)
    private void перешёлКакВТике(BoryaEntity who, ДругойМир.Мир откуда, ДругойМир.Мир куда, Operation<Void> исходно) {
        Хозяева.какВТике(who, () -> исходно.call(who, откуда, куда));
    }
}
