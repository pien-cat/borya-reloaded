package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Садовничество, узел «Своя грядка» (garden.посадка), решение 09.12 «ферма с нуля»:
 * у дома (до 24 бл) Боря ищет ровную площадку 5×5 из травы/земли, лучше у воды, не в доме и не у твоих построек,
 * подходит, показывает её (зелёные искры по краям) и спрашивает. Ответ — колесо: «Делай грядку» / «Не тут».
 * «Да» — вскапывает мотыгой из мешка и сразу засевает семенами из мешка (сколько семян — столько клеток).
 * Если у дома уже есть пашня (9+ клеток) — новую не предлагает. Без мотыги или семян — просит их (раз в 10 мин).
 */
public final class Грядка implements Task {
    public static final Identifier ПРЕДЛОЖИТЬ = McFriend.id("garden_plot_offer");
    public static final Identifier ПРЕДЛОЖИТЬ_СУХО = McFriend.id("garden_plot_offer_dry");
    public static final Identifier ДА = McFriend.id("garden_plot_yes");
    public static final Identifier НЕТ = McFriend.id("garden_plot_no");
    public static final Identifier ПОТОМ = McFriend.id("garden_plot_later");
    public static final Identifier ГОТОВО = McFriend.id("garden_plot_done");
    public static final Identifier НЕТ_МОТЫГИ = McFriend.id("garden_plot_need_hoe");
    public static final Identifier НЕТ_СЕМЯН = McFriend.id("garden_plot_need_seeds");
    public static final Identifier МОТЫГА_СЛОМАЛАСЬ = McFriend.id("garden_plot_hoe_broke");
    static final int РАДИУС = 24;
    static final int ПОЛ = 2; // площадка 5×5
    static final int ПАШНИ_ХВАТИТ = 9;
    static final long СМОТРЕТЬ_КАЖДЫЕ = 1200L;
    static final long ПОСЛЕ_ОТКАЗА = 6000L;
    static final long ПРОСИТЬ_КАЖДЫЕ = 12000L;
    static final int ЖДАТЬ_ОТВЕТА = 1200;

    enum Шаг { ИДТИ, ЖДЁТ, ДЕЛАЕТ }

    private Шаг шаг = Шаг.ИДТИ;
    private BlockPos место;
    private boolean уВоды;
    private boolean кончил;
    private int начал, ждётС, сделал;
    private long смотрелВ = Long.MIN_VALUE / 2, можноСнова = Long.MIN_VALUE / 2, просилВ = Long.MIN_VALUE / 2;
    private final List<BlockPos> отказано = new ArrayList<>();
    private final ArrayDeque<BlockPos> план = new ArrayDeque<>();
    private final Посылка посылка = new Посылка();
    private UUID чей;

    @Override
    public String name() {
        return switch (this.шаг) {
            case ИДТИ -> "идёт показать место для грядки";
            case ЖДЁТ -> "ждёт ответа про грядку";
            case ДЕЛАЕТ -> "делает грядку";
        };
    }

    @Override
    public int rank() {
        return 1;
    }

    // ---------- для колеса ----------

    public static boolean ждёт(BoryaEntity who) {
        Грядка г = who.tasks().найти(Грядка.class);
        return г != null && who.tasks().current() == г && г.шаг == Шаг.ЖДЁТ && !г.кончил;
    }

    public static void ответ(BoryaEntity who, Player ты, boolean да) {
        Грядка г = who.tasks().найти(Грядка.class);
        if (г == null || !ждёт(who)) return;
        реплики();
        long сейчас = who.level().getGameTime();
        if (!да) {
            г.отказано.add(г.место);
            г.можноСнова = сейчас + ПОСЛЕ_ОТКАЗА;
            г.кончил = true;
            сказать(who, НЕТ, г);
            McFriend.LOGGER.info("Боря: грядка — «Не тут» ({}), поищу другое место потом", г.место.toShortString());
            return;
        }
        г.план.clear();
        г.план.addAll(клетки(who, г.место));
        if (г.план.isEmpty()) { г.кончил = true; return; }
        г.шаг = Шаг.ДЕЛАЕТ;
        г.начал = who.tickCount;
        г.чей = ты.getUUID();
        who.said().забыть(ПРЕДЛОЖИТЬ); // «Копаю!» не говорим: встаёт в очередь за предложением и звучит уже после «Готово»
        McFriend.LOGGER.info("Боря: грядка — «Делай грядку»: {} клеток в {}", г.план.size(), г.место.toShortString());
    }

    // ---------- реплики ----------

    public static void реплики() {
        загрузить(ПРЕДЛОЖИТЬ, ПРЕДЛОЖИТЬ_СУХО, ДА, НЕТ, ПОТОМ, ГОТОВО, НЕТ_МОТЫГИ, НЕТ_СЕМЯН, МОТЫГА_СЛОМАЛАСЬ);
    }

    /** Свои файлы реплик (assets/mcfriend/lines/<вид>.md) Lines сам не грузит — подкладываем один раз. */
    static void загрузить(Identifier... виды) {
        for (Identifier вид : виды) {
            if (Lines.сколько(вид) > 0) continue;
            String файл = "assets/mcfriend/lines/" + вид.getPath() + ".md";
            try (InputStream in = Lines.class.getClassLoader().getResourceAsStream(файл)) {
                if (in == null) { McFriend.LOGGER.warn("Боря: нет файла реплик {}", файл); continue; }
                List<String> строки = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList();
                Method м = Lines.class.getDeclaredMethod("разобрать", Identifier.class, List.class);
                м.setAccessible(true);
                м.invoke(null, вид, строки);
            } catch (Exception e) {
                McFriend.LOGGER.warn("Боря: реплики {} не разобрались: {}", файл, e.toString());
            }
        }
    }

    static boolean сказать(BoryaEntity who, Identifier вид, Object чья) {
        who.said().забыть(вид);
        return Remark.сказать(who, вид, чья);
    }

    // ---------- мешок ----------

    static int мотыга(Container мешок) {
        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (!s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().endsWith("_hoe")) return i;
        }
        return -1;
    }

    static CropBlock росток(ItemStack s) {
        return !s.isEmpty() && s.getItem() instanceof BlockItem bi && bi.getBlock() instanceof CropBlock c ? c : null;
    }

    static int семян(Container мешок) {
        int n = 0;
        for (int i = 0; i < мешок.getContainerSize(); i++) if (росток(мешок.getItem(i)) != null) n += мешок.getItem(i).getCount();
        return n;
    }

    static CropBlock взятьСемя(Container мешок) {
        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            CropBlock c = росток(s);
            if (c == null) continue;
            s.shrink(1);
            мешок.setChanged();
            return c;
        }
        return null;
    }

    // ---------- поиск места ----------

    static int верх(ServerLevel мир, int x, int z) {
        return мир.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }

    static boolean земля(BlockState s) {
        return s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT);
    }

    static boolean вДоме(HomeMemory.Дом дом, int x, int z, int запас) {
        float минX = Float.MAX_VALUE, максX = -Float.MAX_VALUE, минZ = Float.MAX_VALUE, максZ = -Float.MAX_VALUE;
        for (float v : дом.углыX()) { минX = Math.min(минX, v); максX = Math.max(максX, v); }
        for (float v : дом.углыZ()) { минZ = Math.min(минZ, v); максZ = Math.max(максZ, v); }
        return x >= минX - запас && x <= максX + запас && z >= минZ - запас && z <= максZ + запас;
    }

    static int пашни(ServerLevel мир, HomeMemory.Дом дом) {
        int n = 0, cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        for (int dx = -РАДИУС; dx <= РАДИУС; dx++) for (int dz = -РАДИУС; dz <= РАДИУС; dz++) {
            int x = cx + dx, z = cz + dz;
            if (!мир.hasChunk(x >> 4, z >> 4)) continue;
            int y = верх(мир, x, z);
            for (int dy = -1; dy <= 0; dy++) if (мир.getBlockState(new BlockPos(x, y + dy, z)).is(Blocks.FARMLAND)) n++;
        }
        return n;
    }

    /** Годна ли площадка 5×5 с серединой ц (ц — блок земли). */
    static boolean годна(ServerLevel мир, HomeMemory.Дом дом, BlockPos ц, Placed стройка) {
        int y = ц.getY();
        for (int dx = -ПОЛ - 1; dx <= ПОЛ + 1; dx++) for (int dz = -ПОЛ - 1; dz <= ПОЛ + 1; dz++) {
            int x = ц.getX() + dx, z = ц.getZ() + dz;
            if (!мир.hasChunk(x >> 4, z >> 4)) return false;
            BlockPos б = new BlockPos(x, y, z);
            if (стройка.есть(б) || стройка.есть(б.above())) return false;
            if (Math.abs(dx) > ПОЛ || Math.abs(dz) > ПОЛ) continue;
            if (вДоме(дом, x, z, 2) || верх(мир, x, z) != y || !земля(мир.getBlockState(б))) return false;
            BlockState над = мир.getBlockState(б.above());
            if (!над.isAir() && !(над.canBeReplaced() && над.getFluidState().isEmpty())) return false;
        }
        return true;
    }

    static boolean водаРядом(ServerLevel мир, BlockPos ц) {
        for (int dx = -ПОЛ - 3; dx <= ПОЛ + 3; dx++) for (int dz = -ПОЛ - 3; dz <= ПОЛ + 3; dz++)
            if (мир.getBlockState(ц.offset(dx, 0, dz)).is(Blocks.WATER)) return true;
        return false;
    }

    BlockPos найти(ServerLevel мир, HomeMemory.Дом дом) {
        Placed стройка = Placed.of(мир);
        int cx = (int) Math.floor(дом.x()), cz = (int) Math.floor(дом.z());
        BlockPos лучшее = null;
        double лучше = Double.MAX_VALUE;
        boolean лучшееУВоды = false;
        for (int dx = -РАДИУС; dx <= РАДИУС; dx++) for (int dz = -РАДИУС; dz <= РАДИУС; dz++) {
            if (dx * dx + dz * dz > РАДИУС * РАДИУС) continue;
            int x = cx + dx, z = cz + dz;
            if (!мир.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos ц = new BlockPos(x, верх(мир, x, z), z);
            if (Math.abs(ц.getY() - дом.низ()) > 6 || !земля(мир.getBlockState(ц))) continue;
            boolean отказ = false;
            for (BlockPos о : this.отказано) if (о.distSqr(ц) < 64) { отказ = true; break; }
            if (отказ) continue;
            double оценка = Math.sqrt(dx * dx + dz * dz);
            boolean вода = водаРядом(мир, ц);
            if (!вода) оценка += 40;
            if (оценка >= лучше || !годна(мир, дом, ц, стройка)) continue;
            лучшее = ц; лучше = оценка; лучшееУВоды = вода;
        }
        this.уВоды = лучшееУВоды;
        return лучшее;
    }

    static List<BlockPos> клетки(BoryaEntity who, BlockPos ц) {
        int семян = семян(who.bag());
        List<BlockPos> все = new ArrayList<>();
        for (int dx = -ПОЛ; dx <= ПОЛ; dx++) for (int dz = -ПОЛ; dz <= ПОЛ; dz++) все.add(ц.offset(dx, 0, dz));
        // ближние к Боре первыми, змейкой
        List<BlockPos> путь = new ArrayList<>();
        BlockPos от = who.blockPosition();
        while (!все.isEmpty() && путь.size() < семян) {
            final BlockPos о = от;
            BlockPos б = все.stream().min(Comparator.comparingDouble(x -> x.distSqr(о))).get();
            все.remove(б);
            путь.add(б);
            от = б;
        }
        return путь;
    }

    // ---------- дело ----------

    static Player хозяин(BoryaEntity who) {
        return Встречает.хозяин(who);
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт("garden", "посадка")) return false;
        long сейчас = мир.getGameTime();
        if (сейчас < this.можноСнова || сейчас - this.смотрелВ < Привычки.реже(who, Привычки.Дело.ОГОРОД, СМОТРЕТЬ_КАЖДЫЕ) || !мир.isBrightOutside()) return false;
        this.смотрелВ = сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        Player ты = хозяин(who);
        if (дом == null || ты == null || ты.distanceTo(who) > 24.0 || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > РАДИУС + 16) return false;
        if (пашни(мир, дом) >= ПАШНИ_ХВАТИТ) return false;
        BlockPos м = this.найти(мир, дом);
        if (м == null) return false;
        реплики();
        if (мотыга(who.bag()) < 0 || семян(who.bag()) < 4) {
            if (сейчас - this.просилВ >= ПРОСИТЬ_КАЖДЫЕ) {
                this.просилВ = сейчас;
                boolean сказал = сказать(who, мотыга(who.bag()) < 0 ? НЕТ_МОТЫГИ : НЕТ_СЕМЯН, this);
                McFriend.LOGGER.info("Боря: грядка — место есть ({}), но нет {}; попросил={}", м.toShortString(), мотыга(who.bag()) < 0 ? "мотыги" : "семян", сказал);
            }
            return false;
        }
        this.место = м;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.место == null;
        this.шаг = Шаг.ИДТИ;
        this.начал = who.tickCount;
        this.сделал = 0;
        this.план.clear();
        this.посылка.сброс();
        if (!this.кончил) McFriend.LOGGER.info("Боря: грядка — нашёл место {}{}, иду показать", this.место.toShortString(), this.уВоды ? " у воды" : " (воды рядом нет)");
    }

    void искры(ServerLevel мир) {
        for (int i = -ПОЛ; i <= ПОЛ; i++) for (int[] к : new int[][]{{i, -ПОЛ}, {i, ПОЛ}, {-ПОЛ, i}, {ПОЛ, i}}) {
            BlockPos б = this.место.offset(к[0], 1, к[1]);
            мир.sendParticles(ParticleTypes.HAPPY_VILLAGER, б.getX() + 0.5, б.getY() + 0.2, б.getZ() + 0.5, 1, 0.2, 0.1, 0.2, 0.0);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        Player ты = хозяин(who);
        switch (this.шаг) {
            case ИДТИ -> {
                if (who.tickCount - this.начал > 1200 || ты == null) { this.кончил = true; return; }
                BlockPos край = this.место.offset(ПОЛ + 1, 1, 0);
                if (who.position().distanceTo(Vec3.atCenterOf(край)) > 2.5) {
                    this.посылка.к(who, край, Vec3.atCenterOf(край), 1.0);
                    return;
                }
                who.stop();
                this.шаг = Шаг.ЖДЁТ;
                this.ждётС = who.tickCount;
                boolean сказал = сказать(who, this.уВоды ? ПРЕДЛОЖИТЬ : ПРЕДЛОЖИТЬ_СУХО, this);
                McFriend.LOGGER.info("Боря: грядка — показываю место {}, жду ответа колесом (сказал={})", this.место.toShortString(), сказал);
            }
            case ЖДЁТ -> {
                if (who.tickCount % 10 == 0) this.искры(мир);
                if (ты != null) who.getLookControl().setLookAt(ты.getX(), ты.getEyeY(), ты.getZ());
                if (ты == null || ты.distanceTo(who) > 32.0 || who.tickCount - this.ждётС > ЖДАТЬ_ОТВЕТА) {
                    сказать(who, ПОТОМ, this);
                    McFriend.LOGGER.info("Боря: грядка — ответа нет, спрошу потом");
                    this.можноСнова = мир.getGameTime() + ПОСЛЕ_ОТКАЗА;
                    this.кончил = true;
                }
            }
            case ДЕЛАЕТ -> делать(мир, who);
        }
    }

    private void делать(ServerLevel мир, BoryaEntity who) {
        if (who.tickCount - this.начал > 3600) { this.кончил = true; return; }
        BlockPos ц = this.план.peek();
        if (ц == null) {
            сказать(who, ГОТОВО, this);
            Runnable опыт = () -> НовыеВетки.опыт("garden", 5, "своя грядка");
            if (this.чей != null) Хозяева.дляНавыков(this.чей, опыт); else опыт.run();
            McFriend.LOGGER.info("Боря: грядка — готово, засеял {} клеток", this.сделал);
            this.кончил = true;
            return;
        }
        Vec3 с = Vec3.atCenterOf(ц);
        if (Math.hypot(who.getX() - с.x, who.getZ() - с.z) > 2.3 || Math.abs(who.getY() - ц.getY() - 1) > 2.5) {
            this.посылка.к(who, ц.above(), с, 1.0);
            return;
        }
        who.stop();
        who.getLookControl().setLookAt(с.x, ц.getY() + 1.0, с.z);
        if (who.tickCount % 6 != 0) return;
        this.план.poll();
        if (!земля(мир.getBlockState(ц))) return; // кто-то уже поменял
        Container мешок = who.bag();
        int i = мотыга(мешок);
        if (i < 0) {
            сказать(who, МОТЫГА_СЛОМАЛАСЬ, this);
            this.кончил = true;
            return;
        }
        CropBlock c = взятьСемя(мешок);
        if (c == null) { this.план.clear(); return; }
        BlockPos над = ц.above();
        if (!мир.getBlockState(над).isAir()) мир.destroyBlock(над, false);
        мир.setBlockAndUpdate(ц, Blocks.FARMLAND.defaultBlockState());
        мир.playSound(null, ц, SoundEvents.HOE_TILL.value(), SoundSource.BLOCKS, 1.0f, 1.0f);
        мир.setBlockAndUpdate(над, c.getStateForAge(0));
        мир.playSound(null, над, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0f, 1.0f);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        мешок.getItem(i).hurtAndBreak(1, (LivingEntity) who, EquipmentSlot.MAINHAND);
        мешок.setChanged();
        this.сделал++;
        if (мотыга(мешок) < 0) {
            сказать(who, МОТЫГА_СЛОМАЛАСЬ, this);
            McFriend.LOGGER.info("Боря: грядка — мотыга сломалась, засеял {}", this.сделал);
            this.кончил = true;
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        if (this.шаг != Шаг.ДЕЛАЕТ || !this.план.isEmpty()) this.можноСнова = Math.max(this.можноСнова, who.level().getGameTime() + 1200L);
        this.кончил = true;
        this.план.clear();
        this.шаг = Шаг.ИДТИ;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
