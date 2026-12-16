package net.donila.friend.talk;

import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.task.Постройки;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

public final class Sounds {
   private static final Map<String, List<SoundEvent>> ГОЛОСА = new LinkedHashMap<>();
   private static final Map<String, Integer> ПРОШЛЫЙ = new LinkedHashMap<>();
   private static final Map<String, String> ПОКА = Map.of("\u0437\u043b\u043e\u0439", "\u0432\u043e\u0440\u0447\u0438\u0442");
   public static final String УРОН = "\u0443\u0440\u043e\u043d";
   public static final String МУРЧИТ = "\u043c\u0443\u0440\u0447\u0438\u0442";

   private Sounds() {
   }

   public static void register() {
      завести("\u0441\u043f\u043e\u043a\u043e\u0439\u043d\u043e", "calm", 6);
      завести("\u0440\u0430\u0434\u043e\u0441\u0442\u044c", "joy", 0);
      завести("\u0438\u0441\u043f\u0443\u0433", "fear", 0);
      завести("\u0432\u043e\u043f\u0440\u043e\u0441", "ask", 0);
      завести("\u0432\u043e\u0440\u0447\u0438\u0442", "mad", 5);
      завести("\u0437\u043b\u043e\u0439", "angry", 0);
   }

   private static String какое(String настроение) {
      if (есть(настроение)) {
         return настроение;
      } else {
         String замена = ПОКА.get(настроение);
         return замена != null && есть(замена) ? замена : "\u0441\u043f\u043e\u043a\u043e\u0439\u043d\u043e";
      }
   }

   private static boolean есть(String настроение) {
      return ГОЛОСА.containsKey(настроение) && !ГОЛОСА.get(настроение).isEmpty();
   }

   public static void ай(Entity who) {
      who.level().playSound(null, who, Порт26.звукКошки(false), SoundSource.NEUTRAL, Постройки.тише(who), 1.0F);
   }

   public static void голосом(Entity who, String настроение) {
      if ("\u0443\u0440\u043e\u043d".equals(настроение)) {
         ай(who);
      } else {
         List<SoundEvent> голоса = ГОЛОСА.get(какое(настроение));
         if (голоса != null && !голоса.isEmpty()) {
            who.level().playSound(null, who, голоса.get(who.getRandom().nextInt(голоса.size())), SoundSource.NEUTRAL, Постройки.тише(who), 1.0F);
         }
      }
   }

   public static boolean знаю(String настроение) {
      return "\u0443\u0440\u043e\u043d".equals(настроение) || ГОЛОСА.containsKey(настроение);
   }

   private static void завести(String настроение, String файл, int сколько) {
      List<SoundEvent> голоса = new ArrayList<>();

      for (int номер = 1; номер <= сколько; номер++) {
         Identifier имя = McFriend.id(файл + номер);
         голоса.add(Registry.register(BuiltInRegistries.SOUND_EVENT, имя, SoundEvent.createVariableRangeEvent(имя)));
      }

      ГОЛОСА.put(настроение, голоса);
   }

   public static void мяу(Entity who, String настроение) {
      float громкость = Постройки.тише(who);
      if ("\u0443\u0440\u043e\u043d".equals(настроение)) {
         who.level().playLocalSound(who, Порт26.звукКошки(false), SoundSource.NEUTRAL, громкость, 1.0F);
      } else if ("\u043c\u0443\u0440\u0447\u0438\u0442".equals(настроение)) {
         who.level().playLocalSound(who, Порт26.звукКошки(true), SoundSource.NEUTRAL, громкость, 1.0F);
      } else {
         String какое = какое(настроение);
         List<SoundEvent> голоса = ГОЛОСА.get(какое);
         if (голоса != null && !голоса.isEmpty()) {
            who.level().playLocalSound(who, выбрать(какое, голоса), SoundSource.NEUTRAL, громкость, 1.0F);
         }
      }
   }

   private static SoundEvent выбрать(String настроение, List<SoundEvent> голоса) {
      if (голоса.size() == 1) {
         return голоса.get(0);
      } else {
         Integer прошлый = ПРОШЛЫЙ.get(настроение);
         int взят = (int)(Math.random() * (голоса.size() - (прошлый == null ? 0 : 1)));
         if (прошлый != null && взят >= прошлый) {
            взят++;
         }

         ПРОШЛЫЙ.put(настроение, взят);
         return голоса.get(взят);
      }
   }
}
