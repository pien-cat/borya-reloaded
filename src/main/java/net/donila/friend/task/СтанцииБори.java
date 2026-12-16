package net.donila.friend.task;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

/**
 * Помощник mixin'ов СтанцияНеДоступна и ПечкуВерни (T14). Лежит в пакете task: здесь видны пакетные классы
 * Мастерская и Плавильня; закрытые поля читаются рефлексией.
 *
 * D4: если Боря не дошёл до верстака или печки (обложили блоками), он говорит об этом игроку и минуту
 *     не планирует дела у этой станции — раньше молча шёл туда снова и снова.
 *     Доработка D4 (7 декабря): закрытый верстак не находится поиском «верстак рядом» — Боря ставит себе новый;
 *     если станция снова недоступна сразу после паузы, пауза удваивается (до 20 минут); фраза — только при первой
 *     неудаче подряд или не чаще раза в 10 минут. Удачный заход к станции сбрасывает счёт.
 * D3: если игрок сломал печку Бори и подобрал её, Боря просит вернуть печку и берёт её, когда игрок бросит;
 *     просьба вернуть руду без печки звучит без слов «в печку».
 */
public final class СтанцииБори {
    public static final Identifier НЕ_ПОДОЙТИ_ВЕРСТАК = McFriend.id("station_unreachable_bench");
    public static final Identifier НЕ_ПОДОЙТИ_ПЕЧКА = McFriend.id("station_unreachable_furnace");
    public static final Identifier ПЕЧКУ_ВЕРНИ = McFriend.id("furnace_give_back");
    public static final Identifier РУДУ_ВЕРНИ_БЕЗ_ПЕЧКИ = McFriend.id("furnace_give_ore_gone");
    private static final List<Identifier> СВОИ = List.of(НЕ_ПОДОЙТИ_ВЕРСТАК, НЕ_ПОДОЙТИ_ПЕЧКА, ПЕЧКУ_ВЕРНИ, РУДУ_ВЕРНИ_БЕЗ_ПЕЧКИ);
    /** сколько тиков не пробовать станцию, до которой не дошёл */
    public static final long ЗАКРЫТА_НА = 1200L;
    /** сколько тиков ждать, что игрок бросит печку */
    public static final long ПЕЧКУ_ЖДЁТ = 2400L;

    /** Боря → (станция → до какого тика не пробовать) */
    private static final Map<UUID, Map<BlockPos, Long>> ЗАКРЫТЫ = new HashMap<>();
    /** Боря → (станция → сколько раз подряд не дошёл) */
    private static final Map<UUID, Map<BlockPos, Integer>> ПОДРЯД = new HashMap<>();
    /** Боря → (станция → когда последний раз сказал игроку) */
    private static final Map<UUID, Map<BlockPos, Long>> СКАЗАЛ = new HashMap<>();
    /** не повторять фразу про ту же станцию чаще, тиков */
    public static final long ФРАЗА_НЕ_ЧАЩЕ = 12000L;
    /** пауза не длиннее, тиков */
    public static final long ЗАКРЫТА_МАКС = 24000L;
    /** Боря → станция, про которую в планах уже написал в журнал (чтобы не писать каждый тик) */
    private static final Map<UUID, BlockPos> ПРОПУСК_ЗАПИСАН = new HashMap<>();

    private static Object мастерскаяДо, плавильняДо;
    private static BlockPos ПОИСК_ЗАПИСАН;
    private static boolean сломанаСвоя; private static UUID сломалКто; private static BlockPos сломана;

    private СтанцииБори() {}

    // ---------- рефлексия ----------
    private static Object поле(Object o, Class<?> c, String имя) {
        try { Field f = c.getDeclaredField(имя); f.setAccessible(true); return f.get(o); }
        catch (ReflectiveOperationException e) { McFriend.LOGGER.warn("Боря: станции — нет поля {}.{}: {}", c.getSimpleName(), имя, e.toString()); return null; }
    }

    /** свои реплики: Lines.load знает только встроенные виды, поэтому разбираем свои файлы сами */
    private static void реплики() {
        for (Identifier вид : СВОИ) {
            if (Lines.сколько(вид) > 0) continue;
            String файл = "assets/mcfriend/lines/" + вид.getPath() + ".md";
            try (InputStream in = Lines.class.getClassLoader().getResourceAsStream(файл)) {
                if (in == null) { McFriend.LOGGER.warn("Боря: станции — нет файла реплик {}", файл); continue; }
                List<String> строки = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList();
                Method м = Lines.class.getDeclaredMethod("разобрать", Identifier.class, List.class);
                м.setAccessible(true);
                м.invoke(null, вид, строки);
            } catch (Exception e) {
                McFriend.LOGGER.warn("Боря: станции — реплики {} не разобрались: {}", файл, e.toString());
            }
        }
    }

    private static void сказать(BoryaEntity who, Identifier вид, Player кому) {
        реплики();
        boolean сказал = кому != null && who.ответить(вид, кому);
        McFriend.LOGGER.info("Боря: станции — фраза {} {}", вид.getPath(), сказал ? "сказал тебе" : кому == null ? "некому сказать" : "не сказал (занят другой фразой)");
    }

    // ---------- D4: станция недоступна ----------
    private static void закрыть(BoryaEntity who, ServerLevel мир, BlockPos где, boolean верстак) {
        if (где == null) return;
        BlockPos п = где.immutable();
        UUID id = who.getUUID();
        long сейчас = мир.getGameTime();
        int раз = ПОДРЯД.computeIfAbsent(id, k -> new HashMap<>()).merge(п, 1, Integer::sum);
        long пауза = Math.min(ЗАКРЫТА_МАКС, ЗАКРЫТА_НА << Math.min(раз - 1, 5));
        ЗАКРЫТЫ.computeIfAbsent(id, k -> new HashMap<>()).put(п, сейчас + пауза);
        ПРОПУСК_ЗАПИСАН.remove(id);
        Map<BlockPos, Long> сказал = СКАЗАЛ.computeIfAbsent(id, k -> new HashMap<>());
        Long было = сказал.get(п);
        boolean говорить = раз == 1 || было == null || сейчас - было >= ФРАЗА_НЕ_ЧАЩЕ;
        McFriend.LOGGER.info("Боря: станции — не подойти к {} {} ({}-й раз подряд), не пробую {} тиков{}", верстак ? "верстаку" : "печке",
                где.toShortString(), раз, пауза, говорить ? "" : "; игроку уже говорил");
        if (!говорить) return;
        сказал.put(п, сейчас);
        сказать(who, верстак ? НЕ_ПОДОЙТИ_ВЕРСТАК : НЕ_ПОДОЙТИ_ПЕЧКА, ДеревянныеВещи.тыРядом(who));
    }

    /** до станции дошёл и поработал — счёт неудач подряд сбросить */
    private static void дошёл(BoryaEntity who, BlockPos где) {
        if (где == null) return;
        Map<BlockPos, Integer> м = ПОДРЯД.get(who.getUUID());
        if (м != null && м.remove(где.immutable()) != null)
            McFriend.LOGGER.info("Боря: станции — до {} снова дошёл, счёт неудач сброшен", где.toShortString());
    }

    /** закрыта ли станция для кого-нибудь из Борь (поиск «верстак рядом» не знает, кто ищет) */
    private static boolean закрытаХотьКому(BlockPos где, long сейчас) {
        for (Map<BlockPos, Long> м : ЗАКРЫТЫ.values()) { Long до = м.get(где); if (до != null && до >= сейчас) return true; }
        return false;
    }

    /**
     * RETURN ДеревянныеВещи.верстакРядом: если ближайший верстак закрыт (до него не дойти), искать другой;
     * нет другого — null, и Боря ставит новый верстак. Поиск — копия исходного, с пропуском закрытых.
     */
    public static BlockPos верстакНеЗакрытый(ServerLevel мир, BlockPos где, BlockPos нашёл) {
        if (нашёл == null || ЗАКРЫТЫ.isEmpty()) return нашёл;
        long сейчас = мир.getGameTime();
        if (!закрытаХотьКому(нашёл, сейчас)) return нашёл;
        BlockPos лучший = null;
        double ближе = 1024.0;
        int даль = 32;
        for (int кx = SectionPos.blockToSectionCoord(где.getX() - даль); кx <= SectionPos.blockToSectionCoord(где.getX() + даль); ++кx)
            for (int кz = SectionPos.blockToSectionCoord(где.getZ() - даль); кz <= SectionPos.blockToSectionCoord(где.getZ() + даль); ++кz) {
                LevelChunk кусок = мир.getChunkSource().getChunkNow(кx, кz);
                if (кусок == null) continue;
                LevelChunkSection[] части = кусок.getSections();
                for (int ч = 0; ч < части.length; ++ч) {
                    LevelChunkSection часть = части[ч];
                    int низ = SectionPos.sectionToBlockCoord(кусок.getMinSectionY() + ч);
                    if (часть == null || часть.hasOnlyAir() || Math.abs(низ + 8 - где.getY()) > 24
                            || !часть.maybeHas(st -> st.is(Blocks.CRAFTING_TABLE))) continue;
                    for (int x = 0; x < 16; ++x) for (int y = 0; y < 16; ++y) for (int z = 0; z < 16; ++z) {
                        if (!часть.getBlockState(x, y, z).is(Blocks.CRAFTING_TABLE)) continue;
                        BlockPos p = new BlockPos(SectionPos.sectionToBlockCoord(кx) + x, низ + y, SectionPos.sectionToBlockCoord(кz) + z);
                        double д = p.distSqr((Vec3i) где);
                        if (д > ближе || закрытаХотьКому(p, сейчас)) continue;
                        ближе = д; лучший = p;
                    }
                }
            }
        if (!нашёл.equals(ПОИСК_ЗАПИСАН)) {
            ПОИСК_ЗАПИСАН = нашёл;
            McFriend.LOGGER.info("Боря: станции — верстак {} закрыт, вместо него {}", нашёл.toShortString(), лучший == null ? "нет другого (поставлю новый)" : лучший.toShortString());
        }
        return лучший;
    }

    public static boolean закрыта(BoryaEntity who, BlockPos где) {
        if (где == null) return false;
        Map<BlockPos, Long> м = ЗАКРЫТЫ.get(who.getUUID());
        if (м == null) return false;
        long сейчас = who.level().getGameTime();
        м.values().removeIf(до -> до < сейчас);
        return м.containsKey(где);
    }

    /** HEAD ДелаетВещи.делает / плавит: запомнить, какая мастерская или плавильня шла */
    public static void доСтанции(ДелаетВещи д) {
        мастерскаяДо = поле(д, ДелаетВещи.class, "мастерская");
        плавильняДо = поле(д, ДелаетВещи.class, "плавильня");
    }

    /** TAIL ДелаетВещи.делает / плавит: если станция кончилась неудачей «не дошёл», отметить её */
    public static void послеСтанции(ДелаетВещи д, BoryaEntity who, ServerLevel мир) {
        Object м = мастерскаяДо, п = плавильняДо;
        мастерскаяДо = null; плавильняДо = null;
        if (м instanceof Мастерская ма && поле(д, ДелаетВещи.class, "мастерская") == null) {
            BlockPos в = (BlockPos) поле(ма, Мастерская.class, "верстак");
            if (ма.почему != null && ма.почему.startsWith("не дошёл")) закрыть(who, мир, в, true); else дошёл(who, в);
        }
        if (п instanceof Плавильня пл && поле(д, ДелаетВещи.class, "плавильня") == null) {
            BlockPos в = (BlockPos) поле(пл, Плавильня.class, "печка");
            if (пл.почему != null && пл.почему.startsWith("не дошёл")) закрыть(who, мир, в, false); else дошёл(who, в);
        }
    }

    /** RETURN планировщика: шаг ДЕЛАЕТ у закрытого верстака или ПЛАВИТ у закрытой печки — пока не планировать */
    public static boolean пропустить(ДелаетВещи д, BoryaEntity who, Object шаг) {
        if (шаг == null) return false;
        String имя = шаг.toString();
        BlockPos где;
        if ("ДЕЛАЕТ".equals(имя)) где = (BlockPos) поле(д, ДелаетВещи.class, "верстак");
        else if ("ПЛАВИТ".equals(имя)) где = (BlockPos) поле(д, ДелаетВещи.class, "печка");
        else return false;
        if (!закрыта(who, где)) return false;
        if (!где.equals(ПРОПУСК_ЗАПИСАН.put(who.getUUID(), где)))
            McFriend.LOGGER.info("Боря: станции — {} у {}: туда не подойти, пока не планирую", имя, где.toShortString());
        return true;
    }

    // ---------- D3: печку сломали и подобрали ----------
    /** HEAD ЗапасЖелеза.подобратьСЗемли */
    public static void доПодбора(ЗапасЖелеза ж) {
        сломана = (BlockPos) поле(ж, ЗапасЖелеза.class, "сломана");
        Object своя = поле(ж, ЗапасЖелеза.class, "сломанаСвоя");
        сломанаСвоя = своя instanceof Boolean b && b;
        сломалКто = (UUID) поле(ж, ЗапасЖелеза.class, "сломалКто");
    }

    /** TAIL ЗапасЖелеза.подобратьСЗемли: своя печка не досталась Боре, а у игрока печка есть — попросить */
    public static void послеПодбора(ЗапасЖелеза ж, BoryaEntity who, ServerLevel мир) {
        BlockPos где = сломана; boolean своя = сломанаСвоя; UUID кто = сломалКто;
        сломана = null; сломанаСвоя = false; сломалКто = null;
        if (где == null || !своя || кто == null || ж.печка() != null || Печка.вМешке(who)) return;
        Player ты = мир.getPlayerByUUID(кто);
        if (ты == null || !ты.isAlive() || !естьПечка(ты)) {
            McFriend.LOGGER.info("Боря: станции — своей печки не нашёл: у тебя {}", ты == null ? "нет (ушёл)" : "печки нет");
            return;
        }
        who.хочу("печка", (ItemEntity e) -> e.getItem().is(Items.FURNACE) && e.getOwner() instanceof Player,
                мир.getGameTime() + ПЕЧКУ_ЖДЁТ);
        McFriend.LOGGER.info("Боря: станции — мою печку подобрал ты: прошу вернуть, возьму брошенную {} тиков", ПЕЧКУ_ЖДЁТ);
        сказать(who, ПЕЧКУ_ВЕРНИ, ты);
    }

    private static boolean естьПечка(Player ты) {
        var inv = ты.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.is(Items.FURNACE)) return true;
        }
        return false;
    }

    /** RETURN ЗапасЖелеза.фразаВерни: «верни руду» без слов про печку, если печки уже нет */
    public static Identifier фразаВерни(ЗапасЖелеза ж, Identifier было) {
        if (Lines.ПЕЧКА_ВЕРНИ_РУДУ.equals(было) && ж.плавит() == null) { реплики(); return РУДУ_ВЕРНИ_БЕЗ_ПЕЧКИ; }
        return было;
    }
}
