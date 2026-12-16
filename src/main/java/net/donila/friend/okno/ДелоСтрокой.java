package net.donila.friend.okno;

import java.util.Map;
import java.util.function.Function;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Task;
import net.donila.friend.task.Мастерит;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ДелоСтрокой {
   public static final int БЕЗ = 0;
   public static final int СЕРДЦЕ = 1;
   public static final int МОЛНИЯ = 2;
   private static final Map<String, ДелоСтрокой.Как> ДЕЛА = Map.ofEntries(
      Map.entry("nothing to do", вещь("\u041d\u0438\u0447\u0435\u0433\u043e \u043d\u0435 \u0434\u0435\u043b\u0430\u0435\u0442", Items.CLOCK)),
      Map.entry("\u0434\u043e\u043c\u0430", вещь("\u0414\u043e\u043c\u0430", Items.OAK_DOOR)),
      Map.entry(
         "\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439",
         вещь("\u0418\u0434\u0451\u0442 \u0437\u0430 \u0442\u043e\u0431\u043e\u0439", Items.COMPASS)
      ),
      Map.entry(
         "\u0434\u043e\u0431\u044b\u0442\u044c \u0434\u0435\u0440\u0435\u0432\u043e",
         вещь("\u0420\u0443\u0431\u0438\u0442 \u0434\u0435\u0440\u0435\u0432\u043e \u0434\u043b\u044f \u0442\u0435\u0431\u044f", Items.OAK_LOG)
      ),
      Map.entry(
         "\u041f\u043e\u0435\u0441\u0442\u044c", вещь("\u0418\u0449\u0435\u0442, \u0447\u0442\u043e \u043f\u043e\u0435\u0441\u0442\u044c", Items.COOKED_BEEF)
      ),
      Map.entry("\u0441\u043f\u0430\u0442\u044c", вещь("\u0421\u043f\u0438\u0442", Items.BED.red())),
      Map.entry(
         "\u043d\u0435\u0441\u0442\u0438 \u043a\u0440\u043e\u0432\u0430\u0442\u044c",
         вещь("\u041d\u0435\u0441\u0451\u0442 \u043a\u0440\u043e\u0432\u0430\u0442\u044c", Items.BED.red())
      ),
      Map.entry("\u0434\u0435\u0440\u0451\u0442\u0441\u044f", вещь("\u0414\u0435\u0440\u0451\u0442\u0441\u044f", Items.IRON_SWORD)),
      Map.entry(
         "\u0432\u0440\u0430\u0433 \u0430\u0442\u0430\u043a\u0443\u0435\u0442",
         вещь("\u041f\u0440\u044f\u0447\u0435\u0442\u0441\u044f \u043e\u0442 \u0432\u0440\u0430\u0433\u0430", Items.SHIELD)
      ),
      Map.entry("\u0441\u0442\u0440\u0430\u0445", вещь("\u0411\u043e\u0438\u0442\u0441\u044f", Items.RABBIT_FOOT)),
      Map.entry(
         "\u0433\u0440\u043e\u0445\u043e\u0442",
         вещь("\u0418\u0441\u043f\u0443\u0433\u0430\u043b\u0441\u044f \u0433\u0440\u043e\u0445\u043e\u0442\u0430", Items.GUNPOWDER)
      ),
      Map.entry(
         "\u0443\u043a\u0440\u044b\u0442\u044c\u0441\u044f",
         вещь("\u041f\u0440\u044f\u0447\u0435\u0442\u0441\u044f \u043e\u0442 \u0434\u043e\u0436\u0434\u044f", Items.WATER_BUCKET)
      ),
      Map.entry(
         "\u0432\u044b\u043b\u0435\u0437 \u0438\u0437 \u0432\u043e\u0434\u044b",
         вещь("\u0412\u044b\u043b\u0435\u0437 \u0438\u0437 \u0432\u043e\u0434\u044b", Items.LILY_PAD)
      ),
      Map.entry(
         "\u0446\u0432\u0435\u0442\u043e\u043a",
         вЛевой("\u0420\u0430\u0441\u0441\u043c\u0430\u0442\u0440\u0438\u0432\u0430\u0435\u0442 \u0446\u0432\u0435\u0442\u043e\u043a")
      ),
      Map.entry(
         "\u043f\u043e\u043b\u0443\u0447\u0438\u043b",
         вЛевой("\u0420\u0430\u0441\u0441\u043c\u0430\u0442\u0440\u0438\u0432\u0430\u0435\u0442 \u043f\u043e\u0434\u0430\u0440\u043e\u043a")
      ),
      Map.entry("\u0440\u044b\u0431\u0430", вЛевой("\u0420\u0430\u0441\u0441\u043c\u0430\u0442\u0440\u0438\u0432\u0430\u0435\u0442 \u0440\u044b\u0431\u0443")),
      Map.entry(
         "\u043e\u0442\u0434\u0430\u0451\u0442 \u043e\u0431\u0440\u0430\u0442\u043d\u043e",
         вЛевой("\u041e\u0442\u0434\u0430\u0451\u0442 \u0442\u0435\u0431\u0435 \u0432\u0435\u0449\u044c")
      ),
      Map.entry(
         "\u043f\u043e\u0434\u043d\u0438\u043c\u0430\u0435\u0442, \u0447\u0442\u043e \u0442\u044b \u0431\u0440\u043e\u0441\u0438\u043b",
         new ДелоСтрокой.Как(
            "\u041f\u043e\u0434\u0431\u0438\u0440\u0430\u0435\u0442, \u0447\u0442\u043e \u0442\u044b \u0431\u0440\u043e\u0441\u0438\u043b",
            ДелоСтрокой::брошено,
            0
         )
      ),
      Map.entry(
         "\u0437\u0430\u043c\u0443\u0440\u043e\u0432\u0430\u043d",
         вещь("\u0412\u044b\u0431\u0438\u0440\u0430\u0435\u0442\u0441\u044f \u0438\u0437 \u043b\u043e\u0432\u0443\u0448\u043a\u0438", Items.IRON_PICKAXE)
      ),
      Map.entry(
         "\u0443\u0441\u0442\u0443\u043f\u0430\u0435\u0442",
         вещь("\u0423\u0441\u0442\u0443\u043f\u0430\u0435\u0442 \u0442\u0435\u0431\u0435 \u043c\u0435\u0441\u0442\u043e", Items.OAK_PLANKS)
      ),
      Map.entry(
         "\u0432\u043e\u0440\u0447\u0438\u0442 \u043d\u0430 \u0442\u0435\u0431\u044f",
         вещь("\u0412\u043e\u0440\u0447\u0438\u0442 \u043d\u0430 \u0442\u0435\u0431\u044f", Items.GOAT_HORN)
      ),
      Map.entry(
         "\u0441\u043a\u0430\u0437\u0430\u0442\u044c \u0442\u0435\u0431\u0435",
         вещь(
            "\u0425\u043e\u0447\u0435\u0442 \u0442\u0435\u0431\u0435 \u0447\u0442\u043e-\u0442\u043e \u0441\u043a\u0430\u0437\u0430\u0442\u044c",
            Items.WRITABLE_BOOK
         )
      ),
      Map.entry("\u0438\u0437\u0434\u0430\u043b\u0438", вещь("\u0421\u043c\u043e\u0442\u0440\u0438\u0442 \u0438\u0437\u0434\u0430\u043b\u0438", Items.SPYGLASS)),
      Map.entry(
         "\u0440\u0430\u0437\u043e\u0431\u0440\u0430\u0442\u044c \u0441\u0442\u0440\u043e\u0439\u043a\u0443",
         вещь("\u0420\u0430\u0437\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0432\u043e\u044e \u0441\u0442\u0440\u043e\u0439\u043a\u0443", Items.COBBLESTONE)
      ),
      Map.entry(
         "\u043a\u043e\u043f\u0430\u0435\u0442 \u0441\u0435\u0431\u0435 \u0437\u0435\u043c\u043b\u044e",
         вещь("\u041a\u043e\u043f\u0430\u0435\u0442 \u0441\u0435\u0431\u0435 \u0437\u0435\u043c\u043b\u044e", Items.DIRT)
      ),
      Map.entry(
         "\u0440\u0443\u0431\u0438\u0442 \u0441\u0435\u0431\u0435 \u0434\u0435\u0440\u0435\u0432\u043e",
         вещь("\u0420\u0443\u0431\u0438\u0442 \u0441\u0435\u0431\u0435 \u0434\u0435\u0440\u0435\u0432\u043e", Items.OAK_LOG)
      ),
      Map.entry(
         "\u0434\u0435\u043b\u0430\u0435\u0442 \u0442\u043e\u043f\u043e\u0440",
         делает("\u0414\u0435\u043b\u0430\u0435\u0442 \u0442\u043e\u043f\u043e\u0440", Items.WOODEN_AXE)
      ),
      Map.entry(
         "\u0434\u0435\u043b\u0430\u0435\u0442 \u043a\u0438\u0440\u043a\u0443",
         делает("\u0414\u0435\u043b\u0430\u0435\u0442 \u043a\u0438\u0440\u043a\u0443", Items.WOODEN_PICKAXE)
      ),
      Map.entry(
         "\u0434\u0435\u043b\u0430\u0435\u0442 \u043b\u043e\u043f\u0430\u0442\u0443",
         делает("\u0414\u0435\u043b\u0430\u0435\u0442 \u043b\u043e\u043f\u0430\u0442\u0443", Items.WOODEN_SHOVEL)
      ),
      Map.entry(
         "\u0434\u0435\u043b\u0430\u0435\u0442 \u043c\u043e\u0442\u044b\u0433\u0443",
         делает("\u0414\u0435\u043b\u0430\u0435\u0442 \u043c\u043e\u0442\u044b\u0433\u0443", Items.WOODEN_HOE)
      ),
      Map.entry(
         "\u0434\u0435\u043b\u0430\u0435\u0442 \u043c\u0435\u0447", делает("\u0414\u0435\u043b\u0430\u0435\u0442 \u043c\u0435\u0447", Items.WOODEN_SWORD)
      ),
      Map.entry(
         "\u0438\u0434\u0451\u0442 \u0437\u0430 \u043a\u0430\u043c\u043d\u0435\u043c",
         вещь("\u0418\u0434\u0451\u0442 \u0437\u0430 \u043a\u0430\u043c\u043d\u0435\u043c", Items.COBBLESTONE)
      ),
      Map.entry(
         "\u043a\u043e\u043f\u0430\u0435\u0442 \u0441\u0435\u0431\u0435 \u043a\u0430\u043c\u0435\u043d\u044c",
         вещь("\u041a\u043e\u043f\u0430\u0435\u0442 \u0441\u0435\u0431\u0435 \u043a\u0430\u043c\u0435\u043d\u044c", Items.COBBLESTONE)
      ),
      Map.entry(
         "\u043f\u0440\u043e\u0441\u0438\u0442 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a",
         вещь("\u041f\u0440\u043e\u0441\u0438\u0442 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a", Items.COBBLESTONE)
      ),
      Map.entry(
         "\u0431\u0435\u0440\u0451\u0442 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430",
         вещь(
            "\u0411\u0435\u0440\u0451\u0442 \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430",
            Items.CHEST
         )
      ),
      Map.entry(
         "\u0431\u0435\u0440\u0451\u0442 \u0434\u0435\u0440\u0435\u0432\u043e \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430",
         вещь("\u0411\u0435\u0440\u0451\u0442 \u0434\u0435\u0440\u0435\u0432\u043e \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430", Items.CHEST)
      ),
      Map.entry(
         "\u043a\u043b\u0430\u0434\u0451\u0442 \u0434\u0435\u0440\u0435\u0432\u043e \u0432 \u0441\u0443\u043d\u0434\u0443\u043a",
         вещь("\u041a\u043b\u0430\u0434\u0451\u0442 \u0434\u0435\u0440\u0435\u0432\u043e \u0432 \u0441\u0443\u043d\u0434\u0443\u043a", Items.CHEST)
      ),
      Map.entry(
         "\u0431\u0435\u0440\u0451\u0442 \u0438\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442 \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430",
         вещь(
            "\u0411\u0435\u0440\u0451\u0442 \u0438\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442 \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430",
            Items.CHEST
         )
      ),
      Map.entry(
         "\u0441\u0442\u0430\u0432\u0438\u0442 \u0432\u0435\u0440\u0441\u0442\u0430\u043a",
         вещь("\u0421\u0442\u0430\u0432\u0438\u0442 \u0432\u0435\u0440\u0441\u0442\u0430\u043a", Items.CRAFTING_TABLE)
      ),
      Map.entry(
         "\u0437\u0430\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0432\u043e\u0439 \u0432\u0435\u0440\u0441\u0442\u0430\u043a",
         вещь("\u0417\u0430\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0432\u043e\u0439 \u0432\u0435\u0440\u0441\u0442\u0430\u043a", Items.CRAFTING_TABLE)
      ),
      Map.entry(
         "\u0434\u0435\u043b\u0430\u0435\u0442 \u0441\u0435\u0431\u0435 \u0432\u0435\u0449\u0438",
         вещь("\u0414\u0435\u043b\u0430\u0435\u0442 \u0441\u0435\u0431\u0435 \u0432\u0435\u0449\u0438", Items.CRAFTING_TABLE)
      ),
      Map.entry(
         "\u0438\u0434\u0451\u0442 \u0437\u0430 \u0434\u0435\u0440\u0435\u0432\u043e\u043c",
         вещь("\u0418\u0434\u0451\u0442 \u0437\u0430 \u0434\u0435\u0440\u0435\u0432\u043e\u043c", Items.OAK_LOG)
      ),
      Map.entry(
         "\u043f\u0440\u043e\u0441\u0438\u0442 \u0434\u0435\u0440\u0435\u0432\u043e",
         вещь("\u041f\u0440\u043e\u0441\u0438\u0442 \u0434\u0435\u0440\u0435\u0432\u043e", Items.OAK_LOG)
      ),
      Map.entry(
         "\u0431\u0435\u0440\u0451\u0442 \u0436\u0435\u043b\u0435\u0437\u043e \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430",
         вещь("\u0411\u0435\u0440\u0451\u0442 \u0436\u0435\u043b\u0435\u0437\u043e \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430", Items.CHEST)
      ),
      Map.entry(
         "\u0431\u0435\u0440\u0451\u0442 \u0442\u043e\u043f\u043b\u0438\u0432\u043e \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430",
         вещь("\u0411\u0435\u0440\u0451\u0442 \u0442\u043e\u043f\u043b\u0438\u0432\u043e \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430", Items.CHEST)
      ),
      Map.entry(
         "\u043f\u0440\u043e\u0441\u0438\u0442 \u0436\u0435\u043b\u0435\u0437\u043e",
         вещь("\u041f\u0440\u043e\u0441\u0438\u0442 \u0436\u0435\u043b\u0435\u0437\u043e", Items.IRON_INGOT)
      ),
      Map.entry(
         "\u0441\u0442\u0430\u0432\u0438\u0442 \u043f\u0435\u0447\u043a\u0443",
         вещь("\u0421\u0442\u0430\u0432\u0438\u0442 \u043f\u0435\u0447\u043a\u0443", Items.FURNACE)
      ),
      Map.entry(
         "\u043f\u043b\u0430\u0432\u0438\u0442 \u0436\u0435\u043b\u0435\u0437\u043e",
         вещь("\u041f\u043b\u0430\u0432\u0438\u0442 \u0436\u0435\u043b\u0435\u0437\u043e", Items.FURNACE)
      ),
      Map.entry(
         "\u043f\u0440\u043e\u0441\u0438\u0442 \u0432\u0435\u0440\u043d\u0443\u0442\u044c",
         вещь("\u041f\u0440\u043e\u0441\u0438\u0442 \u0432\u0435\u0440\u043d\u0443\u0442\u044c \u0441\u0432\u043e\u0451", Items.FURNACE)
      ),
      Map.entry(
         "\u043f\u043e\u0434\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0432\u043e\u0451 \u0443 \u043f\u0435\u0447\u043a\u0438",
         вещь("\u041f\u043e\u0434\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0432\u043e\u0451 \u0443 \u043f\u0435\u0447\u043a\u0438", Items.FURNACE)
      ),
      Map.entry(
         "\u0437\u0430\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0432\u043e\u044e \u043f\u0435\u0447\u043a\u0443",
         вещь("\u0417\u0430\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0432\u043e\u044e \u043f\u0435\u0447\u043a\u0443", Items.FURNACE)
      ),
      Map.entry(
         "\u0434\u0435\u043b\u0430\u0435\u0442 \u043d\u0430\u0433\u0440\u0443\u0434\u043d\u0438\u043a",
         делает("\u0414\u0435\u043b\u0430\u0435\u0442 \u043d\u0430\u0433\u0440\u0443\u0434\u043d\u0438\u043a", Items.IRON_CHESTPLATE)
      ),
      Map.entry(
         "\u0434\u0435\u043b\u0430\u0435\u0442 \u043f\u043e\u043d\u043e\u0436\u0438",
         делает("\u0414\u0435\u043b\u0430\u0435\u0442 \u043f\u043e\u043d\u043e\u0436\u0438", Items.IRON_LEGGINGS)
      ),
      Map.entry(
         "\u0434\u0435\u043b\u0430\u0435\u0442 \u0431\u043e\u0442\u0438\u043d\u043a\u0438",
         делает("\u0414\u0435\u043b\u0430\u0435\u0442 \u0431\u043e\u0442\u0438\u043d\u043a\u0438", Items.IRON_BOOTS)
      ),
      Map.entry(
         "\u0434\u0435\u043b\u0430\u0435\u0442 \u0448\u043b\u0435\u043c",
         делает("\u0414\u0435\u043b\u0430\u0435\u0442 \u0448\u043b\u0435\u043c", Items.IRON_HELMET)
      ),
      Map.entry("\u0434\u0435\u043b\u0430\u0435\u0442 \u0449\u0438\u0442", делает("\u0414\u0435\u043b\u0430\u0435\u0442 \u0449\u0438\u0442", Items.SHIELD)),
      Map.entry(
         "\u0431\u0435\u0440\u0451\u0442 \u0431\u043b\u043e\u043a\u0438 \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430",
         вещь("\u0411\u0435\u0440\u0451\u0442 \u0431\u043b\u043e\u043a\u0438 \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430", Items.CHEST)
      ),
      Map.entry(
         "\u043a\u043b\u0430\u0434\u0451\u0442 \u043b\u0438\u0448\u043d\u0438\u0435 \u0431\u043b\u043e\u043a\u0438 \u0432 \u0441\u0443\u043d\u0434\u0443\u043a",
         вещь(
            "\u041a\u043b\u0430\u0434\u0451\u0442 \u043b\u0438\u0448\u043d\u0438\u0435 \u0431\u043b\u043e\u043a\u0438 \u0432 \u0441\u0443\u043d\u0434\u0443\u043a",
            Items.CHEST
         )
      ),
      Map.entry(
         "\u0441\u043e\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b",
         вещь("\u0421\u043e\u0431\u0438\u0440\u0430\u0435\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b", Items.OAK_SAPLING)
      ),
      Map.entry(
         "\u043a\u043b\u0430\u0434\u0451\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b \u0432 \u0441\u0443\u043d\u0434\u0443\u043a",
         вещь("\u041a\u043b\u0430\u0434\u0451\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b \u0432 \u0441\u0443\u043d\u0434\u0443\u043a", Items.CHEST)
      ),
      Map.entry(
         "\u0431\u0435\u0440\u0451\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430",
         вещь("\u0411\u0435\u0440\u0451\u0442 \u0441\u0430\u0436\u0435\u043d\u0446\u044b \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430", Items.CHEST)
      ),
      Map.entry(
         "\u0441\u0430\u0436\u0430\u0435\u0442 \u0440\u043e\u0449\u0443",
         вещь("\u0421\u0430\u0436\u0430\u0435\u0442 \u0440\u043e\u0449\u0443", Items.OAK_SAPLING)
      ),
      Map.entry("\u0438\u0434\u0451\u0442 \u0434\u043e\u043c\u043e\u0439", вещь("\u0418\u0434\u0451\u0442 \u0434\u043e\u043c\u043e\u0439", Items.OAK_DOOR)),
      Map.entry(
         "\u0436\u0434\u0451\u0442 \u0443 \u0432\u0445\u043e\u0434\u0430",
         вещь("\u0416\u0434\u0451\u0442 \u0442\u0435\u0431\u044f \u0443 \u0432\u0445\u043e\u0434\u0430", Items.TORCH)
      ),
      Map.entry(
         "\u0432 \u0441\u0432\u043e\u0435\u0439 \u0448\u0430\u0445\u0442\u0435",
         вещь("\u0412 \u0441\u0432\u043e\u0435\u0439 \u0448\u0430\u0445\u0442\u0435", Items.IRON_PICKAXE)
      ),
      Map.entry(
         "\u043e\u0431\u043c\u043e\u0440\u043e\u043a", new ДелоСтрокой.Как("\u0412 \u043e\u0431\u043c\u043e\u0440\u043e\u043a\u0435", б -> ItemStack.EMPTY, 2)
      ),
      Map.entry(
         "\u0431\u0435\u0437 \u0441\u043e\u0437\u043d\u0430\u043d\u0438\u044f",
         new ДелоСтрокой.Как("\u0411\u0435\u0437 \u0441\u043e\u0437\u043d\u0430\u043d\u0438\u044f", б -> ItemStack.EMPTY, 1)
      )
   );
   private static final ДелоСтрокой.Как ПРИКАЗ = вещь("\u0412\u044b\u043f\u043e\u043b\u043d\u044f\u0435\u0442 \u043f\u0440\u0438\u043a\u0430\u0437", Items.MAP);
   private static final ДелоСтрокой.Как НИЧЕГО = ДЕЛА.get("nothing to do");

   private ДелоСтрокой() {
   }

   private static ДелоСтрокой.Как вещь(String строка, Item что) {
      return new ДелоСтрокой.Как(строка, б -> new ItemStack(что), 0);
   }

   private static ДелоСтрокой.Как вЛевой(String строка) {
      return new ДелоСтрокой.Как(строка, б -> б.getOffhandItem().copyWithCount(1), 0);
   }

   private static ДелоСтрокой.Как делает(String строка, Item обычно) {
      return new ДелоСтрокой.Как(строка, б -> {
         ItemStack что = б.tasks().current() instanceof Мастерит м ? м.мастерит() : ItemStack.EMPTY;
         return что.isEmpty() ? new ItemStack(обычно) : что.copyWithCount(1);
      }, 0);
   }

   private static ItemStack брошено(BoryaEntity б) {
      ItemEntity e = б.брошеноМне();
      return e != null && e.isAlive() ? e.getItem().copyWithCount(1) : б.getMainHandItem().copyWithCount(1);
   }

   public static ДелоСтрокой.Дело из(BoryaEntity б) {
      Task дело = б.tasks().current();
      ДелоСтрокой.Как как = б.ordered() ? ПРИКАЗ : (дело == null ? НИЧЕГО : ДЕЛА.get(дело.name()));
      if (как == null) {
         String имя = дело.name();
         return new ДелоСтрокой.Дело(имя.isEmpty() ? НИЧЕГО.строка() : Character.toUpperCase(имя.charAt(0)) + имя.substring(1), ItemStack.EMPTY, 0);
      } else {
         return new ДелоСтрокой.Дело(как.строка(), как.значок().apply(б), как.особый());
      }
   }

   public record Дело(String строка, ItemStack значок, int особый) {
   }

   private record Как(String строка, Function<BoryaEntity, ItemStack> значок, int особый) {
   }
}
