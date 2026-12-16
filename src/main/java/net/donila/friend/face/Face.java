package net.donila.friend.face;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

public record Face(
   float pupilX,
   float pupilY,
   float pupilW,
   float pupilH,
   boolean aiming,
   float aimX,
   float aimY,
   float aimZ,
   float leftUp,
   float leftUpTilt,
   float leftDown,
   float leftDownTilt,
   float rightUp,
   float rightUpTilt,
   float rightDown,
   float rightDownTilt,
   float eyeW,
   float eyeH,
   float gap,
   float band,
   float bump,
   float flare,
   float flareH,
   float reach,
   boolean lensPupil,
   float lensPad,
   float sweep,
   float eyeSpeed,
   float pupilTime,
   float lidTime,
   float glintFrom,
   float glintSize,
   float glintX,
   float glintY,
   float glintSecond,
   boolean alive,
   float sway,
   float swayAlive,
   float swayWait,
   float swayPause,
   float swaySpeed,
   boolean swaySmooth,
   int trick,
   int trickId,
   float trickHold,
   float hurtBack,
   boolean rimPupil,
   boolean rimWhole,
   float spread,
   float lift,
   float ahead,
   float thick,
   int blink
) {
   public static final long BLINK_MILLIS = 233L;
   public static final float BLINK_DEPTH = 96.0F;
   public static final Face CALM = new Face(
      0.0F,
      0.0F,
      231.0F,
      248.0F,
      false,
      0.0F,
      0.0F,
      0.0F,
      6.0F,
      0.0F,
      4.0F,
      0.0F,
      6.0F,
      0.0F,
      4.0F,
      0.0F,
      320.5F,
      503.5F,
      270.5F,
      244.5F,
      0.0F,
      0.64F,
      276.5F,
      1.0F,
      true,
      0.0F,
      1.5F,
      500.0F,
      0.03F,
      0.07F,
      240.0F,
      22.0F,
      -0.45F,
      -0.45F,
      45.0F,
      false,
      5.0F,
      35.0F,
      1.2F,
      0.5F,
      40.0F,
      false,
      0,
      0,
      0.35F,
      3.0F,
      true,
      true,
      8.0F,
      -0.95F,
      -0.83F,
      0.89F,
      0
   );
   public static final double HEAD_PIVOT = 1.501;
   public static final float FACE_MID_Y = -4.0F;

   public float leftUpWith(float blinkAmount) {
      return Math.min(100.0F, this.leftUp + blinkAmount);
   }

   public float rightUpWith(float blinkAmount) {
      return Math.min(100.0F, this.rightUp + blinkAmount);
   }

   public Face withBlink(int id) {
      return new Face(
         this.pupilX,
         this.pupilY,
         this.pupilW,
         this.pupilH,
         this.aiming,
         this.aimX,
         this.aimY,
         this.aimZ,
         this.leftUp,
         this.leftUpTilt,
         this.leftDown,
         this.leftDownTilt,
         this.rightUp,
         this.rightUpTilt,
         this.rightDown,
         this.rightDownTilt,
         this.eyeW,
         this.eyeH,
         this.gap,
         this.band,
         this.bump,
         this.flare,
         this.flareH,
         this.reach,
         this.lensPupil,
         this.lensPad,
         this.sweep,
         this.eyeSpeed,
         this.pupilTime,
         this.lidTime,
         this.glintFrom,
         this.glintSize,
         this.glintX,
         this.glintY,
         this.glintSecond,
         this.alive,
         this.sway,
         this.swayAlive,
         this.swayWait,
         this.swayPause,
         this.swaySpeed,
         this.swaySmooth,
         this.trick,
         this.trickId,
         this.trickHold,
         this.hurtBack,
         this.rimPupil,
         this.rimWhole,
         this.spread,
         this.lift,
         this.ahead,
         this.thick,
         id
      );
   }

   public Face withUpperLidsPlus(float ниже) {
      return ниже <= 0.0F ? this : this.withUpperLids(Math.min(100.0F, this.leftUp + ниже), Math.min(100.0F, this.rightUp + ниже));
   }

   public Face withUpperLids(float левое, float правое) {
      return this.leftUp == левое && this.rightUp == правое
         ? this
         : new Face(
            this.pupilX,
            this.pupilY,
            this.pupilW,
            this.pupilH,
            this.aiming,
            this.aimX,
            this.aimY,
            this.aimZ,
            левое,
            this.leftUpTilt,
            this.leftDown,
            this.leftDownTilt,
            правое,
            this.rightUpTilt,
            this.rightDown,
            this.rightDownTilt,
            this.eyeW,
            this.eyeH,
            this.gap,
            this.band,
            this.bump,
            this.flare,
            this.flareH,
            this.reach,
            this.lensPupil,
            this.lensPad,
            this.sweep,
            this.eyeSpeed,
            this.pupilTime,
            this.lidTime,
            this.glintFrom,
            this.glintSize,
            this.glintX,
            this.glintY,
            this.glintSecond,
            this.alive,
            this.sway,
            this.swayAlive,
            this.swayWait,
            this.swayPause,
            this.swaySpeed,
            this.swaySmooth,
            this.trick,
            this.trickId,
            this.trickHold,
            this.hurtBack,
            this.rimPupil,
            this.rimWhole,
            this.spread,
            this.lift,
            this.ahead,
            this.thick,
            this.blink
         );
   }

   public Face withUpperLids(float сколько) {
      return this.leftUp == сколько && this.rightUp == сколько
         ? this
         : new Face(
            this.pupilX,
            this.pupilY,
            this.pupilW,
            this.pupilH,
            this.aiming,
            this.aimX,
            this.aimY,
            this.aimZ,
            сколько,
            this.leftUpTilt,
            this.leftDown,
            this.leftDownTilt,
            сколько,
            this.rightUpTilt,
            this.rightDown,
            this.rightDownTilt,
            this.eyeW,
            this.eyeH,
            this.gap,
            this.band,
            this.bump,
            this.flare,
            this.flareH,
            this.reach,
            this.lensPupil,
            this.lensPad,
            this.sweep,
            this.eyeSpeed,
            this.pupilTime,
            this.lidTime,
            this.glintFrom,
            this.glintSize,
            this.glintX,
            this.glintY,
            this.glintSecond,
            this.alive,
            this.sway,
            this.swayAlive,
            this.swayWait,
            this.swayPause,
            this.swaySpeed,
            this.swaySmooth,
            this.trick,
            this.trickId,
            this.trickHold,
            this.hurtBack,
            this.rimPupil,
            this.rimWhole,
            this.spread,
            this.lift,
            this.ahead,
            this.thick,
            this.blink
         );
   }

   public Face withTrick(int какая, int номер, float держит) {
      return какая == this.trick && номер == this.trickId && держит == this.trickHold
         ? this
         : new Face(
            this.pupilX,
            this.pupilY,
            this.pupilW,
            this.pupilH,
            this.aiming,
            this.aimX,
            this.aimY,
            this.aimZ,
            this.leftUp,
            this.leftUpTilt,
            this.leftDown,
            this.leftDownTilt,
            this.rightUp,
            this.rightUpTilt,
            this.rightDown,
            this.rightDownTilt,
            this.eyeW,
            this.eyeH,
            this.gap,
            this.band,
            this.bump,
            this.flare,
            this.flareH,
            this.reach,
            this.lensPupil,
            this.lensPad,
            this.sweep,
            this.eyeSpeed,
            this.pupilTime,
            this.lidTime,
            this.glintFrom,
            this.glintSize,
            this.glintX,
            this.glintY,
            this.glintSecond,
            this.alive,
            this.sway,
            this.swayAlive,
            this.swayWait,
            this.swayPause,
            this.swaySpeed,
            this.swaySmooth,
            какая,
            номер,
            держит,
            this.hurtBack,
            this.rimPupil,
            this.rimWhole,
            this.spread,
            this.lift,
            this.ahead,
            this.thick,
            this.blink
         );
   }

   public Face withTrick(int какая, int номер) {
      return какая == this.trick && номер == this.trickId
         ? this
         : new Face(
            this.pupilX,
            this.pupilY,
            this.pupilW,
            this.pupilH,
            this.aiming,
            this.aimX,
            this.aimY,
            this.aimZ,
            this.leftUp,
            this.leftUpTilt,
            this.leftDown,
            this.leftDownTilt,
            this.rightUp,
            this.rightUpTilt,
            this.rightDown,
            this.rightDownTilt,
            this.eyeW,
            this.eyeH,
            this.gap,
            this.band,
            this.bump,
            this.flare,
            this.flareH,
            this.reach,
            this.lensPupil,
            this.lensPad,
            this.sweep,
            this.eyeSpeed,
            this.pupilTime,
            this.lidTime,
            this.glintFrom,
            this.glintSize,
            this.glintX,
            this.glintY,
            this.glintSecond,
            this.alive,
            this.sway,
            this.swayAlive,
            this.swayWait,
            this.swayPause,
            this.swaySpeed,
            this.swaySmooth,
            какая,
            номер,
            this.trickHold,
            this.hurtBack,
            this.rimPupil,
            this.rimWhole,
            this.spread,
            this.lift,
            this.ahead,
            this.thick,
            this.blink
         );
   }

   public Face looking(Vec3 at, boolean живая) {
      return new Face(
         this.pupilX,
         this.pupilY,
         this.pupilW,
         this.pupilH,
         true,
         (float)at.x,
         (float)at.y,
         (float)at.z,
         this.leftUp,
         this.leftUpTilt,
         this.leftDown,
         this.leftDownTilt,
         this.rightUp,
         this.rightUpTilt,
         this.rightDown,
         this.rightDownTilt,
         this.eyeW,
         this.eyeH,
         this.gap,
         this.band,
         this.bump,
         this.flare,
         this.flareH,
         this.reach,
         this.lensPupil,
         this.lensPad,
         this.sweep,
         this.eyeSpeed,
         this.pupilTime,
         this.lidTime,
         this.glintFrom,
         this.glintSize,
         this.glintX,
         this.glintY,
         this.glintSecond,
         живая,
         this.sway,
         this.swayAlive,
         this.swayWait,
         this.swayPause,
         this.swaySpeed,
         this.swaySmooth,
         this.trick,
         this.trickId,
         this.trickHold,
         this.hurtBack,
         this.rimPupil,
         this.rimWhole,
         this.spread,
         this.lift,
         this.ahead,
         this.thick,
         this.blink
      );
   }

   public Clip.Rect eye(boolean left) {
      return Clip.eye(left, this.eyeW, this.eyeH, this.gap);
   }

   public double eyeSideX(boolean left) {
      return (this.eye(left).midX() - 450.0) * this.вКлетку() / 16.0;
   }

   public double eyeSideY(boolean left) {
      return -((this.eye(left).midY() - 210.0) * this.вКлетку() + -4.0 - this.lift) / 16.0;
   }

   private double вКлетку() {
      return this.spread / 900.0;
   }

   public float pupilReach() {
      if (this.sweep <= 0.0F) {
         return Float.MAX_VALUE;
      } else {
         float вЧислах = Math.max(0.0F, (float)(this.eye(true).w() - this.pupilW) / 2.0F);
         return вЧислах / this.sweep;
      }
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.putFloat("\u0437\u0445", this.pupilX);
      tag.putFloat("\u0437\u0443", this.pupilY);
      tag.putBoolean("\u0446\u0435\u043b\u0438\u043c\u0441\u044f", this.aiming);
      tag.putFloat("\u0446\u0445", this.aimX);
      tag.putFloat("\u0446\u0443", this.aimY);
      tag.putFloat("\u0446\u0437", this.aimZ);
      tag.putFloat("\u0437\u0448", this.pupilW);
      tag.putFloat("\u0437\u0432", this.pupilH);
      tag.putFloat("\u043b\u0432\u0432", this.leftUp);
      tag.putFloat("\u043b\u0432\u043d", this.leftUpTilt);
      tag.putFloat("\u043b\u043d\u0432", this.leftDown);
      tag.putFloat("\u043b\u043d\u043d", this.leftDownTilt);
      tag.putFloat("\u043f\u0432\u0432", this.rightUp);
      tag.putFloat("\u043f\u0432\u043d", this.rightUpTilt);
      tag.putFloat("\u043f\u043d\u0432", this.rightDown);
      tag.putFloat("\u043f\u043d\u043d", this.rightDownTilt);
      tag.putFloat("\u0433\u0448", this.eyeW);
      tag.putFloat("\u0433\u0432", this.eyeH);
      tag.putFloat("\u043f\u0440\u043e\u043c\u0435\u0436\u0443\u0442\u043e\u043a", this.gap);
      tag.putFloat("\u043f\u043e\u043b\u043e\u0441\u0430", this.band);
      tag.putFloat("\u0432\u044b\u0441\u0442\u0443\u043f", this.bump);
      tag.putFloat("\u0432\u044b\u043b\u0435\u0442", this.flare);
      tag.putFloat("\u0432\u044b\u043b\u0435\u0442\u0412\u044b\u0441\u043e\u0442\u0430", this.flareH);
      tag.putFloat("\u0437\u0430\u0445\u043e\u0434", this.reach);
      tag.putBoolean("\u043f\u043e\u0417\u0440\u0430\u0447\u043a\u0443", this.lensPupil);
      tag.putFloat("\u0437\u0430\u043f\u0430\u0441", this.lensPad);
      tag.putFloat("\u0440\u0430\u0437\u043c\u0430\u0445", this.sweep);
      tag.putFloat("\u0441\u043a\u043e\u0440\u043e\u0441\u0442\u044c\u0417\u0440\u0430\u0447\u043a\u0430", this.eyeSpeed);
      tag.putFloat("\u0440\u0430\u0437\u043c\u0435\u0440\u0417\u0430", this.pupilTime);
      tag.putFloat("\u0432\u0435\u043a\u0438\u0417\u0430", this.lidTime);
      tag.putFloat("\u0431\u043b\u0438\u043a\u041e\u0442", this.glintFrom);
      tag.putFloat("\u0431\u043b\u0438\u043a\u0420\u0430\u0437\u043c\u0435\u0440", this.glintSize);
      tag.putFloat("\u0431\u043b\u0438\u043a\u0425", this.glintX);
      tag.putFloat("\u0431\u043b\u0438\u043a\u0423", this.glintY);
      tag.putFloat("\u0431\u043b\u0438\u043a\u0412\u0442\u043e\u0440\u043e\u0439", this.glintSecond);
      tag.putBoolean("\u0436\u0438\u0432\u0430\u044f", this.alive);
      tag.putFloat("\u043f\u043b\u0430\u0432\u0420\u0430\u0437\u043c\u0430\u0445", this.sway);
      tag.putFloat("\u043f\u043b\u0430\u0432\u041d\u0430\u0416\u0438\u0432\u043e\u043c", this.swayAlive);
      tag.putFloat("\u043f\u043b\u0430\u0432\u0416\u0434\u0451\u0442", this.swayWait);
      tag.putFloat("\u043f\u043b\u0430\u0432\u041f\u0430\u0443\u0437\u0430", this.swayPause);
      tag.putFloat("\u043f\u043b\u0430\u0432\u0421\u043a\u043e\u0440\u043e\u0441\u0442\u044c", this.swaySpeed);
      tag.putBoolean("\u043f\u043b\u0430\u0432\u0420\u043e\u0432\u043d\u043e", this.swaySmooth);
      tag.putInt("\u0432\u044b\u0445\u043e\u0434\u043a\u0430", this.trick);
      tag.putInt("\u0432\u044b\u0445\u043e\u0434\u043a\u0430\u041d\u043e\u043c\u0435\u0440", this.trickId);
      tag.putFloat("\u0432\u044b\u0445\u043e\u0434\u043a\u0430\u0414\u0435\u0440\u0436\u0438\u0442", this.trickHold);
      tag.putFloat("\u043e\u0442\u043f\u0443\u0441\u043a\u0430\u0442\u044c\u0417\u0430", this.hurtBack);
      tag.putBoolean("\u0442\u043e\u0440\u0435\u0446\u0417\u0440\u0430\u0447\u043a\u043e\u043c", this.rimPupil);
      tag.putBoolean("\u0442\u043e\u0440\u0435\u0446\u0426\u0435\u043b\u0438\u043a\u043e\u043c", this.rimWhole);
      tag.putFloat("\u0448\u0438\u0440\u0438\u043d\u0430", this.spread);
      tag.putFloat("\u0432\u044b\u0448\u0435", this.lift);
      tag.putFloat("\u0432\u043f\u0435\u0440\u0451\u0434", this.ahead);
      tag.putFloat("\u0442\u043e\u043b\u0449\u0438\u043d\u0430", this.thick);
      tag.putInt("\u043c\u043e\u0440\u0433\u0430\u043d\u0438\u0435", this.blink);
      return tag;
   }

   public static Face load(CompoundTag tag) {
      return tag != null && !tag.isEmpty()
         ? new Face(
            get(tag, "\u0437\u0445", CALM.pupilX),
            get(tag, "\u0437\u0443", CALM.pupilY),
            get(tag, "\u0437\u0448", CALM.pupilW),
            get(tag, "\u0437\u0432", CALM.pupilH),
            tag.contains("\u0446\u0435\u043b\u0438\u043c\u0441\u044f") && tag.getBooleanOr("\u0446\u0435\u043b\u0438\u043c\u0441\u044f", false),
            get(tag, "\u0446\u0445", 0.0F),
            get(tag, "\u0446\u0443", 0.0F),
            get(tag, "\u0446\u0437", 0.0F),
            get(tag, "\u043b\u0432\u0432", CALM.leftUp),
            get(tag, "\u043b\u0432\u043d", CALM.leftUpTilt),
            get(tag, "\u043b\u043d\u0432", CALM.leftDown),
            get(tag, "\u043b\u043d\u043d", CALM.leftDownTilt),
            get(tag, "\u043f\u0432\u0432", CALM.rightUp),
            get(tag, "\u043f\u0432\u043d", CALM.rightUpTilt),
            get(tag, "\u043f\u043d\u0432", CALM.rightDown),
            get(tag, "\u043f\u043d\u043d", CALM.rightDownTilt),
            get(tag, "\u0433\u0448", CALM.eyeW),
            get(tag, "\u0433\u0432", CALM.eyeH),
            get(tag, "\u043f\u0440\u043e\u043c\u0435\u0436\u0443\u0442\u043e\u043a", CALM.gap),
            get(tag, "\u043f\u043e\u043b\u043e\u0441\u0430", CALM.band),
            get(tag, "\u0432\u044b\u0441\u0442\u0443\u043f", CALM.bump),
            get(tag, "\u0432\u044b\u043b\u0435\u0442", CALM.flare),
            get(tag, "\u0432\u044b\u043b\u0435\u0442\u0412\u044b\u0441\u043e\u0442\u0430", CALM.flareH),
            get(tag, "\u0437\u0430\u0445\u043e\u0434", CALM.reach),
            tag.contains("\u043f\u043e\u0417\u0440\u0430\u0447\u043a\u0443")
               ? tag.getBooleanOr("\u043f\u043e\u0417\u0440\u0430\u0447\u043a\u0443", false)
               : CALM.lensPupil,
            get(tag, "\u0437\u0430\u043f\u0430\u0441", CALM.lensPad),
            get(tag, "\u0440\u0430\u0437\u043c\u0430\u0445", CALM.sweep),
            get(tag, "\u0441\u043a\u043e\u0440\u043e\u0441\u0442\u044c\u0417\u0440\u0430\u0447\u043a\u0430", CALM.eyeSpeed),
            get(tag, "\u0440\u0430\u0437\u043c\u0435\u0440\u0417\u0430", CALM.pupilTime),
            get(tag, "\u0432\u0435\u043a\u0438\u0417\u0430", CALM.lidTime),
            get(tag, "\u0431\u043b\u0438\u043a\u041e\u0442", CALM.glintFrom),
            get(tag, "\u0431\u043b\u0438\u043a\u0420\u0430\u0437\u043c\u0435\u0440", CALM.glintSize),
            get(tag, "\u0431\u043b\u0438\u043a\u0425", CALM.glintX),
            get(tag, "\u0431\u043b\u0438\u043a\u0423", CALM.glintY),
            get(tag, "\u0431\u043b\u0438\u043a\u0412\u0442\u043e\u0440\u043e\u0439", CALM.glintSecond),
            tag.contains("\u0436\u0438\u0432\u0430\u044f") && tag.getBooleanOr("\u0436\u0438\u0432\u0430\u044f", false),
            get(tag, "\u043f\u043b\u0430\u0432\u0420\u0430\u0437\u043c\u0430\u0445", CALM.sway),
            get(tag, "\u043f\u043b\u0430\u0432\u041d\u0430\u0416\u0438\u0432\u043e\u043c", CALM.swayAlive),
            get(tag, "\u043f\u043b\u0430\u0432\u0416\u0434\u0451\u0442", CALM.swayWait),
            get(tag, "\u043f\u043b\u0430\u0432\u041f\u0430\u0443\u0437\u0430", CALM.swayPause),
            get(tag, "\u043f\u043b\u0430\u0432\u0421\u043a\u043e\u0440\u043e\u0441\u0442\u044c", CALM.swaySpeed),
            tag.contains("\u043f\u043b\u0430\u0432\u0420\u043e\u0432\u043d\u043e")
               ? tag.getBooleanOr("\u043f\u043b\u0430\u0432\u0420\u043e\u0432\u043d\u043e", false)
               : CALM.swaySmooth,
            tag.getIntOr("\u0432\u044b\u0445\u043e\u0434\u043a\u0430", 0),
            tag.getIntOr("\u0432\u044b\u0445\u043e\u0434\u043a\u0430\u041d\u043e\u043c\u0435\u0440", 0),
            get(tag, "\u0432\u044b\u0445\u043e\u0434\u043a\u0430\u0414\u0435\u0440\u0436\u0438\u0442", CALM.trickHold),
            get(tag, "\u043e\u0442\u043f\u0443\u0441\u043a\u0430\u0442\u044c\u0417\u0430", CALM.hurtBack),
            !tag.contains("\u0442\u043e\u0440\u0435\u0446\u0417\u0440\u0430\u0447\u043a\u043e\u043c")
               || tag.getBooleanOr("\u0442\u043e\u0440\u0435\u0446\u0417\u0440\u0430\u0447\u043a\u043e\u043c", false),
            tag.contains("\u0442\u043e\u0440\u0435\u0446\u0426\u0435\u043b\u0438\u043a\u043e\u043c")
               && tag.getBooleanOr("\u0442\u043e\u0440\u0435\u0446\u0426\u0435\u043b\u0438\u043a\u043e\u043c", false),
            get(tag, "\u0448\u0438\u0440\u0438\u043d\u0430", CALM.spread),
            get(tag, "\u0432\u044b\u0448\u0435", CALM.lift),
            get(tag, "\u0432\u043f\u0435\u0440\u0451\u0434", CALM.ahead),
            get(tag, "\u0442\u043e\u043b\u0449\u0438\u043d\u0430", CALM.thick),
            tag.getIntOr("\u043c\u043e\u0440\u0433\u0430\u043d\u0438\u0435", 0)
         )
         : CALM;
   }

   private static float get(CompoundTag tag, String key, float fallback) {
      return tag.contains(key) ? tag.getFloatOr(key, 0.0F) : fallback;
   }
}
