package net.donila.friend.port;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.Equippable;

/**
 * 26.3: TieredItem/Tiers, PickaxeItem, AxeItem, SwordItem, DiggerItem, ArmorItem больше не классы —
 * инструмент и броня собираются из компонентов. Материал узнаём по компоненту Repairable:
 * у ванильных инструментов и брони он ровно тег ремонта своего материала.
 * Тип — по тегам предметов (minecraft:pickaxes и т.д.), их же держат и моды.
 *
 */
public final class Вещь26 {
   private static final List<ToolMaterial> ИНСТРУМЕНТЫ = List.of(
      ToolMaterial.WOOD, ToolMaterial.STONE, ToolMaterial.COPPER, ToolMaterial.IRON, ToolMaterial.GOLD, ToolMaterial.DIAMOND, ToolMaterial.NETHERITE
   );
   private static final List<ArmorMaterial> БРОНЯ = List.of(
      ArmorMaterials.LEATHER, ArmorMaterials.COPPER, ArmorMaterials.CHAINMAIL, ArmorMaterials.IRON, ArmorMaterials.GOLD,
      ArmorMaterials.DIAMOND, ArmorMaterials.TURTLE_SCUTE, ArmorMaterials.NETHERITE, ArmorMaterials.ARMADILLO_SCUTE
   );

   private Вещь26() {
   }

   private static Optional<TagKey<Item>> тегРемонта(ItemStack s) {
      Repairable r = s.get(DataComponents.REPAIRABLE);
      return r == null ? Optional.empty() : r.items().unwrapKey();
   }

   /** бывший TieredItem.getTier(): материал инструмента или null (не инструмент / чужой материал мода) */
   public static ToolMaterial материал(ItemStack s) {
      if (s.isEmpty() || !инструментВообще(s)) {
         return null;
      }
      Optional<TagKey<Item>> тег = тегРемонта(s);
      if (тег.isEmpty()) {
         return null;
      }
      for (ToolMaterial м : ИНСТРУМЕНТЫ) {
         if (м.repairItems().equals(тег.get())) {
            return м;
         }
      }
      return null;
   }

   public static ToolMaterial материал(Item item) {
      return материал(item.getDefaultInstance());
   }

   /** бывший instanceof TieredItem: меч, кирка, топор, лопата, мотыга */
   public static boolean инструментВообще(ItemStack s) {
      return s.is(ItemTags.SWORDS) || копалка(s);
   }

   /** бывший instanceof TieredItem при известном ванильном материале */
   public static boolean инструмент(ItemStack s) {
      return материал(s) != null;
   }

   /** бывший instanceof DiggerItem */
   public static boolean копалка(ItemStack s) {
      return s.is(ItemTags.PICKAXES) || s.is(ItemTags.AXES) || s.is(ItemTags.SHOVELS) || s.is(ItemTags.HOES);
   }

   public static boolean кирка(ItemStack s) {
      return s.is(ItemTags.PICKAXES);
   }

   public static boolean кирка(Item i) {
      return кирка(i.getDefaultInstance());
   }

   public static boolean топор(ItemStack s) {
      return s.is(ItemTags.AXES);
   }

   public static boolean меч(ItemStack s) {
      return s.is(ItemTags.SWORDS);
   }

   /** бывший ArmorItem.getMaterial(): материал брони для человека или null (элитры, тыква, голова — не броня, как и раньше) */
   public static ArmorMaterial материалБрони(ItemStack s) {
      Equippable e = s.get(DataComponents.EQUIPPABLE);
      if (e == null || e.slot().getType() != EquipmentSlot.Type.HUMANOID_ARMOR) {
         return null;
      }
      Optional<TagKey<Item>> тег = тегРемонта(s);
      if (тег.isEmpty()) {
         return null;
      }
      for (ArmorMaterial м : БРОНЯ) {
         if (м.repairIngredient().equals(тег.get())) {
            return м;
         }
      }
      return null;
   }

   /** бывший instanceof ArmorItem (для человека): любая надеваемая вещь брони с материалом */
   public static boolean броня(ItemStack s) {
      Equippable e = s.get(DataComponents.EQUIPPABLE);
      return e != null && e.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR && s.has(DataComponents.REPAIRABLE);
   }

   /** бывший ArmorItem.getEquipmentSlot() / Equipable.getEquipmentSlot(): слот или null */
   public static EquipmentSlot слот(ItemStack s) {
      Equippable e = s.get(DataComponents.EQUIPPABLE);
      return e == null ? null : e.slot();
   }

   /** бывший ArmorItem.getDefense(): очки брони по материалу и слоту */
   public static int защита(ItemStack s) {
      ArmorMaterial м = материалБрони(s);
      EquipmentSlot слот = слот(s);
      if (м == null || слот == null) {
         return 0;
      }
      for (net.minecraft.world.item.equipment.ArmorType т : net.minecraft.world.item.equipment.ArmorType.values()) {
         if (т.getSlot() == слот && т != net.minecraft.world.item.equipment.ArmorType.BODY) {
            return м.defense().getOrDefault(т, 0);
         }
      }
      return 0;
   }

   /** бывший ArmorItem.getToughness() */
   public static float прочность(ItemStack s) {
      ArmorMaterial м = материалБрони(s);
      return м == null ? 0.0F : м.toughness();
   }

   static boolean тег(HolderSet<Item> set, TagKey<Item> t) {
      return set.unwrapKey().map(t::equals).orElse(false);
   }
}
