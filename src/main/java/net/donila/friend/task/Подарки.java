package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Дружба, узел «Подарки» (friend.подарки, 09.12): в простое, когда ты рядом (16 бл), Боря иногда (не чаще раза в 10 мин,
 * шанс 1/3 на проверку раз в минуту) дарит мелочь из мешка: цветок, перо, яблоко или ягоды — по одной штуке.
 * Нет такого в мешке — не дарит. Опыт дружбе: +2. Поднять подарок можешь только ты.
 */
public final class Подарки implements Task {
    public static final Identifier ДАРЮ = McFriend.id("friend_gift");
    static final Set<String> МЕЛОЧЬ = Set.of("dandelion", "poppy", "blue_orchid", "allium", "azure_bluet", "red_tulip", "orange_tulip",
        "white_tulip", "pink_tulip", "oxeye_daisy", "cornflower", "lily_of_the_valley", "sunflower", "lilac", "rose_bush", "peony",
        "torchflower", "feather", "apple", "sweet_berries", "glow_berries");
    static final long ПАУЗА = 12000L;
    static final long СМОТРЕТЬ = 1200L;
    private final Посылка посылка = new Посылка();
    private long можноС = Long.MIN_VALUE / 2, смотрелВ = Long.MIN_VALUE / 2;
    private boolean кончил;
    private int начал;
    /** Для теста: следующая проверка — без жребия и паузы. */
    public static volatile boolean ТОЧНО;

    @Override
    public String name() {
        return "несёт тебе подарок";
    }

    @Override
    public int rank() {
        return 11;
    }

    static boolean мелочь(ItemStack s) {
        return !s.isEmpty() && МЕЛОЧЬ.contains(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath());
    }

    static int какой(Container мешок, net.minecraft.util.RandomSource r) {
        int n = 0, выбор = -1;
        for (int i = 0; i < мешок.getContainerSize(); i++) {
            if (!мелочь(мешок.getItem(i))) continue;
            if (r.nextInt(++n) == 0) выбор = i; // равновероятно среди подходящих ячеек
        }
        return выбор;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !ДелитсяЕдой.можно(who) || !OpenSkills.открыт("friend", "подарки")) return false;
        long сейчас = мир.getGameTime();
        boolean точно = ТОЧНО;
        if (!точно && (сейчас < this.можноС || сейчас - this.смотрелВ < СМОТРЕТЬ)) return false;
        this.смотрелВ = сейчас;
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.distanceTo(who) > 16.0 || какой(who.bag(), who.getRandom()) < 0) return false;
        if (!точно && who.getRandom().nextInt(3) != 0) return false;
        ТОЧНО = false;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.начал = who.tickCount;
        this.посылка.сброс();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        Player ты = Встречает.хозяин(who);
        if (ты == null || who.tickCount - this.начал > 600) { this.кончил = true; return; }
        if (who.distanceTo(ты) > 3.0) {
            this.посылка.к(who, ты.blockPosition(), ты.position(), 1.0);
            return;
        }
        who.stop();
        who.getLookControl().setLookAt(ты.getX(), ты.getEyeY(), ты.getZ());
        Container мешок = who.bag();
        int i = какой(мешок, who.getRandom());
        if (i < 0) { this.кончил = true; return; }
        ItemStack даю = мешок.getItem(i).split(1);
        мешок.setChanged();
        Vec3 у = who.getEyePosition();
        Vec3 к = ты.getEyePosition().subtract(у);
        double д = Math.max(0.5, к.length());
        ItemEntity вещь = new ItemEntity(мир, у.x, у.y - 0.3, у.z, даю, к.x / д * 0.25, 0.2, к.z / д * 0.25);
        вещь.setDefaultPickUpDelay();
        вещь.setTarget(ты.getUUID());
        мир.addFreshEntity(вещь);
        мир.sendParticles(ParticleTypes.HEART, у.x, у.y + 0.4, у.z, 4, 0.3, 0.3, 0.3, 0.0);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        СвоиРеплики.сказать(who, ДАРЮ, ты);
        McFriend.LOGGER.info("Боря: подарок — {} тебе", даю.getHoverName().getString());
        this.можноС = мир.getGameTime() + ПАУЗА;
        UUID чей = Хозяева.хозяин(who);
        Runnable опыт = () -> НовыеВетки.опыт("friend", 2, "подарок");
        if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
        this.кончил = true;
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
