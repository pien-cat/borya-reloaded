package net.donila.friend.place;

import net.donila.friend.port.ДанныеМира;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

public final class Book extends ДанныеМира {
   private static final String FILE = "mcfriend_\u043c\u0435\u0441\u0442\u0430";
   private static final ДанныеМира.Фабрика<Book> FACTORY = new ДанныеМира.Фабрика<>(Book::new, (tag, lookup) -> {
      Book book = new Book();
      book.load(tag);
      return book;
   }, DataFixTypes.SAVED_DATA_MAP_DATA);
   public static final long FRESH = 6000L;
   public static final int LIMIT = 2000;
   private final Map<BlockPos, Book.Note> notes = new HashMap<>();
   private long tidied = Long.MIN_VALUE;
   private static final long TIDY_EVERY = 20L;

   public static Book of(ServerLevel level) {
      return ДанныеМира.данные(level, FACTORY, "mcfriend_\u043c\u0435\u0441\u0442\u0430");
   }

   @Override
   public CompoundTag save(CompoundTag tag, Provider lookup) {
      this.save(tag);
      return tag;
   }

   public void own(BlockPos where, Book.Whose whose) {
      if (whose == Book.Whose.UNKNOWN) {
         Book.Note note = this.notes.get(where);
         if (note != null) {
            note.whose = Book.Whose.UNKNOWN;
            if (note.empty()) {
               this.notes.remove(where);
            }
         }
      } else {
         this.at(where).whose = whose;
         this.setDirty();
      }
   }

   public BlockPos nearestOwn(BlockPos from, double radius, Predicate<BlockPos> fits) {
      BlockPos best = null;
      double closest = radius * radius;

      for (Entry<BlockPos, Book.Note> one : this.notes.entrySet()) {
         if (one.getValue().whose == Book.Whose.OWN) {
            double away = one.getKey().distSqr(from);
            if (!(away > closest) && (fits == null || fits.test(one.getKey()))) {
               closest = away;
               best = one.getKey();
            }
         }
      }

      return best;
   }

   public Book.Whose whose(BlockPos where) {
      Book.Note note = this.notes.get(where);
      return note == null ? Book.Whose.UNKNOWN : note.whose;
   }

   public void looked(BlockPos where, Set<String> found, long now) {
      Book.Note note = this.at(where);
      note.lookedAt = now;
      note.found = found != null && !found.isEmpty() ? Set.copyOf(found) : Set.of();
      this.maybeTidy(now);
   }

   public long since(BlockPos where, long now) {
      Book.Note note = this.notes.get(where);
      return note != null && note.lookedAt >= 0L && now - note.lookedAt <= 6000L ? now - note.lookedAt : -1L;
   }

   public boolean found(BlockPos where, String mark, long now) {
      return this.since(where, now) < 0L ? false : this.notes.get(where).found.contains(mark);
   }

   public BlockPos nearest(BlockPos from, String mark, long now) {
      BlockPos best = null;
      double closest = Double.MAX_VALUE;

      for (Entry<BlockPos, Book.Note> one : this.notes.entrySet()) {
         if (one.getValue().found.contains(mark) && this.since(one.getKey(), now) >= 0L) {
            double away = one.getKey().distSqr(from);
            if (away < closest) {
               closest = away;
               best = one.getKey();
            }
         }
      }

      return best;
   }

   private void maybeTidy(long now) {
      if (this.notes.size() > 2000 || now - this.tidied >= 20L) {
         this.tidy(now);
      }
   }

   public void tidy(long now) {
      this.tidied = now;
      Iterator<Entry<BlockPos, Book.Note>> walk = this.notes.entrySet().iterator();
      int shortOnes = 0;

      while (walk.hasNext()) {
         Book.Note note = walk.next().getValue();
         if (note.lookedAt >= 0L && now - note.lookedAt > 6000L) {
            note.lookedAt = -1L;
            note.found = Set.of();
         }

         if (note.empty()) {
            walk.remove();
         } else if (note.lookedAt >= 0L) {
            shortOnes++;
         }
      }

      if (shortOnes > 2000) {
         this.notes
            .entrySet()
            .stream()
            .filter(one -> one.getValue().lookedAt >= 0L)
            .sorted((a, b) -> Long.compare(a.getValue().lookedAt, b.getValue().lookedAt))
            .limit(shortOnes - 2000)
            .toList()
            .forEach(one -> {
               one.getValue().lookedAt = -1L;
               one.getValue().found = Set.of();
               if (one.getValue().empty()) {
                  this.notes.remove(one.getKey());
               }
            });
      }
   }

   public int size() {
      return this.notes.size();
   }

   public void save(CompoundTag tag) {
      ListTag list = new ListTag();

      for (Entry<BlockPos, Book.Note> one : this.notes.entrySet()) {
         if (one.getValue().whose != Book.Whose.UNKNOWN) {
            CompoundTag note = new CompoundTag();
            note.putInt("\u0445", one.getKey().getX());
            note.putInt("\u0443", one.getKey().getY());
            note.putInt("\u0437", one.getKey().getZ());
            note.putString("\u0447\u044c\u0451", one.getValue().whose.name());
            list.add(note);
         }
      }

      tag.put("\u041c\u0435\u0441\u0442\u0430", list);
   }

   public void load(CompoundTag tag) {
      this.notes.clear();
      ListTag list = tag.getListOrEmpty("\u041c\u0435\u0441\u0442\u0430");

      for (int i = 0; i < list.size(); i++) {
         CompoundTag note = list.getCompoundOrEmpty(i);

         Book.Whose whose;
         try {
            whose = Book.Whose.valueOf(note.getStringOr("\u0447\u044c\u0451", ""));
         } catch (IllegalArgumentException var7) {
            continue;
         }

         this.at(new BlockPos(note.getIntOr("\u0445", 0), note.getIntOr("\u0443", 0), note.getIntOr("\u0437", 0))).whose = whose;
      }
   }

   private Book.Note at(BlockPos where) {
      return this.notes.computeIfAbsent(where.immutable(), any -> new Book.Note());
   }

   public String say(BlockPos where, long now) {
      Book.Note note = this.notes.get(where);
      if (note == null) {
         return "\u043d\u0438\u0447\u0435\u0433\u043e \u043d\u0435 \u0437\u043d\u0430\u044e";
      } else {
         StringBuilder out = new StringBuilder();

         out.append(switch (note.whose) {
            case OWN -> "\u0442\u0432\u043e\u0439";
            case FOREIGN -> "\u0447\u0443\u0436\u043e\u0439";
            case UNKNOWN -> "\u0447\u0435\u0439 \u2014 \u043d\u0435 \u0437\u043d\u0430\u044e";
         });
         long since = this.since(where, now);
         if (since < 0L) {
            return out.append(", \u043d\u0435 \u0437\u0430\u0433\u043b\u044f\u0434\u044b\u0432\u0430\u043b").toString();
         } else {
            out.append(", \u0437\u0430\u0433\u043b\u044f\u0434\u044b\u0432\u0430\u043b ").append(since / 20L).append(" \u0441 \u043d\u0430\u0437\u0430\u0434");
            if (!note.found.isEmpty()) {
               out.append(", \u0432\u0438\u0434\u0435\u043b: ").append(String.join(", ", new HashSet<>(note.found)));
            } else {
               out.append(", \u043f\u0443\u0441\u0442\u043e");
            }

            return out.toString();
         }
      }
   }

   private static final class Note {
      Book.Whose whose = Book.Whose.UNKNOWN;
      long lookedAt = -1L;
      Set<String> found = Set.of();

      boolean empty() {
         return this.whose == Book.Whose.UNKNOWN && this.lookedAt < 0L;
      }
   }

   public static enum Whose {
      OWN,
      FOREIGN,
      UNKNOWN;
   }
}
