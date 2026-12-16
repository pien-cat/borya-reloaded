package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerLevel;

/**
 * Животноводство: у дома кормит пару взрослых животных одного вида их кормом из мешка — они разводятся.
 * Узлы (09.12): «Куры» (herd.куры) — куры семенами; «Коровы и овцы» (herd.коровы) — пшеницей;
 * «Свиньи и кролики» (herd.свиньи) — морковью/картошкой/свёклой и одуванчиками.
 * Не больше 12 животных вида у дома (лишних не плодит). Опыт ветке: +3 за пару.
 * Берётся только в простое, днём, если в мешке есть хотя бы 2 штуки корма.
 * 12.12 (игрок: «он не разводит»; дикие остаются дикими): разводит только зверей в наших загонах — свой загон Бори,
 * ферма игрока из настроек, огороженный двор до 64 бл от дома ({@link ЗапасСтаду#вЗагонах}); днём и в сумерки;
 * в своём загоне — не больше 12 голов; кормит через забор (до 3.5 бл), корм добывает «Запас стаду».
 */
public final class Куры implements Task, Привычки.Торопится {
    static final int РАДИУС = 16;
    static final int НЕ_БОЛЬШЕ = 12;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 200;
    final String узел;
    final List<Class<? extends Animal>> виды;
    private final List<Animal> пара = new ArrayList<>();
    private final Посылка посылка = new Посылка();
    private long смотрелВ = Long.MIN_VALUE / 2;

    /** привычки: ты занят тем же рядом — посмотреть сейчас, не дожидаясь интервала */
    @Override public void поторопить() { this.смотрелВ = Long.MIN_VALUE / 2; }
    private boolean кончил;
    private int начал;
    private int накормил;
    private int далеко;

    @SafeVarargs
    public Куры(String узел, Class<? extends Animal>... виды) {
        this.узел = узел;
        this.виды = List.of(виды);
    }

    public Куры() {
        this("куры", Chicken.class);
    }


    @Override
    public String name() {
        return switch (this.узел) {
            case "коровы" -> "кормит коров и овец";
            case "свиньи" -> "кормит свиней и кроликов";
            default -> "кормит кур";
        };
    }

    @Override
    public int rank() {
        return 1;
    }

    static int семян(Container мешок, Animal кура) {
        int n = 0;
        for (int i = 0; i < мешок.getContainerSize(); i++) if (кура.isFood(мешок.getItem(i))) n += мешок.getItem(i).getCount();
        return n;
    }

    static boolean дать(Container мешок, Animal кура) {
        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (!s.isEmpty() && кура.isFood(s)) { s.shrink(1); мешок.setChanged(); return true; }
        }
        return false;
    }

    static boolean готова(Animal к) {
        return к.isAlive() && !к.isBaby() && к.getAge() == 0 && к.canFallInLove() && !к.isInLove();
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || !Роща.свободен(who) || !OpenSkills.открыт("herd", this.узел)) return false;
        long сейчас = мир.getGameTime();
        if (сейчас - this.смотрелВ < Привычки.реже(who, Привычки.Дело.ФЕРМА, СМОТРЕТЬ_КАЖДЫЕ)) return this.пара.size() == 2;
        this.смотрелВ = сейчас;
        this.пара.clear();
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !ЗапасСтаду.светло(мир) || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > ЧьиЖивотные.ФЕРМА_ДАЛЬ + 16) return false;
        List<Animal> вЗагонах = ЗапасСтаду.вЗагонах(who, мир);
        Загон.Пен пен = Загон.свой(who);
        long вСвоём = пен == null ? 0 : вЗагонах.stream().filter(пен::внутри).count();
        for (Class<? extends Animal> вид : this.виды) {
            // точный вид: грибная корова — тоже корова, но пары по классу; только в наших загонах (дикие — дикие)
            List<Animal> все = new ArrayList<>(вЗагонах.stream().filter(вид::isInstance).filter(к -> к.getClass() == вид || this.виды.size() == 1).toList());
            if (все.size() < 2 || все.size() >= НЕ_БОЛЬШЕ || семян(who.bag(), все.get(0)) < 2) continue;
            if (пен != null && вСвоём >= НЕ_БОЛЬШЕ && пен.внутри(все.get(0))) continue; // свой загон полон
            List<Animal> готовы = new ArrayList<>(все.stream().filter(Куры::готова).toList());
            if (готовы.size() < 2) continue;
            готовы.sort(Comparator.comparingDouble(к -> к.distanceToSqr(who)));
            this.пара.add(готовы.get(0));
            this.пара.add(готовы.get(1));
            return true;
        }
        return false;
    }


    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.пара.size() < 2;
        this.начал = who.tickCount;
        this.накормил = 0;
        this.далеко = 0;
        this.посылка.сброс();
        this.калитки.clear();
        if (!this.кончил && who.level() instanceof ServerLevel мир) this.калитки.addAll(закрытыеКалитки(мир, this.пара.get(0).blockPosition(), 8));
        if (!this.кончил) McFriend.LOGGER.info("Боря: {} — у дома есть пара, иду кормить", this.узел);
    }

    /**
     * Ходок открывает калитку на пути и закрывает, только когда прошёл; кормит Боря через забор — останавливается
     * на полпути, калитка остаётся открытой (тест farm H6, 12.12). Закрытые в начале калитки — закрыть в конце.
     */
    private final List<BlockPos> калитки = new ArrayList<>();

    static List<BlockPos> закрытыеКалитки(ServerLevel мир, BlockPos у, int r) {
        List<BlockPos> r0 = new ArrayList<>();
        for (BlockPos x : BlockPos.betweenClosed(у.getX() - r, у.getY() - 2, у.getZ() - r, у.getX() + r, у.getY() + 2, у.getZ() + r)) {
            BlockState st = мир.getBlockState(x);
            if (st.getBlock() instanceof FenceGateBlock && !st.getValue(FenceGateBlock.OPEN)) r0.add(x.immutable());
        }
        return r0;
    }

    static void закрыть(ServerLevel мир, List<BlockPos> калитки, String кто) {
        for (BlockPos x : калитки) {
            BlockState st = мир.getBlockState(x);
            if (!(st.getBlock() instanceof FenceGateBlock) || !st.getValue(FenceGateBlock.OPEN)) continue;
            мир.setBlock(x, st.setValue(FenceGateBlock.OPEN, false), 10);
            мир.playSound(null, x, net.minecraft.sounds.SoundEvents.FENCE_GATE_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
            McFriend.LOGGER.info("Боря: {} — закрыл за собой калитку {}", кто, x.toShortString());
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        if (who.tickCount - this.начал > 1200 || this.пара.isEmpty()) {
            this.кончил = true;
            return;
        }
        Animal к = this.пара.get(0);
        if (!готова(к)) {
            this.пара.remove(0);
            return;
        }
        who.getLookControl().setLookAt(к.getX(), к.getEyeY(), к.getZ());
        // через забор: до 3.5 бл; не подойти ближе 6 бл за 10 с — кормит и так (зверь за забором)
        double d = who.distanceTo(к);
        if (d > 3.5 && !(d <= 6.0 && ++this.далеко > 200)) {
            this.посылка.к(who, к.blockPosition(), к.position(), 1.0);
            return;
        }
        this.далеко = 0;
        who.stop();
        if (!дать(who.bag(), к)) {
            this.кончил = true;
            return;
        }
        к.setInLove(null);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        мир.sendParticles(ParticleTypes.HEART, к.getX(), к.getY() + 0.7, к.getZ(), 3, 0.3, 0.3, 0.3, 0.05);
        this.пара.remove(0);
        if (++this.накормил == 2) {
            UUID чей = Хозяева.хозяин(who);
            Runnable опыт = () -> НовыеВетки.опыт("herd", 3, this.узел);
            if (чей != null) Хозяева.дляНавыков(чей, опыт);
            else опыт.run();
            McFriend.LOGGER.info("Боря: {} — накормил пару", this.узел);
            this.кончил = true;
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        if (who.level() instanceof ServerLevel мир) закрыть(мир, this.калитки, this.узел);
        this.калитки.clear();
        this.пара.clear();
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
