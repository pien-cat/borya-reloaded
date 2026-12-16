package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerLevel;

/**
 * Животноводство, узел «Пастух» (herd.пастух; решение 07.12 — лишних можно на мясо): на своём дворе (24 бл от дома)
 * Боря держит не больше {@link #НЕ_БОЛЬШЕ} животных одного вида (курицы, коровы, овцы, свиньи, кролики).
 * Лишних — по одному за раз — забивает и подбирает мясо и прочее, что выпало.
 * Не трогает: детёнышей, животных с именем (бирка), на поводке, чужих ({@link ЧьиЖивотные}), лошадей, питомцев.
 * Опыт ветке: +2 за голову.
 */
public final class Пастух implements Task {
    public static final int НЕ_БОЛЬШЕ = 10;
    static final long СМОТРЕТЬ_КАЖДЫЕ = 400L;
    static final Set<String> ДОБЫЧА = Set.of("beef", "porkchop", "mutton", "chicken", "rabbit", "leather", "feather", "rabbit_hide", "rabbit_foot",
        "white_wool", "orange_wool", "magenta_wool", "light_blue_wool", "yellow_wool", "lime_wool", "pink_wool", "gray_wool", "light_gray_wool",
        "cyan_wool", "purple_wool", "blue_wool", "brown_wool", "green_wool", "red_wool", "black_wool", "cooked_beef", "cooked_porkchop",
        "cooked_mutton", "cooked_chicken", "cooked_rabbit");
    /** для теста: смотреть без паузы */
    public static volatile boolean СРАЗУ;

    private Animal кто;
    private final Посылка посылка = new Посылка();
    private long смотрелВ = Long.MIN_VALUE / 2;
    private boolean кончил;
    private int начал, билВ, послеУбил = -1;
    private AABB где;

    @Override
    public String name() {
        return this.послеУбил >= 0 ? "подбирает мясо" : "пастух: лишнее животное на мясо";
    }

    @Override
    public int rank() {
        return 1;
    }

    static boolean можно(BoryaEntity who, Animal ж) {
        return ж.isAlive() && !ж.isBaby() && !ж.hasCustomName() && !ж.isLeashed() && ЧьиЖивотные.стадное(ж) && !ЧьиЖивотные.чужое(who, ж);
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт("herd", "пастух")) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < (СРАЗУ ? 40L : Привычки.реже(who, Привычки.Дело.ФЕРМА, СМОТРЕТЬ_КАЖДЫЕ))) return false;
        this.смотрелВ = сейчас;
        this.кто = null;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > ЧьиЖивотные.ДВОР + 16) return false;
        int r = ЧьиЖивотные.ДВОР;
        AABB рамка = new AABB(дом.x() - r, дом.низ() - 6, дом.z() - r, дом.x() + r, дом.верх() + 6, дом.z() + r);
        for (Class<? extends Animal> вид : ЧьиЖивотные.СТАДО) {
            List<Animal> все = мир.getEntitiesOfClass(Animal.class, рамка, ж -> ж.getClass() == вид && ж.isAlive() && ЧьиЖивотные.наДворе(дом, ж.getX(), ж.getZ()));
            if (все.size() <= НЕ_БОЛЬШЕ) continue;
            List<Animal> можно = new ArrayList<>(все.stream().filter(ж -> можно(who, ж)).toList());
            // лишние — сверх нормы; считаем всех (и детёнышей), а забиваем только взрослых без имени
            if (можно.isEmpty()) continue;
            можно.sort(Comparator.comparingDouble(ж -> ж.distanceToSqr(who)));
            this.кто = можно.get(0);
            McFriend.LOGGER.info("Боря: пастух — {} у дома {} (больше {}), одного на мясо", вид.getSimpleName(), все.size(), НЕ_БОЛЬШЕ);
            return true;
        }
        return false;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.кто == null;
        this.начал = who.tickCount;
        this.билВ = -100;
        this.послеУбил = -1;
        this.где = null;
        this.посылка.сброс();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        if (this.послеУбил >= 0) {
            подбирать(who, мир);
            return;
        }
        Animal ж = this.кто;
        if (ж == null || who.tickCount - this.начал > 1200) { this.кончил = true; return; }
        if (!ж.isAlive()) {
            this.послеУбил = 0;
            this.где = ж.getBoundingBox().inflate(3.0);
            UUID чей = Хозяева.хозяин(who);
            Runnable опыт = () -> НовыеВетки.опыт("herd", 2, "пастух");
            if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
            McFriend.LOGGER.info("Боря: пастух — забил {}", ж.getType().getDescription().getString());
            return;
        }
        if (!можно(who, ж)) { this.кончил = true; return; }
        who.getLookControl().setLookAt(ж.getX(), ж.getEyeY(), ж.getZ());
        if (who.distanceTo(ж) > 2.2) {
            this.посылка.к(who, ж.blockPosition(), ж.position(), 1.0);
            return;
        }
        who.stop();
        if (who.tickCount - this.билВ < 12) return;
        this.билВ = who.tickCount;
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        ItemStack меч = who.getMainHandItem();
        float сила = Снаряжение.ступеньМеча(меч) > 0 ? Снаряжение.урон(меч, ж) : 4.0f;
        ж.hurt(who.damageSources().mobAttack(who), сила);
    }

    private void подбирать(BoryaEntity who, ServerLevel мир) {
        if (++this.послеУбил > 100 || this.где == null) { this.кончил = true; return; }
        List<ItemEntity> лежит = мир.getEntitiesOfClass(ItemEntity.class, this.где, e -> e.isAlive() && ДОБЫЧА.contains(Загон.id(e.getItem())) && e.getItem().getCount() > 0);
        if (лежит.isEmpty()) {
            if (this.послеУбил > 20) this.кончил = true;
            return;
        }
        ItemEntity e = лежит.stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(who))).get();
        if (who.distanceTo(e) > 1.8) {
            this.посылка.к(who, e.blockPosition(), e.position(), 1.0);
            return;
        }
        ItemStack s = e.getItem().copy();
        ItemStack ост = who.stow(s);
        if (ост.isEmpty()) e.discard(); else e.setItem(ост);
        McFriend.LOGGER.info("Боря: пастух — подобрал {} × {}", s.getCount() - ост.getCount(), Загон.id(s));
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        if (who.level() instanceof ServerLevel мир) this.смотрелВ = мир.getGameTime();
        this.кто = null;
        this.послеУбил = -1;
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
