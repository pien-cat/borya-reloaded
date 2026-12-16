package net.donila.friend.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.ПоказываетРуду;
import net.donila.friend.task.УчёбаКирки;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Учёба кирке (живая игра 08.12): Боря просит показать новую руду, сразу идёт к ней и ждёт у неё до 30 с,
 * даже если ты ходишь вокруг.
 */
@Mixin(value = ПоказываетРуду.class, remap = false)
public abstract class УчёбаКиркиПоказ {
    @Inject(method = "begin", at = @At("HEAD"), remap = false, require = 1)
    private void передПоказом(BoryaEntity who, CallbackInfo ci) {
        УчёбаКирки.передПоказом(who);
    }

    @Inject(method = "begin", at = @At("RETURN"), remap = false, require = 1)
    private void послеПоказа(BoryaEntity who, CallbackInfo ci) {
        try {
            Object п = поле("показ");
            if (п instanceof ПодЗемлёй.Показ показ && УчёбаКирки.ПРОСИТ.equals(показ.вид()) && !(Boolean) поле("кончил")) УчёбаКирки.УЧИТ.put(this, true);
            else УчёбаКирки.УЧИТ.remove(this);
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.warn("Боря: учёба кирке — показ не прочитать: {}", e.toString());
        }
    }

    /** Пока учит: ты «стоишь» (не отменяет показ, когда ты ходишь) и он идёт к руде сразу после фразы. */
    @Inject(method = "tick", at = @At("HEAD"), remap = false, require = 1)
    private void учит(BoryaEntity who, CallbackInfo ci) {
        if (!УчёбаКирки.УЧИТ.containsKey(this)) return;
        try {
            Object ты = поле("ты");
            if (ты instanceof Player игрок) {
                поставить("тыГде", игрок.position());
                поставить("тыСтоишьС", who.tickCount - 40);
            }
        } catch (ReflectiveOperationException e) {
            УчёбаКирки.УЧИТ.remove(this);
        }
    }

    @Inject(method = "done", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void ждётДольше(BoryaEntity who, CallbackInfoReturnable<Boolean> cir) {
        if (!УчёбаКирки.УЧИТ.containsKey(this)) return;
        try {
            if ((Boolean) поле("кончил")) return;
            Object ты = поле("ты");
            Object п = поле("показ");
            int с = (Integer) поле("с");
            if (!(ты instanceof Player игрок) || !игрок.isAlive() || игрок.distanceTo(who) > 16.0 || !(п instanceof ПодЗемлёй.Показ показ)) return;
            boolean рудаЕсть = ПодЗемлёй.руда(who.level().getBlockState(показ.где())) != null;
            if (рудаЕсть && who.tickCount - с < 600) cir.setReturnValue(false);
            else if (!рудаЕсть) cir.setReturnValue(true);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    @Inject(method = "end", at = @At("HEAD"), remap = false, require = 1)
    private void кончил(BoryaEntity who, CallbackInfo ci) {
        УчёбаКирки.УЧИТ.remove(this);
    }

    private Object поле(String имя) throws ReflectiveOperationException {
        var ф = ПоказываетРуду.class.getDeclaredField(имя);
        ф.setAccessible(true);
        return ф.get(this);
    }

    private void поставить(String имя, Object что) throws ReflectiveOperationException {
        var ф = ПоказываетРуду.class.getDeclaredField(имя);
        ф.setAccessible(true);
        ф.set(this, что);
    }
}
