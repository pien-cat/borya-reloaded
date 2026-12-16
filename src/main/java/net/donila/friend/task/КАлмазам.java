package net.donila.friend.task;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Боря ведёт к алмазам (просьба 12.12). Вы оба под землёй (неба не видно, ниже уровня моря), ветка «Шахта» открыта.
 * Алмазная руда на открытом месте (рядом воздух) в 16 бл от тебя: если за 2 минуты ты её не увидела
 * (не подходила ближе 5 бл и не смотрела на неё в упор), Боря говорит «пойдём» и ведёт тебя к ней.
 * К одной жиле — не чаще раза в 10 минут. Открытых алмазов нет — ничего не происходит.
 *
 * Жалобы 12.12 (ночь), переделано:
 *  - вёл к алмазам, замеченным давно и далеко (до 140 бл камнем, кусками пути по 6 с) — теперь только к руде
 *    в 16 бл от тебя сейчас, а замеченное дальше 32 бл забывает;
 *  - останавливался каждые 2 бл: ждал, едва ты отставала на 6 бл, и каждый раз искал путь заново. Теперь ждёт,
 *    только если ты отстала больше чем на 10 бл, и идёт дальше, когда ты в 5 бл; пока идёт — маршрут не трогает;
 *  - вёл к «воздуху рядом с рудой» (бывало — под потолком). Теперь к клетке, откуда руду достать рукой;
 *  - привёл и сразу повёл к следующим: теперь стоит у жилы, пока ты её не выкопаешь или не отойдёшь
 *    на 12 бл, потом 3 минуты никуда не ведёт;
 *  - алмазы под потолком, которые с пола не достать, достаёт сам (столбиком из своих блоков) и кидает тебе;
 *  - пока ведёт и ждёт у жилы, светится (золотой контур, см. ПодсветкаВНоре / ЗолотоеСвечение).
 */
public final class КАлмазам implements Task {
    public static final Identifier ПОЙДЁМ = McFriend.id("mine_diamond_lead");
    public static final Identifier ВОТ = McFriend.id("mine_diamond_here");
    public static final Identifier ВЫСОКО = McFriend.id("mine_diamond_high");
    public static final Identifier ДЕРЖИ = McFriend.id("mine_diamond_give");
    static final int ИСКАТЬ = 16;
    static final double ЗАБЫТЬ = 32.0;
    static final long ЖДАТЬ = 2400L;
    static final long К_ЖИЛЕ = 12000L;
    static final double ВИДЕЛА = 5.0;
    /** отстала дальше — ждёт; подошла ближе — идёт дальше */
    static final double ОТСТАЛА = 10.0;
    static final double ДОГНАЛА = 5.0;
    /** у жилы: ты отошла дальше — не ждёт */
    static final double УШЛА = 12.0;
    static final int У_ЖИЛЫ = 3600;
    static final int ВЕСТИ = 2400;
    static final int ДОСТАВАТЬ = 1800;
    /** после показа к следующей жиле — не раньше */
    static final long ПОСЛЕ = 3600L;
    /** для тестов: ждать вместо 2 минут столько тиков */
    public static volatile long ЖДАТЬ_ТЕСТ = -1;
    /** для тестов: пауза после показа вместо 3 минут */
    public static volatile long ПОСЛЕ_ТЕСТ = -1;

    /** На Борю: алмаз → когда заметили открытым; увиденные тобой; когда водил к жиле (по любой руде жилы). */
    private static final Map<BoryaEntity, Map<BlockPos, Long>> ЗАМЕТИЛ = new WeakHashMap<>();
    private static final Map<BoryaEntity, Map<BlockPos, Boolean>> ВИДЕЛА_ТЫ = new WeakHashMap<>();
    private static final Map<BoryaEntity, Map<BlockPos, Long>> ВОДИЛ = new WeakHashMap<>();
    private static final Map<BoryaEntity, Long> ПОКАЗАЛ = new WeakHashMap<>();

    enum Шаг { ВЕДЁТ, У_ЖИЛЫ, ДОСТАЁТ }

    private final Посылка посылка = new Посылка();
    private BlockPos куда;
    private BlockPos стоять;
    private boolean высоко;
    private boolean кончил;
    private int начал;
    private int шагС;
    private boolean позвал;
    private boolean ждёт;
    private boolean сказалВот;
    private int ушлаТиков;
    private Шаг шаг = Шаг.ВЕДЁТ;
    private Добывает добыча;
    private int алмазовБыло;
    private int остановок;

    @Override public String name() { return "ведёт к алмазам"; }
    @Override public String doing() { return this.шаг == Шаг.ДОСТАЁТ ? "достаёт тебе алмазы" : this.шаг == Шаг.У_ЖИЛЫ ? "показывает алмазы" : "ведёт тебя к алмазам"; }
    @Override public int rank() { return 11; }

    /** Сейчас сам достаёт алмазы с потолка (подзадачей «добывает руду»): факелы под ноги в это время не ставим. */
    public static boolean достаёт(BoryaEntity who) {
        return who.tasks().current() instanceof КАлмазам к && к.шаг == Шаг.ДОСТАЁТ;
    }

    /** Боря сейчас ведёт к алмазам или ждёт у них (для подсветки). */
    public static boolean ведёт(BoryaEntity who) {
        return who.tasks().current() instanceof КАлмазам к && !к.кончил;
    }

    static boolean подЗемлёй(ServerLevel мир, BlockPos где) {
        return где.getY() < мир.getSeaLevel() - 2 && !мир.canSeeSky(где);
    }

    static boolean алмаз(ServerLevel мир, BlockPos где) {
        String id = BuiltInRegistries.BLOCK.getKey(мир.getBlockState(где).getBlock()).getPath();
        return id.equals("diamond_ore") || id.equals("deepslate_diamond_ore");
    }

    /** Клетка воздуха рядом с рудой (или null — руда не на открытом месте). */
    static BlockPos открыт(ServerLevel мир, BlockPos где) {
        BlockPos любая = null;
        for (Direction с : Direction.values()) {
            BlockPos р = где.relative(с);
            if (!мир.getBlockState(р).isAir()) continue;
            if (любая == null) любая = р;
            if (мир.getBlockState(р.below()).isAir()) continue;
            return р;
        }
        return любая;
    }

    /** Куда встать у руды: откуда достать рукой; руда под потолком — пол под ней (ближе всего по горизонтали). */
    static BlockPos гдеСтоять(ServerLevel мир, BoryaEntity who, BlockPos руда) {
        BlockPos рукой = Кирка.гдеВстать(мир, who, руда);
        if (рукой != null) return рукой;
        BlockPos лучше = null;
        double оценка = Double.MAX_VALUE;
        for (BlockPos к : BlockPos.betweenClosed(руда.offset(-3, -12, -3), руда.offset(3, 0, 3))) {
            if (к.equals(руда) || !Terrain.standable(мир, к, who.getBbHeight())) continue;
            double dx = к.getX() - руда.getX(), dz = к.getZ() - руда.getZ(), dy = руда.getY() - к.getY();
            double о = (dx * dx + dz * dz) * 4 + dy;
            if (о < оценка) { оценка = о; лучше = к.immutable(); }
        }
        if (лучше != null) return лучше;
        return открыт(мир, руда);
    }

    /** Ты видишь руду: ближе ВИДЕЛА или смотришь на неё (в пределах ~12°) и луч от глаз упирается в неё. */
    static boolean видит(ServerLevel мир, Player ты, BlockPos где) {
        Vec3 ц = Vec3.atCenterOf(где);
        Vec3 глаз = ты.getEyePosition();
        if (глаз.distanceTo(ц) <= ВИДЕЛА) return true;
        Vec3 к = ц.subtract(глаз).normalize();
        if (ты.getViewVector(1.0f).dot(к) < 0.978) return false;
        BlockHitResult луч = мир.clip(new ClipContext(глаз, ц, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity) ты));
        return луч != null && луч.getBlockPos().equals(где);
    }

    /** Раз в 2 с из claims: обновить, что Боря заметил и что ты видела. Вернёт руду, к которой пора вести, или null. */
    static BlockPos следить(ServerLevel мир, BoryaEntity who, Player ты) {
        Map<BlockPos, Long> заметил = ЗАМЕТИЛ.computeIfAbsent(who, к -> new HashMap<>());
        Map<BlockPos, Boolean> видела = ВИДЕЛА_ТЫ.computeIfAbsent(who, к -> new HashMap<>());
        Map<BlockPos, Long> водил = ВОДИЛ.computeIfAbsent(who, к -> new HashMap<>());
        long сейчас = мир.getGameTime();
        BlockPos ц = ты.blockPosition();
        double забыть = ЗАБЫТЬ * ЗАБЫТЬ;
        заметил.keySet().removeIf(р -> р.distSqr(ц) > забыть || !алмаз(мир, р));
        видела.keySet().removeIf(р -> р.distSqr(ц) > забыть || !алмаз(мир, р));
        for (int dx = -ИСКАТЬ; dx <= ИСКАТЬ; dx++) for (int dy = -8; dy <= 8; dy++) for (int dz = -ИСКАТЬ; dz <= ИСКАТЬ; dz++) {
            BlockPos р = ц.offset(dx, dy, dz);
            if (!алмаз(мир, р) || открыт(мир, р) == null) continue;
            заметил.putIfAbsent(р.immutable(), сейчас);
            if (видит(мир, ты, р)) видела.put(р.immutable(), true);
        }
        Long показал = ПОКАЗАЛ.get(who);
        long после = ПОСЛЕ_ТЕСТ >= 0 ? ПОСЛЕ_ТЕСТ : ПОСЛЕ;
        if (показал != null && сейчас - показал < после) return null;
        long ждать = ЖДАТЬ_ТЕСТ >= 0 ? ЖДАТЬ_ТЕСТ : ЖДАТЬ;
        double рядом = (double) ИСКАТЬ * ИСКАТЬ;
        BlockPos лучше = null;
        double даль = Double.MAX_VALUE;
        for (var е : заметил.entrySet()) {
            BlockPos р = е.getKey();
            if (сейчас - е.getValue() < ждать || видела.containsKey(жила(видела, р)) || открыт(мир, р) == null) continue;
            if (недавно(водил, р, сейчас)) continue;
            double d = р.distSqr(ц);
            if (d > рядом) continue; // вести только к тому, что рядом с тобой сейчас
            if (d < даль) { даль = d; лучше = р; }
        }
        return лучше;
    }

    /** Видела хоть одну руду этой жилы (в 3 бл) — вся жила считается увиденной. */
    private static BlockPos жила(Map<BlockPos, Boolean> видела, BlockPos р) {
        for (BlockPos в : видела.keySet()) if (в.distSqr(р) <= 9.0) return в;
        return р;
    }

    private static boolean недавно(Map<BlockPos, Long> водил, BlockPos р, long сейчас) {
        for (var е : водил.entrySet()) if (е.getKey().distSqr(р) <= 9.0 && сейчас - е.getValue() < К_ЖИЛЕ) return true;
        return false;
    }

    /** Алмазы жилы ещё есть (в 2 бл от показанной). */
    static boolean жилаЕсть(ServerLevel мир, BlockPos куда) {
        for (BlockPos к : BlockPos.betweenClosed(куда.offset(-2, -2, -2), куда.offset(2, 2, 2))) if (алмаз(мир, к)) return true;
        return false;
    }

    static boolean шахтаОткрыта(BoryaEntity who) {
        java.util.UUID х = net.donila.friend.entity.Хозяева.хозяин(who);
        boolean[] да = {false};
        if (х != null) net.donila.friend.entity.Хозяева.дляНавыков(х, () -> да[0] = OpenSkills.шахта());
        else да[0] = OpenSkills.шахта();
        return да[0];
    }

    static boolean можно(BoryaEntity who) {
        if (who.isSleeping() || who.isInWater() || who.вОбмороке()) return false;
        Task дело = who.tasks().current();
        return дело == null || дело.rank() < 11; // перебивает дела попроще (ходить за тобой, дома, проситься в шахту)
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (who.tickCount % 40 != 17 || !(who.level() instanceof ServerLevel мир) ) return false;
        if (!шахтаОткрыта(who)) return false;
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.level() != мир || ты.isSpectator() || ты.distanceTo(who) > 24.0f) return false;
        if (!подЗемлёй(мир, ты.blockPosition()) || !подЗемлёй(мир, who.blockPosition())) return false;
        BlockPos р = следить(мир, who, ты);
        if (р == null) return false;
        if (!можно(who)) { if (who.tickCount % 400 == 17) McFriend.LOGGER.info("Боря: алмазы — пора вести к {}, но занят: {}", р.toShortString(), who.tasks().current() == null ? "-" : who.tasks().current().name()); return false; }
        this.куда = р;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.позвал = false;
        this.ждёт = false;
        this.сказалВот = false;
        this.ушлаТиков = 0;
        this.остановок = 0;
        this.шаг = Шаг.ВЕДЁТ;
        this.добыча = null;
        this.начал = who.tickCount;
        this.шагС = who.tickCount;
        this.посылка.сброс();
        this.стоять = null;
        this.высоко = false;
        if (who.level() instanceof ServerLevel мир && this.куда != null) {
            this.стоять = гдеСтоять(мир, who, this.куда);
            this.высоко = ТвояРуда.высоко(мир, this.куда);
            ВОДИЛ.computeIfAbsent(who, к -> new HashMap<>()).put(this.куда, мир.getGameTime());
        }
        McFriend.LOGGER.info("Боря: алмазы — ты не видела {} 2 минуты, веду; встану в {}{}", this.куда == null ? "-" : this.куда.toShortString(),
            this.стоять == null ? "-" : this.стоять.toShortString(), this.высоко ? "; руда высоко, с пола не достать — достану сам" : "");
    }

    private void кончить(BoryaEntity who, String почему) {
        if (!this.кончил) McFriend.LOGGER.info("Боря: алмазы — {} (остановок, пока вёл: {})", почему, this.остановок);
        this.кончил = true;
        if (who.level() instanceof ServerLevel мир) ПОКАЗАЛ.put(who, мир.getGameTime());
    }

    private void смотреть(BoryaEntity who, Vec3 куда) {
        who.getLookControl().setLookAt(куда.x, куда.y, куда.z);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        Player ты = Встречает.хозяин(who);
        if (ты == null || this.куда == null || this.стоять == null || ты.level() != мир || ты.distanceTo(who) > 32.0f) {
            this.кончить(who, "бросил вести (ты далеко или ушла)");
            return;
        }
        switch (this.шаг) {
            case ВЕДЁТ -> this.ведёт(who, мир, ты);
            case У_ЖИЛЫ -> this.уЖилы(who, мир, ты);
            case ДОСТАЁТ -> this.достаёт(who, мир, ты);
        }
    }

    private void ведёт(BoryaEntity who, ServerLevel мир, Player ты) {
        if (!алмаз(мир, this.куда)) { this.кончить(who, "руды уже нет"); return; }
        if (who.tickCount - this.начал > ВЕСТИ) { this.кончить(who, "бросил вести — долго"); return; }
        if (!this.позвал) {
            who.stop();
            this.смотреть(who, ты.getEyePosition());
            СвоиРеплики.сказать(who, ПОЙДЁМ, ты);
            this.позвал = true;
            return;
        }
        double доМеста = who.position().distanceTo(Vec3.atCenterOf(this.стоять));
        if (доМеста <= 1.5) {
            if (this.посылка.идёт(who)) who.stop();
            this.шаг = Шаг.У_ЖИЛЫ;
            this.шагС = who.tickCount;
            McFriend.LOGGER.info("Боря: алмазы — дошёл до {}, руда {}", this.стоять.toShortString(), this.куда.toShortString());
            return;
        }
        // ждёт, только если ты правда отстала; пока идёт — маршрут не трогает
        float даль = ты.distanceTo(who);
        if (this.ждёт) {
            if (даль <= ДОГНАЛА) {
                this.ждёт = false;
                McFriend.LOGGER.info("Боря: алмазы — ты догнала ({} бл), веду дальше", String.format(java.util.Locale.ROOT, "%.1f", даль));
            } else {
                this.смотреть(who, ты.getEyePosition());
                return;
            }
        } else if (даль > ОТСТАЛА) {
            this.ждёт = true;
            this.остановок++;
            if (this.посылка.идёт(who)) who.stop();
            this.посылка.сброс();
            McFriend.LOGGER.info("Боря: алмазы — ты отстала на {} бл, жду", String.format(java.util.Locale.ROOT, "%.1f", даль));
            this.смотреть(who, ты.getEyePosition());
            return;
        }
        this.посылка.к(who, this.стоять, Vec3.atCenterOf(this.стоять), 1.0);
    }

    private void уЖилы(BoryaEntity who, ServerLevel мир, Player ты) {
        Vec3 руда = Vec3.atCenterOf(this.куда);
        if (!жилаЕсть(мир, this.куда)) {
            this.кончить(who, this.сказалВот ? "ты выкопала жилу" : "руды уже нет");
            return;
        }
        boolean рядом = ты.getEyePosition().distanceTo(руда) <= 10.0 || ты.distanceTo(who) <= 4.0f || видит(мир, ты, this.куда);
        if (рядом && !this.сказалВот) {
            this.сказалВот = true;
            this.смотреть(who, руда);
            if (this.высоко && who.естьЧемСтроить() && Кирка.естьЧем(who, мир.getBlockState(this.куда)) && who.getHealth() > who.getMaxHealth() / 2.0f) {
                СвоиРеплики.сказать(who, ВЫСОКО, ты);
                McFriend.LOGGER.info("Боря: алмазы — привёл к {}, руда высоко: достаю сам", this.куда.toShortString());
                this.начатьДоставать(who, мир);
                return;
            }
            СвоиРеплики.сказать(who, ВОТ, ты);
            McFriend.LOGGER.info("Боря: алмазы — привёл к {}{}", this.куда.toShortString(), this.высоко ? " (высоко, а достать нечем — жду)" : "");
        }
        if (this.посылка.идёт(who)) who.stop();
        this.смотреть(who, who.tickCount % 100 < 70 ? руда : ты.getEyePosition());
        if (this.сказалВот && ты.position().distanceTo(руда) > УШЛА) {
            if (++this.ушлаТиков > 100) { this.кончить(who, "ты ушла от жилы"); return; }
        } else this.ушлаТиков = 0;
        if (who.tickCount - this.шагС > У_ЖИЛЫ) this.кончить(who, "ждал у жилы 3 минуты");
    }

    private void начатьДоставать(BoryaEntity who, ServerLevel мир) {
        Кирка к = who.кирка();
        if (к.жила != null) к.бросить(мир, "достаю алмазы тебе");
        ТвояРуда.разрешить(мир, this.куда);
        if (!к.начать(мир, who, this.куда)) { this.кончить(who, "не вышло взять жилу"); return; }
        this.алмазовБыло = Кирка.сколькоУНего(who, Items.DIAMOND);
        this.добыча = new Добывает();
        this.добыча.begin(who);
        this.шаг = Шаг.ДОСТАЁТ;
        this.шагС = who.tickCount;
    }

    private void достаёт(BoryaEntity who, ServerLevel мир, Player ты) {
        boolean кончилось = this.добыча == null || this.добыча.done(who);
        if (!кончилось) {
            this.добыча.tick(who);
            кончилось = this.добыча.done(who) || who.tickCount - this.шагС > ДОСТАВАТЬ;
        }
        if (!кончилось) return;
        if (this.добыча != null) this.добыча.end(who);
        this.добыча = null;
        Кирка к = who.кирка();
        if (к.жила != null) к.бросить(мир, "долго");
        int добыл = Кирка.сколькоУНего(who, Items.DIAMOND) - this.алмазовБыло;
        if (добыл > 0) {
            ItemStack взял = Toss.take(who.bag(), new ItemStack(Items.DIAMOND), добыл);
            if (!взял.isEmpty()) {
                к.отдал(Items.DIAMOND, взял.getCount());
                this.смотреть(who, ты.getEyePosition());
                Toss.подНоги((LivingEntity) who, взял, ты.position());
                СвоиРеплики.сказать(who, ДЕРЖИ, ты);
            }
        }
        this.кончить(who, "достал с потолка " + добыл + " алм." + (жилаЕсть(мир, this.куда) ? ", часть не достал" : ""));
    }

    /** Добывает вне похода к алмазам: жила алмазов под потолком (с пола не достать) — что добудет, кинет тебе. */
    private static final Map<Добывает, Integer> С_ПОТОЛКА = new WeakHashMap<>();

    public static void добычаНачата(BoryaEntity who, Добывает д) {
        if (ведёт(who) || !(who.level() instanceof ServerLevel мир)) return;
        Кирка.Жила ж = who.кирка().жила;
        if (ж == null || ж.какая != ПодЗемлёй.Руда.АЛМАЗ || who.кирка().сам()) return;
        boolean высоко = false;
        for (BlockPos б : ж.блоки) if (алмаз(мир, б) && ТвояРуда.высоко(мир, б)) { высоко = true; break; }
        if (!высоко) return;
        С_ПОТОЛКА.put(д, Кирка.сколькоУНего(who, Items.DIAMOND));
        McFriend.LOGGER.info("Боря: алмазы — беру жилу под потолком, что добуду — тебе");
    }

    public static void добычаКончена(BoryaEntity who, Добывает д) {
        Integer было = С_ПОТОЛКА.remove(д);
        if (было == null) return;
        int добыл = Кирка.сколькоУНего(who, Items.DIAMOND) - было;
        Player ты = Встречает.хозяин(who);
        if (добыл <= 0 || ты == null || ты.level() != who.level() || ты.distanceTo(who) > 24.0f) return;
        ItemStack взял = Toss.take(who.bag(), new ItemStack(Items.DIAMOND), добыл);
        if (взял.isEmpty()) return;
        who.кирка().отдал(Items.DIAMOND, взял.getCount());
        who.getLookControl().setLookAt(ты.getX(), ты.getEyeY(), ты.getZ());
        Toss.подНоги((LivingEntity) who, взял, ты.position());
        СвоиРеплики.сказать(who, ДЕРЖИ, ты);
        McFriend.LOGGER.info("Боря: алмазы — достал с потолка {} шт., кинул тебе", взял.getCount());
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.добыча != null) { this.добыча.end(who); this.добыча = null; }
        if (this.посылка.идёт(who)) who.stop();
        if (!this.кончил) this.кончить(who, "перебили");
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
