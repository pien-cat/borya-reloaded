package net.donila.friend.client;

import net.donila.friend.entity.ЗоныИгрока;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Tooltip;

/**
 * Итог отметки дома, огорода или фермы: что получилось (размер и высота — как запомнил сервер) и кнопки
 * «Готово» / «Заново». Окно маленькое, внизу, без затемнения и паузы — рамка участка видна в мире за ним.
 */
@Environment(EnvType.CLIENT)
public class ИтогОтметкиЭкран extends Screen {
    private static final String[] ЗАГОЛОВОК = {"Дом отмечен", "Огород отмечен", "Ферма отмечена"};
    private static final String[] ПРО = {
        "Высоту Боря взял по постройке — от подвала до крыши. Жёлтая рамка — по краю дома, её видно снаружи.",
        "Здесь Боря собирает урожай и своей грядки рядом не копает. Зелёная рамка — участок.",
        "Здесь Боря кормит и разводит зверей и своего загона не строит. Голубая рамка — загон.",
    };
    private final int что, тип;

    public ИтогОтметкиЭкран(int что) {
        super(Component.literal("Отметка"));
        this.что = что;
        this.тип = ЗоныКлиент.тип(что);
    }

    @Override
    protected void init() {
        ЗоныКлиент.показать();
        int ц = this.width / 2, y = this.height - 106;  // над строкой хотбара (там сервер пишет итог)
        Button готово = Button.builder(Component.literal("Готово"), b -> this.onClose()).bounds(ц - 104, y, 100, 20).build();
        готово.setTooltip(Tooltip.create(Component.literal("Оставить как есть и закрыть.")));
        this.addRenderableWidget(готово);
        Button заново = Button.builder(Component.literal("Заново"), b -> this.заново()).bounds(ц + 4, y, 100, 20).build();
        заново.setTooltip(Tooltip.create(Component.literal(this.тип == ЗоныИгрока.ДОМ
            ? "Отметить дом ещё раз двумя углами. Новая отметка заменит эту."
            : "Убрать только что отмеченный участок и отметить его заново двумя углами.")));
        this.addRenderableWidget(заново);
    }

    private void заново() {
        if (this.тип != ЗоныИгрока.ДОМ) ЗоныКлиент.отправить(ЗоныИгрока.Отметка.УБРАТЬ_ПОСЛЕДНИЙ, this.тип, 0);
        ЗоныКлиент.отмечать(this.тип);  // ДОМ_УГЛЫ, ОГОРОД_УГЛЫ, ФЕРМА_УГЛЫ совпадают с типом
    }

    /** Строка с размером участка (для теста тоже). */
    String размер() {
        int[] з = ЗоныКлиент.последний(this.тип);
        if (з == null) return "Сервер не ответил — нажми «Заново».";
        int ш = з[4] - з[1] + 1, д = з[6] - з[3] + 1, в = з[5] - з[2] + 1;
        return "x " + з[1] + "…" + з[4] + ", z " + з[3] + "…" + з[6] + " (" + ш + "×" + д + "), высота от " + з[2] + " до " + з[5] + " (" + в + " бл)";
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor холст, int мышьX, int мышьY, float доля) {
        int ц = this.width / 2;
        холст.fill(ц - Math.min(180, this.width / 2 - 4), this.height - 176, ц + Math.min(180, this.width / 2 - 4), this.height - 80, 0xB0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor холст, int мышьX, int мышьY, float доля) {
        super.extractRenderState(холст, мышьX, мышьY, доля);
        int ц = this.width / 2, y = this.height - 170;
        холст.centeredText(this.font, Component.literal("§e" + ЗАГОЛОВОК[Math.max(0, Math.min(2, this.тип))]), ц, y, 0xFFFFFFFF);
        холст.centeredText(this.font, Component.literal(this.размер()), ц, y + 12, 0xFFFFFFFF);
        int строка = y + 24;
        for (var с : this.font.split(Component.literal("§7" + ПРО[Math.max(0, Math.min(2, this.тип))]), Math.min(350, this.width - 16))) {
            холст.centeredText(this.font, с, ц, строка, 0xFFFFFFFF);
            строка += 10;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
