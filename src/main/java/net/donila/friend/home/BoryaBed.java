package net.donila.friend.home;

import net.donila.friend.port.Порт26;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy;
import net.minecraft.world.item.BlockItem;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BoryaBed {
   public static final String МОЯ = "\u043c\u043e\u044f \u043a\u0440\u043e\u0432\u0430\u0442\u044c";
   public static final String ЗАНЯЛ = "\u0442\u044b \u043b\u0451\u0433 \u0432 \u043c\u043e\u044e \u043a\u0440\u043e\u0432\u0430\u0442\u044c";
   public static final String СЛОМАЛИ = "\u0441\u043b\u043e\u043c\u0430\u043b\u0438 \u043c\u043e\u044e \u043a\u0440\u043e\u0432\u0430\u0442\u044c";
   private static final Object ГДЕ_БЫЛА = new Object();
   private static final Object НОВАЯ = new Object();
   public static final String ПЕРЕНЁС = "\u043f\u0435\u0440\u0435\u043d\u0451\u0441 \u043a\u0440\u043e\u0432\u0430\u0442\u044c";
   public static final String МОКНУ = "\u0441\u043f\u043b\u044e \u043f\u043e\u0434 \u0434\u043e\u0436\u0434\u0451\u043c";
   public static final int ПЕРЕНОСОВ = 2;
   private static final int РЯДОМ = 4;
   private static final int ИСКАТЬ = 48;
   private BlockPos где;
   private boolean назначена;
   private BlockPos недоступна;
   private long ночьНедоступна = -1L;
   private Block несу;
   private BlockPos взялОтсюда;
   private BlockPos несуВ;
   private Direction несуСмотрит;
   private double мимоСнял = -1.0;
   private double мимоПоставил = -1.0;
   private BlockPos уступил;
   private long уступилДо = -1L;
   private double мимоВорча = -1.0;
   private int трещины = -1;
   private int переносов;
   private long ночьПереносов = -1L;
   static final double ВИДИТ_МЕСТО = 16.0;
   private long целаВидел = -1L;
   static final int НА_ГЛАЗАХ = 40;
   static final double ВПЛОТНУЮ = 2.5;
   private boolean новуюСказать;
   private long новуюС;
   private static final long НОВУЮ_ПОМНИТ = 6000L;
   private static final double НОВУЮ_БЛИЖЕ = 6.0;
   private static final double НОВУЮ_ТЫ_БЛИЖЕ = 16.0;
   private BlockPos замена;
   private long ночьЗамены = -1L;
   private long ночьВорчал = -1L;

   public BlockPos где() {
      return this.где;
   }

   public void уступил(BlockPos где, long до) {
      this.уступил = где == null ? null : где.immutable();
      this.уступилДо = до;
   }

   public boolean уступлена(BlockPos где, long сейчас) {
      return this.уступил != null && this.уступил.equals(где) && сейчас < this.уступилДо;
   }

   public double мимоСнял() {
      return this.мимоСнял;
   }

   public double мимоПоставил() {
      return this.мимоПоставил;
   }

   public void мимоСнял(double градусов) {
      this.мимоСнял = градусов;
   }

   public void мимоПоставил(double градусов) {
      this.мимоПоставил = градусов;
   }

   public double мимоВорча() {
      return this.мимоВорча;
   }

   public void мимоВорча(double градусов) {
      this.мимоВорча = градусов;
   }

   public int трещины() {
      return this.трещины;
   }

   public void трещины(int стадия) {
      this.трещины = стадия;
   }

   public void недоступна(BlockPos кровать, ServerLevel мир) {
      this.недоступна = кровать.immutable();
      this.ночьНедоступна = мир.getOverworldClockTime() / 24000L;
   }

   public boolean доступна(BlockPos кровать, ServerLevel мир) {
      return !кровать.equals(this.недоступна) || мир.getOverworldClockTime() / 24000L != this.ночьНедоступна;
   }

   public boolean назначена() {
      return this.назначена;
   }

   public void назначить(BoryaEntity who, BlockPos изголовье) {
      this.где = изголовье.immutable();
      this.назначена = true;
      this.новуюСказать = false;
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u043c\u043e\u044f \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u2014 {} (\u043d\u0430\u0437\u043d\u0430\u0447\u0438\u043b\u0438)",
            this.где.toShortString()
         );
      записать(who, "\u043c\u043e\u044f \u043a\u0440\u043e\u0432\u0430\u0442\u044c", "\u043d\u0430\u0437\u043d\u0430\u0447\u0438\u043b\u0438");
   }

   public void проверить(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир && this.несу == null) {
         Set<BlockPos> игроков = кроватиИгроков(мир);
         HomeMemory.Дом дом = who.дом().дом();
         if (this.где != null) {
            if (!изголовье(мир, this.где)) {
               if (заметилПропажу(who, this.где, this.целаВидел)) {
                  this.потерял(
                     who,
                     "\u0441\u043b\u043e\u043c\u0430\u043b\u0438 \u043c\u043e\u044e \u043a\u0440\u043e\u0432\u0430\u0442\u044c",
                     "\u0441\u043b\u043e\u043c\u0430\u043b\u0438"
                  );
               }
            } else if (this.назначена || дом != null && вДоме(дом, this.где)) {
               if (!this.назначена && кроватейВДоме(мир, дом) < 2) {
                  this.потерял(
                     who,
                     null,
                     "\u043a\u0440\u043e\u0432\u0430\u0442\u044c \u0432 \u0434\u043e\u043c\u0435 \u043e\u0434\u043d\u0430 \u2014 \u0442\u0432\u043e\u044f"
                  );
               }
            } else {
               this.потерял(who, null, "\u043e\u043d\u0430 \u043d\u0435 \u0432 \u0433\u043b\u0430\u0432\u043d\u043e\u043c \u0434\u043e\u043c\u0435");
            }
         }

         if (this.где == null && дом != null) {
            BlockPos новая = выбрать(мир, дом, игроков);
            if (новая != null) {
               this.где = новая;
               this.назначена = false;
               this.новуюСказать = true;
               this.новуюС = мир.getGameTime();
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u043c\u043e\u044f \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u2014 {} (\u0442\u0432\u043e\u044f \u0432\u0442\u043e\u0440\u0430\u044f \u0432 \u0434\u043e\u043c\u0435)",
                     новая.toShortString()
                  );
               записать(
                  who, "\u043c\u043e\u044f \u043a\u0440\u043e\u0432\u0430\u0442\u044c", "\u0432\u0442\u043e\u0440\u0430\u044f \u0432 \u0434\u043e\u043c\u0435"
               );
            }
         }
      }
   }

   public static boolean заметилПропажу(BoryaEntity who, BlockPos где, long целаВидел) {
      double даль = who.getEyePosition().distanceTo(Vec3.atCenterOf(где));
      return даль <= 2.5 ? true : целаВидел >= 0L && who.level().getGameTime() - целаВидел <= 40L && видитМесто(who, где);
   }

   public void глядеть(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир && this.где != null && this.несу == null) {
         if (изголовье(мир, this.где)) {
            if (видитМесто(who, this.где)) {
               this.целаВидел = мир.getGameTime();
            }
         } else {
            if (заметилПропажу(who, this.где, this.целаВидел)) {
               this.потерял(
                  who,
                  "\u0441\u043b\u043e\u043c\u0430\u043b\u0438 \u043c\u043e\u044e \u043a\u0440\u043e\u0432\u0430\u0442\u044c",
                  "\u0441\u043b\u043e\u043c\u0430\u043b\u0438"
               );
            }
         }
      }
   }

   public static boolean видитМесто(BoryaEntity who, BlockPos где) {
      Vec3 середина = Vec3.atCenterOf(где);
      double даль = who.getEyePosition().distanceTo(середина);
      return даль <= 2.5 ? true : даль <= 16.0 && Sights.передГлазами(who, середина) && Sights.видноВКлетке(who, где);
   }

   public void нетНаМесте(BoryaEntity who) {
      if (this.где != null && who.level() instanceof ServerLevel мир && !изголовье(мир, this.где)) {
         this.потерял(
            who,
            "\u0441\u043b\u043e\u043c\u0430\u043b\u0438 \u043c\u043e\u044e \u043a\u0440\u043e\u0432\u0430\u0442\u044c",
            "\u0441\u043b\u043e\u043c\u0430\u043b\u0438 \u2014 \u043f\u0440\u0438\u0448\u0451\u043b, \u0430 \u0435\u0451 \u043d\u0435\u0442"
         );
      }
   }

   private void потерял(BoryaEntity who, String событие, String почему) {
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u043a\u0440\u043e\u0432\u0430\u0442\u044c {} \u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0435 \u043c\u043e\u044f \u2014 {}",
            this.где.toShortString(),
            почему
         );
      if (событие != null) {
         записать(who, событие, почему);
      }

      if ("\u0441\u043b\u043e\u043c\u0430\u043b\u0438 \u043c\u043e\u044e \u043a\u0440\u043e\u0432\u0430\u0442\u044c".equals(событие)
         && !who.isSleeping()
         && Remark.сказать(who, Lines.КРОВАТЬ_СЛОМАЛИ, ГДЕ_БЫЛА)) {
         who.смотретьПокаГоворит(new Vec3(this.где.getX() + 0.5, this.где.getY() + 0.3, this.где.getZ() + 0.5), ГДЕ_БЫЛА);
      }

      this.где = null;
      this.назначена = false;
      this.новуюСказать = false;
   }

   public void сказатьПроНовую(BoryaEntity who) {
      if (this.новуюСказать && this.где != null) {
         if (this.где.equals(who.getSleepingPos().orElse(null)) || who.level().getGameTime() - this.новуюС > 6000L) {
            this.новуюСказать = false;
         } else if (!who.isSleeping() && !who.вОбмороке() && !who.bubble().говорит()) {
            Task дело = who.tasks().current();
            if (!who.злится()
               && !who.fleeing()
               && (
                  дело == null
                     || дело instanceof NothingToDo
                     || дело instanceof Sleep
                     || "\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439".equals(дело.name())
               )) {
               if (!(this.где.distToCenterSqr(who.position()) > 36.0) && who.level().getNearestPlayer(who, 16.0) != null) {
                  if (Remark.сказать(who, Lines.НОВАЯ_КРОВАТЬ, НОВАЯ, Set.of("\u0441\u0430\u043c"))) {
                     this.новуюСказать = false;
                     who.смотретьПокаГоворит(new Vec3(this.где.getX() + 0.5, this.где.getY() + 0.3, this.где.getZ() + 0.5), НОВАЯ);
                  }
               }
            }
         }
      }
   }

   private static void записать(BoryaEntity who, String событие, String как) {
      who.diary().write(who.level().getGameTime(), событие, как, "\u043a\u0440\u043e\u0432\u0430\u0442\u044c", 1, "\u043a\u0440\u043e\u0432\u0430\u0442\u044c");
   }

   static int кроватейВДоме(ServerLevel мир, HomeMemory.Дом дом) {
      Placed поставил = Placed.of(мир);
      return (int)мир.getPoiManager()
         .findAllClosestFirstWithType(
            тип -> тип.is(PoiTypes.HOME),
            где -> поставил.есть(где) && изголовье(мир, где) && вДоме(дом, где),
            BlockPos.containing(дом.x(), дом.низ(), дом.z()),
            48,
            Occupancy.ANY
         )
         .count();
   }

   public static Set<BlockPos> кроватиТвои(ServerLevel мир, BoryaEntity who) {
      Set<BlockPos> твои = new HashSet<>(кроватиИгроков(мир));
      HomeMemory.Дом дом = who.дом().дом();
      if (дом == null) {
         return твои;
      } else {
         BlockPos своя = who.кровать().где();
         Placed поставил = Placed.of(мир);
         мир.getPoiManager()
            .findAllClosestFirstWithType(
               тип -> тип.is(PoiTypes.HOME),
               где -> поставил.есть(где) && изголовье(мир, где) && вДоме(дом, где) && !где.equals(своя),
               BlockPos.containing(дом.x(), дом.низ(), дом.z()),
               48,
               Occupancy.ANY
            )
            .forEach(пара -> твои.add((BlockPos)пара.getSecond()));
         return твои;
      }
   }

   static BlockPos выбрать(ServerLevel мир, HomeMemory.Дом дом, Set<BlockPos> игроков) {
      if (кроватейВДоме(мир, дом) < 2) {
         return null;
      } else {
         BlockPos от = null;

         for (BlockPos к : игроков) {
            if (вДоме(дом, к)) {
               от = к;
               break;
            }
         }

         if (от == null) {
            от = BlockPos.containing(дом.x(), дом.низ(), дом.z());
         }

         Placed поставил = Placed.of(мир);
         return мир.getPoiManager()
            .findAllClosestFirstWithType(
               тип -> тип.is(PoiTypes.HOME),
               где -> !игроков.contains(где) && поставил.есть(где) && изголовье(мир, где) && вДоме(дом, где),
               от,
               48,
               Occupancy.ANY
            )
            .map(пара -> (BlockPos)пара.getSecond())
            .findFirst()
            .orElse(null);
      }
   }

   public BlockPos замена(ServerLevel мир) {
      return мир.getOverworldClockTime() / 24000L == this.ночьЗамены ? this.замена : null;
   }

   public void замена(ServerLevel мир, BlockPos где) {
      this.замена = где.immutable();
      this.ночьЗамены = мир.getOverworldClockTime() / 24000L;
   }

   public void ворчит(BoryaEntity who, ServerLevel мир, String кто) {
      long ночь = мир.getOverworldClockTime() / 24000L;
      if (ночь != this.ночьВорчал) {
         this.ночьВорчал = ночь;
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0432 \u043c\u043e\u0435\u0439 \u043a\u0440\u043e\u0432\u0430\u0442\u0438 {} \u2014 \u0432\u043e\u0440\u0447\u0443, \u043b\u044f\u0433\u0443 \u0432 \u0434\u0440\u0443\u0433\u0443\u044e",
               кто
            );
         записать(who, "\u0442\u044b \u043b\u0451\u0433 \u0432 \u043c\u043e\u044e \u043a\u0440\u043e\u0432\u0430\u0442\u044c", кто);
      }
   }

   public static String ктоВней(ServerLevel мир, BlockPos где) {
      for (ServerPlayer игрок : мир.players()) {
         if (игрок.isSleeping() && где.equals(игрок.getSleepingPos().orElse(null))) {
            return "\u0442\u044b";
         }
      }

      return мир.getEntitiesOfClass(LivingEntity.class, new AABB(где).inflate(1.0), е -> е.isSleeping() && где.equals(е.getSleepingPos().orElse(null)))
         .stream()
         .map(е -> е.getName().getString())
         .findFirst()
         .orElse(null);
   }

   public static Set<BlockPos> кроватиИгроков(ServerLevel мир) {
      Set<BlockPos> все = new HashSet<>();

      for (ServerPlayer игрок : мир.getServer().getPlayerList().getPlayers()) {
         if (Порт26.respawnPos(игрок) != null && Порт26.respawnDim(игрок) == мир.dimension()) {
            все.add(Порт26.respawnPos(игрок));
         }
      }

      return все;
   }

   public static boolean изголовье(ServerLevel мир, BlockPos где) {
      BlockState s = мир.getBlockState(где);
      return s.getBlock() instanceof BedBlock && s.getValue(BedBlock.PART) == BedPart.HEAD;
   }

   public static boolean вДоме(HomeMemory.Дом дом, BlockPos p) {
      if (p.getY() >= дом.низ() - 1 && p.getY() <= дом.верх()) {
         float[] x = дом.углыX();
         float[] z = дом.углыZ();
         int n = x.length;
         double px = p.getX() + 0.5;
         double pz = p.getZ() + 0.5;
         if (n < 3) {
            return false;
         } else {
            for (int i = 0; i < n; i++) {
               int j = (i + 1) % n;
               if ((x[j] - x[i]) * (pz - z[i]) - (z[j] - z[i]) * (px - x[i]) < -1.0E-9) {
                  return false;
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean подДождём(ServerLevel мир, BlockPos голова) {
      BlockState s = мир.getBlockState(голова);
      if (!(s.getBlock() instanceof BedBlock)) {
         return false;
      } else {
         BlockPos ноги = голова.relative(s.getValue(BedBlock.FACING).getOpposite());
         return Weather.падает(мир, голова.above()) == Precipitation.RAIN || Weather.падает(мир, ноги.above()) == Precipitation.RAIN;
      }
   }

   public boolean несёт() {
      return this.несу != null;
   }

   public Block несу() {
      return this.несу;
   }

   public BlockPos взялОтсюда() {
      return this.взялОтсюда;
   }

   public BlockPos несуВ() {
      return this.несуВ;
   }

   public Direction несуСмотрит() {
      return this.несуСмотрит;
   }

   public void несуВ(BlockPos голова, Direction смотрит) {
      this.несуВ = голова.immutable();
      this.несуСмотрит = смотрит;
   }

   public boolean можноПеренести(ServerLevel мир) {
      return мир.getOverworldClockTime() / 24000L != this.ночьПереносов || this.переносов < 2;
   }

   public void взял(BoryaEntity who, ServerLevel мир, BlockPos куда, Direction смотрит) {
      if (this.где != null && изголовье(мир, this.где)) {
         BlockPos голова = this.где;
         BlockState s = мир.getBlockState(голова);
         BlockPos ноги = голова.relative(s.getValue(BedBlock.FACING).getOpposite());
         BlockState н = мир.getBlockState(ноги);
         long ночь = мир.getOverworldClockTime() / 24000L;
         if (ночь != this.ночьПереносов) {
            this.ночьПереносов = ночь;
            this.переносов = 0;
         }

         this.переносов++;
         this.несу = s.getBlock();
         this.взялОтсюда = голова.immutable();
         this.несуВ(куда, смотрит);
         this.где = null;
         this.назначена = false;
         who.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(this.несу));
         who.setDropChance(EquipmentSlot.OFFHAND, 2.0F);
         Порт26.swing(who, InteractionHand.MAIN_HAND);
         мир.destroyBlock(голова, false, who);
         if (н.getBlock() instanceof BedBlock) {
            мир.levelEvent(2001, ноги, Block.getId(н));
            if (мир.getBlockState(ноги).getBlock() instanceof BedBlock) {
               мир.removeBlock(ноги, false);
            }
         }

         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0441\u043d\u044f\u043b \u043a\u0440\u043e\u0432\u0430\u0442\u044c {} \u2014 \u043d\u0435\u0441\u0443 \u043f\u043e\u0434 \u043d\u0430\u0432\u0435\u0441 \u0432 {}",
               голова.toShortString(),
               куда.toShortString()
            );
      }
   }

   public void поставил(BoryaEntity who, BlockPos голова, String как) {
      this.где = голова.immutable();
      this.назначена = true;
      this.несу = null;
      this.взялОтсюда = null;
      this.несуВ = null;
      this.несуСмотрит = null;
      изРук(who);
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u043b \u043a\u0440\u043e\u0432\u0430\u0442\u044c {} \u2014 {}",
            голова.toShortString(),
            как
         );
      записать(who, "\u043f\u0435\u0440\u0435\u043d\u0451\u0441 \u043a\u0440\u043e\u0432\u0430\u0442\u044c", как);
   }

   public void мокну(BoryaEntity who, String почему) {
      McFriend.LOGGER.info("\u0411\u043e\u0440\u044f: \u0441\u043f\u043b\u044e \u043f\u043e\u0434 \u0434\u043e\u0436\u0434\u0451\u043c \u2014 {}", почему);
      записать(who, "\u0441\u043f\u043b\u044e \u043f\u043e\u0434 \u0434\u043e\u0436\u0434\u0451\u043c", почему);
   }

   public static void поставить(ServerLevel мир, BoryaEntity who, Block кровать, BlockPos голова, Direction смотрит) {
      BlockState s = кровать.defaultBlockState().setValue(BedBlock.FACING, смотрит);
      BlockPos ноги = голова.relative(смотрит.getOpposite());
      мир.setBlock(ноги, s.setValue(BedBlock.PART, BedPart.FOOT), 3);
      мир.setBlock(голова, s.setValue(BedBlock.PART, BedPart.HEAD), 3);
      SoundType звук = s.getSoundType();
      мир.playSound(null, голова, звук.getPlaceSound(), SoundSource.BLOCKS, (звук.getVolume() + 1.0F) / 2.0F, звук.getPitch() * 0.8F);
      мир.gameEvent(GameEvent.BLOCK_PLACE, голова, Context.of(who, s));
   }

   public static Vec3 середина(BlockPos голова, Direction смотрит) {
      return Vec3.atLowerCornerOf(голова).add(0.5 - смотрит.getStepX() * 0.5, 0.5625, 0.5 - смотрит.getStepZ() * 0.5);
   }

   public static boolean никого(ServerLevel мир, BoryaEntity who, BlockPos голова, BlockPos ноги) {
      AABB где = new AABB(голова).minmax(new AABB(ноги));
      return мир.getEntitiesOfClass(LivingEntity.class, где, е -> е != who).isEmpty();
   }

   public void положитьРядом(BoryaEntity who, ServerLevel мир, String почему) {
      if (this.несу != null) {
         BoryaBed.Место место = местоРядом(who, мир);
         if (место != null) {
            Порт26.swing(who, InteractionHand.OFF_HAND);
            поставить(мир, who, this.несу, место.голова(), место.смотрит());
            this.поставил(who, место.голова(), "\u0440\u044f\u0434\u043e\u043c \u0441 \u0441\u043e\u0431\u043e\u0439 \u2014 " + почему);
         } else {
            изРук(who);
            ItemStack осталось = who.stow(new ItemStack(this.несу));
            if (осталось.isEmpty()) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442\u044c \u043d\u0435\u0433\u0434\u0435 \u2014 \u0443\u0431\u0440\u0430\u043b \u0432 \u043c\u0435\u0448\u043e\u043a, \u043f\u043e\u0441\u0442\u0430\u0432\u043b\u044e, \u043a\u0430\u043a \u043d\u0430\u0439\u0434\u0443 \u043c\u0435\u0441\u0442\u043e ({})",
                     почему
                  );
            } else {
               Порт26.spawnAtLocation(who, осталось);
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u0442\u044c \u043d\u0435\u0433\u0434\u0435, \u043c\u0435\u0448\u043e\u043a \u043f\u043e\u043b\u043e\u043d \u2014 \u0431\u0440\u043e\u0441\u0438\u043b \u043f\u043e\u0434 \u043d\u043e\u0433\u0438 ({})",
                     почему
                  );
            }

            this.несу = null;
            this.взялОтсюда = null;
            this.несуВ = null;
            this.несуСмотрит = null;
         }
      }
   }

   public boolean изМешка(BoryaEntity who, ServerLevel мир) {
      if (this.где == null && this.несу == null && !мир.isBrightOutside()) {
         int слот = -1;

         for (int i = 0; i < who.bag().getContainerSize(); i++) {
            if (who.bag().getItem(i).is(ItemTags.BEDS) && who.bag().getItem(i).getItem() instanceof BlockItem) {
               слот = i;
               break;
            }
         }

         if (слот < 0) {
            return false;
         } else {
            BoryaBed.Место место = местоРядом(who, мир);
            if (место == null) {
               return false;
            } else {
               ItemStack кровать = who.bag().getItem(слот);
               Block какая = ((BlockItem)кровать.getItem()).getBlock();
               Порт26.swing(who, InteractionHand.MAIN_HAND);
               поставить(мир, who, какая, место.голова(), место.смотрит());
               кровать.shrink(1);
               who.bag().setItem(слот, кровать.isEmpty() ? ItemStack.EMPTY : кровать);
               this.поставил(who, место.голова(), "\u0438\u0437 \u043c\u0435\u0448\u043a\u0430");
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static BoryaBed.Место местоРядом(BoryaEntity who, ServerLevel мир) {
      BlockPos у = who.blockPosition();
      BlockPos лучшая = null;
      Direction лучшаяСмотрит = null;
      double лучше = Double.MAX_VALUE;

      for (int dy = -1; dy <= 1; dy++) {
         for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
               BlockPos голова = у.offset(dx, dy, dz);

               for (Direction смотрит : Plane.HORIZONTAL) {
                  BlockPos ноги = голова.relative(смотрит.getOpposite());
                  if (влезет(мир, голова) && влезет(мир, ноги) && никого(мир, who, голова, ноги)) {
                     boolean сухо = !подДождёмКлетка(мир, голова) && !подДождёмКлетка(мир, ноги);
                     double даль = голова.distSqr(у) - (сухо ? 10000.0 : 0.0);
                     if (даль < лучше) {
                        лучше = даль;
                        лучшая = голова;
                        лучшаяСмотрит = смотрит;
                     }
                  }
               }
            }
         }
      }

      return лучшая == null ? null : new BoryaBed.Место(лучшая.immutable(), лучшаяСмотрит);
   }

   private static void изРук(BoryaEntity who) {
      if (who.getOffhandItem().is(ItemTags.BEDS)) {
         who.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
      }
   }

   private static boolean влезет(ServerLevel мир, BlockPos к) {
      BlockState s = мир.getBlockState(к);
      BlockPos под = к.below();
      return s.getFluidState().isEmpty() && (s.isAir() || s.canBeReplaced()) && мир.getBlockState(под).isFaceSturdy(мир, под, Direction.UP);
   }

   private static boolean подДождёмКлетка(ServerLevel мир, BlockPos к) {
      return Weather.падает(мир, к) == Precipitation.RAIN;
   }

   public void save(CompoundTag tag) {
      if (this.где != null || this.несу != null) {
         CompoundTag к = new CompoundTag();
         if (this.где != null) {
            к.putLong("\u0433\u0434\u0435", this.где.asLong());
            к.putBoolean("\u043d\u0430\u0437\u043d\u0430\u0447\u0435\u043d\u0430", this.назначена);
         }

         if (this.несу != null) {
            к.putString("\u043d\u0435\u0441\u0443", BuiltInRegistries.BLOCK.getKey(this.несу).toString());
            if (this.взялОтсюда != null) {
               к.putLong("\u043e\u0442\u043a\u0443\u0434\u0430", this.взялОтсюда.asLong());
            }

            if (this.несуВ != null && this.несуСмотрит != null) {
               к.putLong("\u043a\u0443\u0434\u0430", this.несуВ.asLong());
               к.putInt("\u0441\u043c\u043e\u0442\u0440\u0438\u0442", this.несуСмотрит.get2DDataValue());
            }
         }

         tag.put("\u041a\u0440\u043e\u0432\u0430\u0442\u044c", к);
      }
   }

   public void load(CompoundTag tag) {
      if (tag.contains("\u041a\u0440\u043e\u0432\u0430\u0442\u044c")) {
         CompoundTag к = tag.getCompoundOrEmpty("\u041a\u0440\u043e\u0432\u0430\u0442\u044c");
         this.где = к.contains("\u0433\u0434\u0435") ? BlockPos.of(к.getLongOr("\u0433\u0434\u0435", 0L)) : null;
         this.назначена = к.getBooleanOr("\u043d\u0430\u0437\u043d\u0430\u0447\u0435\u043d\u0430", false);
         if (к.contains("\u043d\u0435\u0441\u0443")) {
            Block какая = BuiltInRegistries.BLOCK.getValue(Identifier.parse(к.getStringOr("\u043d\u0435\u0441\u0443", "")));
            this.несу = какая instanceof BedBlock ? какая : Blocks.BED.red();
            this.взялОтсюда = к.contains("\u043e\u0442\u043a\u0443\u0434\u0430") ? BlockPos.of(к.getLongOr("\u043e\u0442\u043a\u0443\u0434\u0430", 0L)) : null;
            if (к.contains("\u043a\u0443\u0434\u0430")) {
               this.несуВ = BlockPos.of(к.getLongOr("\u043a\u0443\u0434\u0430", 0L));
               this.несуСмотрит = Direction.from2DDataValue(к.getIntOr("\u0441\u043c\u043e\u0442\u0440\u0438\u0442", 0));
            }
         }
      }
   }

   static {
      Diary.класс("\u043c\u043e\u044f \u043a\u0440\u043e\u0432\u0430\u0442\u044c", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("\u0442\u044b \u043b\u0451\u0433 \u0432 \u043c\u043e\u044e \u043a\u0440\u043e\u0432\u0430\u0442\u044c", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("\u0441\u043b\u043e\u043c\u0430\u043b\u0438 \u043c\u043e\u044e \u043a\u0440\u043e\u0432\u0430\u0442\u044c", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("\u043f\u0435\u0440\u0435\u043d\u0451\u0441 \u043a\u0440\u043e\u0432\u0430\u0442\u044c", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("\u0441\u043f\u043b\u044e \u043f\u043e\u0434 \u0434\u043e\u0436\u0434\u0451\u043c", Diary.Класс.ВПЕЧАТЛЕНИЯ);
   }

   private record Место(BlockPos голова, Direction смотрит) {
   }
}
