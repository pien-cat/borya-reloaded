/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
 *  net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
 *  net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.saveddata.SavedData
 *  net.minecraft.world.level.saveddata.SavedData$Factory
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.ItemLike
 *  net.minecraft.world.level.Level
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Vec3i
 *  net.minecraft.world.phys.Vec3
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.EntitySpawnReason
 *  net.minecraft.world.level.ServerLevelAccessor
 *  net.minecraft.core.HolderLookup$Provider
 *  net.minecraft.server.MinecraftServer
 */
package net.donila.friend.entity;

import net.donila.friend.port.ДанныеМира;
import net.donila.friend.port.Порт26;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.nbt.ListTag;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.МирЗагружен;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.Уход;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;

public final class Появление
extends ДанныеМира {
    private static final String ИМЯ = "mcfriend_borya_appeared";
    private static final ДанныеМира.Фабрика<Появление> FACTORY = new ДанныеМира.Фабрика<>(Появление::new, Появление::load, null);
    private static final long ПЕРВЫЕ_ДНИ = 1L;
    public static boolean первыеДниНаСтенде;
    private static final boolean СТЕНД;
    private static final long НОВЫЙ_МИР = 1200L;
    private boolean решено;
    private boolean ожидает;
    /** Мультиплеер (карточка 302): в мире живут Бори — каждому новому игроку свой. */
    private boolean сБорей;
    /** хозяин → его Боря. */
    private final Map<UUID, UUID> хозяева = new LinkedHashMap<>();
    /** Карточка 303: хозяин → номер раскраски (0–9) и имя его Бори. */
    private final Map<UUID, Integer> раскраски = new LinkedHashMap<>();
    private final Map<UUID, String> имена = new LinkedHashMap<>();
    private static final Set<UUID> ЗАГРУЖЕНЫ;

    public static boolean первыеДни(Level мир) {
        return (!СТЕНД || первыеДниНаСтенде) && мир.getOverworldClockTime() / 24000L < 1L;
    }

    private Появление() {
    }

    private static Появление load(CompoundTag тег, HolderLookup.Provider реестры) {
        Появление память = new Появление();
        память.ожидает = тег.getBooleanOr("ожидает", false);
        память.решено = тег.getBooleanOr("решено", false);
        память.сБорей = тег.getBooleanOr("сБорей", false);
        ListTag список = тег.getListOrEmpty("хозяева");
        for (int i = 0; i < список.size(); i++) {
            CompoundTag з = список.getCompoundOrEmpty(i);
            if (!Порт26.hasUUID(з, "кто") || !Порт26.hasUUID(з, "боря")) continue;
            UUID кто = Порт26.getUUID(з, "кто");
            память.хозяева.put(кто, Порт26.getUUID(з, "боря"));
            if (з.contains("раскраска")) память.раскраски.put(кто, з.getIntOr("раскраска", 0));
            if (з.contains("имя")) память.имена.put(кто, з.getStringOr("имя", ""));
        }
        return память;
    }

    public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
        тег.putBoolean("ожидает", this.ожидает);
        тег.putBoolean("решено", this.решено);
        тег.putBoolean("сБорей", this.сБорей);
        ListTag список = new ListTag();
        for (Map.Entry<UUID, UUID> е : this.хозяева.entrySet()) {
            CompoundTag з = new CompoundTag();
            Порт26.putUUID(з, "кто", е.getKey());
            Порт26.putUUID(з, "боря", е.getValue());
            Integer р = this.раскраски.get(е.getKey());
            if (р != null) з.putInt("раскраска", р);
            String и = this.имена.get(е.getKey());
            if (и != null) з.putString("имя", и);
            список.add(з);
        }
        тег.put("хозяева", список);
        return тег;
    }

    public static Появление память(MinecraftServer сервер) {
        return (Появление)ДанныеМира.данные(сервер.overworld(), FACTORY, ИМЯ);
    }

    public UUID первыйХозяин() {
        return this.хозяева.isEmpty() ? null : this.хозяева.keySet().iterator().next();
    }

    public java.util.Set<UUID> хозяева() {
        return java.util.Collections.unmodifiableSet(this.хозяева.keySet());
    }

    public boolean естьБоря(UUID кто) {
        return this.хозяева.containsKey(кто);
    }

    public boolean можноЕщё() {
        return this.хозяева.size() < Хозяева.МАКС_ИГРОКОВ;
    }

    /** Раскраска Бори этого хозяина, -1 — ещё не выбрана. */
    public int раскраска(UUID кто) {
        return кто == null ? -1 : this.раскраски.getOrDefault(кто, -1);
    }

    public String имя(UUID кто) {
        return кто == null ? null : this.имена.get(кто);
    }

    /** Раскраски, уже занятые другими хозяевами. */
    public java.util.Set<Integer> занятые(UUID кроме) {
        java.util.Set<Integer> з = new java.util.TreeSet<>();
        for (Map.Entry<UUID, Integer> е : this.раскраски.entrySet()) if (!е.getKey().equals(кроме)) з.add(е.getValue());
        return з;
    }

    public boolean имяЗанято(String имя, UUID кроме) {
        for (Map.Entry<UUID, String> е : this.имена.entrySet()) if (!е.getKey().equals(кроме) && е.getValue().equalsIgnoreCase(имя)) return true;
        return false;
    }

    public void выбрать(UUID кто, int раскраска, String имя) {
        this.раскраски.put(кто, раскраска);
        this.имена.put(кто, имя);
        this.setDirty();
    }

    public void записать(UUID кто, UUID боря) {
        this.хозяева.put(кто, боря);
        this.сБорей = true;
        this.setDirty();
    }

    /** Новому игроку в мире с Борями — свой Боря (не больше 4 на мир). */
    private void своимИгрокам(ServerLevel мир) {
        if (!this.сБорей || Уход.ушёл((Level)мир)) return;
        for (ServerPlayer игрок : мир.players()) {
            if (!this.можноЕщё()) return;
            if (игрок.isSpectator() || this.естьБоря(игрок.getUUID()) || !Появление.загружен(игрок) || Уход.ушёлОт(мир, игрок.getUUID())) continue;
            BoryaEntity боря = Появление.появиться(игрок);
            if (боря == null) continue;
            боря.поздороваться(true);
            McFriend.LOGGER.info("Боря: свой Боря для {} ({} из {})", игрок.getName().getString(), this.хозяева.size(), Хозяева.МАКС_ИГРОКОВ);
        }
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(сервер -> {
            ServerLevel мир = сервер.overworld();
            Появление память = Появление.память(сервер);
            if (!СТЕНД && !память.решено && !память.ожидает && мир.getGameTime() < НОВЫЙ_МИР) {
                память.ожидает = true; // новый мир: решение — при первом входе, сколько бы сервер ни тикал без игроков
                память.setDirty();
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(сервер -> {
            ServerLevel мир = сервер.overworld();
            if (мир.getGameTime() % 100L != 0) return;
            Появление память = (Появление)ДанныеМира.данные(мир, FACTORY, ИМЯ);
            память.своимИгрокам(мир);
            if (!память.ожидает || память.решено || мир.players().isEmpty()) return;
            память.попробовать((ServerPlayer)мир.players().get(0));
        });
        ServerPlayConnectionEvents.JOIN.register((связь, отправитель, сервер) -> Появление.вошёл(связь.getPlayer(), сервер));
        ServerPlayConnectionEvents.DISCONNECT.register((связь, сервер) -> ЗАГРУЖЕНЫ.remove(связь.getPlayer().getUUID()));
        PayloadTypeRegistry.serverboundPlay().register(МирЗагружен.TYPE, МирЗагружен.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(МирЗагружен.TYPE, (знак, context) -> context.server().execute(() -> Появление.загрузился(context.player())));
    }

    public static void загрузился(ServerPlayer игрок) {
        if (игрок != null) {
            ЗАГРУЖЕНЫ.add(игрок.getUUID());
        }
    }

    static boolean загружен(Player игрок) {
        return ЗАГРУЖЕНЫ.contains(игрок.getUUID());
    }

    public static void поздороваться(BoryaEntity боря) {
        if (!Lines.знаем(Lines.ПЕРВАЯ_ФРАЗА)) {
            боря.поздороваться(false);
            return;
        }
        for (Player игрок : боря.level().players()) {
            if (!игрок.isAlive() || игрок.isSpectator() || !Появление.загружен(игрок) || !Teleport.наЭкране(игрок, боря) || !Remark.сказать(боря, Lines.ПЕРВАЯ_ФРАЗА, null)) continue;
            боря.поздороваться(false);
            McFriend.LOGGER.info("Боря: новый мир — ты меня увидел, первая фраза");
            return;
        }
    }

    private static void вошёл(ServerPlayer игрок, MinecraftServer сервер) {
        BoryaEntity боря;
        ЗАГРУЖЕНЫ.remove(игрок.getUUID());
        if (System.getProperty("fabric-api.gametest") != null) {
            return;
        }
        ServerLevel мир = сервер.overworld();
        Появление память = (Появление)ДанныеМира.данные(мир, FACTORY, ИМЯ);
        if (память.решено) {
            return; // свои Бори новым игрокам — в тике (своимИгрокам), когда мир у них загрузился
        }
        if (!память.ожидает && мир.getGameTime() >= НОВЫЙ_МИР) {
            память.решено = true;
            память.setDirty();
            return;
        }
        память.ожидает = true;
        память.setDirty();
        if (игрок.level() == мир) память.попробовать(игрок);
    }

    private void попробовать(ServerPlayer игрок) {
        ServerLevel мир = игрок.level();
        if (!Уход.ушёлОт(мир, игрок.getUUID()) && !this.естьБоря(игрок.getUUID()) && мир.getEntities(ModEntities.BORYA, (BoryaEntity b) -> Хозяева.хозяин(b) == null).isEmpty()) {
            BoryaEntity боря = появиться(игрок);
            if (боря == null) return;
            боря.поздороваться(true);
        }
        this.ожидает = false;
        this.решено = true;
        this.setDirty();
    }

    public static BoryaEntity появиться(ServerPlayer игрок) {
        ServerLevel мир = игрок.level();
        if (Уход.ушёлОт((Level)мир, игрок.getUUID())) {
            McFriend.LOGGER.info("Боря: ушёл от {} навсегда — не появляюсь", игрок.getName().getString());
            return null;
        }
        BoryaEntity боря = (BoryaEntity)ModEntities.BORYA.create((Level)мир, EntitySpawnReason.MOB_SUMMONED);
        if (боря == null) {
            return null;
        }
        боря.bag().setItem(35, new ItemStack((ItemLike)Items.DIRT, 64));
        боря.bag().setItem(36, new ItemStack((ItemLike)Items.DIRT, 64));
        боря.bag().setItem(27, КиркаХозяйки.новая());
        BlockPos я = игрок.blockPosition();
        BlockPos место = Spots.near((BlockGetter)мир, Spots.of((Level)мир), я, 2, 4, 4, 3, я, боря.getBbHeight());
        Vec3 где = Vec3.atBottomCenterOf((Vec3i)(место != null ? место : я));
        float поворот = (float)(Math.atan2(игрок.getZ() - где.z, игрок.getX() - где.x) * 180.0 / Math.PI) - 90.0f;
        боря.snapTo(где.x, где.y, где.z, поворот, 0.0f);
        боря.setYHeadRot(поворот);
        боря.finalizeSpawn((ServerLevelAccessor)мир, мир.getCurrentDifficultyAt(боря.blockPosition()), EntitySpawnReason.COMMAND, null);
        Хозяева.хозяин(боря, игрок.getUUID());
        if (!мир.addFreshEntity((Entity)боря)) return null;
        Появление.память(мир.getServer()).записать(игрок.getUUID(), боря.getUUID());
        McFriend.LOGGER.info("Боря: новый мир — появился рядом с тобой, {}", (Object)боря.blockPosition().toShortString());
        return боря;
    }

    static {
        СТЕНД = System.getProperty("fabric-api.gametest") != null;
        ЗАГРУЖЕНЫ = ConcurrentHashMap.newKeySet();
    }
}

