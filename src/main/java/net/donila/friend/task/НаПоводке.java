package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Животноводство, узел «На поводке» (herd.поводок): если в мешке есть поводок, Боря днём замечает домашнее
 * животное (курица, корова, овца, свинья, кролик) на воле в 20–40 бл от дома, надевает поводок и ведёт к дому.
 * Есть загон с калиткой у дома ({@link Загон#свой}) — открывает калитку, заводит внутрь, снимает поводок,
 * выходит и закрывает калитку. Загона нет — отпускает у дома (в 4 бл от стены). Поводок возвращается в мешок.
 * Животное отстало больше 6 бл — ждёт. Не водит чужих ({@link ЧьиЖивотные}), не ведёт вид, которого у дома уже 12.
 * Ещё: если загон есть, заводит в него и тех, кто бродит по двору снаружи загона.
 * Опыт ветке: +2 за приведённое животное.
 * 12.12 (игрок: «сам их искал»): ищет до 64 бл от дома; поводка нет — манит кормом (зверь идёт за Борей),
 * но только в загон; в загон ведёт виды, которых там меньше пары, не больше 4 видов и 10 голов; днём и в сумерки.
 * Загон — свой или ферма игрока из настроек.
 */
public final class НаПоводке implements Task {
    static final int ДАЛЬ = 64;
    static final int ВОЛЯ = 20;
    static final long СМОТРЕТЬ_КАЖДЫЕ = 300L;
    static final int ДОЛЬШЕ_НЕЛЬЗЯ = 3600;
    /** для теста: смотреть без паузы */
    public static volatile boolean СРАЗУ;

    enum Шаг { К_НЕМУ, ВЕДЁТ, В_ЗАГОН, ВЫХОДИТ }

    private Шаг шаг = Шаг.К_НЕМУ;
    private Animal кто;
    private Загон.Пен пен;
    private BlockPos куда;
    private final Посылка посылка = new Посылка();
    private long смотрелВ = Long.MIN_VALUE / 2;
    private boolean кончил, открыл, привёл, манит;
    private Map<Class<?>, Integer> вЗагоне = Map.of();
    private int начал, ждал, вЗагонС;

    @Override
    public String name() {
        return switch (this.шаг) {
            case К_НЕМУ -> this.манит ? "идёт за животным с кормом" : "идёт за животным с поводком";
            case ВЕДЁТ -> this.манит ? "ведёт животное кормом" : "ведёт животное на поводке";
            case В_ЗАГОН -> "заводит животное в загон";
            case ВЫХОДИТ -> "закрывает загон";
        };
    }

    @Override
    public int rank() {
        return 1;
    }

    static boolean поводок(ItemStack s) {
        return !s.isEmpty() && Загон.id(s).equals("lead");
    }

    static long уДома(ServerLevel мир, HomeMemory.Дом дом, Class<?> вид) {
        AABB рамка = new AABB(дом.x() - ЧьиЖивотные.ДВОР, дом.низ() - 6, дом.z() - ЧьиЖивотные.ДВОР, дом.x() + ЧьиЖивотные.ДВОР, дом.верх() + 6, дом.z() + ЧьиЖивотные.ДВОР);
        return мир.getEntitiesOfClass(Animal.class, рамка, ж -> ж.getClass() == вид && ж.isAlive() && ЧьиЖивотные.наДворе(дом, ж.getX(), ж.getZ())).size();
    }

    boolean годен(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом, Загон.Пен пен, Animal ж) {
        if (!ж.isAlive() || ж.isBaby() || !ЧьиЖивотные.стадное(ж) || ж.isLeashed() || !ж.canBeLeashed()) return false;
        double отДома = Math.hypot(ж.getX() - дом.x(), ж.getZ() - дом.z());
        boolean наВоле = отДома >= ВОЛЯ && отДома <= ДАЛЬ;
        boolean мимоЗагона = пен != null && отДома < ВОЛЯ && !пен.внутри(ж) && !Грядка.вДоме(дом, ж.getBlockX(), ж.getBlockZ(), 1);
        if (!наВоле && !мимоЗагона) return false;
        if (ЧьиЖивотные.чужое(who, ж)) return false;
        if (наВоле && ЧьиЖивотные.вЗагоне(мир, ж)) return false; // в чужом загоне — не уводим
        if (наВоле && пен != null) {
            // в загон — пару каждого вида, не больше 4 видов и 10 голов
            int всего = 0;
            for (int n : this.вЗагоне.values()) всего += n;
            int этих = this.вЗагоне.getOrDefault(ж.getClass(), 0);
            if (этих >= 2 || всего >= 10 || этих == 0 && this.вЗагоне.size() >= 4) return false;
        }
        if (Загон.сколько(who.bag(), НаПоводке::поводок) == 0 && (пен == null || Загон.сколько(who.bag(), ж::isFood) == 0)) return false; // нечем вести
        return уДома(мир, дом, ж.getClass()) < Куры.НЕ_БОЛЬШЕ || мимоЗагона;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт("herd", "поводок")) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < (СРАЗУ ? 40L : Привычки.реже(who, Привычки.Дело.ФЕРМА, СМОТРЕТЬ_КАЖДЫЕ))) return false;
        this.смотрелВ = сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !ЗапасСтаду.светло(мир) || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > ДАЛЬ) return false;
        Загон.Пен пен = Загон.свой(who);
        if (Загон.сколько(who.bag(), НаПоводке::поводок) == 0 && пен == null) return false;
        this.счесть(who, мир, пен);
        AABB рамка = new AABB(дом.x() - ДАЛЬ, дом.низ() - 8, дом.z() - ДАЛЬ, дом.x() + ДАЛЬ, дом.верх() + 8, дом.z() + ДАЛЬ);
        List<Animal> все = мир.getEntitiesOfClass(Animal.class, рамка, ж -> годен(who, мир, дом, пен, ж));
        this.кто = все.stream().min(Comparator.comparingDouble(ж -> ж.distanceToSqr(who))).orElse(null);
        this.пен = пен;
        return this.кто != null;
    }

    private void счесть(BoryaEntity who, ServerLevel мир, Загон.Пен пен) {
        Map<Class<?>, Integer> n = new HashMap<>();
        if (пен != null) for (Animal ж : ЗапасСтаду.вЗагонах(who, мир)) if (!ж.isBaby() && пен.внутри(ж)) n.merge(ж.getClass(), 1, Integer::sum);
        this.вЗагоне = n;
    }

    /** Дикие, которых Боря поведёт в загон (для запаса корма). */
    static List<Animal> дикие(BoryaEntity who, ServerLevel мир) {
        HomeMemory.Дом дом = who.дом().дом();
        Загон.Пен пен = Загон.свой(who);
        if (дом == null || пен == null) return List.of();
        НаПоводке н = new НаПоводке();
        н.счесть(who, мир, пен);
        AABB рамка = new AABB(дом.x() - ДАЛЬ, дом.низ() - 8, дом.z() - ДАЛЬ, дом.x() + ДАЛЬ, дом.верх() + 8, дом.z() + ДАЛЬ);
        return мир.getEntitiesOfClass(Animal.class, рамка, ж -> {
            if (!ж.isAlive() || ж.isBaby() || !ЧьиЖивотные.стадное(ж) || ж.isLeashed()) return false;
            double отДома = Math.hypot(ж.getX() - дом.x(), ж.getZ() - дом.z());
            if (отДома < ВОЛЯ || пен.внутри(ж) || ЧьиЖивотные.чужое(who, ж) || ЧьиЖивотные.вЗагоне(мир, ж)) return false;
            int всего = 0;
            for (int x : н.вЗагоне.values()) всего += x;
            int этих = н.вЗагоне.getOrDefault(ж.getClass(), 0);
            return этих < 2 && всего < 10 && (этих > 0 || н.вЗагоне.size() < 4);
        });
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.кто == null;
        this.шаг = Шаг.К_НЕМУ;
        this.начал = who.tickCount;
        this.открыл = false;
        this.привёл = false;
        this.манит = false;
        this.ждал = 0;
        this.посылка.сброс();
        if (!this.кончил) McFriend.LOGGER.info("Боря: поводок — иду за {} в {}{}", this.кто.getType().getDescription().getString(), this.кто.blockPosition().toShortString(), this.пен != null ? ", загон у дома есть" : "");
    }

    BlockPos точкаУДома(ServerLevel мир, HomeMemory.Дом дом, Vec3 откуда) {
        float минX = Float.MAX_VALUE, максX = -Float.MAX_VALUE, минZ = Float.MAX_VALUE, максZ = -Float.MAX_VALUE;
        for (float v : дом.углыX()) { минX = Math.min(минX, v); максX = Math.max(максX, v); }
        for (float v : дом.углыZ()) { минZ = Math.min(минZ, v); максZ = Math.max(максZ, v); }
        double r = Math.max(максX - минX, максZ - минZ) / 2.0 + 5.0;
        double dx = откуда.x - дом.x(), dz = откуда.z - дом.z(), d = Math.max(0.1, Math.hypot(dx, dz));
        int x = (int) Math.floor(дом.x() + dx / d * r), z = (int) Math.floor(дом.z() + dz / d * r);
        return new BlockPos(x, Грядка.верх(мир, x, z) + 1, z);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        HomeMemory.Дом дом = who.дом().дом();
        Animal ж = this.кто;
        if (дом == null || ж == null || !ж.isAlive() || who.tickCount - this.начал > ДОЛЬШЕ_НЕЛЬЗЯ) { закончить(who, мир, "время вышло или животного нет"); return; }
        if (this.шаг != Шаг.К_НЕМУ && this.шаг != Шаг.ВЫХОДИТ && !this.манит && ж.getLeashHolder() != who) { закончить(who, мир, "поводок порвался"); return; }
        if (this.манит && this.шаг != Шаг.ВЫХОДИТ) {
            if (who.distanceTo(ж) > 16.0) { закончить(who, мир, "отстало от корма"); return; }
            // зверь идёт за кормом в руке у Бори
            if (who.tickCount % 5 == 0 && who.distanceTo(ж) > 2.0) ж.getNavigation().moveTo(who, 1.2);
            ж.getLookControl().setLookAt(who, 30f, 30f);
        }
        switch (this.шаг) {
            case К_НЕМУ -> {
                who.getLookControl().setLookAt(ж.getX(), ж.getEyeY(), ж.getZ());
                if (who.distanceTo(ж) > 2.5) {
                    this.посылка.к(who, ж.blockPosition(), ж.position(), 1.5);
                    return;
                }
                who.stop();
                if (ж.isLeashed() || ЧьиЖивотные.чужое(who, ж)) { закончить(who, мир, "уже на чужом поводке"); return; }
                if (Загон.взять(who.bag(), НаПоводке::поводок, 1) == 0) {
                    if (this.пен == null || Загон.сколько(who.bag(), ж::isFood) == 0) { закончить(who, мир, "поводка нет"); return; }
                    this.манит = true; // поводка нет — манит кормом
                    ж.getNavigation().moveTo(who, 1.2);
                } else {
                    ж.setLeashedTo(who, true);
                    ж.getNavigation().stop();
                }
                Порт26.swing(who, InteractionHand.MAIN_HAND);
                this.куда = this.пен != null ? this.пен.снаружи() : точкаУДома(мир, дом, ж.position());
                this.шаг = Шаг.ВЕДЁТ;
                this.посылка.сброс();
                McFriend.LOGGER.info("Боря: поводок — {}, веду к {}", this.манит ? "поводка нет, маню кормом" : "надел поводок", this.пен != null ? "загону " + this.куда.toShortString() : "дому " + this.куда.toShortString());
            }
            case ВЕДЁТ -> {
                if (ждать(who, ж)) return;
                Vec3 ц = Vec3.atCenterOf(this.куда);
                if (Math.hypot(who.getX() - ц.x, who.getZ() - ц.z) > 1.8 || Math.abs(who.getY() - this.куда.getY()) > 2.5) {
                    this.посылка.к(who, this.куда, ц, 1.5);
                    return;
                }
                who.stop();
                if (this.пен == null) {
                    if (who.distanceTo(ж) > 3.5) return; // пусть подойдёт
                    снять(who, мир, ж);
                    this.привёл = true;
                    закончить(who, мир, "отпустил у дома");
                    return;
                }
                // открыть калитку и войти
                BlockState к = мир.getBlockState(this.пен.калитка());
                if (!(к.getBlock() instanceof FenceGateBlock)) { this.пен = null; this.куда = точкаУДома(мир, дом, who.position()); return; }
                if (!к.getValue(FenceGateBlock.OPEN)) {
                    мир.setBlock(this.пен.калитка(), к.setValue(FenceGateBlock.OPEN, true), 10);
                    мир.playSound(null, this.пен.калитка(), SoundEvents.FENCE_GATE_OPEN, SoundSource.BLOCKS, 1.0f, 1.0f);
                    Порт26.swing(who, InteractionHand.MAIN_HAND);
                    this.открыл = true;
                }
                this.куда = this.пен.середина();
                this.шаг = Шаг.В_ЗАГОН;
                this.вЗагонС = who.tickCount;
                this.посылка.сброс();
            }
            case В_ЗАГОН -> {
                // корова на поводке сама в калитку не протискивается (стоит у столба наискосок) —
                // Боря уже внутри, животное у калитки: проводит его в калитку за поводок
                // 10.12 (оркестратор): Боря может застрять снаружи у калитки (корова в проёме) — через 10 с проводим и так
                int прошло = who.tickCount - this.вЗагонС;
                boolean уКалитки = who.position().distanceTo(Vec3.atCenterOf(this.пен.калитка())) <= 3.5;
                if (!this.пен.внутри(ж) && прошло > 60 && (this.пен.внутри(who) || прошло > 200 && уКалитки)
                        && ж.position().distanceTo(Vec3.atCenterOf(this.пен.калитка())) <= 3.0) {
                    // в середину, а не в клетку у калитки: выходя, Боря выталкивал зверя обратно (тест farm H6, 13.12 — по кругу)
                    BlockPos в = this.пен.середина();
                    // загон на склоне: земля внутри бывает на блок выше/ниже калитки
                    for (int dy = -1; dy <= 2; dy++) {
                        BlockPos п = в.offset(0, dy, 0);
                        if (мир.getBlockState(п).isAir() && мир.getBlockState(п.above()).isAir() && !мир.getBlockState(п.below()).isAir()) { в = п; break; }
                    }
                    ж.snapTo(в.getX() + 0.5, в.getY(), в.getZ() + 0.5, ж.getYRot(), ж.getXRot());
                    McFriend.LOGGER.info("Боря: поводок — провёл через калитку за поводок");
                }
                if (ждать(who, ж)) return;
                Vec3 ц = Vec3.atCenterOf(this.куда);
                boolean дошёл = Math.hypot(who.getX() - ц.x, who.getZ() - ц.z) <= 1.5;
                if (!дошёл) this.посылка.к(who, this.куда, ц, 1.0);
                else who.stop();
                if (this.пен.внутри(ж) && (дошёл || this.пен.внутри(who) || уКалитки && прошло > 100)) {
                    who.stop();
                    снять(who, мир, ж);
                    this.привёл = true;
                    this.куда = this.пен.снаружи();
                    this.шаг = Шаг.ВЫХОДИТ;
                    this.посылка.сброс();
                    McFriend.LOGGER.info("Боря: поводок — завёл в загон, выхожу");
                }
            }
            case ВЫХОДИТ -> {
                Vec3 ц = Vec3.atCenterOf(this.куда);
                if (this.пен.внутри(who) || Math.hypot(who.getX() - ц.x, who.getZ() - ц.z) > 1.5) {
                    this.посылка.к(who, this.куда, ц, 1.0);
                    return;
                }
                who.stop();
                закончить(who, мир, "загон закрыт");
            }
        }
    }

    /** Животное отстало: стоим и ждём (поводок рвётся на 10 бл). */
    private boolean ждать(BoryaEntity who, Animal ж) {
        double d = who.distanceTo(ж);
        if (d > 6.0 || this.ждал > 0 && d > 3.5) {
            if (this.ждал++ == 0) who.stop();
            who.getLookControl().setLookAt(ж.getX(), ж.getEyeY(), ж.getZ());
            if (this.ждал > 200) this.ждал = 0; // не дождался — пойдём дальше, пусть тянется
            return this.ждал > 0;
        }
        this.ждал = 0;
        return false;
    }

    private void снять(BoryaEntity who, ServerLevel мир, Animal ж) {
        if (this.манит) { ж.getNavigation().stop(); return; }
        if (ж.getLeashHolder() != who) return;
        ж.removeLeash();
        Загон.отдать(who, new ItemStack(Находки.вещь("lead")));
        Порт26.swing(who, InteractionHand.MAIN_HAND);
    }

    /** калитку своего загона — закрыть, кто бы её ни открыл (ходок открывает по пути и не закрывает, если дело перебили) */
    private void закрыть(ServerLevel мир) {
        if (this.пен == null) return;
        this.открыл = false;
        BlockState к = мир.getBlockState(this.пен.калитка());
        if (к.getBlock() instanceof FenceGateBlock && к.getValue(FenceGateBlock.OPEN)) {
            мир.setBlock(this.пен.калитка(), к.setValue(FenceGateBlock.OPEN, false), 10);
            мир.playSound(null, this.пен.калитка(), SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 1.0f, 1.0f);
        }
    }

    private void закончить(BoryaEntity who, ServerLevel мир, String почему) {
        if (this.кончил) return;
        this.кончил = true;
        if (this.кто != null) снять(who, мир, this.кто);
        закрыть(мир);
        McFriend.LOGGER.info("Боря: поводок — конец: {}{}", почему, this.привёл ? " (привёл)" : "");
        if (this.привёл) {
            UUID чей = Хозяева.хозяин(who);
            Runnable опыт = () -> НовыеВетки.опыт("herd", 2, "на поводке");
            if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        if (who.level() instanceof ServerLevel мир) {
            закончить(who, мир, "прервали");
            this.смотрелВ = мир.getGameTime();
        }
        this.кто = null;
        this.шаг = Шаг.К_НЕМУ;
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
