package net.donila.friend.wood;

import net.donila.friend.port.Порт26;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.world.phys.Vec3;

public final class Request {
   public UUID чей;
   public BlockPos откуда;
   public int сколько;
   public int нарублено;
   public Request.Шаг шаг = Request.Шаг.ТОПОР;
   public BlockPos дерево;
   public final LongArrayList брёвнаДерева = new LongArrayList();
   public boolean деревоГигант;
   public boolean деревоТвоё;
   public boolean можноТвоё;
   public boolean руками;
   public boolean просилТопор;
   public long ждётДо = -1L;
   public boolean заМной;
   public boolean далеко;
   public String бросил = "";
   public final LongOpenHashSet нельзя = new LongOpenHashSet();
   public final List<BlockPos> столб = new ArrayList<>();
   public final List<BlockPos> мост = new ArrayList<>();
   public final List<BlockPos> ямки = new ArrayList<>();
   public BlockPos сундук;
   public int вСундуке;
   public boolean ужеГоворил;
   public int выбрано;
   public String вопрос = "";
   public String ответ = "";
   public boolean помощь;
   public boolean взялсяРядом;
   public boolean далекоСказал;
   public boolean ушёл;
   public boolean убежал;
   public boolean другаяСказал;
   public boolean спал;
   public long ждуСпускаДо = -1L;
   public boolean ждалСпуска;
   public long неРаньше = -1L;
   public boolean столбКТебе;
   public boolean мимоТебя;
   public boolean себе;
   public int кубик;
   public static final int ПРОСИТ = 1;
   public static final int САМ = 2;
   public boolean делаетТопор;
   public int тебе = -1;
   public int себеНадо;
   public int своих;
   public int своихПалок;
   public boolean сменилась;
   public int переменБыло = -1;
   public Vec3 идуОткуда;
   public static final String ТОПОР = "\u0442\u043e\u043f\u043e\u0440";
   public static final String ТВОЁ = "\u0442\u0432\u043e\u0451";
   public static final String СУНДУК = "\u0441\u0443\u043d\u0434\u0443\u043a";
   public static final String РУКАМИ = "\u0440\u0443\u043a\u0430\u043c\u0438";
   public static final String МОЖНО = "\u043c\u043e\u0436\u043d\u043e";
   public static final String НЕЛЬЗЯ = "\u043d\u0435\u043b\u044c\u0437\u044f";
   public static final String ОТДАЙ = "\u043e\u0442\u0434\u0430\u0439";
   public static final String ПУСТЬ = "\u043f\u0443\u0441\u0442\u044c";

   public Request(UUID чей, BlockPos откуда) {
      this.чей = чей;
      this.откуда = откуда.immutable();
   }

   public boolean идёт() {
      return this.шаг != Request.Шаг.ДОЛОЖИТЬ && this.шаг != Request.Шаг.ПРИ_ВСТРЕЧЕ && this.шаг != Request.Шаг.МЕСТО;
   }

   public CompoundTag save() {
      CompoundTag t = new CompoundTag();
      Порт26.putUUID(t, "who", this.чей);
      t.putLong("from", this.откуда.asLong());
      t.putInt("want", this.сколько);
      t.putInt("have", this.нарублено);
      t.putString("step", this.шаг.name());
      if (this.дерево != null) {
         t.putLong("tree", this.дерево.asLong());
      }

      t.putBoolean("yours", this.можноТвоё);
      t.putBoolean("hands", this.руками);
      t.putBoolean("asked", this.просилТопор);
      t.putLong("until", this.ждётДо);
      t.putBoolean("follow", this.заМной);
      t.putBoolean("far", this.далеко);
      t.putString("quit", this.бросил);
      t.put("no", new LongArrayTag(this.нельзя.toLongArray()));
      t.put("pillar", new LongArrayTag(this.столб.stream().mapToLong(BlockPos::asLong).toArray()));
      t.put("bridge", new LongArrayTag(this.мост.stream().mapToLong(BlockPos::asLong).toArray()));
      t.put("holes", new LongArrayTag(this.ямки.stream().mapToLong(BlockPos::asLong).toArray()));
      if (this.сундук != null) {
         t.putLong("chest", this.сундук.asLong());
         t.putInt("inChest", this.вСундуке);
      }

      t.putBoolean("already", this.ужеГоворил);
      t.putInt("chosen", this.выбрано);
      t.putString("question", this.вопрос);
      t.putString("answer", this.ответ);
      t.putBoolean("slept", this.спал);
      t.putBoolean("help", this.помощь);
      t.put("treeLogs", new LongArrayTag(this.брёвнаДерева.toLongArray()));
      t.putBoolean("treeGiant", this.деревоГигант);
      t.putBoolean("treeYours", this.деревоТвоё);
      t.putBoolean("helpStarted", this.взялсяРядом);
      t.putBoolean("helpFarSaid", this.далекоСказал);
      t.putBoolean("helpYouLeft", this.ушёл);
      t.putBoolean("helpYouRan", this.убежал);
      t.putLong("waitDown", this.ждуСпускаДо);
      t.putBoolean("waitedDown", this.ждалСпуска);
      t.putLong("notBefore", this.неРаньше);
      t.putBoolean("pillarToYou", this.столбКТебе);
      t.putBoolean("pastYou", this.мимоТебя);
      t.putBoolean("self", this.себе);
      t.putInt("die", this.кубик);
      t.putBoolean("makeAxe", this.делаетТопор);
      t.putInt("yourShare", this.тебе);
      t.putInt("selfNeed", this.себеНадо);
      t.putInt("ownLogs", this.своих);
      t.putInt("ownSticks", this.своихПалок);
      return t;
   }

   public static Request load(CompoundTag t) {
      Request р = new Request(Порт26.getUUID(t, "who"), BlockPos.of(t.getLongOr("from", 0L)));
      р.сколько = t.getIntOr("want", 0);
      р.нарублено = t.getIntOr("have", 0);

      try {
         р.шаг = Request.Шаг.valueOf(t.getStringOr("step", ""));
      } catch (IllegalArgumentException var7) {
         р.шаг = Request.Шаг.ИСКАТЬ;
      }

      р.дерево = t.getLong("tree").map(BlockPos::of).orElse(null);
      р.можноТвоё = t.getBooleanOr("yours", false);
      р.руками = t.getBooleanOr("hands", false);
      р.просилТопор = t.getBooleanOr("asked", false);
      р.ждётДо = t.getLongOr("until", 0L);
      р.заМной = t.getBooleanOr("follow", false);
      р.далеко = t.getBooleanOr("far", false);
      р.бросил = t.getStringOr("quit", "");

      for (long к : t.getLongArray("no").orElse(new long[0])) {
         р.нельзя.add(к);
      }

      for (long к : t.getLongArray("bridge").orElse(new long[0])) {
         р.мост.add(BlockPos.of(к));
      }

      for (long к : t.getLongArray("pillar").orElse(new long[0])) {
         р.столб.add(BlockPos.of(к));
      }

      for (long к : t.getLongArray("holes").orElse(new long[0])) {
         р.ямки.add(BlockPos.of(к));
      }

      if (t.getLong("chest").isPresent()) {
         р.сундук = BlockPos.of(t.getLongOr("chest", 0L));
         р.вСундуке = t.getIntOr("inChest", 0);
      }

      р.ужеГоворил = t.getBooleanOr("already", false);
      р.выбрано = t.getIntOr("chosen", 0);
      р.вопрос = t.getStringOr("question", "");
      р.ответ = t.getStringOr("answer", "");
      р.спал = t.getBooleanOr("slept", false);
      р.помощь = t.getBooleanOr("help", false);

      for (long к : t.getLongArray("treeLogs").orElse(new long[0])) {
         р.брёвнаДерева.add(к);
      }

      р.деревоГигант = t.getBooleanOr("treeGiant", false);
      р.деревоТвоё = t.getBooleanOr("treeYours", false);
      р.взялсяРядом = t.getBooleanOr("helpStarted", false);
      р.далекоСказал = t.getBooleanOr("helpFarSaid", false);
      р.ушёл = t.getBooleanOr("helpYouLeft", false);
      р.убежал = t.getBooleanOr("helpYouRan", false);
      р.ждуСпускаДо = t.contains("waitDown") ? t.getLongOr("waitDown", 0L) : -1L;
      р.ждалСпуска = t.getBooleanOr("waitedDown", false);
      р.неРаньше = t.contains("notBefore") ? t.getLongOr("notBefore", 0L) : -1L;
      р.столбКТебе = t.getBooleanOr("pillarToYou", false);
      р.мимоТебя = t.getBooleanOr("pastYou", false);
      р.себе = t.getBooleanOr("self", false);
      р.кубик = t.getIntOr("die", 0);
      р.делаетТопор = t.getBooleanOr("makeAxe", false);
      р.тебе = t.contains("yourShare") ? t.getIntOr("yourShare", 0) : -1;
      р.себеНадо = t.getIntOr("selfNeed", 0);
      р.своих = t.getIntOr("ownLogs", 0);
      р.своихПалок = t.getIntOr("ownSticks", 0);
      return р;
   }

   public static enum Шаг {
      ТОПОР,
      ИСКАТЬ,
      СПРОСИТЬ,
      ИДТИ,
      РУБИТЬ,
      СПУСК,
      ОТДАТЬ,
      СУНДУК,
      ПРЯТАТЬСЯ,
      ДОЛОЖИТЬ,
      ПРИ_ВСТРЕЧЕ,
      МЕСТО,
      ЖДАТЬ,
      КРАФТ;
   }
}
