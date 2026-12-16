package net.donila.friend.task;

import net.donila.friend.port.ЗадачиПорт26;
import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.AABB;

public final class ЗапасЖелеза {
   static final int СЧИТАТЬ = 20;
   static final int ВЕРНИ_ЖДЁТ = 200;
   static final long ДУЕТСЯ = 1200L;
   private ЖелезныеВещи.Расклад расклад = new ЖелезныеВещи.Расклад();
   private long раскладВ = -4611686018427387904L;
   private int вОкне;
   private boolean просил;
   private int просилНужно;
   private boolean просилКамень;
   private BlockPos печка;
   private boolean уличная;
   boolean ставитПечку;
   private BlockPos плавит;
   private int положил;
   private int забрал;
   private int чужого;
   private Item топливо = Items.AIR;
   private int былоРуды = -1;
   private int былоСлитков;
   private int былоТоплива;
   private Item былоТопливо = Items.AIR;
   private boolean сказалУПечки;
   private int долг;
   private ЗапасЖелеза.Что долгЧто = ЗапасЖелеза.Что.СЛИТКИ;
   private UUID долгКто;
   private Item долгВещь = Items.AIR;
   private int топливаЗабрали;
   private UUID топливоКто;
   private BlockPos сломана;
   private boolean сломанаСвоя;
   private UUID сломалКто;
   private int сЗемли;
   private int сЗемлиТоплива;
   private int сЗемлиБыло;
   private long виделДо = Long.MIN_VALUE;

   public ЖелезныеВещи.Расклад расклад(BoryaEntity who, ServerLevel мир) {
      long сейчас = мир.getGameTime();
      if (сейчас - this.раскладВ >= 20L || сейчас < this.раскладВ) {
         this.раскладВ = сейчас;
         this.расклад = ЖелезныеВещи.посчитать(who, мир);
      }

      return this.расклад;
   }

   public void пересчитать() {
      this.раскладВ = -4611686018427387904L;
   }

   public boolean нужноЖелезное() {
      return this.расклад.нужно > 0;
   }

   public int вОкне() {
      return this.вОкне;
   }

   boolean просил() {
      return this.просил && this.расклад.нужно <= this.просилНужно;
   }

   void попросил() {
      this.просил = true;
      this.просилНужно = this.расклад.нужно;
   }

   boolean просилКамень() {
      return this.просилКамень;
   }

   void попросилКамень() {
      this.просилКамень = true;
   }

   boolean каменьНаПечку(BoryaEntity who, ServerLevel мир, BoryaEntity.Подобрал п) {
      if (!this.просилКамень || п == null || п.от() == null || !ДеревянныеВещи.камень(п.что()) || Печка.вМешке(who)) {
         return false;
      } else if (ЗапасДерева.камняНеХватало(who, п, who.запасДерева().нужны())) {
         return false;
      } else {
         int разом = 0;

         for (BoryaEntity.Подобрал д : who.подобрано()) {
            if (д.когда() == п.когда() && д.от() != null && ДеревянныеВещи.камень(д.что())) {
               разом += д.что().getCount();
            }
         }

         return Math.max(0, ДеревянныеВещи.камняУНего(who) - разом) < 8 && this.печкуДелать(who, мир);
      }
   }

   private boolean печкуДелать(BoryaEntity who, ServerLevel мир) {
      HomeMemory.Дом дом = who.дом().дом();
      return дом == null
         ? false
         : ДелаетВещи.плавить(ЖелезныеВещи.посчитать(who, мир)) > 0 && Печка.выбрать(who, мир, BlockPos.containing(дом.x(), дом.низ(), дом.z())) == null;
   }

   public BlockPos печка() {
      return this.печка;
   }

   void печка(BlockPos где, boolean наУлице) {
      this.печка = где == null ? null : где.immutable();
      this.уличная = где != null && наУлице;
   }

   boolean уличная() {
      return this.печка != null && this.уличная;
   }

   public BlockPos плавит() {
      return this.плавит;
   }

   public int моёВПечке() {
      return this.плавит == null ? 0 : Math.max(0, this.положил - this.забрал);
   }

   boolean сказалУПечки() {
      return this.сказалУПечки;
   }

   void сказалУПечки(boolean да) {
      this.сказалУПечки = да;
   }

   void начать(ServerLevel мир, BlockPos где) {
      this.плавит = где.immutable();
      this.положил = 0;
      this.забрал = 0;
      this.чужого = 0;
      this.сказалУПечки = false;
      this.топливаЗабрали = 0;
      this.снять(мир);
      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u043f\u043b\u0430\u0432\u043b\u044e \u0432 \u043f\u0435\u0447\u043a\u0435 {}",
            где.toShortString()
         );
   }

   void положилРуды(ServerLevel мир, int сколько) {
      this.положил += сколько;
      this.снять(мир);
      this.пересчитать();
   }

   void положилТопливо(ServerLevel мир, Item что) {
      this.топливо = что;
      this.снять(мир);
   }

   void забралСлитки(ServerLevel мир, int сколько) {
      this.забрал += сколько;
      this.снять(мир);
      this.пересчитать();
      if (this.моёВПечке() <= 0 && this.долг <= 0) {
         this.кончить();
      }
   }

   void кончить() {
      if (this.плавит != null) {
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u043f\u043b\u0430\u0432\u043a\u0430 \u0432 {} \u043a\u043e\u043d\u0447\u0435\u043d\u0430 (\u043f\u043e\u043b\u043e\u0436\u0438\u043b {}, \u0437\u0430\u0431\u0440\u0430\u043b {})",
               new Object[]{this.плавит.toShortString(), this.положил, this.забрал}
            );
      }

      this.плавит = null;
      this.положил = 0;
      this.забрал = 0;
      this.чужого = 0;
      this.былоРуды = -1;
      this.сказалУПечки = false;
      this.топливаЗабрали = 0;
      this.пересчитать();
   }

   private void снять(ServerLevel мир) {
      AbstractFurnaceBlockEntity печь = this.плавит == null ? null : Печка.тут(мир, this.плавит);
      if (печь == null) {
         this.былоРуды = -1;
      } else {
         this.былоРуды = Печка.руды(печь);
         this.былоСлитков = Печка.слитков(печь);
         this.былоТоплива = печь.getItem(1).getCount();
         this.былоТопливо = печь.getItem(1).getItem();
      }
   }

   public int долг() {
      return this.долг;
   }

   ЗапасЖелеза.Что долгЧто() {
      return this.долгЧто;
   }

   Player должник(ServerLevel мир) {
      return this.долгКто == null ? null : мир.getPlayerByUUID(this.долгКто);
   }

   Identifier фразаВерни() {
      return switch (this.долгЧто) {
         case СЛИТКИ -> Lines.ПЕЧКА_ВЕРНИ_СЛИТКИ;
         case РУДА -> Lines.ПЕЧКА_ВЕРНИ_РУДУ;
         case ТОПЛИВО -> Lines.ПЕЧКА_ВЕРНИ_ТОПЛИВО;
      };
   }

   private boolean подходитДолгу(ItemStack s) {
      return this.долгЧто != ЗапасЖелеза.Что.ТОПЛИВО ? ЖелезныеВещи.железо(s) : s.is(this.долгВещь) || ЗадачиПорт26.топливо(s);
   }

   int топливаЗабрали() {
      return this.топливаЗабрали;
   }

   void топливоПодложил() {
      this.топливаЗабрали = 0;
   }

   void долгЗаТопливо() {
      if (this.топливаЗабрали > 0 && this.топливоКто != null) {
         this.долг = this.топливаЗабрали;
         this.долгЧто = ЗапасЖелеза.Что.ТОПЛИВО;
         this.долгКто = this.топливоКто;
         this.долгВещь = this.былоТопливо != Items.AIR ? this.былоТопливо : this.топливо;
         this.топливаЗабрали = 0;
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0442\u043e\u043f\u0438\u0442\u044c \u043d\u0435\u0447\u0435\u043c, \u043f\u0440\u043e\u0448\u0443 \u0432\u0435\u0440\u043d\u0443\u0442\u044c \u0442\u043e\u043f\u043b\u0438\u0432\u043e: {} \u0448\u0442.",
               this.долг
            );
      }
   }

   BlockPos сломана() {
      return this.сломана;
   }

   Player сломалКто(ServerLevel мир) {
      return this.сломалКто == null ? null : мир.getPlayerByUUID(this.сломалКто);
   }

   void сломануЗабыть() {
      this.сломана = null;
      this.сЗемли = 0;
      this.сЗемлиТоплива = 0;
      this.сломалКто = null;
   }

   private void печкуСломали(BoryaEntity who, ServerLevel мир) {
      this.сломана = this.плавит;
      this.сЗемлиБыло = ЖелезныеВещи.слитковУНего(who) + ЖелезныеВещи.сырьяУНего(who);
      this.сломанаСвоя = this.плавит.equals(this.печка);
      this.сЗемли = this.моёВПечке();
      this.сЗемлиТоплива = Math.max(0, this.былоТоплива);
      this.сломалКто = Печка.ктоСломал(мир, this.плавит);
      if (this.сломанаСвоя) {
         this.печка = null;
      }

      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u043f\u0435\u0447\u043a\u0438 {} \u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0435\u0442 ({}), \u043c\u043e\u0435\u0433\u043e \u0431\u044b\u043b\u043e: \u0436\u0435\u043b\u0435\u0437\u0430 {}, \u0442\u043e\u043f\u043b\u0438\u0432\u0430 {}; \u0441\u043b\u043e\u043c\u0430\u043b {}",
            new Object[]{
               this.плавит.toShortString(),
               this.сломанаСвоя ? "\u043c\u043e\u044f" : "\u043d\u0435 \u043c\u043e\u044f",
               this.сЗемли,
               this.сЗемлиТоплива,
               this.сломалКто == null ? "\u043d\u0435 \u0438\u0433\u0440\u043e\u043a" : "\u0438\u0433\u0440\u043e\u043a"
            }
         );
      Item чем = this.былоТопливо;
      this.кончить();
      this.былоТопливо = чем;
   }

   void подобратьСЗемли(BoryaEntity who, ServerLevel мир) {
      if (this.сломана != null) {
         List<ItemEntity> лежит = мир.getEntitiesOfClass(ItemEntity.class, new AABB(this.сломана).inflate(5.0), Entity::isAlive);
         int сам = Math.max(0, ЖелезныеВещи.слитковУНего(who) + ЖелезныеВещи.сырьяУНего(who) - this.сЗемлиБыло);
         int железа = Math.max(0, this.сЗемли - сам);
         int топлива = this.сЗемлиТоплива;
         boolean печка = false;

         for (ItemEntity е : лежит) {
            ItemStack s = е.getItem();
            int беру = 0;
            if (железа > 0 && ЖелезныеВещи.железо(s)) {
               беру = Math.min(железа, s.getCount());
            } else if (топлива > 0 && this.былоТопливо != Items.AIR && s.is(this.былоТопливо)) {
               беру = Math.min(топлива, s.getCount());
            } else if (this.сломанаСвоя && !печка && s.is(Items.FURNACE)) {
               беру = 1;
            }

            if (беру > 0) {
               ItemStack взял = s.split(беру);
               ItemStack остаток = who.stow(взял.copy());
               int легло = беру - остаток.getCount();
               if (!остаток.isEmpty()) {
                  s.grow(остаток.getCount());
               }

               if (ЖелезныеВещи.железо(взял)) {
                  железа -= легло;
               } else if (взял.is(Items.FURNACE)) {
                  печка = легло > 0;
               } else {
                  топлива -= легло;
               }

               if (s.isEmpty()) {
                  е.discard();
               } else {
                  е.setItem(s);
               }
            }
         }

         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u043f\u043e\u0434\u043e\u0431\u0440\u0430\u043b \u0443 \u0441\u043b\u043e\u043c\u0430\u043d\u043d\u043e\u0439 \u043f\u0435\u0447\u043a\u0438: \u0436\u0435\u043b\u0435\u0437\u0430 {} \u0438\u0437 {} (\u0441\u0430\u043c \u043f\u043e \u0434\u043e\u0440\u043e\u0433\u0435 {}), \u0442\u043e\u043f\u043b\u0438\u0432\u0430 {} \u0438\u0437 {}, \u043f\u0435\u0447\u043a\u0443 {}",
               new Object[]{this.сЗемли - железа, this.сЗемли, сам, this.сЗемлиТоплива - топлива, this.сЗемлиТоплива, печка}
            );
         Player кто = this.сломалКто(мир);
         if (железа > 0 && кто != null && кто.isAlive()) {
            this.долг = железа;
            this.долгЧто = ЗапасЖелеза.Что.РУДА;
            this.долгКто = кто.getUUID();
            this.долгВещь = Items.RAW_IRON;
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 {} \u043c\u043e\u0435\u0433\u043e \u0436\u0435\u043b\u0435\u0437\u0430 \u0441 \u0437\u0435\u043c\u043b\u0438 \u043f\u043e\u0434\u043e\u0431\u0440\u0430\u043b \u0442\u044b: \u043f\u0440\u043e\u0448\u0443 \u0432\u0435\u0440\u043d\u0443\u0442\u044c",
                  железа
               );
         }

         if (this.сломанаСвоя && Печка.вМешке(who)) {
            BlockPos куда = ДеревянныеВещи.можноПоставить(мир, who, this.сломана) ? this.сломана : ДеревянныеВещи.гдеПоставить(мир, who, this.сломана);
            if (куда != null && Печка.поставить(who, мир, куда)) {
               this.печка = куда.immutable();
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u043f\u043e\u0441\u0442\u0430\u0432\u0438\u043b \u0441\u0432\u043e\u044e \u043f\u0435\u0447\u043a\u0443 \u0441\u043d\u043e\u0432\u0430 {}",
                     куда.toShortString()
                  );
            }
         }

         this.сломануЗабыть();
         this.пересчитать();
      }
   }

   void наказать(BoryaEntity who, ServerLevel мир, ServerPlayer кто) {
      int отнял = кто == null ? 0 : Печка.отнять(кто, this.долгЧто, this.долгВещь, this.долг);
      int моё = this.моёВПечке();
      int слитков = моё + (this.долгЧто == ЗапасЖелеза.Что.ТОПЛИВО ? 0 : this.долг);
      if (this.плавит != null && моё > 0) {
         Печка.убратьМоё(мир, this.плавит, моё);
      }

      McFriend.LOGGER
         .info(
            "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u043d\u0435 \u0432\u0435\u0440\u043d\u0443\u043b: \u0434\u043e\u043b\u0433 {} {}, \u043e\u0442\u043d\u044f\u043b \u0443 \u0442\u0435\u0431\u044f {}, \u0431\u0435\u0440\u0443 \u0432\u0441\u0451 \u0441\u043f\u043b\u0430\u0432\u043b\u0435\u043d\u043d\u043e\u0435: {} \u0441\u043b\u0438\u0442\u043a\u043e\u0432",
            new Object[]{this.долг, this.долгЧто, отнял, слитков}
         );
      int осталось = слитков;

      while (осталось > 0) {
         int n = Math.min(осталось, 64);
         ItemStack остаток = who.stow(new ItemStack(Items.IRON_INGOT, n));
         if (!остаток.isEmpty()) {
            Порт26.spawnAtLocation(who, остаток);
         }

         осталось -= n;
      }

      this.долг = 0;
      this.долгКто = null;
      this.кончить();
      if (кто != null) {
         кто.sendSystemMessage(Component.translatable("mcfriend.furnace.jerk"));
         long до = мир.getGameTime() + 1200L;
         who.дуться(кто, до);
         who.обиделсяЗаПечку(до);
      }
   }

   public boolean просит(BoryaEntity who, ItemStack s) {
      return this.долг > 0 && this.подходитДолгу(s)
         ? true
         : ЖелезныеВещи.делает() && ЖелезныеВещи.железо(s) && this.расклад.нужно > this.расклад.слитков + this.расклад.сырья + this.расклад.вПечке;
   }

   private void подобрал(BoryaEntity who, ServerLevel мир, List<BoryaEntity.Подобрал> новое) {
      int дали = 0;
      Player кто = null;
      BoryaEntity.Подобрал камень = null;

      for (BoryaEntity.Подобрал п : новое) {
         ItemStack что = п.что();
         if (п.от() != null) {
            if (this.долг > 0 && this.долгКто != null && this.долгКто.equals(п.от().getUUID()) && this.подходитДолгу(что)) {
               int n = Math.min(this.долг, что.getCount());
               this.долг -= n;
               this.пересчитать();
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0442\u044b \u0432\u0435\u0440\u043d\u0443\u043b \u0431\u0440\u043e\u0441\u043a\u043e\u043c {} {}, \u0434\u043e\u043b\u0433 \u0442\u0435\u043f\u0435\u0440\u044c {}",
                     new Object[]{n, что.getItem(), this.долг}
                  );
            } else if (ЖелезныеВещи.делает() && ЖелезныеВещи.железо(что)) {
               дали += что.getCount();
               кто = п.от();
            } else if (ДеревянныеВещи.камень(что)) {
               камень = п;
            }
         }
      }

      if (камень != null && this.каменьНаПечку(who, мир, камень)) {
         boolean мало = ДеревянныеВещи.камняУНего(who) < 8;
         who.ответить(мало ? Lines.ПЕЧКА_КАМЕНЬ_МАЛО : Lines.ПЕЧКА_КАМЕНЬ_СПАСИБО, камень.от());
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0442\u044b \u0434\u0430\u043b \u0431\u0443\u043b\u044b\u0436\u043d\u0438\u043a\u0430 \u043d\u0430 \u043f\u0435\u0447\u043a\u0443, \u0443 \u043d\u0435\u0433\u043e \u0442\u0435\u043f\u0435\u0440\u044c {} \u0438\u0437 {}, \u043e\u043d \u043f\u0440\u043e\u0441\u0438\u043b: {}",
               new Object[]{
                  ДеревянныеВещи.камняУНего(who),
                  8,
                  мало ? "\u0441\u043f\u0430\u0441\u0438\u0431\u043e, \u043d\u043e \u043c\u0430\u043b\u043e" : "\u0441\u043f\u0430\u0441\u0438\u0431\u043e"
               }
            );
      }

      if (дали > 0) {
         ЖелезныеВещи.Расклад р = ЖелезныеВещи.посчитать(who, мир);
         int было = Math.max(0, р.всего() - дали);
         if (было < р.нужно) {
            who.ответить(this.просил ? Lines.ЖЕЛЕЗО_СПАСИБО : Lines.ЖЕЛЕЗО_БЕЗ_ПРОСЬБЫ, кто);
         }

         this.пересчитать();
         McFriend.LOGGER
            .info(
               "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0442\u044b \u0434\u0430\u043b \u0436\u0435\u043b\u0435\u0437\u0430 {}, \u0431\u044b\u043b\u043e {}, \u043d\u0443\u0436\u043d\u043e {}, {}",
               new Object[]{
                  дали,
                  было,
                  р.нужно,
                  this.просил ? "\u043e\u043d \u043f\u0440\u043e\u0441\u0438\u043b" : "\u043e\u043d \u043d\u0435 \u043f\u0440\u043e\u0441\u0438\u043b"
               }
            );
      }
   }

   public void тик(BoryaEntity who) {
      if (who.level() instanceof ServerLevel мир) {
         BoryaEntity.Подобрал последнее = who.подобрал();
         if (последнее != null && последнее.когда() > this.виделДо) {
            List<BoryaEntity.Подобрал> новое = new ArrayList<>();

            for (BoryaEntity.Подобрал п : who.подобрано()) {
               if (п.когда() > this.виделДо) {
                  новое.add(п);
               }
            }

            this.виделДо = последнее.когда();
            this.подобрал(who, мир, новое);
         }

         if (who.tickCount % 20 == 0) {
            ЖелезныеВещи.Расклад р = this.расклад(who, мир);
            this.вОкне = ЖелезныеВещи.маска(р);
            if (р.неХватает() <= 0) {
               this.просил = false;
            }

            if (ДеревянныеВещи.камняУНего(who) >= 8 || Печка.вМешке(who)) {
               this.просилКамень = false;
            }
         }

         this.следить(who, мир);
      }
   }

   void проверить(BoryaEntity who, ServerLevel мир) {
      this.следить(who, мир);
   }

   private void следить(BoryaEntity who, ServerLevel мир) {
      if (this.плавит != null && мир.isLoaded(this.плавит)) {
         AbstractFurnaceBlockEntity печь = Печка.тут(мир, this.плавит);
         if (печь == null) {
            this.печкуСломали(who, мир);
         } else if (this.былоРуды < 0) {
            this.снять(мир);
         } else {
            int руды = Печка.руды(печь);
            int слитков = Печка.слитков(печь);
            ItemStack вТопке = печь.getItem(1);
            int дельта = руды + слитков - this.былоРуды - this.былоСлитков;
            if (дельта > 0) {
               int вернул = this.долг > 0 && this.долгЧто != ЗапасЖелеза.Что.ТОПЛИВО ? Math.min(this.долг, дельта) : 0;
               this.долг -= вернул;
               this.положил += вернул;
               this.чужого += дельта - вернул;
               this.пересчитать();
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0432 \u043c\u043e\u044e \u043f\u0435\u0447\u043a\u0443 \u043f\u043e\u0434\u043b\u043e\u0436\u0438\u043b\u0438 {}: \u0432\u0435\u0440\u043d\u0443\u043b \u0434\u043e\u043b\u0433 {}, \u0442\u0432\u043e\u0435\u0433\u043e \u0442\u0435\u043f\u0435\u0440\u044c {}",
                     new Object[]{дельта, вернул, this.чужого}
                  );
            } else if (дельта < 0) {
               int ушло = -дельта;
               int твоё = Math.min(this.чужого, ушло);
               this.чужого -= твоё;
               ушло -= твоё;
               if (ушло > 0) {
                  ServerPlayer кто = Печка.ктоУПечки(мир, this.плавит);
                  ушло = Math.min(ушло, this.моёВПечке());
                  this.положил -= ушло;
                  if (кто != null && ушло > 0) {
                     boolean слитки = слитков < this.былоСлитков;
                     this.долг = (this.долгЧто == ЗапасЖелеза.Что.ТОПЛИВО ? 0 : this.долг) + ушло;
                     this.долгЧто = слитки ? ЗапасЖелеза.Что.СЛИТКИ : ЗапасЖелеза.Что.РУДА;
                     this.долгКто = кто.getUUID();
                     this.долгВещь = слитки ? Items.IRON_INGOT : Items.RAW_IRON;
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0442\u044b \u0437\u0430\u0431\u0440\u0430\u043b \u0438\u0437 \u043c\u043e\u0435\u0439 \u043f\u0435\u0447\u043a\u0438 {} {}, \u0434\u043e\u043b\u0433 {}",
                           new Object[]{ушло, this.долгЧто, this.долг}
                        );
                  } else {
                     McFriend.LOGGER
                        .info(
                           "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0438\u0437 \u043c\u043e\u0435\u0439 \u043f\u0435\u0447\u043a\u0438 \u043f\u0440\u043e\u043f\u0430\u043b\u043e {} \u0436\u0435\u043b\u0435\u0437\u0430, \u0440\u044f\u0434\u043e\u043c \u043d\u0438\u043a\u043e\u0433\u043e",
                           ушло
                        );
                  }

                  this.пересчитать();
               }
            }

            if (вТопке.getCount() < this.былоТоплива) {
               int ушло = this.былоТоплива - вТопке.getCount();
               int полный = ЗадачиПорт26.горение(мир, печь, this.былоТопливо);
               int горит = Печка.горит(мир, печь);
               if (полный > 0 && горит >= полный - 2) {
                  ушло--;
               }

               ServerPlayer кто = ушло > 0 ? Печка.ктоУПечки(мир, this.плавит) : null;
               if (кто != null) {
                  this.топливаЗабрали += ушло;
                  this.топливоКто = кто.getUUID();
                  McFriend.LOGGER
                     .info(
                        "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0442\u044b \u0437\u0430\u0431\u0440\u0430\u043b \u0438\u0437 \u043c\u043e\u0435\u0439 \u043f\u0435\u0447\u043a\u0438 \u0442\u043e\u043f\u043b\u0438\u0432\u043e: {} \u0448\u0442.",
                        ушло
                     );
               }
            } else if (вТопке.getCount() > this.былоТоплива && this.долг > 0 && this.долгЧто == ЗапасЖелеза.Что.ТОПЛИВО) {
               this.долг = Math.max(0, this.долг - (вТопке.getCount() - this.былоТоплива));
               McFriend.LOGGER
                  .info(
                     "\u0411\u043e\u0440\u044f: \u0436\u0435\u043b\u0435\u0437\u043e \u2014 \u0442\u043e\u043f\u043b\u0438\u0432\u043e \u0432\u0435\u0440\u043d\u0443\u043b\u0438 \u0432 \u043f\u0435\u0447\u043a\u0443, \u0434\u043e\u043b\u0433 {}",
                     this.долг
                  );
            }

            this.былоРуды = руды;
            this.былоСлитков = слитков;
            this.былоТоплива = вТопке.getCount();
            if (!вТопке.isEmpty()) {
               this.былоТопливо = вТопке.getItem();
            }
         }
      }
   }

   public void сброс() {
      this.кончить();
      this.печка = null;
      this.уличная = false;
      this.просил = false;
      this.просилНужно = 0;
      this.просилКамень = false;
      this.долг = 0;
      this.долгКто = null;
      this.топливаЗабрали = 0;
      this.топливоКто = null;
      this.сломануЗабыть();
      this.ставитПечку = false;
      this.пересчитать();
   }

   public void назначитьПечку(BlockPos где) {
      this.печка(где, false);
   }

   public void сохранить(CompoundTag t) {
      t.putBoolean("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u0440\u043e\u0441\u0438\u043b", this.просил);
      t.putInt("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u0440\u043e\u0441\u0438\u043b\u041d\u0443\u0436\u043d\u043e", this.просилНужно);
      t.putBoolean("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u0440\u043e\u0441\u0438\u043b\u041a\u0430\u043c\u0435\u043d\u044c", this.просилКамень);
      if (this.печка != null) {
         t.putLong("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u0435\u0447\u043a\u0430", this.печка.asLong());
         t.putBoolean("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u0435\u0447\u043a\u0430\u041d\u0430\u0423\u043b\u0438\u0446\u0435", this.уличная);
      }

      if (this.плавит != null) {
         t.putLong("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u043b\u0430\u0432\u0438\u0442", this.плавит.asLong());
         t.putInt("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u043e\u043b\u043e\u0436\u0438\u043b", this.положил);
         t.putInt("\u0416\u0435\u043b\u0435\u0437\u043e\u0417\u0430\u0431\u0440\u0430\u043b", this.забрал);
         t.putInt("\u0416\u0435\u043b\u0435\u0437\u043e\u0427\u0443\u0436\u043e\u0433\u043e", this.чужого);
         t.putBoolean("\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u043a\u0430\u0437\u0430\u043b\u0423\u041f\u0435\u0447\u043a\u0438", this.сказалУПечки);
      }

      if (this.долг > 0 && this.долгКто != null) {
         t.putInt("\u0416\u0435\u043b\u0435\u0437\u043e\u0414\u043e\u043b\u0433", this.долг);
         t.putInt("\u0416\u0435\u043b\u0435\u0437\u043e\u0414\u043e\u043b\u0433\u0427\u0442\u043e", this.долгЧто.ordinal());
         Порт26.putUUID(t, "\u0416\u0435\u043b\u0435\u0437\u043e\u0414\u043e\u043b\u0433\u041a\u0442\u043e", this.долгКто);
         t.putString(
            "\u0416\u0435\u043b\u0435\u0437\u043e\u0414\u043e\u043b\u0433\u0412\u0435\u0449\u044c", BuiltInRegistries.ITEM.getKey(this.долгВещь).toString()
         );
      }

      if (this.сломана != null) {
         t.putLong("\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u043b\u043e\u043c\u0430\u043d\u0430", this.сломана.asLong());
         t.putBoolean("\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u043b\u043e\u043c\u0430\u043d\u0430\u0421\u0432\u043e\u044f", this.сломанаСвоя);
         t.putInt("\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u0417\u0435\u043c\u043b\u0438", this.сЗемли);
         t.putInt("\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u0417\u0435\u043c\u043b\u0438\u0422\u043e\u043f\u043b\u0438\u0432\u0430", this.сЗемлиТоплива);
         t.putString(
            "\u0416\u0435\u043b\u0435\u0437\u043e\u0422\u043e\u043f\u043b\u0438\u0432\u043e", BuiltInRegistries.ITEM.getKey(this.былоТопливо).toString()
         );
         if (this.сломалКто != null) {
            Порт26.putUUID(t, "\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u043b\u043e\u043c\u0430\u043b\u041a\u0442\u043e", this.сломалКто);
         }
      }
   }

   public void прочитать(CompoundTag t) {
      this.просил = t.getBooleanOr("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u0440\u043e\u0441\u0438\u043b", false);
      this.просилНужно = t.getIntOr("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u0440\u043e\u0441\u0438\u043b\u041d\u0443\u0436\u043d\u043e", 0);
      this.просилКамень = t.getBooleanOr("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u0440\u043e\u0441\u0438\u043b\u041a\u0430\u043c\u0435\u043d\u044c", false);
      this.печка = t.contains("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u0435\u0447\u043a\u0430")
         ? BlockPos.of(t.getLongOr("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u0435\u0447\u043a\u0430", 0L))
         : null;
      this.уличная = t.getBooleanOr("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u0435\u0447\u043a\u0430\u041d\u0430\u0423\u043b\u0438\u0446\u0435", false);
      this.плавит = t.contains("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u043b\u0430\u0432\u0438\u0442")
         ? BlockPos.of(t.getLongOr("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u043b\u0430\u0432\u0438\u0442", 0L))
         : null;
      this.положил = t.getIntOr("\u0416\u0435\u043b\u0435\u0437\u043e\u041f\u043e\u043b\u043e\u0436\u0438\u043b", 0);
      this.забрал = t.getIntOr("\u0416\u0435\u043b\u0435\u0437\u043e\u0417\u0430\u0431\u0440\u0430\u043b", 0);
      this.чужого = t.getIntOr("\u0416\u0435\u043b\u0435\u0437\u043e\u0427\u0443\u0436\u043e\u0433\u043e", 0);
      this.сказалУПечки = t.getBooleanOr("\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u043a\u0430\u0437\u0430\u043b\u0423\u041f\u0435\u0447\u043a\u0438", false);
      this.былоРуды = -1;
      this.долг = Порт26.hasUUID(t, "\u0416\u0435\u043b\u0435\u0437\u043e\u0414\u043e\u043b\u0433\u041a\u0442\u043e")
         ? t.getIntOr("\u0416\u0435\u043b\u0435\u0437\u043e\u0414\u043e\u043b\u0433", 0)
         : 0;
      this.долгЧто = ЗапасЖелеза.Что.values()[Math.floorMod(
         t.getIntOr("\u0416\u0435\u043b\u0435\u0437\u043e\u0414\u043e\u043b\u0433\u0427\u0442\u043e", 0), ЗапасЖелеза.Что.values().length
      )];
      this.долгКто = Порт26.hasUUID(t, "\u0416\u0435\u043b\u0435\u0437\u043e\u0414\u043e\u043b\u0433\u041a\u0442\u043e")
         ? Порт26.getUUID(t, "\u0416\u0435\u043b\u0435\u0437\u043e\u0414\u043e\u043b\u0433\u041a\u0442\u043e")
         : null;
      this.долгВещь = вещь(t.getStringOr("\u0416\u0435\u043b\u0435\u0437\u043e\u0414\u043e\u043b\u0433\u0412\u0435\u0449\u044c", ""));
      this.сломана = t.contains("\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u043b\u043e\u043c\u0430\u043d\u0430")
         ? BlockPos.of(t.getLongOr("\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u043b\u043e\u043c\u0430\u043d\u0430", 0L))
         : null;
      this.сломанаСвоя = t.getBooleanOr("\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u043b\u043e\u043c\u0430\u043d\u0430\u0421\u0432\u043e\u044f", false);
      this.сЗемли = t.getIntOr("\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u0417\u0435\u043c\u043b\u0438", 0);
      this.сЗемлиТоплива = t.getIntOr("\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u0417\u0435\u043c\u043b\u0438\u0422\u043e\u043f\u043b\u0438\u0432\u0430", 0);
      this.былоТопливо = вещь(t.getStringOr("\u0416\u0435\u043b\u0435\u0437\u043e\u0422\u043e\u043f\u043b\u0438\u0432\u043e", ""));
      this.сломалКто = Порт26.hasUUID(t, "\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u043b\u043e\u043c\u0430\u043b\u041a\u0442\u043e")
         ? Порт26.getUUID(t, "\u0416\u0435\u043b\u0435\u0437\u043e\u0421\u043b\u043e\u043c\u0430\u043b\u041a\u0442\u043e")
         : null;
      this.пересчитать();
   }

   private static Item вещь(String имя) {
      Identifier id = имя.isEmpty() ? null : Identifier.tryParse(имя);
      return id == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(id);
   }

   public static enum Что {
      СЛИТКИ,
      РУДА,
      ТОПЛИВО;
   }
}
