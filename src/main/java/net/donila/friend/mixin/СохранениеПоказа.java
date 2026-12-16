package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import java.lang.reflect.Field;
import net.donila.friend.McFriend;
import net.donila.friend.task.ДоПодарка;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.donila.friend.port.Порт26;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BoryaEntity.class)
public abstract class СохранениеПоказа {
    private static final String КЛЮЧ = "McFriendCraftOriginalOffhand";

    @Inject(method = "/^\\u0437\\u0430\\u043f\\u0438\\u0441\\u0430\\u0442\\u044c\\u0422\\u0435\\u0433$/", at = @At("RETURN"), remap = false)
    private void сохранитьРуку(CompoundTag тег, CallbackInfo ci) {
        BoryaEntity боря = (BoryaEntity)(Object)this;
        ItemStack исходный = исходныйПредмет(боря);
        if (исходный == null) return;
        // 26.3: снаряжение пишется ванилью отдельно («equipment»), сюда не попадает;
        // показанный предмет в левой руке заменяется исходным при загрузке (ниже)
        if (исходный.isEmpty()) тег.put(КЛЮЧ, new CompoundTag());
        else тег.put(КЛЮЧ, Порт26.сохранить(исходный, боря.registryAccess()));
    }

    @Inject(method = "/^\\u043f\\u0440\\u043e\\u0447\\u0435\\u0441\\u0442\\u044c\\u0422\\u0435\\u0433$/", at = @At("RETURN"), remap = false)
    private void восстановитьРуку(CompoundTag тег, CallbackInfo ci) {
        if (!тег.contains(КЛЮЧ)) return;
        BoryaEntity боря = (BoryaEntity)(Object)this;
        ItemStack предмет = Порт26.разобратьИлиПусто(боря.registryAccess(), тег.getCompoundOrEmpty(КЛЮЧ));
        боря.setItemSlot(EquipmentSlot.OFFHAND, предмет);
        боря.setDropChance(EquipmentSlot.OFFHAND, 0.085F);
    }

    /**
     * Если текущее занятие держит Мастерскую, которая сейчас показывает сделанную вещь,
     * возвращает предмет, лежавший в левой руке до показа. Байткод Мастерской не меняется.
     */
    private static ItemStack исходныйПредмет(BoryaEntity боря) {
        try {
            Object дело = боря.tasks().current();
            if (дело == null) return null;
            if (дело instanceof ДоПодарка подарок) return подарок.mcfriend$былоВЛевой();
            for (Class<?> c = дело.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (!f.getType().getName().equals("net.donila.friend.task.Мастерская")) continue;
                    f.setAccessible(true);
                    Object м = f.get(дело);
                    if (м == null) continue;
                    Field показывает = м.getClass().getDeclaredField("показывает");
                    показывает.setAccessible(true);
                    if (!показывает.getBoolean(м)) continue;
                    Field было = м.getClass().getDeclaredField("былоВЛевой");
                    было.setAccessible(true);
                    return (ItemStack) было.get(м);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            McFriend.LOGGER.error("Боря: не удалось узнать предмет левой руки до показа", e);
        }
        return null;
    }
}
