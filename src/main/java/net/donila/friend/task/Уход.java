package net.donila.friend.task;

import net.donila.friend.port.ДанныеМира;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.talk.Lines;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.Level;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;

/**
 * Боря ушёл навсегда (замуровали). Копия класса беты.
 * Карточка 305: уход — по хозяину. Раньше один флаг на мир: замуровал один игрок своего Борю —
 * исчезали Бори у всех, а новые игроки не получали своего. Теперь «ушёл» — набор хозяев; Боря без хозяина
 * (старый мир) по-прежнему закрывает мир целиком (флаг «ушёл»). Сообщение — только хозяину.
 */
public final class Уход extends ДанныеМира {
    public static final boolean ВКЛЮЧЁН = true;
    static final int ЧАСТИЦ = 320;
    private static final String ИМЯ = "mcfriend_borya_left";
    private static final ДанныеМира.Фабрика<Уход> FACTORY = new ДанныеМира.Фабрика<>(Уход::new, Уход::load, null);
    /** Ушёл ничейный Боря (одиночная игра до мультиплеера) — мир закрыт для Борь целиком. */
    private boolean ушёл;
    /** Хозяева, от которых их Боря ушёл. */
    private final Set<UUID> отКого = new LinkedHashSet<>();

    private Уход() {
    }

    private static Уход load(CompoundTag тег, HolderLookup.Provider реестры) {
        Уход у = new Уход();
        у.ушёл = тег.getBooleanOr("ушёл", false);
        ListTag список = тег.getListOrEmpty("отКого");
        for (int i = 0; i < список.size(); i++) { if (список.get(i) instanceof net.minecraft.nbt.IntArrayTag м && м.size() == 4) у.отКого.add(net.minecraft.core.UUIDUtil.uuidFromIntArray(м.getAsIntArray())); }
        return у;
    }

    public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
        тег.putBoolean("ушёл", this.ушёл);
        ListTag список = new ListTag();
        for (UUID кто : this.отКого) список.add(new net.minecraft.nbt.IntArrayTag(net.minecraft.core.UUIDUtil.uuidToIntArray(кто)));
        тег.put("отКого", список);
        return тег;
    }

    private static Уход of(MinecraftServer сервер) {
        return (Уход)ДанныеМира.данные(сервер.overworld(), FACTORY, ИМЯ);
    }

    /** Мир закрыт для всех Борь (ушёл ничейный Боря старого мира). */
    public static boolean ушёл(Level мир) {
        return мир instanceof ServerLevel с && Уход.of(с.getServer()).ушёл;
    }

    /** Боря этого хозяина ушёл (или мир закрыт целиком). */
    public static boolean ушёлОт(Level мир, UUID хозяин) {
        if (!(мир instanceof ServerLevel с)) return false;
        Уход у = Уход.of(с.getServer());
        return у.ушёл || хозяин != null && у.отКого.contains(хозяин);
    }

    /** Этому Боре нельзя быть в мире. */
    public static boolean ушёл(BoryaEntity б) {
        return Уход.ушёлОт(б.level(), Хозяева.хозяин(б));
    }

    public static void забытьДляПроверки(ServerLevel мир) {
        Уход у = Уход.of(мир.getServer());
        у.ушёл = false;
        у.отКого.clear();
        у.setDirty();
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((сущность, мир) -> {
            if (сущность instanceof BoryaEntity б && Уход.ушёл(б)) {
                McFriend.LOGGER.info("Боря: он ушёл навсегда (хозяин {}) — не появляется", Хозяева.хозяин(б));
                сущность.discard();
            }
        });
    }

    static void предупредить(BoryaEntity who, Player ты) {
        McFriend.LOGGER.info("Боря: замуровал — ты снова заложил проход: предупреждаю");
        who.bubble().замолчать();
        if (ты != null) {
            who.ворчать(Lines.ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ, Set.of(), ты);
            ты.sendSystemMessage(Component.translatable("mcfriend.walled.warn").withStyle(ChatFormatting.RED));
        } else {
            who.ворчатьНеГлядя(Lines.ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ);
        }
    }

    static void сказатьПрощай(BoryaEntity who, Player ты) {
        who.bubble().замолчать();
        if (ты != null) {
            who.ворчать(Lines.ЗАМУРОВАН_УХОЖУ, Set.of(), ты);
        } else {
            who.ворчатьНеГлядя(Lines.ЗАМУРОВАН_УХОЖУ);
        }
    }

    static void уйти(BoryaEntity who, ServerLevel мир) {
        if (who.isRemoved()) {
            return;
        }
        Vec3 где = who.position();
        мир.sendParticles((ParticleOptions)ParticleTypes.PORTAL, где.x, где.y + (double)who.getBbHeight() * 0.5, где.z, 320, 0.6, (double)who.getBbHeight() * 0.5, 0.6, 0.8);
        мир.playSound(null, где.x, где.y, где.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0f, 1.0f);
        LightningBolt молния = (LightningBolt)EntityTypes.LIGHTNING_BOLT.create((Level)мир, EntitySpawnReason.MOB_SUMMONED);
        if (молния != null) {
            молния.snapTo(где.x, где.y, где.z);
            мир.addFreshEntity((Entity)молния);
        }
        UUID хозяин = Хозяева.хозяин(who);
        Уход у = Уход.of(мир.getServer());
        if (хозяин == null) {
            у.ушёл = true;
            for (ServerPlayer игрок : Хозяева.безФильтра(() -> мир.getServer().getPlayerList().getPlayers())) {
                игрок.sendSystemMessage(Component.translatable("mcfriend.walled.left").withStyle(ChatFormatting.RED));
            }
        } else {
            у.отКого.add(хозяин);
            ServerPlayer игрок = мир.getServer().getPlayerList().getPlayer(хозяин);
            if (игрок != null) игрок.sendSystemMessage(Component.translatable("mcfriend.walled.left").withStyle(ChatFormatting.RED));
        }
        у.setDirty();
        McFriend.LOGGER.info("Боря: ушёл навсегда (хозяин {}), у {} {} {}", хозяин, Math.round(где.x), Math.round(где.y), Math.round(где.z));
        who.discard();
    }
}
