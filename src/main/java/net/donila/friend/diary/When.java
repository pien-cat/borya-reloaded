package net.donila.friend.diary;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome.Precipitation;

public final class When {
   private When() {
   }

   public static String словами(Level мир, BlockPos где) {
      String пора = пора(мир.getOverworldClockTime());
      String погода = погода(мир, где);
      return погода.isEmpty() ? пора : пора + ", " + погода;
   }

   public static String пора(long часы) {
      long т = Math.floorMod(часы, 24000L);
      if (т < 500L || т >= 23000L) {
         return "\u0440\u0430\u0441\u0441\u0432\u0435\u0442";
      } else if (т < 4000L) {
         return "\u0443\u0442\u0440\u043e";
      } else if (т < 5500L) {
         return "\u043f\u043e\u0447\u0442\u0438 \u0434\u0435\u043d\u044c";
      } else if (т < 7500L) {
         return "\u0434\u0435\u043d\u044c";
      } else if (т < 10500L) {
         return "\u0432\u0442\u043e\u0440\u0430\u044f \u043f\u043e\u043b\u043e\u0432\u0438\u043d\u0430 \u0434\u043d\u044f";
      } else if (т < 13000L) {
         return "\u0432\u0435\u0447\u0435\u0440";
      } else {
         return т < 22000L ? "\u043d\u043e\u0447\u044c" : "\u043f\u0435\u0440\u0435\u0434 \u0440\u0430\u0441\u0441\u0432\u0435\u0442\u043e\u043c";
      }
   }

   static String погода(Level мир, BlockPos где) {
      if (!мир.isRaining()) {
         return "";
      } else {
         Precipitation осадки = мир.getBiome(где).value().getPrecipitationAt(где, мир.getSeaLevel());
         if (осадки == Precipitation.NONE) {
            return "";
         } else if (осадки == Precipitation.SNOW) {
            return "\u0441\u043d\u0435\u0433";
         } else {
            return мир.isThundering() ? "\u0433\u0440\u043e\u0437\u0430" : "\u0434\u043e\u0436\u0434\u044c";
         }
      }
   }
}
