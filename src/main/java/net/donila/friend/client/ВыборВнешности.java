package net.donila.friend.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.Внешность;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;

/**
 * Карточка 303: экран «Твой Боря» — имя и одна из 10 раскрасок. Занятые другими игроками недоступны.
 * Наведи на раскраску — Боря повернётся спиной (видно хвост и узор). Esc — спросят снова через минуту.
 */
@Environment(EnvType.CLIENT)
public class ВыборВнешности extends Screen {
    private static final int К = 2;
    private static final int ЯЧЕЙКА_Ш = 74;
    private static final int ЯЧЕЙКА_В = 84;
    /** Набранное имя переживает переоткрытие экрана (после отказа сервера). */
    private static String набрано = "Боря";
    private static Внешность.Спросить ждёт;

    private final Set<Integer> занятые = new HashSet<>();
    private String ошибка;
    private int выбрана = -1;
    private EditBox поле;
    private Button готово;
    private final List<Button> кнопки = new ArrayList<>();

    public ВыборВнешности(Внешность.Спросить вопрос) {
        super(Component.literal("Твой Боря"));
        this.обновить(вопрос);
    }

    public static Identifier скин(int номер) {
        return McFriend.id("textures/entity/borya_coat_" + номер + ".png");
    }

    /** Пришёл вопрос с сервера: открыть экран, обновить открытый или отложить, пока открыт другой. */
    public static void пришло(Внешность.Спросить вопрос) {
        Minecraft игра = Minecraft.getInstance();
        if (игра.gui.screen() instanceof ВыборВнешности экран) экран.обновить(вопрос);
        else if (игра.gui.screen() == null) игра.gui.setScreen(new ВыборВнешности(вопрос));
        else ждёт = вопрос;
    }

    /** Каждый тик клиента: отложенный вопрос — как только экранов нет. */
    public static void тик(Minecraft игра) {
        if (ждёт != null && игра.gui.screen() == null && игра.player != null) {
            Внешность.Спросить в = ждёт;
            ждёт = null;
            игра.gui.setScreen(new ВыборВнешности(в));
        }
    }

    public static void сброс() {
        ждёт = null;
    }

    void обновить(Внешность.Спросить вопрос) {
        this.занятые.clear();
        this.занятые.addAll(вопрос.занятые());
        this.ошибка = вопрос.ошибка() == null || вопрос.ошибка().isEmpty() ? null : вопрос.ошибка();
        if (this.занятые.contains(this.выбрана)) this.выбрана = -1;
        this.подписи();
    }

    private int левый() {
        return (this.width - 5 * ЯЧЕЙКА_Ш) / 2;
    }

    private int верх() {
        return Math.max(40, (this.height - 2 * ЯЧЕЙКА_В - 70) / 2 + 40);
    }

    @Override
    protected void init() {
        this.кнопки.clear();
        int x0 = this.левый(), y0 = this.верх();
        this.поле = new EditBox(this.font, this.width / 2 - 80, y0 - 22, 160, 16, Component.literal("Имя"));
        this.поле.setMaxLength(Внешность.ИМЯ_ДЛИНА);
        this.поле.setValue(набрано);
        this.поле.setResponder(т -> {
            набрано = т;
            this.подписи();
        });
        this.addRenderableWidget(this.поле);
        for (int i = 0; i < Внешность.РАСКРАСКИ.size(); i++) {
            final int номер = i;
            int x = x0 + (i % 5) * ЯЧЕЙКА_Ш, y = y0 + (i / 5) * ЯЧЕЙКА_В;
            Button к = Button.builder(Component.literal(Внешность.РАСКРАСКИ.get(i)), b -> {
                this.выбрана = номер;
                this.подписи();
            }).bounds(x + 2, y + 66, ЯЧЕЙКА_Ш - 4, 16).build();
            this.кнопки.add(this.addRenderableWidget(к));
        }
        this.готово = this.addRenderableWidget(Button.builder(Component.literal("Готово"), b -> this.отправить())
                .bounds(this.width / 2 - 50, y0 + 2 * ЯЧЕЙКА_В + 4, 100, 18).build());
        this.setInitialFocus(this.поле);
        this.подписи();
    }

    private void подписи() {
        for (int i = 0; i < this.кнопки.size(); i++) {
            Button к = this.кнопки.get(i);
            boolean занята = this.занятые.contains(i);
            к.active = !занята;
            String имя = Внешность.РАСКРАСКИ.get(i);
            к.setMessage(Component.literal(занята ? "§8занят" : (i == this.выбрана ? "§e› " + имя + " ‹" : имя)));
        }
        if (this.готово != null) this.готово.active = this.выбрана >= 0 && !Внешность.чистое(набрано).isEmpty();
    }

    private void отправить() {
        if (this.выбрана < 0 || Внешность.чистое(набрано).isEmpty()) return;
        if (ClientPlayNetworking.canSend(Внешность.Выбрал.TYPE)) ClientPlayNetworking.send(new Внешность.Выбрал(this.выбрана, Внешность.чистое(набрано)));
        ОбращениеЭкран.открыть(true);  // следом — как Боре звать тебя
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor холст, int мышьX, int мышьY, float доля) {
        super.extractRenderState(холст, мышьX, мышьY, доля);
        int x0 = this.левый(), y0 = this.верх();
        холст.centeredText(this.font, this.title, this.width / 2, y0 - 38, net.donila.friend.client.Кисть.непрозр(0xFFFFFF));
        for (int i = 0; i < Внешность.РАСКРАСКИ.size(); i++) {
            int x = x0 + (i % 5) * ЯЧЕЙКА_Ш, y = y0 + (i / 5) * ЯЧЕЙКА_В;
            boolean над = мышьX >= x && мышьX < x + ЯЧЕЙКА_Ш && мышьY >= y && мышьY < y + 64;
            if (i == this.выбрана) холст.outline(x + 1, y - 1, ЯЧЕЙКА_Ш - 2, 66, 0xFFFFDD44);
            ВыборВнешности.вид(холст, скин(i), x + (ЯЧЕЙКА_Ш - 16 * К) / 2, y, К, !над);
            if (this.занятые.contains(i)) холст.fill(x + 1, y - 1, x + ЯЧЕЙКА_Ш - 1, y + 65, 0xAA101010);
        }
        String низ = this.ошибка != null ? "§c" + this.ошибка : "§7Наведи — повернётся спиной";
        холст.centeredText(this.font, Component.literal(низ), this.width / 2, Math.min(y0 + 2 * ЯЧЕЙКА_В + 26, this.height - 10), net.donila.friend.client.Кисть.непрозр(0xFFFFFF));
    }

    /** Плоский вид скина спереди или сзади (как скин игрока на сайтах), масштаб к. */
    public static void вид(GuiGraphicsExtractor холст, Identifier скин, int x, int y, int к, boolean спереди) {
        // часть: база U,V; накладка U,V; w, h, d; место на холсте (спереди)
        int[][] части = {
                {0, 0, 32, 0, 8, 8, 8, 4, 0},
                {16, 16, 16, 32, 8, 12, 4, 4, 8},
                {40, 16, 40, 32, 3, 12, 4, 1, 8},
                {32, 48, 48, 48, 3, 12, 4, 12, 8},
                {0, 16, 0, 32, 4, 12, 4, 4, 20},
                {16, 48, 0, 48, 4, 12, 4, 8, 20},
        };
        for (int[] ч : части) {
            int w = ч[4], h = ч[5], d = ч[6];
            int cx = спереди ? ч[7] : 16 - ч[7] - w;
            for (int слой = 0; слой < 2; слой++) {
                int U = ч[слой * 2], V = ч[слой * 2 + 1];
                int u = спереди ? U + d : U + 2 * d + w;
                Кисть.картинка(холст, скин, x + cx * к, y + ч[8] * к, w * к, h * к, u, V + d, w, h, 64, 64);
            }
        }
        if (спереди) {
            for (int глаз : new int[]{5, 9}) {
                холст.fill(x + глаз * к, y + 3 * к, x + (глаз + 2) * к, y + 5 * к, 0xFFF2F2E8);
                холст.fill(x + (глаз + (глаз == 5 ? 1 : 0)) * к, y + 4 * к, x + (глаз + (глаз == 5 ? 2 : 1)) * к, y + 5 * к, 0xFF1A1A1A);
            }
        }
    }
}
