package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

/**
 * Подсказка узла навыка в стиле Minecraft: тёмный фон, рамка цвета состояния, заголовок, описание с переносом строк.
 * Всегда целиком на экране: переносит строки по ширине экрана, ставит справа или слева от узла, прижимает к краям,
 * а если и так не влезает по высоте — уменьшается. Размер шрифта — не меньше GUI scale (читается как обычные подсказки игры).
 */
@Environment(value=EnvType.CLIENT)
public final class ПодсказкаНавыка {
    public static final int ЗАГОЛОВОК = 1, ТЕКСТ = 0, ЛИНИЯ = 2, МЕЛКО = 3;
    public static final int БЕЛЫЙ = 0xFFFFFF, СЕРЫЙ = 0xA8A8A8, ТЁМНЫЙ = 0x7A7A7A, ЗЕЛЁНЫЙ = 0x55FF55, ЗОЛОТО = 0xFFAA00, ЖЁЛТЫЙ = 0xFFE27A, ГОЛУБОЙ = 0x7FD8FF, КРАСНЫЙ = 0xFF7070;
    /** Цвета рамки: взято, можно взять, нельзя/скоро. */
    public static final int РАМКА_ЗОЛОТО = 0xFFE0B030, РАМКА_ЗЕЛЁНАЯ = 0xFF4CC24C, РАМКА_СЕРАЯ = 0xFF5A5A66;
    private static final int ШИРЕ_НЕ_НАДО = 210;

    private ПодсказкаНавыка() {}

    public record Кусок(String текст, int цвет, int вид) {
        public static Кусок заголовок(String т, int ц) { return new Кусок(т, ц, ЗАГОЛОВОК); }
        public static Кусок текст(String т, int ц) { return new Кусок(т, ц, ТЕКСТ); }
        public static Кусок мелко(String т, int ц) { return new Кусок(т, ц, МЕЛКО); }
        public static Кусок линия() { return new Кусок("", 0, ЛИНИЯ); }
    }

    private record Ряд(String т, int ц, int вид) {}

    /**
     * Нарисовать подсказку. Узел — прямоугольник [x0..x1]×[y0..y1] в пикселях окна (реальных).
     * f — сколько пикселей окна на точку шрифта у самого окна навыков; меньше GUI scale не берём.
     * рост — 0..1 (анимация появления).
     */
    public static void нарисовать(GuiGraphicsExtractor g, Font шрифт, List<Кусок> куски, int рамка, double x0, double y0, double x1, double y1, double f, double рост) {
        if (рост <= 0.01 || куски.isEmpty()) return;
        Window окно = Minecraft.getInstance().getWindow();
        double gs = окно.getGuiScale();
        double W = окно.getWidth(), H = окно.getHeight();
        double ф = Math.max(f, gs);
        List<Ряд> ряды = null;
        int ш = 0, в = 0;
        for (int попытка = 0; попытка < 6; попытка++) {
            int можно = (int) Math.floor(W / ф) - 10;
            int ширина = Math.max(60, Math.min(ШИРЕ_НЕ_НАДО, можно));
            ряды = ПодсказкаНавыка.разложить(шрифт, куски, ширина);
            ш = 0;
            for (Ряд р : ряды) if (р.вид != ЛИНИЯ) ш = Math.max(ш, шрифт.width(р.т));
            в = ПодсказкаНавыка.высота(ряды);
            if ((в + 10) * ф <= H && (ш + 10) * ф <= W) break;
            ф = Math.max(1.0, Math.min(ф * 0.8, Math.min(H / (в + 10.0), W / (ш + 10.0))));
        }
        // в точках подсказки
        double Wт = W / ф, Hт = H / ф;
        double ux0 = x0 / ф, ux1 = x1 / ф, uy0 = y0 / ф;
        int полн = ш + 8, полв = в + 8;
        double x = ux1 + 4;
        if (x + полн > Wт - 3) x = ux0 - 4 - полн;
        if (x < 3) x = Math.max(3, Math.min(Wт - 3 - полн, ux1 + 4));
        double y = uy0 - 2;
        if (y + полв > Hт - 3) y = Hт - 3 - полв;
        if (y < 3) y = 3;
        int ix = (int) Math.round(x) + 4, iy = (int) Math.round(y) + 4;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(0f, 0f);
        float с = (float) (ф / gs);
        pose.scale(с, с);
        // появление: чуть растёт от угла, ближнего к узлу
        float ox = (float) (x < ux0 ? ix + ш + 4 : ix - 4), oy = iy - 4;
        float м = (float) Math.max(0.0, рост);
        pose.translate(ox, oy);
        pose.scale(м, м);
        pose.translate(-ox, -oy);
        ПодсказкаНавыка.фон(g, ix - 4, iy - 4, ш + 8, в + 8, рамка);
        int yy = iy;
        for (Ряд р : ряды) {
            if (р.вид == ЛИНИЯ) {
                g.fill(ix, yy + 1, ix + ш, yy + 2, рамка & 0x00FFFFFF | 0x70000000);
                yy += 4;
                continue;
            }
            g.text(шрифт, р.т, ix, yy, net.donila.friend.client.Кисть.непрозр(0xFF000000 | р.ц), true);
            yy += р.вид == ЗАГОЛОВОК ? 11 : 10;
        }
        pose.popMatrix();
    }

    /** Подсказка в духе ванильной: почти чёрный фон, рамка в 1 точку с градиентом. */
    static void фон(GuiGraphicsExtractor g, int x, int y, int w, int h, int рамка) {
        int фон = 0xF0100A14;
        g.fill(x + 1, y, x + w - 1, y + h, фон);
        g.fill(x, y + 1, x + w, y + h - 1, фон);
        int низ = (рамка & 0xFEFEFE) >> 1 | 0xFF000000;
        g.fillGradient(x + 1, y + 1, x + 2, y + h - 1, рамка, низ);
        g.fillGradient(x + w - 2, y + 1, x + w - 1, y + h - 1, рамка, низ);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, рамка);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, низ);
    }

    private static int высота(List<Ряд> ряды) {
        int h = 0;
        for (Ряд р : ряды) h += р.вид == ЛИНИЯ ? 4 : (р.вид == ЗАГОЛОВОК ? 11 : 10);
        return Math.max(8, h - 2);
    }

    private static List<Ряд> разложить(Font шрифт, List<Кусок> куски, int ширина) {
        List<Ряд> ряды = new ArrayList<>();
        for (Кусок к : куски) {
            if (к.вид == ЛИНИЯ) { ряды.add(new Ряд("", 0, ЛИНИЯ)); continue; }
            for (String с : ПодсказкаНавыка.перенос(шрифт, к.текст, ширина)) ряды.add(new Ряд(с, к.цвет, к.вид));
        }
        return ряды;
    }

    /** Перенос по словам; слишком длинное слово режется по буквам. */
    public static List<String> перенос(Font шрифт, String текст, int ширина) {
        List<String> вышло = new ArrayList<>();
        String т = "";
        for (String слово : текст.split(" ")) {
            String н = т.isEmpty() ? слово : т + " " + слово;
            if (шрифт.width(н) <= ширина) { т = н; continue; }
            if (!т.isEmpty()) вышло.add(т);
            т = слово;
            while (шрифт.width(т) > ширина && т.length() > 1) {
                int i = т.length() - 1;
                while (i > 1 && шрифт.width(т.substring(0, i)) > ширина) i--;
                вышло.add(т.substring(0, i));
                т = т.substring(i);
            }
        }
        if (!т.isEmpty()) вышло.add(т);
        return вышло;
    }
}
