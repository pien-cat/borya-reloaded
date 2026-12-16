package net.donila.friend.port;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;

/**
 * Мостики 1.21.1 → 26.3 для задач Бори (task/): то, чего в 26.3 нет одним вызовом.
 *
 */
public final class ЗадачиПорт26 {
   private ЗадачиПорт26() {
   }

   /** Entity.hurt(источник, урон) → boolean: в 26.3 урон наносит только сервер (hurtServer) */
   public static boolean ударить(LivingEntity кого, DamageSource откуда, float сколько) {
      return кого.level() instanceof ServerLevel мир && кого.hurtServer(мир, откуда, сколько);
   }

   /** LivingEntity.knockback(сила, x, z): источник и урон в 26.3 только для событий, на толчок не влияют */
   public static void отбросить(LivingEntity кого, double сила, double x, double z) {
      кого.knockback(сила, x, z, кого.damageSources().generic(), 0.0F);
   }

   /** AbstractFurnaceBlockEntity.isFuel(s): топливо теперь — компонент предмета */
   public static boolean топливо(ItemStack s) {
      return s.has(DataComponents.COOKING_FUEL);
   }

   /** AbstractFurnaceBlockEntity.getFuel().get(предмет): время горения в этой печи (как считает сама печь) */
   public static int горение(ServerLevel мир, AbstractFurnaceBlockEntity печь, ItemStack s) {
      if (s.isEmpty() || !топливо(s)) {
         return 0;
      }
      LootParams п = new LootParams.Builder(мир)
         .withParameter(LootContextParams.BLOCK_STATE, печь.getBlockState())
         .withParameter(LootContextParams.BLOCK_ENTITY, печь)
         .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(печь.getBlockPos()))
         .withParameter(LootContextParams.CONTAINER, печь)
         .create(LootContextParamSets.CONTAINER_PROCESS);
      LootContext к = new LootContext.Builder(п).create(Optional.empty());
      return ResolvableInt.getFromItem(s, DataComponents.COOKING_FUEL, CookingFuel::burnTime, к, 0);
   }

   public static int горение(ServerLevel мир, AbstractFurnaceBlockEntity печь, Item что) {
      return горение(мир, печь, new ItemStack(что));
   }

   /** Level.getSunAngle(1): угол солнца в радианах по часам Верхнего мира — та же формула, что в 1.21.1 */
   public static double уголСолнца(Level мир) {
      long время = мир.getOverworldClockTime();
      double доля = ((время % 24000L) / 24000.0 - 0.25);
      доля = доля - Math.floor(доля);
      double сгладить = 0.5 - Math.cos(доля * Math.PI) / 2.0;
      return (доля * 2.0 + сгладить) / 3.0 * (Math.PI * 2.0);
   }

   /** Level.getMoonPhase(): 0 — полнолуние … 4 — новолуние, по часам Верхнего мира, как в 1.21.1 */
   public static int фазаЛуны(Level мир) {
      return (int)Math.floorMod(мир.getOverworldClockTime() / 24000L, 8L);
   }

   /** Biome.getPrecipitationAt(pos): в 26.3 нужен уровень моря */
   public static Biome.Precipitation осадки(Level мир, Biome б, BlockPos где) {
      return б.getPrecipitationAt(где, мир.getSeaLevel());
   }

   /** FoodProperties.effects(): эффекты еды теперь в компоненте Consumable */
   public static List<MobEffectInstance> эффектыЕды(ItemStack s) {
      List<MobEffectInstance> все = new ArrayList<>();
      Consumable к = s.get(DataComponents.CONSUMABLE);
      if (к != null) {
         for (ConsumeEffect э : к.onConsumeEffects()) {
            if (э instanceof ApplyStatusEffectsConsumeEffect п) {
               все.addAll(п.effects());
            }
         }
      }
      return все;
   }

   /** LivingEntity.eat(мир, еда, свойства): съесть одну штуку — эффекты, сытость (для игрока), звук */
   public static void съесть(LivingEntity кто, ServerLevel мир, ItemStack одна) {
      Consumable к = одна.get(DataComponents.CONSUMABLE);
      if (к != null) {
         к.onConsume(мир, кто, одна);
      }
   }

   /** Ingredient.getItems() */
   public static ItemStack[] вещи(Ingredient и) {
      return и.items().map(ItemStack::new).toArray(ItemStack[]::new);
   }

   /** Item.getCraftingRemainingItem(): что остаётся после крафта, или null */
   public static Item остаток(Item i) {
      ItemStackTemplate т = i.getCraftingRemainder();
      return т == null ? null : т.typeHolder().value();
   }

   /** Recipe.getIngredients() */
   public static List<Ingredient> ингредиенты(Recipe<?> р) {
      return р.placementInfo().isImpossibleToPlace() ? List.of() : р.placementInfo().ingredients();
   }

   /** Recipe.getResultItem(реестры): первый показанный результат рецепта */
   public static ItemStack результат(Level мир, Recipe<?> р) {
      for (RecipeDisplay д : р.display()) {
         ItemStack s = д.result().resolveForFirstStack(SlotDisplayContext.fromLevel(мир));
         if (!s.isEmpty()) {
            return s;
         }
      }
      return ItemStack.EMPTY;
   }

   /** OwnableEntity.getOwnerUUID(): UUID хозяина или null */
   public static java.util.UUID хозяин(net.minecraft.world.entity.OwnableEntity ж) {
      net.minecraft.world.entity.EntityReference<LivingEntity> р = ж.getOwnerReference();
      return р == null ? null : р.getUUID();
   }
}
