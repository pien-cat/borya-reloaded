package net.donila.friend.item;

import java.util.List;
import net.donila.friend.skills.MineProgress;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

public final class КиркаХозяйки {
   private static final String МЕТКА = "mcfriend_kirka_hozyaiki";
   public static final int БЛОКОВ = 40;
   public static final int ТРЕЩИТ = 5;

   private КиркаХозяйки() {
   }

   public static ItemStack новая() {
      ItemStack s = new ItemStack(Items.WOODEN_PICKAXE);
      s.set(
         DataComponents.ITEM_NAME,
         Component.literal("\u041a\u0438\u0440\u043a\u0430 \u043f\u0440\u0435\u0436\u043d\u0435\u0439 \u0445\u043e\u0437\u044f\u0439\u043a\u0438")
      );
      s.set(
         DataComponents.LORE,
         new ItemLore(
            List.of(
               Component.literal(
                     "\u0414\u043e\u0441\u0442\u0430\u043b\u0430\u0441\u044c \u0411\u043e\u0440\u0435 \u043e\u0442 \u043f\u0440\u0435\u0436\u043d\u0435\u0439 \u0445\u043e\u0437\u044f\u0439\u043a\u0438. \u0421\u043e\u0432\u0441\u0435\u043c \u0441\u0442\u0430\u0440\u0430\u044f."
                  )
                  .withStyle(стиль -> стиль.withColor(ChatFormatting.GRAY).withItalic(false))
            )
         )
      );
      CompoundTag метка = new CompoundTag();
      метка.putBoolean("mcfriend_kirka_hozyaiki", true);
      s.set(DataComponents.CUSTOM_DATA, CustomData.of(метка));
      s.setDamageValue(Math.max(0, s.getMaxDamage() - 40));
      return s;
   }

   public static boolean она(ItemStack s) {
      if (!s.isEmpty() && s.is(Items.WOODEN_PICKAXE)) {
         CustomData д = s.get(DataComponents.CUSTOM_DATA);
         return д != null && д.copyTag().getBooleanOr("mcfriend_kirka_hozyaiki", false);
      } else {
         return false;
      }
   }

   public static boolean спрятана(ItemStack s) {
      return она(s) && !MineProgress.взят("\u043a1");
   }

   public static int осталось(ItemStack s) {
      return s.getMaxDamage() - s.getDamageValue();
   }
}
