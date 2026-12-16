package net.donila.friend.entity;

import net.donila.friend.task.МедьРуда;
import net.donila.friend.task.Склад;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * «Медь — руда» и «Редстоун — руда» из «Настроек Бори»: проверки для миксинов РудаВНастройках, СкладРуда, МедьНеПоказывать.
 * Берётся хозяин Бори, который сейчас тикает (Хозяева.тикает); вне тика Бори — как было.
 * Медь, пока игрок её в настройках не трогал, — как ответил мир на вопрос Бори «медь носить как руду?» (МедьРуда).
 */
public final class РудаПоНастройкам {
    private РудаПоНастройкам() {}

    /** ПоказываетРуду ищет, что показать: медь не предлагаем (назвал бы «железом»). Сервер, один поток. */
    public static boolean показывает;

    public static boolean медь(BoryaEntity б) {
        int з = НастройкиБори.у(б, НастройкиБори.МЕДЬ);
        return з < 0 ? МедьРуда.руда(new ItemStack(Items.RAW_COPPER)) : з != 0;
    }

    public static boolean редстоун(BoryaEntity б) {
        return НастройкиБори.вкл(б, НастройкиБори.РЕДСТОУН);
    }

    private static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
    }

    public static boolean редстоунВещь(ItemStack s) {
        if (s == null || s.isEmpty()) return false;
        String id = id(s);
        return id.equals("redstone") || id.equals("redstone_block") || id.endsWith("redstone_ore");
    }

    public static boolean медьВещь(ItemStack s) {
        if (s == null || s.isEmpty()) return false;
        String id = id(s);
        return МедьРуда.медь(s) || id.equals("copper_ingot") || id.equals("raw_copper_block") || id.equals("copper_nugget");
    }

    /** Склад: при «выкл» медь и редстоун — «прочее», не «руда». */
    public static Склад.Кат кат(Склад.Кат было, ItemStack s) {
        if (было != Склад.Кат.РУДА) return было;
        BoryaEntity б = Хозяева.тикает();
        if (б == null) return было;
        if (редстоунВещь(s) && !редстоун(б)) return Склад.Кат.ПРОЧЕЕ;
        if (медьВещь(s) && !медь(б)) return Склад.Кат.ПРОЧЕЕ;
        return было;
    }
}
