package net.donila.friend.mixin;

import java.lang.reflect.Method;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Wood;
import net.donila.friend.wood.Request;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * T10/T05: «Добудь дерева», когда к деревьям нет дороги. Раньше Боря без конца перебирал
 * недоступные деревья (десятки за 4000 тиков) без фразы и без исхода. Теперь после трёх
 * выбранных подряд деревьев, с которых не добыто ни одного бревна, вызывается штатный исход
 * «деревьев нет»: сначала поход к дальнему лесу, затем отказ с отдачей нарубленного.
 */
@Mixin(value = Wood.class, remap = false)
public abstract class ДроваБезДороги {
    @Unique private static final int ПОДРЯД = 3;
    @Unique private static Method НЕТ_ДЕРЕВЬЕВ;
    @Unique private Request mcfriend$просьба;
    @Unique private net.minecraft.core.BlockPos mcfriend$дерево;
    @Unique private int mcfriend$нарубленоПриВыборе;
    @Unique private int mcfriend$неудачПодряд;

    @Inject(method = "tick", at = @At("RETURN"), remap = false)
    private void счётНеудач(BoryaEntity who, CallbackInfo ci) {
        Request р = who.дрова();
        if (р == null || !(who.level() instanceof ServerLevel мир)) { this.mcfriend$просьба = null; return; }
        if (р != this.mcfriend$просьба) {
            this.mcfriend$просьба = р;
            this.mcfriend$дерево = р.дерево;
            this.mcfriend$нарубленоПриВыборе = р.нарублено;
            this.mcfriend$неудачПодряд = 0;
            return;
        }
        if (java.util.Objects.equals(р.дерево, this.mcfriend$дерево)) return;
        // выбранное дерево сменилось: неудача, если с прежнего не добыто ни одного бревна
        if (this.mcfriend$дерево != null) {
            if (р.нарублено > this.mcfriend$нарубленоПриВыборе) this.mcfriend$неудачПодряд = 0;
            else ++this.mcfriend$неудачПодряд;
        }
        this.mcfriend$дерево = р.дерево;
        this.mcfriend$нарубленоПриВыборе = р.нарублено;
        if (this.mcfriend$неудачПодряд < ПОДРЯД) return;
        this.mcfriend$неудачПодряд = 0;
        McFriend.LOGGER.info("Боря: дрова — к {} деревьям подряд дороги нет ({}/{}), {}", ПОДРЯД, р.нарублено, р.сколько,
            р.далеко ? "бросаю" : "поищу лес дальше");
        try {
            if (НЕТ_ДЕРЕВЬЕВ == null) {
                НЕТ_ДЕРЕВЬЕВ = Wood.class.getDeclaredMethod("нетДеревьев", BoryaEntity.class, ServerLevel.class, Request.class);
                НЕТ_ДЕРЕВЬЕВ.setAccessible(true);
            }
            НЕТ_ДЕРЕВЬЕВ.invoke(this, who, мир, р);
        } catch (ReflectiveOperationException | RuntimeException e) {
            McFriend.LOGGER.error("Боря: дрова — не удалось завершить поручение без дороги", e);
        }
    }
}
