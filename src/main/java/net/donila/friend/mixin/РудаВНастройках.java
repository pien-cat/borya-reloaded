package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.РудаПоНастройкам;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.task.МедьРуда;
import net.donila.friend.task.ПодЗемлёй;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Медь — руда» и «Редстоун — руда» (Настройки Бори, по хозяину тикающего Бори):
 * блок (ПодЗемлёй.руда) — красная руда при «выкл» не руда (не копает, не ведёт, нет опыта и находок); медная руда при «вкл» —
 * руда, копает как железную (та же кирка); вещь (ПодЗемлёй.рудное: не выкидывает, носит в сундук, «Отдай руду») — по настройке.
 */
// Селектор только по имени: в Mixin 0.8.7 при «/имя/ desc=/…/» имя не учитывается, решает один desc.
@Mixin(value = ПодЗемлёй.class, remap = false)
public abstract class РудаВНастройках {
    @Inject(method = "/^\\u0440\\u0443\\u0434\\u0430$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void блок(BlockState s, CallbackInfoReturnable<ПодЗемлёй.Руда> cir) {
        BoryaEntity б = Хозяева.тикает();
        if (б == null || s == null) return;
        if (s.is(net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags.REDSTONE_ORES)) {
            if (!РудаПоНастройкам.редстоун(б)) cir.setReturnValue(null);
        } else if (s.is(BlockTags.COPPER_ORES) && !РудаПоНастройкам.показывает && РудаПоНастройкам.медь(б)) {
            cir.setReturnValue(ПодЗемлёй.Руда.ЖЕЛЕЗО);
        }
    }

    @Inject(method = "/^\\u0440\\u0443\\u0434\\u043d\\u043e\\u0435$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void вещь(ItemStack s, CallbackInfoReturnable<Boolean> cir) {
        BoryaEntity б = Хозяева.тикает();
        if (б == null || s == null || s.isEmpty()) return;
        if (РудаПоНастройкам.редстоунВещь(s)) cir.setReturnValue(РудаПоНастройкам.редстоун(б));
        else if (МедьРуда.медь(s)) cir.setReturnValue(РудаПоНастройкам.медь(б));
    }
}
