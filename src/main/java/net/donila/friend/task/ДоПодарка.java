package net.donila.friend.task;

import net.minecraft.world.item.ItemStack;

/** Что лежало в левой лапе до показа подарка; null — подарок сейчас не показывается. */
public interface ДоПодарка {
    ItemStack mcfriend$былоВЛевой();
}
