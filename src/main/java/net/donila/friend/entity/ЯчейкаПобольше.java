package net.donila.friend.entity;

import net.donila.friend.skills.OpenSkills;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Ячейка окна мешка для 9 новых мест «Мешка побольше» (borya.мешок2, мешок Бори 44–52).
 * Видна, когда узел взят или в ней что-то лежит (чтобы вещь никогда не пряталась).
 * В окне стоит справа, сеткой 3×3 (mixin МешокПобольшеОкно / МешокПобольшеЭкран).
 */
public final class ЯчейкаПобольше extends Slot {
    public static final int X = 184;
    public static final int Y = 18;

    public ЯчейкаПобольше(Container мешок, int место, int x, int y) {
        super(мешок, место, x, y);
    }

    public static boolean видно() {
        return OpenSkills.открыт("borya", "мешок2");
    }

    @Override
    public boolean isActive() {
        return видно() || !this.getItem().isEmpty();
    }

    @Override
    public boolean mayPlace(ItemStack s) {
        return this.container.canPlaceItem(this.getContainerSlot(), s);
    }

    /** Номер ячейки мешка Бори, если это новая ячейка «Мешка побольше»; иначе -1. */
    public static int вМешке(Slot место) {
        return место instanceof ЯчейкаПобольше я ? я.getContainerSlot() : -1;
    }
}
