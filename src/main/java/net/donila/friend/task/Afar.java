package net.donila.friend.task;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

public final class Afar implements Task {
   static final int RANK = 1;
   static final double ДАЛЬ = 32.0;
   static final int ПРОВЕРЯТЬ = 4;
   static final int ВСЛЕД = 20;
   private Entity кто;
   private boolean сказал;
   private int вслед;
   private boolean кончилось = true;

   @Override
   public String name() {
      return "\u0438\u0437\u0434\u0430\u043b\u0438";
   }

   @Override
   public int rank() {
      return 1;
   }

   @Override
   public String doing() {
      return this.кто == null ? "" : "\u0441\u043c\u043e\u0442\u0440\u0438\u0442 \u043d\u0430 " + this.кто.getType().getDescription().getString();
   }

   @Override
   public boolean claims(BoryaEntity who) {
      if (who.tickCount % 4 != 0) {
         return false;
      } else if (who.неДоРазговоров()) {
         return false;
      } else if (who.вода().занят(who)) {
         return false;
      } else if (who.погода().вСухомУДождя()) {
         return false;
      } else {
         Task сейчас = who.tasks().current();
         return сейчас != null && !(сейчас instanceof NothingToDo) ? false : кого(who) != null;
      }
   }

   @Override
   public void begin(BoryaEntity who) {
      this.кто = кого(who);
      this.сказал = false;
      this.вслед = 20;
      this.кончилось = this.кто == null;
      if (!this.кончилось) {
         Identifier вид = Lines.имя(this.кто);
         long сейчас = who.level().getGameTime();
         Lines.Фраза фраза = Lines.про(this.кто, who.met(), who.getRandom());
         if (фраза.пусто()) {
            this.кончилось = true;
         } else {
            who.said().сказал(вид, сейчас);
            who.met().встретил(вид);
            who.bubble().сказать(фраза, this);
            who.eyes().смотреть(this.кто);
            who.eyes().выходка(фраза.взглядНачала(), фраза.прогон(0));
            this.сказал = true;
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0437\u0430\u043c\u0435\u0442\u0438\u043b \u0438\u0437\u0434\u0430\u043b\u0435\u043a\u0430 {} \u2014 \u00ab{}\u00bb",
                  вид,
                  фраза.текст()
               );
         }
      }
   }

   @Override
   public void tick(BoryaEntity who) {
      if (!this.кончилось) {
         if (this.кто != null && this.кто.isAlive() && !this.кто.isRemoved()) {
            who.eyes().смотреть(this.кто);
            if (!who.bubble().говорит()) {
               if (--this.вслед <= 0) {
                  this.кончилось = true;
               }
            }
         } else {
            this.кончилось = true;
         }
      }
   }

   @Override
   public void end(BoryaEntity who) {
      who.eyes().отпустить();
      this.кто = null;
      this.кончилось = true;
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.кончилось;
   }

   static Entity кого(BoryaEntity who) {
      long сейчас = who.level().getGameTime();
      List<Mob> рядом = who.level()
         .getEntitiesOfClass(
            Mob.class,
            who.getBoundingBox().inflate(32.0),
            ктоx -> ктоx.isAlive()
               && Lines.издалека(ктоx)
               && !Threat.угроза(ктоx)
               && !Enemies.злой(ктоx) // злой по виду — его «увидел» скажет Foe
               && ктоx.distanceTo(who) <= Lines.издалекаДаль(ктоx)
               && who.said().можно(Lines.имя(ктоx), сейчас)
         );
      Entity ближний = null;
      double ближе = 1024.0;

      for (Mob кто : рядом) {
         double даль = кто.distanceToSqr(who);
         if (даль <= ближе && Sights.видно(who, кто)) {
            ближе = даль;
            ближний = кто;
         }
      }

      return ближний;
   }
}
