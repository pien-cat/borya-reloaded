package net.donila.friend.entity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;

/**
 * Карточка 303: раскраска и имя своего Бори.
 * Сервер спрашивает хозяина, у чьего Бори ещё нет раскраски (через 3 с после появления, потом раз в минуту,
 * пока не выберет). Клиент показывает экран: имя + 10 раскрасок, занятые другими — недоступны.
 * Сервер проверяет выбор (номер, занятость, имя) и пишет в реестр Появления; Боря сверяется с реестром
 * в своём тике.
 */
public final class Внешность {
    public static final List<String> РАСКРАСКИ = List.of("Чёрный", "Рыжий", "Трёхцветный", "Дымчатый", "Шоколадный",
            "Кремовый", "Голубой", "Сиамский", "Полосатый", "Смокинг");
    public static final int ИМЯ_ДЛИНА = 16;
    private static final long ПЕРВЫЙ_РАЗ = 60L;
    private static final long СНОВА = 1200L;
    private static final Map<UUID, Long> СПРОСИТЬ_В = new HashMap<>();
    private static boolean зарегистрировано;

    private Внешность() {
    }

    /** Сервер → клиент: выбери. занятые — номера, взятые другими; ошибка — почему прошлый выбор не принят. */
    public record Спросить(List<Integer> занятые, String ошибка) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Спросить> TYPE = new CustomPacketPayload.Type<>(McFriend.id("look_ask"));
        public static final StreamCodec<FriendlyByteBuf, Спросить> CODEC = CustomPacketPayload.codec(Спросить::write, Спросить::read);

        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.занятые.size());
            for (int н : this.занятые) buf.writeVarInt(н);
            buf.writeUtf(this.ошибка);
        }

        private static Спросить read(FriendlyByteBuf buf) {
            int n = Math.min(buf.readVarInt(), РАСКРАСКИ.size());
            java.util.ArrayList<Integer> з = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) з.add(buf.readVarInt());
            return new Спросить(List.copyOf(з), buf.readUtf(256));
        }
    }

    /** Клиент → сервер: выбранные раскраска и имя. */
    public record Выбрал(int раскраска, String имя) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Выбрал> TYPE = new CustomPacketPayload.Type<>(McFriend.id("look_pick"));
        public static final StreamCodec<FriendlyByteBuf, Выбрал> CODEC = CustomPacketPayload.codec(Выбрал::write, Выбрал::read);

        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.раскраска);
            buf.writeUtf(this.имя);
        }

        private static Выбрал read(FriendlyByteBuf buf) {
            return new Выбрал(buf.readVarInt(), buf.readUtf(64));
        }
    }

    public static synchronized void регистрация() {
        if (зарегистрировано) return;
        зарегистрировано = true;
        PayloadTypeRegistry.clientboundPlay().register(Спросить.TYPE, Спросить.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Выбрал.TYPE, Выбрал.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Выбрал.TYPE, (в, контекст) -> контекст.server().execute(() -> Внешность.выбрал(контекст.player(), в)));
        ServerPlayConnectionEvents.JOIN.register((связь, отправитель, сервер) -> СПРОСИТЬ_В.remove(связь.getPlayer().getUUID()));
        ServerPlayConnectionEvents.DISCONNECT.register((связь, сервер) -> СПРОСИТЬ_В.remove(связь.getPlayer().getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(сервер -> {
            long сейчас = сервер.getTickCount();
            if (сейчас % 20 != 0) return;
            Появление память = Появление.память(сервер);
            for (ServerPlayer игрок : сервер.getPlayerList().getPlayers()) {
                UUID кто = игрок.getUUID();
                if (!память.естьБоря(кто) || память.раскраска(кто) >= 0) continue;
                Long когда = СПРОСИТЬ_В.get(кто);
                if (когда == null) { СПРОСИТЬ_В.put(кто, сейчас + ПЕРВЫЙ_РАЗ); continue; }
                if (сейчас < когда) continue;
                СПРОСИТЬ_В.put(кто, сейчас + СНОВА);
                Внешность.спросить(игрок, память, "");
            }
        });
    }

    static void спросить(ServerPlayer игрок, Появление память, String ошибка) {
        if (!ServerPlayNetworking.canSend(игрок, Спросить.TYPE)) return;
        ServerPlayNetworking.send(игрок, new Спросить(List.copyOf(память.занятые(игрок.getUUID())), ошибка));
        McFriend.LOGGER.info("Боря: внешность — спросила {} (занято {}){}", игрок.getName().getString(), память.занятые(игрок.getUUID()), ошибка.isEmpty() ? "" : ", " + ошибка);
    }

    /** Имя без кодов форматирования и управляющих символов, пробелы схлопнуты, не длиннее 16. */
    public static String чистое(String имя) {
        if (имя == null) return "";
        StringBuilder sb = new StringBuilder();
        int[] знаки = имя.codePoints().toArray();
        for (int i = 0; i < знаки.length; i++) {
            int c = знаки[i];
            if (c == '§') { i++; continue; }  // код форматирования: § и буква после него
            if (Character.isISOControl(c) || Character.getType(c) == Character.FORMAT) continue;
            if (Character.isWhitespace(c)) c = ' ';
            if (c == ' ' && (sb.length() == 0 || sb.charAt(sb.length() - 1) == ' ')) continue;
            sb.appendCodePoint(c);
        }
        String s = sb.toString().trim();
        if (s.codePointCount(0, s.length()) > ИМЯ_ДЛИНА) s = s.substring(0, s.offsetByCodePoints(0, ИМЯ_ДЛИНА)).trim();
        return s;
    }

    static void выбрал(ServerPlayer игрок, Выбрал в) {
        Появление память = Появление.память(игрок.level().getServer());
        UUID кто = игрок.getUUID();
        String имя = чистое(в.имя());
        String нельзя = null;
        if (!память.естьБоря(кто)) нельзя = "у тебя нет своего Бори";
        else if (память.раскраска(кто) >= 0) нельзя = "раскраска уже выбрана";
        else if (в.раскраска() < 0 || в.раскраска() >= РАСКРАСКИ.size()) нельзя = "нет такой раскраски";
        else if (память.занятые(кто).contains(в.раскраска())) нельзя = РАСКРАСКИ.get(в.раскраска()) + " уже занят — выбери другой";
        else if (имя.isEmpty()) нельзя = "придумай имя";
        else if (память.имяЗанято(имя, кто)) нельзя = "имя «" + имя + "» уже занято";
        McFriend.LOGGER.info("Боря: внешность — {} выбрал(а) {} «{}»: {}", игрок.getName().getString(), в.раскраска(), имя, нельзя == null ? "да" : "нет, " + нельзя);
        if (нельзя != null) {
            if (память.естьБоря(кто) && память.раскраска(кто) < 0) Внешность.спросить(игрок, память, нельзя);
            return;
        }
        память.выбрать(кто, в.раскраска(), имя);
        СПРОСИТЬ_В.remove(кто);
        BoryaEntity боря = Хозяева.свойБоря(игрок, -1.0);
        if (боря != null && кто.equals(Хозяева.хозяин(боря))) {
            Внешность.сверить(боря);
            боря.bubble().сказать("Теперь я " + имя + ". Мур.");
        }
    }

    /** Тик Бори (раз в секунду): раскраска и имя — как в реестре его хозяина. */
    public static void сверить(BoryaEntity б) {
        if (!(б.level() instanceof net.minecraft.server.level.ServerLevel мир)) return;
        UUID хозяин = Хозяева.хозяин(б);
        if (хозяин == null) return;
        Появление память = Появление.память(мир.getServer());
        СХозяином с = (СХозяином)(Object)б;
        int р = память.раскраска(хозяин);
        if (с.раскраскаБори() != р) с.раскраскаБори(р);
        String имя = память.имя(хозяин);
        if (имя != null && (б.getCustomName() == null || !имя.equals(б.getCustomName().getString()))) б.setCustomName(Component.literal(имя));
    }
}
