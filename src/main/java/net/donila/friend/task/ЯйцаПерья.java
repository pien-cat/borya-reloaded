package net.donila.friend.task;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Животноводство, узел «Куры» (доделка 09.12): у дома подбирает яйца и перья, которые лежат на земле, — в мешок,
 * дальше они уходят в сундук с остальным лишним. Чужое (у вещи есть владелец, например брошенная тебе находка) не трогает.
 * Опыт: +1 за подобранную стопку.
 */
public final class ЯйцаПерья implements Task, Привычки.Торопится {
    static final int СМОТРЕТЬ_КАЖДЫЕ = 200;
    final String ветка, узел, имя;
    final java.util.Set<String> что;
    final int РАДИУС;
    private ItemEntity цель;
    private final Посылка посылка = new Посылка();
    private long смотрелВ = Long.MIN_VALUE / 2;

    /** привычки: ты занят тем же рядом — посмотреть сейчас, не дожидаясь интервала */
    @Override public void поторопить() { this.смотрелВ = Long.MIN_VALUE / 2; }
    private boolean кончил;
    private int начал, собрал;

    public ЯйцаПерья() {
        this("herd", "куры", java.util.Set.of("egg", "feather"), "собирает яйца и перья", 16);
    }

    /** То же для других узлов: «Яблоки» (garden.яблоки) — яблоки у дома и в роще, 24 бл. */
    public ЯйцаПерья(String ветка, String узел, java.util.Set<String> что, String имя, int радиус) {
        this.ветка = ветка; this.узел = узел; this.что = что; this.имя = имя; this.РАДИУС = радиус;
    }

    @Override
    public String name() {
        return this.имя;
    }

    @Override
    public int rank() {
        return 1;
    }

    private static final java.lang.reflect.Field[] ЧЬЁ = чьиПоля();

    /** Оба UUID вещи (кто бросил, кому можно поднять): getOwner отдаёт только бросившего. */
    private static java.lang.reflect.Field[] чьиПоля() {
        java.util.List<java.lang.reflect.Field> п = new java.util.ArrayList<>();
        for (var f : ItemEntity.class.getDeclaredFields()) if (f.getType() == UUID.class) { f.setAccessible(true); п.add(f); }
        return п.toArray(new java.lang.reflect.Field[0]);
    }

    /** У вещи есть хозяин (кто-то бросил или она только для одного игрока) — чужое. */
    public static boolean чья(ItemEntity e) {
        try {
            for (var f : ЧЬЁ) if (f.get(e) != null) return true;
        } catch (IllegalAccessException ignored) {
            return true;
        }
        return false;
    }

    boolean наше(ItemEntity e) {
        if (!e.isAlive() || чья(e)) return false;
        return this.что.contains(BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath());
    }

    List<ItemEntity> лежат(ServerLevel мир, HomeMemory.Дом дом) {
        AABB рамка = new AABB(дом.x() - РАДИУС, дом.низ() - 4, дом.z() - РАДИУС, дом.x() + РАДИУС, дом.верх() + 8, дом.z() + РАДИУС);
        return мир.getEntitiesOfClass(ItemEntity.class, рамка).stream().filter(this::наше).toList();
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт(this.ветка, this.узел)) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < Привычки.реже(who, Привычки.Дело.ФЕРМА, СМОТРЕТЬ_КАЖДЫЕ)) return false;
        this.смотрелВ = сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > РАДИУС + 16) return false;
        if (!(who.bag() instanceof МешокБори м) || !м.canAddItem(new ItemStack(Находки.вещь(this.что.iterator().next())))) return false;
        return !лежат(мир, дом).isEmpty();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.цель = null;
        this.начал = who.tickCount;
        this.собрал = 0;
        this.посылка.сброс();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || who.tickCount - this.начал > 1200) { this.кончил = true; return; }
        if (this.цель == null || !наше(this.цель)) {
            this.цель = лежат(мир, дом).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(who))).orElse(null);
            if (this.цель == null) { закончить(who); return; }
        }
        if (who.distanceTo(this.цель) > 1.6) {
            this.посылка.к(who, this.цель.blockPosition(), this.цель.position(), 1.0);
            return;
        }
        who.stop();
        ItemStack s = this.цель.getItem();
        String что = s.getHoverName().getString();
        int было = s.getCount();
        ItemStack остаток = who.bag() instanceof МешокБори м ? м.addItem(s.copy()) : s;
        if (остаток.isEmpty()) this.цель.discard(); else this.цель.setItem(остаток);
        if (остаток.getCount() == было) { закончить(who); return; } // мешок полон
        this.собрал++;
        McFriend.LOGGER.info("Боря: {} — подобрал {} ×{}", this.узел, что, было - остаток.getCount());
        this.цель = null;
    }

    private void закончить(BoryaEntity who) {
        if (this.собрал > 0) {
            int n = this.собрал;
            UUID чей = Хозяева.хозяин(who);
            Runnable опыт = () -> НовыеВетки.опыт(this.ветка, n, this.имя);
            if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
        }
        this.кончил = true;
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        this.цель = null;
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
