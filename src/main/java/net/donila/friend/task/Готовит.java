package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Садовничество, «Кухня» (решение 07.12, узлы 10.12):
 *  - «Пекарь» (garden.пекарь): пшеница → хлеб на своём верстаке (верстак в доме или до 12 бл от его середины).
 *    3 пшеницы = 1 хлеб, до 8 хлебов за раз; стучит по верстаку, как когда делает инструмент.
 *    Если открыты «Коровы и овцы», 4 пшеницы оставляет на корм. Хлеба в мешке уже 32+ — не печёт.
 *  - «Повар» (garden.повар): картошка → печёная картошка в своей печке (Печка.выбрать: своя, иначе свободная у дома).
 *    Кладёт до 8 картофелин и топливо (уголь, доски), стоит у печки и забирает готовое. 4 картофелины оставляет на посадку.
 *    Учёт печки (ЗапасЖелеза, D1–D4) не трогаем: Повар берёт печку, только когда Боря не плавит железо
 *    (ЗапасЖелеза.плавит() == null) и печка пустая (Печка.свободна). Пока там картошка — печка для железа занята, как
 *    и для игрока. Ушёл, не дождавшись, — помнит печку и потом заберёт готовое.
 * Нехватка в мешке — берёт из сундуков дома (Роща.сундуки). Опыт ветке: +1 за каждый хлеб / картофелину.
 * Берётся только в простое (как роща), у дома.
 */
public final class Готовит implements Task, Привычки.Торопится {
    static final int ЗА_РАЗ = 8;
    static final long СМОТРЕТЬ_КАЖДЫЕ = 600L;
    static final int ДОЛЬШЕ_НЕЛЬЗЯ = 3600;
    /** для теста: смотреть без паузы */
    public static volatile boolean СРАЗУ;

    enum Шаг { СУНДУК, ИДТИ, ДЕЛАЕТ, ЖДЁТ }

    final String узел; // "пекарь" или "повар"
    private Шаг шаг = Шаг.ИДТИ;
    private BlockPos станция, сундук, стоять, оставил;
    private final Посылка посылка = new Посылка();
    private final ДоСундука доСундука = new ДоСундука();
    private long смотрелВ = Long.MIN_VALUE / 2;

    /** привычки: ты занят тем же рядом — посмотреть сейчас, не дожидаясь интервала */
    @Override public void поторопить() { this.смотрелВ = Long.MIN_VALUE / 2; }
    private boolean кончил;
    private int начал, тиков, стуков, сделал, положил;

    public Готовит(String узел) {
        this.узел = узел;
    }

    boolean пекарь() {
        return this.узел.equals("пекарь");
    }

    @Override
    public String name() {
        if (this.пекарь()) return this.шаг == Шаг.СУНДУК ? "берёт пшеницу из сундука" : "печёт хлеб";
        return switch (this.шаг) {
            case СУНДУК -> "берёт картошку из сундука";
            case ЖДЁТ -> "ждёт, пока испечётся картошка";
            default -> "печёт картошку в печке";
        };
    }

    @Override
    public int rank() {
        return 1;
    }

    // ---------- что из чего ----------

    String сырьё() {
        return this.пекарь() ? "wheat" : "potato";
    }

    String готовое() {
        return this.пекарь() ? "bread" : "baked_potato";
    }

    int наОдно() {
        return this.пекарь() ? 3 : 1;
    }

    int запас() {
        if (this.пекарь()) return OpenSkills.открыт("herd", "коровы") ? 4 : 0;
        return 4;
    }

    Predicate<ItemStack> это(String id) {
        return s -> !s.isEmpty() && Загон.id(s).equals(id);
    }

    /** Сколько штук готового можно сделать из того, что в мешке. */
    int можно(BoryaEntity who) {
        int есть = Загон.сколько(who.bag(), это(сырьё())) - запас();
        return Math.max(0, Math.min(ЗА_РАЗ, есть / наОдно()));
    }

    int мало() {
        return this.пекарь() ? 1 : 2;
    }

    // ---------- станции ----------

    static BlockPos середина(HomeMemory.Дом дом) {
        return BlockPos.containing(дом.x(), дом.низ(), дом.z());
    }

    static BlockPos верстак(ServerLevel мир, HomeMemory.Дом дом) {
        BlockPos в = ДеревянныеВещи.верстакРядом(мир, середина(дом));
        if (в == null) return null;
        return BoryaBed.вДоме(дом, в) || Math.hypot(в.getX() + 0.5 - дом.x(), в.getZ() + 0.5 - дом.z()) <= 12 ? в : null;
    }

    static BlockPos печка(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом) {
        if (who.запасЖелеза().плавит() != null) return null; // плавит железо — печку не трогаем (учёт D1–D4)
        BlockPos п = Печка.выбрать(who, мир, середина(дом));
        return п != null && Печка.свободна(мир, п) ? п : null;
    }

    BlockPos станция(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом) {
        BlockPos с = this.пекарь() ? верстак(мир, дом) : печка(who, мир, дом);
        return с == null || СтанцииБори.закрыта(who, с) ? null : с;
    }

    static int огня(ServerLevel мир, AbstractFurnaceBlockEntity печь) {
        return Печка.огня(мир, печь);
    }

    static boolean топливо(ItemStack s) {
        String id = Загон.id(s);
        return id.equals("coal") || id.equals("charcoal") || ДеревянныеВещи.доска(s);
    }

    static int гореть(ItemStack s) {
        String id = Загон.id(s);
        return id.equals("coal") || id.equals("charcoal") ? 1600 : 300;
    }

    /** Есть ли в мешке, чем протопить n картофелин (сколько уже горит в печке — не считаем). */
    static boolean естьЧемТопить(BoryaEntity who, int n) {
        int огонь = 0;
        Container м = who.bag();
        for (int i = 0; i < м.getContainerSize(); i++) if (топливо(м.getItem(i))) огонь += гореть(м.getItem(i)) * м.getItem(i).getCount();
        огонь += Загон.сколько(м, ДеревянныеВещи::бревно) * 1200;
        return огонь >= n * 200;
    }

    // ---------- дело ----------

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт("garden", this.узел)) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < (СРАЗУ ? 40L : Привычки.реже(who, Привычки.Дело.ГОТОВКА, СМОТРЕТЬ_КАЖДЫЕ))) return false;
        this.смотрелВ = сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 32) return false;
        this.сундук = null;
        // оставленная в печке картошка — забрать
        if (!this.пекарь() && this.оставил != null) {
            AbstractFurnaceBlockEntity печь = Печка.тут(мир, this.оставил);
            if (печь == null || (!печь.getItem(0).is(Находки.вещь("potato")) && !печь.getItem(2).is(Находки.вещь("baked_potato")))) {
                this.оставил = null;
            } else {
                this.станция = this.оставил;
                this.положил = 0;
                this.шаг = Шаг.ЖДЁТ;
                return true;
            }
        }
        if (this.пекарь() && Загон.сколько(who.bag(), это("bread")) >= 32) return false;
        BlockPos с = станция(who, мир, дом);
        if (с == null) return false;
        if (можно(who) < мало()) {
            // из сундука дома
            int надо = (ЗА_РАЗ * наОдно() + запас()) - Загон.сколько(who.bag(), это(сырьё()));
            BlockPos лучший = null;
            int больше = 0;
            for (BlockPos p : Роща.сундуки(мир, дом)) {
                int n = Box.count(Box.at((Level) мир, p), это(сырьё()));
                if (n > больше) { больше = n; лучший = p; }
            }
            if (лучший == null || (Загон.сколько(who.bag(), это(сырьё())) + Math.min(больше, надо) - запас()) / наОдно() < мало()) return false;
            this.сундук = лучший;
        }
        if (!this.пекарь() && !естьЧемТопить(who, ЗА_РАЗ / 2)) return false;
        this.станция = с;
        this.шаг = this.сундук != null ? Шаг.СУНДУК : Шаг.ИДТИ;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.станция == null;
        this.начал = who.tickCount;
        this.тиков = 0;
        this.стуков = 0;
        this.сделал = 0;
        this.стоять = null;
        this.посылка.сброс();
        if (this.шаг == Шаг.СУНДУК) this.доСундука.начать(who, this.сундук);
        if (!this.кончил) McFriend.LOGGER.info("Боря: {} — {} {}{}", this.узел, this.шаг == Шаг.ЖДЁТ ? "забираю картошку из печки" : (this.пекарь() ? "иду к верстаку" : "иду к печке"),
            this.станция.toShortString(), this.сундук != null ? ", сначала в сундук " + this.сундук.toShortString() : "");
    }

    private boolean дойти(BoryaEntity who, ServerLevel мир) {
        double dx = who.getX() - (this.станция.getX() + 0.5), dz = who.getZ() - (this.станция.getZ() + 0.5);
        if (Math.hypot(dx, dz) <= 2.0 && Math.abs(who.getY() - this.станция.getY()) < 2.5) {
            who.stop();
            return true;
        }
        if (this.стоять == null) this.стоять = ДеревянныеВещи.гдеВстать(мир, who, this.станция);
        this.посылка.к(who, this.стоять, Vec3.atCenterOf(this.стоять), 1.0);
        return false;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        if (who.tickCount - this.начал > ДОЛЬШЕ_НЕЛЬЗЯ) { закончить(who, "время вышло"); return; }
        Vec3 центр = Vec3.atCenterOf((Vec3i) this.станция);
        switch (this.шаг) {
            case СУНДУК -> {
                int надо = (ЗА_РАЗ * наОдно() + запас()) - Загон.сколько(who.bag(), это(сырьё()));
                ДоСундука.Итог итог = this.доСундука.тик(мир, who, ящик -> Box.move(ящик, who.bag(), это(сырьё()), Math.max(0, надо)));
                if (итог == ДоСундука.Итог.ИДЁТ) return;
                McFriend.LOGGER.info("Боря: {} — из сундука взял, {} с собой {}", this.узел, сырьё(), Загон.сколько(who.bag(), это(сырьё())));
                if (можно(who) < 1) { закончить(who, "в сундуке не хватило"); return; }
                this.шаг = Шаг.ИДТИ;
                this.посылка.сброс();
            }
            case ИДТИ -> {
                if (this.пекарь() ? !мир.getBlockState(this.станция).is(Blocks.CRAFTING_TABLE) : Печка.тут(мир, this.станция) == null) { закончить(who, "станции нет"); return; }
                if (!дойти(who, мир)) {
                    if (who.tickCount - this.начал > 1200) закончить(who, "не дошёл");
                    return;
                }
                this.шаг = Шаг.ДЕЛАЕТ;
                this.тиков = 0;
            }
            case ДЕЛАЕТ -> {
                Gaze.глазами(who, центр);
                if (this.пекарь()) печь(who, мир); else заложить(who, мир);
            }
            case ЖДЁТ -> ждать(who, мир, центр);
        }
    }

    /** Пекарь: три стука по верстаку — и хлеб. */
    private void печь(BoryaEntity who, ServerLevel мир) {
        if (this.тиков % 7 == 0 && this.стуков < 3) {
            Порт26.swing(who, InteractionHand.MAIN_HAND);
            мир.playSound(null, this.станция, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.7f, 0.9f + who.getRandom().nextFloat() * 0.2f);
            ++this.стуков;
        }
        if (++this.тиков < 21) return;
        int n = можно(who);
        if (n <= 0) { закончить(who, "пшеницы не хватило"); return; }
        Загон.взять(who.bag(), это("wheat"), n * 3);
        Загон.отдать(who, new ItemStack(Находки.вещь("bread"), n));
        мир.playSound(null, who.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3f, 1.5f);
        this.сделал = n;
        McFriend.LOGGER.info("Боря: пекарь — испёк {} хлеба у верстака {}", n, this.станция.toShortString());
        закончить(who, "готово");
    }

    /** Повар: картошку во вход, топливо в топку. */
    private void заложить(BoryaEntity who, ServerLevel мир) {
        if (++this.тиков < 10) return;
        AbstractFurnaceBlockEntity печь = Печка.тут(мир, this.станция);
        if (печь == null || who.запасЖелеза().плавит() != null || !Печка.свободна(мир, this.станция)) { закончить(who, "печка занята"); return; }
        int n = можно(who);
        if (n <= 0) { закончить(who, "картошки не хватило"); return; }
        // топливо: сколько не хватает на n картофелин
        int надо = n * 200 - огня(мир, печь);
        Container мешок = who.bag();
        if (надо > 0) {
            ItemStack топка = печь.getItem(1);
            for (int i = 0; i < мешок.getContainerSize() && надо > 0; i++) {
                ItemStack s = мешок.getItem(i);
                if (!топливо(s) || !(топка.isEmpty() || ItemStack.isSameItemSameComponents(топка, s))) continue;
                int место = топка.isEmpty() ? s.getMaxStackSize() : топка.getMaxStackSize() - топка.getCount();
                int k = Math.min(место, Math.min(s.getCount(), (надо + гореть(s) - 1) / гореть(s)));
                if (k <= 0) continue;
                ItemStack взял = s.split(k);
                надо -= k * гореть(взял);
                if (топка.isEmpty()) { печь.setItem(1, взял); топка = печь.getItem(1); }
                else топка.grow(k);
            }
            if (надо > 0) {
                // доски из брёвен — тем же способом, что для железа
                int досок = (надо + 299) / 300;
                ДеревянныеВещи.вДоски(who, мир, досок);
                for (int i = 0; i < мешок.getContainerSize() && надо > 0; i++) {
                    ItemStack s = мешок.getItem(i);
                    if (!ДеревянныеВещи.доска(s) || !(топка.isEmpty() || ItemStack.isSameItemSameComponents(топка, s))) continue;
                    int k = Math.min(s.getCount(), (надо + 299) / 300);
                    ItemStack взял = s.split(k);
                    надо -= k * 300;
                    if (топка.isEmpty()) { печь.setItem(1, взял); топка = печь.getItem(1); }
                    else топка.grow(k);
                }
            }
            мешок.setChanged();
        }
        int горит = огня(мир, печь);
        n = Math.min(n, горит / 200);
        if (n <= 0) { закончить(who, "нечем топить"); return; }
        Загон.взять(мешок, это("potato"), n);
        печь.setItem(0, new ItemStack(Находки.вещь("potato"), n));
        печь.setChanged();
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        this.положил = n;
        this.оставил = this.станция;
        this.шаг = Шаг.ЖДЁТ;
        this.тиков = 0;
        McFriend.LOGGER.info("Боря: повар — положил {} картошки в печку {}, огня на {} шт.", n, this.станция.toShortString(), горит / 200);
    }

    private void ждать(BoryaEntity who, ServerLevel мир, Vec3 центр) {
        if (!дойти(who, мир)) return;
        Gaze.глазами(who, центр);
        AbstractFurnaceBlockEntity печь = Печка.тут(мир, this.станция);
        if (печь == null) { this.оставил = null; закончить(who, "печки нет"); return; }
        if (++this.тиков % 20 != 0) return;
        ItemStack выход = печь.getItem(2);
        if (выход.is(Находки.вещь("baked_potato"))) {
            int k = выход.getCount();
            ItemStack ост = who.stow(выход.copy());
            печь.setItem(2, ост);
            печь.setChanged();
            this.сделал += k - ост.getCount();
            Порт26.swing(who, InteractionHand.MAIN_HAND);
        }
        ItemStack вход = печь.getItem(0);
        boolean ещё = вход.is(Находки.вещь("potato"));
        if (!ещё && печь.getItem(2).isEmpty()) {
            this.оставил = null;
            McFriend.LOGGER.info("Боря: повар — испёк {} картошки", this.сделал);
            закончить(who, "готово");
            return;
        }
        if (ещё && огня(мир, печь) <= 0 && this.тиков > 60) {
            // огонь кончился — картошку назад
            ItemStack ост = who.stow(вход.copy());
            печь.setItem(0, ост);
            печь.setChanged();
            закончить(who, "огонь кончился");
        }
    }

    private void закончить(BoryaEntity who, String почему) {
        if (this.кончил) return;
        this.кончил = true;
        McFriend.LOGGER.info("Боря: {} — конец: {}", this.узел, почему);
        if (this.сделал > 0) {
            int n = this.сделал;
            UUID чей = Хозяева.хозяин(who);
            Runnable опыт = () -> НовыеВетки.опыт("garden", n, this.пекарь() ? "пекарь" : "повар");
            if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        if (who.level() instanceof ServerLevel мир) {
            this.доСундука.закрыть(мир);
            this.смотрелВ = мир.getGameTime();
        }
        this.доСундука.стоп(who);
        закончить(who, "прервали");
        this.шаг = Шаг.ИДТИ;
        this.сундук = null;
        this.станция = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
