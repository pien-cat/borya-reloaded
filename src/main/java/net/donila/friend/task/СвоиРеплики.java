package net.donila.friend.task;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.resources.Identifier;

/** Подгрузка своих файлов реплик (assets/mcfriend/lines/*.md) и «сказать без паузы». */
public final class СвоиРеплики {
    private СвоиРеплики() {}

    public static void загрузить(Identifier... виды) {
        for (Identifier вид : виды) {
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

    public static boolean сказать(BoryaEntity who, Identifier вид, Object чья) {
        загрузить(вид);
        who.said().забыть(вид);
        return Remark.сказать(who, вид, чья);
    }
}
