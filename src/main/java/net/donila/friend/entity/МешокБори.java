package net.donila.friend.entity;

import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ToolMaterial;
import net.donila.friend.port.Вещь26;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.item.Чары;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.Снаряжение;
import net.donila.friend.wood.Axes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.resources.ResourceKey;

/**
 * Замена класса беты (узел Бори «Мешок побольше», borya.мешок2, 10.12). Отличия от беты:
 *  - всего 53 ячейки: к 44 старым добавлены 9 общих в конце (44–52), старые номера не съехали — сохранения целы;
 *  - новые ячейки Боря заполняет, только когда узел взят (флаг {@link #больше} ставит тик Бори);
 *  - вещи сами между ячейками не перекладываются (чтобы ничей запомненный номер ячейки не съехал);
 *    «лишнее» и разгрузка по всем 36 общим — МешокПобольше / mixin МешокПобольшеЛишнее.
 */
public final class МешокБори
extends SimpleContainer {
    public static final int ОБЫЧНЫХ = 27;
    public static final int КИРКА = 27;
    public static final int ТОПОР = 28;
    public static final int ЛОПАТА = 29;
    public static final int МОТЫГА = 30;
    public static final int МЕЧ = 31;
    public static final int ЛУК = 32;
    public static final int СТРЕЛЫ = 33;
    public static final int ЩИТ = 34;
    public static final int БЛОКИ_1 = 35;
    public static final int БЛОКИ_2 = 36;
    public static final int ЗАПАС_КИРКА = 37;
    public static final int ЗАПАС_ТОПОР = 38;
    public static final int ЗАПАС_ЛОПАТА = 39;
    public static final int ЗАПАС_МОТЫГА = 40;
    public static final int ЗАПАС_МЕЧ = 41;
    public static final int ЗАПАС_ЛУК = 42;
    public static final int ЗАПАС_ЩИТ = 43;
    public static final int ВСЕГО = 53;
    /** Первая из 9 ячеек «Мешка побольше». */
    public static final int ДОП_С = 44;
    public static final int ДОП = 9;
    public static final int[] ДОПОЛНИТЕЛЬНЫЕ = new int[]{44, 45, 46, 47, 48, 49, 50, 51, 52};
    /** Узел «Мешок побольше» взят — новые ячейки можно заполнять (ставит тик Бори, mixin УзелокБори). */
    public volatile boolean больше;
    public static final int[] В_ОКНЕ = new int[]{27, 28, 29, 30, 31, 32, 33, 34};
    public static final int[] БЛОКИ = new int[]{35, 36};
    private static final int[] ОДНОЙ_ВЕЩИ = new int[]{27, 28, 29, 30, 31, 32, 34};
    public static final int[] ЗАПАСНЫЕ = new int[]{37, 38, 39, 40, 41, 42, 43};
    private static final int[] ОБЫЧНЫЕ = new int[27];

    public static int запасная(int ячейка) {
        for (int к = 0; к < ОДНОЙ_ВЕЩИ.length; ++к) {
            if (ОДНОЙ_ВЕЩИ[к] != ячейка) continue;
            return ЗАПАСНЫЕ[к];
        }
        return -1;
    }

    public static int главная(int место) {
        for (int к = 0; к < ЗАПАСНЫЕ.length; ++к) {
            if (ЗАПАСНЫЕ[к] != место) continue;
            return ОДНОЙ_ВЕЩИ[к];
        }
        return -1;
    }

    public МешокБори() {
        super(ВСЕГО);
    }

    // 26.3: значки пустых ячеек — спрайты атласа GUI (container/slot/...), а не блочного атласа
    public static Identifier контур(int место) {
        if (МешокБори.главная(место) >= 0) {
            return МешокБори.контур(МешокБори.главная(место));
        }
        return switch (место) {
            case 27 -> Identifier.withDefaultNamespace("container/slot/pickaxe");
            case 28 -> Identifier.withDefaultNamespace("container/slot/axe");
            case 29 -> Identifier.withDefaultNamespace("container/slot/shovel");
            case 30 -> Identifier.withDefaultNamespace("container/slot/hoe");
            case 31 -> Identifier.withDefaultNamespace("container/slot/sword");
            case 32 -> McFriend.id("container/slot/bow");
            case 33 -> McFriend.id("container/slot/arrows");
            case 34 -> InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD;
            case 35, 36 -> McFriend.id("container/slot/blocks");
            default -> null;
        };
    }

    public static int своя(ItemStack s) {
        if (s.isEmpty()) {
            return -1;
        }
        if (s.is(ItemTags.PICKAXES)) {
            return 27;
        }
        if (s.is(ItemTags.AXES)) {
            return 28;
        }
        if (s.is(ItemTags.SHOVELS)) {
            return МешокБори.лопатаНеПоСилам(s) ? -1 : 29;
        }
        if (s.is(ItemTags.HOES)) {
            return 30;
        }
        if (s.is(ItemTags.SWORDS)) {
            return 31;
        }
        if (s.is(Items.BOW)) {
            return 32;
        }
        if (s.is(ItemTags.ARROWS)) {
            return 33;
        }
        if (s.is(Items.SHIELD)) {
            return 34;
        }
        return МешокБори.блок(s) ? 35 : -1;
    }

    public static boolean блок(ItemStack s) {
        return s.is(Items.COBBLESTONE) || s.is(Items.DIRT);
    }

    public static boolean лопатаНеПоСилам(ItemStack s) {
        return s.is(ItemTags.SHOVELS) && !МешокБори.поСилам(s);
    }

    public static boolean поСилам(ItemStack s) {
        if (s.is(ItemTags.AXES) || s.is(ItemTags.SHOVELS) || s.is(ItemTags.HOES)) {
            return МешокБори.ступень(s) <= OpenSkills.инструменты();
        }
        if (s.is(ItemTags.PICKAXES)) {
            return МешокБори.ступень(s) <= Кирка.ступеньКирки();
        }
        return true;
    }

    public static int весИнструмента(ItemStack s) {
        if (s.is(ItemTags.SHOVELS)) {
            int с = МешокБори.ступень(s);
            return (с > 0 && с <= OpenSkills.инструменты() ? 10000 : 1000) + МешокБори.ранг(s, 29);
        }
        int ячейка = МешокБори.своя(s);
        return ячейка == 27 || ячейка == 28 || ячейка == 30 ? МешокБори.вес(ячейка, s) : 0;
    }

    private static int[] места(int своя) {
        int[] nArray;
        if (своя == 35) {
            return БЛОКИ;
        }
        int запас = МешокБори.запасная(своя);
        if (запас >= 0) {
            int[] nArray2 = new int[2];
            nArray2[0] = своя;
            nArray = nArray2;
            nArray2[1] = запас;
        } else {
            int[] nArray3 = new int[1];
            nArray = nArray3;
            nArray3[0] = своя;
        }
        return nArray;
    }

    public static boolean годится(int место, ItemStack s) {
        if (место < 27 || место >= ДОП_С || s.isEmpty()) {
            return true;
        }
        int чья = МешокБори.своя(s);
        if (место == 35 || место == 36) {
            return чья == 35;
        }
        int род = МешокБори.главная(место);
        return чья == (род >= 0 ? род : место);
    }

    public boolean canPlaceItem(int место, ItemStack s) {
        return МешокБори.годится(место, s);
    }

    public void setItem(int место, ItemStack s) {
        if (место < 0 || место >= ВСЕГО || МешокБори.годится(место, s)) {
            super.setItem(место, s);
            return;
        }
        this.getItems().set(место, ItemStack.EMPTY);
        ItemStack некуда = this.разложить(s);
        if (!некуда.isEmpty()) {
            this.getItems().set(место, некуда);
        }
        this.setChanged();
    }

    public ItemStack addItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack остаток = this.разложить(stack.copy());
        this.setChanged();
        return остаток;
    }

    public boolean canAddItem(ItemStack s) {
        for (int i = 0; i < (this.больше ? ВСЕГО : ДОП_С); ++i) {
            ItemStack там = this.getItem(i);
            if (!(там.isEmpty() ? МешокБори.годится(i, s) : ItemStack.isSameItemSameComponents((ItemStack)там, (ItemStack)s) && там.getCount() < там.getMaxStackSize())) continue;
            return true;
        }
        return false;
    }

    private ItemStack разложить(ItemStack s) {
        int чья = МешокБори.своя(s);
        if (чья >= 0) {
            s = this.в(МешокБори.места(чья), s);
        }
        s = s.isEmpty() ? ItemStack.EMPTY : this.в(ОБЫЧНЫЕ, s);
        return s.isEmpty() || !this.больше ? s : this.в(ДОПОЛНИТЕЛЬНЫЕ, s);
    }

    /** Есть ли что-нибудь в 9 новых ячейках. */
    public boolean допЗанят() {
        for (int i : ДОПОЛНИТЕЛЬНЫЕ) if (!this.getItems().get(i).isEmpty()) return true;
        return false;
    }

    /** Общие ячейки по порядку: 0–26, потом 44–52 (если есть). */
    public static int[] общие(Container мешок) {
        if (мешок.getContainerSize() < ВСЕГО) {
            int[] о = new int[Math.min(27, мешок.getContainerSize())];
            for (int i = 0; i < о.length; ++i) о[i] = i;
            return о;
        }
        int[] о = new int[27 + ДОП];
        for (int i = 0; i < 27; ++i) о[i] = i;
        for (int i = 0; i < ДОП; ++i) о[27 + i] = ДОП_С + i;
        return о;
    }


    private ItemStack в(int[] места, ItemStack s) {
        for (int i : места) {
            int влезет;
            if (s.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack там = this.getItems().get(i);
            if (там.isEmpty() || !ItemStack.isSameItemSameComponents((ItemStack)там, (ItemStack)s) || (влезет = Math.min(там.getMaxStackSize(), this.getMaxStackSize()) - там.getCount()) <= 0) continue;
            int n = Math.min(влезет, s.getCount());
            там.grow(n);
            s.shrink(n);
        }
        for (int i : места) {
            if (s.isEmpty()) {
                return ItemStack.EMPTY;
            }
            if (!(this.getItems().get(i)).isEmpty()) continue;
            int max = Math.min(s.getMaxStackSize(), this.getMaxStackSize());
            if (s.getCount() <= max) {
                this.getItems().set(i, s);
                return ItemStack.EMPTY;
            }
            this.getItems().set(i, s.split(max));
        }
        return s.isEmpty() ? ItemStack.EMPTY : s;
    }

    public boolean прибрать() {
        return this.прибрать(Set.of());
    }

    public boolean прибрать(Set<Integer> вРуках) {
        int i;
        boolean было = false;
        for (i = 27; i < 44; ++i) {
            ItemStack s = this.getItems().get(i);
            if (s.isEmpty() || МешокБори.годится(i, s)) continue;
            this.getItems().set(i, ItemStack.EMPTY);
            ItemStack некуда = this.в(ОБЫЧНЫЕ, s);
            if (!некуда.isEmpty()) {
                this.getItems().set(i, некуда);
            }
            было = true;
        }
        for (int к = 0; к < ОДНОЙ_ВЕЩИ.length; ++к) {
            int ячейка = ОДНОЙ_ВЕЩИ[к];
            int запас = ЗАПАСНЫЕ[к];
            if (вРуках.contains(ячейка)) {
                ItemStack там = this.getItems().get(ячейка);
                if (!там.isEmpty()) {
                    ItemStack некуда;
                    this.getItems().set(ячейка, ItemStack.EMPTY);
                    ItemStack class_17992 = некуда = (this.getItems().get(запас)).isEmpty() ? this.в(new int[]{запас}, там) : там;
                    if (!некуда.isEmpty()) {
                        некуда = this.в(ОБЫЧНЫЕ, некуда);
                    }
                    if (некуда.isEmpty()) {
                        было = true;
                    } else {
                        this.getItems().set(ячейка, некуда);
                    }
                }
                было |= this.лучшееВ(запас, ячейка, ОБЫЧНЫЕ);
                continue;
            }
            было |= this.лучшееВ(ячейка, ячейка, new int[]{запас});
            было |= this.лучшееВ(ячейка, ячейка, ОБЫЧНЫЕ);
            было |= this.лучшееВ(запас, ячейка, ОБЫЧНЫЕ);
        }
        for (i = 0; i < 27; ++i) {
            ItemStack s = this.getItems().get(i);
            if (МешокБори.своя(s) != 33) continue;
            int было_ = s.getCount();
            ItemStack ост = this.в(new int[]{33}, s);
            this.getItems().set(i, ост);
            было |= ост.getCount() != было_ || ост.isEmpty();
        }
        if (было |= this.добратьБлоки()) {
            this.setChanged();
        }
        return было;
    }

    private boolean лучшееВ(int куда, int род, int[] откуда) {
        int лучшее = -1;
        int лучшийВес = МешокБори.вес(род, this.getItems().get(куда));
        for (int i : откуда) {
            int в;
            ItemStack s;
            if (i == куда || МешокБори.своя(s = this.getItems().get(i)) != род || (в = МешокБори.вес(род, s)) <= лучшийВес) continue;
            лучшее = i;
            лучшийВес = в;
        }
        if (лучшее < 0) {
            return false;
        }
        ItemStack было = this.getItems().get(куда);
        this.getItems().set(куда, (this.getItems().get(лучшее)));
        this.getItems().set(лучшее, было);
        return true;
    }

    public boolean дополнитьБлоки() {
        if (!(this.getItems().get(35)).isEmpty() || !(this.getItems().get(36)).isEmpty()) {
            return false;
        }
        boolean переложил = false;
        for (int i = 0; i < 27; ++i) {
            ItemStack s = this.getItems().get(i);
            if (!МешокБори.блок(s)) continue;
            int было = s.getCount();
            ItemStack ост = this.в(БЛОКИ, s);
            this.getItems().set(i, ост);
            переложил |= ост.isEmpty() || ост.getCount() != было;
        }
        if (переложил) {
            this.setChanged();
        }
        return переложил;
    }

    public boolean добратьБлоки() {
        boolean переложил = false;
        for (Item что : new Item[]{Items.DIRT, Items.COBBLESTONE}) {
            block1: for (int я : БЛОКИ) {
                if (!(this.getItems().get(я)).isEmpty()) continue;
                for (int i = 0; i < 27; ++i) {
                    ItemStack s = this.getItems().get(i);
                    if (!s.is(что)) continue;
                    this.getItems().set(я, s);
                    this.getItems().set(i, ItemStack.EMPTY);
                    переложил = true;
                    continue block1;
                }
            }
        }
        for (int я : БЛОКИ) {
            ItemStack там = this.getItems().get(я);
            if (!МешокБори.блок(там)) continue;
            for (int i = 0; i < 27 && там.getCount() < там.getMaxStackSize(); ++i) {
                ItemStack s = this.getItems().get(i);
                if (s.isEmpty() || !ItemStack.isSameItemSameComponents((ItemStack)там, (ItemStack)s)) continue;
                int n = Math.min(там.getMaxStackSize() - там.getCount(), s.getCount());
                там.grow(n);
                s.shrink(n);
                if (s.isEmpty()) {
                    this.getItems().set(i, ItemStack.EMPTY);
                }
                переложил = true;
            }
        }
        if (переложил) {
            this.setChanged();
        }
        return переложил;
    }

    public int блоковВЯчейке() {
        int n = 0;
        for (int я : БЛОКИ) {
            ItemStack s = this.getItems().get(я);
            if (!МешокБори.блок(s)) continue;
            n += s.getCount();
        }
        return n;
    }

    public int блоковВМешке() {
        int n = 0;
        for (int i = 0; i < 27; ++i) {
            ItemStack s = this.getItems().get(i);
            if (!МешокБори.блок(s)) continue;
            n += s.getCount();
        }
        return n;
    }

    static int вес(int ячейка, ItemStack s) {
        boolean умеет;
        if (s.isEmpty() || МешокБори.своя(s) != ячейка) {
            return 0;
        }
        if (ячейка == 31) {
            int с = Снаряжение.ступеньМеча(s);
            boolean умеет2 = с > 0 && (Снаряжение.умеетНаСтенде >= с || OpenSkills.открыт("fight", "м" + с));
            return (умеет2 ? 1000 : 100) + Math.round(Снаряжение.силаМеча(s) * 10.0f);
        }
        if (ячейка == 32) {
            return 100 + Чары.уровень(s, Enchantments.POWER);
        }
        if (ячейка == 34) {
            return 100 + Math.max(0, s.getMaxDamage() - s.getDamageValue()) / 1000;
        }
        int с = МешокБори.ступень(s);
        if (ячейка == 27) {
            if (Кирка.какВИгре()) {
                if (!МешокБори.поСилам(s)) {
                    return 10 + с;
                }
                if (КиркаХозяйки.она(s)) {
                    return 100000;
                }
            }
            return с < 3 ? 100 + с : 1000 + МешокБори.быстрота(s, Blocks.STONE.defaultBlockState());
        }
        boolean bl = умеет = с > 0 && с <= OpenSkills.инструменты();
        if (ячейка == 28) {
            return (умеет ? 10000 : 1000) + Axes.ранг(s);
        }
        if (ячейка == 29 || ячейка == 30) {
            return (умеет ? 10000 : 1000) + МешокБори.ранг(s, ячейка);
        }
        return (умеет ? 100 : 10) + с;
    }

    static int ранг(ItemStack s, int ячейка) {
        BlockState по = (ячейка == 29 ? Blocks.DIRT : Blocks.HAY_BLOCK).defaultBlockState();
        boolean золотая = Вещь26.материал(s) == ToolMaterial.GOLD;
        return (золотая ? 1 : 500) + МешокБори.быстрота(s, по);
    }

    static int быстрота(ItemStack s, BlockState по) {
        double скорость = s.getDestroySpeed(по);
        if (скорость > 1.0) {
            скорость += Чары.эффективность(s);
        }
        return (int)Math.min(499L, Math.round(скорость * 10.0));
    }

    static int ступень(ItemStack s) {
        if (!Вещь26.инструментВообще(s)) {
            return 0;
        }
        ToolMaterial m = Вещь26.материал(s);
        if (m == ToolMaterial.WOOD) {
            return 1;
        }
        // медь (новая в 26.x) — между камнем и железом, считаем как камень
        if (m == ToolMaterial.STONE || m == ToolMaterial.GOLD || m == ToolMaterial.COPPER) {
            return 2;
        }
        if (m == ToolMaterial.IRON) {
            return 3;
        }
        return m == ToolMaterial.DIAMOND ? 4 : 5;
    }

    static {
        for (int i = 0; i < 27; ++i) {
            МешокБори.ОБЫЧНЫЕ[i] = i;
        }
    }
}

