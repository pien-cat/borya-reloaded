package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents.AfterPlayerChange;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Unload;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;

public final class ДругойМир {
   static final double ДОГНАЛ = 10.0;
   static final double ДОШЁЛ = 5.0;
   static final int ДЕРЖАТЬ = 1;
   private boolean домойПешком;
   private BlockPos куда;
   private boolean тыВернулся;
   private final Set<Long> держу = new HashSet<>();
   private boolean драконПобеждён;
   public static boolean ТЫ_ВНЕ_ДЛЯ_СТЕНДА;

   public boolean домойПешком() {
      return this.домойПешком;
   }

   public BlockPos куда() {
      return this.куда;
   }

   public static boolean верхний(Level мир) {
      return ДругойМир.Мир.какой(мир) == ДругойМир.Мир.ВЕРХ;
   }

   public static void подключить() {
      ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((AfterPlayerChange)(ты, откуда, куда) -> {
         for (ServerLevel мир : ты.level().getServer().getAllLevels()) {
            if (верхний(мир)) {
               for (BoryaEntity боря : мир.getEntities(ModEntities.BORYA, б -> б.isAlive())) {
                  боря.другойМир().тыПерешёл(боря, ДругойМир.Мир.какой(откуда), ДругойМир.Мир.какой(куда));
               }
            }
         }
      });
      ServerEntityEvents.ENTITY_UNLOAD
         .register(
            (Unload)(кто, край) -> {
               if (кто instanceof EnderDragon
                  && кто.getRemovalReason() == RemovalReason.KILLED
                  && ДругойМир.Мир.какой(край) == ДругойМир.Мир.КРАЙ
                  && !край.players().isEmpty()) {
                  for (ServerLevel мир : край.getServer().getAllLevels()) {
                     if (верхний(мир)) {
                        for (BoryaEntity боря : мир.getEntities(ModEntities.BORYA, б -> б.isAlive())) {
                           if (боря.met().встреч(Lines.ШАХТА_ДРАКОН) == 0) {
                              боря.другойМир().драконПобеждён = true;
                              McFriend.LOGGER
                                 .info(
                                    "\u0411\u043e\u0440\u044f: \u0434\u0440\u0430\u043a\u043e\u043d \u0432 \u041a\u0440\u0430\u0435 \u0443\u0431\u0438\u0442, \u043f\u043e\u043a\u0430 \u0442\u044b \u0442\u0430\u043c \u2014 \u043f\u0440\u0438 \u0432\u0441\u0442\u0440\u0435\u0447\u0435 \u043f\u043e\u0440\u0430\u0434\u0443\u044e\u0441\u044c"
                                 );
                           }
                        }
                     }
                  }
               }
            }
         );
   }

   public void тыПерешёл(BoryaEntity who, ДругойМир.Мир откуда, ДругойМир.Мир куда) {
      if (куда == ДругойМир.Мир.ВЕРХ) {
         if (this.домойПешком && откуда != ДругойМир.Мир.ВЕРХ) {
            this.тыВернулся = true;
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0442\u044b \u0432\u0435\u0440\u043d\u0443\u043b\u0441\u044f \u0438\u0437 {}, \u044f \u0438\u0434\u0443 \u0434\u043e\u043c\u043e\u0439 \u2014 \u0434\u043e\u0433\u043e\u043d\u0438\u0448\u044c, \u043f\u043e\u0439\u0434\u0443 \u0441 \u0442\u043e\u0431\u043e\u0439",
                  откуда == ДругойМир.Мир.АД ? "\u0430\u0434\u0430" : "\u041a\u0440\u0430\u044f"
               );
         }
      } else if (откуда == ДругойМир.Мир.ВЕРХ) {
         boolean кнопка = who.switched("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439");
         boolean вместеВШахте = who.шахта().заперта();
         boolean провожали = who.проводить() != BoryaEntity.Проводить.НЕТ && Теснота.подЗемлёй(who.level(), who.blockPosition());
         if (кнопка) {
            who.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", false);
         }

         BlockPos домой = this.домой(who);
         if (куда == ДругойМир.Мир.КРАЙ) {
            this.домойПешком = false;
            this.тыВернулся = false;
            boolean перенёс = Teleport.вМир(
               who,
               домой,
               "\u0442\u044b \u0443\u0448\u0451\u043b \u0432 \u041a\u0440\u0430\u0439 \u2014 \u0441\u0440\u0430\u0437\u0443 "
                  + (
                     who.дом().дом() != null
                        ? "\u0434\u043e\u043c\u043e\u0439"
                        : "\u043a \u0442\u043e\u0447\u043a\u0435 \u043f\u043e\u044f\u0432\u043b\u0435\u043d\u0438\u044f \u043c\u0438\u0440\u0430"
                  )
            );
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0442\u044b \u0432 \u041a\u0440\u0430\u0435 \u2014 \u043a\u043d\u043e\u043f\u043a\u0430 {}, {}",
                  кнопка ? "\u043f\u043e\u0433\u0430\u0441\u043b\u0430" : "\u043d\u0435 \u0431\u044b\u043b\u0430",
                  перенёс
                     ? "\u043f\u0435\u0440\u0435\u043d\u0451\u0441\u0441\u044f"
                     : "\u043f\u0435\u0440\u0435\u043d\u0435\u0441\u0442\u0438\u0441\u044c \u043d\u0435 \u0432\u044b\u0448\u043b\u043e"
               );
            this.держатьСразу(who);
         } else {
            if (!кнопка && !вместеВШахте && !провожали) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0442\u044b \u0443\u0448\u0451\u043b \u0432 \u0430\u0434 \u2014 \u0436\u0438\u0432\u0443, \u043a\u0430\u043a \u0436\u0438\u043b"
                  );
            } else {
               this.домойПешком = true;
               this.куда = домой;
               this.тыВернулся = false;
               who.проводить(BoryaEntity.Проводить.НЕТ);
               who.stop();
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0442\u044b \u0443\u0448\u0451\u043b \u0432 \u0430\u0434 ({}) \u2014 \u0438\u0434\u0443 {} \u043f\u0435\u0448\u043a\u043e\u043c, {}",
                     new Object[]{
                        кнопка
                           ? "\u0441 \u043a\u043d\u043e\u043f\u043a\u043e\u0439"
                           : (
                              вместеВШахте
                                 ? "\u0448\u0430\u0445\u0442\u0430 \u0432\u043c\u0435\u0441\u0442\u0435"
                                 : "\u043f\u0440\u043e\u0432\u043e\u0434\u044b"
                           ),
                        who.дом().дом() != null
                           ? "\u0434\u043e\u043c\u043e\u0439"
                           : "\u043a \u0442\u043e\u0447\u043a\u0435 \u043f\u043e\u044f\u0432\u043b\u0435\u043d\u0438\u044f",
                        домой.toShortString()
                     }
                  );
            }

            this.держатьСразу(who);
         }
      }
   }

   private void держатьСразу(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир) {
         this.держать(мир, who);
      }
   }

   private BlockPos домой(BoryaEntity who) {
      HomeMemory.Дом дом = who.дом().дом();
      return дом != null ? BlockPos.containing(дом.x(), дом.низ(), дом.z()) : who.level().getRespawnData().pos();
   }

   public void tick(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир) {
         if (who.tickCount % 10 == 0 && this.домойПешком) {
            this.дорогаДомой(мир, who);
         }

         if (who.tickCount % 20 == 0) {
            this.держать(мир, who);
            this.радоватьсяПобеде(мир, who);
         }
      }
   }

   private void радоватьсяПобеде(ServerLevel мир, BoryaEntity who) {
      if (this.драконПобеждён) {
         if (who.met().встреч(Lines.ШАХТА_ДРАКОН) > 0) {
            this.драконПобеждён = false;
         } else if (!who.isSleeping() && !who.вОбмороке()) {
            Player ты = мир.getNearestPlayer(who, 10.0);
            if (ты != null && !ты.isSpectator() && ты.isAlive() && who.hasLineOfSight(ты)) {
               if (Remark.сказать(who, Lines.ШАХТА_ДРАКОН, null)) {
                  who.met().встретил(Lines.ШАХТА_ДРАКОН);
                  this.драконПобеждён = false;
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0442\u044b \u0432\u0435\u0440\u043d\u0443\u043b\u0441\u044f \u0438\u0437 \u041a\u0440\u0430\u044f \u0441 \u043f\u043e\u0431\u0435\u0434\u043e\u0439 \u2014 \u0440\u0430\u0434\u0443\u044e\u0441\u044c"
                     );
               }
            }
         }
      }
   }

   private void дорогаДомой(ServerLevel мир, BoryaEntity who) {
      if (this.куда == null) {
         this.домойПешком = false;
      } else {
         double dx = this.куда.getX() + 0.5 - who.getX();
         double dz = this.куда.getZ() + 0.5 - who.getZ();
         if (Math.sqrt(dx * dx + dz * dz) <= 5.0) {
            this.домойПешком = false;
            this.тыВернулся = false;
            who.stop();
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0434\u043e\u0448\u0451\u043b {} \u043f\u0435\u0448\u043a\u043e\u043c",
                  who.дом().дом() != null
                     ? "\u0434\u043e\u043c\u043e\u0439"
                     : "\u0434\u043e \u0442\u043e\u0447\u043a\u0438 \u043f\u043e\u044f\u0432\u043b\u0435\u043d\u0438\u044f"
               );
         } else if (this.тыВернулся) {
            Player ты = мир.getNearestPlayer(who, 10.0);
            if (ты != null && !ты.isSpectator() && ты.isAlive() && who.hasLineOfSight(ты)) {
               this.домойПешком = false;
               this.тыВернулся = false;
               who.stop();
               who.flip("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439", true);
               who.заМнойОтсюда(ты.blockPosition(), мир.getGameTime());
               boolean сказал = Remark.сказать(who, Lines.ШАХТА_ВЕРНУЛСЯ, null);
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0442\u044b \u0434\u043e\u0433\u043d\u0430\u043b \u043c\u0435\u043d\u044f \u043f\u043e \u0434\u043e\u0440\u043e\u0433\u0435 \u0434\u043e\u043c\u043e\u0439 \u2014 \u0441\u043d\u043e\u0432\u0430 \u00ab\u0438\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb{}",
                     сказал ? ", \u0440\u0430\u0434" : ""
                  );
            }
         }
      }
   }

   private void держать(ServerLevel мир, BoryaEntity who) {
      boolean надо = this.домойПешком;

      for (ServerPlayer игрок : мир.getServer().getPlayerList().getPlayers()) {
         if (!верхний(игрок.level())) {
            надо = true;
         }
      }

      if (ТЫ_ВНЕ_ДЛЯ_СТЕНДА) {
         надо = true;
      }

      Set<Long> куски = new HashSet<>();
      if (надо && верхний(мир)) {
         ChunkPos ц = who.chunkPosition();

         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               куски.add(ChunkPos.pack(ц.x() + dx, ц.z() + dz));
            }
         }
      }

      for (long к : куски) {
         if (!this.держу.contains(к) && !мир.getForceLoadedChunks().contains(к)) {
            мир.setChunkForced(ChunkPos.getX(к), ChunkPos.getZ(к), true);
            this.держу.add(к);
         }
      }

      for (long кx : Set.copyOf(this.держу)) {
         if (!куски.contains(кx)) {
            мир.setChunkForced(ChunkPos.getX(кx), ChunkPos.getZ(кx), false);
            this.держу.remove(кx);
         }
      }
   }

   public void отпустить(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир) {
         for (long к : this.держу) {
            мир.setChunkForced(ChunkPos.getX(к), ChunkPos.getZ(к), false);
         }

         this.держу.clear();
      }
   }

   public int держим() {
      return this.держу.size();
   }

   public void save(CompoundTag tag) {
      CompoundTag моё = new CompoundTag();
      моё.putBoolean("\u0434\u043e\u043c\u043e\u0439\u041f\u0435\u0448\u043a\u043e\u043c", this.домойПешком);
      моё.putBoolean("\u0442\u044b\u0412\u0435\u0440\u043d\u0443\u043b\u0441\u044f", this.тыВернулся);
      моё.putBoolean("\u0434\u0440\u0430\u043a\u043e\u043d\u041f\u043e\u0431\u0435\u0436\u0434\u0451\u043d", this.драконПобеждён);
      if (this.куда != null) {
         моё.putLong("\u043a\u0443\u0434\u0430", this.куда.asLong());
      }

      моё.putLongArray("\u0434\u0435\u0440\u0436\u0443", this.держу.stream().mapToLong(Long::longValue).toArray());
      tag.put("mcfriend_\u0434\u0440\u0443\u0433\u043e\u0439_\u043c\u0438\u0440", моё);
   }

   public void load(CompoundTag tag) {
      if (tag.contains("mcfriend_\u0434\u0440\u0443\u0433\u043e\u0439_\u043c\u0438\u0440")) {
         CompoundTag моё = tag.getCompoundOrEmpty("mcfriend_\u0434\u0440\u0443\u0433\u043e\u0439_\u043c\u0438\u0440");
         this.домойПешком = моё.getBooleanOr("\u0434\u043e\u043c\u043e\u0439\u041f\u0435\u0448\u043a\u043e\u043c", false);
         this.тыВернулся = моё.getBooleanOr("\u0442\u044b\u0412\u0435\u0440\u043d\u0443\u043b\u0441\u044f", false);
         this.драконПобеждён = моё.getBooleanOr("\u0434\u0440\u0430\u043a\u043e\u043d\u041f\u043e\u0431\u0435\u0436\u0434\u0451\u043d", false);
         this.куда = моё.contains("\u043a\u0443\u0434\u0430") ? BlockPos.of(моё.getLongOr("\u043a\u0443\u0434\u0430", 0L)) : null;
         this.держу.clear();

         for (long к : моё.getLongArray("\u0434\u0435\u0440\u0436\u0443").orElse(new long[0])) {
            this.держу.add(к);
         }
      }
   }

   public static enum Мир {
      ВЕРХ,
      АД,
      КРАЙ;

      public static ДругойМир.Мир какой(Level мир) {
         return мир.dimensionTypeRegistration().is(BuiltinDimensionTypes.NETHER)
            ? АД
            : (мир.dimensionTypeRegistration().is(BuiltinDimensionTypes.END) ? КРАЙ : ВЕРХ);
      }
   }
}
