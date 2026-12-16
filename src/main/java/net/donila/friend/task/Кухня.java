package net.donila.friend.task;

import net.donila.friend.port.ЗадачиПорт26;
import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;

/**
 * Готовка из модов еды (10.12). Режим ЕДА: Боря голоден и своей еды почти нет, или еды в мешке и своих сундуках мало
 * (меньше 20 «сытости») — выбирает самое сытное блюдо, которое можно сделать из запасов, вместе с полуфабрикатами
 * (до двух шагов вглубь: капуста → лист капусты на доске → голубцы в кастрюле). Блюдо не должно быть «дешевле» своих
 * ингредиентов. Носит всё нужное из сундуков в мешок и проходит шаги по станциям.
 * Режим ВИНО (Vinery): вина в запасах (вместе с бродящим) меньше 8 — делает вино, при нужде сначала сок
 * (виноград → чан; яблоко → давильня → мезга → сок).
 * Станции: где можно — по-честному ({@link ЧестныеСтанции}: кастрюля FD над огнём, бочка, давильня, доска FD),
 * иначе имитация (стоит у блока, машет, тратит ингредиенты из мешка, получает результат).
 * Бочка бродит минуты — Боря уходит и возвращается забрать вино, когда оно готово.
 */
public final class Кухня implements Task, Привычки.Торопится {
    /** для тестов: проверять каждую секунду и без паузы после готовки */
    public static volatile boolean СРАЗУ;
    static final double МАЛО_ЕДЫ = 20.0;
    static final int ВИНА_ХВАТИТ = 8;
    static final int ДОЛЬШЕ_НЕЛЬЗЯ = 6000;
    /** дольше этого у станции не стоит — уходит и вернётся */
    static final int СТОЯТЬ_НЕ_ДОЛЬШЕ = 1800;

    public enum Режим { ЕДА, ВИНО }

    /** что взять: из какого сундука (null — мешок), клетка, образец, сколько */
    private record Взять(BlockPos где, int слот, ItemStack образец, int сколько) {}

    /** станция работает без Бори: вернуться и забрать */
    private record Ждёт(BlockPos где, Set<Item> что, int сколько, long с, long до) {}

    private enum Шаг { ЗАБРАТЬ, ИДТИ, ГОТОВИТЬ, ЖДАТЬ, ЗАБРАТЬ_ГОТОВОЕ, ВСЁ }

    private final Режим режим;
    private final ДоСундука сундук = new ДоСундука();
    private final Посылка посылка = new Посылка();
    private final List<Взять> взять = new ArrayList<>();
    private final List<BlockPos> обойти = new ArrayList<>();
    private final List<ЕдаМодов.Блюдо> шаги = new ArrayList<>();
    private final List<BlockPos> гдеШаг = new ArrayList<>();
    private final List<Ждёт> ждут = new ArrayList<>();
    private int номер;
    /** последний шаг текущей группы (давильня: мезга и сок — одна закладка) */
    private int доНомера;
    private Ждёт забрать;
    private BlockPos станция;
    private Шаг шаг = Шаг.ВСЁ;
    private boolean уСундука;
    private long смотрелВ = Long.MIN_VALUE / 2;

    /** привычки: ты занят тем же рядом — посмотреть сейчас, не дожидаясь интервала */
    @Override public void поторопить() { this.смотрелВ = Long.MIN_VALUE / 2; }
    private long готовилВ = Long.MIN_VALUE / 2;
    private long ждалВ = Long.MIN_VALUE / 2;
    private int начал;
    private int идёт;
    private int готовит;
    private long ждатьДо;
    private Predicate<ItemStack> ждёмЧто;

    public Кухня(Режим режим) {
        this.режим = режим;
    }

    public Кухня() {
        this(Режим.ЕДА);
    }

    @Override
    public String name() {
        return this.режим == Режим.ЕДА ? "готовит еду" : "делает вино";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public String doing() {
        if (this.забрать != null) return "забирает готовое";
        return this.шаги.isEmpty() ? "" : this.шаги.get(Math.min(this.номер, this.шаги.size() - 1)).имя();
    }

    /**
     * Бронь: что в мешке собрано на блюдо, «Поесть» не ест, пока Боря не совсем голоден (сытость ниже 2).
     * Иначе голодный Боря съедал хлеб и говядину, собранные на гамбургер, и блюдо срывалось (ДОДЕЛАТЬ п.14).
     * Бронь держится, пока кухня идёт, и 5 мин после того, как её перебили — чтобы вернуться и доделать.
     */
    private record Бронь(List<Predicate<ItemStack>> что, long до) {}
    private static final Map<java.util.UUID, Бронь> БРОНЬ = new java.util.concurrent.ConcurrentHashMap<>();
    public static final double БРОНЬ_ВЫШЕ = 2.0;
    static final long БРОНЬ_ДЕРЖАТЬ = 6000L;

    private void забронировать(BoryaEntity who, long сейчас) {
        List<Predicate<ItemStack>> что = new ArrayList<>();
        for (int i = Math.max(0, this.номер); i < this.шаги.size(); i++)
            for (ЕдаМодов.Часть ч : this.шаги.get(i).съест()) if (!ч.тара()) что.add(ч.годится());
        if (что.isEmpty()) БРОНЬ.remove(who.getUUID());
        else БРОНЬ.put(who.getUUID(), new Бронь(что, сейчас + БРОНЬ_ДЕРЖАТЬ));
    }

    public static boolean забронировано(BoryaEntity who, ItemStack s) {
        Бронь б = БРОНЬ.get(who.getUUID());
        if (б == null || s.isEmpty()) return false;
        if (who.level().getGameTime() > б.до()) { БРОНЬ.remove(who.getUUID()); return false; }
        for (Predicate<ItemStack> п : б.что()) if (п.test(s)) return true;
        return false;
    }

    /** как {@link Поесть#выбрать}, но мимо брони */
    public static ItemStack мимоБрони(BoryaEntity who, double сыт) {
        net.donila.friend.meter.Meter сытость = who.meters().get("сытость");
        double место = (сытость == null ? 10.0 : сытость.max()) - сыт;
        ItemStack лучшая = ItemStack.EMPTY;
        double меньше = Double.MAX_VALUE;
        Container мешок = who.bag();
        for (int i = 0; i < мешок.getContainerSize(); ++i) {
            ItemStack s = мешок.getItem(i);
            if (!Поесть.можноСамому(s) || забронировано(who, s)) continue;
            double даёт = net.donila.friend.food.Food.restores(s);
            if (даёт > место || даёт >= меньше) continue;
            лучшая = s;
            меньше = даёт;
        }
        return лучшая;
    }

    private ЕдаМодов.Блюдо блюдо() {
        return this.шаги.get(this.номер);
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return this.шаг != Шаг.ВСЁ;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who)) return false;
        long сейчас = мир.getGameTime();
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 32) return false;
        if (this.забратьГотовое(мир, сейчас)) return true;
        if (сейчас - this.смотрелВ < (СРАЗУ ? 20L : Привычки.реже(who, Привычки.Дело.ГОТОВКА, this.режим == Режим.ЕДА ? 600L : 1200L))) return false;
        this.смотрелВ = сейчас;
        if (!СРАЗУ && сейчас - this.готовилВ < 1200L) return false;
        List<ЕдаМодов.Блюдо> все = ЕдаМодов.блюда(мир);
        if (все.isEmpty()) return false;
        List<BlockPos> сундуки = ЕдаМодов.сундуки(мир, who);
        List<ЕдаМодов.Лежит> запасы = ЕдаМодов.запасы(мир, who, сундуки);
        String зачем;
        if (this.режим == Режим.ЕДА) {
            double еды = ЕдаМодов.едыВЗапасах(запасы);
            boolean голоден = who.meters().value("сытость") < 5.0 && Поесть.запас(who) < 2.0;
            if (!голоден && еды >= МАЛО_ЕДЫ) return false;
            зачем = голоден ? "голоден" : String.format(java.util.Locale.ROOT, "еды мало (%.0f)", еды);
        } else {
            Set<Item> вина = new HashSet<>();
            for (ЕдаМодов.Блюдо б : все) if (б.вид() == ЕдаМодов.Вид.ВИНО) for (ItemStack s : б.выход()) вина.add(s.getItem());
            if (вина.isEmpty()) return false;
            int есть = 0;
            for (ЕдаМодов.Лежит л : запасы) if (вина.contains(л.что().getItem())) есть += л.что().getCount();
            for (Ждёт ж : this.ждут) есть += ж.сколько();
            if (есть >= ВИНА_ХВАТИТ) return false;
            зачем = "вина " + есть;
        }
        Set<Block> нужны = new HashSet<>();
        for (ЕдаМодов.Блюдо б : все) нужны.addAll(б.станции());
        Map<Block, List<BlockPos>> станции = ЕдаМодов.станцииУДома(мир, дом, нужны);
        if (станции.isEmpty()) return false;
        // станция на рецепт — один раз за осмотр: проверка «можно ли по-честному» лезет в содержимое станции
        Map<ЕдаМодов.Блюдо, java.util.Optional<BlockPos>> гдеБлюдо = new java.util.IdentityHashMap<>();
        java.util.function.Function<ЕдаМодов.Блюдо, BlockPos> где = б -> гдеБлюдо.computeIfAbsent(б, к -> java.util.Optional.ofNullable(станция(мир, к, станции))).orElse(null);
        Predicate<ЕдаМодов.Блюдо> естьСтанция = б -> где.apply(б) != null;
        ЕдаМодов.План лучше = null;
        double лучшеЦена = Double.NEGATIVE_INFINITY;
        int[] бюджет = { 4000 };
        for (ЕдаМодов.Блюдо б : все) {
            if (!подходит(б) || где.apply(б) == null) continue;
            ЕдаМодов.План п = ЕдаМодов.план(б, запасы, естьСтанция, все, 2, бюджет);
            if (п == null) continue;
            double цена;
            if (this.режим == Режим.ЕДА) {
                if (ЕдаМодов.выгода(п) < 0) continue;
                цена = 0;
                for (ItemStack s : б.выход()) цена += ЕдаМодов.цена(s);
            } else цена = 1;
            // при равной цене — короче цепочка и меньше ходить по сундукам
            цена -= п.шаги().size() * 0.05 + сундуков(п.взять()) * 0.01;
            if (цена > лучшеЦена) { лучшеЦена = цена; лучше = п; }
        }
        if (лучше == null) return false;
        this.шаги.clear();
        this.шаги.addAll(лучше.шаги());
        this.гдеШаг.clear();
        for (ЕдаМодов.Блюдо б : this.шаги) this.гдеШаг.add(где.apply(б));
        this.номер = 0;
        this.забрать = null;
        this.взять.clear();
        this.обойти.clear();
        Set<BlockPos> порядок = new LinkedHashSet<>();
        for (var е : лучше.взять().entrySet()) {
            ЕдаМодов.Лежит л = е.getKey();
            if (л.где() == null) continue;
            this.взять.add(new Взять(л.где(), л.слот(), л.что().copy(), е.getValue()));
            порядок.add(л.где());
        }
        // плита F&C без топлива не загорится: одно топливо из сундука, если в мешке нет и в топке пусто
        boolean плита = false;
        for (BlockPos г : this.гдеШаг) if (ЧестныеСтанции.нужноТопливо(мир, г)) плита = true;
        if (плита && ЕдаМодов.вМешке(who, ЗадачиПорт26::топливо) == 0) {
            for (ЕдаМодов.Лежит л : запасы) {
                if (л.где() == null || !ЗадачиПорт26.топливо(л.что())) continue;
                this.взять.add(new Взять(л.где(), л.слот(), л.что().copy(), 1));
                порядок.add(л.где());
                break;
            }
        }
        this.обойти.addAll(порядок);
        if (this.режим == Режим.ЕДА) this.забронировать(who, мир.getGameTime());
        List<String> цепочка = new ArrayList<>();
        for (int i = 0; i < this.шаги.size(); i++)
            цепочка.add(this.шаги.get(i).имя() + " у " + ЕдаМодов.id(мир.getBlockState(this.гдеШаг.get(i)).getBlock()).getPath());
        McFriend.LOGGER.info("Боря: кухня — {}: готовлю {} ({}), шаги: {}, из сундуков {}", зачем, лучше.шаги().get(лучше.шаги().size() - 1).имя(),
            лучше.шаги().get(лучше.шаги().size() - 1).тип(), String.join(" → ", цепочка), this.обойти.size());
        return true;
    }

    /** пора забрать то, что бродило без Бори */
    private boolean забратьГотовое(ServerLevel мир, long сейчас) {
        if (this.ждут.isEmpty() || сейчас - this.ждалВ < (СРАЗУ ? 20L : 200L)) return false;
        this.ждалВ = сейчас;
        for (Ждёт ж : new ArrayList<>(this.ждут)) {
            if (ЧестныеСтанции.готово(мир, ж.где(), s -> ж.что().contains(s.getItem()))) {
                this.забрать = ж;
                this.шаги.clear();
                this.обойти.clear();
                this.взять.clear();
                McFriend.LOGGER.info("Боря: кухня — в {} готово, иду забрать", ж.где().toShortString());
                return true;
            }
            if (сейчас > ж.до()) {
                this.ждут.remove(ж);
                McFriend.LOGGER.info("Боря: кухня — в {} так ничего и не вышло, больше не жду", ж.где().toShortString());
            }
        }
        return false;
    }

    private boolean подходит(ЕдаМодов.Блюдо б) {
        if (this.режим == Режим.ВИНО) return б.вид() == ЕдаМодов.Вид.ВИНО;
        // ванильную еду из крафта (хлеб, золотая морковь…) — только как полуфабрикат, не саму по себе
        if (б.тип().startsWith("minecraft:crafting") && !б.выход().isEmpty() && "minecraft".equals(ЕдаМодов.id(б.выход().get(0)).getNamespace())) return false;
        return б.вид() == ЕдаМодов.Вид.ЕДА;
    }

    /** станция у дома: сначала та, где можно по-честному */
    private static BlockPos станция(ServerLevel мир, ЕдаМодов.Блюдо б, Map<Block, List<BlockPos>> станции) {
        BlockPos любая = null;
        for (Block с : б.станции()) {
            List<BlockPos> где = станции.get(с);
            if (где == null) continue;
            for (BlockPos п : где) {
                if (!ЧестныеСтанции.умеет(с)) return п;
                if (ЧестныеСтанции.нельзя(мир, п) == null) return п;
                if (любая == null) любая = п;
            }
        }
        return любая;
    }

    private static int сундуков(Map<ЕдаМодов.Лежит, Integer> п) {
        Set<BlockPos> где = new HashSet<>();
        for (ЕдаМодов.Лежит л : п.keySet()) if (л.где() != null) где.add(л.где());
        return где.size();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.начал = who.tickCount;
        this.готовит = 0;
        this.идёт = 0;
        this.уСундука = false;
        this.посылка.сброс();
        if (this.забрать != null) {
            this.станция = this.забрать.где();
            this.шаг = Шаг.ИДТИ;
            return;
        }
        this.шаг = this.шаги.isEmpty() ? Шаг.ВСЁ : this.обойти.isEmpty() ? Шаг.ИДТИ : Шаг.ЗАБРАТЬ;
        if (!this.шаги.isEmpty()) this.станция = this.гдеШаг.get(0);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.шаг == Шаг.ВСЁ || !(who.level() instanceof ServerLevel мир)) return;
        if (this.режим == Режим.ЕДА && this.забрать == null && who.tickCount % 100 == 0) this.забронировать(who, мир.getGameTime());
        if (who.tickCount - this.начал > ДОЛЬШЕ_НЕЛЬЗЯ) {
            McFriend.LOGGER.info("Боря: кухня — слишком долго, бросаю {}", this.doing());
            this.шаг = Шаг.ВСЁ;
            return;
        }
        switch (this.шаг) {
            case ЗАБРАТЬ -> {
                if (this.обойти.isEmpty()) { this.шаг = Шаг.ИДТИ; return; }
                BlockPos p = this.обойти.get(0);
                if (!this.уСундука) { this.сундук.начать(who, p); this.уСундука = true; }
                ДоСундука.Итог итог = this.сундук.тик(мир, who, ящик -> this.забрать(who, p, ящик));
                if (итог == ДоСундука.Итог.ИДЁТ) return;
                if (итог != ДоСундука.Итог.ГОТОВО) McFriend.LOGGER.info("Боря: кухня — до сундука {} не дошёл", p.toShortString());
                this.обойти.remove(0);
                this.уСундука = false;
            }
            case ИДТИ -> {
                if (this.забрать == null && !this.блюдо().станции().contains(мир.getBlockState(this.станция).getBlock())) {
                    McFriend.LOGGER.info("Боря: кухня — станции {} больше нет", this.станция.toShortString());
                    this.шаг = Шаг.ВСЁ;
                    return;
                }
                Vec3 ц = Vec3.atCenterOf(this.станция);
                if (Math.hypot(who.getX() - ц.x, who.getZ() - ц.z) <= 2.3 && Math.abs(who.getY() - this.станция.getY()) <= 2.5) {
                    who.stop();
                    this.готовит = 0;
                    this.шаг = this.забрать != null ? Шаг.ЗАБРАТЬ_ГОТОВОЕ : Шаг.ГОТОВИТЬ;
                    return;
                }
                if (++this.идёт > 600) {
                    McFriend.LOGGER.info("Боря: кухня — к станции {} не подойти", this.станция.toShortString());
                    this.шаг = Шаг.ВСЁ;
                    return;
                }
                this.посылка.к(who, this.станция, ц, 1.0);
            }
            case ГОТОВИТЬ -> {
                this.смотреть(who);
                if (this.готовит % 10 == 0) Порт26.swing(who, InteractionHand.MAIN_HAND);
                ++this.готовит;
                if (this.готовит == 20 && this.по_честному(мир, who)) return;
                if (this.готовит < this.блюдо().тиков()) return;
                this.приготовить(мир, who);
                this.дальше(мир, this.номер);
            }
            case ЖДАТЬ -> {
                this.смотреть(who);
                ЧестныеСтанции.тик(мир, who, this.станция, ++this.готовит);
                if (this.готовит % 20 != 0) return;
                if (ЧестныеСтанции.готово(мир, this.станция, this.ждёмЧто)) {
                    List<ItemStack> вынул = ЧестныеСтанции.вынуть(мир, who, this.станция, this.ждёмЧто);
                    Порт26.swing(who, InteractionHand.MAIN_HAND);
                    McFriend.LOGGER.info("Боря: кухня — забрал из {}: {}", ЕдаМодов.id(мир.getBlockState(this.станция).getBlock()), описать(вынул));
                    this.дальше(мир, this.доНомера);
                    return;
                }
                if (мир.getGameTime() > this.ждатьДо) {
                    McFriend.LOGGER.info("Боря: кухня — {} долго не готово, вернусь позже", ЕдаМодов.id(мир.getBlockState(this.станция).getBlock()));
                    this.запомнить(мир, this.доНомера);
                    this.шаг = Шаг.ВСЁ;
                }
            }
            case ЗАБРАТЬ_ГОТОВОЕ -> {
                this.смотреть(who);
                if (++this.готовит < 10) return;
                Ждёт ж = this.забрать;
                List<ItemStack> вынул = ЧестныеСтанции.вынуть(мир, who, ж.где(), s -> ж.что().contains(s.getItem()));
                Порт26.swing(who, InteractionHand.MAIN_HAND);
                this.ждут.remove(ж);
                McFriend.LOGGER.info("Боря: кухня — забрал готовое из {}: {}", ЕдаМодов.id(мир.getBlockState(ж.где()).getBlock()), описать(вынул));
                this.шаг = Шаг.ВСЁ;
            }
            default -> { }
        }
    }

    private void смотреть(BoryaEntity who) {
        Vec3 ц = Vec3.atCenterOf(this.станция);
        who.getLookControl().setLookAt(ц.x, this.станция.getY() + 0.8, ц.z);
    }

    /** шаг (или группа шагов) готов — к следующему или конец */
    private void дальше(ServerLevel мир, int последний) {
        this.номер = последний + 1;
        if (this.номер >= this.шаги.size()) {
            this.шаг = Шаг.ВСЁ;
            return;
        }
        this.станция = this.гдеШаг.get(this.номер);
        this.идёт = 0;
        this.готовит = 0;
        this.шаг = Шаг.ИДТИ;
    }

    /**
     * Попробовать по-честному: доска — порезать ножом; кастрюля/бочка/давильня — положить и ждать.
     * false — станция не умеет или занята: готовим имитацией.
     */
    private boolean по_честному(ServerLevel мир, BoryaEntity who) {
        Block блок = мир.getBlockState(this.станция).getBlock();
        if (!ЧестныеСтанции.умеет(блок)) return false;
        String нельзя = ЧестныеСтанции.нельзя(мир, this.станция);
        if (нельзя != null) {
            McFriend.LOGGER.info("Боря: кухня — {} {}: готовлю по-старому", ЕдаМодов.id(блок).getPath(), нельзя);
            return false;
        }
        ЕдаМодов.Блюдо б = this.блюдо();
        if (ЧестныеСтанции.доска(блок)) {
            if (б.инструмент() == null) return false;
            List<ItemStack> вышло = ЧестныеСтанции.разрезать(мир, who, this.станция, б);
            if (вышло.isEmpty()) return false;
            McFriend.LOGGER.info("Боря: кухня — порезал на доске ножом: {}", описать(вышло));
            this.дальше(мир, this.номер);
            return true;
        }
        if (ЧестныеСтанции.сборка(блок)) {
            if (!б.тип().equals("farm_and_charm:cutting_board_assembly")) return false;
            List<ItemStack> вышло = ЧестныеСтанции.собрать(мир, who, this.станция, б);
            if (вышло.isEmpty()) return false;
            Порт26.swing(who, InteractionHand.MAIN_HAND);
            McFriend.LOGGER.info("Боря: кухня — собрал на доске: {}", описать(вышло));
            this.дальше(мир, this.номер);
            return true;
        }
        // давильня делает мезгу и сок сама: класть сразу на оба шага
        int до = this.номер;
        while (до + 1 < this.шаги.size() && this.гдеШаг.get(до + 1).equals(this.станция) && this.шаги.get(до).тип().equals("vinery:apple_mashing")
            && this.шаги.get(до + 1).тип().equals("vinery:apple_fermenting")) до++;
        List<ЕдаМодов.Часть> класть = new ArrayList<>();
        List<ItemStack> внутри = new ArrayList<>();
        for (int i = this.номер; i <= до; i++) {
            for (ЕдаМодов.Часть ч : this.шаги.get(i).съест()) {
                ItemStack сделано = null;
                for (ItemStack s : внутри) if (s.getCount() > 0 && ч.годится().test(s)) { сделано = s; break; }
                if (сделано != null) { сделано.shrink(1); continue; }
                класть.add(ч);
            }
            for (ItemStack s : this.шаги.get(i).выход()) внутри.add(s.copy());
        }
        if (!ЧестныеСтанции.положить(мир, who, this.станция, класть)) return false;
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        Set<Item> ждём = new HashSet<>();
        for (ItemStack s : this.шаги.get(до).выход()) ждём.add(s.getItem());
        this.ждёмЧто = s -> ждём.contains(s.getItem());
        this.доНомера = до;
        int ждать = ЧестныеСтанции.ждать(мир, this.станция);
        McFriend.LOGGER.info("Боря: кухня — положил в {} {} шт. для {}, ждать около {} с", ЕдаМодов.id(блок).getPath(), класть.size(),
            this.шаги.get(до).имя(), ждать / 20);
        if (ждать > СТОЯТЬ_НЕ_ДОЛЬШЕ) {
            this.запомнить(мир, до);
            if (до + 1 < this.шаги.size()) McFriend.LOGGER.info("Боря: кухня — дальше после того, как станция закончит");
            this.шаг = Шаг.ВСЁ;
            return true;
        }
        this.ждатьДо = мир.getGameTime() + ждать * 2L + 200;
        this.готовит = 0;
        this.шаг = Шаг.ЖДАТЬ;
        return true;
    }

    private void запомнить(ServerLevel мир, int до) {
        Set<Item> что = new HashSet<>();
        int сколько = 0;
        for (ItemStack s : this.шаги.get(до).выход()) { что.add(s.getItem()); сколько += s.getCount(); }
        long ждать = ЧестныеСтанции.ждать(мир, this.станция);
        this.ждут.add(new Ждёт(this.станция, что, сколько, мир.getGameTime(), мир.getGameTime() + ждать * 3 + 6000));
    }

    private static String описать(List<ItemStack> что) {
        List<String> всё = new ArrayList<>();
        for (ItemStack s : что) всё.add(s.getCount() + " " + ЕдаМодов.id(s));
        return String.join(", ", всё);
    }

    private void забрать(BoryaEntity who, BlockPos p, Container ящик) {
        if (!(who.bag() instanceof SimpleContainer мешок)) return;
        for (Взять в : this.взять) {
            if (!p.equals(в.где())) continue;
            ItemStack там = ящик.getItem(в.слот());
            if (там.isEmpty() || !ItemStack.isSameItemSameComponents(там, в.образец())) continue;
            ItemStack взято = ящик.removeItem(в.слот(), в.сколько());
            ItemStack остаток = мешок.addItem(взято);
            if (!остаток.isEmpty()) {
                ItemStack назад = ящик.getItem(в.слот());
                if (назад.isEmpty()) ящик.setItem(в.слот(), остаток);
                else назад.grow(остаток.getCount());
            }
        }
    }

    /** имитация: потратить ингредиенты шага из мешка и получить результат */
    private void приготовить(ServerLevel мир, BoryaEntity who) {
        ЕдаМодов.Блюдо блюдо = this.блюдо();
        Container мешок = who.bag();
        List<ItemStack> съел = new ArrayList<>();
        Map<String, Integer> что = new LinkedHashMap<>();
        for (ЕдаМодов.Часть ч : блюдо.съест()) {
            ItemStack одна = ЕдаМодов.изМешка(who, ч.годится());
            if (одна.isEmpty()) {
                McFriend.LOGGER.info("Боря: кухня — не хватило «{}» для {}, возвращаю взятое", ч.что(), блюдо.имя());
                for (ItemStack s : съел) отдать(мир, who, s);
                this.номер = this.шаги.size();
                return;
            }
            съел.add(одна);
            что.merge(одна.getHoverName().getString(), 1, Integer::sum);
        }
        if (блюдо.инструмент() != null && ЕдаМодов.вМешке(who, блюдо.инструмент()) == 0) {
            McFriend.LOGGER.info("Боря: кухня — нет ножа для {}, возвращаю взятое", блюдо.имя());
            for (ItemStack s : съел) отдать(мир, who, s);
            this.номер = this.шаги.size();
            return;
        }
        // ведро от молока, бутылка от воды и т. п. — назад (кроме бутылки от сока: в неё разлито вино)
        for (int i = 0; i < съел.size(); i++) {
            if (блюдо.съест().get(i).сок() != null) continue;
            ItemStack s = съел.get(i);
            Item тара = ЗадачиПорт26.остаток(s.getItem());
            if (тара != null && тара != net.minecraft.world.item.Items.AIR) отдать(мир, who, new ItemStack(тара));
        }
        List<String> вышло = new ArrayList<>();
        for (ItemStack s : блюдо.выход()) {
            отдать(мир, who, s.copy());
            вышло.add(s.getCount() + " " + ЕдаМодов.id(s));
        }
        мешок.setChanged();
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        McFriend.LOGGER.info("Боря: кухня — приготовил {} у {} ({}), потратил {}", String.join(", ", вышло),
            ЕдаМодов.id(мир.getBlockState(this.станция).getBlock()), блюдо.тип(), что);
    }

    private static void отдать(ServerLevel мир, BoryaEntity who, ItemStack s) {
        ItemStack о = who.bag() instanceof SimpleContainer м ? м.addItem(s) : s;
        if (!о.isEmpty()) Block.popResource(мир, who.blockPosition(), о);
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        if (who.level() instanceof ServerLevel мир) {
            this.сундук.закрыть(мир);
            if (this.забрать == null) this.готовилВ = мир.getGameTime();
            // бросили посреди ожидания — станция доделает сама, вернёмся
            if (this.шаг == Шаг.ЖДАТЬ) this.запомнить(мир, this.доНомера);
        }
        // доделал или бросил сам — бронь снять; перебили посреди дела — держать, вернётся
        if (this.шаг == Шаг.ВСЁ && this.режим == Режим.ЕДА) БРОНЬ.remove(who.getUUID());
        this.шаг = Шаг.ВСЁ;
        this.забрать = null;
        this.шаги.clear();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.шаг == Шаг.ВСЁ;
    }
}
