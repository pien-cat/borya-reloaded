package net.donila.friend.task;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.port.Порт26;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * «Звери-друзья»: Боря приручает друга (с уровня «друг») — спрашивает тебя: «можно {кличка} будет жить с нами?».
 * «Да» — присядь рядом с Борей (6 бл) или нажми на него ПКМ в течение 20 с; промолчала — «ладно, пусть гуляет»
 * и про этого зверя не спросит до следующего игрового дня. Ритуал: Боря у зверя, три взмаха лапой, сердечки и
 * искры по кругу, тихое мурлыканье — и {@link Ручные#приручить}. Уже трое — «больше не потяну» (раз в день на
 * зверя). Чужой ручной (у него уже есть хозяин) — не трогает.
 * Только свой игрок; Боря свободен; мобам никакого вреда.
 */
public final class Приручает implements Task {
    /** тест: без откатов */
    public static volatile boolean СРАЗУ;
    /** тест: выключить (стенд гоняет другие сцены) */
    public static volatile boolean МОЖНО = true;
    public static volatile int СПРОСИЛ, ДА, НЕТ, ПОЛНО;
    public static volatile String почемуНет = "";
    static final int ЖДАТЬ = 400;
    /** ПКМ по Боре — когда (по UUID Бори) */
    static final Map<UUID, Long> ТКНУЛИ = new HashMap<>();

    private final Посылка посылка = new Посылка();
    private Mob кто;
    private Player ты;
    private String кличка = "";
    private int фаза, фазаС, с;
    private long спросилВ;
    private boolean кончил;
    private long проверкаПосле;

    @Override
    public String name() {
        return "приручает зверя";
    }

    @Override
    public String doing() {
        return switch (this.фаза) {
            case 0 -> "идёт к " + this.кличка;
            case 1 -> "ждёт ответа: " + this.кличка + " будет жить с нами?";
            default -> "приручает " + this.кличка;
        };
    }

    @Override
    public int rank() {
        return 11;
    }

    private static boolean нет(String почему) {
        почемуНет = почему;
        return false;
    }

    private static boolean можно(BoryaEntity who, String что, long т) {
        return СРАЗУ || ЗвериДрузья.можно(who, что, т);
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир)) return false;
        long т = мир.getGameTime();
        if (т < this.проверкаПосле) return false;
        this.проверкаПосле = т + 40L;
        if (!МОЖНО) return нет("выключено");
        if (!СМилыми.спокойно(who)) return нет("неспокойно");
        if (!СМилыми.свободенДнём(who)) return нет("занят");
        if (Ручные.вОпасности(who)) return нет("опасно");
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.level() != мир || ты.distanceTo(who) > 16.0 || ты.isSleeping()) return нет("тебя нет рядом");
        if (!можно(who, "приручить", т)) return нет("откат");
        ЗвериДрузья д = ЗвериДрузья.память(мир.getServer());
        String ключ = ЗвериДрузья.ключ(who);
        Ручные р = Ручные.память(мир.getServer());
        List<Mob> рядом = мир.getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(12.0),
            м -> МилыеЗвери.милый(м) && Sights.видно(who, м));
        for (Mob м : рядом) {
            ЗвериДрузья.Друг ф = д.друг(ключ, м.getUUID(), т);
            if (ф == null || ф.уровень() < 2) continue;
            if (р.чей(м.getUUID()) != null) continue;
            if (м instanceof TamableAnimal та && (та.isTame() || та.getOwnerReference() != null)) continue;
            if (!можно(who, "приручить:" + м.getUUID(), т)) continue;
            if (р.мои(ключ).size() >= Ручные.ЛИМИТ) {
                if (можно(who, "полно:" + м.getUUID(), т) && ЗвериДрузья.сказать(who, "cute_tame_full", this, Map.of("кличка", д.имя(м.getUUID()), "клички", Ручные.список(р.мои(ключ), д)))) {
                    ЗвериДрузья.откат(who, "полно:" + м.getUUID(), т + 24000L);
                    ПОЛНО++;
                    McFriend.LOGGER.info("Боря: звери — {} тоже друг, но у меня уже {} — больше не потяну", д.имя(м.getUUID()), Ручные.ЛИМИТ);
                }
                return нет("уже трое");
            }
            this.кто = м;
            this.кличка = д.имя(м.getUUID());
            return true;
        }
        return нет("друзей для приручения нет");
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.кто == null;
        this.фаза = 0;
        this.фазаС = who.tickCount;
        this.с = who.tickCount;
        this.ты = Встречает.хозяин(who);
        this.посылка.сброс();
        if (!this.кончил) McFriend.LOGGER.info("Боря: звери — хочу приручить {} ({})", this.кличка, МилыеЗвери.вид(this.кто));
    }

    private void закончить(String почему) {
        if (this.кончил) return;
        this.кончил = true;
        McFriend.LOGGER.info("Боря: звери — приручение {}: {}", this.кличка, почему);
    }

    private boolean сказать(BoryaEntity who, String файл) {
        return ЗвериДрузья.сказать(who, файл, this, Map.of("кличка", this.кличка, "вид", МилыеЗвери.вид(this.кто)));
    }

    /** «да»: присела рядом или ткнула Борю после вопроса */
    private boolean да(BoryaEntity who) {
        Player ты = this.ты;
        if (ты == null || !ты.isAlive() || ты.level() != who.level()) return false;
        if (ты.isCrouching() && ты.distanceTo(who) <= 6.0) return true;
        Long когда = ТКНУЛИ.get(who.getUUID());
        return когда != null && когда >= this.спросилВ;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        Mob м = this.кто;
        if (м == null || !м.isAlive() || м.level() != мир) { закончить("зверя нет"); return; }
        if (who.tickCount - this.с > 1600) { закончить("долго"); return; }
        long т = мир.getGameTime();
        int t = who.tickCount - this.фазаС;
        if (this.фаза == 0) {
            if (who.distanceTo(м) > 2.5) {
                this.посылка.к(who, м.blockPosition(), м.position(), 1.0);
                if (t > 300) закончить("не подойти");
                return;
            }
            who.stop();
            ЦельЗверя.у(м).поверх(ЦельЗверя.Задание.стоять(м.position()), ЖДАТЬ + 120);
            if (!this.сказать(who, "cute_tame_ask")) return;  // говорит другое — подождать
            this.спросилВ = т;
            this.фаза = 1;
            this.фазаС = who.tickCount;
            СПРОСИЛ++;
            McFriend.LOGGER.info("Боря: звери — спросил: {} будет жить с нами? (присядь рядом или ПКМ по Боре — да)", this.кличка);
            return;
        }
        if (this.фаза == 1) {
            if (t % 40 < 20 && this.ты != null) Gaze.at(who, this.ты.getEyePosition()); else Gaze.at(who, м.getEyePosition());
            if (this.да(who)) {
                this.фаза = 2;
                this.фазаС = who.tickCount;
                ДА++;
                McFriend.LOGGER.info("Боря: звери — ты не против: приручаю {}", this.кличка);
                return;
            }
            if (t > ЖДАТЬ) {
                this.сказать(who, "cute_tame_no");
                ЗвериДрузья.откат(who, "приручить:" + м.getUUID(), т + 24000L);
                ЗвериДрузья.откат(who, "приручить", т + 2400L);
                НЕТ++;
                ЦельЗверя.у(м).снятьПоверх();
                закончить("ответа нет — не приручаю");
            }
            return;
        }
        // ритуал
        Gaze.at(who, м.getEyePosition());
        if (t % 15 == 0 && t <= 45) Порт26.swing(who, InteractionHand.MAIN_HAND);
        double угол = t * 0.35;
        Vec3 ц = м.position();
        double r = Math.max(0.6, м.getBbWidth());
        мир.sendParticles(ParticleTypes.END_ROD, ц.x + Math.cos(угол) * r, м.getY() + 0.3 + t * 0.015, ц.z + Math.sin(угол) * r, 1, 0, 0, 0, 0.0);
        if (t % 10 == 0) мир.sendParticles(ParticleTypes.HEART, ц.x, м.getEyeY() + 0.4, ц.z, 2, 0.3, 0.2, 0.3, 0.0);
        if (t == 20) СМилыми.звук(мир, м, "entity.cat.purr", 0.4F, 1.0F);
        if (t < 60) return;
        String почему = Ручные.приручить(who, м);
        ЦельЗверя.у(м).снятьПоверх();
        if (почему == null) {
            мир.sendParticles(ParticleTypes.HAPPY_VILLAGER, ц.x, м.getEyeY(), ц.z, 12, 0.4, 0.3, 0.4, 0.0);
            СМилыми.звук(мир, м, "block.amethyst_block.chime", 0.6F, 1.2F);
            this.сказать(who, "cute_tame_yes");
            ЗвериДрузья.очки(who, м, 5.0, "приручение");
            закончить("приручил");
        } else if (почему.equals("лимит")) {
            ЗвериДрузья.сказать(who, "cute_tame_full", this, Map.of("кличка", this.кличка, "клички", Ручные.список(Ручные.память(мир.getServer()).мои(ЗвериДрузья.ключ(who)), ЗвериДрузья.память(мир.getServer()))));
            закончить("уже трое");
        } else {
            this.сказать(who, "cute_tame_taken");
            закончить("у зверя уже есть хозяин");
        }
        ЗвериДрузья.откат(who, "приручить", т + (СРАЗУ ? 0L : 6000L));
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.кто != null && this.фаза < 2) {
            ЦельЗверя ц = ЦельЗверя.есть(this.кто);
            if (ц != null) ц.снятьПоверх();
        }
        this.кто = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    static String кратко(long т) {
        return String.format(Locale.ROOT, "%d", т);
    }
}
