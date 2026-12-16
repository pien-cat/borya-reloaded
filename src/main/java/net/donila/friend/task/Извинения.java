package net.donila.friend.task;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Pattern;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.drop.Drops;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Карточка 293 «извиниться перед Борей». Пока Боря злится (обида — минута после стены, воды, печки,
 * отобранной добычи, ударов во сне) или дуется на тебя, помириться можно:
 *  — словом: в чат «прости», «извини», «сорри», «прошу прощения», «виновата» (Боря ближе 16 бл);
 *  — цветком: брось любой цветок, он подберёт;
 *  — вкусным: печенье, торт, тыквенный пирог, мёд, ягоды, яблоко, арбуз, золотая морковь/яблоко;
 *  — поклоном: присядь 3 раза за 3 секунды ближе 5 бл, глядя на него.
 * Обида и «дуется» снимаются сразу, злой отказ и «дать сдачи» отменяются, Боря отвечает фразой.
 * Пока он замурован, не простит: «Сначала выпусти». Не злится — на «прости» спросит «А за что?».
 */
public final class Извинения {
    static final Pattern СЛОВА = Pattern.compile(
            "(?iu)(^|[^\\p{L}])(прост(и|ите)|извин(и|ите|яюсь)|сорри|сорян|sorry|прощени[ея]|винова(т|та|ты))([^\\p{L}]|$)");
    static final double СЛЫШИТ = 16.0;
    static final double ПОКЛОН_БЛИЖЕ = 5.0;
    static final int ПОКЛОНОВ = 3;
    static final long ПОКЛОН_ЗА = 60L;
    static final Set<String> ВКУСНОЕ = Set.of("cookie", "cake", "pumpkin_pie", "honey_bottle", "sweet_berries", "glow_berries",
            "apple", "melon_slice", "golden_carrot", "golden_apple", "enchanted_golden_apple");
    private static final Map<BoryaEntity, Long> ЗА_ЧТО = new WeakHashMap<>();
    private static final Map<BoryaEntity, Long> ВЫПУСТИ = new WeakHashMap<>();
    private static final Map<Player, Поклоны> ПОКЛОНЫ = new WeakHashMap<>();
    private static boolean зарегистрирован;

    private Извинения() {
    }

    public static synchronized void регистрация() {
        if (зарегистрирован) return;
        зарегистрирован = true;
        ServerMessageEvents.CHAT_MESSAGE.register((сообщение, кто, как) -> словом(кто, сообщение.decoratedContent().getString()));
    }

    public static boolean извинение(String текст) {
        return текст != null && СЛОВА.matcher(текст).find();
    }

    public static void словом(ServerPlayer кто, String текст) {
        if (!извинение(текст) || !(кто.level() instanceof ServerLevel мир)) return;
        List<BoryaEntity> рядом = мир.getEntitiesOfClass(BoryaEntity.class, кто.getBoundingBox().inflate(СЛЫШИТ),
                б -> б.isAlive() && б.distanceTo((Entity)кто) <= СЛЫШИТ && net.donila.friend.entity.Хозяева.свой(б, кто));
        for (BoryaEntity б : рядом) извиниться(б, кто, Как.СЛОВОМ);
    }

    /** После того как Боря подобрал вещь (BoryaEntity.взял). */
    public static void подарок(BoryaEntity б, Drops.Taken взято) {
        if (взято == null || взято.from() == null || б.level().isClientSide()) return;
        ItemStack что = взято.what();
        if (Цветы.вид(что) != null) извиниться(б, взято.from(), Как.ЦВЕТКОМ);
        else if (ВКУСНОЕ.contains(BuiltInRegistries.ITEM.getKey(что.getItem()).getPath())) извиниться(б, взято.from(), Как.ВКУСНЫМ);
    }

    /** Каждый тик Бори: считает приседания игроков рядом. */
    public static void тик(BoryaEntity б) {
        if (!(б.level() instanceof ServerLevel мир) || !б.isAlive()) return;
        long сейчас = мир.getGameTime();
        for (ServerPlayer игрок : мир.players()) {
            if (игрок.isSpectator() || игрок.distanceTo((Entity)б) > ПОКЛОН_БЛИЖЕ) continue;
            Поклоны п = ПОКЛОНЫ.computeIfAbsent(игрок, k -> new Поклоны());
            if (п.тик == сейчас) continue; // второй Боря в тот же тик
            п.тик = сейчас;
            boolean сидит = игрок.isShiftKeyDown();
            if (!злитсяНа(б, игрок)) п.n = 0;
            else if (сидит && !п.сидел && глядитНа(игрок, б)) {
                п.когда[п.n % ПОКЛОНОВ] = сейчас;
                п.n++;
                if (п.n >= ПОКЛОНОВ && сейчас - п.когда[п.n % ПОКЛОНОВ] <= ПОКЛОН_ЗА) {
                    п.n = 0;
                    извиниться(б, игрок, Как.ПОКЛОНОМ);
                }
            }
            п.сидел = сидит;
        }
    }

    static boolean глядитНа(Player игрок, BoryaEntity б) {
        Vec3 взгляд = игрок.getViewVector(1.0f);
        Vec3 к = б.position().add(0.0, б.getBbHeight() * 0.5, 0.0).subtract(игрок.getEyePosition()).normalize();
        return взгляд.dot(к) > 0.7;
    }

    public static boolean злитсяНа(BoryaEntity б, Player кто) {
        return б.злится() || б.дуетсяНа((Entity)кто);
    }

    public enum Как { СЛОВОМ, ЦВЕТКОМ, ВКУСНЫМ, ПОКЛОНОМ }

    /** true — простил. */
    public static boolean извиниться(BoryaEntity б, Player кто, Как как) {
        long сейчас = б.level().getGameTime();
        if (!злитсяНа(б, кто)) {
            if (как == Как.СЛОВОМ && сейчас - ЗА_ЧТО.getOrDefault(б, -10000L) > 600L) {
                ЗА_ЧТО.put(б, сейчас);
                б.bubble().сказать("А за что?");
            }
            return false;
        }
        if (б.tasks().current() instanceof Замурован) {
            if (сейчас - ВЫПУСТИ.getOrDefault(б, -10000L) > 100L) {
                ВЫПУСТИ.put(б, сейчас);
                б.bubble().сказать("Сначала выпусти меня, потом извиняйся.");
            }
            McFriend.LOGGER.info("Боря: извинение {} — не принял, замурован", как);
            return false;
        }
        б.обиделсяДо(сейчас);
        б.дуться(кто, сейчас);
        б.злойОтказал(-1L);
        сдачиЗабыть(б);
        б.bubble().сказать(switch (как) {
            case СЛОВОМ -> "Ладно… Проехали.";
            case ЦВЕТКОМ -> "Это мне? Ну… ладно, мир.";
            case ВКУСНЫМ -> "Вкусно. Ладно, больше не дуюсь.";
            case ПОКЛОНОМ -> "Да встань ты, встань. Мир.";
        });
        McFriend.LOGGER.info("Боря: извинение {} от {} — простил", как, кто.getName().getString());
        return true;
    }

    private static Field сдачиКому, сдачиС;

    private static void сдачиЗабыть(BoryaEntity б) {
        try {
            if (сдачиКому == null) {
                сдачиКому = BoryaEntity.class.getDeclaredField("сдачиКому");
                сдачиКому.setAccessible(true);
                сдачиС = BoryaEntity.class.getDeclaredField("сдачиДогоняетС");
                сдачиС.setAccessible(true);
            }
            сдачиКому.set(б, null);
            сдачиС.setLong(б, -1L);
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.warn("Боря: извинение — сдачи не сбросить: {}", e.toString());
        }
    }

    private static final class Поклоны {
        final long[] когда = new long[ПОКЛОНОВ];
        int n;
        boolean сидел;
        long тик = -1L;
    }
}
