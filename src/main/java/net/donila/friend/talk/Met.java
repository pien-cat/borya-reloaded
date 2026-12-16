package net.donila.friend.talk;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;

public final class Met {
   private final Map<Identifier, Integer> сколько = new LinkedHashMap<>();
   private final Set<String> сказаноРаз = new HashSet<>();
   private final Map<Identifier, Set<String>> колода = new LinkedHashMap<>();
   private final Map<Identifier, String> прошлая = new LinkedHashMap<>();
   private boolean молчит;

   public Set<String> колода(Identifier вид) {
      return this.колода.computeIfAbsent(вид, любой -> new HashSet<>());
   }

   public String прошлая(Identifier вид) {
      return this.прошлая.get(вид);
   }

   public void молчит(boolean да) {
      this.молчит = да;
   }

   public void прошлая(Identifier вид, String текст) {
      if (!this.молчит) {
         this.прошлая.put(вид, текст);
      }
   }

   public int встреч(Identifier вид) {
      return this.сколько.getOrDefault(вид, 0);
   }

   public void встретил(Identifier вид) {
      if (!this.молчит) {
         this.сколько.merge(вид, 1, Integer::sum);
      }
   }

   public boolean сказанаРаз(Identifier вид, String текст) {
      return this.сказаноРаз.contains(ключ(вид, текст));
   }

   public void сказалРаз(Identifier вид, String текст) {
      if (!this.молчит) {
         this.сказаноРаз.add(ключ(вид, текст));
      }
   }

   public void забыть(Identifier вид) {
      this.сколько.remove(вид);
      this.сказаноРаз.removeIf(к -> к.startsWith(вид + "|"));
      this.колода.remove(вид);
      this.прошлая.remove(вид);
   }

   public Map<Identifier, Integer> снимок() {
      return new LinkedHashMap<>(this.сколько);
   }

   private static String ключ(Identifier вид, String текст) {
      return вид + "|" + текст;
   }

   public void save(CompoundTag tag) {
      CompoundTag встречи = new CompoundTag();

      for (Entry<Identifier, Integer> одна : this.сколько.entrySet()) {
         встречи.putInt(одна.getKey().toString(), одна.getValue());
      }

      ListTag раз = new ListTag();

      for (String к : this.сказаноРаз) {
         раз.add(StringTag.valueOf(к));
      }

      CompoundTag колоды = new CompoundTag();

      for (Entry<Identifier, Set<String>> одна : this.колода.entrySet()) {
         ListTag сказано = new ListTag();

         for (String текст : одна.getValue()) {
            сказано.add(StringTag.valueOf(текст));
         }

         колоды.put(одна.getKey().toString(), сказано);
      }

      CompoundTag последние = new CompoundTag();

      for (Entry<Identifier, String> одна : this.прошлая.entrySet()) {
         последние.putString(одна.getKey().toString(), одна.getValue());
      }

      CompoundTag всё = new CompoundTag();
      всё.put("\u0441\u043a\u043e\u043b\u044c\u043a\u043e", встречи);
      всё.put("\u043e\u0434\u0438\u043d \u0440\u0430\u0437", раз);
      всё.put("\u043a\u043e\u043b\u043e\u0434\u0430", колоды);
      всё.put("\u043f\u0440\u043e\u0448\u043b\u0430\u044f", последние);
      tag.put("\u0412\u0441\u0442\u0440\u0435\u0447\u0438", всё);
   }

   public void load(CompoundTag tag) {
      this.сколько.clear();
      this.сказаноРаз.clear();
      this.колода.clear();
      this.прошлая.clear();
      if (tag.contains("\u0412\u0441\u0442\u0440\u0435\u0447\u0438")) {
         CompoundTag всё = tag.getCompoundOrEmpty("\u0412\u0441\u0442\u0440\u0435\u0447\u0438");
         CompoundTag встречи = всё.getCompoundOrEmpty("\u0441\u043a\u043e\u043b\u044c\u043a\u043e");

         for (String вид : встречи.keySet()) {
            Identifier кто = Identifier.tryParse(вид);
            if (кто != null) {
               this.сколько.put(кто, встречи.getIntOr(вид, 0));
            }
         }

         ListTag раз = всё.getListOrEmpty("\u043e\u0434\u0438\u043d \u0440\u0430\u0437");

         for (int i = 0; i < раз.size(); i++) {
            this.сказаноРаз.add(раз.getStringOr(i, ""));
         }

         CompoundTag колоды = всё.getCompoundOrEmpty("\u043a\u043e\u043b\u043e\u0434\u0430");

         for (String видx : колоды.keySet()) {
            Identifier кто = Identifier.tryParse(видx);
            if (кто != null) {
               ListTag сказано = колоды.getListOrEmpty(видx);

               for (int i = 0; i < сказано.size(); i++) {
                  this.колода(кто).add(сказано.getStringOr(i, ""));
               }
            }
         }

         CompoundTag последние = всё.getCompoundOrEmpty("\u043f\u0440\u043e\u0448\u043b\u0430\u044f");

         for (String видxx : последние.keySet()) {
            Identifier кто = Identifier.tryParse(видxx);
            if (кто != null) {
               this.прошлая.put(кто, последние.getStringOr(видxx, ""));
            }
         }
      }
   }
}
