package net.donila.friend.move;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;

public record Route(List<Move> moves, boolean reached, int visited, boolean exhausted, int clipped) {
   public static final Route NONE = new Route(List.of(), false, 0, false, 0);

   public String why() {
      if (this.reached) {
         return "\u0434\u043e\u0448\u0451\u043b";
      } else if (this.clipped > 0) {
         return "\u0443\u043f\u0435\u0440\u0441\u044f \u0432 \u043f\u0440\u0435\u0434\u0435\u043b \u0440\u0430\u0437\u0431\u0435\u0433\u0430 ("
            + this.clipped
            + " \u043a\u043b\u0435\u0442\u043e\u043a \u0437\u0430 \u043a\u0440\u0430\u0435\u043c)";
      } else {
         return this.exhausted
            ? "\u043e\u0431\u0448\u0430\u0440\u0438\u043b \u0432\u0441\u0451 \u0434\u043e\u0441\u0442\u0438\u0436\u0438\u043c\u043e\u0435 \u2014 \u0434\u043e\u0440\u043e\u0433\u0438 \u043f\u0440\u0430\u0432\u0434\u0430 \u043d\u0435\u0442"
            : "\u043a\u043e\u043d\u0447\u0438\u043b\u0441\u044f \u043b\u0438\u043c\u0438\u0442 \u0440\u0430\u0431\u043e\u0442\u044b ("
               + this.visited
               + " \u043a\u043b\u0435\u0442\u043e\u043a)";
      }
   }

   public Route splice(Route tail, int from) {
      List<Move> together = new ArrayList<>(this.moves.size() + Math.max(0, tail.size() - from));
      together.addAll(this.moves);

      for (int i = from; i < tail.size(); i++) {
         together.add(tail.move(i));
      }

      return new Route(List.copyOf(together), tail.reached(), this.visited, this.exhausted, this.clipped);
   }

   public boolean isEmpty() {
      return this.moves.isEmpty();
   }

   public int size() {
      return this.moves.size();
   }

   public Move move(int index) {
      return this.moves.get(index);
   }

   public BlockPos target(int index) {
      return this.moves.get(index).to();
   }

   public List<BlockPos> positions() {
      List<BlockPos> points = new ArrayList<>(this.moves.size() + 1);
      if (!this.moves.isEmpty()) {
         points.add(this.moves.get(0).from());
      }

      for (Move move : this.moves) {
         points.add(move.to());
      }

      return points;
   }

   public double cost() {
      double total = 0.0;

      for (Move move : this.moves) {
         total += move.cost();
      }

      return total;
   }
}
