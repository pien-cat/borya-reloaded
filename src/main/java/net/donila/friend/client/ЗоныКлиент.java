package net.donila.friend.client;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.ЗоныИгрока;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import com.mojang.blaze3d.vertex.PoseStack;

/**
 * Клиент «Настроек Бори»: участки (дом, огород, ферма) с сервера, подсветка рамками и отметка двумя углами —
 * после кнопки «…углами» два клика правой по блокам (сундук и дверь при этом не открываются), 60 с на всё.
 * Подсветка — 20 с после открытия вкладки «Дом» или изменения, и всё время, пока отмечаешь. Пока отмечаешь —
 * подсказка шага на экране («шаг 1/2», «шаг 2/2»); после отметки — окно итога (ИтогОтметкиЭкран: «Готово» / «Заново»).
 */
@Environment(EnvType.CLIENT)
public final class ЗоныКлиент {
    private ЗоныКлиент() {}

    static volatile List<int[]> зоны = List.of();
    /** что отмечаем (ЗоныИгрока.Отметка.*_УГЛЫ) или -1 */
    static int отмечаю = -1;
    static BlockPos первый;
    static long отмечаюДо, показатьДо;
    /** ждём от сервера итог этой отметки (ЗоныИгрока.Отметка.*), чтобы показать окно итога; -1 — не ждём */
    static int ждуИтог = -1;
    static long ждуИтогДо;
    /** подсказки шагов: [что][шаг] */
    static final String[][] ШАГИ = {
        {"Дом, шаг 1/2: встань в нижний угол дома (самый нижний этаж или подвал) и кликни правой по блоку пола",
         "Дом, шаг 2/2: кликни правой по противоположному углу — Боря сам найдёт высоту до крыши"},
        {"Огород, шаг 1/2: кликни правой по блоку в одном углу огорода (по земле или грядке)",
         "Огород, шаг 2/2: кликни правой по противоположному углу огорода"},
        {"Ферма, шаг 1/2: кликни правой по блоку в одном углу загона (по земле у забора)",
         "Ферма, шаг 2/2: кликни правой по противоположному углу загона"},
    };
    private static final float[][] ЦВЕТ = {{1f, 0.8f, 0.25f}, {0.4f, 1f, 0.4f}, {0.55f, 0.75f, 1f}};

    public static void пришло(ЗоныИгрока.Сейчас с) {
        зоны = List.copyOf(с.зоны());
        показать();
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof НастройкиЭкран экран) экран.обновитьПодписи();
        if (ждуИтог >= 0 && System.currentTimeMillis() < ждуИтогДо) {
            int что = ждуИтог;
            ждуИтог = -1;
            if (mc.gui.screen() == null || mc.gui.screen() instanceof НастройкиЭкран) mc.gui.setScreen(new ИтогОтметкиЭкран(что));
        }
    }

    /** Тип участка (ЗоныИгрока.ДОМ/ОГОРОД/ФЕРМА) по коду отметки. */
    static int тип(int что) {
        return switch (что) {
            case ЗоныИгрока.Отметка.ОГОРОД_УГЛЫ, ЗоныИгрока.Отметка.ОГОРОД_ТУТ -> ЗоныИгрока.ОГОРОД;
            case ЗоныИгрока.Отметка.ФЕРМА_УГЛЫ, ЗоныИгрока.Отметка.ФЕРМА_ТУТ -> ЗоныИгрока.ФЕРМА;
            default -> ЗоныИгрока.ДОМ;
        };
    }

    /** Последний участок этого типа с сервера (дом — один; огороды и фермы — новый в конце). */
    static int[] последний(int тип) {
        int[] r = null;
        for (int[] з : зоны) if (з[0] == тип) r = з;
        return r;
    }

    /** Отметить «где стою» и показать итог. */
    static void отправитьИЖдать(int что) {
        ждуИтог = что;
        ждуИтогДо = System.currentTimeMillis() + 5_000;
        отправить(что, 0, 0);
    }

    /** Бросить отметку (открыли настройки и т. п.). */
    static void отмена() {
        отмечаю = -1;
        первый = null;
    }

    public static void сброс() {
        зоны = List.of();
        отмечаю = -1;
        первый = null;
    }

    static void показать() {
        показатьДо = System.currentTimeMillis() + 20_000;
    }

    static int сколько(int тип) {
        int n = 0;
        for (int[] з : зоны) if (з[0] == тип) n++;
        return n;
    }

    static int[] дом() {
        for (int[] з : зоны) if (з[0] == ЗоныИгрока.ДОМ) return з;
        return null;
    }

    /** Начать отметку углами: окно закрывается, дальше — два клика правой по блокам. */
    static void отмечать(int что) {
        отмечаю = что;
        первый = null;
        отмечаюДо = System.currentTimeMillis() + 60_000;
        показать();
        Minecraft mc = Minecraft.getInstance();
        mc.gui.setScreen(null);
    }

    static void отправить(int что, long a, long b) {
        if (ClientPlayNetworking.canSend(ЗоныИгрока.Отметка.TYPE)) ClientPlayNetworking.send(new ЗоныИгрока.Отметка(что, a, b));
    }

    public static void регистрация() {
        UseBlockCallback.EVENT.register((игрок, мир, рука, удар) -> {
            if (!мир.isClientSide() || отмечаю < 0) return InteractionResult.PASS;
            if (System.currentTimeMillis() > отмечаюДо) { отмечаю = -1; первый = null; return InteractionResult.PASS; }
            if (рука != InteractionHand.MAIN_HAND) return InteractionResult.FAIL;
            BlockPos p = удар.getBlockPos();
            if (первый == null) {
                первый = p;
                отмечаюДо = Math.max(отмечаюДо, System.currentTimeMillis() + 30_000);
            } else {
                ждуИтог = отмечаю;
                ждуИтогДо = System.currentTimeMillis() + 5_000;
                отправить(отмечаю, первый.asLong(), p.asLong());
                отмечаю = -1;
                первый = null;
                показать();
            }
            return InteractionResult.FAIL;  // не открывать сундук/дверь и не слать на сервер
        });
    }

    /** Подсказка шага поверх игры, пока отмечаешь углы. */
    public static void подсказка(net.minecraft.client.gui.GuiGraphicsExtractor холст, net.minecraft.client.DeltaTracker время) {
        if (отмечаю < 0) return;
        long осталось = (отмечаюДо - System.currentTimeMillis()) / 1000;
        if (осталось < 0) { отмена(); return; }
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() != null || mc.player == null) return;
        String шаг = ШАГИ[Math.max(0, Math.min(2, отмечаю))][первый == null ? 0 : 1];
        // слева сверху: справа сверху — всплывашки игры, по центру — прицел, снизу — чат и хотбар
        int ш = холст.guiWidth(), ширина = Math.min(ш / 2, 220);
        List<net.minecraft.util.FormattedCharSequence> строки = mc.font.split(Component.literal(шаг), ширина - 12);
        List<net.minecraft.util.FormattedCharSequence> мелко = mc.font.split(Component.literal("§7Сундуки и двери сейчас не открываются · отмена — клавиша J · осталось " + осталось + " с"), ширина - 12);
        int высота = (строки.size() + мелко.size()) * 10 + 10, y = 4;
        холст.fill(4, y, 4 + ширина, y + высота, 0xB0000000);
        y += 5;
        for (net.minecraft.util.FormattedCharSequence с : строки) { холст.text(mc.font, с, 10, y, 0xFFFFFF55, true); y += 10; }
        for (net.minecraft.util.FormattedCharSequence с : мелко) { холст.text(mc.font, с, 10, y, 0xFFFFFFFF, true); y += 10; }
    }

    public static void рисовать(МирКисть.Кадр ctx) {
        long сейчас = System.currentTimeMillis();
        if (сейчас > показатьДо && отмечаю < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || ctx.consumers() == null) return;
        PoseStack ms = ctx.matrixStack();
        Vec3 кам = ctx.camera().getPosition();
        ms.pushPose();
        ms.translate(-кам.x, -кам.y, -кам.z);
        for (int[] з : зоны) {
            float[] ц = ЦВЕТ[Math.max(0, Math.min(2, з[0]))];
            МирКисть.коробка(ms, ctx.consumers(), new AABB(з[1], з[2], з[3], з[4] + 1, з[5] + 1, з[6] + 1).inflate(0.02), ц[0], ц[1], ц[2], 0.18f);
        }
        if (отмечаю >= 0 && первый != null) {
            BlockPos до = первый;
            if (mc.hitResult instanceof BlockHitResult луч && луч.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) до = луч.getBlockPos();
            float[] ц = ЦВЕТ[отмечаю];
            МирКисть.коробка(ms, ctx.consumers(), new AABB(Math.min(первый.getX(), до.getX()), Math.min(первый.getY(), до.getY()), Math.min(первый.getZ(), до.getZ()),
                Math.max(первый.getX(), до.getX()) + 1, Math.max(первый.getY(), до.getY()) + 1, Math.max(первый.getZ(), до.getZ()) + 1).inflate(0.02), ц[0], ц[1], ц[2], 0.6f);
        }
        ms.popPose();
    }

    static String описание() {
        int[] д = дом();
        List<String> s = new ArrayList<>();
        s.add(д == null ? "дом не задан" : "дом: x " + д[1] + "…" + д[4] + ", z " + д[3] + "…" + д[6] + ", высота " + д[2] + "…" + д[5]);
        s.add("огородов: " + сколько(ЗоныИгрока.ОГОРОД) + ", ферм: " + сколько(ЗоныИгрока.ФЕРМА));
        return String.join(" · ", s);
    }
}
