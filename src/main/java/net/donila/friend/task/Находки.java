package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.skills.MineProgress;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Узел шахты «Находки» (в бете был «Скоро»). За каждую добытую Борей руду (вместе или в своей шахте) —
 * шанс ШАНС найти: книгу с чарами (60%), золотое яблоко (30%), пластинку (10%). Не чаще раза в ПАУЗА тиков.
 * Хозяин в 10 бл — бросает находку тебе (поднять можешь только ты), иначе кладёт в мешок (не влезло — роняет рядом).
 * Вызов — из mixin НаходкиВШахте (после начисления опыта за руду).
 */
public final class Находки {
    public static final Identifier НАШЁЛ = McFriend.id("mine_find");
    public static final Identifier НАШЁЛ_В_МЕШОК = McFriend.id("mine_find_bag");
    static final float ШАНС = 0.012f;
    static final long ПАУЗА = 2400L;
    static final List<String> ПЛАСТИНКИ = List.of("music_disc_13", "music_disc_cat", "music_disc_blocks", "music_disc_chirp",
        "music_disc_far", "music_disc_mall", "music_disc_mellohi", "music_disc_stal", "music_disc_strad", "music_disc_wait");
    private static final Map<BoryaEntity, Long> БЫЛО = new WeakHashMap<>();
    /** Кто сейчас бьёт руду (ставят mixin НаходкиКто/НаходкиКтоСам). */
    public static final ThreadLocal<BoryaEntity> КТО = new ThreadLocal<>();
    /** Для теста: следующая добыча — точно находка. */
    public static volatile boolean ТОЧНО;

    private Находки() {}

    public static boolean открыт(BoryaEntity who) {
        UUID х = Хозяева.хозяин(who);
        boolean[] да = {false};
        if (х != null) Хозяева.дляНавыков(х, () -> да[0] = MineProgress.взят("находки"));
        else да[0] = MineProgress.взят("находки");
        return да[0];
    }

    public static void руда(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир) || !открыт(who)) return;
        long сейчас = мир.getGameTime();
        RandomSource r = who.getRandom();
        if (!ТОЧНО) {
            Long было = БЫЛО.get(who);
            if (было != null && сейчас - было < ПАУЗА) return;
            if (r.nextFloat() >= ШАНС) return;
        }
        ТОЧНО = false;
        БЫЛО.put(who, сейчас);
        ItemStack что = находка(мир, r);
        if (что.isEmpty()) return;
        String имя = что.getHoverName().getString();
        Player ты = Встречает.хозяин(who);
        Vec3 у = who.getEyePosition();
        мир.sendParticles(ParticleTypes.HAPPY_VILLAGER, у.x, у.y + 0.3, у.z, 10, 0.4, 0.4, 0.4, 0.0);
        мир.playSound(null, who.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.8f, 1.4f);
        if (ты != null && ты.distanceTo(who) <= 10.0) {
            Vec3 к = ты.getEyePosition().subtract(у);
            double д = Math.max(0.5, к.length());
            ItemEntity вещь = new ItemEntity(мир, у.x, у.y - 0.3, у.z, что,
                к.x / д * 0.35, 0.25, к.z / д * 0.35);
            вещь.setDefaultPickUpDelay();
            вещь.setTarget(ты.getUUID());
            мир.addFreshEntity(вещь);
            СвоиРеплики.сказать(who, НАШЁЛ, ты);
            McFriend.LOGGER.info("Боря: находка в шахте — {}, бросил тебе", имя);
            return;
        }
        ItemStack остаток = who.bag() instanceof МешокБори м ? м.addItem(что) : что;
        if (!остаток.isEmpty()) Порт26.spawnAtLocation(who, остаток, 0.5f);
        СвоиРеплики.сказать(who, НАШЁЛ_В_МЕШОК, who);
        McFriend.LOGGER.info("Боря: находка в шахте — {}, {}", имя, остаток.isEmpty() ? "в мешок" : "мешок полон, уронил рядом");
    }

    static ItemStack находка(ServerLevel мир, RandomSource r) {
        float x = r.nextFloat();
        if (x < 0.6f) {
            ItemStack книга = new ItemStack(вещь("book"));
            return EnchantmentHelper.enchantItem(r, книга, 5 + r.nextInt(11), мир.registryAccess(), Optional.empty());
        }
        if (x < 0.9f) return new ItemStack(вещь("golden_apple"));
        return new ItemStack(вещь(ПЛАСТИНКИ.get(r.nextInt(ПЛАСТИНКИ.size()))));
    }

    static Item вещь(String id) {
        return (Item) BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id));
    }
}
