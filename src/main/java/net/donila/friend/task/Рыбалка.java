package net.donila.friend.task;

import net.donila.friend.port.ЗадачиПорт26;
import net.donila.friend.port.Порт26;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Remark;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.storage.loot.LootParams;

/**
 * Рыбалка (базовое поведение, без узла навыков). Боря рыбачит удочкой из мешка; нет удочки — делает из 3 палок и 2 нитей.
 * Начинает по кнопке колеса «Порыбачь» (вода в 16 бл, день, злых рядом нет) или сам, изредка, у дома, когда нечем заняться —
 * чаще, если у тебя есть приручённые коты, а рыбы в мешке нет (или если котов нечем кормить — см. {@link КормитПитомцев}).
 * Подходит к краю воды, держит удочку в левой лапе, забрасывает. Настоящий поплавок (FishingBobberEntity) без игрока-владельца
 * сразу исчезает, поэтому поплавок показан честно частицами и звуками ванильной рыбалки: всплеск заброса, «рыбий след» перед
 * поклёвкой, всплеск поклёвки, звук сматывания. Ждёт 5–30 с, улов — по ванильной таблице gameplay/fishing (без сокровищ:
 * им нужен настоящий поплавок в открытой воде), в мешок. Удочка изнашивается на 1 за улов.
 * Бросает, если рядом злые, наступила ночь, ты позвала («Иди за мной» — у «Ходить за тобой» ранг выше) или ушла дальше 40 бл
 * (когда рыбачит по твоей просьбе).
 */
public final class Рыбалка implements Task {
    public static final Identifier ИДУ = McFriend.id("fish_go");
    public static final Identifier САМ = McFriend.id("fish_self");
    public static final Identifier ЗАБРОСИЛ = McFriend.id("fish_cast");
    public static final Identifier ПОЙМАЛ = McFriend.id("fish_caught");
    public static final Identifier МУСОР = McFriend.id("fish_junk");
    public static final Identifier СДЕЛАЛ_УДОЧКУ = McFriend.id("fish_rod_made");
    public static final Identifier УДОЧКА_СЛОМАЛАСЬ = McFriend.id("fish_rod_broke");
    public static final Identifier НЕТ_УДОЧКИ = McFriend.id("fish_no_rod");
    public static final Identifier БРОСИЛ = McFriend.id("fish_stop");
    public static final Identifier НАЛОВИЛ = McFriend.id("fish_done");
    public static final Identifier НЕ_ДОЙТИ = McFriend.id("fish_cant_reach");
    static final int РАДИУС = 16;
    static final double ДАЛЕКО = 40.0;
    static final long СМОТРЕТЬ = 1200L;
    static final long ПЕРЕРЫВ = 9600L;
    /** Для теста: следующая проверка «сам у дома» — без жребия и перерыва. */
    public static volatile boolean ТОЧНО;

    record Место(BlockPos стоять, Vec3 поплавок) {}

    private enum Шаг { ИДЁТ, ЗАБРОС, ЖДЁТ, КЛЮЁТ, ПАУЗА }

    private final Посылка посылка = new Посылка();
    private Шаг шаг = Шаг.ИДЁТ;
    private Место место;
    private boolean кончил, попросили, первый;
    private UUID кто;
    private long просьбаВ = Long.MIN_VALUE / 2, смотрелВ = Long.MIN_VALUE / 2, можноС = Long.MIN_VALUE / 2, котамНадоДо = Long.MIN_VALUE / 2;
    private int начал, шагС, ждатьДо, поймал, норма;

    @Override
    public String name() {
        return "рыбачит";
    }

    @Override
    public int rank() {
        return 9; // ниже «Ходить за тобой» (10): позвала — бросает удочку; выше домашних дел и безделья
    }

    @Override
    public String doing() {
        return switch (this.шаг) {
            case ИДЁТ -> "идёт к воде";
            case ЗАБРОС -> "забрасывает";
            case ЖДЁТ -> "ждёт поклёвки";
            case КЛЮЁТ -> "клюёт!";
            case ПАУЗА -> "поймал " + this.поймал;
        };
    }

    // ——— удочка ———

    public static boolean удочка(ItemStack s) {
        return !s.isEmpty() && s.is(Items.FISHING_ROD);
    }

    static String имя(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
    }

    static int сколько(Container мешок, String id) {
        int n = 0;
        for (int i = 0; i < мешок.getContainerSize(); i++) if (!мешок.getItem(i).isEmpty() && имя(мешок.getItem(i)).equals(id)) n += мешок.getItem(i).getCount();
        return n;
    }

    static void забрать(Container мешок, String id, int n) {
        for (int i = 0; i < мешок.getContainerSize() && n > 0; i++) {
            ItemStack s = мешок.getItem(i);
            if (s.isEmpty() || !имя(s).equals(id)) continue;
            int взял = Math.min(n, s.getCount());
            s.shrink(взял);
            n -= взял;
        }
        мешок.setChanged();
    }

    static int гдеУдочка(Container мешок) {
        for (int i = 0; i < мешок.getContainerSize(); i++) if (удочка(мешок.getItem(i))) return i;
        return -1;
    }

    static boolean изЧего(Container мешок) {
        return сколько(мешок, "stick") >= 3 && сколько(мешок, "string") >= 2;
    }

    static boolean естьУдочка(BoryaEntity who) {
        return гдеУдочка(who.bag()) >= 0 || изЧего(who.bag());
    }

    /** Нет удочки, а палки и нити есть — делает. true, если удочка теперь в мешке. */
    static boolean сделать(BoryaEntity who) {
        Container мешок = who.bag();
        if (гдеУдочка(мешок) >= 0) return true;
        if (!изЧего(мешок)) return false;
        забрать(мешок, "stick", 3);
        забрать(мешок, "string", 2);
        ItemStack остаток = ((SimpleContainer) мешок).addItem(new ItemStack(Items.FISHING_ROD));
        if (!остаток.isEmpty()) Порт26.spawnAtLocation(who, остаток);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        СвоиРеплики.сказать(who, СДЕЛАЛ_УДОЧКУ, null);
        McFriend.LOGGER.info("Боря: рыбалка — сделал удочку из 3 палок и 2 нитей");
        return гдеУдочка(мешок) >= 0;
    }

    static boolean рыбаВМешке(Container мешок) {
        for (int i = 0; i < мешок.getContainerSize(); i++) if (Рыба.рыба(мешок.getItem(i))) return true;
        return false;
    }

    // ——— место у воды ———

    static boolean вода(ServerLevel мир, BlockPos п) {
        return мир.getFluidState(п).is(FluidTags.WATER) && мир.getFluidState(п).isSource();
    }

    static boolean пусто(ServerLevel мир, BlockPos п) {
        return мир.getBlockState(п).getCollisionShape(мир, п).isEmpty() && мир.getFluidState(п).isEmpty();
    }

    private static final int[][] СТОРОНЫ = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** Ближайшее к «от» место на берегу в радиусе от «центр»: стоит на суше вплотную к воде, поплавок — в 1–3 бл от берега. */
    static Место найти(ServerLevel мир, BlockPos центр, int радиус, BlockPos от) {
        Место лучшее = null;
        double лучше = Double.MAX_VALUE;
        BlockPos.MutableBlockPos в = new BlockPos.MutableBlockPos();
        for (int dx = -радиус; dx <= радиус; dx++) for (int dz = -радиус; dz <= радиус; dz++) {
            if (dx * dx + dz * dz > радиус * радиус || !мир.hasChunk((центр.getX() + dx) >> 4, (центр.getZ() + dz) >> 4)) continue;
            for (int dy = -5; dy <= 3; dy++) {
                в.set(центр.getX() + dx, центр.getY() + dy, центр.getZ() + dz);
                if (!вода(мир, в) || !мир.getBlockState(в.above()).isAir()) continue;
                for (int[] с : СТОРОНЫ) {
                    BlockPos берег = в.offset(с[0], 0, с[1]);
                    BlockPos стоять = берег.above();
                    if (!мир.getBlockState(берег).isRedstoneConductor(мир, берег) || !пусто(мир, стоять) || !пусто(мир, стоять.above())) continue;
                    double д = стоять.distSqr(от);
                    if (д >= лучше) continue;
                    // поплавок — дальше от берега, пока вода
                    BlockPos п = в.immutable();
                    for (int k = 1; k <= 2; k++) {
                        BlockPos дальше = в.offset(-с[0] * k, 0, -с[1] * k);
                        if (!вода(мир, дальше) || !мир.getBlockState(дальше.above()).isAir()) break;
                        п = дальше;
                    }
                    if (водыВокруг(мир, п) < 6) continue;
                    лучше = д;
                    лучшее = new Место(стоять, new Vec3(п.getX() + 0.5, п.getY() + 0.9, п.getZ() + 0.5));
                }
            }
        }
        return лучшее;
    }

    static int водыВокруг(ServerLevel мир, BlockPos п) {
        int n = 0;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (вода(мир, п.offset(dx, 0, dz))) n++;
        return n;
    }

    static boolean опасно(BoryaEntity who, ServerLevel мир) {
        return !мир.isBrightOutside() || who.враги().рядом(who, 12.0) || Цветы.беда(who);
    }

    // ——— колесо ———

    /** Есть ли у Бори вода для рыбалки в 16 бл (для кнопки колеса). */
    public static boolean водаРядом(BoryaEntity who) {
        return who.level() instanceof ServerLevel мир && найти(мир, who.blockPosition(), РАДИУС, who.blockPosition()) != null;
    }

    /** Почему нельзя рыбачить по просьбе; "" — можно. */
    public static String нельзя(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир)) return "Нельзя";
        if (who.isSleeping()) return "Боря спит";
        if (who.вОбмороке()) return "Боря в обмороке";
        if (who.злится()) return "Боря злится";
        if (!мир.isBrightOutside()) return "Ночью опасно";
        if (who.враги().рядом(who, 16.0)) return "Рядом враги";
        if (!естьУдочка(who)) return "У Бори нет удочки (или 3 палок и 2 нитей)";
        Рыбалка р = who.tasks().найти(Рыбалка.class);
        if (р != null && who.tasks().current() == р) return "Боря и так рыбачит";
        return "";
    }

    /** Кнопка «Порыбачь». */
    public void попросили(BoryaEntity who, Player ты) {
        this.попросили = true;
        this.кто = ты.getUUID();
        this.просьбаВ = who.level().getGameTime();
        if (who.switched("ходить за мной")) who.flip("ходить за мной", false);
        McFriend.LOGGER.info("Боря: колесо — «Порыбачь»");
    }

    /** Котам нечего есть — повод порыбачить (из КормитПитомцев). */
    public void котамНадо(long сейчас) {
        if (сейчас > this.котамНадоДо) McFriend.LOGGER.info("Боря: рыбалка — котов кормить нечем, надо бы порыбачить");
        this.котамНадоДо = сейчас + 6000L;
    }

    // ——— занятие ———

    static boolean свободен(BoryaEntity who) {
        if (who.ordered() || who.isSleeping() || who.isInWater() || who.вОбмороке()) return false;
        Task дело = who.tasks().current();
        return дело == null || дело instanceof NothingToDo || дело instanceof HomeIdle || дело instanceof УВхода;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир)) return false;
        long сейчас = мир.getGameTime();
        if (свободен(who)) убратьИзРуки(who);
        if (this.попросили) {
            if (сейчас - this.просьбаВ > 200L) { this.попросили = false; return false; }
            if (who.isSleeping() || who.вОбмороке() || Цветы.беда(who)) return false;
            this.место = найти(мир, who.blockPosition(), РАДИУС, who.blockPosition());
            if (this.место == null) { this.попросили = false; McFriend.LOGGER.info("Боря: рыбалка — воды рядом нет"); return false; }
            return true;
        }
        boolean точно = ТОЧНО;
        if (!точно && (сейчас < this.можноС || сейчас - this.смотрелВ < Привычки.реже(who, Привычки.Дело.РЫБАЛКА, СМОТРЕТЬ))) return false;
        this.смотрелВ = сейчас;
        if (!свободен(who) || опасно(who, мир) || !естьУдочка(who)) return false;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 24.0) return false;
        boolean коты = !рыбаВМешке(who.bag()) && (сейчас < this.котамНадоДо || естьКоты(who, мир));
        if (!точно && who.getRandom().nextInt(коты ? 2 : 8) != 0) return false;
        BlockPos центр = BlockPos.containing(дом.x(), who.getY(), дом.z());
        Место м = найти(мир, центр, 24, who.blockPosition());
        if (м == null) return false;
        this.место = м;
        ТОЧНО = false;
        McFriend.LOGGER.info("Боря: рыбалка — сам у дома{}", коты ? " (для котов)" : "");
        return true;
    }

    /** У хозяина есть приручённые коты рядом с Борей (48 бл). */
    static boolean естьКоты(BoryaEntity who, ServerLevel мир) {
        UUID чей = КормитПитомцев.чей(who);
        if (чей == null) return false;
        return !мир.getEntitiesOfClass(Cat.class, who.getBoundingBox().inflate(48.0), к -> к.isAlive() && чей.equals(ЗадачиПорт26.хозяин(к))).isEmpty();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.шаг = Шаг.ИДЁТ;
        this.начал = who.tickCount;
        this.шагС = who.tickCount;
        this.поймал = 0;
        this.первый = true;
        this.посылка.сброс();
        boolean просили = this.попросили;
        this.норма = просили ? 4 : 2 + who.getRandom().nextInt(2);
        if (!сделать(who)) {
            if (просили) СвоиРеплики.сказать(who, НЕТ_УДОЧКИ, this);
            McFriend.LOGGER.info("Боря: рыбалка — нет удочки и не из чего сделать");
            this.кончил = true;
            return;
        }
        СвоиРеплики.сказать(who, просили ? ИДУ : САМ, this);
        McFriend.LOGGER.info("Боря: рыбалка — иду к воде, встану у {}, поплавок {}", this.место.стоять().toShortString(), this.место.поплавок());
    }

    private Player ты(BoryaEntity who) {
        if (this.кто == null || !(who.level() instanceof ServerLevel мир)) return null;
        UUID к = this.кто;
        return Хозяева.безФильтра(() -> мир.getPlayerByUUID(к));
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        if (опасно(who, мир)) { бросить(who, "опасно: " + (!мир.isBrightOutside() ? "ночь" : "злые рядом")); return; }
        if (this.попросили) {
            Player ты = ты(who);
            if (ты != null && ты.distanceTo(who) > ДАЛЕКО) { бросить(who, "ты ушла далеко"); return; }
        }
        if (who.tickCount - this.начал > (this.попросили ? 6000 : 3600)) { закончить(who, "время вышло"); return; }
        Vec3 п = this.место.поплавок();
        switch (this.шаг) {
            case ИДЁТ -> {
                BlockPos с = this.место.стоять();
                double гор = Math.hypot(who.getX() - (с.getX() + 0.5), who.getZ() - (с.getZ() + 0.5));
                if (гор <= 1.3 && Math.abs(who.getY() - с.getY()) < 1.6) {
                    who.stop();
                    дать(who);
                    this.шаг = Шаг.ЗАБРОС;
                    this.шагС = who.tickCount;
                    return;
                }
                if (who.tickCount - this.шагС > 600) {
                    СвоиРеплики.сказать(who, НЕ_ДОЙТИ, this);
                    закончить(who, "не дошёл до воды");
                    return;
                }
                this.посылка.к(who, с, Vec3.atCenterOf(с), 1.0);
            }
            case ЗАБРОС -> {
                смотреть(who, п);
                if (who.tickCount - this.шагС < 10) return;
                дать(who);
                Порт26.swing(who, InteractionHand.OFF_HAND);
                мир.playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, 0.5f, 0.4f / (who.getRandom().nextFloat() * 0.4f + 0.8f));
                мир.sendParticles(ParticleTypes.SPLASH, п.x, п.y, п.z, 6, 0.15, 0.0, 0.15, 0.0);
                this.ждатьДо = who.tickCount + 100 + who.getRandom().nextInt(501); // 5–30 с
                if (this.первый) СвоиРеплики.сказать(who, ЗАБРОСИЛ, this);
                this.первый = false;
                this.шаг = Шаг.ЖДЁТ;
                this.шагС = who.tickCount;
            }
            case ЖДЁТ -> {
                смотреть(who, п);
                int осталось = this.ждатьДо - who.tickCount;
                if (who.tickCount % 10 == 0) мир.sendParticles(ParticleTypes.FISHING, п.x, п.y + 0.05, п.z, 1, 0.02, 0.0, 0.02, 0.0); // поплавок
                if (осталось > 0 && осталось < 40) { // рыбий след идёт к поплавку
                    double к = осталось / 40.0 * 2.5;
                    double угол = who.tickCount * 0.3;
                    мир.sendParticles(ParticleTypes.FISHING, п.x + Math.cos(угол) * к, п.y, п.z + Math.sin(угол) * к, 1, 0.0, 0.0, 0.0, 0.0);
                    мир.sendParticles(ParticleTypes.BUBBLE, п.x + Math.cos(угол) * к, п.y - 0.1, п.z + Math.sin(угол) * к, 1, 0.0, 0.0, 0.0, 0.0);
                }
                if (осталось <= 0) {
                    мир.playSound(null, п.x, п.y, п.z, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.25f, 1.0f + (who.getRandom().nextFloat() - who.getRandom().nextFloat()) * 0.4f);
                    мир.sendParticles(ParticleTypes.BUBBLE, п.x, п.y - 0.1, п.z, 8, 0.1, 0.0, 0.1, 0.2);
                    мир.sendParticles(ParticleTypes.FISHING, п.x, п.y, п.z, 8, 0.1, 0.0, 0.1, 0.2);
                    this.шаг = Шаг.КЛЮЁТ;
                    this.шагС = who.tickCount;
                }
            }
            case КЛЮЁТ -> {
                смотреть(who, п);
                if (who.tickCount - this.шагС < 8 + who.getRandom().nextInt(6)) return;
                вытащить(who, мир, п);
            }
            case ПАУЗА -> {
                if (who.tickCount - this.шагС < 30) return;
                this.шаг = Шаг.ЗАБРОС;
                this.шагС = who.tickCount;
            }
        }
    }

    private void вытащить(BoryaEntity who, ServerLevel мир, Vec3 п) {
        Container мешок = who.bag();
        int i = гдеУдочка(мешок);
        if (i < 0) { закончить(who, "удочки нет"); return; }
        ItemStack удочка = мешок.getItem(i);
        Порт26.swing(who, InteractionHand.OFF_HAND);
        мир.playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.NEUTRAL, 1.0f, 0.4f / (who.getRandom().nextFloat() * 0.4f + 0.8f));
        мир.sendParticles(ParticleTypes.SPLASH, п.x, п.y, п.z, 10, 0.2, 0.0, 0.2, 0.0);
        LootParams что = new LootParams.Builder(мир)
            .withParameter(LootContextParams.ORIGIN, п)
            .withParameter(LootContextParams.TOOL, удочка)
            .withLuck(0.0f)
            .create(LootContextParamSets.FISHING);
        List<ItemStack> улов = мир.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(что);
        boolean рыба = false;
        StringBuilder слова = new StringBuilder();
        for (ItemStack s : улов) {
            if (s.isEmpty()) continue;
            рыба |= Рыба.рыба(s);
            if (слова.length() > 0) слова.append(", ");
            слова.append(s.getHoverName().getString()).append(s.getCount() > 1 ? " ×" + s.getCount() : "");
            ItemStack остаток = ((SimpleContainer) мешок).addItem(s);
            if (!остаток.isEmpty()) Порт26.spawnAtLocation(who, остаток);
        }
        this.поймал++;
        McFriend.LOGGER.info("Боря: рыбалка — поймал {} ({} из {})", слова.length() == 0 ? "ничего" : слова, this.поймал, this.норма);
        if (this.поймал == 1 || who.getRandom().nextInt(3) == 0)
            сказать(who, рыба ? ПОЙМАЛ : МУСОР, Map.of("что", слова.length() == 0 ? "что-то" : слова.toString().toLowerCase()));
        удочка.hurtAndBreak(1, who, EquipmentSlot.OFFHAND);
        мешок.setChanged();
        if (гдеУдочка(мешок) < 0) {
            убратьИзРуки(who);
            СвоиРеплики.сказать(who, УДОЧКА_СЛОМАЛАСЬ, this);
            McFriend.LOGGER.info("Боря: рыбалка — удочка сломалась");
            if (!сделать(who)) { закончить(who, "удочка сломалась"); return; }
        }
        дать(who);
        if (this.поймал >= this.норма) {
            СвоиРеплики.сказать(who, НАЛОВИЛ, this);
            закончить(who, "наловил " + this.поймал);
            return;
        }
        this.шаг = Шаг.ПАУЗА;
        this.шагС = who.tickCount;
    }

    private boolean сказать(BoryaEntity who, Identifier вид, Map<String, String> слова) {
        СвоиРеплики.загрузить(вид);
        who.said().забыть(вид);
        return Remark.сказать(who, вид, this, Set.of(), Set.of(), слова);
    }

    private static void смотреть(BoryaEntity who, Vec3 п) {
        who.getLookControl().setLookAt(п.x, п.y, п.z);
    }

    /** Показать удочку в левой лапе (копию; сама удочка остаётся в мешке и изнашивается там). */
    private static void дать(BoryaEntity who) {
        int i = гдеУдочка(who.bag());
        if (i < 0) return;
        ItemStack в = who.getOffhandItem();
        if (!в.isEmpty() && !удочка(в)) return; // в лапе что-то своё — не трогаем
        who.setItemSlot(EquipmentSlot.OFFHAND, who.bag().getItem(i).copyWithCount(1));
        who.setDropChance(EquipmentSlot.OFFHAND, 0.0f);
    }

    static void убратьИзРуки(BoryaEntity who) {
        if (удочка(who.getOffhandItem())) {
            who.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            who.setDropChance(EquipmentSlot.OFFHAND, 0.085f);
        }
    }

    private void бросить(BoryaEntity who, String почему) {
        СвоиРеплики.сказать(who, БРОСИЛ, this);
        закончить(who, почему);
    }

    private void закончить(BoryaEntity who, String почему) {
        if (this.кончил) return;
        this.кончил = true;
        who.stop();
        убратьИзРуки(who);
        this.можноС = who.level().getGameTime() + ПЕРЕРЫВ;
        if (this.поймал > 0) this.котамНадоДо = Long.MIN_VALUE / 2;
        McFriend.LOGGER.info("Боря: рыбалка — закончил ({}), поймал {}", почему, this.поймал);
    }

    @Override
    public void end(BoryaEntity who) {
        if (!this.кончил) закончить(who, "прервали");
        убратьИзРуки(who);
        this.попросили = false;
        this.место = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
