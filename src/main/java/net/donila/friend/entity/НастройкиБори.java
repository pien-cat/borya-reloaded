package net.donila.friend.entity;

import net.donila.friend.port.ДанныеМира;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;

/**
 * Окно «Настройки Бори» (клавиша J, кнопка «Настройки» в окне Бори): что выбрал игрок для своего Бори.
 * Хранится в мире по UUID игрока (mcfriend_nastroiki.dat). Ничейный Боря — всё по умолчанию.
 * Выключатели самого Бори («ходить за мной», «брать из моих сундуков», «говорить через ЛЛМ») живут в его NBT
 * («Выключатели», бета) — окно их только переключает; сортировка склада — общая на мир (Склад, /mcfriend сортировка).
 * Обращение — своё хранилище ({@link Обращение}), окно шлёт его пакет.
 */
public final class НастройкиБори extends ДанныеМира {
    /** Свои настройки (в этом хранилище): номер, имя в NBT, по умолчанию, сколько значений. */
    public static final int МЕДЬ = 0, РЕДСТОУН = 1, РАССКАЗЫ = 2, БОЛТАЕТ = 3, БЛОКИ = 4, СВЕЧЕНИЕ = 5;
    private static final String[] ИМЕНА = {"медь", "редстоун", "рассказы", "болтает", "блоки", "свечение"};
    /** медь -1: пока игрок не выбрал — как ответил мир на вопрос Бори (МедьРуда) */
    private static final int[] ПО_УМОЛЧАНИЮ = {-1, 1, 1, 1, 1, 0};  // медь -1 — как ответил мир
    private static final int[] ЗНАЧЕНИЙ = {2, 2, 2, 3, 2, 7};
    /** Чужие выключатели: на Боре и на мире. */
    public static final int ИДТИ = 6, СУНДУКИ = 7, ЛЛМ = 8, СОРТИРОВКА = 9;
    /** только для окна: 1 — игрок может трогать общий выключатель склада (хозяин мира или оператор) */
    public static final int МОЖНО_СОРТИРОВКУ = 10;
    public static final int ВСЕГО = 11;
    public static final String[] ВЫКЛЮЧАТЕЛИ = {"ходить за мной", "брать из моих сундуков", "говорить через ЛЛМ"};

    public static final int БОЛТАЕТ_РЕЖЕ = 0, БОЛТАЕТ_ОБЫЧНО = 1, БОЛТАЕТ_ЧАЩЕ = 2;
    public static final String[] ЦВЕТА_ИМЕНА = {"золотой", "белый", "голубой", "розовый", "зелёный", "фиолетовый", "выкл"};
    public static final int[] ЦВЕТА = {0xFFC83C, 0xFFFFFF, 0x66CCFF, 0xFF88CC, 0x66EE66, 0xB070FF, -1};
    public static final int СВЕЧЕНИЕ_ВЫКЛ = 6;

    private static final String ФАЙЛ = "mcfriend_nastroiki";
    private static final ДанныеМира.Фабрика<НастройкиБори> ТИП = new ДанныеМира.Фабрика<>(НастройкиБори::new, НастройкиБори::загрузить, null);
    private static boolean зарегистрировано;

    private final Map<UUID, int[]> игроки = new HashMap<>();

    private НастройкиБори() {
    }

    private static НастройкиБори загрузить(CompoundTag тег, HolderLookup.Provider реестры) {
        НастройкиБори н = new НастройкиБори();
        for (String к : тег.keySet()) {
            UUID кто;
            try { кто = UUID.fromString(к); } catch (IllegalArgumentException e) { continue; }
            CompoundTag т = тег.getCompoundOrEmpty(к);
            int[] з = ПО_УМОЛЧАНИЮ.clone();
            for (int i = 0; i < ИМЕНА.length; i++) if (т.contains(ИМЕНА[i])) з[i] = ограничить(i, т.getIntOr(ИМЕНА[i], 0));
            н.игроки.put(кто, з);
        }
        return н;
    }

    @Override
    public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
        for (Map.Entry<UUID, int[]> e : this.игроки.entrySet()) {
            CompoundTag т = new CompoundTag();
            for (int i = 0; i < ИМЕНА.length; i++) т.putInt(ИМЕНА[i], e.getValue()[i]);
            тег.put(e.getKey().toString(), т);
        }
        return тег;
    }

    private static int ограничить(int ключ, int значение) {
        return Math.max(0, Math.min(ЗНАЧЕНИЙ[ключ] - 1, значение));
    }

    public static НастройкиБори память(MinecraftServer сервер) {
        return ДанныеМира.данные(сервер.overworld(), ТИП, ФАЙЛ);
    }

    public int значение(UUID кто, int ключ) {
        int[] з = кто == null ? null : this.игроки.get(кто);
        return з == null ? ПО_УМОЛЧАНИЮ[ключ] : з[ключ];
    }

    void поставить(UUID кто, int ключ, int значение) {
        int[] з = this.игроки.computeIfAbsent(кто, к -> ПО_УМОЛЧАНИЮ.clone());
        з[ключ] = ограничить(ключ, значение);
        this.setDirty();
    }

    /** Настройка хозяина этого Бори (сервер). Ничейный, клиент, нет сервера — по умолчанию. */
    public static int у(BoryaEntity б, int ключ) {
        if (б == null || б.level().isClientSide() || б.level().getServer() == null) return ПО_УМОЛЧАНИЮ[ключ];
        return память(б.level().getServer()).значение(Хозяева.хозяин(б), ключ);
    }

    public static boolean вкл(BoryaEntity б, int ключ) {
        return у(б, ключ) != 0;
    }

    /** Для статических проверок без Бори в руках: тот, кто сейчас тикает (Хозяева.тикает), иначе по умолчанию. */
    public static boolean вклУТикающего(int ключ) {
        return у(Хозяева.тикает(), ключ) != 0;
    }

    // ---------- сеть ----------

    /** S2C: все значения (ВСЕГО штук) для окна; на Боре и мире — 0/1. */
    public record Сейчас(int[] значения) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Сейчас> TYPE = new CustomPacketPayload.Type<>(McFriend.id("settings_now"));
        public static final StreamCodec<FriendlyByteBuf, Сейчас> CODEC = CustomPacketPayload.codec(Сейчас::write, Сейчас::read);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.значения.length);
            for (int з : this.значения) buf.writeVarInt(з);
        }

        private static Сейчас read(FriendlyByteBuf buf) {
            int n = Math.min(64, buf.readVarInt());
            int[] з = new int[n];
            for (int i = 0; i < n; i++) з[i] = buf.readVarInt();
            return new Сейчас(з);
        }
    }

    /** C2S: поменять одну настройку. */
    public record Меняю(int ключ, int значение) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Меняю> TYPE = new CustomPacketPayload.Type<>(McFriend.id("settings_set"));
        public static final StreamCodec<FriendlyByteBuf, Меняю> CODEC = CustomPacketPayload.codec(Меняю::write, Меняю::read);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.ключ);
            buf.writeVarInt(this.значение);
        }

        private static Меняю read(FriendlyByteBuf buf) {
            return new Меняю(buf.readVarInt(), buf.readVarInt());
        }
    }

    /** C2S: «пришли, что сейчас» (окно открылось). */
    public record Спросить() implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Спросить> TYPE = new CustomPacketPayload.Type<>(McFriend.id("settings_ask"));
        public static final StreamCodec<FriendlyByteBuf, Спросить> CODEC = CustomPacketPayload.codec((с, buf) -> {}, buf -> new Спросить());

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static synchronized void регистрация() {
        if (зарегистрировано) return;
        зарегистрировано = true;
        // свечение (entity/СвечениеБори, сессия алмазов): «выкл» у хозяина — сервер не зажигает контур; цвет — из трекера Бори (клиент)
        СвечениеБори.МОЖНО = б -> у(б, СВЕЧЕНИЕ) != СВЕЧЕНИЕ_ВЫКЛ;
        СвечениеБори.ЦВЕТ = б -> { int ц = ((ЦветСвеченияБори) (Object) б).цветСвечения(); return ц < 0 ? СвечениеБори.ЗОЛОТО : ц; };
        PayloadTypeRegistry.clientboundPlay().register(Сейчас.TYPE, Сейчас.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Меняю.TYPE, Меняю.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Спросить.TYPE, Спросить.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Меняю.TYPE, (м, контекст) -> контекст.server().execute(() -> поменять(контекст.player(), м.ключ(), м.значение())));
        ServerPlayNetworking.registerGlobalReceiver(Спросить.TYPE, (с, контекст) -> контекст.server().execute(() -> { послать(контекст.player()); ЗоныИгрока.послать(контекст.player()); net.donila.friend.task.Привычки.послать(контекст.player()); }));
        ServerPlayConnectionEvents.JOIN.register((связь, отправитель, сервер) -> сервер.execute(() -> послать(связь.getPlayer())));
    }

    public static int[] сейчас(ServerPlayer игрок) {
        int[] з = new int[ВСЕГО];
        НастройкиБори н = память(игрок.level().getServer());
        for (int i = 0; i < ИМЕНА.length; i++) з[i] = н.значение(игрок.getUUID(), i);
        if (з[МЕДЬ] < 0) з[МЕДЬ] = net.donila.friend.task.МедьРуда.руда(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RAW_COPPER)) ? 1 : 0;  // как ответил мир
        BoryaEntity б = Хозяева.свойБоря(игрок, -1);
        for (int i = 0; i < ВЫКЛЮЧАТЕЛИ.length; i++) з[ИДТИ + i] = б != null && б.switched(ВЫКЛЮЧАТЕЛИ[i]) ? 1 : 0;
        з[СОРТИРОВКА] = net.donila.friend.task.Склад.включено() ? 1 : 0;
        з[МОЖНО_СОРТИРОВКУ] = можноСортировку(игрок) ? 1 : 0;
        return з;
    }

    static boolean можноСортировку(ServerPlayer игрок) {
        return игрок.level().getServer().isSingleplayerOwner(new net.minecraft.server.players.NameAndId(игрок.getGameProfile())) || net.donila.friend.port.Порт26.право(игрок.permissions(), 2);
    }

    public static void послать(ServerPlayer игрок) {
        if (игрок == null || !ServerPlayNetworking.canSend(игрок, Сейчас.TYPE)) return;
        ServerPlayNetworking.send(игрок, new Сейчас(сейчас(игрок)));
    }

    /** Игрок поменял настройку (пакет или тест). */
    public static void поменять(ServerPlayer игрок, int ключ, int значение) {
        if (игрок == null || ключ < 0 || ключ >= ВСЕГО) return;
        if (ключ < ИМЕНА.length) {
            память(игрок.level().getServer()).поставить(игрок.getUUID(), ключ, значение);
            McFriend.LOGGER.info("Боря: настройки — {}: {} = {}", игрок.getName().getString(), ИМЕНА[ключ], ограничить(ключ, значение));
        } else if (ключ <= ЛЛМ) {
            BoryaEntity б = Хозяева.свойБоря(игрок, -1);
            if (б != null && игрок.getUUID().equals(Хозяева.хозяин(б))) {
                б.flip(ВЫКЛЮЧАТЕЛИ[ключ - ИДТИ], значение != 0);
                McFriend.LOGGER.info("Боря: настройки — {}: «{}» = {}", игрок.getName().getString(), ВЫКЛЮЧАТЕЛИ[ключ - ИДТИ], значение != 0);
            }
        } else if (ключ == СОРТИРОВКА && можноСортировку(игрок)) {
            // выключатель склада общий на мир: через его же команду, чтобы снять вопросы и показы как положено
            игрок.level().getServer().getCommands().performPrefixedCommand(игрок.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER).withSuppressedOutput(), "mcfriend сортировка " + (значение != 0 ? "вкл" : "выкл"));
            McFriend.LOGGER.info("Боря: настройки — {}: сортировка склада = {}", игрок.getName().getString(), значение != 0);
        }
        послать(игрок);
    }
}
