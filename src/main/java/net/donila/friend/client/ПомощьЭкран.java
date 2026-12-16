package net.donila.friend.client;

import java.net.URI;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * «Как управлять Борей»: клавиши мода (берутся из настроек управления, а не зашиты) и ссылки на канал и исходники
 * Borya Reloaded. Открывается сам после первой встречи (имя, окрас, обращение) и кнопкой «Помощь» в настройках (J).
 * Ссылки — через ConfirmLinkScreen: игра спрашивает, открыть ли браузер.
 */
@Environment(EnvType.CLIENT)
public class ПомощьЭкран extends Screen {
    public static final String КАНАЛ = "https://t.me/boryareloaded";
    public static final String ИСХОДНИКИ = "https://github.com/pien-cat/borya-reloaded";
    public static final String ОРИГИНАЛ = "https://t.me/mcfriend_borya";

    /** клавиша (id из KeyMapping) — что делает */
    private static final String[][] КЛАВИШИ = {
            {"key.mcfriend.wheel", "колесо: попросить Борю, позвать, дать задание"},
            {"key.mcfriend.skills", "навыки Бори: тратить очки, открывать ветки"},
            {"key.mcfriend.settings", "настройки: дом, огород, сундуки, звери, обращение"},
            {"key.mcfriend.borya_window", "окно Бори: что он видит и чем занят"},
            {"key.mcfriend.mark", "отметить странность — если Боря ведёт себя не так"},
    };

    private final Screen назад;

    public ПомощьЭкран(Screen назад) {
        super(Component.literal("Как управлять Борей"));
        this.назад = назад;
    }

    public static void открыть(Screen назад) {
        Minecraft.getInstance().gui.setScreen(new ПомощьЭкран(назад));
    }

    /** Высота всего экрана — 196: влезает в окно 854×480 с масштабом «авто» (240 по высоте). */
    private int верх() {
        return Math.max(4, (this.height - 196) / 2);
    }

    private Button ссылка(String подпись, String адрес, int x, int y) {
        Button к = Button.builder(Component.literal(подпись), ConfirmLinkScreen.confirmLink(this, URI.create(адрес))).bounds(x, y, 100, 20).build();
        к.setTooltip(Tooltip.create(Component.literal(адрес)));
        return this.addRenderableWidget(к);
    }

    @Override
    protected void init() {
        int ц = this.width / 2, y = this.верх() + 152;
        this.ссылка("Канал в Telegram", КАНАЛ, ц - 154, y);
        this.ссылка("Исходники", ИСХОДНИКИ, ц - 50, y);
        this.ссылка("Оригинал DoNila", ОРИГИНАЛ, ц + 54, y);
        this.addRenderableWidget(Button.builder(Component.literal("Понятно"), b -> this.onClose())
                .bounds(ц - 50, y + 24, 100, 20).build());
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(this.назад);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor холст, int мышьX, int мышьY, float доля) {
        super.extractRenderState(холст, мышьX, мышьY, доля);
        int ц = this.width / 2, y = this.верх();
        int белый = Кисть.непрозр(0xFFFFFF);
        холст.centeredText(this.font, this.title, ц, y, белый);
        холст.centeredText(this.font, Component.literal("§7Клавиши можно поменять в «Настройки → Управление»"), ц, y + 14, белый);
        for (int i = 0; i < КЛАВИШИ.length; i++) {
            int ry = y + 34 + i * 16;
            Component клавиша = Component.literal("§e[").append(Component.keybind(КЛАВИШИ[i][0])).append(Component.literal("§e]"));
            холст.text(this.font, клавиша, ц - 154, ry, белый);
            холст.text(this.font, КЛАВИШИ[i][1], ц - 104, ry, белый);
        }
        int ny = y + 34 + КЛАВИШИ.length * 16 + 8;
        холст.centeredText(this.font, Component.literal(Отчёт.можно()
                ? "§7Баг? Нажми B, опиши и жми «Отправить». Новости — в канале."
                : "§7Новости, обновления и баги — в канале. Баг присылай с logs/latest.log."), ц, ny, белый);
        холст.centeredText(this.font, Component.literal("§7Borya Reloaded — бесплатный фанатский форк, с разрешения DoNila."), ц, ny + 12, белый);
    }
}
