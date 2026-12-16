package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

public final class Fallen implements Task {
   static final int RANK = 100;

   @Override
   public String name() {
      return "\u0431\u0435\u0437 \u0441\u043e\u0437\u043d\u0430\u043d\u0438\u044f";
   }

   @Override
   public int rank() {
      return 100;
   }

   @Override
   public String doing() {
      return "\u043b\u0435\u0436\u0438\u0442, \u0437\u0434\u043e\u0440\u043e\u0432\u044c\u0435 \u043a\u043e\u043d\u0447\u0438\u043b\u043e\u0441\u044c";
   }

   @Override
   public boolean claims(BoryaEntity who) {
      return who.погиб();
   }

   @Override
   public void begin(BoryaEntity who) {
      who.stop();
      who.bubble().спит(true);
      who.eyes().отпустить();
      who.setPose(Pose.SLEEPING);
   }

   @Override
   public void tick(BoryaEntity who) {
      if (!who.hasPose(Pose.SLEEPING)) {
         who.setPose(Pose.SLEEPING);
      }

      Vec3 v = who.getDeltaMovement();
      who.setDeltaMovement(0.0, v.y, 0.0);
      who.clearFire();
      who.setAirSupply(who.getMaxAirSupply());
   }

   @Override
   public void end(BoryaEntity who) {
      if (!who.погиб()) {
         who.setPose(Pose.STANDING);
         who.bubble().спит(false);
      }
   }

   @Override
   public boolean done(BoryaEntity who) {
      return !who.погиб();
   }
}
