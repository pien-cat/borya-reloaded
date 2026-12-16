package net.donila.friend.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.donila.friend.entity.Внешность;
import net.donila.friend.entity.НастройкиБори;
import net.donila.friend.entity.Обращение;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Tooltip;

/**
 * Окно «Настройки Бори» (клавиша J, кнопка «Настройки» в окне Бори H). Вкладки: «Общее» — обращение и имя,
 * как часто болтает, рассказы о прошлом, цвет свечения; «Работа» — медь и редстоун как руда, блоки по пути,
 * выключатели Бори и сортировка склада. Каждая кнопка сразу шлёт пакет; сервер отвечает тем, что запомнил.
 * У каждой кнопки — подсказка при наведении (что делает и на что влияет). «Говорить через ЛЛМ» в окне нет: в бете не подключено.
 */
@Environment(EnvType.CLIENT)
public class НастройкиЭкран extends Screen {
    /** Что сейчас на сервере (НастройкиБори.Сейчас). */
    static volatile int[] значения;
    static int вкладка;

    private static final String[] ВКЛАДКИ = {"Общее", "Работа", "Дом", "Сундуки", "Звери"};
    /** сундук, на который смотрел игрок, когда открыл окно (или null), и что о нём сказал сервер */
    static net.minecraft.core.BlockPos сундук;
    static int сундукУказание = -1;
    static boolean сундукМожно;
    private static final String[] БОЛТАЕТ = {"реже", "обычно", "чаще"};

    private record Строка(String имя, int ключ, IntFunction<String> подпись, int значений, String подсказка) {}

    private static final String[] ВКЛАДКИ_ПРО = {
        "Как Боря зовёт тебя, как часто болтает, рассказы о прошлом и цвет свечения.",
        "Что считать рудой, ставить ли блоки по пути, ходить ли за тобой, брать ли из твоих сундуков, сортировка склада.",
        "Где дом, огород и ферма: отметить, посмотреть рамки, убрать.",
        "Что держать в сундуке, на который ты смотришь, когда открываешь окно.",
        "Звери-друзья Бори: кого он назвал, насколько дружат, имена над зверями, ручные, купание, расчёсывание, ревность.",
    };

    /** Подсказка при наведении: 1–3 строки, что делает и на что влияет. */
    static <T extends AbstractWidget> T подсказка(T w, String текст) {
        w.setTooltip(Tooltip.create(Component.literal(текст)));
        return w;
    }

    private final List<Runnable> обновить = new ArrayList<>();
    private EditBox поле;
    private String набрано;
    private int род;

    public НастройкиЭкран() {
        super(Component.literal("Настройки Бори"));
        this.род = ОбращениеЭкран.род;
        this.набрано = ОбращениеЭкран.имя;
    }

    public static void пришло(НастройкиБори.Сейчас с) {
        значения = с.значения().clone();
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof НастройкиЭкран экран) экран.обновитьПодписи();
    }

    public static void сброс() {
        значения = null;
        привычки = null;
        звери = null;
    }

    /** звери-друзья (ЗвериДрузья.Список) и страница списка — милые мобы */
    static net.donila.friend.task.ЗвериДрузья.Список звери;
    static int зверейСтраница;
    static boolean зверейСпросил;
    static final int ЗВЕРЕЙ_НА_СТРАНИЦЕ = 4;

    public static void пришлиЗвери(net.donila.friend.task.ЗвериДрузья.Список с) {
        звери = с;
        if (Minecraft.getInstance().gui.screen() instanceof НастройкиЭкран экран && вкладка == 4) экран.rebuildWidgets();
    }

    private static void звериМеняю(int что, String uuid) {
        if (ClientPlayNetworking.canSend(net.donila.friend.task.ЗвериДрузья.Меняю.TYPE))
            ClientPlayNetworking.send(new net.donila.friend.task.ЗвериДрузья.Меняю(что, uuid));
    }

    /** привычки: выкл, всего очков, доли ×1000 (Привычки.Сейчас) */
    static int[] привычки;

    public static void пришлиПривычки(net.donila.friend.task.Привычки.Сейчас с) {
        привычки = с.значения().clone();
        if (Minecraft.getInstance().gui.screen() instanceof НастройкиЭкран экран) экран.обновитьПодписи();
    }

    /** «Боря заметил: шахта 45%, огород 30%, рубка 15%» — три самых больших, от 5% */
    static String заметил() {
        int[] п = привычки;
        if (п == null) return "…";
        if (п[1] < 20) return "пока присматривается";
        var дела = net.donila.friend.task.Привычки.Дело.values();
        Integer[] порядок = new Integer[дела.length];
        for (int i = 0; i < дела.length; i++) порядок[i] = i;
        java.util.Arrays.sort(порядок, (x, y) -> п[2 + y] - п[2 + x]);
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < 3; k++) {
            int i = порядок[k];
            if (п[2 + i] < 50) break;
            if (sb.length() > 0) sb.append(", ");
            sb.append(дела[i].имя).append(' ').append(Math.round(п[2 + i] / 10.0)).append('%');
        }
        return sb.length() == 0 ? "пока присматривается" : sb.toString();
    }

    public static void открыть() {
        Minecraft mc0 = Minecraft.getInstance();
        сундук = null;
        сундукУказание = -1;
        сундукМожно = false;
        if (mc0.hitResult instanceof net.minecraft.world.phys.BlockHitResult луч && луч.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && mc0.level != null
                && mc0.level.getBlockEntity(луч.getBlockPos()) instanceof net.minecraft.world.Container) {
            сундук = луч.getBlockPos();
            сундук(net.donila.friend.task.СкладИзОкна.СПРОСИТЬ);
        }
        if (ClientPlayNetworking.canSend(НастройкиБори.Спросить.TYPE)) ClientPlayNetworking.send(new НастройкиБори.Спросить());
        ЗоныКлиент.отмена();
        зверейСпросил = false;
        Minecraft.getInstance().gui.setScreen(new НастройкиЭкран());
    }

    static int значение(int ключ) {
        int[] з = значения;
        return з == null || ключ >= з.length ? -1 : з[ключ];
    }

    private static void поменять(int ключ, int на) {
        if (!ClientPlayNetworking.canSend(НастройкиБори.Меняю.TYPE)) return;
        ClientPlayNetworking.send(new НастройкиБори.Меняю(ключ, на));
        // сразу у себя: быстрые нажатия идут дальше по кругу, не дожидаясь ответа; сервер потом пришлёт, что на самом деле
        int[] з = значения;
        if (з != null && ключ < з.length) { з = з.clone(); з[ключ] = на; значения = з; }
        if (Minecraft.getInstance().gui.screen() instanceof НастройкиЭкран экран) экран.обновитьПодписи();
    }

    private static String вклВыкл(int з) {
        return з < 0 ? "…" : з != 0 ? "§aвкл" : "§7выкл";
    }

    @Override
    protected void init() {
        this.обновить.clear();
        int ц = this.width / 2, верх = 34;
        for (int i = 0; i < ВКЛАДКИ.length; i++) {
            final int в = i;
            Button к = Button.builder(Component.literal(i == вкладка ? "§e" + ВКЛАДКИ[i] : ВКЛАДКИ[i]), b -> {
                if (в != вкладка) { this.запомнитьИмя(); вкладка = в; this.rebuildWidgets(); }
            }).bounds(ц - 166 + i * 67, верх - 24, 64, 18).build();
            подсказка(к, ВКЛАДКИ_ПРО[i]);
            this.addRenderableWidget(к);
        }
        if (вкладка == 0) this.общее(ц, верх); else if (вкладка == 1) this.работа(ц, верх); else if (вкладка == 2) this.дом(ц, верх); else if (вкладка == 3) this.сундуки(ц, верх); else this.звери(ц, верх);
        this.addRenderableWidget(подсказка(Button.builder(Component.literal("Готово"), b -> this.onClose())
                .bounds(ц - 50, this.height - 26, 100, 20).build(), "Закрыть окно. Всё уже сохранено — каждая кнопка срабатывает сразу."));
        this.addRenderableWidget(подсказка(Button.builder(Component.literal("Помощь"), b -> { this.запомнитьИмя(); ПомощьЭкран.открыть(this); })
                .bounds(ц + 56, this.height - 26, 64, 20).build(), "Клавиши мода, канал Borya Reloaded и исходники."));
        this.обновитьПодписи();
    }

    private void общее(int ц, int y) {
        // обращение: три кнопки, выбранная — «› X ‹»
        String[] роды = {"Она", "Он", "Нейтрально"};
        String[] родыПро = {"Боря говорит о тебе в женском роде: «ты пришла», «ты устала».",
            "Боря говорит о тебе в мужском роде: «ты пришёл», «ты устал».",
            "Боря обходится без рода: «ты здесь», «тебе пора отдохнуть»."};
        int[] коды = {Обращение.ОНА, Обращение.ОН, Обращение.НЕЙТРАЛЬНО};
        for (int i = 0; i < 3; i++) {
            final int р = коды[i];
            final String имя = роды[i];
            Button к = Button.builder(Component.literal(имя), b -> { this.род = р; this.отправитьОбращение(); })
                    .bounds(ц - 130 + i * 88, y + 12, 84, 18).build();
            подсказка(к, родыПро[i]);
            this.addRenderableWidget(к);
            this.обновить.add(() -> к.setMessage(Component.literal(this.род == р ? "§e› " + имя + " ‹" : имя)));
        }
        this.поле = new EditBox(this.font, ц - 40, y + 36, 110, 16, Component.literal("Имя"));
        this.поле.setMaxLength(Обращение.ИМЯ_ДЛИНА);
        this.поле.setValue(this.набрано);
        this.поле.setResponder(т -> this.набрано = т);
        подсказка(this.поле, "Имя, которым Боря зовёт тебя в разговоре. Пусто — зовёт как раньше.");
        this.addRenderableWidget(this.поле);
        this.addRenderableWidget(подсказка(Button.builder(Component.literal("Запомнить"), b -> this.отправитьОбращение())
                .bounds(ц + 74, y + 35, 58, 18).build(), "Сохранить обращение и имя. При закрытии окна имя сохранится и так."));
        int ряд = y + 60;
        this.кнопка(new Строка("Болтает", НастройкиБори.БОЛТАЕТ, з -> з < 0 ? "…" : БОЛТАЕТ[з], 3,
            "Как часто Боря сам говорит и думает вслух. Реже — необязательные реплики через одну, мысли раз в 6 мин; чаще — мысли раз в 1,5 мин. Предупреждения и бой — всегда."), ц - 152, ряд, 150);
        this.кнопка(new Строка("Рассказы о прошлом", НастройкиБори.РАССКАЗЫ, НастройкиЭкран::вклВыкл, 2,
            "Иногда, когда спокойно и ты рядом, Боря рассказывает истории из своего прошлого. Выкл — не рассказывает."), ц + 2, ряд, 150);
        this.кнопка(new Строка("Свечение", НастройкиБори.СВЕЧЕНИЕ, з -> з < 0 ? "…" : цвет(з), НастройкиБори.ЦВЕТА.length,
            "Цвет контура, которым Боря светится, — его видно издалека и сквозь стены. Выкл — не светится."), ц - 152, ряд + 22, 304);
        // привычки: что Боря заметил, подстраиваться ли, забыть
        Button под = Button.builder(Component.literal("Подстраиваться"), b -> {
            int[] п = привычки;
            if (п == null || !ClientPlayNetworking.canSend(net.donila.friend.task.Привычки.Меняю.TYPE)) return;
            ClientPlayNetworking.send(new net.donila.friend.task.Привычки.Меняю(п[0] != 0 ? 1 : 0));
        }).bounds(ц - 152, ряд + 58, 150, 20).build();
        подсказка(под, "Боря смотрит, чем ты занимаешься, и подстраивается: делаешь что-то рядом — присоединяется, любимыми делами занимается сам чаще, нелюбимыми — реже, за любимое быстрее растёт опыт. Выкл — не смотрит и ничего не меняет.");
        this.addRenderableWidget(под);
        this.обновить.add(() -> под.setMessage(Component.literal("Подстраиваться: " + (привычки == null ? "…" : вклВыкл(привычки[0] != 0 ? 0 : 1)))));
        this.простая("Забыть мои привычки", ц + 2, ряд + 58, () -> {
            if (ClientPlayNetworking.canSend(net.donila.friend.task.Привычки.Меняю.TYPE)) ClientPlayNetworking.send(new net.donila.friend.task.Привычки.Меняю(2));
        }, "Боря забудет, что заметил о твоих привычках, и начнёт присматриваться заново.");
        // куда выводить реплики — настройка клиента, без сервера
        Button реплики = Button.builder(Component.literal("Реплики: " + ВыводРеплик.куда().подпись), b -> {
            ВыводРеплик.дальше();
            b.setMessage(Component.literal("Реплики: " + ВыводРеплик.куда().подпись));
        }).bounds(ц - 152, ряд + 80, 304, 20).build();
        подсказка(реплики, "Где показывать, что говорит Боря: строкой над инвентарём и серой строкой в чате (её можно перечитать по T), только в чате или только на экране. Своя для каждого игрока.");
        this.addRenderableWidget(реплики);
    }

    private static String цвет(int з) {
        int rgb = НастройкиБори.ЦВЕТА[з];
        return rgb < 0 ? "§7" + НастройкиБори.ЦВЕТА_ИМЕНА[з] : НастройкиБори.ЦВЕТА_ИМЕНА[з];
    }

    private void работа(int ц, int y) {
        Строка[] строки = {
            new Строка("Медь — руда", НастройкиБори.МЕДЬ, НастройкиЭкран::вклВыкл, 2,
                "Если вкл., Боря копает медь в шахте, несёт её по «Отдай руду» и кладёт в рудный сундук. Выкл — медь для него просто камень."),
            new Строка("Редстоун — руда", НастройкиБори.РЕДСТОУН, НастройкиЭкран::вклВыкл, 2,
                "Если вкл., Боря копает редстоун в шахте, несёт его по «Отдай руду» и кладёт в рудный сундук. Выкл — редстоун для него просто камень."),
            new Строка("Ставить блоки по пути", НастройкиБори.БЛОКИ, НастройкиЭкран::вклВыкл, 2,
                "Без просьбы Боря сам ставит столбы и мосты, чтобы пройти. Выкл — без просьбы блоки не ставит; о чём ты просишь, делает как обычно."),
            new Строка("Ходить за мной", НастройкиБори.ИДТИ, НастройкиЭкран::вклВыкл, 2,
                "Боря везде ходит за тобой и не уходит домой. То же, что «Иди за мной» в колесе."),
            new Строка("Брать из моих сундуков", НастройкиБори.СУНДУКИ, НастройкиЭкран::вклВыкл, 2,
                "Боря сам берёт из твоих сундуков, что нужно для дела: дерево, булыжник, железо, топливо, инструменты. Выкл — не берёт, просит у тебя."),
        };
        for (int i = 0; i < строки.length; i++) this.кнопка(строки[i], i % 2 == 0 ? ц - 152 : ц + 2, y + 6 + (i / 2) * 22, 150);
        Button склад = this.кнопка(new Строка("Сортировка склада (весь мир)", НастройкиБори.СОРТИРОВКА, НастройкиЭкран::вклВыкл, 2,
            "Боря сам раскладывает вещи по сундукам склада по категориям и подписям. Одна на весь мир: менять может хозяин мира или оператор."), ц - 152, y + 6 + 3 * 22, 304);
        this.обновить.add(() -> склад.active = значение(НастройкиБори.МОЖНО_СОРТИРОВКУ) == 1);
    }

    private void дом(int ц, int y) {
        ЗоныКлиент.показать();
        this.простая("Здесь наш дом", ц - 152, y + 16, () -> { ЗоныКлиент.отправить(net.donila.friend.entity.ЗоныИгрока.Отметка.ДОМ_ЗДЕСЬ, 0, 0); },
            "Дом — там, где ты стоишь: Боря найдёт постройку вокруг тебя и закрепит её как дом. Нет постройки — квадрат 17×17.");
        this.простая("Дом: отметить углы", ц + 2, y + 16, () -> ЗоныКлиент.отмечать(net.donila.friend.entity.ЗоныИгрока.Отметка.ДОМ_УГЛЫ),
            "Задать дом двумя кликами правой по углам пола. Высоту Боря найдёт сам — от подвала до крыши. Подсказки шагов будут на экране.");
        this.простая("Тут огород (где стою)", ц - 152, y + 42, () -> ЗоныКлиент.отправитьИЖдать(net.donila.friend.entity.ЗоныИгрока.Отметка.ОГОРОД_ТУТ),
            "Огород 9×9 вокруг тебя. Здесь Боря собирает урожай и своей грядки рядом не копает.");
        this.простая("Огород: отметить углы", ц + 2, y + 42, () -> ЗоныКлиент.отмечать(net.donila.friend.entity.ЗоныИгрока.Отметка.ОГОРОД_УГЛЫ),
            "Огород любого размера: два клика правой по противоположным углам. Огородов может быть несколько.");
        this.простая("Тут ферма (где стою)", ц - 152, y + 64, () -> ЗоныКлиент.отправитьИЖдать(net.donila.friend.entity.ЗоныИгрока.Отметка.ФЕРМА_ТУТ),
            "Ферма (загон) 9×9 вокруг тебя. Здесь Боря кормит и разводит зверей и своего загона не строит.");
        this.простая("Ферма: отметить углы", ц + 2, y + 64, () -> ЗоныКлиент.отмечать(net.donila.friend.entity.ЗоныИгрока.Отметка.ФЕРМА_УГЛЫ),
            "Ферма любого размера: два клика правой по противоположным углам загона. Ферм может быть несколько.");
        this.простая("Убрать огороды", ц - 152, y + 90, () -> ЗоныКлиент.отправить(net.donila.friend.entity.ЗоныИгрока.Отметка.УБРАТЬ_ОГОРОДЫ, 0, 0),
            "Убрать все отмеченные огороды. Боря снова сам решает, где грядки.");
        this.простая("Убрать фермы", ц + 2, y + 90, () -> ЗоныКлиент.отправить(net.donila.friend.entity.ЗоныИгрока.Отметка.УБРАТЬ_ФЕРМЫ, 0, 0),
            "Убрать все отмеченные фермы. Боря снова может строить свой загон.");
    }

    static void сундук(int что) {
        if (сундук != null && ClientPlayNetworking.canSend(net.donila.friend.task.СкладИзОкна.Сундук.TYPE))
            ClientPlayNetworking.send(new net.donila.friend.task.СкладИзОкна.Сундук(сундук.asLong(), что));
    }

    public static void пришлоПроСундук(net.donila.friend.task.СкладИзОкна.СундукСейчас с) {
        if (сундук == null || сундук.asLong() != с.где()) return;
        сундукУказание = с.указание();
        сундукМожно = с.можно();
        if (Minecraft.getInstance().gui.screen() instanceof НастройкиЭкран экран) экран.rebuildWidgets();
    }

    private void сундуки(int ц, int y) {
        if (сундук == null || !сундукМожно) return;
        net.donila.friend.task.Склад.Кат[] все = net.donila.friend.task.Склад.Кат.values();
        for (int i = 0; i < все.length; i++) {
            final int к = i;
            String имя = все[i].имя;
            this.addRenderableWidget(подсказка(Button.builder(Component.literal(i == сундукУказание ? "§e› " + имя + " ‹" : имя), b -> сундук(к))
                    .bounds(ц - 154 + (i % 3) * 104, y + 26 + (i / 3) * 22, 100, 20).build(),
                "Этот сундук — под " + все[i].вин + ": разбирая лишнее, Боря понесёт сюда " + все[i].вин + " и другое класть сюда не будет."));
        }
        int низ = y + 26 + ((все.length + 2) / 3) * 22 + 6;
        this.простая("Снять указание", ц - 152, низ, () -> сундук(net.donila.friend.task.СкладИзОкна.СНЯТЬ),
            "Боря снова сам решает, что класть в этот сундук: по рамке и по тому, что ты туда кладёшь.");
        this.простая("Забыть этот сундук", ц + 2, низ, () -> сундук(net.donila.friend.task.СкладИзОкна.ЗАБЫТЬ),
            "Боря забудет, что выучил про этот сундук: указание и что туда клали.");
    }

    /** Вкладка «Звери»: имена над зверями, режим прирученных, «Отведи зверей домой», список друзей с «Забыть»/«Отпустить». */
    private void звери(int ц, int y) {
        if (!зверейСпросил) { зверейСпросил = true; звериМеняю(3, ""); }
        var с = звери;
        Button имена = Button.builder(Component.literal("Имена над зверями: " + (с == null ? "…" : вклВыкл(с.показывать()))), b -> {
            if (звери != null) звериМеняю(звери.показывать() != 0 ? 0 : 1, "");
        }).bounds(ц - 152, y + 4, 150, 20).build();
        подсказка(имена, "Вкл — у зверей, которым Боря дал имя, оно видно, когда наводишь на них. Выкл — имя знает только Боря. Свои бирки игроков Боря не снимает.");
        this.addRenderableWidget(имена);
        Button режим = Button.builder(Component.literal("Ручные: " + (с == null ? "…" : с.режим() == 0 ? "§aза Борей" : "§eу дома")), b -> звериМеняю(5, ""))
            .bounds(ц + 2, y + 4, 150, 20).build();
        подсказка(режим, "Прирученные Борей (не больше трёх). «За Борей» — ходят за ним, но в опасные места (шахта, бой, лава, обрыв, ночь вдали от дома) не идут — ждут у дома. «У дома» — живут у дома.");
        this.addRenderableWidget(режим);
        this.addRenderableWidget(подсказка(Button.builder(Component.literal("Отведи зверей домой"), b -> звериМеняю(6, "")).bounds(ц - 152, y + 26, 304, 20).build(),
            "Боря отведёт прирученных в дом (зона дома), заведёт через дверь и закроет её. Вечером и в дождь он делает это сам."));
        this.звериВыкл(с, net.donila.friend.task.ЗвериДрузья.КУПАТЬ, "Купать", ц - 152, y + 48,
            "Боря иногда моет ручных в воде по колено, когда они испачкались: болото, грязь, долгий дождь. Водных и тех, кто не плавает, не трогает.");
        this.звериВыкл(с, net.donila.friend.task.ЗвериДрузья.ЧЕСАТЬ, "Расчёсывать", ц - 50, y + 48,
            "Боря расчёсывает пушистых зверей: щёткой, если она есть в мешке, или просто руками.");
        this.звериВыкл(с, net.donila.friend.task.ЗвериДрузья.РЕВНОВАТЬ, "Ревность", ц + 52, y + 48,
            "Гладишь или кормишь ручного Бори, долго стоишь с ним рядом — Боря немного ревнует. Мягко и не чаще раза в несколько минут.");
        if (с == null || с.друзья().isEmpty()) return;
        int страниц = (с.друзья().size() + ЗВЕРЕЙ_НА_СТРАНИЦЕ - 1) / ЗВЕРЕЙ_НА_СТРАНИЦЕ;
        зверейСтраница = Math.max(0, Math.min(зверейСтраница, страниц - 1));
        int ряд = y + 76;
        for (int i = зверейСтраница * ЗВЕРЕЙ_НА_СТРАНИЦЕ; i < Math.min(с.друзья().size(), (зверейСтраница + 1) * ЗВЕРЕЙ_НА_СТРАНИЦЕ); i++) {
            var д = с.друзья().get(i);
            String уровень = net.donila.friend.task.ЗвериДрузья.УРОВНИ[Math.max(0, Math.min(3, д.уровень()))];
            String цвет = д.уровень() >= 3 ? "§d" : д.уровень() == 2 ? "§a" : д.уровень() == 1 ? "§e" : "§7";
            Button строка = Button.builder(Component.literal((д.ручной() ? "§6★ §r" : "") + д.имя() + " §7— " + д.вид() + ", " + цвет + уровень + (д.ручной() ? "§6, ручной" : "")), b -> {})
                .bounds(ц - 152, ряд, 236, 20).build();
            строка.active = false;
            this.addRenderableWidget(строка);
            final String uuid = д.uuid();
            if (д.ручной()) this.addRenderableWidget(подсказка(Button.builder(Component.literal("Отпустить"), b -> звериМеняю(4, uuid)).bounds(ц + 88, ряд, 64, 20).build(),
                д.имя() + " снова станет диким: Боря перестанет его водить, хозяина у него не будет. Дружба останется."));
            else this.addRenderableWidget(подсказка(Button.builder(Component.literal("Забыть"), b -> звериМеняю(2, uuid)).bounds(ц + 88, ряд, 64, 20).build(),
                "Боря забудет " + д.имя() + ": дружба начнётся заново, а имя он придумает снова, когда встретит."));
            ряд += 22;
        }
        if (страниц > 1) {
            this.addRenderableWidget(Button.builder(Component.literal("◀"), b -> { зверейСтраница--; this.rebuildWidgets(); }).bounds(ц - 152, ряд + 2, 40, 18).build());
            this.addRenderableWidget(Button.builder(Component.literal("▶"), b -> { зверейСтраница++; this.rebuildWidgets(); }).bounds(ц + 112, ряд + 2, 40, 18).build());
        }
    }

    /** выключатель этапа 2 во вкладке «Звери» (по умолчанию вкл) */
    private void звериВыкл(net.donila.friend.task.ЗвериДрузья.Список с, int флаг, String имя, int x, int y, String про) {
        String знач = с == null ? "…" : вклВыкл((с.выкл() & флаг) == 0 ? 1 : 0);
        this.addRenderableWidget(подсказка(Button.builder(Component.literal(имя + ": " + знач), b -> звериМеняю(7, String.valueOf(флаг))).bounds(x, y, 100, 20).build(), про));
    }

    private void простая(String имя, int x, int y, Runnable что, String про) {
        this.addRenderableWidget(подсказка(Button.builder(Component.literal(имя), b -> что.run()).bounds(x, y, 150, 20).build(), про));
    }

    private Button кнопка(Строка с, int x, int y, int ширина) {
        Button к = Button.builder(Component.literal(с.имя()), b -> {
            int з = значение(с.ключ());
            if (з >= 0) поменять(с.ключ(), (з + 1) % с.значений());
        }).bounds(x, y, ширина, 20).build();
        подсказка(к, с.подсказка());
        this.addRenderableWidget(к);
        this.обновить.add(() -> к.setMessage(Component.literal(с.имя() + ": " + с.подпись().apply(значение(с.ключ())))));
        return к;
    }

    void обновитьПодписи() {
        for (Runnable р : this.обновить) р.run();
    }

    private void запомнитьИмя() {
        if (this.поле != null) this.набрано = this.поле.getValue();
    }

    private void отправитьОбращение() {
        this.запомнитьИмя();
        String имя = Внешность.чистое(this.набрано == null ? "" : this.набрано);
        if (ClientPlayNetworking.canSend(Обращение.Выбрал.TYPE)) ClientPlayNetworking.send(new Обращение.Выбрал(this.род, имя));
        this.обновитьПодписи();
    }

    @Override
    public void onClose() {
        // имя набрано, но «Запомнить» не нажато — тоже сохраняем
        this.запомнитьИмя();
        if (вкладка == 0 && this.набрано != null && !Внешность.чистое(this.набрано).equals(ОбращениеЭкран.имя)) this.отправитьОбращение();
        super.onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor холст, int мышьX, int мышьY, float доля) {
        super.extractRenderState(холст, мышьX, мышьY, доля);
        int ц = this.width / 2, y = 34;
        холст.centeredText(this.font, this.title, ц, 2, 0xFFFFFFFF);
        if (вкладка == 0) {
            холст.text(this.font, "Как Боре звать тебя:", ц - 130, y + 1, 0xFFFFFFFF);
            холст.text(this.font, "Имя:", ц - 130, y + 40, 0xFFFFFFFF);
            холст.centeredText(this.font, Component.literal("§7Боря заметил: §f" + заметил()), ц, y + 60 + 47, 0xFFFFFFFF);
        }
        if (вкладка == 2) {
            холст.centeredText(this.font, Component.literal("§7" + ЗоныКлиент.описание()), ц, y + 2, 0xFFFFFFFF);
            int строка = y + 116;
            for (var с : this.font.split(Component.literal("§7Боря работает в отмеченном огороде и на ферме, свои рядом не строит. Рамки видно 20 с."), Math.min(304, this.width - 16))) {
                холст.centeredText(this.font, с, ц, строка, 0xFFFFFFFF);
                строка += 10;
            }
        }
        if (вкладка == 3) {
            String s = сундук == null ? "Посмотри на сундук и открой окно (J) — тогда скажешь Боре, что в нём держать."
                : !сундукМожно ? "Этот сундук далеко или это не сундук."
                : "Сундук " + сундук.getX() + " " + сундук.getY() + " " + сундук.getZ() + ": "
                    + (сундукУказание < 0 ? "Боря решает сам (по рамке и что ты туда кладёшь)" : "только " + net.donila.friend.task.Склад.Кат.values()[сундукУказание].вин);
            холст.centeredText(this.font, Component.literal("§7" + s), ц, y + 6, 0xFFFFFFFF);
        }
        if (вкладка == 4) {
            var с = звери;
            String s = с == null ? "жду сервер…" : с.друзья().isEmpty() ? "Боря пока ни с кем из зверей не подружился." : null;
            if (s != null) холст.centeredText(this.font, Component.literal("§7" + s), ц, y + 62, 0xFFFFFFFF);
            else if (с.друзья().size() > ЗВЕРЕЙ_НА_СТРАНИЦЕ) {
                int страниц = (с.друзья().size() + ЗВЕРЕЙ_НА_СТРАНИЦЕ - 1) / ЗВЕРЕЙ_НА_СТРАНИЦЕ;
                холст.centeredText(this.font, Component.literal("§7" + (зверейСтраница + 1) + " / " + страниц), ц, y + 76 + ЗВЕРЕЙ_НА_СТРАНИЦЕ * 22 + 7, 0xFFFFFFFF);
            }
        }
        if (значения == null) холст.centeredText(this.font, Component.literal("§7жду сервер…"), ц, this.height - 40, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
