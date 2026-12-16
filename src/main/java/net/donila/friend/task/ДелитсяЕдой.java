package net.donila.friend.task;

import net.donila.friend.port.Порт26;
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
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.core.component.DataComponents;

/**
 * Дружба, узел «Делится едой» (friend.делится, 09.12): ты голодная (3 окорочка и меньше), рядом в 24 бл —
 * Боря подходит и бросает тебе еду из мешка (лучшую по сытости, без вредной и без золотой), сколько нужно до сытости, но не больше 4.
 * Себе оставляет: если сам голоден (сытость < 5) — не делится. Не чаще раза в 2 мин. Опыт дружбе: +2.
 * Поднять брошенное можешь только ты (у вещи владелец), иначе Боря подобрал бы обратно.
 */
public final class ДелитсяЕдой implements Task {
    public static final Identifier ДЕРЖИ = McFriend.id("friend_share");
    static final int ГОЛОДНА = 6;
    static final long ПАУЗА = 2400L;
    private final Посылка посылка = new Посылка();
    private long можноС = Long.MIN_VALUE / 2;
    private boolean кончил;
    private int начал;

    @Override
    public String name() {
        return "несёт тебе еду";
    }

    @Override
    public int rank() {
        return 11; // выше «Ходить за тобой» (10), чтобы перебить его; ниже срочных дел
    }

    static boolean можно(BoryaEntity who) {
        if (who.isSleeping() || who.isInWater() || who.вОбмороке()) return false;
        Task дело = who.tasks().current();
        return дело == null || дело instanceof NothingToDo || дело instanceof HomeIdle || дело instanceof Follow;
    }

    static int сытость(ItemStack s) {
        FoodProperties е = s.get(DataComponents.FOOD);
        return е == null ? 0 : е.nutrition();
    }

    /** Ячейка лучшей еды в мешке или -1. */
    static int лучшая(Container мешок) {
        int лучш = -1, сколько = 0;
        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (s.isEmpty() || !Поесть.можноСамому(s)) continue;
            int с = сытость(s);
            if (с > сколько) { сколько = с; лучш = i; }
        }
        return лучш;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || мир.getGameTime() < this.можноС) return false;
        if (who.tickCount % 40 != 0 || !можно(who) || !OpenSkills.открыт("friend", "делится")) return false;
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.isCreative() || ты.distanceTo(who) > 24.0 || ты.getFoodData().getFoodLevel() > ГОЛОДНА) return false;
        if (who.meters().value("сытость") < 5.0) return false;
        return лучшая(who.bag()) >= 0;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.начал = who.tickCount;
        this.посылка.сброс();
        McFriend.LOGGER.info("Боря: делится едой — ты голодная, несу");
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        Player ты = Встречает.хозяин(who);
        if (ты == null || who.tickCount - this.начал > 600) { this.кончил = true; return; }
        if (who.distanceTo(ты) > 3.5) {
            this.посылка.к(who, ты.blockPosition(), ты.position(), 1.0);
            return;
        }
        who.stop();
        who.getLookControl().setLookAt(ты.getX(), ты.getEyeY(), ты.getZ());
        Container мешок = who.bag();
        int i = лучшая(мешок);
        if (i < 0) { this.кончил = true; return; }
        ItemStack s = мешок.getItem(i);
        int нужно = Math.max(1, Math.min(4, (int) Math.ceil((20 - ты.getFoodData().getFoodLevel()) / (double) Math.max(1, сытость(s)))));
        ItemStack даю = s.split(Math.min(нужно, s.getCount()));
        мешок.setChanged();
        Vec3 у = who.getEyePosition();
        Vec3 к = ты.getEyePosition().subtract(у);
        double д = Math.max(0.5, к.length());
        ItemEntity вещь = new ItemEntity(мир, у.x, у.y - 0.3, у.z, даю, к.x / д * 0.3, 0.2, к.z / д * 0.3);
        вещь.setDefaultPickUpDelay();
        вещь.setTarget(ты.getUUID());
        мир.addFreshEntity(вещь);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        СвоиРеплики.сказать(who, ДЕРЖИ, ты);
        McFriend.LOGGER.info("Боря: делится едой — бросил тебе {} ×{} (у тебя голод {})", даю.getHoverName().getString(), даю.getCount(), ты.getFoodData().getFoodLevel());
        this.можноС = мир.getGameTime() + ПАУЗА;
        UUID чей = Хозяева.хозяин(who);
        Runnable опыт = () -> НовыеВетки.опыт("friend", 2, "поделился едой");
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
