package net.donila.friend.entity;

import net.donila.friend.port.ДанныеМира;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.donila.friend.McFriend;
import net.donila.friend.talk.Lines;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;

/**
 * Как Боря обращается к своему игроку: «она», «он» или нейтрально (по умолчанию), и как зовёт по имени (можно пусто).
 * Выбор хранится в мире по игроку (UUID хозяина Бори). Выбирают в окне «Как Боре звать тебя»: сразу после имени и
 * раскраски при первой встрече, потом — в окне «Настройки Бори» (J). Команда /mcfriend обращение — запасная, для проверок; игроку о ней не говорим.
 *
 * <h2>Разметка в репликах</h2>
 * <ul>
 *   <li>{@code {она|он|нейтрально}} — три формы через «|», например {@code Ты {пропустила|пропустил|не заметила}…}:
 *       подставляется форма по выбору хозяина этого Бори. Внутри формы нельзя «.», «!», «?», «…» (пузырь режет по ним
 *       фразу на куски) и «(» (строки со скобкой Lines откладывает).</li>
 *   <li>{@code {имя}} — как Боря зовёт игрока. Имя не задано — метка пропадает вместе с запятой рядом:
 *       «Знаешь, {имя}, …» → «Знаешь, …».</li>
 * </ul>
 * Подставляет mixin ОбращениеВРечи (сервер, перед тем как фраза попадёт в пузырь). Ничейный Боря и клиент — нейтрально.
 */
public final class Обращение extends ДанныеМира {
    public static final int НЕЙТРАЛЬНО = 0, ОНА = 1, ОН = 2;
    public static final List<String> СЛОВА = List.of("нейтрально", "она", "он");
    public static final int ИМЯ_ДЛИНА = 16;
    private static final String ФАЙЛ = "mcfriend_obrashchenie";
    private static final ДанныеМира.Фабрика<Обращение> ТИП = new ДанныеМира.Фабрика<>(Обращение::new, Обращение::загрузить, null);
    /** {она|он|нейтрально}: внутри без фигурных скобок и «|». */
    public static final Pattern РОД = Pattern.compile("\\{([^{}|]*)\\|([^{}|]*)\\|([^{}|]*)\\}");
    private static final Pattern ИМЯ_БЕЗ = Pattern.compile("\\s*,\\s*\\{имя\\}(?=\\s*[,.!?…—])|,\\s*\\{имя\\}|\\{имя\\}\\s*,\\s*|\\s*\\{имя\\}");
    private static boolean зарегистрировано;

    private final Map<UUID, Integer> род = new HashMap<>();
    private final Map<UUID, String> имена = new HashMap<>();

    private Обращение() {
    }

    private static Обращение загрузить(CompoundTag тег, HolderLookup.Provider реестры) {
        Обращение о = new Обращение();
        CompoundTag р = тег.getCompoundOrEmpty("род");
        for (String к : р.keySet()) {
            try { о.род.put(UUID.fromString(к), Math.max(0, Math.min(2, р.getIntOr(к, 0)))); } catch (IllegalArgumentException ignored) {}
        }
        CompoundTag и = тег.getCompoundOrEmpty("имя");
        for (String к : и.keySet()) {
            try { о.имена.put(UUID.fromString(к), и.getStringOr(к, "")); } catch (IllegalArgumentException ignored) {}
        }
        return о;
    }

    @Override
    public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
        CompoundTag р = new CompoundTag();
        this.род.forEach((к, з) -> р.putInt(к.toString(), з));
        тег.put("род", р);
        CompoundTag и = new CompoundTag();
        this.имена.forEach((к, з) -> и.putString(к.toString(), з));
        тег.put("имя", и);
        return тег;
    }

    public static Обращение память(MinecraftServer сервер) {
        return ДанныеМира.данные(сервер.overworld(), ТИП, ФАЙЛ);
    }

    public int род(UUID кто) {
        return кто == null ? НЕЙТРАЛЬНО : this.род.getOrDefault(кто, НЕЙТРАЛЬНО);
    }

    public String имя(UUID кто) {
        return кто == null ? "" : this.имена.getOrDefault(кто, "");
    }

    public void выбрать(UUID кто, int род, String имя) {
        this.род.put(кто, Math.max(0, Math.min(2, род)));
        if (имя == null || имя.isEmpty()) this.имена.remove(кто);
        else this.имена.put(кто, имя);
        this.setDirty();
    }

    // ---------- подстановка ----------

    /** Подставить формы рода и имя в строку. */
    public static String подставить(String т, int род, String имя) {
        if (т == null || т.indexOf('{') < 0) return т;
        Matcher м = РОД.matcher(т);
        StringBuilder sb = new StringBuilder();
        int группа = род == ОНА ? 1 : род == ОН ? 2 : 3;
        while (м.find()) м.appendReplacement(sb, Matcher.quoteReplacement(м.group(группа)));
        м.appendTail(sb);
        т = sb.toString();
        if (т.contains("{имя}")) {
            if (имя != null && !имя.isEmpty()) т = т.replace("{имя}", имя);
            else {
                boolean вНачале = т.stripLeading().startsWith("{имя}");
                т = ИМЯ_БЕЗ.matcher(т).replaceAll("").trim();
                if (вНачале && !т.isEmpty()) т = Character.toUpperCase(т.charAt(0)) + т.substring(1);
            }
        }
        return т;
    }

    /** Фраза для хозяина этого Бори (на сервере); на клиенте и у ничейного — нейтрально. */
    public static Lines.Фраза подставить(Lines.Фраза фраза, BoryaEntity боря) {
        if (фраза == null || фраза.куски().stream().noneMatch(к -> к.текст() != null && к.текст().indexOf('{') >= 0)) return фраза;
        int род = НЕЙТРАЛЬНО;
        String имя = "";
        if (боря != null && боря.level() instanceof ServerLevel мир) {
            UUID хозяин = Хозяева.хозяин(боря);
            if (хозяин != null) {
                Обращение о = память(мир.getServer());
                род = о.род(хозяин);
                имя = о.имя(хозяин);
            }
        }
        List<Lines.Кусок> куски = new ArrayList<>();
        for (Lines.Кусок к : фраза.куски())
            куски.add(new Lines.Кусок(подставить(к.текст(), род, имя), к.взгляд(), к.голос(), к.пауза(), к.моргнуть()));
        return new Lines.Фраза(List.copyOf(куски), фраза.взгляд(), фраза.голос(), фраза.повадки());
    }

    /** Для Java-строк, которые Боря говорит не через Lines (чат, команды): по игроку. */
    public static String дляИгрока(String т, ServerPlayer игрок) {
        if (т == null || т.indexOf('{') < 0) return т;
        if (игрок == null) return подставить(т, НЕЙТРАЛЬНО, "");
        Обращение о = память(игрок.level().getServer());
        return подставить(т, о.род(игрок.getUUID()), о.имя(игрок.getUUID()));
    }

    // ---------- сеть ----------

    /** Сервер → клиент: что сейчас выбрано (для окна). */
    public record Сейчас(int род, String имя) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Сейчас> TYPE = new CustomPacketPayload.Type<>(McFriend.id("address_now"));
        public static final StreamCodec<FriendlyByteBuf, Сейчас> CODEC = CustomPacketPayload.codec(Сейчас::write, Сейчас::read);

        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.род);
            buf.writeUtf(this.имя);
        }

        private static Сейчас read(FriendlyByteBuf buf) {
            return new Сейчас(buf.readVarInt(), buf.readUtf(64));
        }
    }

    /** Клиент → сервер: выбор игрока. */
    public record Выбрал(int род, String имя) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Выбрал> TYPE = new CustomPacketPayload.Type<>(McFriend.id("address_pick"));
        public static final StreamCodec<FriendlyByteBuf, Выбрал> CODEC = CustomPacketPayload.codec(Выбрал::write, Выбрал::read);

        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.род);
            buf.writeUtf(this.имя);
        }

        private static Выбрал read(FriendlyByteBuf buf) {
            return new Выбрал(buf.readVarInt(), buf.readUtf(64));
        }
    }

    public static synchronized void регистрация() {
        if (зарегистрировано) return;
        зарегистрировано = true;
        PayloadTypeRegistry.clientboundPlay().register(Сейчас.TYPE, Сейчас.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Выбрал.TYPE, Выбрал.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Выбрал.TYPE, (в, контекст) -> контекст.server().execute(() -> выбрал(контекст.player(), в.род(), в.имя(), true)));
        ServerPlayConnectionEvents.JOIN.register((связь, отправитель, сервер) -> сервер.execute(() -> послать(связь.getPlayer())));
        CommandRegistrationCallback.EVENT.register((d, r, e) -> {
            var ветка = Commands.literal("обращение").executes(c -> { c.getSource().sendSuccess(() -> Component.literal(состояние(c.getSource())), false); return 1; });
            for (int i = 0; i < СЛОВА.size(); i++) {
                final int род = i;
                ветка = ветка.then(Commands.literal(СЛОВА.get(i)).executes(c -> {
                    ServerPlayer игрок = c.getSource().getPlayer();
                    if (игрок == null) return 0;
                    выбрал(игрок, род, память(игрок.level().getServer()).имя(игрок.getUUID()), false);
                    c.getSource().sendSuccess(() -> Component.literal(состояние(c.getSource())), false);
                    return 1;
                }));
            }
            d.register(Commands.literal("mcfriend").then(ветка));
        });
    }

    private static String состояние(CommandSourceStack источник) {
        ServerPlayer игрок = источник.getPlayer();
        if (игрок == null) return "Только для игрока.";
        Обращение о = память(игрок.level().getServer());
        String имя = о.имя(игрок.getUUID());
        return "Боря обращается к тебе: " + СЛОВА.get(о.род(игрок.getUUID())) + (имя.isEmpty() ? ", по имени не зовёт" : ", зовёт «" + имя + "»")
            + ". Поменять: настройки Бори (клавиша J).";
    }

    static void послать(ServerPlayer игрок) {
        if (игрок == null || !ServerPlayNetworking.canSend(игрок, Сейчас.TYPE)) return;
        Обращение о = память(игрок.level().getServer());
        ServerPlayNetworking.send(игрок, new Сейчас(о.род(игрок.getUUID()), о.имя(игрок.getUUID())));
    }

    static void выбрал(ServerPlayer игрок, int род, String имя, boolean сказать) {
        if (род < 0 || род > 2) return;
        String чистое = Внешность.чистое(имя);
        if (чистое.contains("{") || чистое.contains("}") || чистое.contains("|")) чистое = чистое.replaceAll("[{}|]", "").trim();
        Обращение о = память(игрок.level().getServer());
        UUID кто = игрок.getUUID();
        boolean то_же = о.род(кто) == род && о.имя(кто).equals(чистое);
        о.выбрать(кто, род, чистое);
        McFriend.LOGGER.info("Боря: обращение — {}: {}, имя «{}»{}", игрок.getName().getString(), СЛОВА.get(род), чистое, то_же ? " (без изменений)" : "");
        послать(игрок);
        if (!сказать || то_же) return;
        BoryaEntity боря = Хозяева.свойБоря(игрок, 32.0);
        if (боря != null && кто.equals(Хозяева.хозяин(боря)) && !боря.isSleeping())
            боря.bubble().сказать(чистое.isEmpty() ? "Понял. Запомнил." : "Понял. Буду звать тебя «" + чистое + "».");
    }
}
