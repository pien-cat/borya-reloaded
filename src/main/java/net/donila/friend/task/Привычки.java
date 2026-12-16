package net.donila.friend.task;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.OpenSkills;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;

/**
 * Привычки игрока: Боря смотрит, чем ты занят, и подстраивается.
 *
 * Наблюдение (сервер, без ИИ — счётчики): рубишь брёвна, копаешь камень и руду под землёй, сажаешь и собираешь урожай,
 * кормишь и разводишь животных, бьёшь злых, ставишь блоки, готовишь у печей и костров, рыбачишь, уходишь далеко от дома.
 * Каждое действие — очки своему делу. Очки забываются: через 2 игровых дня (48000 тиков) весят вдвое меньше,
 * так что сменишь стиль — через пару дней Боря перестроится. Хранится в мире по игроку (mcfriend_privychki.dat).
 *
 * Как влияет:
 *  - подхват: делаешь одно и то же рядом с Борей (32 бл), а он без дела — присоединяется: урожай, ферма, готовка,
 *    рыбалка (рубку подхватывает сама рубка — Wood.помочь, бета). Любимому делу хватает пары действий, нелюбимому — восьми;
 *  - характер: занятия, которые Боря начинает сам, смотрят «есть ли дело» по интервалу — {@link #реже}: любимое чаще
 *    (до ×2), нелюбимое реже (×3). Просьбы с колеса это не трогает;
 *  - подхват шахты: ты копаешь под землёй, Боря освободился — просится с тобой (mixin/ШахтаПодхват);
 *    подхват боя: бьёшь злых ночью — «Повоюем» (ветка «Бой» нужна);
 *  - опыт: любимое дело — ветке (сад, стадо, шахта, бой) в полтора раза больше опыта;
 *  - окно настроек (J), «Общее»: что Боря заметил, выключатель «подстраиваться» (выкл — и не смотрит), «забыть».
 * Срочное (драка, страх, еда, сон) веса не трогают.
 *
 */
public final class Привычки extends net.donila.friend.port.ДанныеМира {
    public enum Дело {
        РУБКА("рубка"), ШАХТА("шахта"), ОГОРОД("огород"), ФЕРМА("ферма"), БОЙ("бой"),
        СТРОЙКА("стройка"), ГОТОВКА("готовка"), РЫБАЛКА("рыбалка"), ВЫЛАЗКИ("вылазки");
        public final String имя;
        Дело(String имя) { this.имя = имя; }
    }

    /** через столько тиков очки весят вдвое меньше */
    public static final long ПОЛУРАСПАД = 48000L;
    /** меньше очков всего — Боря ещё не понял, какой ты, интервалы как были */
    static final double МАЛО = 20.0;
    /** любимое: доля от всех очков */
    static final double ЛЮБИМОЕ = 0.25, НЕЛЮБИМОЕ = 0.04;
    /** подхват: Боря не дальше, тиков на «свежее», не чаще раза в … на одно дело */
    static final double ПОДХВАТ_ДАЛЬ = 32.0;
    static final long СВЕЖЕЕ = 600L, ПОДХВАТ_СНОВА = 2400L;
    private static final String ФАЙЛ = "mcfriend_privychki";
    private static final net.donila.friend.port.ДанныеМира.Фабрика<Привычки> ТИП = new net.donila.friend.port.ДанныеМира.Фабрика<>(Привычки::new, Привычки::загрузить, null);
    private static boolean зарегистрировано;
    /** тест: подхват без «Боря без дела» и без отката */
    public static volatile boolean СРАЗУ;
    /** тест и журнал: сколько раз подхватил и что последним */
    public static volatile int ПОДХВАТОВ;
    public static volatile String ПОСЛЕДНИЙ = "";

    static final class Игрок {
        final double[] очки = new double[Дело.values().length];
        long когда;
        boolean выкл;
    }

    /** что игрок делает прямо сейчас (для подхвата), в память не пишется */
    record Свежее(Дело дело, double подряд, long с, long последнее, BlockPos где) {}

    private final Map<UUID, Игрок> игроки = new HashMap<>();
    private static final Map<UUID, Свежее> СВЕЖЕЕ_У = new HashMap<>();
    private static final Map<UUID, Map<Дело, Long>> ПОДХВАТИЛ = new HashMap<>();
    private static final Map<UUID, Long> ГОТОВИЛ = new HashMap<>();

    private Привычки() {
    }

    private static Привычки загрузить(CompoundTag тег, HolderLookup.Provider реестры) {
        Привычки п = new Привычки();
        for (String к : тег.keySet()) {
            UUID кто;
            try { кто = UUID.fromString(к); } catch (IllegalArgumentException e) { continue; }
            CompoundTag т = тег.getCompoundOrEmpty(к);
            Игрок и = new Игрок();
            for (Дело д : Дело.values()) и.очки[д.ordinal()] = т.getDoubleOr(д.имя, 0.0);
            и.когда = т.getLongOr("когда", 0L);
            и.выкл = т.getBooleanOr("выкл", false);
            п.игроки.put(кто, и);
        }
        return п;
    }

    @Override
    public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
        for (Map.Entry<UUID, Игрок> e : this.игроки.entrySet()) {
            CompoundTag т = new CompoundTag();
            for (Дело д : Дело.values()) т.putDouble(д.имя, e.getValue().очки[д.ordinal()]);
            т.putLong("когда", e.getValue().когда);
            т.putBoolean("выкл", e.getValue().выкл);
            тег.put(e.getKey().toString(), т);
        }
        return тег;
    }

    public static Привычки память(MinecraftServer сервер) {
        return net.donila.friend.port.ДанныеМира.данные(сервер.overworld(), ТИП, ФАЙЛ);
    }

    /** очки на сейчас: с забыванием */
    private Игрок игрок(UUID кто, long сейчас, boolean создать) {
        Игрок и = this.игроки.get(кто);
        if (и == null) {
            if (!создать) return null;
            и = new Игрок();
            и.когда = сейчас;
            this.игроки.put(кто, и);
        }
        if (сейчас > и.когда) {
            double k = Math.pow(0.5, (сейчас - и.когда) / (double) ПОЛУРАСПАД);
            for (int i = 0; i < и.очки.length; i++) и.очки[i] *= k;
            и.когда = сейчас;
        }
        return и;
    }

    static long время(MinecraftServer сервер) {
        return сервер.overworld().getGameTime();
    }

    // ---------- наблюдение ----------

    /** Игрок сделал что-то по делу д. */
    public static void заметить(ServerPlayer ты, Дело д, double очков, BlockPos где) {
        MinecraftServer сервер = ты.level().getServer();
        if (сервер == null) return;
        long сейчас = время(сервер);
        Привычки п = память(сервер);
        Игрок и = п.игрок(ты.getUUID(), сейчас, true);
        if (и.выкл) return;  // «Подстраиваться: выкл» — не смотрит вовсе
        и.очки[д.ordinal()] += очков;
        п.setDirty();
        Свежее было = СВЕЖЕЕ_У.get(ты.getUUID());
        if (было != null && было.дело() == д && сейчас - было.последнее() < СВЕЖЕЕ)
            СВЕЖЕЕ_У.put(ты.getUUID(), new Свежее(д, было.подряд() + очков, было.с(), сейчас, где));
        else
            СВЕЖЕЕ_У.put(ты.getUUID(), new Свежее(д, очков, сейчас, сейчас, где));
    }

    static void сломал(ServerLevel мир, ServerPlayer ты, BlockPos где, BlockState s) {
        if (s.is(BlockTags.LOGS)) { заметить(ты, Дело.РУБКА, 1.0, где); return; }
        if (s.getBlock() instanceof CropBlock культура) {
            if (культура.isMaxAge(s)) заметить(ты, Дело.ОГОРОД, 1.0, где);
            return;
        }
        boolean руда = s.is(ConventionalBlockTags.ORES);
        if ((руда || s.is(BlockTags.BASE_STONE_OVERWORLD)) 
                && мир.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, где.getX(), где.getZ()) > где.getY() + 1)  // над ним что-то есть (карта высот, свет обновляется не сразу)
            заметить(ты, Дело.ШАХТА, руда ? 3.0 : 1.0, где);
    }

    static void нажал(ServerLevel мир, ServerPlayer ты, ItemStack вРуке, BlockPos где) {
        BlockState s = мир.getBlockState(где);
        if (s.getBlock() instanceof AbstractFurnaceBlock || s.getBlock() instanceof CampfireBlock) {
            long сейчас = время(мир.getServer());
            if (сейчас - ГОТОВИЛ.getOrDefault(ты.getUUID(), Long.MIN_VALUE / 2) >= 200L) {  // не за каждый щелчок
                ГОТОВИЛ.put(ты.getUUID(), сейчас);
                заметить(ты, Дело.ГОТОВКА, 2.0, где);
            }
            return;
        }
        if (вРуке.is(Items.BONE_MEAL)) { заметить(ты, Дело.ОГОРОД, 0.5, где); return; }
        if (вРуке.getItem() instanceof BlockItem блок) {
            if (блок.getBlock() instanceof CropBlock) заметить(ты, Дело.ОГОРОД, 1.0, где);
            else if (!(мир.getBlockEntity(где) instanceof net.minecraft.world.Container)) заметить(ты, Дело.СТРОЙКА, 0.5, где);
        }
    }

    /** раз в секунду: рыбалка и вылазки, потом подхват */
    static void секунда(MinecraftServer сервер) {
        for (ServerPlayer ты : List.copyOf(сервер.getPlayerList().getPlayers())) {
            if (ты.isSpectator()) continue;
            if (ты.fishing != null && ты.fishing.isInWater()) заметить(ты, Дело.РЫБАЛКА, 0.4, ты.fishing.blockPosition());
            BoryaEntity б = Хозяева.свойБоря(ты, -1);
            HomeMemory.Дом дом = б == null ? null : б.дом().дом();
            if (дом != null && ты.level() == б.level() && Math.hypot(ты.getX() - дом.x(), ты.getZ() - дом.z()) > 96.0)
                заметить(ты, Дело.ВЫЛАЗКИ, 0.1, ты.blockPosition());
            подхват(ты);
        }
        взялся(время(сервер));
    }

    // ---------- веса ----------

    /** Доля дела у игрока, 0..1; -1 — данных мало или выключено. */
    public static double доля(MinecraftServer сервер, UUID кто, Дело д) {
        if (сервер == null || кто == null) return -1;
        Игрок и = память(сервер).игрок(кто, время(сервер), false);
        if (и == null || и.выкл) return -1;
        double всего = 0;
        for (double о : и.очки) всего += о;
        return всего < МАЛО ? -1 : и.очки[д.ordinal()] / всего;
    }

    /**
     * Интервал «смотреть, есть ли дело» для занятия, которое Боря начинает сам: любимое у хозяина — чаще, нелюбимое — реже.
     * Ничейный Боря, клиент, мало данных, выключено — как было.
     */
    public static long реже(BoryaEntity who, Дело д, long база) {
        if (who == null || who.level().isClientSide()) return база;
        double доля = доля(who.level().getServer(), Хозяева.хозяин(who), д);
        if (доля < 0) return база;
        if (доля >= ЛЮБИМОЕ) return Math.max(20L, база / 2);
        if (доля >= 0.15) return Math.max(20L, база * 3 / 4);
        if (доля < НЕЛЮБИМОЕ) return база * 3;
        return база;
    }

    /** сколько очков подряд надо, чтобы Боря подхватил: любимое — 2, обычное — 4, нелюбимое — 8 */
    static double порог(MinecraftServer сервер, UUID кто, Дело д) {
        double доля = доля(сервер, кто, д);
        if (доля < 0) return 4.0;
        return доля >= ЛЮБИМОЕ ? 2.0 : доля < НЕЛЮБИМОЕ ? 8.0 : 4.0;
    }

    // ---------- подхват ----------

    private static final Map<Дело, String[]> ФРАЗЫ = new EnumMap<>(Map.of(
        Дело.ОГОРОД, new String[]{"О, урожай собираем? Я с тобой.", "Грядки — это я люблю. Помогу.", "Давай вместе соберём."},
        Дело.ФЕРМА, new String[]{"Зверей кормим? Я тоже.", "Ферма! Я помогу.", "Давай я тоже с животными повожусь."},
        Дело.ГОТОВКА, new String[]{"Готовим? Я тоже чего-нибудь пожарю.", "Пахнет едой. Сейчас и я приготовлю.", "Кухня — дело хорошее. Помогу."},
        Дело.РЫБАЛКА, new String[]{"Рыбачим? Я тоже закину.", "О, рыбалка! Я рядом посижу с удочкой.", "Клюёт? Сейчас и я попробую."}));

    /** что Боря подхватывает (рубку — сама рубка, Wood.помочь) */
    static final java.util.Set<Дело> ПОДХВАТ = java.util.EnumSet.of(Дело.ОГОРОД, Дело.ФЕРМА, Дело.ГОТОВКА, Дело.РЫБАЛКА, Дело.ШАХТА, Дело.БОЙ);

    static void подхват(ServerPlayer ты) {
        Свежее с = СВЕЖЕЕ_У.get(ты.getUUID());
        MinecraftServer сервер = ты.level().getServer();
        long сейчас = время(сервер);
        if (с == null || сейчас - с.последнее() > 200L || !ПОДХВАТ.contains(с.дело())) return;
        Игрок и = память(сервер).игрок(ты.getUUID(), сейчас, false);
        if (и != null && и.выкл) return;
        if (с.подряд() < порог(сервер, ты.getUUID(), с.дело())) return;
        Map<Дело, Long> было = ПОДХВАТИЛ.computeIfAbsent(ты.getUUID(), к -> new EnumMap<>(Дело.class));
        if (!СРАЗУ && сейчас - было.getOrDefault(с.дело(), Long.MIN_VALUE / 2) < ПОДХВАТ_СНОВА) return;
        BoryaEntity б = Хозяева.свойБоря(ты, ПОДХВАТ_ДАЛЬ);
        if (б == null || б.ordered() || б.isSleeping() || б.вОбмороке() || б.злится() || Tiredness.устал(б)) return;
        // рыбалка и шахта забирают Борю целиком — только когда он без дела; огород, ферма, готовка лишь торопят
        // свои занятия (те сами решат, свободен ли он); «Повоюем» включается и посреди драки
        if (!СРАЗУ && (с.дело() == Дело.РЫБАЛКА || с.дело() == Дело.ШАХТА) && !б.tasks().безДела()) return;
        boolean[] вышло = {false};
        Хозяева.дляНавыков(ты.getUUID(), () -> вышло[0] = начать(б, ты, с.дело()));
        if (!вышло[0]) return;
        было.put(с.дело(), сейчас);
        ПОПЫТОК++;
        if (ЗАНЯТИЯ.containsKey(с.дело())) {
            // засчитаем и скажем, только когда реально возьмётся (до 10 с), — иначе «помогу» и стоит
            ЖДЁТ.put(б.getUUID(), new Ждёт(б, с.дело(), сейчас + 200L, с.подряд()));
            McFriend.LOGGER.info("Боря: привычки — ты {} ({} очков подряд), смотрю, есть ли мне там дело", с.дело().имя, String.format("%.1f", с.подряд()));
            return;
        }
        подхватил(б, с.дело(), с.подряд());
    }

    private static void подхватил(BoryaEntity б, Дело д, double подряд) {
        ПОДХВАТОВ++;
        ПОСЛЕДНИЙ = д.имя;
        String[] ф = ФРАЗЫ.get(д);  // шахта и бой говорят своё (прошусь с тобой / «Повоюем»)
        if (ф != null) б.bubble().сказать(ф[б.getRandom().nextInt(ф.length)], "радостно", null);
        McFriend.LOGGER.info("Боря: привычки — ты {} ({} очков подряд), подхватил", д.имя, String.format("%.1f", подряд));
    }

    /** занятия, которые подхват торопит; засчитывается, когда Боря взялся за одно из них */
    static final Map<Дело, List<Class<? extends Task>>> ЗАНЯТИЯ = new EnumMap<>(Map.of(
        Дело.ОГОРОД, List.of(Урожай.class, ГрядкиМодов.class, Подкормка.class, Срезает.class),
        Дело.ФЕРМА, List.of(Куры.class, ЯйцаПерья.class, ЗаЖивотными.class),
        Дело.ГОТОВКА, List.of(Готовит.class, Кухня.class)));

    record Ждёт(BoryaEntity б, Дело д, long до, double подряд) {}
    private static final Map<UUID, Ждёт> ЖДЁТ = new HashMap<>();
    /** тест и журнал: сколько раз торопил (взялся или нет) */
    public static volatile int ПОПЫТОК;

    /** раз в секунду: взялся ли Боря за подхваченное */
    static void взялся(long сейчас) {
        for (var it = ЖДЁТ.values().iterator(); it.hasNext(); ) {
            Ждёт ж = it.next();
            Task дело = ж.б().tasks().current();
            if (дело != null && ЗАНЯТИЯ.get(ж.д()).contains(дело.getClass())) { подхватил(ж.б(), ж.д(), ж.подряд()); it.remove(); continue; }
            if (ж.б().isRemoved() || сейчас > ж.до()) {
                McFriend.LOGGER.info("Боря: привычки — {}: дела мне там не нашлось", ж.д().имя);
                it.remove();
            }
        }
    }

    /** включить занятие так, будто пришло время его проверить (или как кнопкой колеса — рыбалка) */
    private static boolean начать(BoryaEntity б, ServerPlayer ты, Дело д) {
        switch (д) {
            case ОГОРОД, ФЕРМА, ГОТОВКА -> {
                boolean да = false;
                for (Class<? extends Task> к : ЗАНЯТИЯ.get(д)) да |= торопить(б, к);
                return да;
            }
            case РЫБАЛКА -> {
                Рыбалка р = б.tasks().найти(Рыбалка.class);
                if (р == null || !Рыбалка.водаРядом(б) || !Рыбалка.нельзя(б).isEmpty()) return false;
                р.попросили(б, ты);
                return true;
            }
            case ШАХТА -> {
                // ты под землёй, Боря при спуске был занят — просится сейчас (mixin/ШахтаПодхват)
                return (Object) б.шахта() instanceof ПроситсяСам п && п.попроситьсяСейчас(б);
            }
            case БОЙ -> {
                // бьёшь злых ночью — «Повоюем», как кнопкой колеса (ветка «Бой» нужна)
                if (!Воюет.ночь(ты.level()) || б.level() != ты.level() || !OpenSkills.бой() || Воюет.включён(б)) return false;
                Воюет.начать(б, ты);
                return true;
            }
            default -> { return false; }
        }
    }

    /** Шахта беты умеет попроситься с тобой сейчас (mixin/ШахтаПодхват). */
    public interface ПроситсяСам {
        boolean попроситьсяСейчас(BoryaEntity who);
    }

    // ---------- опыт ----------

    private static final Map<String, Double> ДРОБЬ_ОПЫТА = new HashMap<>();

    /**
     * Любимое дело хозяина (≥25%) — опыта ветке в полтора раза больше (дробь копится).
     * Огород — Садовничество, ферма — Животноводство, шахта и бой — их ветки. Мало данных или выкл — как было.
     */
    public static synchronized int опыт(Дело д, int сколько) {
        if (сколько <= 0) return сколько;
        MinecraftServer сервер = net.donila.friend.skills.WorldSkills.сервер();
        UUID кто = Хозяева.навыкиЧьи();
        if (кто == null) кто = net.donila.friend.skills.WorldSkills.первый();
        if (сервер == null || кто == null || доля(сервер, кто, д) < ЛЮБИМОЕ) return сколько;
        String ключ = кто + "/" + д.имя;
        double всего = ДРОБЬ_ОПЫТА.getOrDefault(ключ, 0.0) + сколько * 0.5;
        int плюс = (int) всего;
        ДРОБЬ_ОПЫТА.put(ключ, всего - плюс);
        return сколько + плюс;
    }

    /** Занятие, которое умеет «посмотреть сейчас». */
    public interface Торопится {
        void поторопить();
    }

    private static boolean торопить(BoryaEntity б, Class<? extends Task> какое) {
        Task т = б.tasks().найти(какое);
        if (!(т instanceof Торопится т2)) return false;
        т2.поторопить();
        return true;
    }

    // ---------- окно настроек ----------

    /** S2C: выкл (0/1), всего очков, доли дел ×1000 по порядку Дело.values() */
    public record Сейчас(int[] значения) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Сейчас> TYPE = new CustomPacketPayload.Type<>(McFriend.id("habits_now"));
        public static final StreamCodec<FriendlyByteBuf, Сейчас> CODEC = CustomPacketPayload.codec(Сейчас::write, Сейчас::read);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.значения.length);
            for (int з : this.значения) buf.writeVarInt(з);
        }

        private static Сейчас read(FriendlyByteBuf buf) {
            int n = Math.min(64, buf.readVarInt());
            int[] з = new int[n];
            for (int i = 0; i < n; i++) з[i] = buf.readVarInt();
            return new Сейчас(з);
        }
    }

    /** C2S: 0 — подстраиваться выкл, 1 — вкл, 2 — забыть */
    public record Меняю(int что) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Меняю> TYPE = new CustomPacketPayload.Type<>(McFriend.id("habits_set"));
        public static final StreamCodec<FriendlyByteBuf, Меняю> CODEC = CustomPacketPayload.codec((м, buf) -> buf.writeVarInt(м.что()), buf -> new Меняю(buf.readVarInt()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static int[] сейчас(ServerPlayer ты) {
        MinecraftServer сервер = ты.level().getServer();
        Игрок и = память(сервер).игрок(ты.getUUID(), время(сервер), false);
        int[] з = new int[2 + Дело.values().length];
        if (и == null) return з;
        double всего = 0;
        for (double о : и.очки) всего += о;
        з[0] = и.выкл ? 1 : 0;
        з[1] = (int) Math.round(всего);
        for (int i = 0; i < и.очки.length; i++) з[2 + i] = всего <= 0 ? 0 : (int) Math.round(1000 * и.очки[i] / всего);
        return з;
    }

    public static void послать(ServerPlayer ты) {
        if (ты == null || !ServerPlayNetworking.canSend(ты, Сейчас.TYPE)) return;
        ServerPlayNetworking.send(ты, new Сейчас(сейчас(ты)));
    }

    public static void поменять(ServerPlayer ты, int что) {
        MinecraftServer сервер = ты.level().getServer();
        Привычки п = память(сервер);
        Игрок и = п.игрок(ты.getUUID(), время(сервер), true);
        if (что == 2) {
            java.util.Arrays.fill(и.очки, 0.0);
            СВЕЖЕЕ_У.remove(ты.getUUID());
        } else {
            и.выкл = что == 0;
        }
        п.setDirty();
        McFriend.LOGGER.info("Боря: привычки — {}: {}", ты.getName().getString(), что == 2 ? "забыть" : что == 0 ? "не подстраиваться" : "подстраиваться");
        послать(ты);
    }

    public static synchronized void регистрация() {
        if (зарегистрировано) return;
        зарегистрировано = true;
        PlayerBlockBreakEvents.AFTER.register((мир, игрок, где, s, вещь) -> {
            if (мир instanceof ServerLevel м && игрок instanceof ServerPlayer ты) сломал(м, ты, где, s);
        });
        UseBlockCallback.EVENT.register((игрок, мир, рука, луч) -> {
            if (мир instanceof ServerLevel м && игрок instanceof ServerPlayer ты && !ты.isSpectator()) нажал(м, ты, ты.getItemInHand(рука), луч.getBlockPos());
            return InteractionResult.PASS;
        });
        UseEntityCallback.EVENT.register((игрок, мир, рука, кто, луч) -> {
            if (мир instanceof ServerLevel && игрок instanceof ServerPlayer ты && кто instanceof Animal зверь) {
                ItemStack s = ты.getItemInHand(рука);
                if (зверь.isFood(s)) заметить(ты, Дело.ФЕРМА, 2.0, зверь.blockPosition());
                else if (s.is(Items.LEAD)) заметить(ты, Дело.ФЕРМА, 1.0, зверь.blockPosition());
            }
            return InteractionResult.PASS;
        });
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((мир, кто, убит, урон) -> {
            if (кто instanceof ServerPlayer ты && убит instanceof Monster) заметить(ты, Дело.БОЙ, 3.0, убит.blockPosition());
        });
        ServerTickEvents.END_SERVER_TICK.register(сервер -> {
            if (сервер.getTickCount() % 20 == 7) секунда(сервер);
        });
        PayloadTypeRegistry.clientboundPlay().register(Сейчас.TYPE, Сейчас.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Меняю.TYPE, Меняю.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Меняю.TYPE, (м, контекст) -> контекст.server().execute(() -> поменять(контекст.player(), м.что())));
    }
}
