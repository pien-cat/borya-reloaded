package net.donila.friend.task;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Урожай и еда модов — в сундук (10.12): сорванное, сваренное, соки, вино, семена модов не копятся в мешке. Набралось
 * 16 штук (или вечереет) — Боря несёт их в свой сундук у дома, в тот, где такого уже больше всего, иначе в ближний с местом.
 * Себе оставляет 3 штуки еды. Нож и прочий инструмент не трогает.
 */
public final class УрожайМодовВСундук implements Task {
    static final int НАБРАЛОСЬ = 16;
    static final int СЕБЕ = 3;
    private final ДоСундука сундук = new ДоСундука();
    private BlockPos решено;
    private long смотрелВ = Long.MIN_VALUE / 2;
    private boolean кончил;

    @Override
    public String name() {
        return "несёт урожай модов в сундук";
    }

    @Override
    public int rank() {
        return 1;
    }

    /** вещь из модов еды: еда, семя культуры мода или то, что получается на станциях (сок, вино, тесто, джем) */
    static boolean урожай(ServerLevel мир, ItemStack s) {
        if (s.isEmpty() || s.isDamageableItem() || "minecraft".equals(ЕдаМодов.id(s).getNamespace())) return false;
        if (ЕдаМодов.еда(s) || ЕдаМодов.росток(s) != null) return true;
        return изКухни(мир).contains(s.getItem());
    }

    private static List<ЕдаМодов.Блюдо> кешБлюд;
    private static Set<Item> кешВыход = Set.of();

    private static Set<Item> изКухни(ServerLevel мир) {
        List<ЕдаМодов.Блюдо> все = ЕдаМодов.блюда(мир);
        if (все != кешБлюд) {
            Set<Item> вещи = new HashSet<>();
            for (ЕдаМодов.Блюдо б : все) if (!б.тип().startsWith("minecraft:crafting") || б.вид() == ЕдаМодов.Вид.ЕДА) for (ItemStack s : б.выход()) вещи.add(s.getItem());
            кешВыход = вещи;
            кешБлюд = все;
        }
        return кешВыход;
    }

    /** сколько унести: всё из модов, кроме 3 штук еды себе */
    static int лишнее(ServerLevel мир, Container мешок) {
        int n = 0, себе = СЕБЕ;
        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (!урожай(мир, s)) continue;
            int k = s.getCount();
            if (ЕдаМодов.еда(s) && себе > 0) { int оставить = Math.min(себе, k); себе -= оставить; k -= оставить; }
            n += k;
        }
        return n;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who)) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < 100L) return this.решено != null;
        this.смотрелВ = сейчас;
        this.решено = null;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 48) return false;
        int n = лишнее(мир, who.bag());
        if (n == 0 || n < НАБРАЛОСЬ && мир.isBrightOutside()) return false;
        this.решено = сундукДля(мир, who, дом);
        return this.решено != null;
    }

    /** сундук, где такого уже больше всего (и есть место), иначе ближний с местом */
    private static BlockPos сундукДля(ServerLevel мир, BoryaEntity who, HomeMemory.Дом дом) {
        BlockPos лучше = null;
        int больше = 0;
        for (BlockPos p : ЕдаМодов.сундуки(мир, who)) {
            Container я = Box.at(мир, p);
            if (я == null || !Роща.местоЕсть(я)) continue;
            int n = Box.count(я, s -> урожай(мир, s));
            if (n > больше) { больше = n; лучше = p; }
        }
        return лучше != null ? лучше : Роща.сундукСМестом(мир, who, дом);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.решено == null;
        if (!this.кончил && who.level() instanceof ServerLevel мир) {
            this.сундук.начать(who, this.решено);
            McFriend.LOGGER.info("Боря: урожай модов — несу {} шт. в сундук {}", лишнее(мир, who.bag()), this.решено.toShortString());
        }
        this.решено = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        int было = лишнее(мир, who.bag());
        ДоСундука.Итог итог = this.сундук.тик(мир, who, ящик -> переложить(мир, who.bag(), ящик));
        if (итог == ДоСундука.Итог.ИДЁТ) return;
        McFriend.LOGGER.info("Боря: урожай модов — {}, положил {}", итог == ДоСундука.Итог.ГОТОВО ? "дошёл" : "не дошёл", было - лишнее(мир, who.bag()));
        this.кончил = true;
    }

    private static void переложить(ServerLevel мир, Container мешок, Container ящик) {
        int себе = СЕБЕ;
        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (!урожай(мир, s)) continue;
            int k = s.getCount();
            if (ЕдаМодов.еда(s) && себе > 0) { int оставить = Math.min(себе, k); себе -= оставить; k -= оставить; }
            if (k <= 0) continue;
            ItemStack нести = s.split(k);
            ItemStack остаток = вставить(ящик, нести);
            if (!остаток.isEmpty()) s.grow(остаток.getCount());
        }
        мешок.setChanged();
        ящик.setChanged();
    }

    /** положить в ящик: сначала к таким же, потом в пустые клетки; вернуть то, что не влезло */
    private static ItemStack вставить(Container ящик, ItemStack s) {
        for (int i = 0; i < ящик.getContainerSize() && !s.isEmpty(); i++) {
            ItemStack там = ящик.getItem(i);
            if (там.isEmpty() || !ItemStack.isSameItemSameComponents(там, s)) continue;
            int n = Math.min(s.getCount(), Math.min(там.getMaxStackSize(), ящик.getMaxStackSize()) - там.getCount());
            if (n <= 0) continue;
            там.grow(n);
            s.shrink(n);
        }
        for (int i = 0; i < ящик.getContainerSize() && !s.isEmpty(); i++) {
            if (!ящик.getItem(i).isEmpty() || !ящик.canPlaceItem(i, s)) continue;
            ящик.setItem(i, s.split(Math.min(s.getCount(), s.getMaxStackSize())));
        }
        return s;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            this.сундук.закрыть(мир);
            this.смотрелВ = мир.getGameTime();
        }
        this.сундук.стоп(who);
        this.кончил = false;
    }
}
