package net.donila.friend.nodes;

import net.minecraft.world.item.ToolMaterial;
import net.donila.friend.port.Вещь26;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

final class Rules {
   static final String ЛИШНЕЕ = "\u043b\u0438\u0448\u043d\u0435\u0435";
   static final String ЕДА = "\u0435\u0434\u0430";
   static final String СЪЕДОБНАЯ_ЕДА = "\u0441\u044a\u0435\u0434\u043e\u0431\u043d\u0430\u044f \u0435\u0434\u0430";
   static final String ОТРАВА = "\u043e\u0442\u0440\u0430\u0432\u0430";
   static final String ИНСТРУМЕНТ = "\u0438\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442";
   static final String ЧТО_НИБУДЬ = "\u0447\u0442\u043e-\u043d\u0438\u0431\u0443\u0434\u044c";

   private Rules() {
   }

   static Predicate<ItemStack> of(String name) {
      return switch (name) {
         case "\u043b\u0438\u0448\u043d\u0435\u0435" -> stack -> !mine(stack);
         case "\u0435\u0434\u0430" -> stack -> stack.has(DataComponents.FOOD);
         case "\u0441\u044a\u0435\u0434\u043e\u0431\u043d\u0430\u044f \u0435\u0434\u0430" -> stack -> stack.has(DataComponents.FOOD) && !poisons(stack);
         case "\u043e\u0442\u0440\u0430\u0432\u0430" -> Rules::poisons;
         case "\u0438\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442" -> Rules::tool;
         case "\u0447\u0442\u043e-\u043d\u0438\u0431\u0443\u0434\u044c" -> stack -> !stack.isEmpty();
         default -> throw new IllegalArgumentException(
            "\u043f\u0440\u0430\u0432\u0438\u043b\u0430 \u00ab" + name + "\u00bb \u043c\u043e\u0434 \u043d\u0435 \u0437\u043d\u0430\u0435\u0442"
         );
      };
   }

   private static boolean poisons(ItemStack stack) {
      FoodProperties food = stack.get(DataComponents.FOOD);
      if (food == null) {
         return false;
      } else {
         for (net.minecraft.world.effect.MobEffectInstance эффект : net.donila.friend.port.ЗадачиПорт26.эффектыЕды(stack)) {
            if (!эффект.getEffect().value().isBeneficial()) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean tool(ItemStack stack) {
      return Вещь26.копалка(stack) || Вещь26.меч(stack) || stack.is(net.minecraft.world.item.Items.SHEARS);
   }

   private static boolean mine(ItemStack stack) {
      return tool(stack) || stack.has(DataComponents.FOOD);
   }
}
