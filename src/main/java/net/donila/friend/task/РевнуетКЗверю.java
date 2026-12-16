package net.donila.friend.task;

import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.port.Порт26;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * «Звери-друзья», этап 2: Боря ревнует к своим ручным. Ты гладишь (тычешь пустой рукой) или кормишь его ручного,
 * или долго (20 с) стоишь вплотную к нему, пока Боря в стороне ({@link Ручные#ревность}) — Боря глядит на тебя,
 * фыркает, говорит что-нибудь обиженно-смешное и сам демонстративно гладит своего зверя: «мой». Без агрессии:
 * тебя не толкает, на зверя не злится. Не чаще раза в 4–6 мин; выключается во вкладке «Звери».
 * Ревность к питомцам, которых приручила ты, — отдельная ({@link Ревнует}).
 */
public final class РевнуетКЗверю implements Task {
    static final long ЖДАТЬ = 300L;
    /** для стенда */
    public static volatile int РЕВНОВАЛ, ПОВОДОВ;
    public static volatile String ПОСЛЕДНЕЕ = "";

    private record Повод(Mob зверь, String как, long когда) {}

    private final Посылка посылка = new Посылка();
    private Повод повод, сейчас;
    long откатДо = Long.MIN_VALUE / 2;
    private int с, фаза, фазаС;
    private boolean кончил;
    private String кличка = "";

    @Override
    public String name() {
        return "ревнует к ручному";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.кличка.isEmpty() ? "" : "к " + this.кличка;
    }

    /** Из UseEntityCallback: игрок тронул моба правой рукой. Её Боря рядом и это его ручной — кормит или гладит. */
    static void тронула(Player игрок, Mob м) {
        if (!(игрок instanceof ServerPlayer сп) || !(м.level() instanceof ServerLevel мир)) return;
        Ручные р = Ручные.память(мир.getServer());
        if (!игрок.getUUID().toString().equals(р.чей(м.getUUID()))) return;  // не ручной твоего Бори
        BoryaEntity б = Хозяева.свойБоря(сп, 24.0);
        if (б == null) return;
        ItemStack в = игрок.getMainHandItem();
        String как;
        if (в.isEmpty()) как = "гладит";
        else {
            boolean еда;
            try { еда = м instanceof Animal а && а.isFood(в); } catch (RuntimeException e) { еда = false; }
            if (!еда) return;
            как = "кормит";
        }
        повод(б, м, как);
    }

    /** Повод ревновать: «гладит», «кормит», «рядом». */
    static void повод(BoryaEntity б, Mob м, String как) {
        if (!ЗвериДрузья.вкл(б, ЗвериДрузья.РЕВНОВАТЬ) || б.tasks() == null) return;
        РевнуетКЗверю р = б.tasks().найти(РевнуетКЗверю.class);
        if (р == null) return;
        long т = б.level().getGameTime();
        ПОВОДОВ++;
        if (т < р.откатДо) {
            McFriend.LOGGER.info("Боря: ревность к ручному — ты {} {}, но откат ещё {} с", как, ЗвериДрузья.память(б).имя(м.getUUID()), (р.откатДо - т) / 20);
            return;
        }
        if (р.повод != null || б.tasks().current() == р) return;
        р.повод = new Повод(м, как, т);
        McFriend.LOGGER.info("Боря: ревность к ручному — ты {} {}", как, ЗвериДрузья.память(б).имя(м.getUUID()));
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        Повод п = this.повод;
        if (п == null) return false;
        long т = who.level().getGameTime();
        if (т - п.когда() > ЖДАТЬ || !п.зверь().isAlive() || п.зверь().level() != who.level()) { this.повод = null; return false; }
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.distanceTo(who) > 24.0) return false;
        return ЗвериДрузья.спокоен(who) && !Цветы.беда(who) && !Ручные.вОпасности(who);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.сейчас = this.повод;
        this.повод = null;
        this.кончил = this.сейчас == null;
        this.фаза = 0;
        this.с = this.фазаС = who.tickCount;
        this.посылка.сброс();
        if (this.кончил) return;
        long т = who.level().getGameTime();
        this.откатДо = т + 4800L + who.getRandom().nextInt(2401);
        this.кличка = ЗвериДрузья.память(who).имя(this.сейчас.зверь().getUUID());
        РЕВНОВАЛ++;
        ПОСЛЕДНЕЕ = this.сейчас.как() + " " + this.кличка;
        who.stop();
    }

    private void закончить(String почему) {
        if (this.кончил) return;
        this.кончил = true;
        McFriend.LOGGER.info("Боря: ревность к ручному — {}", почему);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        Повод п = this.сейчас;
        Mob м = п.зверь();
        Player ты = Встречает.хозяин(who);
        if (!м.isAlive() || м.level() != мир) { закончить("зверя нет"); return; }
        if (ты == null || ты.distanceTo(who) > 32.0) { закончить("ты ушла"); return; }
        if (who.tickCount - this.с > 400) { закончить("долго"); return; }
        if (who.hurtTime > 0 || who.враги().рядом(who, 12.0)) { закончить("не до ревности"); return; }
        int t = who.tickCount - this.фазаС;
        if (this.фаза == 0) {
            // глянуть на тебя, на зверя — и фыркнуть
            who.stop();
            Gaze.at(who, t < 12 || t >= 20 ? ты.getEyePosition() : м.getEyePosition());
            if (t == 20) {
                мир.sendParticles(ParticleTypes.CLOUD, who.getX(), who.getEyeY() + 0.1, who.getZ(), 3, 0.15, 0.05, 0.15, 0.01);
                String файл = switch (п.как()) {
                    case "кормит" -> "cute_jealous_feed";
                    case "рядом" -> "cute_jealous_near";
                    default -> "cute_jealous_pet";
                };
                boolean ок = ЗвериДрузья.сказать(who, файл, this, Map.of("кличка", this.кличка));
                if (ок) who.смотретьПокаГоворит(ты.getEyePosition(), this);
                McFriend.LOGGER.info("Боря: ревность к ручному — {} {}: {}", п.как(), this.кличка, ок ? файл : "не вышло сказать");
            }
            if (t >= 40 && !who.bubble().моя(this)) {
                this.фаза = 1;
                this.фазаС = who.tickCount;
            }
            return;
        }
        if (this.фаза == 1) {
            // к своему зверю
            if (who.distanceTo(м) > 1.8) {
                this.посылка.к(who, м.blockPosition(), м.position(), 1.0);
                if (t > 160) закончить("не подойти к " + this.кличка);
                return;
            }
            if (this.посылка.идёт(who)) who.stop();
            who.stop();
            ЦельЗверя ц = ЦельЗверя.есть(м);
            if (ц != null) ц.поверх(ЦельЗверя.Задание.стоять(м.position()), 60);
            this.фаза = 2;
            this.фазаС = who.tickCount;
            return;
        }
        // демонстративно гладит сам
        Gaze.at(who, t < 30 || t > 40 ? м.getEyePosition() : ты.getEyePosition());
        who.присесть(t < 40);
        if (t == 0 || t == 14 || t == 28) Порт26.swing(who, InteractionHand.MAIN_HAND);
        if (t == 6 || t == 26) мир.sendParticles(ParticleTypes.HEART, м.getX(), м.getEyeY() + 0.3, м.getZ(), 2, 0.3, 0.2, 0.3, 0.0);
        if (t == 10) м.getLookControl().setLookAt(who, 30.0F, 30.0F);
        if (t == 32 && who.getRandom().nextInt(10) < 6) ЗвериДрузья.сказать(who, "cute_jealous_mine", this, Map.of("кличка", this.кличка));
        if (t >= 50 && !who.bubble().моя(this)) {
            who.присесть(false);
            ЗвериДрузья.очки(who, м, 1.0, "ревность");
            закончить("поревновал к " + this.кличка);
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.присесть(false);
        if (this.посылка.идёт(who)) who.stop();
        if (this.сейчас != null) {
            ЦельЗверя ц = ЦельЗверя.есть(this.сейчас.зверь());
            if (ц != null) ц.снятьПоверх();
            Gaze.отпустить(who, this.сейчас.зверь().getEyePosition());
        }
        if (!this.кончил) закончить("прервали");
        this.кончил = true;
        this.сейчас = null;
        this.кличка = "";
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    /** для стенда: снять откат */
    static void безОтката(BoryaEntity б) {
        РевнуетКЗверю р = б.tasks().найти(РевнуетКЗверю.class);
        if (р != null) р.откатДо = Long.MIN_VALUE / 2;
    }
}
