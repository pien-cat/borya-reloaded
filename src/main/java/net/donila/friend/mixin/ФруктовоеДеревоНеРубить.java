package net.donila.friend.mixin;

import net.donila.friend.task.ЕдаМодов;
import net.donila.friend.wood.Trees;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 10.12: фруктовое дерево мода (Croptopia: ствол + листья lemon_crop и т. п.) — не дерево на дрова.
 * Ни «Добудь дерева», ни роща его не рубят: Trees.разглядеть отвечает «нет» с причиной.
 */
@Mixin(value = Trees.class, remap = false)
public abstract class ФруктовоеДеревоНеРубить {
    // public static Trees.Дерево разглядеть(ServerLevel, BlockPos, StringBuilder, boolean)
    @Inject(method = "/^\\u0440\\u0430\\u0437\\u0433\\u043b\\u044f\\u0434\\u0435\\u0442\\u044c$/ desc=/Z\\)/",
        at = @At("RETURN"), cancellable = true, remap = false, require = 1)
    private static void фруктовое(ServerLevel мир, BlockPos бревно, StringBuilder почему, boolean начатое, CallbackInfoReturnable<Trees.Дерево> cir) {
        Trees.Дерево д = cir.getReturnValue();
        if (д == null || !ЕдаМодов.фруктовоеДерево(мир, д.брёвна())) return;
        if (почему != null) { почему.setLength(0); почему.append("фруктовое дерево — не рублю"); }
        cir.setReturnValue(null);
    }
}
