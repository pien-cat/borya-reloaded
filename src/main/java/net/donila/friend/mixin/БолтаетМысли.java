package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.НастройкиБори;
import net.donila.friend.entity.Хозяева;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Мысли вслух без дела (NothingToDo): бета — после 3 мин тишины и не чаще раза в 3 мин.
 * «Болтает реже» — 6 мин, «чаще» — 1,5 мин (по настройке хозяина тикающего Бори).
 */
@Mixin(targets = "net.donila.friend.task.NothingToDo", remap = false)
public abstract class БолтаетМысли {
    private static long тишина(long бета) {
        BoryaEntity б = Хозяева.тикает();
        int как = НастройкиБори.у(б, НастройкиБори.БОЛТАЕТ);
        return как == НастройкиБори.БОЛТАЕТ_РЕЖЕ ? бета * 2 : как == НастройкиБори.БОЛТАЕТ_ЧАЩЕ ? бета / 2 : бета;
    }

    @ModifyConstant(method = "/^\\u043f\\u043e\\u0440\\u0430\\u0414\\u0443\\u043c\\u0430\\u0442\\u044c$/", constant = @Constant(longValue = 3600L), remap = false, require = 1)
    private long молчитДо(long бета) {
        return тишина(бета);
    }

    @ModifyConstant(method = "/^\\u0434\\u0443\\u043c\\u0430\\u0442\\u044c$/", constant = @Constant(intValue = 3600), remap = false, require = 1)
    private int следующаяМысль(int бета) {
        return (int)тишина(бета);
    }
}
