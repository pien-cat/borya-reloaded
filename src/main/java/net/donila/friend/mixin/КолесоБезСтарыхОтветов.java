package net.donila.friend.mixin;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelAsk;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wood.Request;
import net.donila.friend.entity.ModEntities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * T20: колесо — снимок на момент открытия. Ответ из старого, всё ещё открытого колеса применялся
 * к новому поручению «дрова» (например, «Руби руками» на новый вопрос про топор).
 * Перехватываем приёмники WheelAsk/WheelPick: при открытии запоминаем поручение и вопрос,
 * при выборе ответ «дрова_*» применяем, только если поручение то же, а для ответа на вопрос — и вопрос тот же.
 * Так же ответы «верстак_*»: вопросы «где поставить печку» и «где поставить верстак» оба ставят вопрос «верстак»,
 * поэтому сверяем метку вопроса — срок ответа ДелаетВещи.ждётДо (у каждого нового вопроса свой).
 * Ответы на вопросы шахты, проводов, снаряжения и еды («шахта_*», «провожу»/«не_провожу», «снаряжение_пока»,
 * «еда_нет») меток вопроса не имеют. Каждый тик считаем, сколько раз у Бори начинался вопрос этого вида
 * (переход «нет вопроса» → «есть»); ответ применяем, только если с открытия колеса новый вопрос не начинался
 * и Боря тот же. «Пока кулаками» без вопроса не применяем (в коде проверки нет — Боря говорил фразу зря).
 * Сами Wheel.открыть/выбрал не меняются.
 */
@Mixin(value = McFriend.class, remap = false)
public abstract class КолесоБезСтарыхОтветов {
    private record Снимок(Request дрова, String вопрос, long ждётДо, long верстак, UUID боря, int[] поколения) {}
    private static final int ВИДОВ = 4;
    private static final Map<UUID, int[]> ПОКОЛЕНИЯ = new ConcurrentHashMap<>();
    private static final Map<UUID, boolean[]> БЫЛ_ВОПРОС = new ConcurrentHashMap<>();
    private static final Map<UUID, Снимок> ОТКРЫТО = new ConcurrentHashMap<>();
    private static final Set<String> НА_ВОПРОС = Set.of(Wheel.РУКАМИ, Wheel.МОЖНО, Wheel.НЕЛЬЗЯ, Wheel.ОТДАЙ, Wheel.ПУСТЬ);

    @Inject(method = "onInitialize", at = @At("RETURN"), remap = false)
    private void обернутьКолесо(CallbackInfo ci) {
        ServerTickEvents.END_SERVER_TICK.register(КолесоБезСтарыхОтветов::считатьВопросы);
        ServerPlayNetworking.unregisterGlobalReceiver(WheelAsk.TYPE.id());
        ServerPlayNetworking.unregisterGlobalReceiver(WheelPick.TYPE.id());
        ServerPlayNetworking.registerGlobalReceiver(WheelAsk.TYPE, (просьба, context) -> context.server().execute(() -> {
            BoryaEntity боря = Wheel.ближний(context.player());
            Request р = боря == null ? null : боря.дрова();
            ОТКРЫТО.put(context.player().getUUID(), new Снимок(р, р == null ? "" : р.вопрос, р == null ? -1L : р.ждётДо, верстак(боря),
                боря == null ? null : боря.getUUID(), поколения(боря).clone()));
            Wheel.открыть(context.player(), просьба);
        }));
        ServerPlayNetworking.registerGlobalReceiver(WheelPick.TYPE, (выбор, context) -> context.server().execute(() -> {
            Снимок с = ОТКРЫТО.remove(context.player().getUUID());
            if (выбор.id().startsWith("дрова_") && с != null) {
                BoryaEntity боря = Wheel.ближний(context.player());
                Request р = боря == null ? null : боря.дрова();
                boolean наВопрос = НА_ВОПРОС.contains(выбор.id());
                if (с.дрова() != р || наВопрос && (р == null || !с.вопрос().equals(р.вопрос) || с.ждётДо() != р.ждётДо)) {
                    McFriend.LOGGER.info("Боря: колесо — «{}» был для другого поручения или вопроса, не применяю", выбор.id());
                    return;
                }
            }
            if (выбор.id().startsWith("верстак_") && с != null && с.верстак() != верстак(Wheel.ближний(context.player()))) {
                McFriend.LOGGER.info("Боря: колесо — «{}» был для другого вопроса, не применяю", выбор.id());
                return;
            }
            int вид = вид(выбор.id());
            if (вид >= 0 && с != null) {
                BoryaEntity боря = Wheel.ближний(context.player());
                boolean тотЖе = боря != null && боря.getUUID().equals(с.боря());
                if (!тотЖе || поколения(боря)[вид] != с.поколения()[вид] || вид == 2 && !вопросы(боря)[2]) {
                    McFriend.LOGGER.info("Боря: колесо — «{}» был для другого вопроса, не применяю", выбор.id());
                    return;
                }
            }
            Wheel.выбрал(context.player(), выбор);
        }));
    }

    /** 0 — шахта, 1 — проводы, 2 — снаряжение, 3 — еда; -1 — ответ не из этих. */
    private static int вид(String id) {
        return switch (id) {
            case Wheel.ШАХТА_ПОШЛИ, Wheel.ШАХТА_НЕТ -> 0;
            case Wheel.ПРОВОЖУ, Wheel.НЕ_ПРОВОЖУ -> 1;
            case Wheel.ПОКА_ТАК -> 2;
            case Wheel.ЕДА_НЕТ -> 3;
            default -> -1;
        };
    }

    private static boolean[] вопросы(BoryaEntity б) {
        return new boolean[]{б.шахта().ждётОтвета(), б.проводить() == BoryaEntity.Проводить.ПРОСИТ,
            б.снаряжение().ждёт(), б.голод().ждётОтвета()};
    }

    private static int[] поколения(BoryaEntity б) {
        return б == null ? new int[ВИДОВ] : ПОКОЛЕНИЯ.computeIfAbsent(б.getUUID(), к -> new int[ВИДОВ]);
    }

    private static void считатьВопросы(MinecraftServer сервер) {
        for (ServerLevel мир : сервер.getAllLevels())
            for (BoryaEntity б : мир.getEntities(ModEntities.BORYA, e -> e.isAlive())) {
                boolean[] сейчас = вопросы(б);
                boolean[] было = БЫЛ_ВОПРОС.put(б.getUUID(), сейчас);
                int[] п = поколения(б);
                for (int i = 0; i < ВИДОВ; i++) if (сейчас[i] && (было == null || !было[i])) п[i]++;
            }
    }

    /** Метка текущего вопроса «где поставить»: -1 — вопроса нет; иначе срок ответа (свой у каждого вопроса). */
    private static long верстак(BoryaEntity боря) {
        if (боря == null || !боря.запасДерева().ждётТвоегоОтвета()) return -1L;
        if (!(боря.tasks().current() instanceof net.donila.friend.task.ДелаетВещи д)) return -2L;
        try {
            var f = net.donila.friend.task.ДелаетВещи.class.getDeclaredField("\u0436\u0434\u0451\u0442\u0414\u043e");
            f.setAccessible(true);
            return f.getLong(д);
        } catch (ReflectiveOperationException e) {
            return -3L;
        }
    }
}
