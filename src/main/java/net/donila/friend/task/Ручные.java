package net.donila.friend.task;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.entity.ЗоныИгрока;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * «Звери-друзья», этап 1: прирученные Борей. Не больше {@link #ЛИМИТ} на Борю; владелец — сам Боря, игрок — никогда.
 *
 * <p><b>Как приручён.</b> У кого есть родное приручение ({@link TamableAnimal}: в 26.3 владелец там —
 * {@code EntityReference<LivingEntity>}, им может быть любая живая сущность) — владельцем ставится Боря: родные
 * «сидеть», «за хозяином» и прочее мода считают хозяином его. Проверено по байткоду Alex's Mobs 2.3.0, Naturalist
 * 2.0.7 и Alex's Caves 1.1.3: владельца они берут через {@code getOwner()}, приведения к игроку — только после
 * {@code instanceof}. У остальных (лиса, кролик, панда, аксолотль…) — запасной вариант: моб постоянный
 * (setPersistenceRequired), Боря помнит его по UUID в данных мира и водит временной целью ({@link ЦельЗверя}).
 *
 * <p><b>Поведение</b> (каждую секунду, цель ставится заново после перезахода): по умолчанию ходят за Борей; режим
 * «живёт у дома» — держатся у дома (зона из настроек). В опасные места не идут: Боря под землёй, в бою или рядом
 * злые, у лавы, у обрыва, в воде, в чужой постройке (не деревне), в другом мире, ночью далеко от дома — ждут у
 * дома, если он есть и близко, иначе там, где остановились; опасность надолго (2 мин) — сами идут к дому.
 * Пока цель Бори работает, родное «за хозяином» мода не запускается — значит, и его телепорт к хозяину в опасное
 * место тоже. Сам Боря подтягивает отставших (32 бл или застряли) только к себе в безопасное место.
 * Атаковать не дают: цели атаки у прирученных снимаются, «злость» гасится. Не размножаются: «любовь» сбрасывается.
 * <p>Отпустить — из окна (J, вкладка «Звери»): родным — штатно снять владельца, всем — снять цель; постоянство
 * снимается, только если на звере нет бирки игрока. Умер — место освобождается, отдельная грустная реплика.
 * <p>Этап 2, в том же секундном обходе: грязь ({@link #грязь} — для купания в «СМилыми») и «ты долго стоишь рядом с
 * его ручным» ({@link #ревность} — для {@link РевнуетКЗверю}).
 */
public final class Ручные extends net.donila.friend.port.ДанныеМира {
    public static final int ЛИМИТ = 3;
    public static final int ЗА_БОРЕЙ = 0, У_ДОМА = 1;
    private static final String ФАЙЛ = "mcfriend_ruchnye";
    private static final net.donila.friend.port.ДанныеМира.Фабрика<Ручные> ТИП =
        new net.donila.friend.port.ДанныеМира.Фабрика<>(Ручные::new, Ручные::загрузить, null);

    /** тест */
    public static volatile String ПОСЛЕДНЕЕ = "";
    public static volatile int ПРИРУЧИЛ, ОТПУСТИЛ, УМЕРЛО, ЖДУТ, ДОГНАЛИ, ТЕЛЕПОРТ, ИСПАЧКАЛСЯ, ОТМЫЛСЯ;
    /** подробный журнал опасности и проводов (для стенда; в игре выключен) */
    public static volatile boolean ОТЛАДКА = false;

    static final class Ручной {
        String вид = "";
        boolean родное;
        /** проводил домой на ночь/грозу — сидят дома до утра */
        boolean дома;
        /** этап 2: испачкался (болото, грязь, дождь) — Боря искупает; откуда грязь */
        boolean грязный;
        String грязьОт = "";
        /** не сохраняется: секунд под дождём, в воде; сколько ты стоишь рядом с ним без Бори; ревновал за этот раз */
        int подДождём, вВоде, тыРядом;
        boolean ревновал;
    }

    final Map<String, Map<UUID, Ручной>> все = new HashMap<>();
    final Map<String, Integer> режим = new HashMap<>();
    /** «Отведи зверей домой» днём: по ключу хозяина — номер дня; в этот день звери дома и до утра не выходят (не сохраняется) */
    static final Map<String, Long> ПО_КНОПКЕ = new HashMap<>();
    /** отпустить, когда загрузится (кнопку нажали, а зверь в незагруженном куске) */
    final Set<UUID> отпустить = new HashSet<>();

    private Ручные() {
    }

    private static Ручные загрузить(CompoundTag тег, HolderLookup.Provider реестры) {
        Ручные р = new Ручные();
        CompoundTag все = тег.getCompoundOrEmpty("все");
        for (String кто : все.keySet()) {
            CompoundTag его = все.getCompoundOrEmpty(кто);
            Map<UUID, Ручной> м = new LinkedHashMap<>();
            for (String ключ : его.keySet()) {
                try {
                    CompoundTag т = его.getCompoundOrEmpty(ключ);
                    Ручной ч = new Ручной();
                    ч.вид = т.getStringOr("вид", "");
                    ч.родное = т.getBooleanOr("родное", false);
                    ч.дома = т.getBooleanOr("дома", false);
                    ч.грязный = т.getBooleanOr("грязный", false);
                    ч.грязьОт = т.getStringOr("грязьОт", "");
                    м.put(UUID.fromString(ключ), ч);
                } catch (IllegalArgumentException ignored) {
                }
            }
            р.все.put(кто, м);
        }
        CompoundTag реж = тег.getCompoundOrEmpty("режим");
        for (String кто : реж.keySet()) р.режим.put(кто, реж.getIntOr(кто, ЗА_БОРЕЙ));
        for (String u : тег.getCompoundOrEmpty("отпустить").keySet()) {
            try { р.отпустить.add(UUID.fromString(u)); } catch (IllegalArgumentException ignored) { }
        }
        return р;
    }

    @Override
    public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
        CompoundTag все = new CompoundTag();
        this.все.forEach((кто, м) -> {
            CompoundTag его = new CompoundTag();
            м.forEach((u, ч) -> {
                CompoundTag т = new CompoundTag();
                т.putString("вид", ч.вид);
                т.putBoolean("родное", ч.родное);
                т.putBoolean("дома", ч.дома);
                т.putBoolean("грязный", ч.грязный);
                т.putString("грязьОт", ч.грязьОт);
                его.put(u.toString(), т);
            });
            все.put(кто, его);
        });
        тег.put("все", все);
        CompoundTag реж = new CompoundTag();
        this.режим.forEach(реж::putInt);
        тег.put("режим", реж);
        CompoundTag о = new CompoundTag();
        for (UUID u : this.отпустить) о.putBoolean(u.toString(), true);
        тег.put("отпустить", о);
        return тег;
    }

    public static Ручные память(MinecraftServer сервер) {
        return net.donila.friend.port.ДанныеМира.данные(сервер.overworld(), ТИП, ФАЙЛ);
    }

    static Ручные память(BoryaEntity б) {
        return б.level() instanceof ServerLevel мир ? память(мир.getServer()) : null;
    }

    Map<UUID, Ручной> мои(String ключ) {
        return this.все.computeIfAbsent(ключ, к -> new LinkedHashMap<>());
    }

    int режим(String ключ) {
        return this.режим.getOrDefault(ключ, ЗА_БОРЕЙ);
    }

    /** чей ручной (ключ хозяина Бори) или null */
    String чей(UUID u) {
        for (Map.Entry<String, Map<UUID, Ручной>> е : this.все.entrySet()) if (е.getValue().containsKey(u)) return е.getKey();
        return null;
    }

    static boolean ручной(BoryaEntity б, Mob м) {
        Ручные р = память(б);
        return р != null && р.мои(ЗвериДрузья.ключ(б)).containsKey(м.getUUID());
    }

    static int сколько(BoryaEntity б) {
        Ручные р = память(б);
        return р == null ? 0 : р.мои(ЗвериДрузья.ключ(б)).size();
    }

    // ---------- приручить / отпустить ----------

    /** null — приручил; иначе почему нет: «лимит», «чужой» */
    static String приручить(BoryaEntity б, Mob м) {
        if (!(б.level() instanceof ServerLevel мир)) return "не сервер";
        Ручные р = память(мир.getServer());
        String ключ = ЗвериДрузья.ключ(б);
        Map<UUID, Ручной> мои = р.мои(ключ);
        if (мои.containsKey(м.getUUID())) return null;
        if (мои.size() >= ЛИМИТ) return "лимит";
        if (р.чей(м.getUUID()) != null) return "чужой";
        boolean родное = false;
        if (м instanceof TamableAnimal т) {
            if (т.isTame() || т.getOwnerReference() != null) return "чужой";
            т.setTame(true, true);
            т.setOwner(б);
            т.setOrderedToSit(false);
            т.setInSittingPose(false);
            мир.broadcastEntityEvent(т, (byte) 7);  // сердечки приручения
            родное = true;
        }
        м.setTarget(null);
        м.getNavigation().stop();
        м.setPersistenceRequired();
        Ручной ч = new Ручной();
        ч.вид = МилыеЗвери.id(м);
        ч.родное = родное;
        мои.put(м.getUUID(), ч);
        р.отпустить.remove(м.getUUID());
        р.setDirty();
        безАтаки(м);
        ПРИРУЧИЛ++;
        ПОСЛЕДНЕЕ = "приручил " + ЗвериДрузья.память(мир.getServer()).имя(м.getUUID()) + (родное ? " (родное, владелец — Боря)" : " (запасной вариант)");
        McFriend.LOGGER.info("Боря: звери — приручил {} ({}), {}, теперь {} из {}", ЗвериДрузья.память(мир.getServer()).имя(м.getUUID()), МилыеЗвери.вид(м),
            родное ? "родное приручение, владелец — Боря" : "запасной вариант: постоянный, ходит по цели Бори", мои.size(), ЛИМИТ);
        return null;
    }

    /** Отпустить. Зверь не загружен — отпустит, когда загрузится. */
    static boolean отпустить(MinecraftServer сервер, String ключ, UUID u) {
        Ручные р = память(сервер);
        Ручной ч = р.мои(ключ).remove(u);
        if (ч == null) return false;
        Mob м = null;
        for (ServerLevel мир : сервер.getAllLevels()) if (мир.getEntity(u) instanceof Mob н) м = н;
        if (м != null) отпустить(сервер, м); else р.отпустить.add(u);
        р.setDirty();
        ОТПУСТИЛ++;
        ПОСЛЕДНЕЕ = "отпустил " + ЗвериДрузья.память(сервер).имя(u);
        McFriend.LOGGER.info("Боря: звери — отпустил {} {}", ЗвериДрузья.память(сервер).имя(u), м == null ? "(не загружен — отпущу, когда загрузится)" : "");
        return true;
    }

    private static void отпустить(MinecraftServer сервер, Mob м) {
        ЦельЗверя.снять(м);
        if (м instanceof TamableAnimal т && т.getOwnerReference() != null && !(т.getOwner() instanceof net.minecraft.world.entity.player.Player)) {
            т.setOrderedToSit(false);
            т.setInSittingPose(false);
            т.setOwnerReference(null);
            т.setTame(false, true);
        }
        boolean биркаИгрока = м.hasCustomName() && !ЗвериДрузья.память(сервер).нашаБирка(м.getUUID());
        if (!биркаИгрока) постоянство(м, false);
    }

    /** Снять постоянство: штатного «снять» у Mob нет, только поле — через отражение (имена в 26.3 не обфусцированы). */
    private static void постоянство(Mob м, boolean надо) {
        try {
            Field ф = Mob.class.getDeclaredField("persistenceRequired");
            ф.setAccessible(true);
            ф.setBoolean(м, надо);
        } catch (ReflectiveOperationException | RuntimeException e) {
            McFriend.LOGGER.info("Боря: звери — постоянство не снять: {}", e.toString());
        }
    }

    /** Прирученные не атакуют: снять цели атаки (вернутся после перезахода, если зверя отпустят). */
    private static void безАтаки(Mob м) {
        try {
            Field ф = Mob.class.getDeclaredField("targetSelector");
            ф.setAccessible(true);
            ((GoalSelector) ф.get(м)).removeAllGoals(ц -> true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            McFriend.LOGGER.info("Боря: звери — цели атаки не снять: {} (гашу цель каждый тик)", e.toString());
        }
        м.setTarget(null);
    }

    static void погиб(LivingEntity кто, net.minecraft.world.damagesource.DamageSource откуда) {
        if (!(кто.level() instanceof ServerLevel мир) || !(кто instanceof Mob)) return;
        Ручные р = память(мир.getServer());
        String ключ = р.чей(кто.getUUID());
        if (ключ == null) return;
        р.мои(ключ).remove(кто.getUUID());
        р.setDirty();
        УМЕРЛО++;
        String имя = ЗвериДрузья.память(мир.getServer()).имя(кто.getUUID());
        ПОСЛЕДНЕЕ = "умер ручной " + имя;
        McFriend.LOGGER.info("Боря: звери — умер мой {} — место освободилось ({}{}, в {})", имя, откуда == null ? "?" : откуда.getMsgId(),
            откуда == null || откуда.getEntity() == null ? "" : ", от " + откуда.getEntity().getName().getString(), кто.blockPosition().toShortString());
        for (BoryaEntity б : мир.getEntitiesOfClass(BoryaEntity.class, кто.getBoundingBox().inflate(64.0), b -> ключ.equals(ЗвериДрузья.ключ(b))))
            ЗвериДрузья.сказать(б, "cute_tame_died", "ручные", Map.of("кличка", имя));
    }

    // ---------- опасность ----------

    /** Почему Боре сейчас опасно (для зверей), или null. */
    static String опасно(BoryaEntity б) {
        if (!(б.level() instanceof ServerLevel мир)) return "нет мира";
        if (мир.dimension() != Level.OVERWORLD) return "другой мир";
        Task т = б.tasks().current();
        if (т instanceof Fight || т instanceof Foe || т instanceof Прикрывает || т instanceof Воюет || б.враги().рядом(б, 16.0) || б.враги().настороже()) return "бой";
        BlockPos п = б.blockPosition();
        // в своём доме подвал, лестница вниз и сам дом — не опасность (грибной дом в её мире: сундуки в подвале на 58,
        // Боря спускался — звери вставали «ждать», и проводы на ночь не начинались)
        boolean дома = ЗоныИгрока.вДоме(б, п, 1);
        if (б.свояШахта().вПоходе() || !дома && Where.подЗемлёй(мир, п)) return "под землёй";
        if (б.isInWater() || б.isInLava()) return "вода";
        for (BlockPos q : BlockPos.betweenClosed(п.offset(-4, -2, -4), п.offset(4, 1, 4)))
            if (мир.getFluidState(q).is(FluidTags.LAVA)) return "лава";
        if (дома) return null;
        int[][] стороны = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {-2, -2}, {2, -2}, {-2, 2}};
        for (int[] с : стороны) {
            BlockPos к = п.offset(с[0], -1, с[1]);
            boolean пусто = true;
            for (int dy = 0; dy < 5 && пусто; dy++) if (!мир.getBlockState(к.below(dy)).getCollisionShape(мир, к.below(dy)).isEmpty() || !мир.getFluidState(к.below(dy)).isEmpty()) пусто = false;
            if (пусто) return "обрыв";
        }
        if (мир.structureManager().getStructureWithPieceAt(п, h -> !h.is(StructureTags.VILLAGE)).isValid()) return "чужая постройка";
        BlockPos дом = ВедётДомой.гдеДом(б);
        if (Sleep.ночь(мир) && дом != null && Math.sqrt(дом.distSqr(п)) > 48.0) return "ночь, далеко от дома";
        return null;
    }

    // ---------- каждую секунду ----------

    static final class НаБоре {
        String опасно;
        long опасноС, спокойноС;
        final Map<UUID, Vec3> ждутГде = new HashMap<>();
        boolean сказалЖди;
        /** сказал «бежим», пока Боря убегает от злых с ручными */
        boolean сказалБежим;
        final List<Mob> загружены = new ArrayList<>();
        /** сколько секунд ручной заперт в доме, пока Боря снаружи */
        final Map<UUID, Integer> заперт = new HashMap<>();
        /** сколько секунд маленький «дома» стоит снаружи дома (пролез в дыру) */
        final Map<UUID, Integer> сбежал = new HashMap<>();
    }

    private static final Map<UUID, НаБоре> БОРИ = new HashMap<>();

    static НаБоре на(BoryaEntity б) {
        return БОРИ.computeIfAbsent(б.getUUID(), u -> new НаБоре());
    }

    /** опасно ли сейчас — с задержкой на выход: 5 с спокойно */
    static boolean вОпасности(BoryaEntity б) {
        return на(б).опасно != null;
    }

    /** Опасность — только «бой» (враги рядом), а Боря у себя в доме и сам не дерётся: зверей лучше впустить в дом,
     *  чем держать у закрытой двери. В её грибном доме ночью у двери бродили зомби — Боря сидел внутри, звери всю ночь
     *  стояли у закрытой двери, проводы не начинались («звери и так ждут у дома»). */
    static boolean впуститьИзДома(BoryaEntity б) {
        if (!"бой".equals(на(б).опасно)) return false;
        Task т = б.tasks().current();
        if (т instanceof Fight || т instanceof Foe || т instanceof Прикрывает || т instanceof Воюет) return false;
        return ЗоныИгрока.вДоме(б, б.blockPosition(), 1);
    }

    /** точка дома на уровне пола: по Боре — {дом, когда считали, точка}; пересчёт раз в минуту или когда дом сменился */
    private static final Map<UUID, Object[]> ПОЛ = new HashMap<>();

    /** Куда вести зверей «домой»: место внутри дома на уровне пола, ближе к середине. Низ коробки дома — не пол:
     *  у грибного дома в её мире низ 57, пол у двери 67 — раньше звери и Боря шли к точке под землёй. */
    static Vec3 центрДома(BoryaEntity б) {
        HomeMemory.Дом д = б.дом() == null ? null : б.дом().дом();
        if (д == null) return null;
        long т = б.level().getGameTime();
        Object[] к = ПОЛ.get(б.getUUID());
        if (к != null && к[0] == д && т - (long) к[1] < 1200L) return (Vec3) к[2];
        Vec3 v = полДома(б, д);
        ПОЛ.put(б.getUUID(), new Object[]{д, т, v});
        if (ОТЛАДКА) McFriend.LOGGER.info("Боря: звери [отладка] пол дома: {} (низ {}, верх {})", String.format(Locale.ROOT, "%.1f,%.1f,%.1f", v.x, v.y, v.z), д.низ(), д.верх());
        return v;
    }

    private static Vec3 полДома(BoryaEntity б, HomeMemory.Дом д) {
        Level мир = б.level();
        int cx = Mth.floor(д.x()), cz = Mth.floor(д.z());
        BlockPos[] дв = ПровожаетЗверей.дверьДома(б, new BlockPos(cx, д.низ(), cz));
        int уровень;
        if (дв != null) уровень = дв[2].getY();
        else {
            // двери нет — уровень земли вокруг дома: середина высот за углами коробки
            BoundingBox к = ЗоныИгрока.коробкаДома(б);
            List<Integer> h = new ArrayList<>();
            if (к != null) for (int[] у : new int[][]{{к.minX() - 2, к.minZ() - 2}, {к.maxX() + 2, к.minZ() - 2}, {к.minX() - 2, к.maxZ() + 2}, {к.maxX() + 2, к.maxZ() + 2}})
                h.add(мир.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, у[0], у[1]));
            Collections.sort(h);
            уровень = h.isEmpty() ? д.низ() : (h.get((h.size() - 1) / 2) + h.get(h.size() / 2)) / 2;
        }
        уровень = Math.max(д.низ(), Math.min(д.верх(), уровень));
        for (int r = 0; r <= 6; r++) for (int dy : new int[]{0, 1, -1, 2, -2}) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
            BlockPos п = new BlockPos(cx + dx, уровень + dy, cz + dz);
            if (стоять(мир, п) && ЗоныИгрока.вДоме(б, п, 0)) return Vec3.atBottomCenterOf(п);
        }
        if (дв != null) return Vec3.atBottomCenterOf(дв[2]);
        return new Vec3(д.x(), уровень, д.z());
    }

    /** можно стоять: снизу опора, сам блок и над ним пусто, не в жидкости */
    static boolean стоять(Level мир, BlockPos п) {
        // низкий блок в клетке (ковёр, нижняя плита, снег) — сам опора: у двери грибного дома мшистый ковёр, вход отбраковывался
        net.minecraft.world.phys.shapes.VoxelShape сам = мир.getBlockState(п).getCollisionShape(мир, п);
        boolean низкий = !сам.isEmpty() && сам.max(net.minecraft.core.Direction.Axis.Y) <= 0.5;
        boolean опора = низкий || !мир.getBlockState(п.below()).getCollisionShape(мир, п.below()).isEmpty();
        return опора && (сам.isEmpty() || низкий) && мир.getBlockState(п.above()).getCollisionShape(мир, п.above()).isEmpty() && мир.getFluidState(п).isEmpty();
    }

    static boolean вДоме(BoryaEntity б, Mob м) {
        return ЗоныИгрока.вДоме(б, м.blockPosition(), 0);
    }

    /** крупный — в дверь в один блок не пролезет: в дом не заводить (к дому/в загон-ферму) */
    static boolean крупный(Mob м) {
        return м.getBbWidth() > 0.8F || м.getBbHeight() > 1.9F;  // открытая дверь оставляет ~0.81 бл
    }

    /** куда «домой» этому зверю: в дом; крупному — в загон-ферму из настроек, если есть, иначе к дому */
    static Vec3 домДля(BoryaEntity б, Mob м) {
        Vec3 дом = центрДома(б);
        if (дом == null || !крупный(м)) return дом;
        List<BoundingBox> фермы = ЗоныИгрока.фермы(б);
        if (!фермы.isEmpty()) {
            BoundingBox ф = фермы.get(0);
            return new Vec3((ф.minX() + ф.maxX()) / 2.0 + 0.5, ф.minY(), (ф.minZ() + ф.maxZ()) / 2.0 + 0.5);
        }
        return дом;
    }

    /** где ждать в опасности зверю снаружи: у двери дома, с улицы. Точка на полу дома при закрытой двери недостижима —
     *  в её грибном доме звери шли к ней в обход и всю ночь стояли за задней стеной (30,68,319), откуда Боря изнутри
     *  их не впустит; крупному и тому, кто уже в доме, — как раньше */
    static Vec3 ждатьУДома(BoryaEntity б, Mob м, Vec3 дом) {
        if (дом == null || крупный(м) || вДоме(б, м)) return дом;
        BlockPos[] дв = ПровожаетЗверей.дверьДома(б, BlockPos.containing(дом));
        return дв == null ? дом : Vec3.atBottomCenterOf(дв[1]);
    }

    static List<Mob> загружены(BoryaEntity б) {
        return на(б).загружены;
    }

    static void секунда(BoryaEntity б, MinecraftServer сервер) {
        Ручные р = память(сервер);
        String ключ = ЗвериДрузья.ключ(б);
        Map<UUID, Ручной> мои = р.все.get(ключ);
        НаБоре н = на(б);
        н.загружены.clear();
        if (ОТЛАДКА) McFriend.LOGGER.info("Боря: звери [отладка] секунда — Боря {} в {}, ключ {}, моих {}, опасно() «{}», было «{}»", б.getUUID(), б.blockPosition().toShortString(), ключ, мои == null ? 0 : мои.size(), опасно(б), н.опасно);
        if (мои == null || мои.isEmpty()) return;
        long т = б.level().getGameTime();
        ЗвериДрузья д = ЗвериДрузья.память(сервер);

        // опасность: вход сразу, выход — через 5 с спокойно
        String сейчас = опасно(б);
        boolean было = н.опасно != null;
        if (сейчас != null) {
            if (!было) {
                н.опасноС = т;
                н.ждутГде.clear();
                McFriend.LOGGER.info("Боря: звери — опасно ({}), мои ждут", сейчас);
                ЖДУТ++;
                ПОСЛЕДНЕЕ = "ждут: " + сейчас;
            }
            н.опасно = сейчас;
            н.спокойноС = т;
        } else if (было && т - н.спокойноС >= 100L) {
            н.опасно = null;
            н.сказалБежим = false;
            McFriend.LOGGER.info("Боря: звери — снова спокойно, мои догоняют");
        }
        boolean опасно = н.опасно != null;
        // Боря убегает/прячется от злых (Foe) — ручные бегут с ним, а не ждут на месте: в её мире с мечом против трёх зомби
        // Боря убежал к тебе, а звери «ждали» у двери — зомби убили всех троих
        boolean бежим = "бой".equals(н.опасно) && б.tasks().current() instanceof Foe;

        // «утро» — только день до заката: проводы считают ночью уже с 12000, а Sleep.ночь — с 12542; в этом окне звери,
        // только что заведённые домой, сразу выходили, и Боря водил их по кругу (её мир, вечер)
        long часы = ((ServerLevel) б.level()).getOverworldClockTime() % 24000L;
        Long поКнопке = ПО_КНОПКЕ.get(ЗвериДрузья.ключ(б));
        long день = ((ServerLevel) б.level()).getOverworldClockTime() / 24000L;
        // днём по кнопке отвели домой — сидят до следующего утра, а не выходят тут же (днём «утро» уже наступило)
        boolean утро = часы < 12000L && !Sleep.ночь((ServerLevel) б.level()) && !б.level().isRaining() && (поКнопке == null || день > поКнопке);
        List<String> ждут = new ArrayList<>(), идут = new ArrayList<>(), бегут = new ArrayList<>(), вышли = new ArrayList<>();
        int режим = р.режим(ключ);
        for (Map.Entry<UUID, Ручной> е : мои.entrySet()) {
            Entity e = сервер.overworld().getEntityInAnyDimension(е.getKey());
            if (!(e instanceof Mob м) || !м.isAlive()) continue;
            н.загружены.add(м);
            Ручной ч = е.getValue();
            грязь(м, ч, р, д);
            ревность(б, м, ч);
            if (!м.isPersistenceRequired()) м.setPersistenceRequired();
            if (м instanceof TamableAnimal та && !та.isOwnedBy(б) && та.getOwnerReference() == null) { та.setTame(true, false); та.setOwner(б); }
            if (м instanceof net.minecraft.world.entity.animal.Animal а && а.isInLove()) а.resetLove();
            ЦельЗверя ц = ЦельЗверя.у(м);
            if (ц.база() == null) безАтаки(м);  // новая цель (после перезахода/загрузки) — цели атаки вернулись, снять снова
            if (ч.дома && утро) { ч.дома = false; р.setDirty(); вышли.add(д.имя(м.getUUID())); }
            Vec3 дом = домДля(б, м);
            boolean тотЖеМир = м.level() == б.level();
            // база всегда держит MOVE: пока она есть, родные «за хозяином» мода (и их телепорт к Боре) не запускаются
            if (ч.дома && дом != null) {
                ц.база(ЦельЗверя.Задание.гулять(дом, крупный(м) ? 4.0 : 2.0));
                // дыра в стене: в её грибном доме у дверей ступенька, люк и ступенька сверху — щель 0.8 бл, лиса, кролик и ёж
                // пролезали наружу при закрытой двери и всю ночь бродили у монстров. Маленький «дома» снаружи 3 с подряд — на пол дома
                boolean снаружи = тотЖеМир && !крупный(м) && !вДоме(б, м) && м.position().distanceTo(дом) <= 48.0;
                int с = снаружи ? н.сбежал.merge(м.getUUID(), 1, Integer::sum) : 0;
                if (!снаружи) н.сбежал.remove(м.getUUID());
                if (с >= 3) {
                    н.сбежал.remove(м.getUUID());
                    м.snapTo(дом.x, дом.y, дом.z, м.getYRot(), м.getXRot());
                    м.getNavigation().stop();
                    ТЕЛЕПОРТ++;
                    McFriend.LOGGER.info("Боря: звери — {} «дома», но вылез наружу ({}), вернул на пол дома", д.имя(м.getUUID()), м.blockPosition().toShortString());
                }
                continue;
            }
            if (режим == У_ДОМА && дом != null) {
                ц.база(ЦельЗверя.Задание.гулять(дом, 8.0));
                continue;
            }
            if (бежим && тотЖеМир) {
                ц.база(ЦельЗверя.Задание.рядом(б, 2.0, 1.3));
                бегут.add(д.имя(м.getUUID()));
                if (м.distanceTo(б) > 24.0 && подтянутьВБою(б, м)) ТЕЛЕПОРТ++;
                continue;
            }
            if (опасно || !тотЖеМир) {
                Vec3 где = н.ждутГде.computeIfAbsent(м.getUUID(), u -> {
                    if (дом != null && м.position().distanceTo(дом) <= 64.0) return ждатьУДома(б, м, дом);
                    return м.position();
                });
                // опасность началась, когда зверь был в доме (ждать — на полу), а потом он вылез (дыра у двери) — ждать у двери с улицы
                if (дом != null && где.distanceTo(дом) < 0.5 && !крупный(м) && тотЖеМир && !вДоме(б, м)) {
                    где = ждатьУДома(б, м, дом);
                    н.ждутГде.put(м.getUUID(), где);
                }
                if (дом != null && т - н.опасноС > 2400L && м.position().distanceTo(дом) <= 128.0 && где.distanceTo(дом) > 16.0) {
                    где = ждатьУДома(б, м, дом);
                    н.ждутГде.put(м.getUUID(), где);
                }
                ц.база(ЦельЗверя.Задание.к(где, 2.5, true));
                if (тотЖеМир && м.distanceTo(б) <= 16.0) ждут.add(д.имя(м.getUUID()));
                continue;
            }
            // за Борей
            if (было && !опасно && тотЖеМир) идут.add(д.имя(м.getUUID()));
            ц.база(ЦельЗверя.Задание.рядом(б, 3.0, 1.15));
            double даль = м.distanceTo(б);
            // утром Боря вышел, дверь за ним закрылась — зверь остался в доме: через 5 с выходит следом (к Боре)
            // ближе 6 бл — если Борю не видно: он снаружи у стены (у сундука, за блоками) в 3–4 бл, а звери за стеной и
            // закрытой дверью — с одним порогом 6 бл их не выпускали всё утро (её мир, Ю1). Не во время проводов: там Боря
            // выходит к отставшему, а заведённые уже внутри — их выдёргивало наружу
            boolean заперт = тотЖеМир && вДоме(б, м) && !ЗоныИгрока.вДоме(б, б.blockPosition(), 1)
                && !(б.tasks().current() instanceof ПровожаетЗверей) && (даль > 6.0 || !м.hasLineOfSight(б));
            int сек = заперт ? н.заперт.merge(м.getUUID(), 1, Integer::sum) : 0;
            if (!заперт) н.заперт.remove(м.getUUID());
            if (сек >= 5) {
                н.заперт.remove(м.getUUID());
                if (подтянуть(б, м)) { ц.застрял = 0; ТЕЛЕПОРТ++; McFriend.LOGGER.info("Боря: звери — {} остался в доме за закрытой дверью, вышел следом", д.имя(м.getUUID()));
                    if (ЗвериДрузья.спокоен(б)) ЗвериДрузья.сказать(б, "cute_tame_locked", "ручные", Map.of("кличка", д.имя(м.getUUID()))); }
                continue;
            }
            if (даль > 32.0 || ц.застрял >= 200 && даль > 10.0) {
                if (подтянуть(б, м)) {
                    ц.застрял = 0;
                    ТЕЛЕПОРТ++;
                }
            }
        }
        boolean ктоДома = false;
        for (Ручной ч : мои.values()) ктоДома |= ч.дома;
        if (ктоДома && б.level() instanceof ServerLevel мир2) ПровожаетЗверей.дверьНаЗамке(б, мир2);
        if (!бегут.isEmpty() && !н.сказалБежим) {
            н.сказалБежим = true;
            ЗвериДрузья.сказать(б, "cute_tame_run", "ручные", Map.of("кличка", String.join(", ", бегут)));
        }
        if (!вышли.isEmpty() && ЗвериДрузья.спокоен(б))
            ЗвериДрузья.сказать(б, "cute_tame_morning", "ручные", Map.of("кличка", String.join(", ", вышли)));
        if (!ждут.isEmpty() && !н.сказалЖди) {
            н.сказалЖди = true;
            ЗвериДрузья.сказать(б, "cute_tame_wait", "ручные", Map.of("кличка", String.join(", ", ждут)));
        }
        if (!опасно && н.сказалЖди && !идут.isEmpty()) {
            н.сказалЖди = false;
            ДОГНАЛИ++;
            ПОСЛЕДНЕЕ = "пойдём: " + String.join(", ", идут);
            ЗвериДрузья.сказать(б, "cute_tame_go", "ручные", Map.of("кличка", String.join(", ", идут)));
        }
        if (!опасно && идут.isEmpty() && ждут.isEmpty()) н.сказалЖди = false;
    }

    // ---------- этап 2: грязь и ревность ----------

    /** купать можно: не водный и не «не плавает» */
    static boolean купать(Mob м) {
        return !МилыеЗвери.есть(м, МилыеЗвери.ВОДНЫЙ) && !МилыеЗвери.есть(м, МилыеЗвери.НЕ_ПЛАВАЕТ);
    }

    static Ручной ручнойУ(BoryaEntity б, Mob м) {
        Ручные р = память(б);
        return р == null ? null : р.мои(ЗвериДрузья.ключ(б)).get(м.getUUID());
    }

    /** грязный ручной этого Бори, которого можно купать */
    static boolean грязный(BoryaEntity б, Mob м) {
        Ручной ч = ручнойУ(б, м);
        return ч != null && ч.грязный && купать(м);
    }

    static String грязьОт(BoryaEntity б, Mob м) {
        Ручной ч = ручнойУ(б, м);
        return ч == null ? "" : ч.грязьОт;
    }

    /** Боря искупал */
    static void помыт(BoryaEntity б, Mob м) {
        Ручной ч = ручнойУ(б, м);
        if (ч == null) return;
        ОТМЫЛСЯ++;  // считается, даже если за купание он «сам поплавал» и уже чистый
        ч.грязный = false;
        ч.грязьОт = "";
        ч.подДождём = 0;
        память(б).setDirty();
    }

    /** Раз в секунду: испачкался ли (грязь под лапами, болото, 30 с под дождём); сам поплавал 3 с — чистый.
     *  Грязного видно: раз в 8 с с него сыплется грязь. Водных и «не плавает» не пачкаем — их не купают. */
    static void грязь(Mob м, Ручной ч, Ручные р, ЗвериДрузья д) {
        if (!купать(м) || !(м.level() instanceof ServerLevel мир)) return;
        BlockPos п = м.blockPosition();
        if (м.isInWater()) {
            ч.подДождём = 0;
            if (++ч.вВоде >= 3 && ч.грязный) {
                ч.грязный = false;
                ч.грязьОт = "";
                р.setDirty();
                McFriend.LOGGER.info("Боря: звери — {} сам поплавал, чистый", д.имя(м.getUUID()));
            }
            return;
        }
        ч.вВоде = 0;
        String от = null;
        if (мир.getBlockState(п.below()).is(net.minecraft.world.level.block.Blocks.MUD) || мир.getBlockState(п).is(net.minecraft.world.level.block.Blocks.MUD)) {
            от = "грязь";
        } else if (м.onGround() && (мир.getBiome(п).is(net.minecraft.world.level.biome.Biomes.SWAMP) || мир.getBiome(п).is(net.minecraft.world.level.biome.Biomes.MANGROVE_SWAMP))) {
            от = "болото";
        } else if (мир.isRainingAt(п) || мир.isRainingAt(п.above())) {
            if (++ч.подДождём >= 30) от = "дождь";
        } else {
            ч.подДождём = Math.max(0, ч.подДождём - 1);
        }
        if (от != null && !ч.грязный) {
            ч.грязный = true;
            ч.грязьОт = от;
            р.setDirty();
            ИСПАЧКАЛСЯ++;
            McFriend.LOGGER.info("Боря: звери — {} испачкался ({})", д.имя(м.getUUID()), от);
        }
        if (ч.грязный && мир.getGameTime() % 160L < 20L)
            мир.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.FALLING_DUST, net.minecraft.world.level.block.Blocks.MUD.defaultBlockState()),
                м.getX(), м.getY() + м.getBbHeight() * 0.5, м.getZ(), 4, м.getBbWidth() * 0.4, м.getBbHeight() * 0.3, м.getBbWidth() * 0.4, 0.0);
    }

    /** Раз в секунду: ты стоишь вплотную к его ручному (2 бл), а сам Боря в стороне (дальше 4 бл, но не дальше 16) —
     *  20 с подряд — повод ревновать. Ещё раз — только когда отойдёшь от зверя дальше 5 бл. */
    static void ревность(BoryaEntity б, Mob м, Ручной ч) {
        net.minecraft.world.entity.player.Player ты = Встречает.хозяин(б);
        if (ты == null || ты.level() != м.level() || м.level() != б.level() || б.distanceTo(м) > 16.0) { ч.тыРядом = 0; return; }
        double даль = ты.distanceTo(м);
        if (даль <= 2.0 && ты.distanceTo(б) > 4.0) {
            if (++ч.тыРядом >= 20 && !ч.ревновал) {
                ч.ревновал = true;
                РевнуетКЗверю.повод(б, м, "рядом");
            }
        } else if (даль > 5.0) {
            ч.тыРядом = 0;
            ч.ревновал = false;
        } else if (даль > 2.0) {
            ч.тыРядом = 0;
        }
    }

    /** Подтянуть отставшего к Боре — только когда Боре безопасно и он на твёрдом месте. */
    static boolean подтянуть(BoryaEntity б, Mob м) {
        if (вОпасности(б) || опасно(б) != null) return false;
        return подтянутьВБою(б, м);
    }

    /** то же без проверки опасности — когда Боря убегает от злых и зверь отстал далеко */
    static boolean подтянутьВБою(BoryaEntity б, Mob м) {
        if (!б.onGround() || !(б.level() instanceof ServerLevel мир)) return false;
        BlockPos п = б.blockPosition();
        for (int r = 1; r <= 3; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos к = п.offset(dx, dy, dz);
                    if (мир.getBlockState(к.below()).getCollisionShape(мир, к.below()).isEmpty()) continue;
                    AABB коробка = м.getType().getDimensions().makeBoundingBox(к.getX() + 0.5, к.getY(), к.getZ() + 0.5);
                    if (!мир.noCollision(м, коробка) || мир.containsAnyLiquid(коробка)) continue;
                    if (м.level() != мир) return false;  // между мирами не таскаем
                    м.snapTo(к.getX() + 0.5, к.getY(), к.getZ() + 0.5, м.getYRot(), м.getXRot());
                    м.getNavigation().stop();
                    мир.sendParticles(ParticleTypes.POOF, м.getX(), м.getY() + 0.3, м.getZ(), 6, 0.2, 0.2, 0.2, 0.01);
                    McFriend.LOGGER.info("Боря: звери — подтянул {} к себе ({})", ЗвериДрузья.память(мир.getServer()).имя(м.getUUID()), к.toShortString());
                    return true;
                }
            }
        }
        return false;
    }

    /** Зверь загрузился (кусок, перезаход): цель Бори — сразу, до первого тика. Иначе до ближайшей «секунды»
     *  успевает запуститься родная «за хозяином» мода и телепортировать зверя к Боре, куда бы тот ни ушёл. */
    static void загружен(Entity e, ServerLevel мир) {
        if (!(e instanceof Mob м) || мир.getServer() == null) return;
        Ручные р = память(мир.getServer());
        if (р.чей(м.getUUID()) == null) return;
        ЦельЗверя ц = ЦельЗверя.у(м);
        if (ц.база() == null) ц.база(ЦельЗверя.Задание.стоять(м.position()));  // постоит, пока «секунда» не скажет, куда
        безАтаки(м);
    }

    /** каждый тик: прирученные не дерутся и не злятся */
    static void тик(MinecraftServer сервер) {
        for (НаБоре н : БОРИ.values()) {
            for (Mob м : н.загружены) {
                if (м.isRemoved()) continue;
                if (м.getTarget() != null) м.setTarget(null);
                if (м instanceof NeutralMob нм && нм.isAngry()) нм.stopBeingAngry();
            }
        }
    }

    static void служебное(MinecraftServer сервер) {
        Ручные р = память(сервер);
        if (!р.отпустить.isEmpty()) {
            for (ServerLevel мир : сервер.getAllLevels()) {
                for (UUID u : new ArrayList<>(р.отпустить)) {
                    if (мир.getEntity(u) instanceof Mob м) {
                        отпустить(сервер, м);
                        р.отпустить.remove(u);
                        р.setDirty();
                    }
                }
            }
        }
        ЦельЗверя.подчистить();
        БОРИ.keySet().removeIf(u -> сервер.overworld().getEntityInAnyDimension(u) == null && БОРИ.get(u).загружены.isEmpty());
    }

    static String список(Map<UUID, Ручной> мои, ЗвериДрузья д) {
        List<String> и = new ArrayList<>();
        for (UUID u : мои.keySet()) и.add(д.имя(u));
        return String.join(", ", и);
    }

    static String кратко(Mob м) {
        return String.format(Locale.ROOT, "%s %.1f,%.1f,%.1f", МилыеЗвери.вид(м), м.getX(), м.getY(), м.getZ());
    }

    static BoryaEntity боря(MinecraftServer сервер, String ключ) {
        try {
            return Хозяева.свойБоря(сервер.getPlayerList().getPlayer(UUID.fromString(ключ)), -1);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
