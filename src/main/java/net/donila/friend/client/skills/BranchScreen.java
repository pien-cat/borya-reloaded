package net.donila.friend.client.skills;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import com.mojang.math.Axis;
import net.minecraft.client.input.MouseButtonEvent;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import net.donila.friend.client.Кисть;

/**
 * Окно ветки навыков (Боря, Садовничество, Животноводство, Дружба) — переделано целиком 10.12.
 *  - Шапка: табличка с названием ветки (своя на каждую ветку, а не «Боря» на всех), уровень, полоса опыта
 *    с подписью «новое очко через ~N мин» / «опыт 12 из 23», слева «взято N из M», справа очки.
 *  - Узлы: золотое кольцо — взято; светится и «+» — можно взять сейчас; серое кольцо и тусклый значок — нельзя или «скоро».
 *  - Связи — по настоящим требованиям (что нужно взять сначала), а не просто по рядам.
 *  - Подсказка — ПодсказкаНавыка: заголовок, раздел, описание, что нужно в мешке, состояние; всегда целиком на экране.
 *  - Окно в целых пикселях (как Бой и Шахта) и всегда влезает: не больше 60% ширины и 75% высоты окна игры.
 */
@Environment(value=EnvType.CLIENT)
public class BranchScreen extends Screen {
    private static final int ШИР = 370;
    private static final int ВЫС = 244;
    private static final Identifier ФОН = McFriend.id("textures/gui/skills/branch_plain.png");
    private static final Identifier ОПЫТ_ФОН = Identifier.withDefaultNamespace("hud/experience_bar_background");
    private static final Identifier ОПЫТ = Identifier.withDefaultNamespace("hud/experience_bar_progress");
    private static final int ЗОЛОТО = 0xFFDBB53E;
    private final Screen родитель;
    private final Branches.Ветка ветка;
    private final Map<String, Ход> ход = new HashMap<>();
    private final int рядов;
    private final int шагРяда;
    private final int рядY0;
    private Branches.Узел под;
    private long подсказкаС;
    private float k = 1f, x0, y0;
    private int п = 1;

    enum Сост { ВЗЯТ, МОЖНО, НЕЛЬЗЯ, СКОРО }

    public BranchScreen(Screen родитель, Branches.Ветка ветка) {
        super(Component.literal(ветка.название()));
        this.родитель = родитель;
        this.ветка = ветка;
        int р = 1;
        for (Branches.Узел n : ветка.узлы()) р = Math.max(р, n.ряд() + 1);
        this.рядов = р;
        this.шагРяда = Math.min(56, 185 / р);
        // поле узлов — от 49 до 234 по высоте окна; ряды — по центру поля
        this.рядY0 = 47 + (185 - р * this.шагРяда) / 2 + this.шагРяда / 2;
    }

    // ---- данные ветки ----

    private boolean наша() {
        return НовыеВетки.наша(this.ветка.id());
    }

    /** Окно «Бой» (11.12): данные из FightProgress. */
    private boolean бой() {
        return "fight".equals(this.ветка.id());
    }

    /** Окно «Шахта» (11.12): данные из MineProgress. */
    private boolean шахта() {
        return "mine".equals(this.ветка.id());
    }

    private int очки() {
        if (this.бой()) return FightProgress.очки();
        if (this.шахта()) return MineProgress.очки();
        return this.наша() ? НовыеВетки.очки(this.ветка.id()) : BoryaProgress.очки();
    }

    private int уровень() {
        if (this.бой()) return FightProgress.уровень();
        if (this.шахта()) return MineProgress.уровень();
        return this.наша() ? НовыеВетки.уровень(this.ветка.id()) : BoryaProgress.заработано();
    }

    private float доля() {
        if (this.бой()) return FightProgress.доля();
        if (this.шахта()) return MineProgress.доля();
        return this.наша() ? НовыеВетки.доля(this.ветка.id()) : BoryaProgress.доля();
    }

    private boolean взять(String id) {
        if (this.бой()) return FightProgress.взять(id);
        if (this.шахта()) return MineProgress.взять(id);
        return this.наша() ? НовыеВетки.взять(this.ветка.id(), id) : BoryaProgress.взять(id);
    }

    Сост сост(Branches.Узел n) {
        String в = this.ветка.id();
        if (OpenSkills.открыт(в, n.id())) return Сост.ВЗЯТ;
        if (this.бой()) return FightProgress.доступен(n.id()) ? Сост.МОЖНО : Сост.НЕЛЬЗЯ;
        if (this.шахта()) return MineProgress.доступен(n.id()) ? Сост.МОЖНО : Сост.НЕЛЬЗЯ;
        if (this.наша()) {
            if (НовыеВетки.скоро(в, n.id())) return Сост.СКОРО;
            return НовыеВетки.доступен(в, n.id()) ? Сост.МОЖНО : Сост.НЕЛЬЗЯ;
        }
        if (BoryaProgress.СКОРО.contains(n.id())) return Сост.СКОРО;
        return BoryaProgress.доступен(n.id()) ? Сост.МОЖНО : Сост.НЕЛЬЗЯ;
    }

    /** Что нужно взять раньше (id в этой же ветке) или null. */
    String нужен(Branches.Узел n) {
        if (this.бой()) return FightProgress.нужен(n.id());
        if (this.шахта()) return MineProgress.нужен(n.id());
        if (this.наша()) return НовыеВетки.нужноСначала(this.ветка.id(), n.id());
        String id = n.id();
        if (id.length() == 2 && id.charAt(0) == 'и' && id.charAt(1) > '1') return "и" + (char) (id.charAt(1) - 1);
        if (id.equals("выносл2")) return "выносл1";
        if (id.equals("выносл3")) return "выносл2";
        return null;
    }

    private Branches.Узел узел(String id) {
        for (Branches.Узел n : this.ветка.узлы()) if (n.id().equals(id)) return n;
        return null;
    }

    private Branches.Узел узел(int ряд, int ст) {
        for (Branches.Узел n : this.ветка.узлы()) if (n.ряд() == ряд && n.ст() == ст) return n;
        return null;
    }

    private int взято() {
        int k = 0;
        for (Branches.Узел n : this.ветка.узлы()) if (this.сост(n) == Сост.ВЗЯТ) k++;
        return k;
    }

    /** Подпись под полосой опыта. */
    String подпись() {
        if (this.бой()) {
            int з = FightProgress.зомбиДоОчка();
            if (з <= 0) return "Ветка прокачана до конца";
            return "Новое очко через ~" + з + " зомби";
        }
        if (this.шахта()) {
            if (MineProgress.уровень() == 0) return "Покопайте вместе ещё ~" + net.donila.friend.task.УчёбаКирки.осталосьМинут();
            int н = MineProgress.нужноОпыта();
            if (н <= 0) return "Ветка прокачана до конца";
            return "Опыт " + MineProgress.опыт() + " из " + н + " — за руду";
        }
        if (!this.наша() && BoryaProgress.всеОчки()) return "Все очки заработаны";
        if (this.наша()) {
            String в = this.ветка.id();
            int ц = НовыеВетки.ценаСейчас(в);
            if (ц <= 0) return "Ветка прокачана до конца";
            String за = switch (в) {
                case "garden" -> "за урожай и грядки";
                case "herd" -> "за заботу о животных";
                case "friend" -> "за время вместе";
                default -> "";
            };
            return "Опыт " + НовыеВетки.опытСейчас(в) + " из " + ц + (за.isEmpty() ? "" : " — " + за);
        }
        long тиков = BoryaProgress.доОчка();
        long мин = Math.max(1L, (тиков + 1199L) / 1200L);
        String когда = мин >= 60 ? (мин / 60) + " ч" + (мин % 60 > 0 ? " " + (мин % 60) + " мин" : "") : мин + " мин";
        return "Новое очко через ~" + когда + " игры";
    }

    // ---- раскладка ----

    private static int цх(Branches.Узел n) {
        return 10 + n.ст() * 70 - 35;
    }

    private int цу(Branches.Узел n) {
        return this.рядY0 + n.ряд() * this.шагРяда;
    }

    private void раскладка() {
        Window окно = this.minecraft.getWindow();
        int p = FightScreen.пикселейНаТочку(окно, ШИР, ВЫС);
        double gs = окно.getGuiScale();
        this.п = p;
        this.k = (float) (p / gs);
        this.x0 = (float) (Math.floor((окно.getWidth() - ШИР * p) / 2.0) / gs);
        this.y0 = (float) (Math.floor((окно.getHeight() - ВЫС * p) / 2.0 + 3 * p) / gs);
    }

    /** Мышь в точках окна навыков (точно, не по целым точкам GUI). */
    private double[] мышь() {
        Window окно = this.minecraft.getWindow();
        double gx = this.minecraft.mouseHandler.xpos() * окно.getGuiScaledWidth() / Math.max(1, окно.getScreenWidth());
        double gy = this.minecraft.mouseHandler.ypos() * окно.getGuiScaledHeight() / Math.max(1, окно.getScreenHeight());
        return new double[]{(gx - this.x0) / this.k, (gy - this.y0) / this.k};
    }

    private Branches.Узел найти(double x, double y) {
        if (this.под != null && Math.hypot(x - цх(this.под), y - this.цу(this.под)) <= 19.0) return this.под;
        for (Branches.Узел n : this.ветка.узлы()) {
            if (Math.hypot(x - цх(n), y - this.цу(n)) <= 16.0) return n;
        }
        return null;
    }

    /** Для автотестов: центр узла в пикселях окна игры. */
    public double[] гдеУзел(String id) {
        this.раскладка();
        Branches.Узел n = this.узел(id);
        if (n == null) return null;
        double gs = this.minecraft.getWindow().getGuiScale();
        return new double[]{(this.x0 + цх(n) * this.k) * gs, (this.y0 + this.цу(n) * this.k) * gs};
    }

    // ---- экран ----

    public void onClose() {
        this.minecraft.gui.setScreen(this.родитель);
    }

    public boolean isPauseScreen() {
        return false;
    }

    public boolean mouseClicked(MouseButtonEvent событие, boolean двойной) {
      double mouseX = событие.x();
      double mouseY = событие.y();
      int кнопка = net.donila.friend.client.Кисть.кнопка(событие.button());
        if (кнопка == 0 && this.под != null) {
            Сост с = this.сост(this.под);
            if (с == Сост.МОЖНО && this.очки() > 0 && this.взять(this.под.id())) {
                this.minecraft.getSoundManager().play((SoundInstance) SimpleSoundInstance.forUI((Holder) SoundEvents.UI_BUTTON_CLICK, 1.0f));
                SkillSounds.звук(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.22, 1.1);
                SkillSounds.звук(SoundEvents.AMETHYST_BLOCK_CHIME, 0.5, 1.0);
            } else if (с != Сост.ВЗЯТ) {
                SkillSounds.звук((SoundEvent) SoundEvents.NOTE_BLOCK_BASS.value(), 0.35, 0.7);
            }
            return true;
        }
        return super.mouseClicked(событие, двойной);
    }

    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        this.раскладка();
        double[] м = this.мышь();
        Branches.Узел над = this.найти(м[0], м[1]);
        if (над != this.под) {
            this.под = над;
            for (Branches.Узел n : this.ветка.узлы()) {
                Ход х = this.ход(n);
                int цель = n == над ? 1 : 0;
                if (х.цель == цель) continue;
                х.цель = цель;
                х.от = х.v;
                х.t0 = now;
                х.идёт = true;
            }
            if (над != null) {
                SkillSounds.звук((SoundEvent) SoundEvents.NOTE_BLOCK_HAT.value(), 0.15, 1.6 * (SkillSounds.разброс() * 0.05 + 1.0));
                this.подсказкаС = now;
            }
        }
        for (Ход х : this.ход.values()) {
            if (!х.идёт) continue;
            double t = Math.min(1.0, (now - х.t0) / (х.цель == 1 ? 160.0 : 120.0));
            х.v = х.цель == 1 ? х.от + (1.0 - х.от) * сПерелётом(t) : х.от * (1.0 - плавно(t));
            х.идёт = t < 1.0;
        }
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(this.x0, this.y0);
        pose.scale(this.k, this.k);
        Кисть.картинка(g, ФОН, -2, -7, 0.0f, 0.0f, 374, 253, 374, 253);
        this.табличка(g);
        this.шапка(g, now);
        this.связи(g);
        int очки = this.очки();
        for (Branches.Узел n : this.ветка.узлы()) this.кружок(g, n, рост(this.ход(n).v), очки, now);
        ArrayList<Branches.Узел> поПорядку = new ArrayList<>(this.ветка.узлы());
        поПорядку.sort((a, b) -> Double.compare(this.ход(a).v, this.ход(b).v));
        for (Branches.Узел n : поПорядку) this.значок(g, n, this.ход(n).v, очки);
        this.подвал(g);
        pose.popMatrix();
        if (this.под != null) this.подсказка(g, this.под, now);
    }

    // ---- шапка ----

    private void табличка(GuiGraphicsExtractor g) {
        String имя = this.ветка.название();
        int тw = this.font.width(имя);
        int w = Math.max(80, тw + 26);
        int x = 185 - w / 2, y = -5, h = 22;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF101010);
        g.fill(x, y, x + w, y + h, ЗОЛОТО);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF101010);
        // камень внутри таблички — кусок кладки из шапки фона
        Кисть.картинка(g, ФОН, x + 2, y + 2, 20.0f, 22.0f, w - 4, h - 4, 374, 253);
        g.fill(x + 2, y + 2, x + w - 2, y + 3, 0x30FFFFFF);
        g.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, 0x50000000);
        g.fill(x + 5, y + 10, x + 7, y + 12, 0xFF2A2A2A);
        g.fill(x + w - 7, y + 10, x + w - 5, y + 12, 0xFF2A2A2A);
        g.text(this.font, имя, 185 - тw / 2, y + 7, net.donila.friend.client.Кисть.непрозр(0xFFFFFFFF), true);
    }

    private void шапка(GuiGraphicsExtractor g, long now) {
        int ox = 185, oy = 22;
        Кисть.спрайт(g, ОПЫТ_ФОН, ox - 75, oy, 150, 5);
        int пw = (int) Math.floor(150.0f * Math.max(0f, Math.min(1f, this.доля())));
        if (пw > 0) Кисть.спрайт(g, ОПЫТ, 150, 5, 0, 0, ox - 75, oy, пw, 5);
        String ур = String.valueOf(this.уровень());
        String п = this.подпись();
        int шП = this.font.width(п);
        g.text(this.font, п, ox - шП / 2, oy + 9, net.donila.friend.client.Кисть.непрозр(0xFFB8B8B8), true);
        // слева — уровень словами и сколько взято
        g.text(this.font, this.наша() || this.бой() || this.шахта() ? "Уровень " + ур : "Очков всего: " + ур, 18, 17, net.donila.friend.client.Кисть.непрозр(0xFFB8B8B8), true);
        g.text(this.font, "Взято: " + this.взято() + " из " + this.ветка.узлы().size(), 18, 28, net.donila.friend.client.Кисть.непрозр(0xFFFFFFFF), true);
        // справа — свободные очки
        int очки = this.очки();
        int правый = 352;
        String подп = "Очки навыков";
        g.text(this.font, подп, правый - this.font.width(подп), 17, net.donila.friend.client.Кисть.непрозр(0xFFB8B8B8), true);
        String чис = очки > 0 ? String.valueOf(очки) : "нет";
        int цв = очки > 0 ? (0xFF000000 | (пульс(now) > 0.5 ? 0xFFFF55 : 0xFFD24A)) : 0xFF7A7A7A;
        int шЧ = this.font.width(чис);
        g.text(this.font, чис, правый - шЧ, 28, net.donila.friend.client.Кисть.непрозр(цв), true);
        if (очки > 0) Кисть.спрайт(g, McFriend.id("skills/plus"), правый - шЧ - 11, 28, 8, 8);
    }

    private void подвал(GuiGraphicsExtractor g) {
        String т = "Наведи на навык — узнаешь, что он делает. Нажми — возьмёшь. Esc — назад.";
        int w = this.font.width(т);
        g.text(this.font, т, 185 - w / 2, 251, net.donila.friend.client.Кисть.непрозр(0xFF9C9C9C), true);
    }

    // ---- связи ----

    private void связи(GuiGraphicsExtractor g) {
        for (int слой = 0; слой < 2; слой++) {
            for (Branches.Узел n : this.ветка.узлы()) {
                String id = this.нужен(n);
                Branches.Узел а = id == null ? null : this.узел(id);
                if (а == null) continue;
                boolean вкл = this.сост(а) == Сост.ВЗЯТ;
                boolean целиком = вкл && this.сост(n) == Сост.ВЗЯТ;
                int цв = слой == 0 ? 0xC0000000 : (целиком ? 0xFFFFD34A : (вкл ? 0xFFE8E8E8 : 0xFF707070));
                int т = слой == 0 ? 2 : 1;
                for (int[] о : this.путь(а, n)) {
                    int x1 = Math.min(о[0], о[2]), x2 = Math.max(о[0], о[2]), y1 = Math.min(о[1], о[3]), y2 = Math.max(о[1], о[3]);
                    g.fill(x1 - т, y1 - т, x2 + т, y2 + т, цв);
                }
            }
        }
    }

    /** Отрезки от узла а к узлу b: прямо, если между ними пусто; иначе через щель между рядами, в обход чужих узлов. */
    private List<int[]> путь(Branches.Узел а, Branches.Узел b) {
        int ax = цх(а), ay = this.цу(а), bx = цх(b), by = this.цу(b);
        if (а.ряд() == b.ряд() && this.пустоМежду(а.ряд(), а.ст(), b.ст())) return List.of(new int[]{ax, ay, bx, by});
        if (а.ст() == b.ст() && this.чистоДоЩели(а.ст(), Math.min(а.ряд(), b.ряд()), Math.max(а.ряд(), b.ряд()) - 1)) return List.of(new int[]{ax, ay, bx, by});
        int лучшая = а.ряд() < b.ряд() ? а.ряд() : а.ряд() - 1;
        int длина = Integer.MAX_VALUE;
        for (int щ = -1; щ < this.рядов; щ++) {
            if (!this.чистоДоЩели(а.ст(), а.ряд(), щ) || !this.чистоДоЩели(b.ст(), b.ряд(), щ)) continue;
            int д = Math.abs(2 * щ + 1 - 2 * а.ряд()) + Math.abs(2 * щ + 1 - 2 * b.ряд());
            if (д < длина) {
                длина = д;
                лучшая = щ;
            }
        }
        int gy = this.рядY0 + лучшая * this.шагРяда + this.шагРяда / 2;
        return List.of(new int[]{ax, ay, ax, gy}, new int[]{ax, gy, bx, gy}, new int[]{bx, gy, bx, by});
    }

    private boolean пустоМежду(int ряд, int с1, int с2) {
        for (int с = Math.min(с1, с2) + 1; с < Math.max(с1, с2); с++) if (this.узел(ряд, с) != null) return false;
        return true;
    }

    /** Отрезок по колонке ст от ряда до щели щ (щель щ — между рядами щ и щ+1) не задевает других узлов. */
    private boolean чистоДоЩели(int ст, int ряд, int щ) {
        int от = щ >= ряд ? ряд + 1 : щ + 1, до = щ >= ряд ? щ : ряд - 1;
        for (int р = от; р <= до; р++) if (this.узел(р, ст) != null) return false;
        return true;
    }

    // ---- узлы ----

    private String кольцо(Сост с, int ст, int рост) {
        if (с == Сост.НЕЛЬЗЯ || с == Сост.СКОРО) return "skills/branch_locked_" + рост;
        String в = switch (this.ветка.id()) {
            case "garden" -> "garden";
            case "herd" -> "herd";
            case "friend" -> "friend";
            default -> "borya";
        };
        return "skills/" + в + "_" + Math.max(1, Math.min(5, ст)) + "_" + рост;
    }

    private void кружок(GuiGraphicsExtractor g, Branches.Узел n, int рост, int очки, long now) {
        int cx = цх(n), cy = this.цу(n);
        Сост с = this.сост(n);
        if (с == Сост.МОЖНО && очки > 0) {
            float а = (float) (0.35 + 0.4 * пульс(now + n.ст() * 170L + n.ряд() * 290L));
            Кисть.цвет(1.0f, 1.0f, 0.75f, а);
            Кисть.спрайт(g, McFriend.id("skills/glow"), cx - 34, cy - 34, 68, 68);
            Кисть.цвет(1.0f, 1.0f, 1.0f, 1.0f);
        }
        Кисть.спрайт(g, McFriend.id("skills/branch_shadow"), cx - 26, cy - 24, 52, 52);
        if (с == Сост.ВЗЯТ) Кисть.спрайт(g, McFriend.id("skills/branch_gold_" + рост), cx - 24, cy - 24, 48, 48);
        Кисть.спрайт(g, McFriend.id(this.кольцо(с, n.ст(), рост)), cx - 24, cy - 24, 48, 48);
    }

    private void значок(GuiGraphicsExtractor g, Branches.Узел n, double f, int очки) {
        Сост с = this.сост(n);
        float яр = switch (с) {
            case НЕЛЬЗЯ -> 0.5f;
            case СКОРО -> 0.32f;
            default -> 1.0f;
        };
        float cx = цх(n) - 1.0f;
        float cy = this.цу(n) - 2.0f - (float) Math.max(0.0, f);
        float к = 1.0f + 0.12f * (float) f;
        float кт = 1.0f + 0.04f * (float) f;
        float сдв = 2.0f + (float) Math.max(0.0, f);
        float ал = (float) Math.min(1.0, Math.max(0.0, f * 4.0));
        float тень = 0.6f - 0.1f * (float) Math.max(0.0, f);
        boolean веер = !n.веер().isEmpty() && f > 0.001;
        if (веер) for (Branches.Веер в : n.веер()) this.предмет(g, в.что(), cx + сдв, cy + сдв, кт, в.угол() * (float) f, 0.0f, 0.0f, 0.0f, 0.0f, ал * тень);
        this.предмет(g, n.значок(), cx + сдв, cy + сдв, кт, 0.0f, 1.0f, 0.0f, 0.0f, 0.0f, тень);
        if (веер) for (Branches.Веер в : n.веер()) this.предмет(g, в.что(), cx, cy, к, в.угол() * (float) f, 2.0f, яр, яр, яр, ал);
        this.предмет(g, n.значок(), cx, cy, к, 0.0f, 4.0f, яр, яр, яр, 1.0f);
        if (с == Сост.МОЖНО && очки > 0) {
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(0f, 0f);
            Кисть.спрайт(g, McFriend.id("skills/plus"), цх(n) + 9, this.цу(n) - 18, 8, 8);
            pose.popMatrix();
        }
    }

    private void предмет(GuiGraphicsExtractor g, ItemStack s, float x, float y, float мас, float угол, float z, float r, float gg, float b, float a) {
        float px = -11.0f, py = 13.0f;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x + px * мас, y + py * мас);
        if (угол != 0.0f) pose.rotate((float)Math.toRadians(угол));
        pose.translate(-16.0f * мас - px * мас, -16.0f * мас - py * мас);
        pose.scale(2.0f * мас, 2.0f * мас);
        Кисть.цвет(r, gg, b, a);
        g.item(s, 0, 0);
        Кисть.цвет(1.0f, 1.0f, 1.0f, 1.0f);
        pose.popMatrix();
    }

    // ---- подсказка ----

    List<ПодсказкаНавыка.Кусок> строки(Branches.Узел n) {
        List<ПодсказкаНавыка.Кусок> к = new ArrayList<>();
        Сост с = this.сост(n);
        к.add(ПодсказкаНавыка.Кусок.заголовок(n.имя(), с == Сост.ВЗЯТ ? 0xFFD34A : ПодсказкаНавыка.БЕЛЫЙ));
        String ряд = n.ряд() < this.ветка.ряды().size() ? this.ветка.ряды().get(n.ряд()) : "";
        к.add(ПодсказкаНавыка.Кусок.мелко(this.ветка.название() + (ряд.isEmpty() ? "" : " · " + ряд), ПодсказкаНавыка.ТЁМНЫЙ));
        к.add(ПодсказкаНавыка.Кусок.линия());
        к.add(ПодсказкаНавыка.Кусок.текст(n.что(), 0xD8D8D8));
        if (n.нужно() != null) к.add(ПодсказкаНавыка.Кусок.текст("Нужно в мешке: " + n.нужно(), ПодсказкаНавыка.ЖЁЛТЫЙ));
        к.add(ПодсказкаНавыка.Кусок.линия());
        switch (с) {
            case ВЗЯТ -> к.add(ПодсказкаНавыка.Кусок.текст("Взято — уже работает", ПодсказкаНавыка.ЗЕЛЁНЫЙ));
            case СКОРО -> к.add(ПодсказкаНавыка.Кусок.текст("Скоро: этот навык ещё доделывают. Очко не потратится.", ПодсказкаНавыка.СЕРЫЙ));
            case НЕЛЬЗЯ -> {
                String id = this.нужен(n);
                Branches.Узел а = id == null ? null : this.узел(id);
                if (а != null && !OpenSkills.открыт(this.ветка.id(), а.id())) к.add(ПодсказкаНавыка.Кусок.текст("Сначала возьми «" + а.имя() + "»", ПодсказкаНавыка.КРАСНЫЙ));
                else if (this.бой() && FightProgress.доСтупени(n.ст()) > 0) {
                    int ещё = FightProgress.доСтупени(n.ст());
                    к.add(ПодсказкаНавыка.Кусок.текст("Сначала возьми ещё " + ещё + " " + навыков(ещё) + " боя левее", ПодсказкаНавыка.КРАСНЫЙ));
                }
                else if (this.шахта() && n.id().equals(MineProgress.КИРКА)) к.add(ПодсказкаНавыка.Кусок.текст("За очко не берётся: Боря научится сам, когда покопаете вместе", ПодсказкаНавыка.КРАСНЫЙ));
                else if (this.шахта() && MineProgress.доСтупени(n.ст()) > 0) {
                    int ещё = MineProgress.доСтупени(n.ст());
                    к.add(ПодсказкаНавыка.Кусок.текст("Сначала возьми ещё " + ещё + " " + навыков(ещё) + " шахты левее", ПодсказкаНавыка.КРАСНЫЙ));
                }
                else к.add(ПодсказкаНавыка.Кусок.текст("Пока нельзя взять", ПодсказкаНавыка.КРАСНЫЙ));
            }
            case МОЖНО -> {
                if (this.очки() > 0) к.add(ПодсказкаНавыка.Кусок.текст("Нажми, чтобы взять — 1 очко", ПодсказкаНавыка.ЗОЛОТО));
                else к.add(ПодсказкаНавыка.Кусок.текст("Можно взять, но нужно очко. " + this.подпись() + ".", ПодсказкаНавыка.СЕРЫЙ));
            }
        }
        return к;
    }

    private static String навыков(int n) {
        int д = n % 100, е = n % 10;
        if (д >= 11 && д <= 14) return "навыков";
        return е == 1 ? "навык" : е >= 2 && е <= 4 ? "навыка" : "навыков";
    }

    private int рамка(Branches.Узел n) {
        return switch (this.сост(n)) {
            case ВЗЯТ -> ПодсказкаНавыка.РАМКА_ЗОЛОТО;
            case МОЖНО -> this.очки() > 0 ? ПодсказкаНавыка.РАМКА_ЗЕЛЁНАЯ : ПодсказкаНавыка.РАМКА_СЕРАЯ;
            default -> ПодсказкаНавыка.РАМКА_СЕРАЯ;
        };
    }

    private void подсказка(GuiGraphicsExtractor g, Branches.Узел n, long now) {
        Window окно = this.minecraft.getWindow();
        double gs = окно.getGuiScale();
        double p = this.k * gs; // пикселей окна на точку
        double cx = this.x0 * gs + цх(n) * p, cy = this.y0 * gs + this.цу(n) * p;
        double r = 18 * p;
        double рост = Math.max(0.0, сПерелётом(Math.min(1.0, (now - this.подсказкаС) / 160.0)));
        ПодсказкаНавыка.нарисовать(g, this.font, this.строки(n), this.рамка(n), cx - r, cy - r, cx + r, cy + r, this.п, рост);
    }

    // ---- мелочи ----

    private Ход ход(Branches.Узел n) {
        return this.ход.computeIfAbsent(n.id(), id -> new Ход());
    }

    private static double пульс(long now) {
        return 0.5 + 0.5 * Math.sin(now / 420.0);
    }

    private static double сПерелётом(double t) {
        double c1 = 1.70158;
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
    }

    private static double плавно(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private static int рост(double v) {
        return v > 0.66 ? 2 : (v > 0.2 ? 1 : 0);
    }

    @Environment(value=EnvType.CLIENT)
    private static final class Ход {
        int цель;
        double от;
        double v;
        long t0 = -1L;
        boolean идёт;
    }
}
