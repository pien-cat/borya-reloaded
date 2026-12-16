package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Обращение;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Lines;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Обращение к игроку: перед тем как фраза встанет в очередь пузыря, {она|он|нейтрально} и {имя} заменяются
 * по выбору хозяина этого Бори (entity/Обращение). Точка — Bubble.сказать(Фраза, Object, boolean, String):
 * через неё идут и реплики из .md, и строки из кода. В начать() нельзя — там фразу сравнивают по ссылке.
 */
@Mixin(value = Bubble.class, remap = false, priority = 900)
public abstract class ОбращениеВРечи {
    @Shadow @Final private Mob who;

    @ModifyVariable(method = "/^\\u0441\\u043a\\u0430\\u0437\\u0430\\u0442\\u044c$/ desc=/^\\(.*ZLjava\\/lang\\/String;\\)V$/", at = @At("HEAD"), argsOnly = true, remap = false, require = 1)
    private Lines.Фраза формы(Lines.Фраза фраза) {
        return Обращение.подставить(фраза, this.who instanceof BoryaEntity б ? б : null);
    }
}
