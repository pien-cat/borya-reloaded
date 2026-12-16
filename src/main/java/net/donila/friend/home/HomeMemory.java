package net.donila.friend.home;

import net.donila.friend.port.Порт26;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySelector;

public final class HomeMemory {
   public static final int КАЖДЫЕ = 200;
   private static final int РАДИУС = 48;
   private static final int ВИДНО = 44;
   private static final double ИГРОК_ДАЛЬШЕ = 128.0;
   private static final double ТОТ_ЖЕ = 3.0;
   public static final String НАШЁЛ = "\u0434\u043e\u043c \u043d\u0430\u0448\u0451\u043b";
   public static final String ПЕРЕЕЗД = "\u0434\u043e\u043c \u043f\u0435\u0440\u0435\u0435\u0437\u0434";
   public static final String СТУПЕНЬ = "\u0434\u043e\u043c \u0441\u0442\u0443\u043f\u0435\u043d\u044c";
   private HomeMemory.Дом дом;
   private HomeMemory.Дом ждёт;
   private int тиков;
   private List<HomeGuess.Оценка> последние = List.of();
   private ServerPlayer игрок;
   static final double ДРУГИЕ_ЗА = 0.5;
   static final int НОЧЕЙ_ПОДРЯД = 2;
   static final long НЕ_БЫЛ = 72000L;
   static final double БЫЛ_У = 16.0;
   private int ночей;
   private double другойX;
   private double другойZ;
   private long день = -1L;

   public HomeMemory.Дом дом() {
      return this.дом;
   }

   public void поставить(HomeMemory.Дом дом) {
      this.дом = дом;
      this.ждёт = null;
   }

   public void забыть() {
      this.дом = null;
      this.ждёт = null;
      this.ночей = 0;
   }

   public List<HomeGuess.Оценка> последние() {
      return this.последние;
   }

   public ServerPlayer игрок() {
      return this.игрок;
   }

   public boolean tick(BoryaEntity who) {
      if (++this.тиков >= 200 && who.level() instanceof ServerLevel мир) {
         this.тиков = 0;
         if (мир.getNearestPlayer(who.getX(), who.getY(), who.getZ(), 128.0, EntitySelector.NO_SPECTATORS) instanceof ServerPlayer игрок && игрок.isAlive()) {
            this.проверить(who, игрок);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void проверить(BoryaEntity who, ServerPlayer игрок) {
      ServerLevel мир = игрок.level();
      long сейчас = мир.getGameTime();
      List<HomeGuess.Оценка> рядом = HomeGuess.оценить(мир, игрок.blockPosition(), 48, игрок);
      this.последние = рядом;
      this.игрок = игрок;
      this.ночи(игрок, рядом);
      HomeMemory.Дом предложено = this.предложить(игрок, рядом, сейчас);
      if (одно(предложено, this.дом)) {
         this.дом = предложено;
         this.ждёт = null;
      } else if (this.ждёт != null && одно(предложено, this.ждёт)) {
         this.записать(who, this.дом, предложено, сейчас);
         if (this.дом != null && предложено != null && !this.дом.тамЖе(предложено)) {
            this.ночей = 0;
         }

         this.дом = предложено;
         this.ждёт = null;
      } else {
         this.ждёт = предложено;
      }
   }

   private HomeMemory.Дом предложить(ServerPlayer игрок, List<HomeGuess.Оценка> рядом, long сейчас) {
      if (this.дом != null && this.ночей >= 2 && this.неБыл(игрок, сейчас)) {
         HomeGuess.Оценка новый = рядом.isEmpty() ? null : рядом.get(0);
         if (новый != null && новый.ступень().ordinal() >= HomeGuess.Ступень.ПОЧТИ_ДОМ.ordinal() && !this.тот(this.дом, новый)) {
            return this.какДом(новый, игрок, сейчас);
         }
      }

      if (this.дом == null) {
         for (HomeGuess.Оценка о : рядом) {
            if (о.есть(HomeGuess.Улика.НОЧУЕТ)) {
               return this.какДом(о, игрок, сейчас);
            }
         }
      }

      boolean видно = this.дом != null && this.видно(this.дом, игрок);
      BlockPos кровать = Порт26.respawnDim(игрок) == игрок.level().dimension() ? Порт26.respawnPos(игрок) : null;
      if (this.дом != null && !видно && кровать != null && Math.hypot(кровать.getX() + 0.5 - this.дом.x(), кровать.getZ() + 0.5 - this.дом.z()) <= 9.0) {
         return this.дом;
      } else {
         HomeMemory.Дом нынешний = this.дом;
         if (видно) {
            HomeGuess.Оценка найден = null;

            for (HomeGuess.Оценка оx : рядом) {
               if (this.тот(this.дом, оx)) {
                  найден = оx;
                  break;
               }
            }

            нынешний = найден != null
               ? this.какДом(найден, игрок, сейчас)
               : new HomeMemory.Дом(
                  this.дом.x(),
                  this.дом.z(),
                  this.дом.низ(),
                  this.дом.верх(),
                  this.дом.углыX(),
                  this.дом.углыZ(),
                  HomeGuess.Ступень.ПОСТРОЙКА,
                  0.0,
                  false,
                  this.дом.с(),
                  this.дом.чей()
               );
         }

         HomeGuess.Оценка лучший = рядом.isEmpty() ? null : рядом.get(0);
         return лучший == null
               || лучший.ступень().ordinal() < HomeGuess.Ступень.ПОЧТИ_ДОМ.ordinal()
               || нынешний != null && (this.тот(нынешний, лучший) || !(лучший.вероятность() * 0.5 > нынешний.вероятность() + 0.05))
            ? нынешний
            : this.какДом(лучший, игрок, сейчас);
      }
   }

   private void ночи(ServerPlayer игрок, List<HomeGuess.Оценка> рядом) {
      long день = игрок.level().getOverworldClockTime() / 24000L;
      if (this.день < 0L || день < this.день) {
         this.день = день;
      } else if (день != this.день) {
         HomeGuess.Оценка там = null;
         if (this.дом != null && день - this.день == 1L) {
            for (HomeGuess.Оценка о : рядом) {
               if (о.есть(HomeGuess.Улика.НОЧУЕТ) && о.ступень().ordinal() >= HomeGuess.Ступень.ПОЧТИ_ДОМ.ordinal() && !this.тот(this.дом, о)) {
                  там = о;
                  break;
               }
            }
         }

         if (там == null) {
            this.ночей = 0;
         } else {
            double cx = 0.0;
            double cz = 0.0;
            int n = там.зона().x().length;

            for (int i = 0; i < n; i++) {
               cx += там.зона().x()[i] / n;
               cz += там.зона().z()[i] / n;
            }

            this.ночей = this.ночей > 0 && Math.hypot(cx - this.другойX, cz - this.другойZ) <= 9.0 ? this.ночей + 1 : 1;
            this.другойX = cx;
            this.другойZ = cz;
         }

         this.день = день;
      }
   }

   private boolean неБыл(ServerPlayer игрок, long сейчас) {
      long был = Presence.of(игрок.level()).последний(игрок.getUUID(), this.дом.x(), this.дом.z(), this.дом.низ(), this.дом.верх(), 16.0);
      return был == Long.MIN_VALUE || сейчас - был >= 72000L;
   }

   private HomeMemory.Дом какДом(HomeGuess.Оценка о, ServerPlayer игрок, long сейчас) {
      Zones.Зона з = о.зона();
      double cx = 0.0;
      double cz = 0.0;
      float[] ux = new float[з.x().length];
      float[] uz = new float[з.z().length];

      for (int i = 0; i < ux.length; i++) {
         cx += з.x()[i] / ux.length;
         cz += з.z()[i] / uz.length;
         ux[i] = (float)з.x()[i];
         uz[i] = (float)з.z()[i];
      }

      boolean тотЖе = this.дом != null && this.тот(this.дом, о);
      HomeGuess.Ступень ступень = тотЖе ? HomeGuess.ступень(о.вероятность(), this.дом.ступень()) : о.ступень();
      return new HomeMemory.Дом(
         тотЖе ? this.дом.x() : cx,
         тотЖе ? this.дом.z() : cz,
         з.низ(),
         з.верх(),
         ux,
         uz,
         ступень,
         о.вероятность(),
         о.есть(HomeGuess.Улика.НОЧУЕТ),
         тотЖе ? this.дом.с() : сейчас,
         игрок.getUUID()
      );
   }

   private boolean тот(HomeMemory.Дом дом, HomeGuess.Оценка о) {
      if (дом == null) {
         return false;
      } else if (HomeGuess.внутри(о.зона(), дом.x(), дом.z())) {
         return true;
      } else {
         double cx = 0.0;
         double cz = 0.0;
         int n = о.зона().x().length;

         for (int i = 0; i < n; i++) {
            cx += о.зона().x()[i] / n;
            cz += о.зона().z()[i] / n;
         }

         return Math.hypot(cx - дом.x(), cz - дом.z()) <= 3.0;
      }
   }

   private boolean видно(HomeMemory.Дом дом, ServerPlayer игрок) {
      return Math.abs(дом.x() - игрок.getX()) <= 44.0
         && Math.abs(дом.z() - игрок.getZ()) <= 44.0
         && Math.abs(дом.низ() - игрок.getY()) <= 44.0
         && игрок.level().getChunkSource().getChunkNow((int)Math.floor(дом.x()) >> 4, (int)Math.floor(дом.z()) >> 4) != null;
   }

   private static boolean одно(HomeMemory.Дом а, HomeMemory.Дом б) {
      return а != null && б != null ? а.тамЖе(б) && а.ступень() == б.ступень() : а == б;
   }

   private void записать(BoryaEntity who, HomeMemory.Дом было, HomeMemory.Дом стало, long сейчас) {
      if (стало != null) {
         String где = String.format(Locale.ROOT, "%.0f %.0f", стало.x(), стало.z());
         if (было == null) {
            who.diary()
               .write(
                  сейчас,
                  "\u0434\u043e\u043c \u043d\u0430\u0448\u0451\u043b",
                  стало.ступень().слово,
                  "",
                  1,
                  "",
                  String.format(
                     Locale.ROOT,
                     "%.0f%%%s, \u0443 %s",
                     стало.вероятность() * 100.0,
                     стало.ночует() ? ", \u0442\u044b \u0442\u0443\u0442 \u043d\u043e\u0447\u0443\u0435\u0448\u044c" : "",
                     где
                  )
               );
         } else if (!было.тамЖе(стало)) {
            who.diary()
               .write(
                  сейчас,
                  "\u0434\u043e\u043c \u043f\u0435\u0440\u0435\u0435\u0437\u0434",
                  стало.ступень().слово,
                  "",
                  1,
                  "",
                  String.format(
                     Locale.ROOT,
                     "%.0f%%%s, \u0443 %s",
                     стало.вероятность() * 100.0,
                     стало.ночует() ? ", \u0442\u044b \u0442\u0443\u0442 \u043d\u043e\u0447\u0443\u0435\u0448\u044c" : "",
                     где
                  )
               );
         } else {
            who.diary()
               .write(
                  сейчас,
                  "\u0434\u043e\u043c \u0441\u0442\u0443\u043f\u0435\u043d\u044c",
                  было.ступень().слово + " \u2192 " + стало.ступень().слово,
                  "",
                  1,
                  "",
                  String.format(Locale.ROOT, "%.0f%%, \u0443 %s", стало.вероятность() * 100.0, где)
               );
         }
      }
   }

   public void save(CompoundTag tag) {
      tag.putInt("\u0414\u043e\u043c\u041d\u043e\u0447\u0435\u0439", this.ночей);
      tag.putDouble("\u0414\u043e\u043c\u0414\u0440\u0443\u0433\u043e\u0439X", this.другойX);
      tag.putDouble("\u0414\u043e\u043c\u0414\u0440\u0443\u0433\u043e\u0439Z", this.другойZ);
      tag.putLong("\u0414\u043e\u043c\u0414\u0435\u043d\u044c", this.день);
      if (this.дом != null) {
         CompoundTag д = new CompoundTag();
         д.putDouble("x", this.дом.x());
         д.putDouble("z", this.дом.z());
         д.putInt("\u043d\u0438\u0437", this.дом.низ());
         д.putInt("\u0432\u0435\u0440\u0445", this.дом.верх());
         д.put("\u0443\u0433\u043b\u044bX", new IntArrayTag(биты(this.дом.углыX())));
         д.put("\u0443\u0433\u043b\u044bZ", new IntArrayTag(биты(this.дом.углыZ())));
         д.putString("\u0441\u0442\u0443\u043f\u0435\u043d\u044c", this.дом.ступень().name());
         д.putDouble("\u0432\u0435\u0440\u043e\u044f\u0442\u043d\u043e\u0441\u0442\u044c", this.дом.вероятность());
         д.putBoolean("\u043d\u043e\u0447\u0443\u0435\u0442", this.дом.ночует());
         д.putLong("\u0441", this.дом.с());
         if (this.дом.чей() != null) {
            Порт26.putUUID(д, "\u0447\u0435\u0439", this.дом.чей());
         }

         tag.put("\u0414\u043e\u043c", д);
      }
   }

   public void load(CompoundTag tag) {
      this.дом = null;
      this.ждёт = null;
      this.ночей = tag.getIntOr("\u0414\u043e\u043c\u041d\u043e\u0447\u0435\u0439", 0);
      this.другойX = tag.getDoubleOr("\u0414\u043e\u043c\u0414\u0440\u0443\u0433\u043e\u0439X", 0.0);
      this.другойZ = tag.getDoubleOr("\u0414\u043e\u043c\u0414\u0440\u0443\u0433\u043e\u0439Z", 0.0);
      this.день = tag.contains("\u0414\u043e\u043c\u0414\u0435\u043d\u044c") ? tag.getLongOr("\u0414\u043e\u043c\u0414\u0435\u043d\u044c", 0L) : -1L;
      if (tag.contains("\u0414\u043e\u043c")) {
         CompoundTag д = tag.getCompoundOrEmpty("\u0414\u043e\u043c");

         HomeGuess.Ступень ступень;
         try {
            ступень = HomeGuess.Ступень.valueOf(д.getStringOr("\u0441\u0442\u0443\u043f\u0435\u043d\u044c", ""));
         } catch (IllegalArgumentException var5) {
            ступень = HomeGuess.Ступень.ПОСТРОЙКА;
         }

         this.дом = new HomeMemory.Дом(
            д.getDoubleOr("x", 0.0),
            д.getDoubleOr("z", 0.0),
            д.getIntOr("\u043d\u0438\u0437", 0),
            д.getIntOr("\u0432\u0435\u0440\u0445", 0),
            числа(д.getIntArray("\u0443\u0433\u043b\u044bX").orElse(new int[0])),
            числа(д.getIntArray("\u0443\u0433\u043b\u044bZ").orElse(new int[0])),
            ступень,
            д.getDoubleOr("\u0432\u0435\u0440\u043e\u044f\u0442\u043d\u043e\u0441\u0442\u044c", 0.0),
            д.getBooleanOr("\u043d\u043e\u0447\u0443\u0435\u0442", false),
            д.getLongOr("\u0441", 0L),
            Порт26.hasUUID(д, "\u0447\u0435\u0439") ? Порт26.getUUID(д, "\u0447\u0435\u0439") : null
         );
      }
   }

   private static int[] биты(float[] a) {
      int[] b = new int[a.length];

      for (int i = 0; i < a.length; i++) {
         b[i] = Float.floatToIntBits(a[i]);
      }

      return b;
   }

   private static float[] числа(int[] b) {
      float[] a = new float[b.length];

      for (int i = 0; i < b.length; i++) {
         a[i] = Float.intBitsToFloat(b[i]);
      }

      return a;
   }

   static {
      Diary.класс("\u0434\u043e\u043c \u043d\u0430\u0448\u0451\u043b", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("\u0434\u043e\u043c \u043f\u0435\u0440\u0435\u0435\u0437\u0434", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("\u0434\u043e\u043c \u0441\u0442\u0443\u043f\u0435\u043d\u044c", Diary.Класс.ВПЕЧАТЛЕНИЯ);
   }

   public record Дом(
      double x, double z, int низ, int верх, float[] углыX, float[] углыZ, HomeGuess.Ступень ступень, double вероятность, boolean ночует, long с, UUID чей
   ) {
      boolean тамЖе(HomeMemory.Дом другой) {
         return другой != null && Math.hypot(this.x - другой.x, this.z - другой.z) <= 3.0;
      }
   }
}
