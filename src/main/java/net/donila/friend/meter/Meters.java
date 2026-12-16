package net.donila.friend.meter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.nodes.built.Belts;
import net.minecraft.nbt.CompoundTag;

public final class Meters {
   public static final String СЫТОСТЬ = "\u0441\u044b\u0442\u043e\u0441\u0442\u044c";
   public static final String ОТНОШЕНИЯ = "\u043e\u0442\u043d\u043e\u0448\u0435\u043d\u0438\u044f";
   public static final String ВНИМАНИЕ = "\u0436\u0435\u043b\u0430\u043d\u0438\u0435 \u0432\u043d\u0438\u043c\u0430\u043d\u0438\u044f";
   public static final String ЭНЕРГИЯ = "\u044d\u043d\u0435\u0440\u0433\u0438\u044f";
   private final Map<String, Meter> all = new LinkedHashMap<>();
   private final Map<String, Integer> wasLevel = new LinkedHashMap<>();

   private Meters() {
   }

   public static Meters forBorya(double satietyPerMinute, double attentionPerMinute) {
      return forBorya(satietyPerMinute, attentionPerMinute, 0.0);
   }

   public static Meters forBorya(double satietyPerMinute, double attentionPerMinute, double energyPerMinute) {
      Meters meters = new Meters();
      meters.add(
         new Meter("\u0441\u044b\u0442\u043e\u0441\u0442\u044c", 0.0, 10.0, 10.0, satietyPerMinute, Belts.of("\u0441\u044b\u0442\u043e\u0441\u0442\u044c"))
      );
      meters.add(
         new Meter(
            "\u043e\u0442\u043d\u043e\u0448\u0435\u043d\u0438\u044f", 0.0, 10.0, 5.0, 0.0, Belts.of("\u043e\u0442\u043d\u043e\u0448\u0435\u043d\u0438\u044f")
         )
      );
      meters.add(
         new Meter(
            "\u0436\u0435\u043b\u0430\u043d\u0438\u0435 \u0432\u043d\u0438\u043c\u0430\u043d\u0438\u044f",
            0.0,
            10.0,
            0.0,
            -attentionPerMinute,
            Belts.of("\u0436\u0435\u043b\u0430\u043d\u0438\u0435 \u0432\u043d\u0438\u043c\u0430\u043d\u0438\u044f")
         )
      );
      meters.add(new Meter("\u044d\u043d\u0435\u0440\u0433\u0438\u044f", 0.0, 10.0, 10.0, energyPerMinute, 1.0, 3.0, 5.0));
      return meters;
   }

   public void add(Meter meter) {
      this.all.put(meter.name(), meter);
      this.wasLevel.put(meter.name(), meter.level());
   }

   public Meter get(String name) {
      return this.all.get(name);
   }

   public double value(String name) {
      Meter meter = this.all.get(name);
      return meter == null ? 0.0 : meter.value();
   }

   public int level(String name) {
      Meter meter = this.all.get(name);
      return meter == null ? -1 : meter.level();
   }

   public boolean set(String name, double to) {
      Meter meter = this.all.get(name);
      if (meter == null) {
         return false;
      } else {
         meter.set(to);
         this.wasLevel.put(name, meter.level());
         return true;
      }
   }

   public Collection<Meter> all() {
      return this.all.values();
   }

   public List<Meters.Change> tick() {
      List<Meters.Change> changes = null;

      for (Meter meter : this.all.values()) {
         meter.drain();
         int now = meter.level();
         int was = this.wasLevel.getOrDefault(meter.name(), now);
         if (now != was) {
            this.wasLevel.put(meter.name(), now);
            if (changes == null) {
               changes = new ArrayList<>(2);
            }

            changes.add(new Meters.Change(meter, was, now));
         }
      }

      return changes == null ? List.of() : changes;
   }

   public void save(CompoundTag tag) {
      CompoundTag mine = new CompoundTag();

      for (Meter meter : this.all.values()) {
         mine.putDouble(meter.name(), meter.value());
      }

      tag.put("\u041f\u043e\u043a\u0430\u0437\u0430\u0442\u0435\u043b\u0438", mine);
   }

   public void load(CompoundTag tag) {
      if (tag.contains("\u041f\u043e\u043a\u0430\u0437\u0430\u0442\u0435\u043b\u0438")) {
         CompoundTag mine = tag.getCompoundOrEmpty("\u041f\u043e\u043a\u0430\u0437\u0430\u0442\u0435\u043b\u0438");

         for (Meter meter : this.all.values()) {
            if (mine.contains(meter.name())) {
               meter.set(mine.getDoubleOr(meter.name(), 0.0));
            }

            this.wasLevel.put(meter.name(), meter.level());
         }
      }
   }

   public record Change(Meter meter, int from, int to) {
      public boolean down() {
         return this.to < this.from;
      }
   }
}
