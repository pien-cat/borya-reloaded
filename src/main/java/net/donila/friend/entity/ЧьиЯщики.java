package net.donila.friend.entity;

import net.donila.friend.port.ДанныеМира;
import net.donila.friend.port.Порт26;
import java.util.UUID;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.HolderLookup;

/**
 * Карточка 305 (добивка): кто из игроков поставил контейнер (сундук, бочку, печь…). Мир — свой файл на измерение.
 * Внутри тика Бори контейнер, поставленный другим игроком, для него «не ящик»: Боря не кладёт туда добычу и
 * ничего оттуда не берёт. Контейнеры без записи (мир, сам Боря, поставлены до этой сборки) — общие, как раньше.
 */
public final class ЧьиЯщики extends ДанныеМира {
    private static final String ИМЯ = "mcfriend_chest_owners";
    private static final ДанныеМира.Фабрика<ЧьиЯщики> FACTORY = new ДанныеМира.Фабрика<>(ЧьиЯщики::new, ЧьиЯщики::load, null);
    private final Long2ObjectOpenHashMap<UUID> чьи = new Long2ObjectOpenHashMap<>();
    private static boolean зарегистрировано;

    private ЧьиЯщики() {
    }

    private static ЧьиЯщики load(CompoundTag тег, HolderLookup.Provider реестры) {
        ЧьиЯщики я = new ЧьиЯщики();
        ListTag список = тег.getListOrEmpty("ящики");
        for (int i = 0; i < список.size(); i++) {
            CompoundTag з = список.getCompoundOrEmpty(i);
            if (Порт26.hasUUID(з, "кто")) я.чьи.put(з.getLongOr("где", 0L), Порт26.getUUID(з, "кто"));
        }
        return я;
    }

    public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
        ListTag список = new ListTag();
        for (Long2ObjectOpenHashMap.Entry<UUID> е : this.чьи.long2ObjectEntrySet()) {
            CompoundTag з = new CompoundTag();
            з.putLong("где", е.getLongKey());
            Порт26.putUUID(з, "кто", е.getValue());
            список.add(з);
        }
        тег.put("ящики", список);
        return тег;
    }

    public static ЧьиЯщики of(ServerLevel мир) {
        return ДанныеМира.данные(мир, FACTORY, ИМЯ);
    }

    public UUID чей(BlockPos где) {
        return this.чьи.get(где.asLong());
    }

    public static void поставил(ServerLevel мир, BlockPos где, Player кто) {
        if (кто == null || !(мир.getBlockEntity(где) instanceof Container)) return;
        ЧьиЯщики я = ЧьиЯщики.of(мир);
        UUID было = я.чьи.put(где.asLong(), кто.getUUID());
        if (!кто.getUUID().equals(было)) {
            я.setDirty();
            McFriend.LOGGER.info("Боря: ящик в {} поставил {} — чужим Борям не трогать", где.toShortString(), кто.getName().getString());
        }
    }

    public static void убрать(ServerLevel мир, BlockPos где) {
        ЧьиЯщики я = ЧьиЯщики.of(мир);
        if (я.чьи.remove(где.asLong()) != null) я.setDirty();
    }

    /** Этот ящик (обе половины двойного сундука) поставил не хозяин этого Бори. */
    public static boolean чужой(Level мир, BlockPos где, BoryaEntity б) {
        if (!(мир instanceof ServerLevel с)) return false;
        UUID хозяин = Хозяева.хозяин(б);
        if (хозяин == null) return false;
        ЧьиЯщики я = ЧьиЯщики.of(с);
        if (я.чьи.isEmpty()) return false;
        UUID кто = я.чей(где);
        if (кто != null && !кто.equals(хозяин)) return true;
        BlockState s = мир.getBlockState(где);
        if (s.getBlock() instanceof ChestBlock && s.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            UUID вторая = я.чей(где.relative(ChestBlock.getConnectedDirection(s)));
            return вторая != null && !вторая.equals(хозяин);
        }
        return false;
    }

    public static synchronized void регистрация() {
        if (зарегистрировано) return;
        зарегистрировано = true;
        PlayerBlockBreakEvents.AFTER.register((мир, игрок, где, что, блок) -> {
            if (мир instanceof ServerLevel с && блок instanceof Container) ЧьиЯщики.убрать(с, где);
        });
    }
}
