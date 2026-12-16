package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.talk.Remark;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Ревность (базовое поведение, без узла навыков): ты приручила зверя (волк, кот, попугай, лошадь, осёл, мул, лама…)
 * рядом с Борей (твой Боря не дальше 48 бл) — Боря ревнует. Сначала глядит на нового любимца, потом говорит.
 * Обычные звери — одна из реплик jealous_tame (третий зверь за 20 мин — злее, jealous_tame_many).
 * Коты — сильнее всего: реплика jealous_cat, потом Боря дуется — отворачивается от тебя на 12–20 с и бурчит (jealous_cat_grumble).
 * Откат 2 мин (кот после не-кота — 1 мин), чтобы не спамить; в беде (бой, сон, обморок) не ревнует.
 * Хук — mixin {@code ПриручилЗверя} (TameableEntity.setOwner(игрок)) и {@code ПриручилЛошадь} (AbstractHorse.bondWithPlayer).
 */
public final class Ревнует implements Task {
    public static final Identifier РЕВНУЕТ = McFriend.id("jealous_tame");
    public static final Identifier РЕВНУЕТ_ЗЛО = McFriend.id("jealous_tame_many");
    public static final Identifier КОТ = McFriend.id("jealous_cat");
    public static final Identifier КОТ_БУРЧИТ = McFriend.id("jealous_cat_grumble");
    static final long ОТКАТ = 2400L;
    static final long ОТКАТ_КОТ = 1200L;
    static final long ЖДАТЬ = 400L;
    static final long ПОМНИТЬ = 24000L;
    static final double ДАЛЬ = 48.0;
    /** Для проверок: последняя реплика ревности («вид:сказал») и сколько раз хук приручения сработал. */
    public static volatile String последняя = "";
    public static volatile int поводов;

    private record Повод(LivingEntity зверь, boolean кот, String кого, long когда) {}

    private Повод повод;
    private Повод сейчас;
    private long откатДо = Long.MIN_VALUE / 2, котОткатДо = Long.MIN_VALUE / 2;
    private final ArrayDeque<Long> недавно = new ArrayDeque<>();
    private boolean кончил, сказал, бурчал;
    private int начал, дуетсяДо;

    @Override
    public String name() {
        return "ревнует";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.сейчас == null ? "" : (this.сейчас.кот() ? "к коту" : "к " + this.сейчас.кого()) + (this.дуетсяДо > 0 ? ", дуется" : "");
    }

    /** Из mixin: игрок приручил зверя. */
    public static void приручил(LivingEntity зверь, Player игрок) {
        if (!(игрок instanceof ServerPlayer сп) || !(зверь.level() instanceof ServerLevel мир) || зверь instanceof BoryaEntity) return;
        BoryaEntity б = Хозяева.свойБоря(сп, ДАЛЬ);
        if (б == null) {
            McFriend.LOGGER.info("Боря: ревность — {} приручил {}, но своего Бори рядом нет", игрок.getName().getString(), вид(зверь));
            return;
        }
        Ревнует р = б.tasks().найти(Ревнует.class);
        if (р != null) р.запомнить(б, зверь, мир.getGameTime());
    }

    static String вид(LivingEntity зверь) {
        return EntityType.getKey(зверь.getType()).getPath();
    }

    /** Кого (винительный падеж) — для реплик с {кого}. */
    static String кого(LivingEntity зверь) {
        return switch (вид(зверь)) {
            case "wolf" -> "пса";
            case "cat" -> "кота";
            case "parrot" -> "попугая";
            case "horse" -> "лошадь";
            case "donkey" -> "осла";
            case "mule" -> "мула";
            case "llama", "trader_llama" -> "ламу";
            case "camel" -> "верблюда";
            case "skeleton_horse", "zombie_horse" -> "дохлую лошадь";
            default -> "зверя";
        };
    }

    void запомнить(BoryaEntity б, LivingEntity зверь, long когда) {
        boolean кот = зверь instanceof Cat;
        поводов++;
        while (!this.недавно.isEmpty() && когда - this.недавно.peekFirst() > ПОМНИТЬ) this.недавно.pollFirst();
        this.недавно.addLast(когда);
        if (когда < this.откатДо && !(кот && когда >= this.котОткатДо)) {
            McFriend.LOGGER.info("Боря: ревность — приручили {}, но откат ещё {} с", вид(зверь), (this.откатДо - когда) / 20);
            return;
        }
        this.повод = new Повод(зверь, кот, кого(зверь), когда);
        McFriend.LOGGER.info("Боря: ревность — ты приручила {} в {} бл от Бори (за 20 мин уже {})", вид(зверь), String.format("%.0f", зверь.distanceTo(б)), this.недавно.size());
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        Повод п = this.повод;
        if (п == null) return false;
        long сейчас = who.level().getGameTime();
        if (сейчас - п.когда() > ЖДАТЬ) { this.повод = null; return false; }
        if (who.isSleeping() || who.вОбмороке() || Цветы.беда(who) || who.ordered()) return false;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.сейчас = this.повод;
        this.повод = null;
        this.кончил = this.сейчас == null;
        this.сказал = false;
        this.бурчал = false;
        this.дуетсяДо = 0;
        this.начал = who.tickCount;
        if (this.кончил) return;
        long т = who.level().getGameTime();
        this.откатДо = т + ОТКАТ;
        this.котОткатДо = this.сейчас.кот() ? т + ОТКАТ : т + ОТКАТ_КОТ;
        who.stop();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил) return;
        Повод п = this.сейчас;
        Player ты = Встречает.хозяин(who);
        int прошло = who.tickCount - this.начал;
        if (!this.сказал) {
            if (п.зверь().isAlive()) who.getLookControl().setLookAt(п.зверь().getX(), п.зверь().getEyeY(), п.зверь().getZ());
            if (прошло < 25) return;
            this.сказал = true;
            boolean злее = this.недавно.size() >= 3;
            Identifier вид = п.кот() ? КОТ : (злее ? РЕВНУЕТ_ЗЛО : РЕВНУЕТ);
            boolean ок = сказать(who, вид, Map.of("кого", п.кого()));
            McFriend.LOGGER.info("Боря: ревнует к {} — реплика {} {}", вид(п.зверь()), вид.getPath(), ок ? "сказал" : "не вышло сказать");
            последняя = вид.getPath() + ":" + (ок ? "сказал" : "молча");
            if (п.кот()) {
                this.дуетсяДо = who.tickCount + 240 + who.getRandom().nextInt(161);
                McFriend.LOGGER.info("Боря: ревность — дуется из-за кота, отвернулся на {} с", (this.дуетсяДо - who.tickCount) / 20);
            } else {
                this.дуетсяДо = who.tickCount + 60;
            }
            return;
        }
        if (who.tickCount >= this.дуетсяДо) { this.кончил = true; return; }
        if (ты != null && ты.distanceTo(who) > 32.0) { this.кончил = true; return; }
        who.stop();
        if (п.кот() && ты != null) {
            // отвернуться от тебя: смотреть в сторону от тебя
            Vec3 от = who.position().subtract(ты.position());
            double д = Math.max(0.1, Math.hypot(от.x, от.z));
            who.getLookControl().setLookAt(who.getX() + от.x / д * 5.0, who.getEyeY() - 0.3, who.getZ() + от.z / д * 5.0);
            float куда = (float) (Math.atan2(от.z, от.x) * 180.0 / Math.PI) - 90.0f;
            who.yBodyRot = куда;
            who.setYHeadRot(куда);
            if (!this.бурчал && who.tickCount >= this.дуетсяДо - 120 && !who.bubble().говорит()) {
                this.бурчал = true;
                boolean ок = сказать(who, КОТ_БУРЧИТ, Map.of());
                McFriend.LOGGER.info("Боря: ревность — бурчит, отвернувшись ({})", ок ? "сказал" : "не вышло");
            }
        } else if (ты != null) {
            who.getLookControl().setLookAt(ты.getX(), ты.getEyeY(), ты.getZ());
        }
    }

    private boolean сказать(BoryaEntity who, Identifier вид, Map<String, String> слова) {
        СвоиРеплики.загрузить(вид);
        who.said().забыть(вид);
        return Remark.сказать(who, вид, this, Set.of(), Set.of(), слова);
    }

    /** Дуется ли сейчас Боря (отвернулся из-за кота). */
    public boolean дуется(BoryaEntity who) {
        return who.tasks().current() == this && this.сейчас != null && this.сейчас.кот() && this.сказал && who.tickCount < this.дуетсяДо;
    }

    @Override
    public void end(BoryaEntity who) {
        this.кончил = true;
        this.сейчас = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
