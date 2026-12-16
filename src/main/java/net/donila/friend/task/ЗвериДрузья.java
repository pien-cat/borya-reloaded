package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.talk.Remark;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * «Звери-друзья»: память и всё, что идёт вне занятия Бори (само общение — {@link СМилыми}).
 *
 * <p>Память мира (data/mcfriend/mcfriend_zveri.dat):
 * <ul>
 *   <li>клички — по UUID моба, одна на мир (у каждого моба одно имя, кто бы из Борь его ни назвал); имя-бирку игрока
 *       Боря берёт как есть и следит, если её сменили;</li>
 *   <li>занятые имена — чтобы в мире не было двух Шуршиков (имя погибшего тоже не отдаётся);</li>
 *   <li>дружба — по хозяину Бори (как рассказы: Вспоминает.ключ): очки, объявленный уровень, когда виделись и
 *       когда общались. Уровни: знакомый (0) → приятель (12) → друг (35) → лучший друг (80). Не виделись больше
 *       игрового дня — минус 3 очка в день, но не ниже «знакомого»;</li>
 *   <li>«показывать имена над зверями» — по хозяину, по умолчанию выкл. Вкл — мобу ставится CustomName
 *       (виден при наведении); выкл — снимается, только если ставил Боря.</li>
 * </ul>
 *
 * <p>Раз в секунду для каждого Бори: кто из друзей рядом (16 бл) — «виделись»; ушёл тот, с кем общался за 5 мин,
 * а Боря стоял без дела — короткая грустная реплика и взгляд вслед; вернулся — радость. Боря ушёл сам по делу —
 * молчит. Тут же — объявление нового уровня, если не вышло сразу, имена над зверями, временная цель «за Борей»,
 * сторож от «любви» после угощения.
 * <p>События: друг погиб рядом с Борей (32 бл) — отдельная, самая грустная реплика; друга бьёт игрок — только
 * реплика («эй, не надо»), Боря игроков не бьёт никогда. Друга (с «приятеля», в 12 бл) бьёт злой — бой берёт его
 * целью ({@link #наДруга}, из Fight.кого — после тебя: ты важнее).
 * <p>Скука — {@link #скучает}, из «Вспоминает»: общая очередь с рассказами, не чаще раза в игровой день.
 * <p>Выключатели этапа 2 (по хозяину, по умолчанию вкл; вкладка «Звери»): купать, расчёсывать, ревновать.
 * Ручного защищает с любого уровня дружбы, остальных — с «приятеля».
 */
public final class ЗвериДрузья extends net.donila.friend.port.ДанныеМира {
    public static final String[] УРОВНИ = {"знакомый", "приятель", "друг", "лучший друг"};
    static final double[] ПОРОГ = {0.0, 12.0, 35.0, 80.0};
    static final long ДЕНЬ = 24000L;
    static final double УБЫЛЬ_В_ДЕНЬ = 3.0;
    static final double ВИДИТ = 16.0;
    static final double ЗАЩИТА = 12.0;
    private static final String ФАЙЛ = "mcfriend_zveri";
    private static final net.donila.friend.port.ДанныеМира.Фабрика<ЗвериДрузья> ТИП =
        new net.donila.friend.port.ДанныеМира.Фабрика<>(ЗвериДрузья::new, ЗвериДрузья::загрузить, null);
    private static boolean зарегистрировано;

    /** для проверок и журнала */
    /** последний файл реплики, который Боря взял сказать (для стенда) */
    public static volatile String СКАЗАЛ = "";
    public static volatile String ПОСЛЕДНЕЕ = "";
    public static volatile int ЗАЩИТ, СМЕРТЕЙ, УШЛИ, ВЕРНУЛИСЬ, СКУЧАЛ, УДАРИЛ_ИГРОК, ЛЮБОВЬ_СБРОШЕНА;

    static final class Кличка {
        String имя;
        String вид;
        boolean наша;

        Кличка(String имя, String вид, boolean наша) {
            this.имя = имя;
            this.вид = вид;
            this.наша = наша;
        }
    }

    static final class Друг {
        String вид = "";
        double очки;
        int объявлен;
        long виделВ;
        long общалсяВ = Long.MIN_VALUE / 2;
        long убылоВ;

        int уровень() {
            return ЗвериДрузья.уровень(this.очки);
        }
    }

    final Map<UUID, Кличка> клички = new HashMap<>();
    final Set<String> занятые = new HashSet<>();
    final Map<String, Map<UUID, Друг>> друзья = new HashMap<>();
    final Map<String, Boolean> показывать = new HashMap<>();
    final Map<String, Long> скучалДень = new HashMap<>();
    /** выключатели этапа 2 по хозяину (по умолчанию всё вкл): {@link #КУПАТЬ}, {@link #ЧЕСАТЬ}, {@link #РЕВНОВАТЬ} */
    final Map<String, Integer> выкл = new HashMap<>();
    public static final int КУПАТЬ = 1, ЧЕСАТЬ = 2, РЕВНОВАТЬ = 4;

    private ЗвериДрузья() {
    }

    static int уровень(double очки) {
        int у = 0;
        for (int i = 1; i < ПОРОГ.length; i++) if (очки >= ПОРОГ[i]) у = i;
        return у;
    }

    // ---------- память ----------

    private static ЗвериДрузья загрузить(CompoundTag тег, HolderLookup.Provider реестры) {
        ЗвериДрузья д = new ЗвериДрузья();
        CompoundTag к = тег.getCompoundOrEmpty("клички");
        for (String ключ : к.keySet()) {
            try {
                CompoundTag т = к.getCompoundOrEmpty(ключ);
                д.клички.put(UUID.fromString(ключ), new Кличка(т.getStringOr("имя", "?"), т.getStringOr("вид", ""), т.getBooleanOr("наша", false)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        д.занятые.addAll(тег.getCompoundOrEmpty("занятые").keySet());
        CompoundTag все = тег.getCompoundOrEmpty("друзья");
        for (String кто : все.keySet()) {
            CompoundTag его = все.getCompoundOrEmpty(кто);
            Map<UUID, Друг> м = new HashMap<>();
            for (String ключ : его.keySet()) {
                try {
                    CompoundTag т = его.getCompoundOrEmpty(ключ);
                    Друг ф = new Друг();
                    ф.вид = т.getStringOr("вид", "");
                    ф.очки = т.getDoubleOr("очки", 0.0);
                    ф.объявлен = т.getIntOr("объявлен", 0);
                    ф.виделВ = т.getLongOr("видел", 0L);
                    ф.общалсяВ = т.getLongOr("общался", Long.MIN_VALUE / 2);
                    ф.убылоВ = т.getLongOr("убыло", 0L);
                    м.put(UUID.fromString(ключ), ф);
                } catch (IllegalArgumentException ignored) {
                }
            }
            д.друзья.put(кто, м);
        }
        CompoundTag п = тег.getCompoundOrEmpty("показывать");
        for (String кто : п.keySet()) д.показывать.put(кто, п.getBooleanOr(кто, false));
        CompoundTag с = тег.getCompoundOrEmpty("скучал");
        for (String кто : с.keySet()) д.скучалДень.put(кто, с.getLongOr(кто, -1L));
        CompoundTag в = тег.getCompoundOrEmpty("выкл");
        for (String кто : в.keySet()) д.выкл.put(кто, в.getIntOr(кто, 0));
        return д;
    }

    @Override
    public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
        CompoundTag к = new CompoundTag();
        this.клички.forEach((u, кл) -> {
            CompoundTag т = new CompoundTag();
            т.putString("имя", кл.имя);
            т.putString("вид", кл.вид);
            т.putBoolean("наша", кл.наша);
            к.put(u.toString(), т);
        });
        тег.put("клички", к);
        CompoundTag з = new CompoundTag();
        for (String и : this.занятые) з.putBoolean(и, true);
        тег.put("занятые", з);
        CompoundTag все = new CompoundTag();
        this.друзья.forEach((кто, м) -> {
            CompoundTag его = new CompoundTag();
            м.forEach((u, ф) -> {
                CompoundTag т = new CompoundTag();
                т.putString("вид", ф.вид);
                т.putDouble("очки", ф.очки);
                т.putInt("объявлен", ф.объявлен);
                т.putLong("видел", ф.виделВ);
                т.putLong("общался", ф.общалсяВ);
                т.putLong("убыло", ф.убылоВ);
                его.put(u.toString(), т);
            });
            все.put(кто, его);
        });
        тег.put("друзья", все);
        CompoundTag п = new CompoundTag();
        this.показывать.forEach(п::putBoolean);
        тег.put("показывать", п);
        CompoundTag с = new CompoundTag();
        this.скучалДень.forEach(с::putLong);
        тег.put("скучал", с);
        CompoundTag в = new CompoundTag();
        this.выкл.forEach(в::putInt);
        тег.put("выкл", в);
        return тег;
    }

    public static ЗвериДрузья память(MinecraftServer сервер) {
        return net.donila.friend.port.ДанныеМира.данные(сервер.overworld(), ТИП, ФАЙЛ);
    }

    static ЗвериДрузья память(BoryaEntity б) {
        return б.level() instanceof ServerLevel мир ? память(мир.getServer()) : null;
    }

    static String ключ(BoryaEntity б) {
        return Вспоминает.ключ(б);
    }

    /** имя над зверем поставил Боря (не бирка игрока) */
    boolean нашаБирка(UUID u) {
        Кличка к = this.клички.get(u);
        return к != null && к.наша;
    }

    Map<UUID, Друг> мои(String ключ) {
        return this.друзья.computeIfAbsent(ключ, к -> new HashMap<>());
    }

    /** друг этого хозяина (с убылью за разлуку) или null */
    Друг друг(String ключ, UUID кто, long сейчас) {
        Map<UUID, Друг> м = this.друзья.get(ключ);
        Друг ф = м == null ? null : м.get(кто);
        if (ф != null) убыль(ф, сейчас);
        return ф;
    }

    void убыль(Друг ф, long сейчас) {
        long с = Math.max(ф.убылоВ, ф.виделВ + ДЕНЬ);
        if (сейчас <= с) return;
        double дни = (сейчас - с) / (double) ДЕНЬ;
        if (дни < 0.05) return;
        double было = ф.очки;
        ф.очки = Math.max(0.0, ф.очки - дни * УБЫЛЬ_В_ДЕНЬ);
        ф.убылоВ = сейчас;
        ф.объявлен = Math.min(ф.объявлен, ф.уровень());
        if (было != ф.очки) this.setDirty();
    }

    /** включено ли это (купать, чесать, ревновать) у хозяина этого Бори */
    static boolean вкл(BoryaEntity б, int что) {
        ЗвериДрузья д = память(б);
        return д == null || (д.выкл.getOrDefault(ключ(б), 0) & что) == 0;
    }

    boolean показывает(String ключ) {
        return this.показывать.getOrDefault(ключ, false);
    }

    String занятьИмя(String id, net.minecraft.util.RandomSource жребий) {
        String имя = МилыеЗвери.новоеИмя(id, this.занятые, жребий);
        this.занятые.add(имя.toLowerCase(Locale.ROOT));
        return имя;
    }

    /** познакомиться: кличка (бирка или новая) и запись дружбы; вернёт кличку */
    Кличка познакомиться(String ключ, Mob моб, long сейчас) {
        UUID u = моб.getUUID();
        String id = МилыеЗвери.id(моб);
        Кличка к = this.клички.get(u);
        if (к == null) {
            if (моб.hasCustomName() && моб.getCustomName() != null && !моб.getCustomName().getString().isBlank()) {
                к = new Кличка(моб.getCustomName().getString().trim(), id, false);
                this.занятые.add(к.имя.toLowerCase(Locale.ROOT));
            } else {
                к = new Кличка(this.занятьИмя(id, моб.getRandom()), id, false);
            }
            this.клички.put(u, к);
        }
        Друг ф = this.мои(ключ).get(u);
        if (ф == null) {
            ф = new Друг();
            ф.вид = id;
            ф.виделВ = сейчас;
            ф.убылоВ = сейчас;
            this.мои(ключ).put(u, ф);
        }
        this.setDirty();
        return к;
    }

    String имя(UUID кто) {
        Кличка к = this.клички.get(кто);
        return к == null ? "зверёк" : к.имя;
    }

    /** хочет ли кто-нибудь из хозяев, у кого этот зверь в друзьях, видеть имя */
    boolean хотятИмя(UUID кто) {
        for (Map.Entry<String, Map<UUID, Друг>> е : this.друзья.entrySet()) {
            if (е.getValue().containsKey(кто) && this.показывает(е.getKey())) return true;
        }
        return false;
    }

    /** имя над зверем: поставить, снять (только своё), подхватить новую бирку игрока */
    void бирка(Mob моб) {
        Кличка к = this.клички.get(моб.getUUID());
        if (к == null) return;
        String сейчасИмя = моб.hasCustomName() && моб.getCustomName() != null ? моб.getCustomName().getString() : null;
        if (сейчасИмя != null && !сейчасИмя.equals(к.имя)) {
            // игрок переименовал биркой — теперь это и есть кличка
            McFriend.LOGGER.info("Боря: звери — {} теперь {} (бирка)", к.имя, сейчасИмя);
            к.имя = сейчасИмя.trim();
            к.наша = false;
            this.занятые.add(к.имя.toLowerCase(Locale.ROOT));
            this.setDirty();
            return;
        }
        boolean хотят = this.хотятИмя(моб.getUUID());
        if (хотят && сейчасИмя == null) {
            моб.setCustomName(Component.literal(к.имя));
            к.наша = true;
            this.setDirty();
        } else if (!хотят && к.наша && сейчасИмя != null) {
            моб.setCustomName(null);
            к.наша = false;
            this.setDirty();
        }
    }

    // ---------- очки ----------

    /** Очки дружбы за общение. Новый уровень — объявить (не вышло сказать — повторит секундный обход). */
    static void очки(BoryaEntity б, Mob моб, double сколько, String за) {
        ЗвериДрузья д = память(б);
        if (д == null) return;
        long сейчас = б.level().getGameTime();
        String ключ = ключ(б);
        Друг ф = д.друг(ключ, моб.getUUID(), сейчас);
        if (ф == null) {
            д.познакомиться(ключ, моб, сейчас);
            ф = д.друг(ключ, моб.getUUID(), сейчас);
        }
        int было = ф.уровень();
        ф.очки += сколько;
        ф.общалсяВ = сейчас;
        ф.виделВ = сейчас;
        д.setDirty();
        McFriend.LOGGER.info("Боря: звери — {} ({}) +{} за {}: {} очков, {}", д.имя(моб.getUUID()), МилыеЗвери.вид(моб),
            String.format(Locale.ROOT, "%.0f", сколько), за, String.format(Locale.ROOT, "%.1f", ф.очки), УРОВНИ[ф.уровень()]);
        if (ф.уровень() > было || ф.уровень() > ф.объявлен) объявить(б, моб, ф, д);
    }

    static void объявить(BoryaEntity б, Mob моб, Друг ф, ЗвериДрузья д) {
        int у = ф.уровень();
        if (у <= ф.объявлен || у <= 0) return;
        if (сказать(б, "cute_level_" + у, null, Map.of("кличка", д.имя(моб.getUUID())))) {
            ф.объявлен = у;
            д.setDirty();
            if (б.level() instanceof ServerLevel мир)
                мир.sendParticles(ParticleTypes.HEART, моб.getX(), моб.getEyeY() + 0.4, моб.getZ(), 5, 0.4, 0.3, 0.4, 0.0);
            ПОСЛЕДНЕЕ = "уровень " + УРОВНИ[у] + " " + д.имя(моб.getUUID());
            McFriend.LOGGER.info("Боря: звери — {} теперь «{}»", д.имя(моб.getUUID()), УРОВНИ[у]);
        }
    }

    // ---------- реплики ----------

    /** Сказать реплику из assets/mcfriend/lines/<файл>.md (как в тике этого Бори: обращение, навыки — его хозяина). */
    static boolean сказать(BoryaEntity б, String файл, Object чья, Map<String, String> слова) {
        Identifier вид = McFriend.id(файл);
        СвоиРеплики.загрузить(вид);
        б.said().забыть(вид);
        String кличка = слова.get("кличка");
        if (кличка != null) {
            // род зверя: формы «{хороший|хорошая}» в файле — подставляем целиком по кличке
            Map<String, String> с = new HashMap<>(слова);
            boolean она = она(кличка);
            for (String[] ф : формы(файл)) с.put(ф[0] + "|" + ф[1], она ? ф[1] : ф[0]);
            слова = с;
        }
        boolean[] ок = {false};
        final Map<String, String> всё = слова;
        Хозяева.какВТике(б, () -> ок[0] = Remark.сказать(б, вид, чья, Set.of(), Set.of(), всё));
        if (ок[0]) { СКАЗАЛ = файл; McFriend.LOGGER.info("Боря: звери — сказал {} {}", файл, слова); }
        return ок[0];
    }

    private static final java.util.regex.Pattern ДВЕ_ФОРМЫ = java.util.regex.Pattern.compile("\\{([^{}|]+)\\|([^{}|]+)\\}");
    private static final Map<String, List<String[]>> ФОРМЫ = new HashMap<>();
    /** клички на -а/-я мужского рода и на -ь женского */
    static final Set<String> МУЖСКИЕ_НА_А = Set.of("тимоха", "дракоша");
    static final Set<String> ЖЕНСКИЕ_НА_Ь = Set.of("тень", "трель", "пыль");

    /** двухчастные формы «{он|она}» из файла реплик (трёхчастные — обращение к игроку, их не трогаем) */
    static List<String[]> формы(String файл) {
        return ФОРМЫ.computeIfAbsent(файл, ф -> {
            List<String[]> все = new ArrayList<>();
            try (java.io.InputStream in = ЗвериДрузья.class.getClassLoader().getResourceAsStream("assets/mcfriend/lines/" + ф + ".md")) {
                if (in == null) return все;
                java.util.regex.Matcher м = ДВЕ_ФОРМЫ.matcher(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                while (м.find()) все.add(new String[]{м.group(1), м.group(2)});
            } catch (java.io.IOException e) {
                McFriend.LOGGER.warn("Боря: звери — не прочёл формы {}: {}", ф, e.toString());
            }
            return все;
        });
    }

    /** род клички по окончанию (кличка «Морковка» — она, «Шуршик» — он) */
    static boolean она(String кличка) {
        String к = кличка.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+\\d+$", "");
        if (МУЖСКИЕ_НА_А.contains(к)) return false;
        if (ЖЕНСКИЕ_НА_Ь.contains(к)) return true;
        return к.endsWith("а") || к.endsWith("я");
    }

    // ---------- рантайм по Боре ----------

    static final class НаБоре {
        final Set<UUID> рядом = new HashSet<>();
        final Map<UUID, Vec3> боряГде = new HashMap<>();
        final Map<UUID, Vec3> мобГде = new HashMap<>();
        final Set<UUID> ушли = new HashSet<>();
        final Map<String, Long> откат = new HashMap<>();
        Mob обидчик;
        long искалВ = Long.MIN_VALUE / 2;
        /** за кого вступился и с кем: когда злой умрёт, а друг жив — «отбились» */
        Mob защищал;
        UUID защищалКого;
        long защищалС;
    }

    private static final Map<UUID, НаБоре> БОРИ = new HashMap<>();

    static НаБоре на(BoryaEntity б) {
        return БОРИ.computeIfAbsent(б.getUUID(), к -> new НаБоре());
    }

    static boolean можно(BoryaEntity б, String что, long сейчас) {
        return сейчас >= на(б).откат.getOrDefault(что, Long.MIN_VALUE);
    }

    static void откат(BoryaEntity б, String что, long до) {
        на(б).откат.put(что, до);
    }

    /** Боря спокоен для короткой реплики: не дерётся, не спит, не в беде, не по приказу */
    static boolean спокоен(BoryaEntity б) {
        Task дело = б.tasks().current();
        return б.isAlive() && !б.погиб() && !б.isSleeping() && !б.вОбмороке() && !б.ordered() && !(дело instanceof Fight) && !(дело instanceof Foe)
            && !(дело instanceof Fear) && !(дело instanceof Hide) && !б.bubble().говорит();
    }

    /** Раз в секунду для Бори. */
    static void секунда(BoryaEntity б) {
        if (!(б.level() instanceof ServerLevel мир)) return;
        ЗвериДрузья д = память(мир.getServer());
        String ключ = ключ(б);
        Map<UUID, Друг> мои = д.друзья.get(ключ);
        if (мои == null || мои.isEmpty()) return;
        long сейчас = мир.getGameTime();
        НаБоре н = на(б);
        if (н.защищал != null) отбились(б, мир, д, н, сейчас);
        for (Map.Entry<UUID, Друг> е : List.copyOf(мои.entrySet())) {
            UUID u = е.getKey();
            Друг ф = е.getValue();
            д.убыль(ф, сейчас);
            Entity кто = мир.getEntity(u);
            if (!(кто instanceof Mob моб) || !моб.isAlive()) {
                н.рядом.remove(u);
                continue;
            }
            double даль = моб.distanceTo(б);
            if (даль <= 48.0) д.бирка(моб);
            if (даль <= ВИДИТ) {
                if (н.ушли.remove(u) && спокоен(б) && сейчас - ф.общалсяВ < 12000L) {
                    if (сказать(б, "cute_back", null, Map.of("кличка", д.имя(u)))) {
                        ВЕРНУЛИСЬ++;
                        ПОСЛЕДНЕЕ = "вернулся " + д.имя(u);
                        б.смотретьПокаГоворит(моб.getEyePosition(), null);
                    }
                }
                н.рядом.add(u);
                н.боряГде.put(u, б.position());
                н.мобГде.put(u, моб.position());
                if (ф.виделВ < сейчас - 200L) д.setDirty();
                ф.виделВ = сейчас;
                if (ф.уровень() > ф.объявлен && спокоен(б) && даль <= 10.0) объявить(б, моб, ф, д);
            } else if (н.рядом.remove(u)) {
                Vec3 боря = н.боряГде.get(u), мобБыл = н.мобГде.get(u);
                double боряШёл = боря == null ? 0 : б.position().distanceTo(боря);
                double мобШёл = мобБыл == null ? 99 : моб.position().distanceTo(мобБыл);
                boolean самУшёл = боряШёл > мобШёл || !б.tasks().безДела();
                if (!самУшёл && сейчас - ф.общалсяВ < 6000L && спокоен(б) && можно(б, "ушёл", сейчас)) {
                    if (сказать(б, "cute_left", null, Map.of("кличка", д.имя(u)))) {
                        откат(б, "ушёл", сейчас + 1200L);
                        н.ушли.add(u);
                        УШЛИ++;
                        ПОСЛЕДНЕЕ = "ушёл " + д.имя(u);
                        б.смотретьПокаГоворит(моб.getEyePosition(), null);
                    }
                } else if (!самУшёл && сейчас - ф.общалсяВ < 6000L) {
                    н.ушли.add(u);
                }
            }
        }
    }

    // ---------- защита ----------

    /** Злой, который бьёт друга (с «приятеля», в 12 бл от Бори), или null. Для Fight.кого — после тебя. */
    public static Mob наДруга(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир)) return null;
        НаБоре н = на(who);
        long сейчас = мир.getGameTime();
        if (сейчас - н.искалВ < 10L) {
            Mob был = н.обидчик;
            return был != null && был.isAlive() && Enemies.злой(был) && был.level() == мир ? был : null;
        }
        н.искалВ = сейчас;
        н.обидчик = null;
        ЗвериДрузья д = память(мир.getServer());
        Map<UUID, Друг> мои = д.друзья.get(ключ(who));
        if (мои == null || мои.isEmpty()) return null;
        Mob лучший = null;
        UUID чей = null;
        double ближе = Double.MAX_VALUE;
        for (Map.Entry<UUID, Друг> е : мои.entrySet()) {
            Entity кто = мир.getEntity(е.getKey());
            if (!(кто instanceof LivingEntity друг) || !друг.isAlive() || друг.distanceTo(who) > ЗАЩИТА) continue;
            boolean ручной = друг instanceof Mob дм && Ручные.ручной(who, дм);
            if (е.getValue().уровень() < 1 && !ручной) continue;  // ручного — с любого уровня (дружба могла убыть, пока жил у дома)
            Mob злой = null;
            if (друг.getLastHurtByMob() instanceof Mob м && м != who && Enemies.злой(м) && друг.tickCount - друг.getLastHurtByMobTimestamp() <= 60)
                злой = м;
            if (злой == null) {
                for (Mob м : мир.getEntitiesOfClass(Mob.class, друг.getBoundingBox().inflate(8.0), м -> м.isAlive() && Enemies.злой(м))) {
                    if (Threat.наКого(м) == друг) { злой = м; break; }
                }
            }
            if (злой == null || злой.distanceTo(who) > ЗАЩИТА + 4.0) continue;
            double даль = злой.distanceToSqr(who) * (ручной ? 0.25 : 1.0);  // ручные — после тебя, раньше прочих друзей
            if (даль < ближе) {
                ближе = даль;
                лучший = злой;
                чей = е.getKey();
            }
        }
        if (лучший != null) {
            who.враги().заметил(лучший);
            н.обидчик = лучший;
            if (н.защищал != лучший) { н.защищал = лучший; н.защищалКого = чей; н.защищалС = сейчас; }
            if (можно(who, "защита", сейчас)) {
                откат(who, "защита", сейчас + 400L);
                ЗАЩИТ++;
                ПОСЛЕДНЕЕ = "защищает " + д.имя(чей);
                McFriend.LOGGER.info("Боря: звери — {} бьёт {}, вступаюсь", лучший.getName().getString(), д.имя(чей));
                сказать(who, "cute_defend", null, Map.of("кличка", д.имя(чей)));
            }
        }
        return лучший;
    }

    /** злой, от которого Боря защищал друга, умер, а друг жив — Боря говорит, что отбились (или забывает через минуту) */
    private static void отбились(BoryaEntity б, ServerLevel мир, ЗвериДрузья д, НаБоре н, long сейчас) {
        Mob злой = н.защищал;
        Entity друг = мир.getEntity(н.защищалКого);
        if (злой.isAlive() && злой.level() == мир && злой.distanceTo(б) <= 48.0 && сейчас - н.защищалС <= 1200L) return;
        boolean убит = злой.isDeadOrDying();  // убит, а не исчез (деспавн, выгрузка)
        UUID кого = н.защищалКого;
        н.защищал = null;
        н.защищалКого = null;
        if (!убит || !(друг instanceof Mob м) || !м.isAlive() || м.distanceTo(б) > 24.0) return;
        if (сказать(б, "cute_defend_done", null, Map.of("кличка", д.имя(кого)))) б.смотретьПокаГоворит(м.getEyePosition(), null);
    }

    // ---------- скука ----------

    /**
     * Из «Вспоминает», когда тихо и ты рядом (те же правила, что у рассказов, общий откат): Боря скучает по другу,
     * которого давно не видел. Скука = уровень × дней разлуки (до 4). С 1,5 — реплика; с 4 — может попросить заглянуть.
     * Не чаще раза в игровой день. Сам никуда не уходит.
     */
    static boolean скучает(BoryaEntity б, long т, Object чья) {
        ЗвериДрузья д = память(б);
        if (д == null) return false;
        String ключ = ключ(б);
        long день = т / ДЕНЬ;
        if (д.скучалДень.getOrDefault(ключ, Long.MIN_VALUE) == день) return false;
        Map<UUID, Друг> мои = д.друзья.get(ключ);
        if (мои == null) return false;
        НаБоре н = на(б);
        UUID по = null;
        double скука = 0;
        for (Map.Entry<UUID, Друг> е : мои.entrySet()) {
            Друг ф = е.getValue();
            д.убыль(ф, т);
            if (ф.уровень() < 1 || н.рядом.contains(е.getKey())) continue;
            double с = ф.уровень() * Math.min(4.0, (т - ф.виделВ) / (double) ДЕНЬ);
            if (с > скука) {
                скука = с;
                по = е.getKey();
            }
        }
        if (по == null || скука < 1.5) return false;
        String файл = скука >= 4.0 && б.getRandom().nextBoolean() ? "cute_miss_visit" : "cute_miss";
        if (!сказать(б, файл, чья, Map.of("кличка", д.имя(по)))) return false;
        д.скучалДень.put(ключ, день);
        д.setDirty();
        СКУЧАЛ++;
        ПОСЛЕДНЕЕ = "скучает " + д.имя(по);
        McFriend.LOGGER.info("Боря: звери — скучаю по {} (скука {})", д.имя(по), String.format(Locale.ROOT, "%.1f", скука));
        return true;
    }

    // ---------- «за Борей» и сторож от любви ----------

    /** Временная цель: друг коротко ходит за Борей. Только у мобов с целями (у «мозговых» — аксолотль, лягушка — нет). */
    private static final Map<UUID, Long> ЛЮБОВЬ = new HashMap<>();
    public static volatile int ХОДИЛИ;

    static boolean походи(Mob моб, BoryaEntity боря, int тиков) {
        if (моб.getGoalSelector().getAvailableGoals().isEmpty()) return false;
        if (Ручные.ручной(боря, моб)) return false;  // ручной и так ходит за Борей
        ЦельЗверя.у(моб).поверх(ЦельЗверя.Задание.за(боря, 2.0, 3.0, 1.0), тиков);
        ХОДИЛИ++;
        McFriend.LOGGER.info("Боря: звери — {} ходит за мной {} с", память(боря).имя(моб.getUUID()), тиков / 20);
        return true;
    }

    /** После угощения 30 с: если зверь «влюбился» не от игрока — сбросить (Боря не разводит чужих зверей). */
    static void беречьОтЛюбви(Mob моб) {
        ЛЮБОВЬ.put(моб.getUUID(), моб.level().getGameTime() + 600L);
    }

    private static boolean сосчитал;

    private static void служебное(MinecraftServer сервер) {
        if (!сосчитал) {
            сосчитал = true;  // реестр полон только после загрузки всех модов — считаем на первом тике сервера
            McFriend.LOGGER.info("Боря: звери-друзья — милых видов в списке {}, есть в игре {}", МилыеЗвери.всего(), МилыеЗвери.естьВРеестре());
        }
        long сейчас = сервер.overworld().getGameTime();
        for (Iterator<Map.Entry<UUID, Long>> it = ЛЮБОВЬ.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Long> е = it.next();
            if (сейчас > е.getValue()) { it.remove(); continue; }
            for (ServerLevel мир : сервер.getAllLevels()) {
                if (мир.getEntity(е.getKey()) instanceof Animal зверь && зверь.isInLove() && зверь.getLoveCause() == null) {
                    зверь.resetLove();
                    ЛЮБОВЬ_СБРОШЕНА++;
                    McFriend.LOGGER.info("Боря: звери — {} после угощения в «любви» не от игрока, сбросил", зверь.getName().getString());
                }
            }
        }
    }

    // ---------- события ----------

    static void погиб(LivingEntity кто) {
        if (!(кто.level() instanceof ServerLevel мир) || кто instanceof BoryaEntity) return;
        ЗвериДрузья д = память(мир.getServer());
        UUID u = кто.getUUID();
        boolean был = false;
        for (Map.Entry<String, Map<UUID, Друг>> е : д.друзья.entrySet()) {
            if (е.getValue().remove(u) == null) continue;
            был = true;
            String ключ = е.getKey();
            for (BoryaEntity б : мир.getEntities(ModEntities.BORYA, б -> б.isAlive() && б.distanceTo(кто) <= 32.0 && ключ.equals(ключ(б)))) {
                б.said().забыть(McFriend.id("cute_died"));
                if (сказать(б, "cute_died", null, Map.of("кличка", д.имя(u)))) б.смотретьПокаГоворит(кто.getEyePosition(), null);
                на(б).рядом.remove(u);
            }
        }
        if (был) {
            СМЕРТЕЙ++;
            ПОСЛЕДНЕЕ = "погиб " + д.имя(u);
            McFriend.LOGGER.info("Боря: звери — {} погиб", д.имя(u));
            д.клички.remove(u);  // имя остаётся занятым: новому зверю его не дадут
            д.setDirty();
        }
    }

    static void ударили(LivingEntity кто, net.minecraft.world.damagesource.DamageSource откуда, float сколько) {
        if (сколько <= 0 || !(откуда.getEntity() instanceof Player игрок) || кто instanceof BoryaEntity) return;
        if (!(кто.level() instanceof ServerLevel мир)) return;
        ЗвериДрузья д = память(мир.getServer());
        UUID u = кто.getUUID();
        if (!д.клички.containsKey(u)) return;
        long сейчас = мир.getGameTime();
        for (BoryaEntity б : мир.getEntities(ModEntities.BORYA, б -> б.isAlive() && б.distanceTo(кто) <= ВИДИТ)) {
            Map<UUID, Друг> мои = д.друзья.get(ключ(б));
            if (мои == null || !мои.containsKey(u) || !можно(б, "бьют:" + u, сейчас)) continue;
            откат(б, "бьют:" + u, сейчас + 600L);
            if (сказать(б, "cute_player_hit", игрок, Map.of("кличка", д.имя(u)))) {
                УДАРИЛ_ИГРОК++;
                ПОСЛЕДНЕЕ = "игрок ударил " + д.имя(u);
            }
        }
    }

    // ---------- окно настроек ----------

    public record Строка(String uuid, String имя, String вид, int уровень, boolean ручной) {}

    /** S2C: показывать имена (0/1), режим ручных (0 за Борей, 1 у дома), выключенное (КУПАТЬ|ЧЕСАТЬ|РЕВНОВАТЬ), друзья (имя, вид, уровень, ручной) */
    public record Список(int показывать, int режим, int выкл, List<Строка> друзья) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Список> TYPE = new CustomPacketPayload.Type<>(McFriend.id("pals_now"));
        public static final StreamCodec<FriendlyByteBuf, Список> CODEC = CustomPacketPayload.codec(Список::write, Список::read);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.показывать);
            buf.writeVarInt(this.режим);
            buf.writeVarInt(this.выкл);
            buf.writeVarInt(this.друзья.size());
            for (Строка с : this.друзья) {
                buf.writeUtf(с.uuid(), 64);
                buf.writeUtf(с.имя(), 64);
                buf.writeUtf(с.вид(), 64);
                buf.writeVarInt(с.уровень());
                buf.writeBoolean(с.ручной());
            }
        }

        private static Список read(FriendlyByteBuf buf) {
            int п = buf.readVarInt();
            int р = buf.readVarInt();
            int в = buf.readVarInt();
            int n = Math.min(256, buf.readVarInt());
            List<Строка> с = new ArrayList<>();
            for (int i = 0; i < n; i++) с.add(new Строка(buf.readUtf(64), buf.readUtf(64), buf.readUtf(64), buf.readVarInt(), buf.readBoolean()));
            return new Список(п, р, в, с);
        }
    }

    /** C2S: 0 — имена выкл, 1 — вкл, 2 — забыть uuid, 3 — пришли список, 4 — отпустить uuid, 5 — режим ручных по кругу, 6 — отведи зверей домой,
     *  7 — переключить выключатель (в uuid — число: КУПАТЬ, ЧЕСАТЬ, РЕВНОВАТЬ) */
    public record Меняю(int что, String uuid) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Меняю> TYPE = new CustomPacketPayload.Type<>(McFriend.id("pals_set"));
        public static final StreamCodec<FriendlyByteBuf, Меняю> CODEC = CustomPacketPayload.codec(
            (м, buf) -> { buf.writeVarInt(м.что()); buf.writeUtf(м.uuid(), 64); }, buf -> new Меняю(buf.readVarInt(), buf.readUtf(64)));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    static Список список(ServerPlayer ты) {
        ЗвериДрузья д = память(ты.level().getServer());
        String ключ = ты.getUUID().toString();
        long сейчас = ты.level().getServer().overworld().getGameTime();
        List<Строка> с = new ArrayList<>();
        Map<UUID, Друг> мои = д.друзья.getOrDefault(ключ, Map.of());
        Ручные р = Ручные.память(ты.level().getServer());
        Map<UUID, Ручные.Ручной> ручные = р.мои(ключ);
        for (Map.Entry<UUID, Друг> е : мои.entrySet()) {
            д.убыль(е.getValue(), сейчас);
            с.add(new Строка(е.getKey().toString(), д.имя(е.getKey()), МилыеЗвери.вид(е.getValue().вид), е.getValue().уровень(), ручные.containsKey(е.getKey())));
        }
        for (Map.Entry<UUID, Ручные.Ручной> е : ручные.entrySet())
            if (!мои.containsKey(е.getKey())) с.add(new Строка(е.getKey().toString(), д.имя(е.getKey()), МилыеЗвери.вид(е.getValue().вид), 0, true));
        с.sort((a, b) -> a.ручной() != b.ручной() ? (a.ручной() ? -1 : 1) : a.уровень() != b.уровень() ? b.уровень() - a.уровень() : a.имя().compareTo(b.имя()));
        return new Список(д.показывает(ключ) ? 1 : 0, р.режим(ключ), д.выкл.getOrDefault(ключ, 0), с);
    }

    public static void послать(ServerPlayer ты) {
        if (ты == null || !ServerPlayNetworking.canSend(ты, Список.TYPE)) return;
        ServerPlayNetworking.send(ты, список(ты));
    }

    static void поменять(ServerPlayer ты, int что, String uuid) {
        MinecraftServer сервер = ты.level().getServer();
        ЗвериДрузья д = память(сервер);
        String ключ = ты.getUUID().toString();
        if (что == 0 || что == 1) {
            д.показывать.put(ключ, что == 1);
            д.setDirty();
            for (UUID u : List.copyOf(д.мои(ключ).keySet())) {
                for (ServerLevel мир : сервер.getAllLevels()) if (мир.getEntity(u) instanceof Mob моб) д.бирка(моб);
            }
            McFriend.LOGGER.info("Боря: звери — {}: имена над зверями {}", ты.getName().getString(), что == 1 ? "вкл" : "выкл");
        } else if (что == 4) {
            try { Ручные.отпустить(сервер, ключ, UUID.fromString(uuid)); } catch (IllegalArgumentException ignored) { }
        } else if (что == 5) {
            Ручные р = Ручные.память(сервер);
            int стал = р.режим(ключ) == Ручные.ЗА_БОРЕЙ ? Ручные.У_ДОМА : Ручные.ЗА_БОРЕЙ;
            р.режим.put(ключ, стал);
            р.setDirty();
            McFriend.LOGGER.info("Боря: звери — {}: ручные {}", ты.getName().getString(), стал == Ручные.У_ДОМА ? "живут у дома" : "ходят за Борей");
        } else if (что == 7) {
            int флаг;
            try { флаг = Integer.parseInt(uuid); } catch (NumberFormatException e) { флаг = 0; }
            if (флаг == КУПАТЬ || флаг == ЧЕСАТЬ || флаг == РЕВНОВАТЬ) {
                int стало = д.выкл.getOrDefault(ключ, 0) ^ флаг;
                д.выкл.put(ключ, стало);
                д.setDirty();
                McFriend.LOGGER.info("Боря: звери — {}: {} {}", ты.getName().getString(),
                    флаг == КУПАТЬ ? "купать" : флаг == ЧЕСАТЬ ? "расчёсывать" : "ревновать", (стало & флаг) == 0 ? "вкл" : "выкл");
            }
        } else if (что == 6) {
            ПровожаетЗверей.КНОПКА.put(ключ, сервер.overworld().getGameTime());
            McFriend.LOGGER.info("Боря: звери — {}: «Отведи зверей домой»", ты.getName().getString());
        } else if (что == 2) {
            try {
                UUID u = UUID.fromString(uuid);
                Ручные.отпустить(сервер, ключ, u);
                Map<UUID, Друг> мои = д.мои(ключ);
                if (мои.remove(u) != null) {
                    boolean чейЕщё = д.друзья.values().stream().anyMatch(м -> м.containsKey(u));
                    Кличка к = д.клички.get(u);
                    if (!чейЕщё && к != null) {
                        for (ServerLevel мир : сервер.getAllLevels()) {
                            if (мир.getEntity(u) instanceof Mob моб && к.наша && моб.hasCustomName()) моб.setCustomName(null);
                        }
                        д.клички.remove(u);
                        if (к.наша || !к.имя.isEmpty()) д.занятые.remove(к.имя.toLowerCase(Locale.ROOT));
                    }
                    д.setDirty();
                    McFriend.LOGGER.info("Боря: звери — {}: забыть {}", ты.getName().getString(), к == null ? uuid : к.имя);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
        послать(ты);
    }

    public static synchronized void регистрация() {
        if (зарегистрировано) return;
        зарегистрировано = true;
        ServerTickEvents.END_SERVER_TICK.register(сервер -> {
            if (сервер.getTickCount() % 20 != 11) return;
            try {
                for (ServerLevel мир : сервер.getAllLevels()) {
                    for (BoryaEntity б : мир.getEntities(ModEntities.BORYA, б -> б.isAlive())) {
                        секунда(б);
                        Ручные.секунда(б, сервер);
                    }
                }
                служебное(сервер);
                Ручные.служебное(сервер);
            } catch (RuntimeException ошибка) {
                McFriend.LOGGER.error("Боря: звери — ошибка секундного обхода", ошибка);
            }
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((кто, мир) -> {
            try { Ручные.загружен(кто, мир); } catch (RuntimeException ошибка) { McFriend.LOGGER.error("Боря: звери — ошибка при загрузке ручного", ошибка); }
        });
        ServerTickEvents.END_SERVER_TICK.register(сервер -> {
            try { Ручные.тик(сервер); } catch (RuntimeException ошибка) { McFriend.LOGGER.error("Боря: звери — ошибка тика ручных", ошибка); }
        });
        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((игрок, мир, рука, кто, луч) -> {
            if (!мир.isClientSide() && кто instanceof BoryaEntity б && игрок.getUUID().equals(net.donila.friend.entity.Хозяева.хозяин(б)))
                Приручает.ТКНУЛИ.put(б.getUUID(), мир.getGameTime());
            if (!мир.isClientSide() && рука == net.minecraft.world.InteractionHand.MAIN_HAND && кто instanceof Mob м && !(кто instanceof BoryaEntity)) {
                try { РевнуетКЗверю.тронула(игрок, м); } catch (RuntimeException ошибка) { McFriend.LOGGER.error("Боря: звери — ошибка ревности", ошибка); }
            }
            return net.minecraft.world.InteractionResult.PASS;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((кто, откуда) -> {
            try { Ручные.погиб(кто, откуда); погиб(кто); } catch (RuntimeException ошибка) { McFriend.LOGGER.error("Боря: звери — ошибка при смерти зверя", ошибка); }
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((кто, откуда, было, сколько, щит) -> {
            try { ударили(кто, откуда, сколько); } catch (RuntimeException ошибка) { McFriend.LOGGER.error("Боря: звери — ошибка при ударе", ошибка); }
        });
        PayloadTypeRegistry.clientboundPlay().register(Список.TYPE, Список.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Меняю.TYPE, Меняю.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Меняю.TYPE, (м, контекст) -> контекст.server().execute(() -> поменять(контекст.player(), м.что(), м.uuid())));
    }
}
