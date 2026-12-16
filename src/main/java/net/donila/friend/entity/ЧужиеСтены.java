package net.donila.friend.entity;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.talk.Lines;
import net.minecraft.resources.Identifier;

/** Кого из Борь замуровал чужой игрок (решение 08.12). */
public final class ЧужиеСтены {
    public static final Identifier ЗАЧЕМ = McFriend.id("walled_stranger_why");
    public static final Identifier ЛОМАЮ = McFriend.id("walled_stranger_break");
    private static final Map<BoryaEntity, UUID> ЧУЖОЙ = Collections.synchronizedMap(new WeakHashMap<>());

    private ЧужиеСтены() {}

    public static UUID чужой(BoryaEntity who) { return ЧУЖОЙ.get(who); }
    public static UUID запомнить(BoryaEntity who, UUID кто) { return ЧУЖОЙ.put(who, кто); }
    public static void забыть(BoryaEntity who) { ЧУЖОЙ.remove(who); }

    public static void реплики() {
        for (Identifier вид : List.of(ЗАЧЕМ, ЛОМАЮ)) {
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
}
