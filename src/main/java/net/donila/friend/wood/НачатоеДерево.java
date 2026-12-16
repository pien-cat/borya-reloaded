package net.donila.friend.wood;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * Отметка 6 (живая игра 10.12, «не полностью деревья рубит»): гигантский тёмный дуб — «дерево всё (32/32), осталось брёвен 11».
 * В Wood.рубить у гиганта стоял предел: «who.роща().гигант(дерево) && нарублено ≥ сколько» — бросить дерево; висящие брёвна оставались.
 * Теперь начатое дерево дорубается до конца; предел «сколько» решает только, браться ли за новое дерево.
 * Мешок полон (бревно не влезет в обычные ячейки) — как раньше: бросает дерево и несёт/отдаёт нарубленное.
 * Как: пока идёт Wood.рубить (mixin ГигантДорубить), Роща.гигант для этого Бори при нарублено ≥ сколько отвечает «нет»
 * (mixin ГигантДорубитьРоща). Имена с кириллицей нельзя указать в @At target — отсюда обход через «пока рубит».
 */
public final class НачатоеДерево {
    private static final ThreadLocal<Object[]> РУБИТ = new ThreadLocal<>();

    private НачатоеДерево() {}

    public static void рубит(BoryaEntity who, Request р) { РУБИТ.set(new Object[]{who, р}); }

    public static void кончил() { РУБИТ.remove(); }

    /** true — гиганта не бросать: дорубать. */
    public static boolean дорубать(Trees.Дерево д) {
        Object[] к = РУБИТ.get();
        if (к == null || д == null || !д.гигант() || !(к[0] instanceof BoryaEntity who) || !(к[1] instanceof Request р) || р.нарублено < р.сколько) return false;
        if (влезет(who, new ItemStack(д.порода().asItem()))) {
            if (who.tickCount % 100 == 0)
                McFriend.LOGGER.info("Боря: дрова — {}/{}, но гигант у {} не дорублен — дорубаю до конца", р.нарублено, р.сколько, д.низ().toShortString());
            return true;
        }
        if (who.tickCount % 100 == 0)
            McFriend.LOGGER.info("Боря: дрова — мешок полон, гигант у {} не дорублен ({}/{}) — несу, что есть", д.низ().toShortString(), р.нарублено, р.сколько);
        return false;
    }

    static boolean влезет(BoryaEntity who, ItemStack бревно) {
        Container мешок = who.bag();
        for (int i = 0; i < Math.min(МешокБори.ОБЫЧНЫХ, мешок.getContainerSize()); i++) {
            ItemStack там = мешок.getItem(i);
            if (там.isEmpty()) return true;
            if (ItemStack.isSameItemSameComponents(там, бревно) && там.getCount() < там.getMaxStackSize()) return true;
        }
        return false;
    }
}
