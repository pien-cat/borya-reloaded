package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Животноводство, уход за животными у дома (16 бл), узлы 09.12:
 *  - «Стрижка» (herd.стрижка): стрижёт овец ножницами из мешка (ножницы тратятся); шерсть подбирает отдельное дело;
 *  - «Дойка» (herd.дойка): доит корову, если в мешке пустое ведро (ведро → ведро молока); одну корову — не чаще раза в 5 мин;
 *  - «Лошади» (herd.лошади): раненую лошадь (и осла, мула) кормит яблоком, пшеницей, золотой морковью или сеном — лечит.
 * Опыт: +1 за каждое дело.
 */
public final class ЗаЖивотными implements Task, Привычки.Торопится {
    static final int РАДИУС = 16;
    static final long СМОТРЕТЬ_КАЖДЫЕ = 300L;
    static final Map<Animal, Long> ДОИЛ = new WeakHashMap<>();
    static final Map<String, Float> ЛЕЧИТ = Map.of("apple", 3f, "wheat", 2f, "sugar", 1f, "carrot", 2f, "golden_carrot", 4f, "golden_apple", 10f, "hay_block", 20f);
    final String узел;
    private Animal кто;
    private final Посылка посылка = new Посылка();
    private long смотрелВ = Long.MIN_VALUE / 2;

    /** привычки: ты занят тем же рядом — посмотреть сейчас, не дожидаясь интервала */
    @Override public void поторопить() { this.смотрелВ = Long.MIN_VALUE / 2; }
    private boolean кончил;
    private int начал, сделал;

    public ЗаЖивотными(String узел) {
        this.узел = узел;
    }

    @Override
    public String name() {
        return switch (this.узел) {
            case "стрижка" -> "стрижёт овец";
            case "дойка" -> "доит корову";
            default -> "лечит лошадь";
        };
    }

    @Override
    public int rank() {
        return 1;
    }

    static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
    }

    static int ячейка(Container мешок, java.util.function.Predicate<String> что) {
        for (int i = 0; i < мешок.getContainerSize(); i++) if (!мешок.getItem(i).isEmpty() && что.test(id(мешок.getItem(i)))) return i;
        return -1;
    }

    int чем(BoryaEntity who) {
        return switch (this.узел) {
            case "стрижка" -> ячейка(who.bag(), "shears"::equals);
            case "дойка" -> ячейка(who.bag(), "bucket"::equals);
            default -> ячейка(who.bag(), ЛЕЧИТ::containsKey);
        };
    }

    boolean нужен(Animal ж, long сейчас) {
        if (!ж.isAlive() || ж.isBaby()) return false;
        return switch (this.узел) {
            case "стрижка" -> ж instanceof Sheep овца && овца.readyForShearing();
            case "дойка" -> ж.getClass() == Cow.class && сейчас - ДОИЛ.getOrDefault(ж, Long.MIN_VALUE / 2) > 6000L;
            default -> ж instanceof AbstractHorse && ж.getHealth() < ж.getMaxHealth() - 0.5f;
        };
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт("herd", this.узел)) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < Привычки.реже(who, Привычки.Дело.ФЕРМА, СМОТРЕТЬ_КАЖДЫЕ)) return false;
        this.смотрелВ = сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > РАДИУС + 16 || чем(who) < 0) return false;
        if (this.узел.equals("дойка") && !(who.bag() instanceof МешокБори м && м.canAddItem(new ItemStack(Находки.вещь("milk_bucket"))))) return false;
        AABB рамка = new AABB(дом.x() - РАДИУС, дом.низ() - 4, дом.z() - РАДИУС, дом.x() + РАДИУС, дом.верх() + 4, дом.z() + РАДИУС);
        List<Animal> все = мир.getEntitiesOfClass(Animal.class, рамка).stream().filter(ж -> нужен(ж, сейчас) && !ЧьиЖивотные.чужое(who, ж)).toList(); // чужих не трогаем — агент herdgarden
        this.кто = все.stream().min(Comparator.comparingDouble(ж -> ж.distanceToSqr(who))).orElse(null);
        return this.кто != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.кто == null;
        this.начал = who.tickCount;
        this.сделал = 0;
        this.посылка.сброс();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        if (this.кто == null || who.tickCount - this.начал > 1200 || !нужен(this.кто, мир.getGameTime())) { закончить(who); return; }
        who.getLookControl().setLookAt(this.кто.getX(), this.кто.getEyeY(), this.кто.getZ());
        if (who.distanceTo(this.кто) > 2.2) {
            this.посылка.к(who, this.кто.blockPosition(), this.кто.position(), 1.0);
            return;
        }
        who.stop();
        Container мешок = who.bag();
        int i = чем(who);
        if (i < 0) { закончить(who); return; }
        ItemStack s = мешок.getItem(i);
        switch (this.узел) {
            case "стрижка" -> {
                ((Sheep) this.кто).shear((ServerLevel) who.level(), SoundSource.PLAYERS, s);
                s.hurtAndBreak(1, (LivingEntity) who, EquipmentSlot.MAINHAND);
            }
            case "дойка" -> {
                s.shrink(1);
                ItemStack молоко = new ItemStack(Находки.вещь("milk_bucket"));
                ItemStack ост = мешок instanceof МешокБори м ? м.addItem(молоко) : молоко;
                if (!ост.isEmpty()) Порт26.spawnAtLocation(who, ост, 0.5f);
                мир.playSound(null, this.кто.blockPosition(), SoundEvents.COW_MILK, SoundSource.PLAYERS, 1.0f, 1.0f);
                ДОИЛ.put(this.кто, мир.getGameTime());
            }
            default -> {
                float сколько = ЛЕЧИТ.getOrDefault(id(s), 2f);
                s.shrink(1);
                this.кто.heal(сколько);
                мир.sendParticles(ParticleTypes.HEART, this.кто.getX(), this.кто.getY() + 1.2, this.кто.getZ(), 3, 0.3, 0.3, 0.3, 0.0);
            }
        }
        мешок.setChanged();
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        this.сделал++;
        McFriend.LOGGER.info("Боря: {} — готово ({})", this.name(), this.кто.getType().getDescription().getString());
        this.кто = null;
        закончить(who);
    }

    private void закончить(BoryaEntity who) {
        if (this.кончил) return;
        this.кончил = true;
        if (this.сделал == 0) return;
        int n = this.сделал;
        UUID чей = Хозяева.хозяин(who);
        Runnable опыт = () -> НовыеВетки.опыт("herd", n, this.узел);
        if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        закончить(who);
        this.кто = null;
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
