package net.donila.friend.task;

import net.donila.friend.port.ЗадачиПорт26;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeMemory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.OwnableEntity;

/**
 * Животноводство: чьё животное. Правило всей ветки — чужих животных Боря не трогает (не кормит, не ведёт, не забивает):
 *  - приручённое другим игроком (лошадь, волк и т. п. с хозяином — не хозяином Бори);
 *  - на поводке у другого игрока или привязанное к столбу забора не у своего дома;
 *  - стоит в огороженном загоне не у своего дома (двор — {@link #ДВОР} бл от середины дома Бори).
 * Загон у своего дома и животные на своём дворе — хозяина Бори.
 * Проверка «в загоне» — заливка от ног животного (Поесть.загон), запоминается на 30 с.
 */
public final class ЧьиЖивотные {
    /** свой двор: до стольких блоков от середины дома */
    public static final int ДВОР = 24;
    /** 12.12: огороженные дворы и загоны игрока до стольких блоков от дома — её (огород и загон бывают в 48+ бл) */
    public static final int ФЕРМА_ДАЛЬ = 64;
    /** Виды, которых Боря водит и пасёт (точный класс). */
    public static final List<Class<? extends Animal>> СТАДО = List.of(Chicken.class, Cow.class, Sheep.class, Pig.class, Rabbit.class);
    private record Загон(BlockPos где, boolean да, long до) {}
    private static final Map<Animal, Загон> ЗАГОНЫ = new WeakHashMap<>();

    private ЧьиЖивотные() {}

    public static boolean стадное(Animal ж) {
        return СТАДО.contains(ж.getClass());
    }

    public static boolean наДворе(HomeMemory.Дом дом, double x, double z) {
        return дом != null && Math.hypot(x - дом.x(), z - дом.z()) <= ДВОР;
    }

    static boolean свойИгрок(BoryaEntity who, UUID кто) {
        if (кто == null) return false;
        UUID хозяин = Хозяева.хозяин(who);
        if (хозяин != null) return хозяин.equals(кто);
        Player ты = Встречает.хозяин(who);
        return ты != null && ты.getUUID().equals(кто);
    }

    /** Чужое — не трогать. */
    public static boolean чужое(BoryaEntity who, Animal ж) {
        if (!(who.level() instanceof ServerLevel мир)) return true;
        HomeMemory.Дом дом = who.дом().дом();
        if (ж instanceof OwnableEntity ручное && ЗадачиПорт26.хозяин(ручное) != null && !свойИгрок(who, ЗадачиПорт26.хозяин(ручное))) return true;
        if (ж.isLeashed()) {
            Entity держит = ж.getLeashHolder();
            if (держит == who) return false;
            if (держит instanceof Player игрок) return !свойИгрок(who, игрок.getUUID());
            if (держит instanceof LeashFenceKnotEntity столб) return !наДворе(дом, столб.getX(), столб.getZ());
            return true;
        }
        if (наДворе(дом, ж.getX(), ж.getZ())) return false;
        if (!вЗагоне(мир, ж)) return false;
        // в загоне: её, если загон у дома (до ФЕРМА_ДАЛЬ) или на её ферме из настроек, а рядом нет другого игрока — агент еды из модов, 12.12
        for (Player игрок : мир.players()) if (!свойИгрок(who, игрок.getUUID()) && игрок.distanceTo(ж) <= 32.0) return true;
        if (дом != null && Math.hypot(ж.getX() - дом.x(), ж.getZ() - дом.z()) <= ФЕРМА_ДАЛЬ) return false;
        return !net.donila.friend.entity.ЗоныИгрока.наФерме(who, ж.blockPosition());
    }

    static boolean вЗагоне(ServerLevel мир, Animal ж) {
        long сейчас = мир.getGameTime();
        BlockPos где = ж.blockPosition();
        Загон з = ЗАГОНЫ.get(ж);
        if (з != null && з.до() > сейчас && з.где().distManhattan(где) <= 2) return з.да();
        boolean да = Поесть.загон(мир, где);
        ЗАГОНЫ.put(ж, new Загон(где, да, сейчас + 600L));
        return да;
    }
}
