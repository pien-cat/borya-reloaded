package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class Цветы {
   public static final int ОБЫЧНЫХ = 10;
   public static final int ОСОБЫХ = 3;
   public static final long ПАУЗА = 1200L;
   public static final int ВМЕСТЕ = 30;
   static final long ЖДЁТ = 300L;
   public static final float ЛИЦО_СЕКУНД = 1.5F;
   private static final double РЯДОМ = 10.0;
   static final long НА_ХОДУ_ЖДЁТ = 200L;
   private final List<Цветы.Подарок> ждут = new ArrayList<>();
   private int сказано;
   private final Map<Identifier, Integer> особые = new HashMap<>();
   private long фразаВ = -4611686018427387904L;

   public int сказано() {
      return this.сказано;
   }

   public void сказано(int сколько) {
      this.сказано = сколько;
   }

   public int особых(String имя) {
      return this.особые.getOrDefault(Lines.цветок(имя), 0);
   }

   public void особых(String имя, int сколько) {
      this.особые.put(Lines.цветок(имя), сколько);
   }

   public void безПаузы() {
      this.фразаВ = -4611686018427387904L;
   }

   public static Identifier вид(ItemStack что) {
      Identifier имя = BuiltInRegistries.ITEM.getKey(что.getItem());
      if (!"minecraft".equals(имя.getNamespace())) {
         return null;
      } else {
         String путь = имя.getPath();
         return !Lines.ЦВЕТЫ_ОБЫЧНЫЕ.contains(путь) && !Lines.ЦВЕТЫ_ОСОБЫЕ.contains(путь) ? null : Lines.цветок(путь);
      }
   }

   private static String имя(Identifier вид) {
      return вид.getPath().substring("flower_".length());
   }

   private static boolean особый(Identifier вид) {
      return Lines.ЦВЕТЫ_ОСОБЫЕ.contains(имя(вид));
   }

   private boolean кончились(Identifier вид) {
      return особый(вид) ? this.особые.getOrDefault(вид, 0) >= 3 : this.сказано >= 10;
   }

   public static int лицо(Identifier вид) {
      String var1 = имя(вид);

      return switch (var1) {
         case "wither_rose" -> 16;
         case "torchflower" -> 6;
         default -> 9;
      };
   }

   static boolean свободен(BoryaEntity who) {
      Task дело = who.tasks().current();
      return !who.isInWater()
         && (
            дело == null
               || дело instanceof NothingToDo
               || дело instanceof HomeIdle
               || дело instanceof УВхода
               || дело instanceof Pickup
               || дело instanceof Tell
               || дело instanceof Afar
               || дело instanceof Цветок
               || дело instanceof Блоки
               || Follow.стоитСТобой(who)
         );
   }

   static boolean беда(BoryaEntity who) {
      Task дело = who.tasks().current();
      return who.isSleeping()
         || who.злится()
         || дело instanceof Foe
         || дело instanceof Fight
         || дело instanceof Boom
         || дело instanceof Faint
         || дело instanceof Fallen
         || дело instanceof Fear
         || дело instanceof Замурован
         || дело instanceof Sleep;
   }

   public void подобрал(BoryaEntity who, Drops.Taken взято) {
      Identifier вид = вид(взято.what());
      if (вид != null && взято.from() != null) {
         Toss.take(who.bag(), взято.what(), взято.what().getCount());
         long сейчас = who.level().getGameTime();
         Task дело = who.tasks().current();
         if (беда(who)) {
            who.met().встретил(вид);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0446\u0432\u0435\u0442\u043e\u043a {} \u043c\u043e\u043b\u0447\u0430, \u0431\u0435\u0434\u0430: {}",
                  имя(вид),
                  дело == null ? "-" : дело.name()
               );
         } else if (дело instanceof Follow && !свободен(who) && сейчас - this.фразаВ >= 1200L && !this.кончились(вид)) {
            who.eyes().выходка(лицо(вид), 1.5F);
            this.ждут.add(new Цветы.Подарок(взято.what().copyWithCount(1), вид, сейчас - взято.возраст(), сейчас, взято.from(), сейчас + 200L));
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0446\u0432\u0435\u0442\u043e\u043a {} \u043d\u0430 \u0445\u043e\u0434\u0443: \u0443\u043b\u044b\u0431\u043a\u0430, \u0432\u0441\u0442\u0430\u043d\u0435\u0442\u0435 \u0437\u0430 10 \u0441 \u2014 \u0444\u0440\u0430\u0437\u0430",
                  имя(вид)
               );
         } else if (сейчас - this.фразаВ < 1200L || this.кончились(вид) || !свободен(who) && !(дело instanceof Grumble) && !(дело instanceof Уступает)) {
            who.met().встретил(вид);
            who.eyes().выходка(лицо(вид), 1.5F);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0446\u0432\u0435\u0442\u043e\u043a {} \u043c\u043e\u043b\u0447\u0430, \u043b\u0438\u0446\u043e\u043c: {}",
                  имя(вид),
                  дело == null ? "-" : дело.name()
               );
         } else {
            this.ждут.add(new Цветы.Подарок(взято.what().copyWithCount(1), вид, сейчас - взято.возраст(), сейчас, взято.from(), сейчас + 300L));
            McFriend.LOGGER
               .info("\u0411\u043e\u0440\u044f: \u0446\u0432\u0435\u0442\u043e\u043a {} \u0436\u0434\u0451\u0442 \u0444\u0440\u0430\u0437\u044b", имя(вид));
         }
      }
   }

   boolean ждёт(long сейчас) {
      this.ждут.removeIf(п -> сейчас > п.до());
      return !this.ждут.isEmpty();
   }

   Цветы.Подарок первый() {
      return this.ждут.get(0);
   }

   void забыть() {
      this.ждут.clear();
   }

   Цветы.Выбор выбрать(BoryaEntity who) {
      long сейчас = who.level().getGameTime();
      Цветы.Подарок первый = this.первый();
      Set<Identifier> виды = new LinkedHashSet<>();

      for (Цветы.Подарок п : this.ждут) {
         if (Math.abs(п.брошен() - первый.брошен()) <= 30L) {
            виды.add(п.вид());
         }
      }

      for (ItemEntity лежит : who.level()
         .getEntitiesOfClass(ItemEntity.class, who.getBoundingBox().inflate(10.0), e -> e.isAlive() && e.getOwner() instanceof Player)) {
         Identifier вид = вид(лежит.getItem());
         if (вид != null && Math.abs(сейчас - лежит.getAge() - первый.брошен()) <= 30L) {
            виды.add(вид);
         }
      }

      for (Identifier вид : виды) {
         if (особый(вид) && !this.кончились(вид)) {
            return new Цветы.Выбор(
               вид,
               Set.of("\u0440\u0430\u0437 " + (this.особые.getOrDefault(вид, 0) + 1)),
               new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(имя(вид))))
            );
         }
      }

      if (this.сказано >= 10) {
         return null;
      } else if (виды.size() > 1) {
         return new Цветы.Выбор(Lines.ЦВЕТЫ_РАЗНЫЕ, Set.of(), первый.что());
      } else {
         Identifier видx = первый.вид();
         return особый(видx)
            ? null
            : new Цветы.Выбор(
               видx, who.met().встреч(видx) == 0 ? Set.of("\u043f\u0435\u0440\u0432\u044b\u0439 \u0442\u0430\u043a\u043e\u0439") : Set.of(), первый.что()
            );
      }
   }

   void сказал(BoryaEntity who, Цветы.Выбор выбор) {
      this.фразаВ = who.level().getGameTime();
      if (особый(выбор.вид())) {
         this.особые.merge(выбор.вид(), 1, Integer::sum);
      } else {
         this.сказано++;
      }

      for (Цветы.Подарок п : this.ждут) {
         who.met().встретил(п.вид());
      }

      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0446\u0432\u0435\u0442\u043e\u043a, \u0444\u0440\u0430\u0437\u0430 \u0438\u0437 {}: \u043e\u0431\u044b\u0447\u043d\u044b\u0445 {} \u0438\u0437 {}, \u043e\u0441\u043e\u0431\u044b\u0435 {}",
            new Object[]{выбор.вид().getPath(), this.сказано, 10, this.особые}
         );
      this.ждут.clear();
   }

   public void save(CompoundTag tag) {
      CompoundTag ц = new CompoundTag();
      CompoundTag о = new CompoundTag();
      ц.putInt("\u0421\u043a\u0430\u0437\u0430\u043d\u043e", this.сказано);
      ц.putLong("\u0424\u0440\u0430\u0437\u0430\u0412", this.фразаВ);

      for (Entry<Identifier, Integer> одно : this.особые.entrySet()) {
         о.putInt(одно.getKey().toString(), одно.getValue());
      }

      ц.put("\u041e\u0441\u043e\u0431\u044b\u0435", о);
      tag.put("\u0426\u0432\u0435\u0442\u044b", ц);
   }

   public void load(CompoundTag tag) {
      CompoundTag ц = tag.getCompoundOrEmpty("\u0426\u0432\u0435\u0442\u044b");
      CompoundTag о = ц.getCompoundOrEmpty("\u041e\u0441\u043e\u0431\u044b\u0435");
      this.сказано = ц.getIntOr("\u0421\u043a\u0430\u0437\u0430\u043d\u043e", 0);
      this.фразаВ = ц.contains("\u0424\u0440\u0430\u0437\u0430\u0412") ? ц.getLongOr("\u0424\u0440\u0430\u0437\u0430\u0412", 0L) : -4611686018427387904L;
      this.особые.clear();

      for (String ключ : о.keySet()) {
         Identifier вид = Identifier.tryParse(ключ);
         if (вид != null) {
            this.особые.put(вид, о.getIntOr(ключ, 0));
         }
      }
   }

   record Выбор(Identifier вид, Set<String> есть, ItemStack вРуке) {
   }

   record Подарок(ItemStack что, Identifier вид, long брошен, long взял, Player от, long до) {
   }
}
