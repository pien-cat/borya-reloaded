package net.donila.friend.task;

import net.donila.friend.port.ЗадачиПорт26;
import net.donila.friend.port.Порт26;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;

/**
 * Кормит твоих питомцев (базовое поведение, без узла навыков): котов — сырой рыбой (треска, лосось) из мешка,
 * собак (волков) — мясом (сырое или жареное). Питомец ранен — подходит и кормит, пока не вылечит (до 4 кусков за раз);
 * просто так — угощает изредка (не чаще раза в 5 мин). Только питомцев своего хозяина (тот, чей Боря; ничей Боря — ближайшего
 * игрока), чужих не трогает. Котов кормить нечем — говорит и при случае идёт порыбачить ({@link Рыбалка#котамНадо}).
 * Лечение — как у ванильного корма из рук: кот +сытость, волк +2×сытость.
 */
public final class КормитПитомцев implements Task {
    public static final Identifier КОТ_ЛЕЧИТ = McFriend.id("pet_feed_cat");
    public static final Identifier ПЁС_ЛЕЧИТ = McFriend.id("pet_feed_wolf");
    public static final Identifier КОТ_УГОЩАЕТ = McFriend.id("pet_treat_cat");
    public static final Identifier ПЁС_УГОЩАЕТ = McFriend.id("pet_treat_wolf");
    public static final Identifier НЕТ_РЫБЫ = McFriend.id("pet_no_fish");
    public static final Identifier НЕТ_МЯСА = McFriend.id("pet_no_meat");
    static final double РАДИУС = 20.0;
    static final long УГОЩАТЬ_ПАУЗА = 6000L;
    static final long СМОТРЕТЬ_УГОЩЕНИЕ = 1200L;
    static final long НЕЧЕМ_ПАУЗА = 6000L;
    static final Set<String> РЫБА = Set.of("cod", "salmon");
    static final Set<String> МЯСО = Set.of("beef", "cooked_beef", "porkchop", "cooked_porkchop", "mutton", "cooked_mutton",
        "chicken", "cooked_chicken", "rabbit", "cooked_rabbit");
    /** Для теста: следующая проверка угощения — без жребия и паузы. */
    public static volatile boolean ТОЧНО;

    private final Посылка посылка = new Посылка();
    private TamableAnimal кого;
    private boolean лечит, кончил, сказал;
    private int начал, дал, кормилВ;
    private long угощатьС = Long.MIN_VALUE / 2, смотрелВ = Long.MIN_VALUE / 2, нечемСказалВ = Long.MIN_VALUE / 2;

    @Override
    public String name() {
        return "кормит питомца";
    }

    @Override
    public int rank() {
        return 11; // как «Делится едой»: перебивает «Ходить за тобой»
    }

    @Override
    public String doing() {
        return this.кого == null ? "" : (кот(this.кого) ? "кота" : "собаку") + (this.лечит ? ", лечит" : ", угощает");
    }

    static boolean кот(TamableAnimal п) {
        return п instanceof Cat;
    }

    static String имя(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
    }

    static boolean корм(TamableAnimal п, ItemStack s) {
        if (s.isEmpty()) return false;
        return кот(п) ? РЫБА.contains(имя(s)) : МЯСО.contains(имя(s));
    }

    static int гдеКорм(Container мешок, TamableAnimal п) {
        int лучш = -1, сытость = -1;
        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (!корм(п, s)) continue;
            int с = сытость(s);
            // раненого — самым сытным, угощать — самым простым
            if (лучш < 0 || с > сытость) { лучш = i; сытость = с; }
        }
        return лучш;
    }

    static int сытость(ItemStack s) {
        FoodProperties е = s.get(DataComponents.FOOD);
        return е == null ? 1 : е.nutrition();
    }

    /** Чьих питомцев кормит Боря: хозяина; ничей Боря — ближайшего игрока. */
    static UUID чей(BoryaEntity who) {
        UUID х = Хозяева.хозяин(who);
        if (х != null) return х;
        Player ты = Встречает.хозяин(who);
        return ты == null ? null : ты.getUUID();
    }

    static boolean ранен(TamableAnimal п) {
        return п.getHealth() < п.getMaxHealth() - 0.5f;
    }

    static List<TamableAnimal> питомцы(BoryaEntity who, ServerLevel мир, UUID чей) {
        return мир.getEntitiesOfClass(TamableAnimal.class, who.getBoundingBox().inflate(РАДИУС),
            п -> (п instanceof Cat || п instanceof Wolf) && п.isAlive() && п.isTame() && чей.equals(ЗадачиПорт26.хозяин(п)) && !п.isInWater());
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || who.tickCount % 40 != 0) return false;
        if (!ДелитсяЕдой.можно(who) || who.ordered() || who.враги().рядом(who, 12.0)) return false;
        UUID чей = чей(who);
        if (чей == null) return false;
        long сейчас = мир.getGameTime();
        List<TamableAnimal> все = питомцы(who, мир, чей);
        if (все.isEmpty()) return false;
        все.sort(Comparator.comparingDouble(п -> п.distanceToSqr((Entity) who)));
        boolean котамНечем = false, псамНечем = false;
        for (TamableAnimal п : все) {
            if (!ранен(п)) continue;
            if (гдеКорм(who.bag(), п) >= 0) { this.кого = п; this.лечит = true; return true; }
            if (кот(п)) котамНечем = true; else псамНечем = true;
        }
        if (котамНечем || псамНечем) нечем(who, сейчас, котамНечем);
        boolean точно = ТОЧНО;
        if (!точно && (сейчас < this.угощатьС || сейчас - this.смотрелВ < СМОТРЕТЬ_УГОЩЕНИЕ)) return false;
        this.смотрелВ = сейчас;
        boolean есть = false;
        for (TamableAnimal п : все) if (кот(п) && гдеКорм(who.bag(), п) < 0) котамНечем = true;
        if (котамНечем) нечем(who, сейчас, true);
        if (!точно && who.getRandom().nextInt(4) != 0) return false;
        for (TamableAnimal п : все) {
            if (гдеКорм(who.bag(), п) < 0) continue;
            this.кого = п; this.лечит = false; есть = true;
            break;
        }
        if (!есть) return false;
        ТОЧНО = false;
        return true;
    }

    private void нечем(BoryaEntity who, long сейчас, boolean коты) {
        if (коты) {
            Рыбалка р = who.tasks().найти(Рыбалка.class);
            if (р != null) р.котамНадо(сейчас);
        }
        if (сейчас - this.нечемСказалВ < НЕЧЕМ_ПАУЗА) return;
        this.нечемСказалВ = сейчас;
        СвоиРеплики.сказать(who, коты ? НЕТ_РЫБЫ : НЕТ_МЯСА, null);
        McFriend.LOGGER.info("Боря: питомцы — {} кормить нечем", коты ? "котов" : "собак");
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.кого == null;
        this.начал = who.tickCount;
        this.дал = 0;
        this.кормилВ = -100;
        this.сказал = false;
        this.посылка.сброс();
        if (!this.кончил) McFriend.LOGGER.info("Боря: питомцы — иду {} {} ({}/{})", this.лечит ? "лечить" : "угостить", кот(this.кого) ? "кота" : "собаку",
            String.format("%.1f", this.кого.getHealth()), String.format("%.1f", this.кого.getMaxHealth()));
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        TamableAnimal п = this.кого;
        if (п == null || !п.isAlive() || who.tickCount - this.начал > 600 || п.distanceTo(who) > РАДИУС + 8) { закончить(who, мир, "питомец пропал или далеко"); return; }
        if (who.враги().рядом(who, 10.0)) { закончить(who, мир, "злые рядом"); return; }
        if (who.distanceTo(п) > 2.3) {
            this.посылка.к(who, п.blockPosition(), п.position(), 1.0);
            return;
        }
        who.stop();
        who.getLookControl().setLookAt(п.getX(), п.getEyeY(), п.getZ());
        if (who.tickCount - this.кормилВ < 15) return;
        if (this.лечит && !ранен(п) || !this.лечит && this.дал > 0 || this.дал >= 4) { закончить(who, мир, "накормил"); return; }
        Container мешок = who.bag();
        int i = гдеКорм(мешок, п);
        if (i < 0) { закончить(who, мир, "корм кончился"); return; }
        ItemStack s = мешок.getItem(i);
        ItemStack кусок = s.copyWithCount(1);
        s.shrink(1);
        мешок.setChanged();
        int сыт = сытость(кусок);
        float было = п.getHealth();
        п.heal(кот(п) ? сыт : 2.0f * сыт);
        this.дал++;
        this.кормилВ = who.tickCount;
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        п.getLookControl().setLookAt(who.getX(), who.getEyeY(), who.getZ());
        мир.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, кусок.getItem()), п.getX(), п.getEyeY(), п.getZ(), 8, 0.15, 0.1, 0.15, 0.05);
        мир.sendParticles(ParticleTypes.HEART, п.getX(), п.getEyeY() + 0.4, п.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
        SoundEvent звук = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace(кот(п) ? "entity.cat.eat" : "entity.generic.eat"));
        if (звук != null) мир.playSound(null, п.getX(), п.getY(), п.getZ(), звук, SoundSource.NEUTRAL, 1.0f, 1.0f);
        McFriend.LOGGER.info("Боря: питомцы — дал {} {} ({} → {} из {})", кот(п) ? "коту" : "собаке", кусок.getHoverName().getString(),
            String.format("%.1f", было), String.format("%.1f", п.getHealth()), String.format("%.1f", п.getMaxHealth()));
        if (!this.сказал) {
            this.сказал = true;
            СвоиРеплики.сказать(who, кот(п) ? (this.лечит ? КОТ_ЛЕЧИТ : КОТ_УГОЩАЕТ) : (this.лечит ? ПЁС_ЛЕЧИТ : ПЁС_УГОЩАЕТ), this);
        }
    }

    private void закончить(BoryaEntity who, ServerLevel мир, String почему) {
        if (this.кончил) return;
        this.кончил = true;
        who.stop();
        if (this.дал > 0 && !this.лечит) this.угощатьС = мир.getGameTime() + УГОЩАТЬ_ПАУЗА;
        if (this.кого != null) McFriend.LOGGER.info("Боря: питомцы — закончил ({}), дал {}, у питомца {}/{}", почему, this.дал,
            String.format("%.1f", this.кого.getHealth()), String.format("%.1f", this.кого.getMaxHealth()));
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) закончить(who, мир, "прервали");
        this.кого = null;
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
