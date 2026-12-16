package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.ЛучшийДруг;
import net.donila.friend.task.МешокПобольше;
import net.minecraft.world.entity.Entity;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Дружба «Лучший друг»: узелок с твоими вещами — в NBT Бори («узелок»); Борю убрали насовсем — узелок высыпается.
 * «Сторож»: раз в секунду — если Боря лёг, а ты дома и не спишь, будит на пост (Сторож.вместоСна).
 * «Мешок побольше»: раз в секунду в начале тика Бори — флаг «новые ячейки можно заполнять» по навыку хозяина.
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class УзелокБори {
    @Inject(method = "/^\\u0437\\u0430\\u043f\\u0438\\u0441\\u0430\\u0442\\u044c\\u0422\\u0435\\u0433$/", at = @At("TAIL"), remap = false, require = 1)
    private void записатьУзелок(CompoundTag тег, CallbackInfo ci) {
        ЛучшийДруг.записать((BoryaEntity) (Object) this, тег);
    }

    @Inject(method = "/^\\u043f\\u0440\\u043e\\u0447\\u0435\\u0441\\u0442\\u044c\\u0422\\u0435\\u0433$/", at = @At("TAIL"), remap = false, require = 1)
    private void прочитатьУзелок(CompoundTag тег, CallbackInfo ci) {
        ЛучшийДруг.прочитать((BoryaEntity) (Object) this, тег);
    }

    @Inject(method = "remove", at = @At("HEAD"), remap = false, require = 1)
    private void высыпать(Entity.RemovalReason почему, CallbackInfo ci) {
        BoryaEntity б = (BoryaEntity) (Object) this;
        if (!б.level().isClientSide() && почему.shouldDestroy()) ЛучшийДруг.высыпать(б);
    }

    @Inject(method = "tick", at = @At("HEAD"), remap = false, require = 1)
    private void мешокПобольше(CallbackInfo ci) {
        BoryaEntity б = (BoryaEntity) (Object) this;
        if (б.level().isClientSide() || б.tickCount % 20 != 0 || !(б.bag() instanceof МешокБори м)) return;
        boolean[] да = {false};
        Хозяева.какВТике(б, () -> да[0] = OpenSkills.открыт("borya", МешокПобольше.НАВЫК));
        Хозяева.какВТике(б, () -> net.donila.friend.task.Сторож.вместоСна(б)); // «Сторож»: ты дома и не спишь — не спать, а на пост
        if (м.больше != да[0]) {
            м.больше = да[0];
            net.donila.friend.McFriend.LOGGER.info("Боря: мешок — новых ячеек {}", да[0] ? "9, теперь общих 36" : "нет (узел не взят)");
        }
    }
}
