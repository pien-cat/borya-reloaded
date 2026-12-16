package net.donila.friend.diary;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

public final class Diary {
   public static final long СУТКИ = 24000L;
   private static final Map<String, Diary.Класс> КЛАССЫ = new ConcurrentHashMap<>();
   private Supplier<Diary.Обстановка> обстановка = () -> Diary.Обстановка.НЕ_ЗНАЕМ;
   private final Deque<Diary.Entry> entries = new ArrayDeque<>();
   private long nextId = 1L;
   private final Trifles мелочи = new Trifles();
   private Diary.Обстановка обстановкаМелочей = Diary.Обстановка.НЕ_ЗНАЕМ;

   public static void класс(String what, Diary.Класс класс) {
      КЛАССЫ.put(what, класс);
   }

   public static Diary.Класс классСобытия(String what) {
      return КЛАССЫ.getOrDefault(what, Diary.Класс.ПРОЧЕЕ);
   }

   public static long life(String what) {
      return классСобытия(what).срок;
   }

   public void обстановка(Supplier<Diary.Обстановка> откуда) {
      this.обстановка = откуда;
   }

   private Diary.Обстановка сейчас() {
      try {
         Diary.Обстановка о = this.обстановка.get();
         return о == null ? Diary.Обстановка.НЕ_ЗНАЕМ : о;
      } catch (RuntimeException var2) {
         return Diary.Обстановка.НЕ_ЗНАЕМ;
      }
   }

   public void write(long now, String what, String detail, String thing, int count, String chapter) {
      this.write(now, what, detail, thing, count, chapter, "");
   }

   public void write(long now, String what, String detail, String thing, int count, String chapter, String why) {
      this.write(now, what, detail, thing, count, chapter, why, "");
   }

   public void write(long now, String what, String detail, String thing, int count, String chapter, String why, String whom) {
      this.сводка();
      Diary.Обстановка о = this.сейчас();
      this.entries
         .addLast(
            new Diary.Entry(
               this.nextId++,
               now,
               what,
               detail == null ? "" : detail,
               thing == null ? "" : thing,
               Math.max(1, count),
               chapter == null ? "" : chapter,
               why == null ? "" : why,
               whom == null ? "" : whom,
               о.где(),
               о.когда()
            )
         );
      this.forget(now);
   }

   public void write(long now, String what, String detail, String thing, String chapter) {
      this.write(now, what, detail, thing, 1, chapter);
   }

   public void мелочь(long now, String что, String про, String глава) {
      if (this.мелочи.начало() >= 0L && now - this.мелочи.начало() >= 6000L) {
         this.сводка();
      }

      if (this.мелочи.начало() < 0L) {
         this.обстановкаМелочей = this.сейчас();
      }

      this.мелочи.тик(now, что, про, глава);
   }

   public void сводка() {
      long начало = this.мелочи.начало();
      String глава = this.мелочи.глава();
      String строка = this.мелочи.сжать();
      if (строка != null) {
         this.entries
            .addLast(
               new Diary.Entry(
                  this.nextId++,
                  начало,
                  "\u043c\u0435\u043b\u043e\u0447\u0438",
                  строка,
                  "",
                  1,
                  глава,
                  "",
                  "",
                  this.обстановкаМелочей.где(),
                  this.обстановкаМелочей.когда()
               )
            );
      }
   }

   public boolean drop(long id) {
      return this.entries.removeIf(entry -> entry.id() == id);
   }

   public boolean happened(long now, String what, long within) {
      return this.times(now, what, within) > 0;
   }

   public boolean happened(long now, String what, long within, Predicate<Diary.Entry> fits) {
      return this.times(now, what, within, fits) > 0;
   }

   public int times(long now, String what, long within) {
      return this.times(now, what, within, entry -> true);
   }

   public int times(long now, String what, long within, Predicate<Diary.Entry> fits) {
      if (within > life(what)) {
         throw new IllegalArgumentException(
            "\u0441\u043f\u0440\u043e\u0441\u0438\u043b\u0438 \u043f\u0440\u043e \u00ab"
               + what
               + "\u00bb \u0437\u0430 "
               + within
               + " \u0442\u0438\u043a\u043e\u0432, \u0430 \u0436\u0443\u0440\u043d\u0430\u043b \u043f\u043e\u043c\u043d\u0438\u0442 \u0435\u0433\u043e "
               + life(what)
               + ". \u041e\u0442\u0432\u0435\u0442 \u0431\u044b\u043b \u0431\u044b \u0432\u0440\u0430\u043d\u044c\u0451\u043c \u2014 \u0443\u0434\u043b\u0438\u043d\u0438 \u043f\u0430\u043c\u044f\u0442\u044c \u0441\u043e\u0431\u044b\u0442\u0438\u044f"
         );
      } else {
         long since = now - within;
         int count = 0;

         for (Diary.Entry entry : this.entries) {
            if (entry.when() >= since && entry.what().equals(what) && fits.test(entry)) {
               count++;
            }
         }

         return count;
      }
   }

   public int amount(long now, String what, long within) {
      long since = now - within;
      int sum = 0;

      for (Diary.Entry entry : this.entries) {
         if (entry.when() >= since && entry.what().equals(what)) {
            sum += entry.count();
         }
      }

      return sum;
   }

   public Diary.Entry last(String what) {
      Diary.Entry found = null;

      for (Diary.Entry entry : this.entries) {
         if (entry.what().equals(what)) {
            found = entry;
         }
      }

      return found;
   }

   public List<Diary.Entry> all(long now) {
      this.forget(now);
      List<Diary.Entry> out = new ArrayList<>(this.entries);
      Collections.reverse(out);
      return out;
   }

   public void forget(long now) {
      this.entries.removeIf(entry -> now - entry.when() > life(entry.what()));
   }

   public boolean isEmpty() {
      return this.entries.isEmpty();
   }

   public void save(CompoundTag tag) {
      if (!this.entries.isEmpty()) {
         ListTag list = new ListTag();

         for (Diary.Entry entry : this.entries) {
            CompoundTag one = new CompoundTag();
            one.putLong("\u043d\u043e\u043c\u0435\u0440", entry.id());
            one.putLong("\u043a\u043e\u0433\u0434\u0430", entry.when());
            one.putString("\u0447\u0442\u043e", entry.what());
            if (!entry.detail().isEmpty()) {
               one.putString("\u0441", entry.detail());
            }

            if (!entry.thing().isEmpty()) {
               one.putString("\u0432\u0435\u0449\u044c", entry.thing());
            }

            if (entry.count() > 1) {
               one.putInt("\u0441\u043a\u043e\u043b\u044c\u043a\u043e", entry.count());
            }

            if (!entry.chapter().isEmpty()) {
               one.putString("\u0434\u0435\u043b\u043e", entry.chapter());
            }

            if (!entry.why().isEmpty()) {
               one.putString("\u043f\u043e\u0447\u0435\u043c\u0443", entry.why());
            }

            if (!entry.whom().isEmpty()) {
               one.putString("\u043a\u043e\u043c\u0443", entry.whom());
            }

            if (!entry.place().isEmpty()) {
               one.putString("\u0433\u0434\u0435", entry.place());
            }

            if (!entry.daytime().isEmpty()) {
               one.putString("\u043a\u043e\u0433\u0434\u0430", entry.daytime());
            }

            list.add(one);
         }

         tag.put("\u0416\u0443\u0440\u043d\u0430\u043b", list);
      }
   }

   public void load(CompoundTag tag) {
      this.entries.clear();
      if (tag.contains("\u0416\u0443\u0440\u043d\u0430\u043b")) {
         ListTag list = tag.getListOrEmpty("\u0416\u0443\u0440\u043d\u0430\u043b");

         for (int i = 0; i < list.size(); i++) {
            CompoundTag one = list.getCompoundOrEmpty(i);
            long id = one.getLongOr("\u043d\u043e\u043c\u0435\u0440", 0L);
            this.entries
               .addLast(
                  new Diary.Entry(
                     id,
                     one.getLongOr("\u043a\u043e\u0433\u0434\u0430", 0L),
                     one.getStringOr("\u0447\u0442\u043e", ""),
                     one.getStringOr("\u0441", ""),
                     one.getStringOr("\u0432\u0435\u0449\u044c", ""),
                     Math.max(1, one.getIntOr("\u0441\u043a\u043e\u043b\u044c\u043a\u043e", 0)),
                     one.getStringOr("\u0434\u0435\u043b\u043e", ""),
                     one.getStringOr("\u043f\u043e\u0447\u0435\u043c\u0443", ""),
                     one.getStringOr("\u043a\u043e\u043c\u0443", ""),
                     one.getStringOr("\u0433\u0434\u0435", ""),
                     one.getStringOr("\u043a\u043e\u0433\u0434\u0430", "")
                  )
               );
            if (id >= this.nextId) {
               this.nextId = id + 1L;
            }
         }
      }
   }

   static {
      КЛАССЫ.put("\u043c\u0435\u043b\u043e\u0447\u0438", Diary.Класс.ВПЕЧАТЛЕНИЯ);
   }

   public record Entry(
      long id, long when, String what, String detail, String thing, int count, String chapter, String why, String whom, String place, String daytime
   ) {
   }

   public static enum Класс {
      ПРОЧЕЕ("\u043f\u0440\u043e\u0447\u0435\u0435", 24000L),
      ТЫ_И_ОН("\u0442\u044b \u0438 \u043e\u043d", 24000L),
      ВПЕЧАТЛЕНИЯ("\u0432\u043f\u0435\u0447\u0430\u0442\u043b\u0435\u043d\u0438\u044f", 24000L),
      ОПАСНОСТЬ("\u043e\u043f\u0430\u0441\u043d\u043e\u0441\u0442\u044c", 24000L);

      public final String имя;
      public final long срок;

      private Класс(String имя, long срок) {
         if (срок > 24000L) {
            throw new IllegalArgumentException(
               "\u00ab"
                  + имя
                  + "\u00bb \u043f\u043e\u043c\u043d\u0438\u0442 \u0434\u043e\u043b\u044c\u0448\u0435 \u0441\u0443\u0442\u043e\u043a, \u0430 \u043c\u043e\u0436\u043d\u043e \u043d\u0435 \u0431\u043e\u043b\u044c\u0448\u0435 \u043e\u0434\u043d\u043e\u0433\u043e \u0434\u043d\u044f"
            );
         } else {
            this.имя = имя;
            this.срок = срок;
         }
      }
   }

   public record Обстановка(String где, String когда) {
      public static final Diary.Обстановка НЕ_ЗНАЕМ = new Diary.Обстановка("", "");
   }
}
