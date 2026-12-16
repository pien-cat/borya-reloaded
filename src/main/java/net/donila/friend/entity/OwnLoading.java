package net.donila.friend.entity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.donila.friend.port.ДанныеМира;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.mind.Settings;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

public final class OwnLoading extends ДанныеМира {
   private static final String ИМЯ = "mcfriend_own_loading";
   public static final ДанныеМира.Фабрика<OwnLoading> FACTORY = new ДанныеМира.Фабрика<>(OwnLoading::new, OwnLoading::load, null);
   // 26.3: TicketType — запись (таймаут, флаги) в реестре TICKET_TYPE; грузит и тикает, как прежний region-билет
   public static final TicketType БИЛЕТ = Registry.register(
      BuiltInRegistries.TICKET_TYPE, McFriend.id("borya"), new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION)
   );
   private static final int БУДИТЬ = 1200;
   public static final TicketType БУДИЛЬНИК = Registry.register(
      BuiltInRegistries.TICKET_TYPE, McFriend.id("borya_wake"), new TicketType(1200L, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION)
   );
   private final Map<UUID, Long> где = new HashMap<>();

   public static OwnLoading of(ServerLevel level) {
      return ДанныеМира.данные(level, FACTORY, "mcfriend_own_loading");
   }

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register(OwnLoading::разбудить);
   }

   private static void разбудить(MinecraftServer server) {
      int радиус = Settings.get().ownLoading();

      for (ServerLevel level : server.getAllLevels()) {
         for (Entry<UUID, Long> е : of(level).где.entrySet()) {
            ChunkPos кусок = ChunkPos.unpack(е.getValue());
            level.getChunkSource().addTicketWithRadius(БУДИЛЬНИК, кусок, радиус);
            McFriend.LOGGER
               .info(
                  "\u0421\u0432\u043e\u044f \u043f\u0440\u043e\u0433\u0440\u0443\u0437\u043a\u0430: \u0431\u0443\u0436\u0443 \u043c\u0435\u0441\u0442\u043e \u0411\u043e\u0440\u0438 {} \u0432 {}, \u043a\u0443\u0441\u043e\u043a {}",
                  new Object[]{е.getKey(), level.dimension().identifier(), кусок}
               );
         }
      }
   }

   static void держать(BoryaEntity боря) {
      ServerLevel level = (ServerLevel)боря.level();
      ChunkPos здесь = боря.chunkPosition();
      int радиус = Settings.get().ownLoading();
      if (!здесь.equals(боря.билетГде) || радиус != боря.билетРадиус) {
         ServerChunkCache куски = level.getChunkSource();
         куски.addTicketWithRadius(БИЛЕТ, здесь, радиус);
         if (боря.билетГде != null) {
            куски.removeTicketWithRadius(БИЛЕТ, боря.билетГде, боря.билетРадиус);
         }

         боря.билетГде = здесь;
         боря.билетРадиус = радиус;
         OwnLoading данные = of(level);
         данные.где.put(боря.getUUID(), здесь.pack());
         данные.setDirty();
      }
   }

   static void отпустить(BoryaEntity боря, RemovalReason почему) {
      ServerLevel level = (ServerLevel)боря.level();
      if (боря.билетГде != null) {
         level.getChunkSource().removeTicketWithRadius(БИЛЕТ, боря.билетГде, боря.билетРадиус);
         боря.билетГде = null;
      }

      if (почему != RemovalReason.UNLOADED_TO_CHUNK && почему != RemovalReason.UNLOADED_WITH_PLAYER) {
         OwnLoading данные = of(level);
         if (данные.где.remove(боря.getUUID()) != null) {
            данные.setDirty();
         }
      }
   }

   @Override
   public CompoundTag save(CompoundTag tag, Provider registries) {
      CompoundTag все = new CompoundTag();

      for (Entry<UUID, Long> е : this.где.entrySet()) {
         все.putLong(е.getKey().toString(), е.getValue());
      }

      tag.put("borya", все);
      return tag;
   }

   public static OwnLoading load(CompoundTag tag, Provider registries) {
      OwnLoading данные = new OwnLoading();
      CompoundTag все = tag.getCompoundOrEmpty("borya");

      for (String ключ : все.keySet()) {
         try {
            данные.где.put(UUID.fromString(ключ), все.getLongOr(ключ, 0L));
         } catch (IllegalArgumentException var7) {
         }
      }

      return данные;
   }
}
