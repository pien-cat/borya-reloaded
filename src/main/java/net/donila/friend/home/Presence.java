package net.donila.friend.home;

import net.donila.friend.port.ДанныеМира;
import net.donila.friend.port.Порт26;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

public final class Presence extends ДанныеМира {
   private static final String ИМЯ = "mcfriend_presence";
   public static final ДанныеМира.Фабрика<Presence> FACTORY = new ДанныеМира.Фабрика<>(Presence::new, Presence::load, null);
   public static final long ПОЛУРАСПАД = 120000L;
   private static final int РЯДОМ = 6;
   private static final int КЛЕТКА = 2;
   private static final double ЗАБЫТО = 1.0;
   private final Map<UUID, Long2ObjectOpenHashMap<Presence.Копилка>> игроки = new HashMap<>();

   public static Presence of(ServerLevel level) {
      return ДанныеМира.данные(level, FACTORY, "mcfriend_presence");
   }

   public static void тик(MinecraftServer server) {
      if (server.getTickCount() % 20 == 0) {
         for (ServerPlayer игрок : server.getPlayerList().getPlayers()) {
            if (!игрок.isSpectator()) {
               ServerLevel level = игрок.level();
               BlockPos где = игрок.blockPosition();
               if (Placed.of(level).естьРядом(где, 6)) {
                  of(level).побыть(игрок.getUUID(), где, level.isDarkOutside() ? 2.0 : 1.0, level.getGameTime());
               }
            }
         }

         if (server.getTickCount() % 1200 == 0) {
            for (ServerLevel level : server.getAllLevels()) {
               of(level).подмести(level.getGameTime());
            }
         }
      }
   }

   private static long клетка(BlockPos где) {
      return BlockPos.asLong(где.getX() >> 2, где.getY() >> 2, где.getZ() >> 2);
   }

   private static double тает(double секунд, long было, long сейчас) {
      return секунд * Math.pow(0.5, Math.max(0L, сейчас - было) / 120000.0);
   }

   public void побыть(UUID кто, BlockPos где, double секунд, long сейчас) {
      Presence.Копилка к = (Presence.Копилка)this.игроки
         .computeIfAbsent(кто, u -> new Long2ObjectOpenHashMap())
         .computeIfAbsent(клетка(где), ключ -> new Presence.Копилка());
      к.секунд = тает(к.секунд, к.тик, сейчас) + секунд;
      к.тик = сейчас;
      this.setDirty();
   }

   public double сколько(UUID кто, Zones.Зона зона, int запас, long сейчас) {
      double сумма = 0.0;

      for (Entry<UUID, Long2ObjectOpenHashMap<Presence.Копилка>> игрок : this.игроки.entrySet()) {
         if (кто == null || кто.equals(игрок.getKey())) {
            ObjectIterator var10 = игрок.getValue().long2ObjectEntrySet().iterator();

            while (var10.hasNext()) {
               it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry<Presence.Копилка> е = (it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry<Presence.Копилка>)var10.next();
               long ключ = е.getLongKey();
               double cx = (BlockPos.getX(ключ) << 2) + 2.0;
               double cy = (BlockPos.getY(ключ) << 2) + 2.0;
               double cz = (BlockPos.getZ(ключ) << 2) + 2.0;
               if (!(cy < зона.низ() - запас) && !(cy > зона.верх() + запас) && HomeGuess.рядом(зона, cx, cz, запас)) {
                  сумма += тает(((Presence.Копилка)е.getValue()).секунд, ((Presence.Копилка)е.getValue()).тик, сейчас);
               }
            }
         }
      }

      return сумма;
   }

   public long последний(UUID кто, double x, double z, int низ, int верх, double радиус) {
      Long2ObjectOpenHashMap<Presence.Копилка> клетки = this.игроки.get(кто);
      long когда = Long.MIN_VALUE;
      if (клетки == null) {
         return когда;
      } else {
         ObjectIterator var13 = клетки.long2ObjectEntrySet().iterator();

         while (var13.hasNext()) {
            it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry<Presence.Копилка> е = (it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry<Presence.Копилка>)var13.next();
            long ключ = е.getLongKey();
            double cx = (BlockPos.getX(ключ) << 2) + 2.0;
            double cy = (BlockPos.getY(ключ) << 2) + 2.0;
            double cz = (BlockPos.getZ(ключ) << 2) + 2.0;
            if (cy >= низ - радиус && cy <= верх + радиус && Math.hypot(cx - x, cz - z) <= радиус) {
               когда = Math.max(когда, ((Presence.Копилка)е.getValue()).тик);
            }
         }

         return когда;
      }
   }

   public void подмести(long сейчас) {
      boolean было = false;

      for (Long2ObjectOpenHashMap<Presence.Копилка> клетки : this.игроки.values()) {
         было |= клетки.values().removeIf(к -> тает(к.секунд, к.тик, сейчас) < 1.0);
      }

      this.игроки.values().removeIf(Map::isEmpty);
      if (было) {
         this.setDirty();
      }
   }

   @Override
   public CompoundTag save(CompoundTag tag, Provider registries) {
      ListTag список = new ListTag();

      for (Entry<UUID, Long2ObjectOpenHashMap<Presence.Копилка>> игрок : this.игроки.entrySet()) {
         int n = игрок.getValue().size();
         long[] ключи = new long[n];
         int[] секунды = new int[n];
         long[] тики = new long[n];
         int i = 0;

         for (ObjectIterator один = игрок.getValue().long2ObjectEntrySet().iterator(); один.hasNext(); i++) {
            it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry<Presence.Копилка> е = (it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry<Presence.Копилка>)один.next();
            ключи[i] = е.getLongKey();
            секунды[i] = Float.floatToIntBits((float)((Presence.Копилка)е.getValue()).секунд);
            тики[i] = ((Presence.Копилка)е.getValue()).тик;
         }

         CompoundTag один = new CompoundTag();
         Порт26.putUUID(один, "player", игрок.getKey());
         один.put("cells", new LongArrayTag(ключи));
         один.put("seconds", new IntArrayTag(секунды));
         один.put("ticks", new LongArrayTag(тики));
         список.add(один);
      }

      tag.put("players", список);
      return tag;
   }

   public static Presence load(CompoundTag tag, Provider registries) {
      Presence p = new Presence();
      ListTag список = tag.getListOrEmpty("players");

      for (int i = 0; i < список.size(); i++) {
         CompoundTag один = список.getCompoundOrEmpty(i);
         long[] ключи = один.getLongArray("cells").orElse(new long[0]);
         int[] секунды = один.getIntArray("seconds").orElse(new int[0]);
         long[] тики = один.getLongArray("ticks").orElse(new long[0]);
         Long2ObjectOpenHashMap<Presence.Копилка> клетки = new Long2ObjectOpenHashMap();

         for (int j = 0; j < Math.min(ключи.length, Math.min(секунды.length, тики.length)); j++) {
            Presence.Копилка к = new Presence.Копилка();
            к.секунд = Float.intBitsToFloat(секунды[j]);
            к.тик = тики[j];
            клетки.put(ключи[j], к);
         }

         if (!клетки.isEmpty()) {
            p.игроки.put(Порт26.getUUID(один, "player"), клетки);
         }
      }

      return p;
   }

   private static final class Копилка {
      double секунд;
      long тик;
   }
}
