package net.donila.friend.wood;

import java.util.*;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Решение 09.12 («а»): колесо → «Добудь дерева» → порода из тех, что растут рядом с тобой.
 * Порода живёт при просьбе (Request), пока Боря её выполняет; после перезахода порода читается из NBT просьбы (mixin ПородаВПамяти).
 */
public final class ПородыДров {
    public static final String ID = "порода:";
    static final int РАДИУС = 48;
    static final String ДЕРЕВО = "Попросить…/Добудь дерева";
    static final Map<String, String> ИМЕНА = Map.ofEntries(
        Map.entry("oak_log", "Дуб"), Map.entry("spruce_log", "Ель"), Map.entry("birch_log", "Берёза"),
        Map.entry("jungle_log", "Тропическое"), Map.entry("acacia_log", "Акация"), Map.entry("dark_oak_log", "Тёмный дуб"),
        Map.entry("mangrove_log", "Мангровое"), Map.entry("cherry_log", "Вишня"),
        Map.entry("crimson_stem", "Багровый стебель"), Map.entry("warped_stem", "Искажённый стебель"));
    static final Map<Request, Block> ПОРОДА = Collections.synchronizedMap(new WeakHashMap<>());
    public static final ThreadLocal<Boolean> КАК_ЕСТЬ = ThreadLocal.withInitial(() -> false);
    /** Порода, выбранная в колесе, пока идёт Wheel.выбрал: если поиск деревьев кончился в том же тике, порода уже известна (отметка 5). — агент marks */
    public static final ThreadLocal<Block> ВЫБИРАЮТ = new ThreadLocal<>();

    private ПородыДров() {}

    public static Block порода(Request р) {
        if (р == null) return null;
        Block п = ПОРОДА.get(р);
        if (п == null && ВЫБИРАЮТ.get() != null && !р.себе) { п = ВЫБИРАЮТ.get(); ПОРОДА.put(р, п); }
        return п;
    }
    public static void запомнить(Request р, Block п) { if (р != null && п != null) ПОРОДА.put(р, п); }

    public static String имя(Block п) { String id = BuiltInRegistries.BLOCK.getKey(п).getPath(); return ИМЕНА.getOrDefault(id, id); }
    public static String id(Block п) { return BuiltInRegistries.BLOCK.getKey(п).toString(); }
    public static Block изId(String s) {
        for (Block б : BuiltInRegistries.BLOCK) if (id(б).equals(s)) return б;
        return null;
    }

    /** Породы, растущие рядом: по верхнему не-листу каждого столбца (только загруженные чанки). Сначала самые частые. */
    public static List<Block> рядом(ServerLevel мир, BlockPos где) {
        Map<Block, Integer> сколько = new HashMap<>();
        for (int dx = -РАДИУС; dx <= РАДИУС; dx++) for (int dz = -РАДИУС; dz <= РАДИУС; dz++) {
            int x = где.getX() + dx, z = где.getZ() + dz;
            if (!мир.hasChunk(x >> 4, z >> 4)) continue;
            int y = мир.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            BlockState s = мир.getBlockState(new BlockPos(x, y, z));
            if (Trees.бревно(s)) сколько.merge(s.getBlock(), 1, Integer::sum);
        }
        List<Block> все = new ArrayList<>(сколько.keySet());
        все.sort((a, b) -> сколько.get(b) - сколько.get(a));
        return все;
    }

    /** Переделать ответы колеса: «Добудь дерева» (и «16/32/64…») — в папку с породами. Меньше двух пород рядом — как было. */
    public static List<WheelShow.Ответ> вПороды(List<WheelShow.Ответ> ответы, ServerLevel мир, BlockPos где, BoryaEntity боря) {
        Request р = боря.дрова();
        if (р != null && р.идёт() && !р.себе) return ответы;
        boolean естьКнопка = ответы.stream().anyMatch(о -> о.id().equals("дерево") && о.можно() && о.папка().equals("Попросить…"));
        boolean естьСчёт = ответы.stream().anyMatch(о -> о.id().startsWith("дерево:") && о.папка().equals(ДЕРЕВО));
        if (!естьКнопка && !естьСчёт) return ответы;
        List<Block> породы = рядом(мир, где);
        if (породы.size() < 2) return ответы;
        List<WheelShow.Ответ> новые = new ArrayList<>();
        for (WheelShow.Ответ о : ответы) {
            if (естьКнопка && о.id().equals("дерево")) {
                новые.add(new WheelShow.Ответ("дерево", "Любое", true, "", ДЕРЕВО));
                for (Block п : породы) новые.add(new WheelShow.Ответ(ID + id(п), имя(п), true, "", ДЕРЕВО));
            } else if (естьСчёт && о.id().startsWith("дерево:")) {
                новые.add(new WheelShow.Ответ(о.id(), о.текст(), true, "", ДЕРЕВО + "/Любое"));
                for (Block п : породы) новые.add(new WheelShow.Ответ(ID + id(п) + "|" + о.id().substring(7), о.текст(), true, "", ДЕРЕВО + "/" + имя(п)));
            } else новые.add(о);
        }
        return новые;
    }

    /** «порода:minecraft:birch_log|32» → {порода, "дерево:32"}; без числа → "дерево". */
    public static Object[] разобрать(String id) {
        String хвост = id.substring(ID.length());
        int ч = хвост.indexOf('|');
        Block п = изId(ч < 0 ? хвост : хвост.substring(0, ч));
        return new Object[]{п, ч < 0 ? "дерево" : "дерево:" + хвост.substring(ч + 1)};
    }

    public static List<Trees.Дерево> отобрать(Request р, List<Trees.Дерево> найдено) {
        Block п = порода(р);
        if (п == null) return найдено;
        List<Trees.Дерево> свои = найдено.stream().filter(д -> д.порода() == п).toList();
        McFriend.LOGGER.info("Боря: дрова — просили {}: подходит {} из {}", имя(п), свои.size(), найдено.size());
        return свои;
    }
}
