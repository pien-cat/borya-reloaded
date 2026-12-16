package net.donila.friend.nodes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.task.Task;

public final class Tree {
   final String name;
   final int rank;
   final String source;
   final Tree.Sheet main;

   public static Tree.Builder builder(String name, int rank, String source) {
      return new Tree.Builder(name, rank, source);
   }

   private Tree(String name, int rank, String source, Tree.Sheet main) {
      this.name = name;
      this.rank = rank;
      this.source = source;
      this.main = main;
   }

   private record Arrow(int from, String answer, int to) {
   }

   public static final class Builder {
      private final String name;
      private final int rank;
      private final String source;
      private final Map<String, Tree.Sheet> sheets = new LinkedHashMap<>();

      private Builder(String name, int rank, String source) {
         this.name = name;
         this.rank = rank;
         this.source = source;
      }

      public Tree.Sheet sheet(String name) {
         Tree.Sheet sheet = new Tree.Sheet(name);
         if (this.sheets.putIfAbsent(name, sheet) != null) {
            throw new IllegalStateException(
               "\u0434\u0435\u043b\u043e \u00ab"
                  + this.name
                  + "\u00bb: \u043b\u0438\u0441\u0442 \u00ab"
                  + name
                  + "\u00bb \u0437\u0430\u043f\u0438\u0441\u0430\u043d \u0434\u0432\u0430\u0436\u0434\u044b"
            );
         } else {
            return sheet;
         }
      }

      public Task build() {
         if (this.sheets.isEmpty()) {
            throw new IllegalStateException(
               "\u0434\u0435\u043b\u043e \u00ab" + this.name + "\u00bb: \u043d\u0438 \u043e\u0434\u043d\u043e\u0433\u043e \u043b\u0438\u0441\u0442\u0430"
            );
         } else {
            for (Tree.Sheet sheet : this.sheets.values()) {
               for (Tree.Arrow arrow : sheet.arrows) {
                  Tree.Node from = sheet.nodes.get(arrow.from());
                  Tree.Node to = sheet.nodes.get(arrow.to());
                  if (from == null || to == null) {
                     throw new IllegalStateException(
                        "\u043b\u0438\u0441\u0442 \u00ab"
                           + sheet.name
                           + "\u00bb: \u0441\u0442\u0440\u0435\u043b\u043a\u0430 "
                           + arrow.from()
                           + " \u2192 "
                           + arrow.to()
                           + " \u0432\u0435\u0434\u0451\u0442 \u043c\u0438\u043c\u043e \u043d\u043e\u0434"
                     );
                  }

                  if (from.on.putIfAbsent(arrow.answer(), to) != null) {
                     throw new IllegalStateException(
                        from.where() + ": \u0434\u0432\u0435 \u0441\u0442\u0440\u0435\u043b\u043a\u0438 \u00ab" + arrow.answer() + "\u00bb"
                     );
                  }
               }

               for (Tree.Node node : sheet.nodes.values()) {
                  if (node.kind == Tree.Kind.CALL) {
                     node.target = this.sheets.get(node.call);
                     if (node.target == null) {
                        throw new IllegalStateException(
                           node.where()
                              + ": \u0437\u043e\u0432\u0451\u0442 \u043b\u0438\u0441\u0442 \u00ab"
                              + node.call
                              + "\u00bb, \u0430 \u0435\u0433\u043e \u043d\u0435\u0442"
                        );
                     }
                  }

                  boolean ends = node.kind == Tree.Kind.END || node.kind == Tree.Kind.ANSWER;
                  if (ends != node.on.isEmpty()) {
                     throw new IllegalStateException(
                        node.where()
                           + (
                              ends
                                 ? ": \u0438\u0437 \u043a\u043e\u043d\u0446\u0430 \u0432\u044b\u0445\u043e\u0434\u0438\u0442 \u0441\u0442\u0440\u0435\u043b\u043a\u0430"
                                 : ": \u0438\u0437 \u043d\u043e\u0434\u044b \u043d\u0438\u043a\u0443\u0434\u0430 \u043d\u0435 \u0438\u0434\u0451\u0442"
                           )
                     );
                  }
               }
            }

            Tree.Sheet main = this.sheets.values().iterator().next();
            if (main.start != null && main.start.kind == Tree.Kind.TASK) {
               return new TreeTask(new Tree(this.name, this.rank, this.source, main));
            } else {
               throw new IllegalStateException(
                  "\u0434\u0435\u043b\u043e \u00ab"
                     + this.name
                     + "\u00bb: \u0433\u043b\u0430\u0432\u043d\u044b\u0439 \u043b\u0438\u0441\u0442 \u043d\u0430\u0447\u0438\u043d\u0430\u0435\u0442\u0441\u044f \u043d\u0435 \u0441 \u00ab\u0434\u0435\u043b\u043e\u00bb"
               );
            }
         }
      }
   }

   static enum Kind {
      TASK,
      TAKE,
      ASK,
      ACT,
      END,
      ANSWER,
      CALL;
   }

   static final class Node {
      final Tree.Sheet sheet;
      final int id;
      final String text;
      final Tree.Kind kind;
      Question question;
      Action action;
      String answer;
      String call;
      Tree.Sheet target;
      final Map<String, Tree.Node> on = new LinkedHashMap<>();

      Node(Tree.Sheet sheet, int id, String text, Tree.Kind kind) {
         this.sheet = sheet;
         this.id = id;
         this.text = text;
         this.kind = kind;
      }

      String where() {
         return "\u043b\u0438\u0441\u0442 \u00ab" + this.sheet.name + "\u00bb, \u043d\u043e\u0434\u0430 " + this.id + " (\u00ab" + this.text + "\u00bb)";
      }
   }

   public static final class Sheet {
      final String name;
      final Map<Integer, Tree.Node> nodes = new LinkedHashMap<>();
      private final List<Tree.Arrow> arrows = new ArrayList<>();
      Tree.Node start;

      private Sheet(String name) {
         this.name = name;
      }

      private Tree.Node add(int id, String text, Tree.Kind kind) {
         Tree.Node node = new Tree.Node(this, id, text, kind);
         if (this.nodes.putIfAbsent(id, node) != null) {
            throw new IllegalStateException(
               "\u043b\u0438\u0441\u0442 \u00ab"
                  + this.name
                  + "\u00bb: \u043d\u043e\u0434\u0430 "
                  + id
                  + " \u0437\u0430\u043f\u0438\u0441\u0430\u043d\u0430 \u0434\u0432\u0430\u0436\u0434\u044b"
            );
         } else {
            if (this.start == null) {
               this.start = node;
            }

            return node;
         }
      }

      public void task(int id, String text) {
         this.add(id, text, Tree.Kind.TASK);
      }

      public void take(int id, String text) {
         this.add(id, text, Tree.Kind.TAKE);
      }

      public void ask(int id, String text, Question question) {
         this.add(id, text, Tree.Kind.ASK).question = question;
      }

      public void act(int id, String text, Action action) {
         this.add(id, text, Tree.Kind.ACT).action = action;
      }

      public void end(int id, String text) {
         this.add(id, text, Tree.Kind.END);
      }

      public void answer(int id, String text, String answer) {
         this.add(id, text, Tree.Kind.ANSWER).answer = answer;
      }

      public void call(int id, String text, String sheet) {
         this.add(id, text, Tree.Kind.CALL).call = sheet;
      }

      public void arrow(int from, int to) {
         this.arrows.add(new Tree.Arrow(from, "", to));
      }

      public void arrow(int from, String answer, int to) {
         this.arrows.add(new Tree.Arrow(from, answer, to));
      }
   }
}
