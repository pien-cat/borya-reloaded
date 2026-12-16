package net.donila.friend.debug;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

public final class JumpTest {
   private static final int COUNTDOWN = 80;
   private static final double MIN_RUNUP = 5.0;
   private static final int MAX_RUNUP_TICKS = 300;
   private static final int MAX_AIR_TICKS = 60;
   private static JumpTest active;
   private final ServerPlayer player;
   private WalkerEntity walker;
   private final BlockPos startPos;
   private final Vec3 start;
   private final Vec3 axis;
   private final double runup;
   private final float yaw;
   private final List<double[]> flight = new ArrayList<>();
   private final List<String> summary = new ArrayList<>();
   private int legIndex;
   private JumpTest.Phase phase;
   private int ticks;
   private Vec3 last;
   private Vec3 launchAt;
   private boolean airborne;
   private double launchSpeed;
   private double peak;

   private static boolean isWalker(JumpTest.Leg leg) {
      return leg == JumpTest.Leg.WALKER_WALK || leg == JumpTest.Leg.WALKER_RUN;
   }

   private JumpTest(ServerPlayer player, BlockPos startPos, BlockPos linePos) {
      this.player = player;
      this.startPos = startPos;
      this.start = Vec3.atBottomCenterOf(startPos);
      Vec3 line = Vec3.atBottomCenterOf(linePos);
      Vec3 flat = new Vec3(line.x - this.start.x, 0.0, line.z - this.start.z);
      this.runup = flat.length();
      this.axis = this.runup < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : flat.scale(1.0 / this.runup);
      this.yaw = (float)(Math.atan2(this.axis.z, this.axis.x) * (180.0 / Math.PI)) - 90.0F;
   }

   public static boolean running() {
      return active != null;
   }

   public static void start(ServerPlayer player, BlockPos from, BlockPos line) {
      JumpTest test = new JumpTest(player, from, line);
      if (test.runup < 5.0) {
         say(
            player,
            "\u0420\u0430\u0437\u0431\u0435\u0433 \u043a\u043e\u0440\u043e\u0442\u043a\u043e\u0432\u0430\u0442: \u043d\u0443\u0436\u043d\u043e \u0445\u043e\u0442\u044f \u0431\u044b 5 \u0431\u043b\u043e\u043a\u043e\u0432"
         );
      } else {
         active = test;
         McFriend.LOGGER
            .info(
               "=== \u0417\u0410\u041c\u0415\u0420 \u041f\u0420\u042b\u0416\u041a\u0410: \u0440\u0430\u0437\u0431\u0435\u0433 {} \u0431\u043b \u043e\u0442 {} \u0434\u043e \u0447\u0435\u0440\u0442\u044b {} ===",
               new Object[]{String.format("%.2f", test.runup), from.toShortString(), line.toShortString()}
            );
         McFriend.LOGGER
            .info(
               "\u0417\u0430 \u0447\u0435\u0440\u0442\u043e\u0439 \u043d\u0443\u0436\u0435\u043d \u0440\u043e\u0432\u043d\u044b\u0439 \u043f\u043e\u043b \u2014 \u043e\u043d \u043f\u0440\u0438\u0437\u0435\u043c\u043b\u0438\u0442\u0441\u044f \u0434\u0430\u043b\u044c\u0448\u0435 \u043d\u0435\u0451"
            );
         test.beginLeg(0);
      }
   }

   public static void stop() {
      if (active != null) {
         active.restoreWalker();
         active.release();
         active = null;
      }
   }

   public static void tickAll() {
      if (active != null) {
         active.tick();
      }
   }

   private LivingEntity subject() {
      return (LivingEntity)(isWalker(JumpTest.Leg.values()[this.legIndex]) ? this.walker : this.player);
   }

   private WalkerEntity findWalker() {
      List<WalkerEntity> near = this.player.level().getEntitiesOfClass(WalkerEntity.class, this.player.getBoundingBox().inflate(64.0));
      return near.isEmpty() ? null : near.get(0);
   }

   private void beginLeg(int index) {
      this.legIndex = index;
      this.phase = JumpTest.Phase.COUNTDOWN;
      this.ticks = 0;
      this.flight.clear();
      this.last = null;
      this.launchAt = null;
      this.airborne = false;
      this.peak = 0.0;
      JumpTest.Leg leg = JumpTest.Leg.values()[index];
      if (isWalker(leg)) {
         if (this.walker == null) {
            this.walker = this.findWalker();
         }

         if (this.walker == null) {
            say(
               this.player,
               "\u0425\u043e\u0434\u043e\u043a\u0430 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442 \u2014 \u043f\u0440\u043e\u043f\u0443\u0441\u043a\u0430\u044e \u0435\u0433\u043e \u043e\u0442\u0440\u0435\u0437\u043a\u0438"
            );
            this.summary.add(this.name() + ": \u0425\u043e\u0434\u043e\u043a \u043d\u0435 \u043d\u0430\u0439\u0434\u0435\u043d");
            this.nextLeg();
            return;
         }

         this.walker.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(leg == JumpTest.Leg.WALKER_RUN ? 0.27738461538461534 : 0.3163);
         this.walker.setSprinting(leg == JumpTest.Leg.WALKER_RUN);
         this.walker.stop();
         this.walker.snapTo(this.start.x, this.startPos.getY(), this.start.z, this.yaw, 0.0F);
         this.walker.setYBodyRot(this.yaw);
         this.walker.setDeltaMovement(Vec3.ZERO);
         this.player.connection.teleport(this.start.x - this.axis.x * 4.0, this.startPos.getY(), this.start.z - this.axis.z * 4.0, this.yaw, 0.0F);
      } else {
         if (this.walker != null) {
            this.walker.stop();
            this.walker.setSprinting(false);
            this.walker.snapTo(this.start.x - this.axis.x * 4.0, this.startPos.getY(), this.start.z - this.axis.z * 4.0, this.yaw, 0.0F);
            this.walker.setDeltaMovement(Vec3.ZERO);
         }

         this.player.connection.teleport(this.start.x, this.startPos.getY(), this.start.z, this.yaw, 0.0F);
         this.player.setDeltaMovement(Vec3.ZERO);
      }

      say(
         this.player,
         this.name()
            + " \u2014 \u043f\u0440\u0438\u0433\u043e\u0442\u043e\u0432\u044c\u0441\u044f, \u043e\u0442\u043f\u0443\u0441\u0442\u0438 \u043a\u043b\u0430\u0432\u0438\u0448\u0438"
      );
   }

   private void tick() {
      this.ticks++;
      switch (this.phase) {
         case COUNTDOWN:
            this.countdown();
            break;
         case RUNUP:
            this.runup();
            break;
         case FLIGHT:
            this.fly();
      }
   }

   private void countdown() {
      if (this.ticks % 20 == 0 && this.ticks < 80) {
         say(this.player, String.valueOf((80 - this.ticks) / 20));
      }

      if (this.ticks >= 80) {
         this.phase = JumpTest.Phase.RUNUP;
         this.ticks = 0;
         this.last = this.subject().position();
         if (!isWalker(JumpTest.Leg.values()[this.legIndex])) {
            ServerPlayNetworking.send(this.player, new HoldKeys(true, JumpTest.Leg.values()[this.legIndex] == JumpTest.Leg.SPRINT, false));
         }

         say(this.player, "\u0420\u0410\u0417\u0411\u0415\u0413");
      }
   }

   private void runup() {
      JumpTest.Leg leg = JumpTest.Leg.values()[this.legIndex];
      Vec3 now = this.subject().position();
      if (isWalker(leg)) {
         double far = this.runup + 12.0;
         this.walker.getMoveControl().setWantedPosition(this.start.x + this.axis.x * far, this.startPos.getY(), this.start.z + this.axis.z * far, 1.0);
         this.walker.setSprinting(leg == JumpTest.Leg.WALKER_RUN);
      }

      double along = (now.x - this.start.x) * this.axis.x + (now.z - this.start.z) * this.axis.z;
      if (along >= this.runup) {
         this.launchAt = now;
         this.launchSpeed = this.speedOf(now);
         this.peak = now.y;
         if (isWalker(leg)) {
            this.walker.getJumpControl().jump();
         } else {
            ServerPlayNetworking.send(this.player, new HoldKeys(true, leg == JumpTest.Leg.SPRINT, true));
         }

         this.phase = JumpTest.Phase.FLIGHT;
         this.ticks = 0;
         this.last = now;
      } else {
         this.last = now;
         if (this.ticks > 300) {
            say(
               this.player,
               "\u0420\u0430\u0437\u0431\u0435\u0433 \u043d\u0435 \u0434\u043e\u0448\u0451\u043b \u0434\u043e \u0447\u0435\u0440\u0442\u044b \u2014 \u043e\u0431\u0440\u044b\u0432\u0430\u044e"
            );
            this.finish();
         }
      }
   }

   private void fly() {
      JumpTest.Leg leg = JumpTest.Leg.values()[this.legIndex];
      Vec3 now = this.subject().position();
      double speed = this.speedOf(now);
      if (isWalker(leg)) {
         double far = this.runup + 12.0;
         this.walker.getMoveControl().setWantedPosition(this.start.x + this.axis.x * far, this.startPos.getY(), this.start.z + this.axis.z * far, 1.0);
      } else if (this.ticks == 1) {
         ServerPlayNetworking.send(this.player, new HoldKeys(true, leg == JumpTest.Leg.SPRINT, false));
      }

      if (!this.airborne) {
         if (this.subject().onGround()) {
            if (this.ticks > 300) {
               say(
                  this.player,
                  "\u041f\u0440\u044b\u0436\u043e\u043a \u043d\u0435 \u0441\u0440\u0430\u0431\u043e\u0442\u0430\u043b \u2014 \u043e\u0431\u0440\u044b\u0432\u0430\u044e"
               );
               this.finish();
            }

            this.launchAt = now;
            this.launchSpeed = speed;
            this.peak = now.y;
            this.last = now;
            return;
         }

         this.airborne = true;
         this.ticks = 1;
      }

      this.peak = Math.max(this.peak, now.y);
      double gone = Math.sqrt((now.x - this.launchAt.x) * (now.x - this.launchAt.x) + (now.z - this.launchAt.z) * (now.z - this.launchAt.z));
      this.flight.add(new double[]{gone, speed, now.y - this.launchAt.y});
      this.last = now;
      boolean landed = this.subject().onGround();
      if (landed || this.ticks > 60) {
         this.report(gone, now.y - this.launchAt.y);
         this.nextLeg();
      }
   }

   private double speedOf(Vec3 now) {
      double dx = now.x - this.last.x;
      double dz = now.z - this.last.z;
      return Math.sqrt(dx * dx + dz * dz);
   }

   private void nextLeg() {
      this.release();
      if (this.legIndex + 1 >= JumpTest.Leg.values().length) {
         this.finish();
      } else {
         this.beginLeg(this.legIndex + 1);
      }
   }

   private void release() {
      ServerPlayNetworking.send(this.player, new HoldKeys(false, false, false));
   }

   private void report(double distance, double drop) {
      McFriend.LOGGER.info("--- {} ---", this.name());
      McFriend.LOGGER
         .info(
            "\u0442\u0438\u043a | \u043f\u0440\u043e\u043b\u0435\u0442\u0435\u043b \u0431\u043b | \u0441\u043a\u043e\u0440\u043e\u0441\u0442\u044c \u0431\u043b/\u0442\u0438\u043a | \u0432\u044b\u0441\u043e\u0442\u0430 \u043d\u0430\u0434 \u043e\u0442\u0440\u044b\u0432\u043e\u043c"
         );

      for (int i = 0; i < this.flight.size(); i++) {
         double[] f = this.flight.get(i);
         McFriend.LOGGER
            .info(
               "{} | {} | {} | {}",
               new Object[]{String.format("%2d", i + 1), String.format("%7.3f", f[0]), String.format("%.4f", f[1]), String.format("%+.3f", f[2])}
            );
      }

      int air = this.flight.size();
      double up = this.peak - this.launchAt.y;
      McFriend.LOGGER
         .info(
            "\u0418\u0422\u041e\u0413 {}: \u0441\u043a\u043e\u0440\u043e\u0441\u0442\u044c \u0442\u043e\u043b\u0447\u043a\u0430 {} \u0431\u043b/\u0442\u0438\u043a | \u0432 \u0432\u043e\u0437\u0434\u0443\u0445\u0435 {} \u0442\u0438\u043a\u043e\u0432",
            new Object[]{this.name(), String.format("%.4f", this.launchSpeed), air}
         );
      McFriend.LOGGER
         .info(
            "\u0443\u043b\u0435\u0442\u0435\u043b {} \u0431\u043b | \u043f\u043e\u0434\u043d\u044f\u043b\u0441\u044f \u043d\u0430 {} | \u0441\u0435\u043b \u043d\u0430 {} \u043e\u0442\u043d\u043e\u0441\u0438\u0442\u0435\u043b\u044c\u043d\u043e \u043e\u0442\u0440\u044b\u0432\u0430",
            new Object[]{String.format("%.3f", distance), String.format("%.3f", up), String.format("%+.3f", drop)}
         );
      McFriend.LOGGER
         .info(
            "\u0441\u043a\u043e\u0440\u043e\u0441\u0442\u044c \u00d7 \u0442\u0438\u043a\u0438 = {} \u2014 \u0441\u0440\u0430\u0432\u043d\u0438 \u0441 \u043d\u0430\u0441\u0442\u043e\u044f\u0449\u0438\u043c {}",
            String.format("%.3f", this.launchSpeed * air),
            String.format("%.3f", distance)
         );
      if (!this.flight.isEmpty()) {
         double first = this.flight.get(0)[1];
         double bonus = first - this.launchSpeed;
         McFriend.LOGGER
            .info(
               "\u041f\u0418\u041d\u041e\u041a: \u043f\u0435\u0440\u0432\u044b\u0439 \u0442\u0438\u043a {} \u043f\u0440\u043e\u0442\u0438\u0432 \u043d\u0430\u0437\u0435\u043c\u043d\u044b\u0445 {} \u2014 \u043d\u0430\u0434\u0431\u0430\u0432\u043a\u0430 {} {}",
               new Object[]{
                  String.format("%.4f", first),
                  String.format("%.4f", this.launchSpeed),
                  String.format("%+.4f", bonus),
                  bonus > 0.05
                     ? "\u2190 \u0415\u0421\u0422\u042c"
                     : (
                        bonus < -0.02
                           ? "\u2190 \u043d\u0435\u0442, \u043d\u0430\u043e\u0431\u043e\u0440\u043e\u0442 \u043f\u0440\u043e\u0441\u0435\u043b"
                           : "\u2190 \u043d\u0435\u0442"
                     )
               }
            );
         this.summary
            .add(String.format("   \u043d\u0430\u0434\u0431\u0430\u0432\u043a\u0430 \u043f\u0440\u0438 \u043e\u0442\u0440\u044b\u0432\u0435: %+.4f", bonus));
      }

      this.summary
         .add(
            String.format(
               "%s: \u0442\u043e\u043b\u0447\u043e\u043a %.4f \u0431\u043b/\u0442\u0438\u043a, %d \u0442\u0438\u043a\u043e\u0432, \u0443\u043b\u0435\u0442\u0435\u043b %.3f \u0431\u043b, \u043f\u043e\u0434\u044a\u0451\u043c %.3f",
               this.name(),
               this.launchSpeed,
               air,
               distance,
               up
            )
         );
   }

   private void finish() {
      McFriend.LOGGER.info("=== \u0417\u0410\u041c\u0415\u0420 \u041f\u0420\u042b\u0416\u041a\u0410 \u0417\u0410\u041a\u041e\u041d\u0427\u0415\u041d ===");

      for (String line : this.summary) {
         McFriend.LOGGER.info(line);
      }

      say(
         this.player,
         "\u0417\u0430\u043c\u0435\u0440 \u043f\u0440\u044b\u0436\u043a\u0430 \u0437\u0430\u043a\u043e\u043d\u0447\u0435\u043d \u2014 \u0447\u0438\u0441\u043b\u0430 \u0432 \u043b\u043e\u0433\u0435"
      );
      this.restoreWalker();
      this.release();
      active = null;
   }

   private void restoreWalker() {
      if (this.walker != null) {
         this.walker.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.27738461538461534);
         this.walker.applyDefaultSpeed();
      }
   }

   private String name() {
      return switch (JumpTest.Leg.values()[this.legIndex]) {
         case WALK -> "\u0418\u0413\u0420\u041e\u041a \u043f\u0435\u0448\u043a\u043e\u043c";
         case SPRINT -> "\u0418\u0413\u0420\u041e\u041a \u0431\u0435\u0433\u043e\u043c";
         case WALKER_WALK -> "\u0425\u041e\u0414\u041e\u041a \u043f\u0435\u0448\u043a\u043e\u043c";
         case WALKER_RUN -> "\u0425\u041e\u0414\u041e\u041a \u0431\u0435\u0433\u043e\u043c";
      };
   }

   private static void say(ServerPlayer player, String text) {
      player.sendOverlayMessage(Component.literal("[\u043f\u0440\u044b\u0436\u043e\u043a] " + text));
   }

   private static enum Leg {
      WALK,
      SPRINT,
      WALKER_WALK,
      WALKER_RUN;
   }

   private static enum Phase {
      COUNTDOWN,
      RUNUP,
      FLIGHT;
   }
}
