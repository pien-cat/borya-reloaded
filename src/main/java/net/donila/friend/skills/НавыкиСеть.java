package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.Появление;
import net.donila.friend.entity.Хозяева;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;

/**
 * Мультиплеер, срез 3 (карточка 304): навыки по сети.
 * Сервер → клиент: снимок своих навыков (раз в секунду, если изменились, и при входе).
 * Клиент → сервер: действие экрана навыков (взять узел, отметить показ); сервер исполняет его
 * на навыках этого игрока и сам проверяет очки.
 */
public final class НавыкиСеть {
    private static final Map<UUID, CompoundTag> ОТПРАВЛЕНО = new HashMap<>();
    private static boolean зарегистрировано;

    private НавыкиСеть() {
    }

    public record Снимок(CompoundTag тег) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Снимок> TYPE = new CustomPacketPayload.Type<>(McFriend.id("skills_snapshot"));
        public static final StreamCodec<FriendlyByteBuf, Снимок> CODEC = CustomPacketPayload.codec(Снимок::write, Снимок::read);

        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeNbt(this.тег);
        }

        private static Снимок read(FriendlyByteBuf buf) {
            CompoundTag т = buf.readNbt();
            return new Снимок(т == null ? new CompoundTag() : т);
        }
    }

    public record Действие(String что, String а, String б) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Действие> TYPE = new CustomPacketPayload.Type<>(McFriend.id("skills_action"));
        public static final StreamCodec<FriendlyByteBuf, Действие> CODEC = CustomPacketPayload.codec(Действие::write, Действие::read);

        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeUtf(this.что);
            buf.writeUtf(this.а);
            buf.writeUtf(this.б);
        }

        private static Действие read(FriendlyByteBuf buf) {
            return new Действие(buf.readUtf(64), buf.readUtf(4096), buf.readUtf(4096));
        }
    }

    /** Клиент ставит, как отправлять действие на сервер (в общем коде — без клиентских классов). */
    public static volatile java.util.function.Consumer<Действие> ПЕРЕСЫЛКА;

    /** Вызвано экраном навыков на клиенте: переслать то же действие на сервер. На сервере — ничего. */
    public static void сКлиента(String что, String а, String б) {
        java.util.function.Consumer<Действие> п = ПЕРЕСЫЛКА;
        if (п != null && Thread.currentThread() == WorldSkills.клиентскийПоток) п.accept(new Действие(что, а == null ? "" : а, б == null ? "" : б));
    }

    static String через(List<?> л) {
        if (л == null) return "";
        StringBuilder sb = new StringBuilder();
        for (Object о : л) { if (sb.length() > 0) sb.append(','); sb.append(о); }
        return sb.toString();
    }

    public static synchronized void регистрация() {
        if (зарегистрировано) return;
        зарегистрировано = true;
        PayloadTypeRegistry.clientboundPlay().register(Снимок.TYPE, Снимок.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Действие.TYPE, Действие.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Действие.TYPE, (д, контекст) -> контекст.server().execute(() -> НавыкиСеть.исполнить(контекст.player(), д)));
        ServerPlayConnectionEvents.JOIN.register((связь, отправитель, сервер) -> ОТПРАВЛЕНО.remove(связь.getPlayer().getUUID()));
        ServerPlayConnectionEvents.DISCONNECT.register((связь, сервер) -> ОТПРАВЛЕНО.remove(связь.getPlayer().getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(сервер -> {
            if (сервер.getTickCount() % 20 != 0) return;
            for (ServerPlayer игрок : сервер.getPlayerList().getPlayers()) НавыкиСеть.отправить(игрок, false);
        });
    }

    /** Снимок навыков игроку, если изменился (или всегда). Игроку без своего Бори — навыки первого хозяина (одиночная игра до появления). */
    public static void отправить(ServerPlayer игрок, boolean всегда) {
        if (!ServerPlayNetworking.canSend(игрок, Снимок.TYPE)) return;
        UUID чьи = НавыкиСеть.чьи(игрок);
        if (чьи == null) return;
        CompoundTag тег = WorldSkills.снимок(чьи);
        if (!всегда && тег.equals(ОТПРАВЛЕНО.get(игрок.getUUID()))) return;
        ОТПРАВЛЕНО.put(игрок.getUUID(), тег);
        ServerPlayNetworking.send(игрок, new Снимок(тег));
    }

    static UUID чьи(ServerPlayer игрок) {
        Появление память = Появление.память(игрок.level().getServer());
        if (память.естьБоря(игрок.getUUID())) return игрок.getUUID();
        return память.хозяева().isEmpty() ? WorldSkills.ОБЩИЕ : null;
    }

    static List<Integer> числа(String s) {
        List<Integer> л = new ArrayList<>();
        if (s != null && !s.isEmpty()) for (String ч : s.split(",")) л.add(Integer.parseInt(ч.trim()));
        return л;
    }

    static List<String> строки(String s) {
        List<String> л = new ArrayList<>();
        if (s != null && !s.isEmpty()) for (String ч : s.split(",")) л.add(ч);
        return л;
    }

    static void исполнить(ServerPlayer игрок, Действие д) {
        UUID чьи = НавыкиСеть.чьи(игрок);
        if (чьи == null) {
            McFriend.LOGGER.info("Боря: навыки — {} без своего Бори, «{}» не исполнено", игрок.getName().getString(), д.что());
            return;
        }
        boolean[] итог = {true};
        try {
            Хозяева.дляНавыков(чьи, () -> {
                switch (д.что()) {
                    case "borya.взять" -> итог[0] = BoryaProgress.взять(д.а());
                    case "fight.взять" -> итог[0] = FightProgress.взять(д.а());
                    case "mine.взять" -> итог[0] = MineProgress.взять(д.а());
                    case "ветка.взять" -> итог[0] = НовыеВетки.взять(д.а(), д.б());
                    case "fight.показать" -> FightProgress.показать(числа(д.а()), строки(д.б()));
                    case "mine.показать" -> MineProgress.показать(числа(д.а()), строки(д.б()));
                    case "fight.замок" -> FightProgress.замокСломан(Boolean.parseBoolean(д.а()));
                    case "tiers.показать" -> SkillTiers.показать(д.а(), Integer.parseInt(д.б()));
                    case "mine.окно" -> MineProgress.окноШахтыОткрылось();
                    case "mine.вИгре" -> MineProgress.вИгре();
                    case "mine.кирка" -> MineProgress.показатьКирку();
                    default -> итог[0] = false;
                }
            });
        } catch (RuntimeException e) {
            McFriend.LOGGER.warn("Боря: навыки — плохое действие {} от {}: {}", д, игрок.getName().getString(), e.toString());
            итог[0] = false;
        }
        McFriend.LOGGER.info("Боря: навыки — {} «{}» {} от {}: {}", д.что(), д.а(), д.б(), игрок.getName().getString(), итог[0] ? "да" : "нет");
        НавыкиСеть.отправить(игрок, true);
    }
}
