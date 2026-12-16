package net.donila.friend.nodes;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;

public final class TreeTask implements Task {
   static final int STEP_LIMIT = 256;
   private final Tree tree;
   private final Run run = new Run();
   private Tree.Node at;
   private boolean started;
   private final Deque<Tree.Node> calls = new ArrayDeque<>();
   private final Deque<Tree.Node> entryCalls = new ArrayDeque<>();
   private Tree.Node finished;

   TreeTask(Tree tree) {
      this.tree = tree;
   }

   @Override
   public String name() {
      return this.tree.name;
   }

   @Override
   public int rank() {
      return this.tree.rank;
   }

   @Override
   public String doing() {
      if (this.at == null) {
         return "";
      } else {
         if (this.at.kind == Tree.Kind.ACT && this.started) {
            String doing = this.at.action.doing();
            if (!doing.isEmpty()) {
               return doing;
            }
         }

         return this.at.text;
      }
   }

   @Override
   public boolean claims(BoryaEntity who) {
      this.run.bind(who);
      return this.run.level == null ? false : this.entry() != null;
   }

   @Override
   public void begin(BoryaEntity who) {
      this.run.bind(who);
      this.run.forget();
      this.at = null;
      this.started = false;
      this.finished = null;
      this.calls.clear();
      Tree.Node first = this.entry();
      if (first == null) {
         this.finished = this.tree.main.start;
      } else {
         this.calls.addAll(this.entryCalls);
         this.at = first;
      }
   }

   @Override
   public void tick(BoryaEntity who) {
      this.run.bind(who);
      if (this.at != null && this.finished == null) {
         this.walk();
         if (this.finished == null && this.at != null && this.started && !this.at.action.gazes() && this.run.lookAt != null && this.run.lookAt.isAlive()) {
            Gaze.глазами(who, this.run.lookAt);
         }
      }
   }

   @Override
   public boolean done(BoryaEntity who) {
      this.run.bind(who);
      if (this.finished != null) {
         if (this.finished.kind == Tree.Kind.END) {
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u00ab{}\u00bb \u2014 \u0434\u043e\u0448\u0451\u043b \u0434\u043e \u00ab{}\u00bb (\u043d\u043e\u0434\u0430 {})",
                  new Object[]{this.tree.name, this.finished.text, this.finished.id}
               );
         }

         return true;
      } else {
         return this.at == null || this.run.level == null;
      }
   }

   @Override
   public void end(BoryaEntity who) {
      this.run.bind(who);
      if (this.at != null && this.at.kind == Tree.Kind.ACT && this.started) {
         try {
            this.at.action.stop(this.run);
         } catch (RuntimeException var3) {
            throw new IllegalStateException(
               this.at.where()
                  + ": \u043d\u0435 \u0443\u0431\u0440\u0430\u043b\u043e\u0441\u044c \u0437\u0430 \u0434\u0435\u0439\u0441\u0442\u0432\u0438\u0435\u043c",
               var3
            );
         }
      }

      Gaze.отпустить(who, this.run.lookAt);
      this.at = null;
      this.started = false;
      this.finished = null;
      this.calls.clear();
      this.run.forget();
   }

   private Tree.Node entry() {
      this.entryCalls.clear();
      Tree.Node node = this.tree.main.start;

      for (int steps = 0; steps <= 256; steps++) {
         switch (node.kind) {
            case TASK:
            case TAKE:
               node = this.follow(node, "");
               break;
            case ASK:
               node = this.follow(node, this.ask(node));
               break;
            case CALL:
               this.entryCalls.push(node);
               node = node.target.start;
               break;
            case ANSWER:
               if (this.entryCalls.isEmpty()) {
                  throw new IllegalStateException(
                     node.where()
                        + ": \u00ab\u043e\u0442\u0432\u0435\u0442\u00bb \u0431\u0435\u0437 \u0437\u043e\u0432\u0430 \u2014 \u0432\u043e\u0437\u0432\u0440\u0430\u0449\u0430\u0442\u044c\u0441\u044f \u043d\u0435\u043a\u0443\u0434\u0430"
                  );
               }

               node = this.follow(this.entryCalls.pop(), node.answer);
               break;
            case ACT:
               return node;
            case END:
               return null;
         }
      }

      throw new IllegalStateException(
         node.where()
            + ": \u0434\u043e \u043f\u0435\u0440\u0432\u043e\u0433\u043e \u0434\u0435\u0439\u0441\u0442\u0432\u0438\u044f \u0431\u043e\u043b\u044c\u0448\u0435 256 \u043d\u043e\u0434 \u043f\u043e\u0434\u0440\u044f\u0434 \u2014 \u043a\u043e\u043b\u044c\u0446\u043e \u043e\u0434\u043d\u0438\u043c\u0438 \u0432\u043e\u043f\u0440\u043e\u0441\u0430\u043c\u0438"
      );
   }

   private void walk() {
      Set<Tree.Node> startedNow = null;

      for (int steps = 0; steps <= 256; steps++) {
         Tree.Node node = this.at;
         switch (node.kind) {
            case TASK:
            case TAKE:
               this.at = this.follow(node, "");
               break;
            case ASK:
               this.at = this.follow(node, this.ask(node));
               break;
            case CALL:
               this.calls.push(node);
               this.at = node.target.start;
               break;
            case ANSWER:
               if (this.calls.isEmpty()) {
                  throw new IllegalStateException(
                     node.where()
                        + ": \u00ab\u043e\u0442\u0432\u0435\u0442\u00bb \u0431\u0435\u0437 \u0437\u043e\u0432\u0430 \u2014 \u0432\u043e\u0437\u0432\u0440\u0430\u0449\u0430\u0442\u044c\u0441\u044f \u043d\u0435\u043a\u0443\u0434\u0430"
                  );
               }

               this.at = this.follow(this.calls.pop(), node.answer);
               break;
            case ACT:
               Step step;
               if (!this.started) {
                  if (startedNow == null) {
                     startedNow = new HashSet<>();
                  }

                  if (!startedNow.add(node)) {
                     return;
                  }

                  this.started = true;
                  step = this.act(node, true);
               } else {
                  step = this.act(node, false);
               }

               if (step.running()) {
                  return;
               }

               this.started = false;
               this.at = this.follow(node, step.outcome());
               break;
            case END:
               this.finished = node;
               return;
         }
      }

      throw new IllegalStateException(
         this.at.where()
            + ": \u0437\u0430 \u043e\u0434\u0438\u043d \u0442\u0438\u043a \u0431\u043e\u043b\u044c\u0448\u0435 256 \u043d\u043e\u0434 \u2014 \u043a\u043e\u043b\u044c\u0446\u043e, \u0432 \u043a\u043e\u0442\u043e\u0440\u043e\u043c \u043d\u0435\u0447\u0435\u0433\u043e \u0436\u0434\u0430\u0442\u044c"
      );
   }

   private String ask(Tree.Node node) {
      try {
         return node.question.ask(this.run);
      } catch (RuntimeException var3) {
         throw new IllegalStateException(node.where() + ": \u0432\u043e\u043f\u0440\u043e\u0441 \u0443\u043f\u0430\u043b", var3);
      }
   }

   private Step act(Tree.Node node, boolean first) {
      try {
         return first ? node.action.start(this.run) : node.action.tick(this.run);
      } catch (RuntimeException var4) {
         throw new IllegalStateException(node.where() + ": \u0434\u0435\u0439\u0441\u0442\u0432\u0438\u0435 \u0443\u043f\u0430\u043b\u043e", var4);
      }
   }

   private Tree.Node follow(Tree.Node node, String answer) {
      Tree.Node next = node.on.get(answer);
      if (next == null) {
         throw new IllegalStateException(
            node.where()
               + ": \u043e\u0442\u0432\u0435\u0442 \u00ab"
               + answer
               + "\u00bb, \u0430 \u0441\u0442\u0440\u0435\u043b\u043a\u0438 \u0441 \u0442\u0430\u043a\u0438\u043c \u043e\u0442\u0432\u0435\u0442\u043e\u043c \u043d\u0435\u0442. \u0421\u0442\u0440\u0435\u043b\u043a\u0438: "
               + String.join(", ", node.on.keySet())
         );
      } else {
         return next;
      }
   }
}
