package net.donila.friend.entity;

import net.donila.friend.port.ДанныеМира;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.ДомКнопкой;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;

/**
 * Участки, которые игрок отметил в «Настройках Бори»: огород (где растут культуры) и ферма (загон с животными).
 * Хранятся в мире по игроку (mcfriend_zony.dat), отметка — двумя углами или «где стою» (9×9). Боря работает там
 * и свой огород/загон рядом не строит. Там же — «Это наш дом» и границы дома углами (дом — у Бори, HomeMemory).
 *
 * API для других задач (сервер): {@link #огороды(MinecraftServer, UUID)}, {@link #фермы(MinecraftServer, UUID)},
 * {@link #вОгороде}, {@link #наФерме}; для Бори — {@link #огороды(BoryaEntity)}, {@link #фермы(BoryaEntity)} (по его хозяину).
 * Участок — BoundingBox (BlockBox, углы включительно).
 */
public final class ЗоныИгрока extends ДанныеМира {
    public static final int ДОМ = 0, ОГОРОД = 1, ФЕРМА = 2;
    public static final String[] ИМЕНА = {"дом", "огород", "ферма"};
    /** «где стою»: квадрат со стороной 2·ПОЛ+1 и высотой от y-1 до y+3 */
    public static final int ПОЛ = 4;
    public static final int МАКС = 8;
    private static final String ФАЙЛ = "mcfriend_zony";
    private static final ДанныеМира.Фабрика<ЗоныИгрока> ТИП = new ДанныеМира.Фабрика<>(ЗоныИгрока::new, ЗоныИгрока::загрузить, null);
    private static boolean зарегистрировано;

    public record Зона(int тип, BoundingBox где) {}

    private final Map<UUID, List<Зона>> игроки = new HashMap<>();

    private ЗоныИгрока() {
    }

    private static ЗоныИгрока загрузить(CompoundTag тег, HolderLookup.Provider реестры) {
        ЗоныИгрока з = new ЗоныИгрока();
        for (String к : тег.keySet()) {
            UUID кто;
            try { кто = UUID.fromString(к); } catch (IllegalArgumentException e) { continue; }
            CompoundTag т = тег.getCompoundOrEmpty(к);
            List<Зона> зоны = new ArrayList<>();
            for (int i = 0; т.contains("z" + i); i++) {
                int[] а = т.getIntArray("z" + i).orElse(new int[0]);  // тип, x1, y1, z1, x2, y2, z2
                if (а.length == 7) зоны.add(new Зона(а[0], new BoundingBox(а[1], а[2], а[3], а[4], а[5], а[6])));
            }
            з.игроки.put(кто, зоны);
        }
        return з;
    }

    @Override
    public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
        for (Map.Entry<UUID, List<Зона>> e : this.игроки.entrySet()) {
            CompoundTag т = new CompoundTag();
            for (int i = 0; i < e.getValue().size(); i++) т.putIntArray("z" + i, коробка(e.getValue().get(i).тип(), e.getValue().get(i).где()));
            тег.put(e.getKey().toString(), т);
        }
        return тег;
    }

    public static ЗоныИгрока память(MinecraftServer сервер) {
        return ДанныеМира.данные(сервер.overworld(), ТИП, ФАЙЛ);
    }

    public List<Зона> зоны(UUID кто) {
        return кто == null ? List.of() : this.игроки.getOrDefault(кто, List.of());
    }

    private static List<BoundingBox> типа(MinecraftServer сервер, UUID кто, int тип) {
        if (сервер == null || кто == null) return List.of();
        List<BoundingBox> r = new ArrayList<>();
        for (Зона з : память(сервер).зоны(кто)) if (з.тип() == тип) r.add(з.где());
        return r;
    }

    public static List<BoundingBox> огороды(MinecraftServer сервер, UUID кто) { return типа(сервер, кто, ОГОРОД); }
    public static List<BoundingBox> фермы(MinecraftServer сервер, UUID кто) { return типа(сервер, кто, ФЕРМА); }

    private static MinecraftServer сервер(BoryaEntity б) {
        return б == null || б.level().isClientSide() ? null : б.level().getServer();
    }

    /** Огороды хозяина этого Бори (ничейный — нет). */
    public static List<BoundingBox> огороды(BoryaEntity б) { return огороды(сервер(б), Хозяева.хозяин(б)); }
    public static List<BoundingBox> фермы(BoryaEntity б) { return фермы(сервер(б), Хозяева.хозяин(б)); }

    public static boolean вОгороде(BoryaEntity б, BlockPos p) {
        for (BoundingBox з : огороды(б)) if (з.isInside(p)) return true;
        return false;
    }

    public static boolean наФерме(BoryaEntity б, BlockPos p) {
        for (BoundingBox з : фермы(б)) if (з.isInside(p)) return true;
        return false;
    }

    void добавить(UUID кто, int тип, BoundingBox где) {
        List<Зона> зоны = new ArrayList<>(this.зоны(кто));
        зоны.add(new Зона(тип, где));
        // не больше МАКС одного типа — старые уходят первыми
        while (зоны.stream().filter(з -> з.тип() == тип).count() > МАКС) for (int i = 0; i < зоны.size(); i++) if (зоны.get(i).тип() == тип) { зоны.remove(i); break; }
        this.игроки.put(кто, зоны);
        this.setDirty();
    }

    /** Убрать последний отмеченный участок этого типа («Заново» в окне итога отметки). */
    void убратьПоследний(UUID кто, int тип) {
        List<Зона> зоны = new ArrayList<>(this.зоны(кто));
        for (int i = зоны.size() - 1; i >= 0; i--) if (зоны.get(i).тип() == тип) { зоны.remove(i); break; }
        this.игроки.put(кто, зоны);
        this.setDirty();
    }

    void убрать(UUID кто, int тип) {
        List<Зона> зоны = new ArrayList<>(this.зоны(кто));
        зоны.removeIf(з -> з.тип() == тип);
        this.игроки.put(кто, зоны);
        this.setDirty();
    }

    // ---------- сеть ----------

    /** C2S: что сделать. a, b — BlockPos.asLong углов (для «углами»). */
    public record Отметка(int что, long a, long b) implements CustomPacketPayload {
        public static final int ДОМ_УГЛЫ = 0, ОГОРОД_УГЛЫ = 1, ФЕРМА_УГЛЫ = 2, ДОМ_ЗДЕСЬ = 3, ОГОРОД_ТУТ = 4, ФЕРМА_ТУТ = 5, УБРАТЬ_ОГОРОДЫ = 6, УБРАТЬ_ФЕРМЫ = 7, УБРАТЬ_ПОСЛЕДНИЙ = 8;  // 8: a — тип (ОГОРОД/ФЕРМА), «Заново» после отметки
        public static final CustomPacketPayload.Type<Отметка> TYPE = new CustomPacketPayload.Type<>(McFriend.id("zone_mark"));
        public static final StreamCodec<FriendlyByteBuf, Отметка> CODEC = CustomPacketPayload.codec(Отметка::write, Отметка::read);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }

        private void write(FriendlyByteBuf buf) { buf.writeVarInt(this.что); buf.writeLong(this.a); buf.writeLong(this.b); }

        private static Отметка read(FriendlyByteBuf buf) { return new Отметка(buf.readVarInt(), buf.readLong(), buf.readLong()); }
    }

    /** S2C: участки игрока и коробка дома его Бори (тип ДОМ) — для подсветки и подписи в окне. */
    public record Сейчас(List<int[]> зоны) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Сейчас> TYPE = new CustomPacketPayload.Type<>(McFriend.id("zone_now"));
        public static final StreamCodec<FriendlyByteBuf, Сейчас> CODEC = CustomPacketPayload.codec(Сейчас::write, Сейчас::read);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.зоны.size());
            for (int[] з : this.зоны) for (int i = 0; i < 7; i++) buf.writeVarInt(з[i] + (i == 0 ? 0 : 0x4000000));
        }

        private static Сейчас read(FriendlyByteBuf buf) {
            int n = Math.min(64, buf.readVarInt());
            List<int[]> з = new ArrayList<>();
            for (int k = 0; k < n; k++) { int[] а = new int[7]; for (int i = 0; i < 7; i++) а[i] = buf.readVarInt() - (i == 0 ? 0 : 0x4000000); з.add(а); }
            return new Сейчас(з);
        }
    }

    public static synchronized void регистрация() {
        if (зарегистрировано) return;
        зарегистрировано = true;
        PayloadTypeRegistry.serverboundPlay().register(Отметка.TYPE, Отметка.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Сейчас.TYPE, Сейчас.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Отметка.TYPE, (о, контекст) -> контекст.server().execute(() -> отметить(контекст.player(), о.что(), о.a(), о.b())));
        ServerPlayConnectionEvents.JOIN.register((связь, отправитель, сервер) -> сервер.execute(() -> послать(связь.getPlayer())));
    }

    static int[] коробка(int тип, BoundingBox б) {
        return new int[]{тип, б.minX(), б.minY(), б.minZ(), б.maxX(), б.maxY(), б.maxZ()};
    }

    /** Описанная коробка дома Бори (по углам многоугольника), или null. */
    public static BoundingBox коробкаДома(BoryaEntity б) {
        HomeMemory.Дом д = б == null || б.дом() == null ? null : б.дом().дом();
        if (д == null || д.углыX() == null || д.углыX().length == 0) return null;
        float x1 = Float.MAX_VALUE, x2 = -Float.MAX_VALUE, z1 = Float.MAX_VALUE, z2 = -Float.MAX_VALUE;
        for (int i = 0; i < д.углыX().length; i++) { x1 = Math.min(x1, д.углыX()[i]); x2 = Math.max(x2, д.углыX()[i]); z1 = Math.min(z1, д.углыZ()[i]); z2 = Math.max(z2, д.углыZ()[i]); }
        return new BoundingBox((int) Math.floor(x1), д.низ(), (int) Math.floor(z1), (int) Math.ceil(x2) - 1, д.верх(), (int) Math.ceil(z2) - 1);
    }

    public static void послать(ServerPlayer игрок) {
        if (игрок == null || !ServerPlayNetworking.canSend(игрок, Сейчас.TYPE)) return;
        List<int[]> з = new ArrayList<>();
        BoryaEntity б = Хозяева.свойБоря(игрок, -1);
        BoundingBox дом = б != null && игрок.getUUID().equals(Хозяева.хозяин(б)) ? коробкаДома(б) : null;
        if (дом != null) з.add(коробка(ДОМ, дом));
        for (Зона зона : память(игрок.level().getServer()).зоны(игрок.getUUID())) з.add(коробка(зона.тип(), зона.где()));
        ServerPlayNetworking.send(игрок, new Сейчас(з));
    }

    /** Игрок внутри дома своего Бори с запасом (по x/z — многоугольник дома ± запас, по высоте низ-запас..верх+запас). */
    public static boolean вДоме(BoryaEntity б, BlockPos p, int запас) {
        HomeMemory.Дом д = б == null || б.дом() == null ? null : б.дом().дом();
        if (д == null || p.getY() < д.низ() - запас || p.getY() > д.верх() + запас) return false;
        for (int dx = -запас; dx <= запас; dx += Math.max(1, запас)) for (int dz = -запас; dz <= запас; dz += Math.max(1, запас)) {
            BlockPos q = p.offset(dx, 0, dz);
            if (BoryaBed.вДоме(д, new BlockPos(q.getX(), Math.max(д.низ(), Math.min(д.верх(), q.getY())), q.getZ()))) return true;
        }
        return false;
    }

    static void отметить(ServerPlayer игрок, int что, long a, long b) {
        if (игрок == null || !(игрок.level() instanceof ServerLevel мир)) return;
        UUID кто = игрок.getUUID();
        BlockPos ты = игрок.blockPosition();
        BlockPos п1 = BlockPos.of(a), п2 = BlockPos.of(b);
        boolean углы = что == Отметка.ДОМ_УГЛЫ || что == Отметка.ОГОРОД_УГЛЫ || что == Отметка.ФЕРМА_УГЛЫ;
        if (углы && (п1.distSqr(ты) > 128 * 128 || п2.distSqr(ты) > 128 * 128 || Math.abs(п1.getX() - п2.getX()) > 96 || Math.abs(п1.getZ() - п2.getZ()) > 96)) {
            McFriend.LOGGER.info("Боря: зоны — {}: углы слишком далеко, не отмечаю", игрок.getName().getString());
            послать(игрок);
            return;
        }
        ЗоныИгрока з = память(игрок.level().getServer());
        switch (что) {
            case Отметка.ДОМ_ЗДЕСЬ -> {
                BoryaEntity б = свой(игрок);
                if (б != null) ДомКнопкой.закрепить(б, игрок);
            }
            case Отметка.ДОМ_УГЛЫ -> {
                BoryaEntity б = свой(игрок);
                if (б != null) домУглами(б, игрок, мир, п1, п2);
            }
            case Отметка.ОГОРОД_УГЛЫ, Отметка.ФЕРМА_УГЛЫ -> {
                int тип = что == Отметка.ОГОРОД_УГЛЫ ? ОГОРОД : ФЕРМА;
                BoundingBox где = new BoundingBox(Math.min(п1.getX(), п2.getX()), Math.min(п1.getY(), п2.getY()), Math.min(п1.getZ(), п2.getZ()),
                    Math.max(п1.getX(), п2.getX()), Math.max(п1.getY(), п2.getY()), Math.max(п1.getZ(), п2.getZ()));
                з.добавить(кто, тип, где);
                McFriend.LOGGER.info("Боря: зоны — {}: {} углами {}", игрок.getName().getString(), ИМЕНА[тип], где);
            }
            case Отметка.ОГОРОД_ТУТ, Отметка.ФЕРМА_ТУТ -> {
                int тип = что == Отметка.ОГОРОД_ТУТ ? ОГОРОД : ФЕРМА;
                BoundingBox где = new BoundingBox(ты.getX() - ПОЛ, ты.getY() - 1, ты.getZ() - ПОЛ, ты.getX() + ПОЛ, ты.getY() + 3, ты.getZ() + ПОЛ);
                з.добавить(кто, тип, где);
                McFriend.LOGGER.info("Боря: зоны — {}: {} где стоит {}", игрок.getName().getString(), ИМЕНА[тип], где);
            }
            case Отметка.УБРАТЬ_ОГОРОДЫ -> з.убрать(кто, ОГОРОД);
            case Отметка.УБРАТЬ_ФЕРМЫ -> з.убрать(кто, ФЕРМА);
            case Отметка.УБРАТЬ_ПОСЛЕДНИЙ -> { if (a == ОГОРОД || a == ФЕРМА) з.убратьПоследний(кто, (int) a); }
            default -> {}
        }
        послать(игрок);
    }

    private static BoryaEntity свой(ServerPlayer игрок) {
        BoryaEntity б = Хозяева.свойБоря(игрок, -1);
        return б != null && игрок.getUUID().equals(Хозяева.хозяин(б)) ? б : null;
    }

    /** Дом — прямоугольник по двум углам (включительно). Низ и верх — по кликам (не меньше 3 блоков), расширенные
     *  до подвала и крыши (ВысотаДома: кликают обычно по полу). Закрепляется. */
    static void домУглами(BoryaEntity б, ServerPlayer игрок, ServerLevel мир, BlockPos п1, BlockPos п2) {
        int x1 = Math.min(п1.getX(), п2.getX()), x2 = Math.max(п1.getX(), п2.getX()) + 1;
        int z1 = Math.min(п1.getZ(), п2.getZ()), z2 = Math.max(п1.getZ(), п2.getZ()) + 1;
        int низ = Math.min(п1.getY(), п2.getY()), верх = Math.max(Math.max(п1.getY(), п2.getY()), низ + 3);
        int[] авто = ВысотаДома.найти(мир, x1, x2 - 1, z1, z2 - 1, низ);
        McFriend.LOGGER.info("Боря: дом углами — по кликам y {}..{}, по постройке {}", низ, верх, авто == null ? "нет" : авто[0] + ".." + авто[1]);
        if (авто != null) { низ = Math.min(низ, авто[0]); верх = Math.max(верх, авто[1]); }
        HomeMemory.Дом дом = new HomeMemory.Дом((x1 + x2) / 2.0, (z1 + z2) / 2.0, низ, верх,
            new float[]{x1, x2, x2, x1}, new float[]{z1, z1, z2, z2}, HomeGuess.Ступень.ДОМ, 1.0, false, мир.getGameTime(), игрок.getUUID());
        б.дом().поставить(дом);
        ДомКнопкой.закреплён(б.дом(), true);
        McFriend.LOGGER.info("Боря: дом углами — x {}..{}, z {}..{}, y {}..{} ({})", x1, x2 - 1, z1, z2 - 1, низ, верх, игрок.getName().getString());
        игрок.sendOverlayMessage(net.minecraft.network.chat.Component.literal("§aБоря: дом отмечен — по высоте от " + низ + " до " + верх + (авто != null ? " (с подвалом и крышей)" : "") + "."));
    }

    private static final java.util.Set<UUID> ВЫСОТА_ПРОВЕРЕНА = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Раньше дом углами брал высоту только по кликам (3 блока над полом). Закреплённый прямоугольный дом
     *  высотой до 4 блоков расширяется до подвала и крыши — один раз за запуск, когда чанки загружены. Только расширяет. */
    public static void расширитьСтарыйДом(BoryaEntity б) {
        if (б == null || !(б.level() instanceof ServerLevel мир) || ВЫСОТА_ПРОВЕРЕНА.contains(б.getUUID())) return;
        HomeMemory.Дом д = б.дом() == null ? null : б.дом().дом();
        if (д == null || !ДомКнопкой.закреплён(б.дом()) || д.верх() - д.низ() > 4 || д.углыX() == null || д.углыX().length != 4) { ВЫСОТА_ПРОВЕРЕНА.add(б.getUUID()); return; }
        float[] ux = д.углыX(), uz = д.углыZ();
        float x1 = Float.MAX_VALUE, x2 = -Float.MAX_VALUE, z1 = Float.MAX_VALUE, z2 = -Float.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            if (ux[i] != Math.round(ux[i]) || uz[i] != Math.round(uz[i])) { ВЫСОТА_ПРОВЕРЕНА.add(б.getUUID()); return; }
            x1 = Math.min(x1, ux[i]); x2 = Math.max(x2, ux[i]); z1 = Math.min(z1, uz[i]); z2 = Math.max(z2, uz[i]);
        }
        for (int i = 0; i < 4; i++) if ((ux[i] != x1 && ux[i] != x2) || (uz[i] != z1 && uz[i] != z2)) { ВЫСОТА_ПРОВЕРЕНА.add(б.getUUID()); return; }
        if (x2 - x1 > 97 || z2 - z1 > 97) { ВЫСОТА_ПРОВЕРЕНА.add(б.getUUID()); return; }
        int[] авто = ВысотаДома.найти(мир, (int) x1, (int) x2 - 1, (int) z1, (int) z2 - 1, д.низ());
        if (авто == null) {
            if (мир.hasChunk((int) x1 >> 4, (int) z1 >> 4) && мир.hasChunk(((int) x2 - 1) >> 4, ((int) z2 - 1) >> 4)) ВЫСОТА_ПРОВЕРЕНА.add(б.getUUID());
            return;
        }
        ВЫСОТА_ПРОВЕРЕНА.add(б.getUUID());
        int низ = Math.min(д.низ(), авто[0]), верх = Math.max(д.верх(), авто[1]);
        if (низ == д.низ() && верх == д.верх()) return;
        б.дом().поставить(new HomeMemory.Дом(д.x(), д.z(), низ, верх, ux, uz, д.ступень(), д.вероятность(), д.ночует(), д.с(), д.чей()));
        ДомКнопкой.закреплён(б.дом(), true);
        McFriend.LOGGER.info("Боря: дом углами — высота расширена по постройке: y {}..{} → {}..{}", д.низ(), д.верх(), низ, верх);
        UUID хозяин = Хозяева.хозяин(б);
        ServerPlayer игрок = хозяин == null ? null : мир.getServer().getPlayerList().getPlayer(хозяин);
        if (игрок != null) послать(игрок);
    }
}
