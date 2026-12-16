package net.donila.friend.client;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.Внешность;
import net.donila.friend.entity.Обращение;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;

/**
 * Окно «Как Боре звать тебя»: она / он / нейтрально и имя (можно пусто). Открывается после выбора имени и раскраски
 * при первой встрече; потом выбор живёт в окне «Настройки Бори» (J, кнопка в окне Бори). Esc — без изменений.
 */
@Environment(EnvType.CLIENT)
public class ОбращениеЭкран extends Screen {
    private static final String[] КНОПКИ = {"Нейтрально", "Она", "Он"};
    private static final String[] ПРИМЕР = {"«Твоя находка!»", "«Ты сама нашла!»", "«Ты сам нашёл!»"};
    /** Что сейчас на сервере (пакет Обращение.Сейчас). */
    static volatile int род = Обращение.НЕЙТРАЛЬНО;
    static volatile String имя = "";
    static volatile boolean знаем;

    private final boolean первый;
    private int выбран;
    private String набрано;
    private EditBox поле;
    private final List<Button> кнопки = new ArrayList<>();

    public ОбращениеЭкран(boolean первый) {
        super(Component.literal("Как Боре звать тебя"));
        this.первый = первый;
        this.выбран = род;
        this.набрано = имя;
    }

    public static void пришло(Обращение.Сейчас с) {
        род = Math.max(0, Math.min(2, с.род()));
        имя = с.имя() == null ? "" : с.имя();
        знаем = true;
    }

    public static void сброс() {
        род = Обращение.НЕЙТРАЛЬНО;
        имя = "";
        знаем = false;
    }

    public static void открыть(boolean первый) {
        Minecraft.getInstance().gui.setScreen(new ОбращениеЭкран(первый));
    }

    @Override
    protected void init() {
        this.кнопки.clear();
        int ц = this.width / 2, y = this.height / 2 - 50;
        for (int i = 0; i < 3; i++) {
            final int р = i == 0 ? Обращение.ОНА : i == 1 ? Обращение.ОН : Обращение.НЕЙТРАЛЬНО;
            Button к = Button.builder(Component.literal(КНОПКИ[р]), b -> {
                this.выбран = р;
                this.подписи();
            }).bounds(ц - 154 + i * 104, y, 100, 20).build();
            this.кнопки.add(this.addRenderableWidget(к));
        }
        this.поле = new EditBox(this.font, ц - 80, y + 52, 160, 16, Component.literal("Имя"));
        this.поле.setMaxLength(Обращение.ИМЯ_ДЛИНА);
        this.поле.setValue(this.набрано);
        this.поле.setResponder(т -> this.набрано = т);
        this.addRenderableWidget(this.поле);
        this.addRenderableWidget(Button.builder(Component.literal("Готово"), b -> this.отправить())
                .bounds(ц - 50, y + 84, 100, 20).build());
        this.подписи();
    }

    private void подписи() {
        for (int i = 0; i < this.кнопки.size(); i++) {
            int р = i == 0 ? Обращение.ОНА : i == 1 ? Обращение.ОН : Обращение.НЕЙТРАЛЬНО;
            this.кнопки.get(i).setMessage(Component.literal(р == this.выбран ? "§e› " + КНОПКИ[р] + " ‹" : КНОПКИ[р]));
        }
    }

    private void отправить() {
        if (ClientPlayNetworking.canSend(Обращение.Выбрал.TYPE))
            ClientPlayNetworking.send(new Обращение.Выбрал(this.выбран, Внешность.чистое(this.набрано)));
        this.onClose();
    }

    /** При первой встрече следом — экран помощи с клавишами и ссылками. */
    @Override
    public void onClose() {
        if (this.первый) ПомощьЭкран.открыть(null);
        else super.onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor холст, int мышьX, int мышьY, float доля) {
        super.extractRenderState(холст, мышьX, мышьY, доля);
        int ц = this.width / 2, y = this.height / 2 - 50;
        холст.centeredText(this.font, this.title, ц, y - 34, 0xFFFFFFFF);
        холст.centeredText(this.font, Component.literal(this.первый ? "§7Поменять потом — в настройках Бори (клавиша J)" : "§7Как Боря говорит о тебе"), ц, y - 20, 0xFFFFFFFF);
        холст.centeredText(this.font, Component.literal("§7Например: " + ПРИМЕР[this.выбран]), ц, y + 26, 0xFFFFFFFF);
        холст.text(this.font, "Звать по имени (можно пусто):", ц - 80, y + 41, 0xFFFFFFFF);
    }
}
