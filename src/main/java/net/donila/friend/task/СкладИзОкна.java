package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.Container;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;

/**
 * Вкладка «Сундуки» в «Настройках Бори»: игрок смотрит на сундук и говорит, что в нём держать.
 * Данные — у сортировки (Склад: указать, указание, забытьСундук; по игроку, mcfriend_sklad.dat), здесь только пакеты.
 */
public final class СкладИзОкна {
    private СкладИзОкна() {}

    public static final int СПРОСИТЬ = -1, СНЯТЬ = -2, ЗАБЫТЬ = -3;
    private static boolean зарегистрировано;

    /** C2S: сундук и что сделать (Кат.ordinal() или СПРОСИТЬ / СНЯТЬ / ЗАБЫТЬ) */
    public record Сундук(long где, int что) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Сундук> TYPE = new CustomPacketPayload.Type<>(McFriend.id("chest_teach"));
        public static final StreamCodec<FriendlyByteBuf, Сундук> CODEC = CustomPacketPayload.codec(Сундук::write, Сундук::read);
        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
        private void write(FriendlyByteBuf buf) { buf.writeLong(this.где); buf.writeVarInt(this.что + 8); }
        private static Сундук read(FriendlyByteBuf buf) { return new Сундук(buf.readLong(), buf.readVarInt() - 8); }
    }

    /** S2C: что сейчас у сундука: указание (ordinal или -1), можно ли (это сундук в доступе) */
    public record СундукСейчас(long где, int указание, boolean можно) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<СундукСейчас> TYPE = new CustomPacketPayload.Type<>(McFriend.id("chest_now"));
        public static final StreamCodec<FriendlyByteBuf, СундукСейчас> CODEC = CustomPacketPayload.codec(СундукСейчас::write, СундукСейчас::read);
        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
        private void write(FriendlyByteBuf buf) { buf.writeLong(this.где); buf.writeVarInt(this.указание + 1); buf.writeBoolean(this.можно); }
        private static СундукСейчас read(FriendlyByteBuf buf) { return new СундукСейчас(buf.readLong(), buf.readVarInt() - 1, buf.readBoolean()); }
    }

    public static synchronized void регистрация() {
        if (зарегистрировано) return;
        зарегистрировано = true;
        PayloadTypeRegistry.serverboundPlay().register(Сундук.TYPE, Сундук.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(СундукСейчас.TYPE, СундукСейчас.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Сундук.TYPE, (с, контекст) -> контекст.server().execute(() -> пришло(контекст.player(), с.где(), с.что())));
    }

    static void пришло(ServerPlayer игрок, long где, int что) {
        if (игрок == null || !(игрок.level() instanceof ServerLevel мир)) return;
        BlockPos p = BlockPos.of(где);
        boolean можно = p.distSqr(игрок.blockPosition()) <= 12 * 12 && мир.hasChunk(p.getX() >> 4, p.getZ() >> 4) && мир.getBlockEntity(p) instanceof Container;
        if (можно) {
            Склад.Кат[] все = Склад.Кат.values();
            if (что >= 0 && что < все.length) Склад.указать(игрок.getUUID(), мир, p, все[что]);
            else if (что == СНЯТЬ) Склад.указать(игрок.getUUID(), мир, p, null);
            else if (что == ЗАБЫТЬ) Склад.забытьСундук(игрок.getUUID(), мир, p);
        }
        Склад.Кат у = можно ? Склад.указание(игрок.getUUID(), p) : null;
        if (ServerPlayNetworking.canSend(игрок, СундукСейчас.TYPE)) ServerPlayNetworking.send(игрок, new СундукСейчас(где, у == null ? -1 : у.ordinal(), можно));
    }
}
