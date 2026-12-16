package net.donila.friend.task;

import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

public final class Инвентарь {
   public static final double С_КНОПКОЙ = 32.0;
   public static final double БЕЗ_КНОПКИ = 64.0;
   public static final double ТЫ_БЛИЖЕ = 10.0;
   static final long ВЫКИНУЛ_ПЕРЕРЫВ = 1200L;
   static final long НЕ_ДОШЁЛ_ПЕРЕРЫВ = 2400L;
   static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
   private Инвентарь.Запрос запрос;
   private boolean предупредил;
   private long выкинулФразаВ = -4611686018427387904L;
   private long неДошёлДо = -4611686018427387904L;
   private long смотрелВ = -4611686018427387904L;
   private ItemEntity некудаПро;
   private long некудаДо;
   static final int НЕКУДА_ПЕРЕРЫВ = 100;

   public Инвентарь.Запрос запрос() {
      return this.запрос;
   }

   void снятьЗапрос() {
      this.запрос = null;
   }

   void разгрузился() {
      this.предупредил = false;
   }

   void неДошёл(long сейчас) {
      this.неДошёлДо = сейчас + 2400L;
   }

   BlockPos сундук(BoryaEntity who, ServerLevel мир, double даль) {
      return мир.getGameTime() < this.неДошёлДо ? null : Лишнее.сундук(who, мир, даль);
   }

   public static Player ты(BoryaEntity who) {
      return who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), 10.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
   }

   public void подбор(BoryaEntity who, AABB коробка, Predicate<ItemEntity> берёт) {
      if (who.level() instanceof ServerLevel мир && who.bag() instanceof SimpleContainer мешок && Лишнее.забит(who)) {
         long сейчас = мир.getGameTime();
         this.предупредить(who, мир, сейчас);
         if (this.запрос == null || сейчас - this.запрос.когда() > 40L) {
            for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, коробка, ex -> ex.isAlive() && берёт.test(ex) && !мешок.canAddItem(ex.getItem()))) {
               if (e != this.некудаПро || сейчас >= this.некудаДо) {
                  boolean подарок = e.getOwner() instanceof Player;
                  if (подарок || Лишнее.нужнаДелу(who, e)) {
                     this.неВлезло(who, мир, e, подарок, сейчас);
                     return;
                  }
               }
            }
         }
      }
   }

   private void неВлезло(BoryaEntity who, ServerLevel мир, ItemEntity e, boolean подарок, long сейчас) {
      boolean кнопка = who.switched("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439");
      double даль = кнопка ? 32.0 : 64.0;
      BlockPos сундук = this.сундук(who, мир, даль);
      String что = e.getItem().getHoverName().getString();
      if (сундук == null || !кнопка && подарок) {
         if (сундук != null) {
            this.некудаПро = e;
            this.некудаДо = сейчас + 100L;
         } else {
            ItemStack выкинул = Лишнее.выкинуть(who);
            if (выкинул.isEmpty()) {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u0437\u0430\u0431\u0438\u0442, {} \u043d\u0435 \u0432\u043b\u0435\u0437\u0430\u0435\u0442, \u0432\u044b\u043a\u0438\u043d\u0443\u0442\u044c \u043d\u0435\u0447\u0435\u0433\u043e \u2014 \u043b\u0435\u0436\u0438\u0442",
                     что
                  );
               this.некудаПро = e;
               this.некудаДо = сейчас + 100L;
            } else {
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u0437\u0430\u0431\u0438\u0442, \u0434\u043e \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u043d\u0435 \u0434\u043e\u0439\u0442\u0438 \u2014 \u0432\u044b\u043a\u0438\u043d\u0443\u043b {} \u00d7{}, \u0431\u0435\u0440\u0443 {}",
                     new Object[]{выкинул.getHoverName().getString(), выкинул.getCount(), что}
                  );
               who.притянуть(e);
               Player ты = ты(who);
               if (ты != null && сейчас - this.выкинулФразаВ >= 1200L && !who.злится() && who.ответить(Lines.ИНВ_ВЫКИНУЛ, ты)) {
                  this.выкинулФразаВ = сейчас;
               }
            }
         }
      } else {
         this.запрос = new Инвентарь.Запрос(e, сейчас, даль, кнопка);
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u0437\u0430\u0431\u0438\u0442, {} \u043d\u0435 \u0432\u043b\u0435\u0437\u0430\u0435\u0442 \u2014 \u0441\u0445\u043e\u0436\u0443 \u0440\u0430\u0437\u0433\u0440\u0443\u0437\u0438\u0442\u044c\u0441\u044f \u0432 \u0441\u0443\u043d\u0434\u0443\u043a {}{}",
               new Object[]{
                  что,
                  сундук.toShortString(),
                  кнопка ? " (\u0441 \u00ab\u0418\u0434\u0438 \u0437\u0430 \u043c\u043d\u043e\u0439\u00bb, \u0434\u043e\u0433\u043e\u043d\u044e)" : ""
               }
            );
      }
   }

   private void предупредить(BoryaEntity who, ServerLevel мир, long сейчас) {
      if (!this.предупредил
         && who.switched("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439")
         && сейчас - this.смотрелВ >= 40L
         && !who.злится()) {
         Task дело = who.tasks().current();
         if (дело == null || дело instanceof Follow) {
            this.смотрелВ = сейчас;
            Player ты = ты(who);
            if (ты != null && Лишнее.мест(who) != 0 && this.сундук(who, мир, 32.0) == null) {
               if (who.ответить(Lines.ИНВ_ЗАБИТ, ты)) {
                  this.предупредил = true;
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u0437\u0430\u0431\u0438\u0442, \u0434\u043e\u043c \u0434\u0430\u043b\u0435\u043a\u043e \u2014 \u0441\u043a\u0430\u0437\u0430\u043b \u0442\u0435\u0431\u0435, \u0447\u0442\u043e \u043d\u0435\u043f\u043b\u043e\u0445\u043e \u0431\u044b \u0434\u043e\u043c\u043e\u0439 \u0440\u0430\u0437\u0433\u0440\u0443\u0437\u0438\u0442\u044c\u0441\u044f"
                     );
               }
            }
         }
      }
   }

   public CompoundTag save() {
      CompoundTag t = new CompoundTag();
      t.putBoolean("\u041f\u0440\u0435\u0434\u0443\u043f\u0440\u0435\u0434\u0438\u043b", this.предупредил);
      t.putLong("\u0412\u044b\u043a\u0438\u043d\u0443\u043b\u0424\u0440\u0430\u0437\u0430", this.выкинулФразаВ);
      t.putLong("\u041d\u0435\u0414\u043e\u0448\u0451\u043b\u0414\u043e", this.неДошёлДо);
      return t;
   }

   public void load(CompoundTag t) {
      this.предупредил = t.getBooleanOr("\u041f\u0440\u0435\u0434\u0443\u043f\u0440\u0435\u0434\u0438\u043b", false);
      this.выкинулФразаВ = t.contains("\u0412\u044b\u043a\u0438\u043d\u0443\u043b\u0424\u0440\u0430\u0437\u0430")
         ? t.getLongOr("\u0412\u044b\u043a\u0438\u043d\u0443\u043b\u0424\u0440\u0430\u0437\u0430", 0L)
         : -4611686018427387904L;
      this.неДошёлДо = t.contains("\u041d\u0435\u0414\u043e\u0448\u0451\u043b\u0414\u043e")
         ? t.getLongOr("\u041d\u0435\u0414\u043e\u0448\u0451\u043b\u0414\u043e", 0L)
         : -4611686018427387904L;
   }

   public record Запрос(ItemEntity вещь, long когда, double даль, boolean кнопка) {
   }
}
