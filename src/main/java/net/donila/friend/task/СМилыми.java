package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Meter;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.port.Порт26;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.wheel.Wheel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.Vec3;

/**
 * «Звери-друзья» — общение Бори с милыми зверями (список — {@link МилыеЗвери}, память и всё вне занятия —
 * {@link ЗвериДрузья}). Одно занятие на всё, чтобы не спорить само с собой.
 *
 * <p>Когда: Боря свободен (без дела, дома без дела или стоит рядом «за тобой»), ты не дальше 16 бл и не спишь,
 * злых нет в 16 бл, не ранен, не в воде, не злится, не ждёт ответа в колесе, не по приказу. Зверь — в 12 бл и виден.
 * Проверка раз в 2 с; после любого действия общая пауза (90 с, у друзей короче), у каждого действия и у каждого зверя
 * свои откаты. Чем выше дружба со зверем, тем чаще (×1 знакомый … ×2,2 лучший друг).
 *
 * <p>Что делает (по важности):
 * <ol>
 *   <li>лечит — друга с «приятеля» при здоровье ниже 60%: зелье лечения/регенерации из мешка (бутылку оставляет себе),
 *       иначе «травы» из лишнего — сладкие или светящиеся ягоды, золотая морковь → Регенерация I на 6 с; нечем — жалеет.
 *       Зелёные искры, реплика с именем; откат на зверя 3 мин;</li>
 *   <li>знакомится — новый зверь: подходит, даёт имя (или берёт бирку), объявляет. Первый зверь этого вида у Бори
 *       или редкий, а ты дальше 6 бл, — зовёт посмотреть;</li>
 *   <li>умиляется — короткая реплика, смотрит (сам делом не становится);</li>
 *   <li>гладит — подходит, взмах лапой, сердечки, тихое мурлыканье; зверь удрал — реплика;</li>
 *   <li>играет 5–15 с — догонялки и прыжки рядом; есть палка или перо — роняет и сам подбирает
 *       (на земле её никто не поднимет: «не подбирать»);</li>
 *   <li>угощает — то, что зверь ест по своему моду ({@link Animal#isFood}), только из лишнего (ЗапасБори и твои
 *       сундуки не трогает): кладёт рядом, зверь «съедает» (предмет пропадает, сердечки). Брошенное никто, кроме этого
 *       угощения, поднять не может — значит, ни лиса, ни енот не утащат его и «любви» от еды не будет; на всякий случай
 *       30 с после угощения «любовь» не от игрока сбрасывается. Не съел (ушёл) — Боря забирает своё;</li>
 *   <li>зовёт посмотреть на редкого — изредка, как при первой встрече;</li>
 *   <li>дремлет днём — ложится в 1–2 бл от зверя (в загоне — у забора снаружи), 30–60 с;</li>
 *   <li>ночью — с «приятеля», если друг в 8 бл от места сна, с жребием на ночь (30/50/70%) ложится рядом с ним
 *       вместо кровати; силы восстанавливаются как во сне. «Сторож» (ты дома и не спишь) важнее.</li>
 * </ol>
 * Этап 2:
 * <ul>
 *   <li>купает — грязного ручного ({@link Ручные#грязь}: болото, грязь, долгий дождь), не под дождём: находит воду
 *       глубиной в блок в 12 бл, сам встаёт на берег (Боря в воде — «опасно», ручные бы ждали), заводит зверя, моет —
 *       брызги, пена; зверь выходит и отряхивается. Водных и «не плавает» не купает. Выключатель «Купать»;</li>
 *   <li>расчёсывает — только пушистых (ручных или с «приятеля»): щёткой из мешка (истирается) или руками, клочки шерсти,
 *       реплика. Выключатель «Расчёсывать».</li>
 * </ul>
 * С ручными: на время глажки, лечения, расчёсывания ручной стоит (иначе цель «за Борей» уводит его из-под руки);
 * к угощению подходит сам; лечение и сон рядом — с любого уровня дружбы; Боре опасно — с ручными не занимается
 * (они ждут в стороне), начатое бросает. Проводы ({@link ПровожаетЗверей}, ранг 12) перебивают всё это.
 * Мобам ни урона, ни агро; далеко не уводит. Очки дружбы — за глажку, игру, сон рядом, еду, лечение, купание, расчёсывание.
 * На навыки игрока не влияет.
 */
public final class СМилыми implements Task {
    public enum Что { ЗНАКОМСТВО, УМИЛЕНИЕ, ГЛАДИТ, ИГРАЕТ, ЕДА, ЗОВЁТ, ЛЕЧИТ, ДРЕМЛЕТ, СПИТ, КУПАЕТ, ЧЕШЕТ }

    static final double ВИДИТ = 12.0, ТЫ_РЯДОМ = 16.0;
    static final long ОБЩИЙ = 1800L;
    /** тест: без откатов и жребия; только это действие */
    public static volatile boolean СРАЗУ;
    public static volatile Что ТОЛЬКО;
    public static volatile String ПОСЛЕДНЕЕ = "";
    /** чем кончилось последнее дело (для стенда) */
    public static volatile String КОНЕЦ = "";
    public static final int[] СЧЁТ = new int[Что.values().length];
    public static volatile String почемуНет = "";

    private final Посылка посылка = new Посылка();
    private Что что;
    private Mob кто;
    private Player ты;
    private int с, фазаС, фаза, до;
    private boolean кончил, лёг, сказал;
    private ItemEntity палка, еда;
    /** что положил зверю (на случай, если он схватил это в пасть) и подбирал ли он вещи до угощения */
    private ItemStack едаЧто = ItemStack.EMPTY;
    private Mob неПодбирает;
    private BlockPos место;
    /** купание: вода в один блок глубиной и берег рядом, где стоит Боря */
    private BlockPos вода, берег;
    private long общийДо = Long.MIN_VALUE / 2, проверкаПосле;
    private long ночь = Long.MIN_VALUE;
    private Boolean ночьДа;
    private String кличка = "";

    @Override
    public String name() {
        return "с милыми зверями";
    }

    @Override
    public String doing() {
        if (this.что == null) return "";
        String чтоДелает = switch (this.что) {
            case ЗНАКОМСТВО -> "знакомится";
            case УМИЛЕНИЕ -> "умиляется";
            case ГЛАДИТ -> "гладит";
            case ИГРАЕТ -> "играет";
            case ЕДА -> "угощает";
            case ЗОВЁТ -> "зовёт посмотреть";
            case ЛЕЧИТ -> "лечит";
            case ДРЕМЛЕТ -> "дремлет рядом";
            case СПИТ -> "спит рядом";
            case КУПАЕТ -> "купает";
            case ЧЕШЕТ -> "расчёсывает";
        };
        return this.кличка.isEmpty() ? чтоДелает : чтоДелает + " · " + this.кличка;
    }

    @Override
    public int rank() {
        return 11; // как «Замечает» и «Кормит питомцев»: перебивает «за тобой» (10) и сон (3); «Сторож» (11) стоит раньше в списке
    }

    // ---------- выбор ----------

    private static boolean нет(String почему) {
        почемуНет = почему;
        return false;
    }

    /** лежит рядом со зверем (дремлет/спит): для BoryaEntity.безСознания — чтобы ходок не ставил позу «стоя» */
    public static boolean лежит(BoryaEntity who) {
        return who.tasks() != null && who.tasks().current() instanceof СМилыми с && с.лёг && !с.кончил;
    }

    /** с кем сейчас (для стенда) */
    Mob кто() {
        return this.кто;
    }

    static boolean свободенДнём(BoryaEntity who) {
        Task д = who.tasks().current();
        return д == null || д instanceof NothingToDo || д instanceof HomeIdle || д instanceof УВхода || д instanceof Follow && who.tasks().стоитЗаТобой(who);
    }

    static boolean свободенНочью(BoryaEntity who) {
        Task д = who.tasks().current();
        return д == null || д instanceof NothingToDo || д instanceof HomeIdle || д instanceof Sleep && !who.isSleeping();
    }

    static boolean сторожНужен(BoryaEntity who, ServerLevel мир) {
        return OpenSkills.открыт("friend", "сторож") && Сторож.тыДома(who, мир, Встречает.хозяин(who)) && !Tiredness.устал(who);
    }

    static boolean спокойно(BoryaEntity who) {
        return who.isAlive() && !who.погиб() && !who.isSleeping() && !who.вОбмороке() && !who.ordered() && !who.isInWater() && who.hurtTime == 0
            && !who.злится() && !Цветы.беда(who) && !Wheel.ждётОтвета(who) && !who.враги().рядом(who, 16.0) && !who.враги().настороже();
    }

    private static int уровень(ЗвериДрузья д, String ключ, Mob м, long т) {
        ЗвериДрузья.Друг ф = д.друг(ключ, м.getUUID(), т);
        return ф == null ? -1 : ф.уровень();
    }

    /** уровень для лечения, сна рядом, расчёсывания: ручной — не ниже «приятеля», даже если дружба убыла */
    private static int уровеньРучного(BoryaEntity who, ЗвериДрузья д, String ключ, Mob м, long т) {
        int у = уровень(д, ключ, м, т);
        return Ручные.ручной(who, м) ? Math.max(1, у) : у;
    }

    private static double чаще(int уровень) {
        return 1.0 + 0.4 * Math.max(0, уровень);
    }

    private boolean можно(BoryaEntity who, String что, long т) {
        return СРАЗУ || ЗвериДрузья.можно(who, что, т);
    }

    private boolean жребий(BoryaEntity who, double шанс) {
        return СРАЗУ || who.getRandom().nextDouble() < шанс;
    }

    private boolean только(Что ч) {
        return ТОЛЬКО == null || ТОЛЬКО == ч;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир)) return false;
        long т = мир.getGameTime();
        if (т < this.проверкаПосле) return false;
        this.проверкаПосле = т + 40L;
        if (!спокойно(who)) return нет("неспокойно");
        ЗвериДрузья д = ЗвериДрузья.память(мир.getServer());
        String ключ = ЗвериДрузья.ключ(who);

        // ночь: время спать — только сон рядом с другом (или ничего: Sleep сам уложит в кровать)
        boolean пораСпать = Sleep.пораСпать(who) || Sleep.ночь(мир) && Sleep.пораПоВремени(мир, who) && Sleep.кудаЛечь(мир, who) == null;
        if (пораСпать) {
            if (!только(Что.СПИТ) || !свободенНочью(who) || сторожНужен(who, мир)) return нет("ночь: занят или сторож");
            long ночьНомер = мир.getOverworldClockTime() / 24000L;
            if (this.ночь != ночьНомер) { this.ночь = ночьНомер; this.ночьДа = null; }
            BlockPos кровать = who.кровать().где();
            BlockPos место = кровать != null ? кровать : who.blockPosition();
            Mob друг = null;
            int лучший = 0;
            for (Mob м : мир.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(место).inflate(8.0), МилыеЗвери::милый)) {
                int у = уровеньРучного(who, д, ключ, м, т);
                if (у > лучший && Vec3.atCenterOf(место).distanceTo(м.position()) <= 8.0) { лучший = у; друг = м; }
            }
            if (друг == null) return нет("ночь: друга у места сна нет");
            if (this.ночьДа == null) {
                double шанс = new double[]{0, 0.3, 0.5, 0.7}[лучший];
                this.ночьДа = жребий(who, шанс);
                McFriend.LOGGER.info("Боря: звери — ночь, у места сна {} ({}), лягу рядом: {}", д.имя(друг.getUUID()), ЗвериДрузья.УРОВНИ[лучший], this.ночьДа ? "да" : "нет (жребий)");
            }
            if (!this.ночьДа) return нет("ночь: жребий");
            return this.выбрать(Что.СПИТ, друг, д);
        }

        if (!свободенДнём(who)) return нет("занят");
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.level() != мир || ты.distanceTo(who) > ТЫ_РЯДОМ || ты.isSleeping()) return нет("тебя нет рядом");
        boolean ручнымОпасно = Ручные.вОпасности(who);
        List<Mob> рядом = мир.getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(ВИДИТ),
            м -> МилыеЗвери.милый(м) && м.distanceTo(who) <= ВИДИТ && Sights.видно(who, м) && !(ручнымОпасно && Ручные.ручной(who, м)));
        if (рядом.isEmpty()) return нет("милых рядом нет");
        рядом.sort(Comparator.comparingDouble(м -> м.distanceToSqr(who)));

        // 1. лечение — важнее паузы
        if (только(Что.ЛЕЧИТ)) {
            List<Mob> поОчереди = new java.util.ArrayList<>(рядом);
            поОчереди.sort(Comparator.comparingInt(м -> Ручные.ручной(who, м) ? 0 : 1));  // ручные — первыми
            for (Mob м : поОчереди) {
                if (уровеньРучного(who, д, ключ, м, т) >= 1 && м.getHealth() < м.getMaxHealth() * 0.6f && можно(who, "лечит:" + м.getUUID(), т))
                    return this.выбрать(Что.ЛЕЧИТ, м, д);
            }
        }
        if (!СРАЗУ && т < this.общийДо) return нет("пауза");
        if (who.bubble().говорит()) return нет("говорит");

        // 1а. купание грязного ручного — в воде по колено рядом, не под дождём
        if (только(Что.КУПАЕТ) && ЗвериДрузья.вкл(who, ЗвериДрузья.КУПАТЬ) && можно(who, "купает", т)) {
            for (Mob м : рядом) {
                if (!Ручные.грязный(who, м) || !можно(who, "купает:" + м.getUUID(), т) || мир.isRainingAt(м.blockPosition().above())) continue;
                if (!жребий(who, 0.35)) break;
                BlockPos[] где = гдеКупать(мир, who);
                if (где == null) {
                    ЗвериДрузья.откат(who, "купает", т + 1200L);  // воды рядом нет — посмотрю позже, в другом месте
                    return нет("купать негде");
                }
                this.вода = где[0];
                this.берег = где[1];
                return this.выбрать(Что.КУПАЕТ, м, д);
            }
        }

        // 2. знакомство с новым
        if (только(Что.ЗНАКОМСТВО) && можно(who, "знакомство", т)) {
            for (Mob м : рядом) {
                if (уровень(д, ключ, м, т) < 0) return this.выбрать(Что.ЗНАКОМСТВО, м, д);
            }
        }

        // 3. остальное — со знакомыми, чаще с близкими друзьями
        Mob м = null;
        int у = -1;
        for (Mob к : рядом) {
            int ук = уровень(д, ключ, к, т);
            if (ук > у || ук == у && who.getRandom().nextInt(3) == 0) { у = ук; м = к; }
        }
        if (м == null || у < 0) return нет("знакомых рядом нет");
        double k = чаще(у);
        UUID u = м.getUUID();
        int ступень = Вспоминает.ступень();
        String id = МилыеЗвери.id(м);
        Animal зверь = м instanceof Animal а ? а : null;
        boolean день = мир.isBrightOutside();

        if (только(Что.ДРЕМЛЕТ) && день && who.tasks().current() instanceof NothingToDo || только(Что.ДРЕМЛЕТ) && день && who.tasks().current() instanceof HomeIdle) {
            Meter сил = who.meters().get("энергия");
            boolean устал = сил != null && сил.value() < 7.0;
            if (у >= 0 && можно(who, "дремлет", т) && жребий(who, (устал ? 0.08 : 0.015) * k) && ты.distanceTo(who) <= 10.0)
                return this.выбрать(Что.ДРЕМЛЕТ, м, д);
        }
        if (только(Что.ИГРАЕТ) && можно(who, "играет", т) && можно(who, "играет:" + u, т) && жребий(who, 0.03 * k))
            return this.выбрать(Что.ИГРАЕТ, м, д);
        if (только(Что.ЕДА) && зверь != null && можно(who, "еда", т) && можно(who, "еда:" + u, т) && жребий(who, 0.04 * k) && ячейкаЕды(who, зверь) >= 0)
            return this.выбрать(Что.ЕДА, м, д);
        if (только(Что.ЗОВЁТ) && МилыеЗвери.редкий(id) && ты.distanceTo(м) > 6.0 && можно(who, "зовёт", т) && можно(who, "зовёт:" + u, т)
                && жребий(who, 0.04 * new double[]{0.6, 1.0, 1.4}[ступень - 1]))
            return this.выбрать(Что.ЗОВЁТ, м, д);
        boolean ручной = Ручные.ручной(who, м);
        if (только(Что.ЧЕШЕТ) && ЗвериДрузья.вкл(who, ЗвериДрузья.ЧЕСАТЬ) && МилыеЗвери.есть(м, МилыеЗвери.ПУШИСТЫЙ) && (ручной || у >= 1)
                && можно(who, "чешет", т) && можно(who, "чешет:" + u, т) && жребий(who, 0.04 * k * (ручной ? 2.0 : 1.0)))
            return this.выбрать(Что.ЧЕШЕТ, м, д);
        if (только(Что.ГЛАДИТ) && можно(who, "гладит", т) && можно(who, "гладит:" + u, т) && жребий(who, 0.07 * k))
            return this.выбрать(Что.ГЛАДИТ, м, д);
        if (только(Что.УМИЛЕНИЕ) && можно(who, "умиление", т) && можно(who, "умиление:" + u, т) && жребий(who, 0.08 * k)) {
            // сказать и посмотреть — делом не становится
            String файл = ступень >= 3 && who.getRandom().nextBoolean() ? "cute_seen_close" : "cute_seen";
            Map<String, String> слова = Map.of("кличка", д.имя(u), "вид", МилыеЗвери.вид(м));
            if (ЗвериДрузья.сказать(who, файл, this, слова)) {
                who.смотретьПокаГоворит(м.getEyePosition(), this);
                who.said().сказал(Lines.имя(м), т);  // про этот вид беты «издалека» сейчас не говорить
                ЗвериДрузья.откат(who, "умиление", т + (long) (6000 / k));
                ЗвериДрузья.откат(who, "умиление:" + u, т + (long) (12000 / k));
                this.общийДо = т + (long) (1200 / k);
                СЧЁТ[Что.УМИЛЕНИЕ.ordinal()]++;
                ПОСЛЕДНЕЕ = "умиление " + д.имя(u);
            }
            return false;
        }
        return нет("жребий");
    }

    private boolean выбрать(Что ч, Mob м, ЗвериДрузья д) {
        this.что = ч;
        this.кто = м;
        this.кличка = д.имя(м.getUUID());
        return true;
    }

    // ---------- занятие ----------

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.что == null || this.кто == null;
        this.с = who.tickCount;
        this.фаза = 0;
        this.фазаС = who.tickCount;
        this.лёг = false;
        this.сказал = false;
        this.палка = null;
        this.еда = null;
        this.место = null;
        this.ты = Встречает.хозяин(who);
        this.посылка.сброс();
        if (this.кончил) return;
        this.до = switch (this.что) {
            case ИГРАЕТ -> 100 + who.getRandom().nextInt(201);
            case ДРЕМЛЕТ -> 600 + who.getRandom().nextInt(601);
            case СПИТ -> 12000;  // до утра; было MAX_VALUE — «до + 200» переполнялось, и сон рядом тут же кончался
            case ЗОВЁТ -> 500;
            case КУПАЕТ -> 600;  // дойти до воды, завести, помыть, дождаться, пока выйдет
            default -> 300;
        };
        СЧЁТ[this.что.ordinal()]++;
        ПОСЛЕДНЕЕ = this.что.name().toLowerCase(Locale.ROOT) + " " + this.кличка;
        McFriend.LOGGER.info("Боря: звери — {} {} ({}, {} бл)", this.doing(), "", МилыеЗвери.вид(this.кто), String.format(Locale.ROOT, "%.1f", who.distanceTo(this.кто)));
    }

    private void закончить(String почему) {
        if (this.кончил) return;
        this.кончил = true;
        КОНЕЦ = почему;
        McFriend.LOGGER.info("Боря: звери — {} закончил: {}", this.что == null ? "?" : this.что.name().toLowerCase(Locale.ROOT), почему);
    }

    private ЗвериДрузья д(BoryaEntity who) {
        return ЗвериДрузья.память(who);
    }

    private Map<String, String> слова() {
        return Map.of("кличка", this.кличка, "вид", this.кто == null ? "зверёк" : МилыеЗвери.вид(this.кто));
    }

    private boolean сказать(BoryaEntity who, String файл) {
        boolean ок = ЗвериДрузья.сказать(who, файл, this, this.слова());
        if (ок && this.кто != null) {
            who.said().сказал(Lines.имя(this.кто), who.level().getGameTime());
            who.смотретьПокаГоворит(this.кто.getEyePosition(), this);
        }
        return ок;
    }

    private boolean подойти(BoryaEntity who, double ближе) {
        if (who.distanceTo(this.кто) <= ближе) {
            if (this.посылка.идёт(who)) who.stop();
            return true;
        }
        this.посылка.к(who, this.кто.blockPosition(), this.кто.position(), 1.0);
        return false;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        Mob м = this.кто;
        if (м == null || !м.isAlive() || м.isRemoved() || м.level() != мир) { закончить("зверя нет"); return; }
        int прошло = who.tickCount - this.с;
        if (прошло > this.до + 200) { закончить("долго"); return; }
        boolean лежит = this.что == Что.СПИТ || this.что == Что.ДРЕМЛЕТ;
        if (who.hurtTime > 0) { закончить("ударили"); return; }
        if (who.враги().рядом(who, лежит ? 8.0 : 12.0)) { закончить("злые рядом"); return; }
        if (!лежит && (this.ты == null || this.ты.distanceTo(who) > 24.0)) { закончить("ты ушла далеко"); return; }
        if (!МилыеЗвери.милый(м)) { закончить("зверь рассердился"); return; }
        if (Ручные.вОпасности(who) && Ручные.ручной(who, м)) { закончить("опасно — ручные ждут"); return; }
        switch (this.что) {
            case ЗНАКОМСТВО -> знакомство(who, мир, м);
            case ГЛАДИТ -> гладит(who, мир, м);
            case ИГРАЕТ -> играет(who, мир, м);
            case ЕДА -> угощает(who, мир, м);
            case ЗОВЁТ -> зовёт(who, мир, м);
            case ЛЕЧИТ -> лечит(who, мир, м);
            case ДРЕМЛЕТ, СПИТ -> лежит(who, мир, м);
            case КУПАЕТ -> купает(who, мир, м);
            case ЧЕШЕТ -> чешет(who, мир, м);
            default -> закончить("?");
        }
    }

    // ---------- знакомство и зов ----------

    private void знакомство(BoryaEntity who, ServerLevel мир, Mob м) {
        long т = мир.getGameTime();
        if (this.фаза == 0) {
            boolean дошёл = this.подойти(who, 4.0);
            if (!дошёл && who.tickCount - this.фазаС < 200) return;
            if (!дошёл && who.distanceTo(м) > ВИДИТ) { закончить("не подойти"); return; }
            who.stop();
            ЗвериДрузья д = д(who);
            String ключ = ЗвериДрузья.ключ(who);
            String id = МилыеЗвери.id(м);
            boolean первыйВид = д.мои(ключ).values().stream().noneMatch(ф -> ф.вид.equals(id));
            boolean сБиркой = м.hasCustomName();
            ЗвериДрузья.Кличка к = д.познакомиться(ключ, м, т);
            this.кличка = к.имя;
            ЗвериДрузья.очки(who, м, 1.0, "знакомство");
            ЗвериДрузья.откат(who, "знакомство", т + 1200L);
            this.общийДо = т + ОБЩИЙ / 2;
            boolean звать = (первыйВид || МилыеЗвери.редкий(id)) && this.ты != null && this.ты.distanceTo(м) > 6.0;
            McFriend.LOGGER.info("Боря: звери — знакомлюсь: {} {} ({}){}", МилыеЗвери.вид(м), к.имя, сБиркой ? "бирка" : "дал имя",
                звать ? ", зову посмотреть" : "");
            if (звать) {
                this.что = Что.ЗОВЁТ;
                this.фаза = 1;
                this.фазаС = who.tickCount;
                this.до = прошлоДо(who) + 500;
                this.сказать(who, сБиркой ? "cute_name_tag" : "cute_name");
                return;
            }
            this.сказать(who, сБиркой ? "cute_name_tag" : (this.ты != null && this.ты.distanceTo(who) <= 8.0 ? "cute_name_look" : "cute_name"));
            this.фаза = 2;
            this.фазаС = who.tickCount;
            return;
        }
        Gaze.at(who, м.getEyePosition());
        if (!who.bubble().моя(this) && who.tickCount - this.фазаС > 40) закончить("познакомились");
    }

    private int прошлоДо(BoryaEntity who) {
        return who.tickCount - this.с;
    }

    private void зовёт(BoryaEntity who, ServerLevel мир, Mob м) {
        long т = мир.getGameTime();
        if (this.ты == null) { закончить("тебя нет"); return; }
        if (this.фаза == 0) {
            // отдельный зов (редкий зверь): подойти к нему поближе
            if (!this.подойти(who, 5.0) && who.tickCount - this.фазаС < 160) return;
            who.stop();
            ЗвериДрузья.откат(who, "зовёт", т + 36000L);
            ЗвериДрузья.откат(who, "зовёт:" + м.getUUID(), т + 48000L);
            this.общийДо = т + ОБЩИЙ;
            this.фаза = 1;
            this.фазаС = who.tickCount;
            this.сказал = false;
        }
        if (this.фаза == 1) {
            int ступень = Вспоминает.ступень();
            if (!this.сказал && !who.bubble().говорит()) {
                this.сказал = this.сказать(who, ступень >= 2 ? "cute_call_2" : "cute_call_1") || who.tickCount - this.фазаС > 100;
            }
            int t = who.tickCount - this.фазаС;
            Gaze.at(who, t % 60 < 40 ? м.getEyePosition() : this.ты.getEyePosition());
            if (t % 20 == 0) Порт26.swing(who, InteractionHand.MAIN_HAND);
            if (t % 10 == 0) мир.sendParticles(ParticleTypes.END_ROD, м.getX(), м.getBoundingBox().maxY + 0.6, м.getZ(), 2, 0.1, 0.25, 0.1, 0.01);
            if (this.ты.distanceTo(м) <= 5.0 || this.ты.distanceTo(who) <= 3.0 && this.ты.distanceTo(м) <= 7.0) {
                this.фаза = 2;
                this.фазаС = who.tickCount;
                this.сказать(who, "cute_call_came");
                мир.sendParticles(ParticleTypes.HEART, м.getX(), м.getEyeY() + 0.4, м.getZ(), 4, 0.4, 0.3, 0.4, 0.0);
                ЗвериДрузья.очки(who, м, 2.0, "ты пришла посмотреть");
                McFriend.LOGGER.info("Боря: звери — ты подошла посмотреть на {}", this.кличка);
                return;
            }
            if (t > 400) {
                if (who.getRandom().nextBoolean()) this.сказать(who, "cute_call_miss");
                закончить("ты не пришла");
            }
            return;
        }
        Gaze.at(who, м.getEyePosition());
        if (!who.bubble().моя(this) && who.tickCount - this.фазаС > 40) закончить("посмотрели");
    }

    // ---------- глажка ----------

    private void гладит(BoryaEntity who, ServerLevel мир, Mob м) {
        long т = мир.getGameTime();
        if (this.фаза == 0) {
            boolean дошёл = this.подойти(who, 1.8);
            int t = who.tickCount - this.фазаС;
            if (!дошёл) {
                if (t > 160 || t > 60 && who.distanceTo(м) > 6.0 && м.getDeltaMovement().horizontalDistanceSqr() > 0.004) {
                    this.сказать(who, "cute_pet_ran");
                    ЗвериДрузья.откат(who, "гладит:" + м.getUUID(), т + 2400L);
                    this.общийДо = т + ОБЩИЙ / 2;
                    закончить("убежал");
                }
                return;
            }
            who.stop();
            придержать(who, м, 60);
            this.фаза = 1;
            this.фазаС = who.tickCount;
        }
        int t = who.tickCount - this.фазаС;
        Gaze.at(who, м.getEyePosition());
        if (who.distanceTo(м) > 3.0) {
            this.сказать(who, "cute_pet_ran");
            ЗвериДрузья.откат(who, "гладит:" + м.getUUID(), т + 2400L);
            закончить("убежал из-под руки");
            return;
        }
        who.присесть(t < 40);
        if (t == 0 || t == 15 || t == 30) Порт26.swing(who, InteractionHand.MAIN_HAND);
        if (t == 8 || t == 30) мир.sendParticles(ParticleTypes.HEART, м.getX(), м.getEyeY() + 0.3, м.getZ(), 2, 0.3, 0.2, 0.3, 0.0);
        if (t == 10) {
            звук(мир, м, "entity.cat.purr", 0.35F, 1.1F);
            м.getLookControl().setLookAt(who, 30.0F, 30.0F);
            if (who.getRandom().nextInt(10) < 6) this.сказать(who, "cute_pet");
        }
        if (t >= 45) {
            who.присесть(false);
            double k = чаще(уровеньСейчас(who, м));
            ЗвериДрузья.очки(who, м, 3.0, "глажку");
            ЗвериДрузья.откат(who, "гладит", т + (long) (3600 / k));
            ЗвериДрузья.откат(who, "гладит:" + м.getUUID(), т + (long) (6000 / k));
            this.общийДо = т + (long) (ОБЩИЙ / k);
            вдругПойдёт(who, м);
            закончить("погладил");
        }
    }

    /** ручной ходит за Борей и бродит вокруг — на время глажки/лечения/расчёсывания пусть постоит */
    private static void придержать(BoryaEntity who, Mob м, int тиков) {
        if (Ручные.ручной(who, м)) ЦельЗверя.у(м).поверх(ЦельЗверя.Задание.стоять(м.position()), тиков);
    }

    private int уровеньСейчас(BoryaEntity who, Mob м) {
        ЗвериДрузья.Друг ф = д(who).друг(ЗвериДрузья.ключ(who), м.getUUID(), who.level().getGameTime());
        return ф == null ? 0 : ф.уровень();
    }

    /** С «друга» иногда коротко ходит за Борей (временная цель, только у мобов с целями). */
    private void вдругПойдёт(BoryaEntity who, Mob м) {
        if (уровеньСейчас(who, м) >= 2 && (СРАЗУ || who.getRandom().nextInt(10) < 3)) ЗвериДрузья.походи(м, who, 200 + who.getRandom().nextInt(201));
    }

    static void звук(ServerLevel мир, Mob м, String имя, float громко, float тон) {
        SoundEvent звук = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace(имя));
        if (звук != null) мир.playSound(null, м.getX(), м.getY(), м.getZ(), звук, SoundSource.NEUTRAL, громко, тон);
    }

    // ---------- игра ----------

    private void играет(BoryaEntity who, ServerLevel мир, Mob м) {
        long т = мир.getGameTime();
        int t = who.tickCount - this.фазаС;
        if (this.фаза == 0) {
            if (!this.подойти(who, 3.5) && t < 160) return;
            who.stop();
            this.сказать(who, "cute_play");
            this.палка = уронить(who, мир, м);
            this.фаза = 1;
            this.фазаС = who.tickCount;
            this.до = прошлоДо(who) + this.до;
            return;
        }
        if (this.фаза == 1) {
            who.hurry(true);
            if (t % 25 == 0) {
                BlockPos к = Spots.near(мир, Spots.of(мир), м.blockPosition(), 2, 4, 2, 2, who.blockPosition(), who.getBbHeight(),
                    p -> p.distSqr(who.blockPosition()) >= 4);
                if (к != null) who.sendTo(к);
            }
            if (who.onGround() && who.getRandom().nextInt(14) == 0) who.getJumpControl().jump();
            if (t % 30 == 10 && м.distanceTo(who) < 8.0) м.getNavigation().moveTo(who, 1.15);
            if (t % 40 == 20) мир.sendParticles(ParticleTypes.HEART, м.getX(), м.getEyeY() + 0.3, м.getZ(), 1, 0.2, 0.2, 0.2, 0.0);
            if (м.distanceTo(who) > 10.0) {
                вернуть(who, мир, this.палка);
                this.палка = null;
                закончить("зверь убежал от игры");
                return;
            }
            int игра = this.до - (this.фазаС - this.с);
            if (this.палка != null && t > игра / 2) {
                this.фаза = 2;
                this.фазаС = who.tickCount;
            } else if (t >= игра) {
                this.доиграли(who, мир, м, т);
            }
            return;
        }
        if (this.фаза == 2) {
            // за палкой
            if (this.палка == null || !this.палка.isAlive()) { this.палка = null; this.фаза = 1; return; }
            if (who.distanceTo(this.палка) <= 1.6) {
                Порт26.swing(who, InteractionHand.MAIN_HAND);
                вернуть(who, мир, this.палка);
                this.палка = null;
                this.фаза = 3;
                this.фазаС = who.tickCount;
                return;
            }
            if (t % 20 == 0) who.sendTo(this.палка.blockPosition());
            if (t > 160) { вернуть(who, мир, this.палка); this.палка = null; this.фаза = 3; this.фазаС = who.tickCount; }
            return;
        }
        // фаза 3: ещё чуть побегать и закончить
        if (t % 25 == 0) {
            BlockPos к = Spots.near(мир, Spots.of(мир), м.blockPosition(), 2, 3, 2, 2, who.blockPosition(), who.getBbHeight());
            if (к != null) who.sendTo(к);
        }
        if (who.onGround() && who.getRandom().nextInt(16) == 0) who.getJumpControl().jump();
        if (t >= 60) this.доиграли(who, мир, м, т);
    }

    private void доиграли(BoryaEntity who, ServerLevel мир, Mob м, long т) {
        вернуть(who, мир, this.палка);
        this.палка = null;
        who.hurry(false);
        who.stop();
        if (who.getRandom().nextBoolean()) this.сказать(who, "cute_play_end");
        double k = чаще(уровеньСейчас(who, м));
        ЗвериДрузья.очки(who, м, 6.0, "игру");
        ЗвериДрузья.откат(who, "играет", т + (long) (24000 / k));
        ЗвериДрузья.откат(who, "играет:" + м.getUUID(), т + (long) (24000 / k));
        this.общийДо = т + (long) (ОБЩИЙ / k);
        вдругПойдёт(who, м);
        закончить("наигрались");
    }

    /** Уронить палку или перо из мешка рядом (никто, кроме Бори, не поднимет). Нет — играет без неё. */
    private static ItemEntity уронить(BoryaEntity who, ServerLevel мир, Mob м) {
        Container мешок = who.bag();
        if (мешок == null) return null;
        int я = -1;
        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (s.is(Items.STICK) || s.is(Items.FEATHER) && я < 0) { я = i; if (s.is(Items.STICK)) break; }
        }
        if (я < 0) return null;
        ItemStack одна = мешок.getItem(я).split(1);
        мешок.setChanged();
        Vec3 к = м.position().subtract(who.position()).normalize();
        ItemEntity e = new ItemEntity(мир, who.getX(), who.getEyeY() - 0.3, who.getZ(), одна);
        e.setNeverPickUp();
        e.setDeltaMovement(к.x * 0.25, 0.25, к.z * 0.25);
        мир.addFreshEntity(e);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        McFriend.LOGGER.info("Боря: звери — уронил {} для игры", одна.getHoverName().getString());
        return e;
    }

    /** Забрать своё с земли обратно в мешок (мешок полон — оставить поднимаемым у ног). */
    static void вернуть(BoryaEntity who, ServerLevel мир, ItemEntity e) {
        if (e == null || !e.isAlive()) return;
        ItemStack s = e.getItem().copy();
        e.discard();
        if (положить(who.bag(), s)) return;
        ItemEntity назад = new ItemEntity(мир, who.getX(), who.getY() + 0.3, who.getZ(), s);
        назад.setNoPickUpDelay();
        мир.addFreshEntity(назад);
        McFriend.LOGGER.info("Боря: звери — мешок полон, {} оставил у ног", s.getHoverName().getString());
    }

    static boolean положить(Container мешок, ItemStack s) {
        if (мешок == null || s.isEmpty()) return s.isEmpty();
        for (int i = 0; i < мешок.getContainerSize() && !s.isEmpty(); i++) {
            ItemStack в = мешок.getItem(i);
            if (!в.isEmpty() && ItemStack.isSameItemSameComponents(в, s) && в.getCount() < в.getMaxStackSize()) {
                int n = Math.min(s.getCount(), в.getMaxStackSize() - в.getCount());
                в.grow(n);
                s.shrink(n);
            }
        }
        for (int i = 0; i < мешок.getContainerSize() && !s.isEmpty(); i++) {
            if (мешок.getItem(i).isEmpty()) {
                мешок.setItem(i, s.copy());
                s.setCount(0);
            }
        }
        мешок.setChanged();
        return s.isEmpty();
    }

    // ---------- угощение ----------

    /** сколько штук в ячейке сверх своего (Лишнее + ЗапасБори) */
    static int лишних(BoryaEntity who, int i, int[] своё) {
        ItemStack s = who.bag().getItem(i);
        if (s.isEmpty()) return 0;
        int сверх = s.getCount() - (i < своё.length ? своё[i] : s.getCount());
        int всего = 0;
        for (int j = 0; j < who.bag().getContainerSize(); j++) if (ItemStack.isSameItemSameComponents(who.bag().getItem(j), s)) всего += who.bag().getItem(j).getCount();
        return Math.min(сверх, всего - ЗапасБори.сколькоОставить(who, s));
    }

    static int[] своё(BoryaEntity who) {
        int[] своё = Лишнее.своё(who);
        ЗапасБори.добавить(who, своё);
        return своё;
    }

    static int ячейкаЕды(BoryaEntity who, Animal зверь) {
        Container мешок = who.bag();
        if (мешок == null) return -1;
        int[] своё = null;
        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (s.isEmpty()) continue;
            boolean ест;
            try { ест = зверь.isFood(s); } catch (RuntimeException e) { ест = false; }
            if (!ест) continue;
            if (своё == null) своё = своё(who);
            if (лишних(who, i, своё) > 0) return i;
        }
        return -1;
    }

    private void угощает(BoryaEntity who, ServerLevel мир, Mob м) {
        long т = мир.getGameTime();
        int t = who.tickCount - this.фазаС;
        if (!(м instanceof Animal зверь)) { закончить("не зверь"); return; }
        if (this.фаза == 0) {
            if (!this.подойти(who, 2.5)) {
                if (t > 200) закончить("не подойти");
                return;
            }
            who.stop();
            int я = ячейкаЕды(who, зверь);
            if (я < 0) { закончить("лишней еды нет"); return; }
            ItemStack одна = who.bag().getItem(я).split(1);
            who.bag().setChanged();
            Vec3 где = м.position().add(who.position().subtract(м.position()).normalize().scale(0.6));
            ItemEntity e = new ItemEntity(мир, где.x, м.getY() + 0.2, где.z, одна);
            e.setNeverPickUp();
            e.setDeltaMovement(0, 0.1, 0);
            мир.addFreshEntity(e);
            this.еда = e;
            this.едаЧто = одна.copy();
            if (м.canPickUpLoot()) { м.setCanPickUpLoot(false); this.неПодбирает = м; }  // лиса хватает еду в пасть и мимо «не подбирать»
            if (Ручные.ручной(who, м)) ЦельЗверя.у(м).поверх(ЦельЗверя.Задание.к(e.position(), 0.8, true), 160);  // иначе цель «за Борей» уводит от еды
            Порт26.swing(who, InteractionHand.MAIN_HAND);
            this.сказать(who, "cute_food");
            McFriend.LOGGER.info("Боря: звери — положил {} для {} (лишнее)", одна.getHoverName().getString(), this.кличка);
            this.фаза = 1;
            this.фазаС = who.tickCount;
            return;
        }
        ItemEntity e = this.еда;
        if (e == null || !e.isAlive()) {
            ItemStack в = м.getMainHandItem();
            if (!this.едаЧто.isEmpty() && ItemStack.isSameItem(в, this.едаЧто)) {
                // схватил угощение — значит, съел
                м.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                this.еда = null;
                this.съел(who, мир, м, this.едаЧто, т);
                return;
            }
            закончить("еды нет");
            return;
        }
        Gaze.at(who, м.getEyePosition());
        if (t % 20 == 0 && м.distanceTo(e) > 1.2) м.getNavigation().moveTo(e.getX(), e.getY(), e.getZ(), 1.0);
        м.getLookControl().setLookAt(e.getX(), e.getY(), e.getZ());
        if (t >= 40 && м.distanceTo(e) <= 2.5) {
            ItemStack s = e.getItem().copy();
            e.discard();
            this.еда = null;
            this.съел(who, мир, м, s, т);
            return;
        }
        if (t > 160) {
            вернуть(who, мир, e);
            this.еда = null;
            ЗвериДрузья.откат(who, "еда:" + м.getUUID(), т + 6000L);
            закончить("не стал есть — забрал");
        }
    }

    private void съел(BoryaEntity who, ServerLevel мир, Mob м, ItemStack s, long т) {
        {
            FoodProperties сыт = s.get(DataComponents.FOOD);
            м.heal(сыт == null ? 2.0F : Math.max(1.0F, сыт.nutrition()));
            мир.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, s.getItem()), м.getX(), м.getEyeY(), м.getZ(), 8, 0.15, 0.1, 0.15, 0.05);
            мир.sendParticles(ParticleTypes.HEART, м.getX(), м.getEyeY() + 0.4, м.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
            звук(мир, м, "entity.generic.eat", 0.8F, 1.0F);
            ЗвериДрузья.беречьОтЛюбви(м);
            double k = чаще(уровеньСейчас(who, м));
            ЗвериДрузья.очки(who, м, 5.0, "угощение");
            ЗвериДрузья.откат(who, "еда", т + (long) (18000 / k));
            ЗвериДрузья.откат(who, "еда:" + м.getUUID(), т + (long) (24000 / k));
            this.общийДо = т + (long) (ОБЩИЙ / k);
            McFriend.LOGGER.info("Боря: звери — {} съел {}", this.кличка, s.getHoverName().getString());
            закончить("съел");
        }
    }

    // ---------- лечение ----------

    static boolean лечебное(ItemStack s) {
        if (!s.is(Items.POTION)) return false;
        PotionContents з = s.get(DataComponents.POTION_CONTENTS);
        if (з == null || !з.hasEffects()) return false;
        for (MobEffectInstance э : з.getAllEffects()) {
            if (!э.getEffect().equals(MobEffects.INSTANT_HEALTH) && !э.getEffect().equals(MobEffects.REGENERATION)) return false;
        }
        return true;
    }

    static final Set<String> ТРАВЫ = Set.of("sweet_berries", "glow_berries", "golden_carrot");

    private void лечит(BoryaEntity who, ServerLevel мир, Mob м) {
        long т = мир.getGameTime();
        if (this.фаза == 0) {
            if (!this.подойти(who, 2.2)) {
                if (who.tickCount - this.фазаС > 200) закончить("не подойти");
                return;
            }
            who.stop();
            придержать(who, м, 50);
            this.фаза = 1;
            this.фазаС = who.tickCount;
            ЗвериДрузья.откат(who, "лечит:" + м.getUUID(), т + 3600L);
            Container мешок = who.bag();
            int зелье = -1, трава = -1;
            int[] своё = null;
            for (int i = 0; мешок != null && i < мешок.getContainerSize(); i++) {
                ItemStack s = мешок.getItem(i);
                if (зелье < 0 && лечебное(s)) зелье = i;
                if (трава < 0 && ТРАВЫ.contains(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath())) {
                    if (своё == null) своё = своё(who);
                    if (лишних(who, i, своё) > 0) трава = i;
                }
            }
            Порт26.swing(who, InteractionHand.MAIN_HAND);
            Gaze.at(who, м.getEyePosition());
            if (зелье >= 0) {
                ItemStack s = мешок.getItem(зелье);
                PotionContents з = s.get(DataComponents.POTION_CONTENTS);
                float было = м.getHealth();
                for (MobEffectInstance э : з.getAllEffects()) {
                    if (э.getEffect().equals(MobEffects.INSTANT_HEALTH)) м.heal(4 << Math.min(4, э.getAmplifier()));
                    else м.addEffect(new MobEffectInstance(э));
                }
                s.shrink(1);
                мешок.setChanged();
                if (!положить(мешок, new ItemStack(Items.GLASS_BOTTLE))) Порт26.spawnAtLocation(who, new ItemStack(Items.GLASS_BOTTLE));
                искры(мир, м);
                звук(мир, м, "entity.witch.drink", 0.5F, 1.4F);
                this.сказать(who, "cute_heal_potion");
                McFriend.LOGGER.info("Боря: звери — лечу {} зельем ({} → {} из {})", this.кличка, String.format(Locale.ROOT, "%.1f", было),
                    String.format(Locale.ROOT, "%.1f", м.getHealth()), String.format(Locale.ROOT, "%.1f", м.getMaxHealth()));
                ЗвериДрузья.очки(who, м, 4.0, "лечение");
            } else if (трава >= 0) {
                ItemStack s = мешок.getItem(трава);
                String что = s.getHoverName().getString();
                s.shrink(1);
                мешок.setChanged();
                м.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0));
                искры(мир, м);
                мир.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, s.isEmpty() ? Items.SWEET_BERRIES : s.getItem()), м.getX(), м.getEyeY(), м.getZ(), 6, 0.15, 0.1, 0.15, 0.05);
                this.сказать(who, "cute_heal_herbs");
                McFriend.LOGGER.info("Боря: звери — лечу {} травами ({}), регенерация 6 с", this.кличка, что);
                ЗвериДрузья.очки(who, м, 4.0, "лечение");
            } else {
                this.фаза = 9;
                this.сказать(who, "cute_heal_none");
                McFriend.LOGGER.info("Боря: звери — {}: ранен(а), лечить нечем", this.кличка);
            }
            this.общийДо = т + ОБЩИЙ / 3;
            return;
        }
        Gaze.at(who, м.getEyePosition());
        if (!who.bubble().моя(this) && who.tickCount - this.фазаС > 30) закончить(this.фаза == 9 ? "лечить нечем" : "полечил");
    }

    /** ведьминские зелёные искры */
    static void искры(ServerLevel мир, Mob м) {
        мир.sendParticles(ParticleTypes.HAPPY_VILLAGER, м.getX(), м.getY() + м.getBbHeight() * 0.6, м.getZ(), 16, 0.4, 0.4, 0.4, 0.02);
        мир.sendParticles(ParticleTypes.WITCH, м.getX(), м.getY() + м.getBbHeight() + 0.2, м.getZ(), 5, 0.3, 0.2, 0.3, 0.0);
    }

    // ---------- дремота и сон рядом ----------

    /** Ровный загон вокруг зверя: клетки внутри (заливка по одной высоте до 160 клеток, есть забор) или null. */
    static Set<Long> загон(ServerLevel мир, BlockPos старт) {
        if (!Загон.проходимо(мир, старт)) return null;
        ArrayDeque<BlockPos> очередь = new ArrayDeque<>();
        Set<Long> были = new HashSet<>();
        очередь.add(старт);
        были.add(Загон.ключ(старт.getX(), старт.getZ()));
        boolean забор = false;
        while (!очередь.isEmpty()) {
            BlockPos p = очередь.poll();
            if (Math.abs(p.getX() - старт.getX()) > 12 || Math.abs(p.getZ() - старт.getZ()) > 12 || были.size() > 160) return null;
            for (Direction с : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(с);
                if (!мир.isLoaded(q)) return null;
                if (Загон.заборный(мир.getBlockState(q))) { забор = true; continue; }
                if (!Загон.проходимо(мир, q)) continue;
                if (!были.add(Загон.ключ(q.getX(), q.getZ()))) continue;
                очередь.add(q);
            }
        }
        return забор ? были : null;
    }

    static BlockPos гдеЛечь(ServerLevel мир, BoryaEntity who, Mob м) {
        Set<Long> внутри = загон(мир, м.blockPosition());
        BlockPos зверь = м.blockPosition();
        if (внутри == null) {
            return Spots.near(мир, Spots.of(мир), зверь, 1, 2, 2, 2, who.blockPosition(), who.getBbHeight(), p -> !p.equals(зверь));
        }
        // в загоне — снаружи, у забора (не дальше 2 бл от клеток загона)
        return Spots.near(мир, Spots.of(мир), зверь, 1, 6, 2, 2, who.blockPosition(), who.getBbHeight(), p -> {
            if (внутри.contains(Загон.ключ(p.getX(), p.getZ()))) return false;
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    if (внутри.contains(Загон.ключ(p.getX() + dx, p.getZ() + dz))) return true;
            return false;
        });
    }

    private void лежит(BoryaEntity who, ServerLevel мир, Mob м) {
        long т = мир.getGameTime();
        boolean ночью = this.что == Что.СПИТ;
        if (ночью && (!Sleep.пораПоВремени(мир, who) || !Sleep.ночь(мир) && !Tiredness.отдыхает(who))) { закончить("утро"); return; }
        if (ночью && сторожНужен(who, мир)) { закончить("сторож важнее"); return; }
        if (!ночью && (this.ты == null || this.ты.distanceTo(who) > 16.0 || this.ты.isSleeping())) { закончить("ты ушла"); return; }
        if (!this.лёг) {
            if (this.место == null) {
                this.место = гдеЛечь(мир, who, м);
                if (this.место == null) { закончить("лечь негде"); return; }
                ЦельЗверя.у(м).поверх(ЦельЗверя.Задание.стоять(м.position()), 400);  // посиди, пока лягу
                this.сказать(who, ночью ? "cute_sleep" : "cute_nap");
            }
            double до = Vec3.atBottomCenterOf(this.место).distanceTo(who.position());
            if (до > 1.2) {
                this.посылка.к(who, this.место, Vec3.atBottomCenterOf(this.место), 0.5);
                if (who.tickCount - this.фазаС > 400) закончить("не дошёл");
                return;
            }
            who.stop();
            who.getLookControl().setLookAt(м, 30.0F, 30.0F);
            if (who.tickCount - this.фазаС < 400 && who.bubble().моя(this)) return;  // договорить стоя
            Vec3 к = м.position().subtract(who.position());
            float поворот = (float) (Math.toDegrees(Math.atan2(-к.x, к.z)));
            who.setYRot(поворот);
            who.setYBodyRot(поворот);
            who.setPose(Pose.SLEEPING);
            who.bubble().спит(true);
            this.лёг = true;
            ЦельЗверя.у(м).поверх(ЦельЗверя.Задание.стоять(м.position()), ночью ? 12000 : this.до);  // и посиди рядом, пока лежу
            this.фазаС = who.tickCount;
            McFriend.LOGGER.info("Боря: звери — лёг {} рядом с {} ({} бл){}", ночью ? "спать" : "подремать", this.кличка,
                String.format(Locale.ROOT, "%.1f", who.distanceTo(м)), загон(мир, м.blockPosition()) != null ? ", у загона снаружи" : "");
            return;
        }
        if (!who.hasPose(Pose.SLEEPING)) who.setPose(Pose.SLEEPING);
        Vec3 v = who.getDeltaMovement();
        who.setDeltaMovement(0.0, v.y, 0.0);
        // силы — как во сне (Tiredness: ЗА_ТИК_СНА), и здоровье понемногу
        Meter сил = who.meters().get("энергия");
        if (сил != null) сил.add(Tiredness.ЗА_ТИК_СНА);
        if (who.getHealth() < who.getMaxHealth()) who.heal(who.getMaxHealth() / 10918.0F);
        if (м.distanceTo(who) > 6.0) {
            закончить(this.кличка + " ушёл");
            return;
        }
        int лежал = who.tickCount - this.фазаС;
        if (лежал == 300 || ночью && лежал % 2400 == 0 && лежал > 0) ЗвериДрузья.очки(who, м, ночью && лежал > 300 ? 2.0 : 5.0, ночью ? "сон рядом" : "дремоту рядом");
        if (!ночью && лежал >= this.до - 200) {
            double k = чаще(уровеньСейчас(who, м));
            ЗвериДрузья.откат(who, "дремлет", т + (long) (24000 / k));
            this.общийДо = т + (long) (ОБЩИЙ / k);
            закончить("подремал");
        }
    }

    // ---------- купание ----------

    /** Где купать: вода-источник глубиной в блок (дно твёрдое, над ней воздух) в 12 бл от Бори, рядом сухой берег для
     *  Бори; лавы в 5 бл нет. Ближайшая к Боре. {вода, берег} или null. */
    static BlockPos[] гдеКупать(ServerLevel мир, BoryaEntity who) {
        BlockPos ц = who.blockPosition();
        BlockPos[] лучшее = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(ц.offset(-12, -3, -12), ц.offset(12, 3, 12))) {
            if (!мир.isLoaded(p)) continue;
            var ж = мир.getFluidState(p);
            if (!ж.is(net.minecraft.tags.FluidTags.WATER) || !ж.isSource()) continue;
            BlockPos дно = p.below(), верх = p.above();
            if (мир.getBlockState(дно).getCollisionShape(мир, дно).isEmpty() || !мир.getFluidState(верх).isEmpty()
                    || !мир.getBlockState(верх).getCollisionShape(мир, верх).isEmpty()) continue;
            double д = p.distSqr(ц);
            if (д >= ближе) continue;
            BlockPos берег = null;
            for (Direction с : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(с);
                if (сухо(мир, q)) { берег = q.immutable(); break; }
                if (сухо(мир, q.above())) { берег = q.above().immutable(); break; }  // вода вровень с землёй — встать на землю рядом
            }
            if (берег == null) continue;
            boolean лава = false;
            for (BlockPos л : BlockPos.betweenClosed(p.offset(-5, -2, -5), p.offset(5, 2, 5)))
                if (мир.getFluidState(л).is(net.minecraft.tags.FluidTags.LAVA)) { лава = true; break; }
            if (лава) continue;
            ближе = д;
            лучшее = new BlockPos[]{p.immutable(), берег};
        }
        return лучшее;
    }

    /** можно встать: под ногами твёрдо, ноги и голова свободны, без воды */
    private static boolean сухо(ServerLevel мир, BlockPos q) {
        return !мир.getBlockState(q.below()).getCollisionShape(мир, q.below()).isEmpty()
            && мир.getBlockState(q).getCollisionShape(мир, q).isEmpty() && мир.getFluidState(q).isEmpty()
            && мир.getBlockState(q.above()).getCollisionShape(мир, q.above()).isEmpty() && мир.getFluidState(q.above()).isEmpty();
    }

    private void купает(BoryaEntity who, ServerLevel мир, Mob м) {
        long т = мир.getGameTime();
        int t = who.tickCount - this.фазаС;
        if (this.вода == null || this.берег == null) { закончить("воды нет"); return; }
        ЦельЗверя ц = ЦельЗверя.у(м);
        Vec3 вода = Vec3.atBottomCenterOf(this.вода), берег = Vec3.atBottomCenterOf(this.берег);
        if (this.фаза == 0) {
            // Боря — на берег (сам в воду не лезет: Боря в воде — опасно, ручные ждут)
            if (берег.distanceTo(who.position()) > 1.3) {
                this.посылка.к(who, this.берег, берег, 0.6);
                if (t > 300) закончить("не дошёл до воды");
                return;
            }
            who.stop();
            this.сказать(who, "cute_bath_go");
            this.фаза = 1;
            this.фазаС = who.tickCount;
            return;
        }
        if (this.фаза == 1) {
            // зверь — в воду
            ц.поверх(ЦельЗверя.Задание.к(вода, 0.4, true), 60);
            Gaze.at(who, м.getEyePosition());
            if (м.isInWater() || м.position().distanceTo(вода) < 0.8) {
                this.фаза = 2;
                this.фазаС = who.tickCount;
                звук(мир, м, "entity.generic.splash", 0.5F, 1.3F);
                return;
            }
            if (t > 200) {
                this.сказать(who, "cute_bath_no");
                ЗвериДрузья.откат(who, "купает:" + м.getUUID(), т + 6000L);
                ц.снятьПоверх();
                закончить("не пошёл в воду");
            }
            return;
        }
        if (this.фаза == 2) {
            // моет: брызги, пена
            ц.поверх(ЦельЗверя.Задание.стоять(м.position()), 40);
            Gaze.at(who, м.getEyePosition());
            who.присесть(t < 70);
            if (t % 12 == 0) Порт26.swing(who, InteractionHand.MAIN_HAND);
            if (t % 6 == 0) мир.sendParticles(ParticleTypes.SPLASH, м.getX(), м.getY() + м.getBbHeight() * 0.7, м.getZ(), 10, м.getBbWidth() * 0.4, 0.2, м.getBbWidth() * 0.4, 0.05);
            if (t % 10 == 5) мир.sendParticles(ParticleTypes.BUBBLE_POP, м.getX(), м.getY() + м.getBbHeight(), м.getZ(), 4, 0.25, 0.15, 0.25, 0.01);
            if (t == 20) звук(мир, м, "entity.player.splash", 0.3F, 1.5F);
            if (t == 10) this.сказать(who, "cute_bath");
            if (t >= 70) {
                who.присесть(false);
                ц.снятьПоверх();  // выйдет к Боре сам: цель «за Борей»
                this.фаза = 3;
                this.фазаС = who.tickCount;
            }
            return;
        }
        // вышел — отряхнулся (на берегу, не в воде)
        Gaze.at(who, м.getEyePosition());
        if (this.фаза == 3) {
            if (м.isInWater() && t < 100) {
                if (t % 20 == 0) ц.поверх(ЦельЗверя.Задание.к(Vec3.atBottomCenterOf(this.берег), 0.8, false), 30);
                return;
            }
            ц.снятьПоверх();
            this.фаза = 4;
            this.фазаС = who.tickCount;
            return;
        }
        if (t == 10) {
            мир.sendParticles(ParticleTypes.SPLASH, м.getX(), м.getY() + м.getBbHeight() * 0.6, м.getZ(), 30, м.getBbWidth() * 0.6, 0.3, м.getBbWidth() * 0.6, 0.2);
            звук(мир, м, "entity.wolf.shake", 0.5F, 1.2F);
        }
        if (t >= 25) {
            Ручные.помыт(who, м);
            мир.sendParticles(ParticleTypes.HEART, м.getX(), м.getEyeY() + 0.4, м.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
            if (who.getRandom().nextInt(10) < 7) this.сказать(who, "cute_bath_done");
            ЗвериДрузья.очки(who, м, 4.0, "купание");
            ЗвериДрузья.откат(who, "купает", т + 6000L);
            this.общийДо = т + ОБЩИЙ / 2;
            закончить("искупал");
        }
    }

    // ---------- расчёсывание ----------

    static int ячейкаЩётки(BoryaEntity who) {
        Container мешок = who.bag();
        for (int i = 0; мешок != null && i < мешок.getContainerSize(); i++) if (мешок.getItem(i).is(Items.BRUSH)) return i;
        return -1;
    }

    private void чешет(BoryaEntity who, ServerLevel мир, Mob м) {
        long т = мир.getGameTime();
        int t = who.tickCount - this.фазаС;
        if (this.фаза == 0) {
            if (!this.подойти(who, 1.8)) {
                if (t > 160) закончить("не подойти");
                return;
            }
            who.stop();
            придержать(who, м, 100);
            this.сказал = ячейкаЩётки(who) >= 0;  // здесь: щёткой или руками
            this.сказать(who, this.сказал ? "cute_brush" : "cute_brush_hands");
            this.фаза = 1;
            this.фазаС = who.tickCount;
            return;
        }
        Gaze.at(who, м.getEyePosition());
        if (who.distanceTo(м) > 3.0) {
            ЗвериДрузья.откат(who, "чешет:" + м.getUUID(), т + 2400L);
            закончить("ушёл из-под щётки");
            return;
        }
        who.присесть(t < 70);
        if (t % 10 == 0) Порт26.swing(who, InteractionHand.MAIN_HAND);
        if (t % 8 == 0)
            мир.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.WOOL.white()), м.getX(), м.getY() + м.getBbHeight() * 0.8, м.getZ(), 3,
                м.getBbWidth() * 0.35, 0.1, м.getBbWidth() * 0.35, 0.02);
        if (t % 20 == 4) звук(мир, м, this.сказал ? "item.brush.brushing.generic" : "entity.cat.purr", 0.4F, 1.2F);
        if (t == 40) {
            мир.sendParticles(ParticleTypes.HEART, м.getX(), м.getEyeY() + 0.3, м.getZ(), 2, 0.3, 0.2, 0.3, 0.0);
            м.getLookControl().setLookAt(who, 30.0F, 30.0F);
        }
        if (t >= 80) {
            who.присесть(false);
            if (this.сказал) {
                int я = ячейкаЩётки(who);
                if (я >= 0) {
                    ItemStack щ = who.bag().getItem(я);
                    щ.setDamageValue(щ.getDamageValue() + 1);
                    if (щ.getMaxDamage() > 0 && щ.getDamageValue() >= щ.getMaxDamage()) щ.shrink(1);
                    who.bag().setChanged();
                }
            }
            if (who.getRandom().nextInt(10) < 6) this.сказать(who, "cute_brush_done");
            double k = чаще(уровеньСейчас(who, м));
            ЗвериДрузья.очки(who, м, 3.0, "расчёсывание");
            ЗвериДрузья.откат(who, "чешет", т + (long) (4800 / k));
            ЗвериДрузья.откат(who, "чешет:" + м.getUUID(), т + (long) (12000 / k));
            this.общийДо = т + (long) (ОБЩИЙ / k);
            закончить(this.сказал ? "расчесал щёткой" : "расчесал руками");
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            вернуть(who, мир, this.палка);
            вернуть(who, мир, this.еда);
            long т = мир.getGameTime();
            if (this.что == Что.ДРЕМЛЕТ) ЗвериДрузья.откат(who, "дремлет", т + 6000L);
            if (this.общийДо < т + 400L) this.общийДо = т + 400L;
        }
        this.палка = null;
        this.еда = null;
        this.едаЧто = ItemStack.EMPTY;
        if (this.неПодбирает != null) { this.неПодбирает.setCanPickUpLoot(true); this.неПодбирает = null; }
        this.вода = null;
        this.берег = null;
        if (this.лёг && who.hasPose(Pose.SLEEPING) && !who.isSleeping()) {
            who.setPose(Pose.STANDING);
            who.bubble().спит(false);
        }
        this.лёг = false;
        if (this.кто != null) { ЦельЗверя ц = ЦельЗверя.есть(this.кто); if (ц != null) ц.снятьПоверх(); }
        who.присесть(false);
        who.hurry(false);
        if (this.посылка.идёт(who)) who.stop();
        if (this.кто != null) Gaze.отпустить(who, this.кто.getEyePosition());
        if (!this.кончил) закончить("прервали");
        this.кончил = true;
        this.что = null;
        this.кто = null;
        this.кличка = "";
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
