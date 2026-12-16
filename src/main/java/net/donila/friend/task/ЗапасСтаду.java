package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЗоныИгрока;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Животноводство (12.12, игрок: «все для этого он должен искать сам»): запасы для стада.
 *  - корм зверям в наших загонах (и диким, которых поведёт в свой загон), если в мешке меньше 4:
 *    из своих сундуков у дома → спелые пшеница/морковь/картошка/свёкла до 48 бл от дома (сажает заново) →
 *    семена из травы (рвёт траву) → нет ничего — просит игрока (не чаще раза в 5 мин);
 *  - доски/брёвна на загон из своих сундуков (загон говорит, сколько надо);
 *  - звери в загонах у дома есть, а «Животноводство» или нужный узел закрыт — раз в 10 мин говорит игроку, что открыть.
 * Днём и в сумерки. Звери «в наших загонах» — свой загон Бори, ферма игрока из настроек или огороженный двор у дома
 * (до {@link ЧьиЖивотные#ФЕРМА_ДАЛЬ} бл), не чужой. Дикие на воле — не наши.
 */
public final class ЗапасСтаду implements Task {
    public static final Identifier НЕТ_КОРМА = McFriend.id("herd_feed_need");
    public static final Identifier НАВЫК = McFriend.id("herd_need_skill");
    static final int ДАЛЬ = 48;
    static final int ТРАВА_ДАЛЬ = 24;
    static final int КОРМА_МАЛО = 4;
    static final int КОРМА_БРАТЬ = 16;
    static final long СМОТРЕТЬ_КАЖДЫЕ = 200L;
    static final long ПРОСИТЬ_КАЖДЫЕ = 6000L;
    static final long НАВЫК_КАЖДЫЕ = 12000L;
    static final int ДОЛЬШЕ_НЕЛЬЗЯ = 2400;
    /** для теста: смотреть без паузы */
    public static volatile boolean СРАЗУ;

    private static final Map<UUID, Integer> ДЕРЕВО = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ПРОСИЛ = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> НАВЫК_В = new ConcurrentHashMap<>();
    /** культура → что с неё падает (ванильные) */
    private static final Map<String, List<String>> ДАЁТ = Map.of(
        "wheat", List.of("wheat", "wheat_seeds"), "carrots", List.of("carrot"), "potatoes", List.of("potato"), "beetroots", List.of("beetroot", "beetroot_seeds"));

    enum Шаг { СУНДУК, ГРЯДКА, ТРАВА, ВСЁ }

    private Шаг шаг = Шаг.ВСЁ;
    private final ArrayDeque<BlockPos> цели = new ArrayDeque<>();
    private Predicate<ItemStack> что = s -> false;
    private ToIntFunction<ItemStack> вес = s -> 1;
    private int осталось;
    private String зачем = "";
    private final ДоСундука сундук = new ДоСундука();
    private boolean уСундука;
    private final Посылка посылка = new Посылка();
    private long смотрелВ = Long.MIN_VALUE / 2;
    private int начал, застрял, сделал;
    private boolean кончил = true;

    @Override
    public String name() {
        return switch (this.шаг) {
            case СУНДУК -> "берёт из сундука " + this.зачем;
            case ГРЯДКА -> "срывает корм для зверей";
            case ТРАВА -> "рвёт траву на семена";
            default -> "запасается для зверей";
        };
    }

    @Override
    public int rank() {
        return 1;
    }

    // ---------- общее для стада ----------

    /** день или сумерки (до 13800) */
    public static boolean светло(ServerLevel мир) {
        long t = мир.getOverworldClockTime() % 24000L;
        return мир.isBrightOutside() || t >= 12000L && t < 13800L;
    }

    /** узел herd, который отвечает за разведение этого зверя */
    public static String узел(Animal ж) {
        if (ж instanceof Chicken) return "куры";
        if (ж instanceof Cow || ж instanceof Sheep) return "коровы";
        if (ж instanceof Pig || ж instanceof Rabbit) return "свиньи";
        return "";
    }

    /** Зверь в нашем загоне: свой загон Бори, ферма игрока или огороженный двор у дома (не чужой). */
    public static boolean вНашемЗагоне(BoryaEntity who, ServerLevel мир, Animal ж, Загон.Пен пен) {
        if (пен != null && пен.внутри(ж)) return true;
        if (ЗоныИгрока.наФерме(who, ж.blockPosition())) return true;
        return ЧьиЖивотные.вЗагоне(мир, ж) && !ЧьиЖивотные.чужое(who, ж);
    }

    /** Звери (курицы, коровы, овцы, свиньи, кролики) в наших загонах до {@link ЧьиЖивотные#ФЕРМА_ДАЛЬ} бл от дома. */
    public static List<Animal> вЗагонах(BoryaEntity who, ServerLevel мир) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) return List.of();
        int r = ЧьиЖивотные.ФЕРМА_ДАЛЬ;
        AABB рамка = new AABB(дом.x() - r, дом.низ() - 8, дом.z() - r, дом.x() + r, дом.верх() + 8, дом.z() + r);
        Загон.Пен пен = Загон.свой(who);
        return мир.getEntitiesOfClass(Animal.class, рамка, ж -> ж.isAlive() && ЧьиЖивотные.стадное(ж) && вНашемЗагоне(who, мир, ж, пен));
    }

    /** Звери, которым нужен корм: в наших загонах (узел вида открыт) и дикие, которых можно привести в загон. По одному на вид. */
    static List<Animal> кормить(BoryaEntity who, ServerLevel мир) {
        Map<Class<?>, Animal> виды = new LinkedHashMap<>();
        for (Animal ж : вЗагонах(who, мир)) if (OpenSkills.открыт("herd", узел(ж))) виды.putIfAbsent(ж.getClass(), ж);
        if (OpenSkills.открыт("herd", "поводок")) for (Animal ж : НаПоводке.дикие(who, мир)) if (OpenSkills.открыт("herd", узел(ж))) виды.putIfAbsent(ж.getClass(), ж);
        return new ArrayList<>(виды.values());
    }

    static boolean дерево(ItemStack s) {
        return ДеревянныеВещи.доска(s) || ДеревянныеВещи.бревно(s);
    }

    static int вДосках(ItemStack s) {
        return ДеревянныеВещи.бревно(s) ? 4 : 1;
    }

    /**
     * Загону не хватает досок. Запоминает, сколько надо; true — в своих сундуках у дома дерева хватит (сходит сам, просить не надо).
     */
    public static boolean нужноДерево(BoryaEntity who, int досок) {
        if (!(who.level() instanceof ServerLevel мир) || who.дом().дом() == null) return false;
        if (досок <= 0) { ДЕРЕВО.remove(who.getUUID()); return false; }
        ДЕРЕВО.put(who.getUUID(), досок);
        int есть = 0;
        for (BlockPos p : ПорядокВСундуках.свои(мир, who, who.дом().дом())) {
            Container я = Box.at(мир, p);
            if (я == null) continue;
            for (int i = 0; i < я.getContainerSize(); i++) if (дерево(я.getItem(i))) есть += вДосках(я.getItem(i)) * я.getItem(i).getCount();
        }
        return есть >= досок;
    }

    // ---------- когда браться ----------

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who)) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < (СРАЗУ ? 40L : Привычки.реже(who, Привычки.Дело.ФЕРМА, СМОТРЕТЬ_КАЖДЫЕ))) return false;
        this.смотрелВ = сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !светло(мир) || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > ДАЛЬ + 16) return false;
        this.подсказать(who, мир, сейчас);
        if (!НовыеВетки.открыта("herd")) return false;
        UUID я = who.getUUID();
        // дерево на загон
        Integer досок = ДЕРЕВО.get(я);
        if (досок != null) {
            int вМешке = ДеревянныеВещи.вМешке(who).вДосках();
            if (вМешке >= досок || !OpenSkills.открыт("herd", "загон") || Загон.свой(who) != null) ДЕРЕВО.remove(я); // загон уже стоит — доски не нужны
            else if (this.изСундуков(who, мир, дом, ЗапасСтаду::дерево, ЗапасСтаду::вДосках, досок - вМешке, "дерево на загон")) return true;
        }
        // корм
        for (Animal ж : кормить(who, мир)) {
            Predicate<ItemStack> корм = ж::isFood;
            if (Загон.сколько(who.bag(), корм) >= КОРМА_МАЛО) continue;
            String вид = ж.getType().getDescription().getString();
            if (this.изСундуков(who, мир, дом, корм, s -> 1, КОРМА_БРАТЬ, "корм (" + вид + ")")) return true;
            if (this.сГрядок(who, мир, дом, корм, вид)) return true;
            if (корм.test(new ItemStack(Загон.вещь("wheat_seeds"))) && this.изТравы(who, мир, дом)) return true;
            if (сейчас - ПРОСИЛ.getOrDefault(я, Long.MIN_VALUE / 2) >= ПРОСИТЬ_КАЖДЫЕ) {
                ПРОСИЛ.put(я, сейчас);
                boolean сказал = СвоиРеплики.сказать(who, НЕТ_КОРМА, this);
                McFriend.LOGGER.info("Боря: стадо — корма для {} нет (мешок, сундуки, грядки, трава), прошу; сказал={}", вид, сказал);
            }
        }
        return false;
    }

    /** В загонах у дома звери, а ветка или узел закрыт — говорит игроку, что открыть. */
    private void подсказать(BoryaEntity who, ServerLevel мир, long сейчас) {
        if (сейчас - НАВЫК_В.getOrDefault(who.getUUID(), Long.MIN_VALUE / 2) < НАВЫК_КАЖДЫЕ) return;
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.distanceTo(who) > 16.0) return;
        boolean ветка = НовыеВетки.открыта("herd");
        String нужно = null;
        for (Animal ж : вЗагонах(who, мир)) {
            if (!ветка) { нужно = "ветка «Животноводство»"; break; }
            if (!OpenSkills.открыт("herd", узел(ж))) { нужно = "узел herd." + узел(ж); break; }
        }
        if (нужно == null) return;
        НАВЫК_В.put(who.getUUID(), сейчас);
        boolean сказал = СвоиРеплики.сказать(who, НАВЫК, this);
        McFriend.LOGGER.info("Боря: стадо — в загонах есть звери, а не открыт {}; подсказал={}", нужно, сказал);
    }

    private boolean изСундуков(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом, Predicate<ItemStack> что, ToIntFunction<ItemStack> вес, int надо, String зачем) {
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos p : ПорядокВСундуках.свои(мир, who, дом)) {
            Container я = Box.at(мир, p);
            if (я == null) continue;
            boolean есть = false;
            for (int i = 0; i < я.getContainerSize() && !есть; i++) есть = !я.getItem(i).isEmpty() && что.test(я.getItem(i));
            if (!есть) continue;
            double d = who.position().distanceTo(Vec3.atCenterOf(p));
            if (d < ближе) { ближе = d; лучший = p; }
        }
        if (лучший == null) return false;
        this.цели.clear();
        this.цели.add(лучший);
        this.что = что;
        this.вес = вес;
        this.осталось = надо;
        this.зачем = зачем;
        this.шаг = Шаг.СУНДУК;
        McFriend.LOGGER.info("Боря: стадо — {}: беру из сундука {}", зачем, лучший.toShortString());
        return true;
    }

    private boolean сГрядок(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом, Predicate<ItemStack> корм, String вид) {
        List<BlockPos> все = new ArrayList<>();
        int cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        for (int dx = -ДАЛЬ; dx <= ДАЛЬ; dx++) for (int dz = -ДАЛЬ; dz <= ДАЛЬ; dz++) {
            int x = cx + dx, z = cz + dz;
            if (!мир.hasChunk(x >> 4, z >> 4)) continue;
            int y = Грядка.верх(мир, x, z);
            for (int k = 0; k <= 1; k++) {
                BlockPos p = new BlockPos(x, y + k, z);
                BlockState s = мир.getBlockState(p);
                if (!(s.getBlock() instanceof CropBlock c) || !c.isMaxAge(s)) continue;
                List<String> даёт = ДАЁТ.get(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath());
                if (даёт == null || !BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals("minecraft")) continue;
                if (даёт.stream().anyMatch(id -> корм.test(new ItemStack(Загон.вещь(id))))) все.add(p);
            }
        }
        if (все.isEmpty()) return false;
        this.цели.clear();
        BlockPos от = who.blockPosition();
        while (!все.isEmpty() && this.цели.size() < 8) {
            final BlockPos о = от;
            BlockPos б = все.stream().min(Comparator.comparingDouble(x -> x.distSqr(о))).get();
            все.remove(б);
            this.цели.add(б);
            от = б;
        }
        this.что = корм;
        this.шаг = Шаг.ГРЯДКА;
        this.зачем = вид;
        McFriend.LOGGER.info("Боря: стадо — корм для {}: спелого на грядках {}, сорву {}", вид, все.size() + this.цели.size(), this.цели.size());
        return true;
    }

    static boolean трава(BlockState s) {
        String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        return id.equals("short_grass") || id.equals("tall_grass") || id.equals("fern") || id.equals("large_fern") || id.equals("grass");
    }

    private boolean изТравы(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом) {
        List<BlockPos> все = new ArrayList<>();
        BlockPos ц = who.blockPosition();
        for (int dx = -ТРАВА_ДАЛЬ; dx <= ТРАВА_ДАЛЬ; dx++) for (int dz = -ТРАВА_ДАЛЬ; dz <= ТРАВА_ДАЛЬ; dz++) {
            int x = ц.getX() + dx, z = ц.getZ() + dz;
            if (!мир.hasChunk(x >> 4, z >> 4) || Math.hypot(x - дом.x(), z - дом.z()) > ДАЛЬ) continue;
            int y = Грядка.верх(мир, x, z);
            for (int k = 1; k <= 2; k++) {
                BlockPos p = new BlockPos(x, y + k, z);
                if (трава(мир.getBlockState(p)) && !трава(мир.getBlockState(p.below()))) { все.add(p); break; }
            }
        }
        if (все.isEmpty()) return false;
        this.цели.clear();
        BlockPos от = ц;
        while (!все.isEmpty() && this.цели.size() < 40) {
            final BlockPos о = от;
            BlockPos б = все.stream().min(Comparator.comparingDouble(x -> x.distSqr(о))).get();
            все.remove(б);
            this.цели.add(б);
            от = б;
        }
        this.что = s -> s.is(Загон.вещь("wheat_seeds"));
        this.шаг = Шаг.ТРАВА;
        McFriend.LOGGER.info("Боря: стадо — корма нет, рву траву на семена: травы рядом {}", this.цели.size());
        return true;
    }

    // ---------- дело ----------

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.шаг == Шаг.ВСЁ || this.цели.isEmpty();
        this.начал = who.tickCount;
        this.застрял = 0;
        this.сделал = 0;
        this.уСундука = false;
        this.посылка.сброс();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        if (who.tickCount - this.начал > ДОЛЬШЕ_НЕЛЬЗЯ) { this.конец("долго"); return; }
        switch (this.шаг) {
            case СУНДУК -> this.сундук(мир, who);
            case ГРЯДКА, ТРАВА -> this.рвать(мир, who);
            default -> this.конец("");
        }
    }

    private void сундук(ServerLevel мир, BoryaEntity who) {
        BlockPos p = this.цели.peek();
        if (p == null) { this.конец(""); return; }
        if (!this.уСундука) { this.сундук.начать(who, p); this.уСундука = true; }
        ДоСундука.Итог итог = this.сундук.тик(мир, who, ящик -> this.взятьИз(who, ящик));
        if (итог == ДоСундука.Итог.ИДЁТ) return;
        this.конец(итог == ДоСундука.Итог.ГОТОВО ? "взял из сундука" : "до сундука не дошёл");
    }

    private void взятьИз(BoryaEntity who, Container ящик) {
        if (!(who.bag() instanceof SimpleContainer мешок)) return;
        int взял = 0;
        for (int i = 0; i < ящик.getContainerSize() && this.осталось > 0; i++) {
            ItemStack s = ящик.getItem(i);
            if (s.isEmpty() || !this.что.test(s)) continue;
            int в = Math.max(1, this.вес.applyAsInt(s));
            int штук = Math.min(s.getCount(), (this.осталось + в - 1) / в);
            ItemStack к = s.split(штук);
            ItemStack ост = мешок.addItem(к);
            if (!ост.isEmpty()) { s.grow(ост.getCount()); штук -= ост.getCount(); }
            this.осталось -= штук * в;
            взял += штук;
            if (!ост.isEmpty()) break;
        }
        ящик.setChanged();
        McFriend.LOGGER.info("Боря: стадо — {}: взял {} шт.", this.зачем, взял);
    }

    private void рвать(ServerLevel мир, BoryaEntity who) {
        BlockPos p = this.цели.peek();
        if (p == null || this.шаг == Шаг.ТРАВА && Загон.сколько(who.bag(), this.что) >= КОРМА_МАЛО + 2) {
            this.конец(this.шаг == Шаг.ТРАВА ? "семян набрал" : "сорвал");
            return;
        }
        BlockState s = мир.getBlockState(p);
        boolean годно = this.шаг == Шаг.ТРАВА ? трава(s) : s.getBlock() instanceof CropBlock c && c.isMaxAge(s);
        if (!годно) { this.цели.poll(); return; }
        Vec3 ц = Vec3.atCenterOf(p);
        if (Math.hypot(who.getX() - ц.x, who.getZ() - ц.z) > 2.3 || Math.abs(who.getY() - p.getY()) > 2.5) {
            if (++this.застрял > 200) { this.цели.poll(); this.застрял = 0; this.посылка.сброс(); return; }
            this.посылка.к(who, p, ц, 1.0);
            return;
        }
        who.stop();
        this.застрял = 0;
        who.getLookControl().setLookAt(ц.x, ц.y, ц.z);
        if (who.tickCount % 5 != 0) return;
        this.цели.poll();
        List<ItemStack> дроп = Block.getDrops(s, мир, p, null);
        boolean наПосадку = false;
        ItemStack семя = new ItemStack(s.getBlock().asItem());
        for (ItemStack st : дроп) {
            if (this.шаг == Шаг.ГРЯДКА && !наПосадку && st.is(семя.getItem())) { st.shrink(1); наПосадку = true; }
            if (st.isEmpty()) continue;
            ItemStack ост = who.bag() instanceof SimpleContainer м ? м.addItem(st) : st;
            if (!ост.isEmpty()) Block.popResource(мир, p, ост);
        }
        мир.levelEvent(2001, p, Block.getId(s));
        if (this.шаг == Шаг.ГРЯДКА && s.getBlock() instanceof CropBlock c && наПосадку) {
            мир.setBlockAndUpdate(p, c.getStateForAge(0));
            мир.playSound(null, p, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0f, 1.0f);
        } else {
            мир.destroyBlock(p, false);
        }
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        this.сделал++;
    }

    private void конец(String почему) {
        if (this.кончил) return;
        this.кончил = true;
        if (!почему.isEmpty()) McFriend.LOGGER.info("Боря: стадо — запасы: {} ({}, сделал {})", почему, this.шаг, this.сделал);
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        if (this.уСундука) this.уСундука = false;
        this.кончил = true;
        this.шаг = Шаг.ВСЁ;
        this.цели.clear();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
