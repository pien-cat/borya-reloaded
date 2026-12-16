package net.donila.friend.task;

import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Животноводство, узел «В сундук» (herd.всундук, 09.12): собранное от животных — яйца, перья, шерсть, молоко, кожу —
 * Боря несёт в сундук у дома, как только набралось 8 штук (и раньше, если вечереет). Сундук — ближний с местом, как для саженцев.
 * Опыт: +1 за ходку.
 */
public final class ДобычуВСундук implements Task {
    static final Set<String> СТАДО = Set.of("egg", "feather", "milk_bucket", "leather", "rabbit_hide", "white_wool", "orange_wool", "magenta_wool",
        "light_blue_wool", "yellow_wool", "lime_wool", "pink_wool", "gray_wool", "light_gray_wool", "cyan_wool", "purple_wool", "blue_wool",
        "brown_wool", "green_wool", "red_wool", "black_wool");
    static final int НАБРАЛОСЬ = 8;
    private final ДоСундука сундук = new ДоСундука();
    private BlockPos решено;
    private long смотрелВ = Long.MIN_VALUE / 2;
    private boolean кончил;

    @Override
    public String name() {
        return "несёт добычу от животных в сундук";
    }

    @Override
    public int rank() {
        return 1;
    }

    static boolean стадное(ItemStack s) {
        return !s.isEmpty() && СТАДО.contains(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath());
    }

    static int сколько(Container мешок) {
        int n = 0;
        for (int i = 0; i < мешок.getContainerSize(); i++) if (стадное(мешок.getItem(i))) n += мешок.getItem(i).getCount();
        return n;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт("herd", "всундук")) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < 100L) return this.решено != null;
        this.смотрелВ = сейчас;
        this.решено = null;
        HomeMemory.Дом дом = who.дом().дом();
        int n = сколько(who.bag());
        if (дом == null || n == 0 || n < НАБРАЛОСЬ && мир.isBrightOutside()) return false;
        if (Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 48) return false;
        this.решено = Роща.сундукСМестом(мир, who, дом);
        return this.решено != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.решено == null;
        if (!this.кончил) {
            this.сундук.начать(who, this.решено);
            McFriend.LOGGER.info("Боря: в сундук — несу {} шт. от животных в {}", сколько(who.bag()), this.решено.toShortString());
        }
        this.решено = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        int было = сколько(who.bag());
        ДоСундука.Итог итог = this.сундук.тик(мир, who, ящик -> Box.move(who.bag(), ящик, ДобычуВСундук::стадное, Integer.MAX_VALUE));
        if (итог == ДоСундука.Итог.ИДЁТ) return;
        int положил = было - сколько(who.bag());
        McFriend.LOGGER.info("Боря: в сундук — {}, положил {}", итог == ДоСундука.Итог.ГОТОВО ? "дошёл" : "не дошёл", положил);
        if (положил > 0) {
            UUID чей = Хозяева.хозяин(who);
            Runnable опыт = () -> НовыеВетки.опыт("herd", 1, "в сундук");
            if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
        }
        this.кончил = true;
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
