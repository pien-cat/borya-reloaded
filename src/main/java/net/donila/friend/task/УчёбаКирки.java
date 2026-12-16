package net.donila.friend.task;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.minecraft.resources.Identifier;

/**
 * Живая игра 08.12: игрок не понял, что для учёбы кирке руду надо добывать самому.
 * Теперь, пока Боря не умеет копать, про новую для учёбы руду он не просто «вон уголь», а подходит к ней
 * и просит: «Покажи, как добывать уголь». После добычи говорит, сколько ещё (нужны 2 разные руды).
 * Повтор той же руды — «это я уже видел, покажи другую».
 * Отметки 3–4 (10.12): руда засчитывается и без показа — любая, что ты добыла в 20 бл от Бори у него на глазах;
 * «уже видел» — раз в минуту и раз на жилу; после двух руд говорит, сколько минут вместе в шахте осталось, и новых не просит.
 */
public final class УчёбаКирки {
    public static final Identifier ПРОСИТ = McFriend.id("mine_teach_ask");
    public static final Identifier ПОНЯЛ1 = McFriend.id("mine_teach_got1");
    public static final Identifier ПОНЯЛ2 = McFriend.id("mine_teach_got2");
    public static final Identifier ГОТОВ = McFriend.id("mine_teach_ready");
    public static final Identifier УЖЕ = McFriend.id("mine_teach_same");
    /** Показы, в которых Боря просит научить: подходит к руде и ждёт дольше. */
    public static final Map<Object, Boolean> УЧИТ = Collections.synchronizedMap(new WeakHashMap<>());
    public static final ThreadLocal<Integer> БЫЛО = new ThreadLocal<>();

    private УчёбаКирки() {}

    /** Эту руду Боре ещё нужно увидеть в твоих руках. После двух руд новых не просит (отметка 4, 10.12). */
    public static boolean нужна(ПодЗемлёй.Руда р) {
        return р != null && OpenSkills.шахта() && !Кирка.умеет() && MineProgress.рудыУчёбы().size() < 2
            && !MineProgress.рудыУчёбы().contains(р.метка);
    }

    /** «Это я уже видел» — не чаще раза в минуту и раз на жилу (живая игра 10.12: ~12 раз за минуту на одной жиле). */
    private static final Map<BoryaEntity, long[]> УЖЕ_БЫЛО = Collections.synchronizedMap(new WeakHashMap<>());

    public static boolean ужеМожно(BoryaEntity who, net.minecraft.core.BlockPos где) {
        long сейчас = who.level().getGameTime();
        long[] было = УЖЕ_БЫЛО.get(who);
        if (было != null) {
            long dx = где.getX() - было[1], dy = где.getY() - было[2], dz = где.getZ() - было[3];
            boolean таЖила = dx * dx + dy * dy + dz * dz <= 25;
            if (сейчас - было[0] < 1200L || таЖила) return false;
        }
        УЖЕ_БЫЛО.put(who, new long[]{сейчас, где.getX(), где.getY(), где.getZ()});
        return true;
    }

    /** Сколько ещё быть вместе в шахте до учёбы (Кирка.пораУчиться: 12000 тиков и 2 руды, иначе 36000), словами: «7 минут». */
    public static String осталосьМинут() {
        long нужно = MineProgress.рудыУчёбы().size() >= 2 ? 12000L : 36000L;
        long тиков = Math.max(0L, нужно - MineProgress.вместеВШахте());
        long м = Math.max(1L, (тиков + 1199L) / 1200L);
        long д = м % 100, е = м % 10;
        String слово = д >= 11 && д <= 14 ? "минут" : е == 1 ? "минуту" : е >= 2 && е <= 4 ? "минуты" : "минут";
        return м + " " + слово;
    }

    public static void реплики() {
        for (Identifier вид : List.of(ПРОСИТ, ПОНЯЛ1, ПОНЯЛ2, ГОТОВ, УЖЕ)) {
            if (Lines.сколько(вид) > 0) continue;
            String файл = "assets/mcfriend/lines/" + вид.getPath() + ".md";
            try (InputStream in = Lines.class.getClassLoader().getResourceAsStream(файл)) {
                if (in == null) { McFriend.LOGGER.warn("Боря: нет файла реплик {}", файл); continue; }
                List<String> строки = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList();
                Method м = Lines.class.getDeclaredMethod("разобрать", Identifier.class, List.class);
                м.setAccessible(true);
                м.invoke(null, вид, строки);
            } catch (Exception e) {
                McFriend.LOGGER.warn("Боря: реплики {} не разобрались: {}", файл, e.toString());
            }
        }
    }

    /** Перед показом: «вон уголь» → «покажи, как добывать уголь». */
    public static void передПоказом(BoryaEntity who) {
        ПодЗемлёй.Показ п = who.подЗемлёй().ждёт();
        if (п == null || !Lines.ШАХТА_ЗАМЕТИЛ.equals(п.вид())) return;
        ПодЗемлёй.Руда р = ПодЗемлёй.руда(who.level().getBlockState(п.где()));
        if (!нужна(р)) return;
        реплики();
        if (Lines.сколько(ПРОСИТ) == 0) return;
        who.said().забыть(ПРОСИТ); // про каждую новую руду — заново, без паузы между фразами
        try {
            Field ф = ПодЗемлёй.class.getDeclaredField("ждёт");
            ф.setAccessible(true);
            ф.set(who.подЗемлёй(), new ПодЗемлёй.Показ(п.где(), п.точка(), ПРОСИТ, Set.of(), Map.of("руда", р.название, "где", ""), п.когда(), "радость", "радость", п.откуда()));
            McFriend.LOGGER.info("Боря: учёба кирке — прошу показать, как добывать {}", р.метка);
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.warn("Боря: учёба кирке — показ не подменить: {}", e.toString());
        }
    }

    static Object поле(Object о, String имя) throws ReflectiveOperationException {
        Field ф = о.getClass().getDeclaredField(имя);
        ф.setAccessible(true);
        return ф.get(о);
    }

    static void поставить(Object о, String имя, Object что) throws ReflectiveOperationException {
        Field ф = о.getClass().getDeclaredField(имя);
        ф.setAccessible(true);
        ф.set(о, что);
    }
}
