/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents
 *  net.minecraft.world.level.saveddata.SavedData
 *  net.minecraft.world.level.saveddata.SavedData$Factory
 *  net.minecraft.world.level.Level
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.nbt.IntTag
 *  net.minecraft.nbt.ListTag
 *  net.minecraft.nbt.StringTag
 *  net.minecraft.nbt.Tag
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.core.HolderLookup$Provider
 */
package net.donila.friend.skills;

import net.donila.friend.port.ДанныеМира;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.entity.Появление;
import net.donila.friend.entity.Хозяева;
import net.minecraft.server.MinecraftServer;
import net.donila.friend.skills.BoryaProgress;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.HolderLookup;

public final class WorldSkills
extends ДанныеМира {
    private static final String ИМЯ = "mcfriend_skills";
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    private static final List<String> ИНСТРУМЕНТЫ_НА_СТЕНДЕ = List.of("borya.и1", "borya.и2", "borya.и3", "borya.и4", "borya.и5");
    private static final ДанныеМира.Фабрика<WorldSkills> FACTORY = new ДанныеМира.Фабрика<WorldSkills>(WorldSkills::новая, WorldSkills::load, null);
    private static volatile WorldSkills сейчас = new WorldSkills();
    /** Мультиплеер, срез 3 (карточка 304): у каждого хозяина свои навыки — «mcfriend_skills_<uuid>»; общий файл мира отдаётся первому хозяину. */
    public static volatile Thread клиентскийПоток;
    private static volatile WorldSkills клиент = new WorldSkills();
    private static final Map<UUID, WorldSkills> СВОИ = new ConcurrentHashMap<>();
    private static volatile MinecraftServer сервер;
    /** Текущий сервер (null вне мира) — для уведомлений из навыков. */
    public static MinecraftServer сервер() { return сервер; }
    volatile boolean отдан;
    /** «Общие» навыки мира — пока в мире нет ни одного хозяина (старый мир до первой встречи). */
    public static final UUID ОБЩИЕ = new UUID(0L, 0L);
    volatile List<String> открытые = List.of();
    volatile int очкиБоя;
    volatile int уровеньБоя;
    volatile int опытБоя;
    volatile List<Integer> стенкиПоказаны;
    volatile List<String> узлыПоказаны;
    volatile Integer ступеньБояПоказана;
    volatile boolean замокБояСломан;
    volatile long прожито = -1L;
    volatile long часыБыли = -1L;
    volatile int очкиБориВзято;
    volatile int очкиБориПоказано;
    volatile Integer ступеньБориПоказана;
    volatile int очкиШахты;
    volatile int уровеньШахты;
    volatile int опытШахты;
    volatile List<Integer> стенкиШахтыПоказаны;
    volatile List<String> узлыШахтыПоказаны;
    volatile Integer ступеньШахтыПоказана;
    volatile boolean киркаШахтыПоказана;
    volatile long вместеВШахте;
    volatile List<String> рудыУчёбы = List.of();
    volatile boolean первыйУголь;
    volatile boolean первоеЖелезо;
    volatile boolean первыйЛазурит;
    volatile List<String> первыеРуды = List.of();
    volatile boolean первоеКопаниеЖдёт;
    volatile long окноШахтыОткрылосьМс;
    volatile boolean вернулсяВИгру;
    volatile long первоеКопаниеЖдётСМс;
    /** Новые ветки (09.12): id ветки → {уровень, опыт, взято очков, показан уровень}. */
    final Map<String, int[]> ветки = new ConcurrentHashMap<>();

    private WorldSkills() {
    }

    private static WorldSkills новая() {
        WorldSkills п = new WorldSkills();
        if (СТЕНД) {
            п.открытые = ИНСТРУМЕНТЫ_НА_СТЕНДЕ;
        }
        return п;
    }

    public static WorldSkills get() {
        if (Thread.currentThread() == клиентскийПоток) return клиент;
        MinecraftServer с = сервер;
        if (с == null || СТЕНД) return сейчас;
        UUID кто = Хозяева.навыкиЧьи();
        if (кто == null) кто = Появление.память(с).первыйХозяин();
        return кто == null ? сейчас : WorldSkills.для(кто);
    }

    public static WorldSkills для(UUID кто) {
        if (ОБЩИЕ.equals(кто)) return сейчас;
        WorldSkills есть = СВОИ.get(кто);
        if (есть != null) return есть;
        MinecraftServer с = сервер;
        if (с == null) return сейчас;
        WorldSkills п = (WorldSkills)ДанныеМира.данные(с.overworld(), new ДанныеМира.Фабрика<WorldSkills>(WorldSkills::новаяДля, WorldSkills::load, null), ИМЯ + "_" + кто);
        СВОИ.put(кто, п);
        return п;
    }

    /** Новые навыки хозяина: первый хозяин получает прогресс мира из старого общего файла. */
    private static WorldSkills новаяДля() {
        WorldSkills старый = сейчас;
        if (старый != null && !старый.отдан) {
            WorldSkills п = WorldSkills.load(старый.save(new CompoundTag(), null), null);
            старый.отдан = true;
            старый.изменено();
            return п;
        }
        return WorldSkills.новая();
    }

    public static UUID первый() {
        MinecraftServer с = сервер;
        return с == null ? null : Появление.память(с).первыйХозяин();
    }

    public static CompoundTag снимок(UUID кто) {
        return WorldSkills.для(кто).save(new CompoundTag(), null);
    }

    /** Клиент: снимок своих навыков с сервера. */
    public static void сКлиента(CompoundTag тег) {
        клиент = WorldSkills.load(тег, null);
    }

    public static void клиентСброс() {
        клиент = new WorldSkills();
    }

    public static void register() {
        ServerLevelEvents.LOAD.register((сервер, мир) -> {
            if (мир.dimension() == Level.OVERWORLD) {
                WorldSkills.открыт(мир);
            }
        });
        ServerLifecycleEvents.SERVER_STARTED.register(с -> {
            сервер = с;
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(с -> {
            сейчас = new WorldSkills();
            сервер = null;
            СВОИ.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(сервер -> BoryaProgress.тик(сервер.overworld()));
    }

    private static void открыт(ServerLevel мир) {
        сейчас = (WorldSkills)ДанныеМира.данные(мир, FACTORY, ИМЯ);
    }

    void изменено() {
        this.setDirty();
    }

    private static WorldSkills load(CompoundTag тег, HolderLookup.Provider реестры) {
        WorldSkills п = new WorldSkills();
        п.открытые = WorldSkills.строки(тег, "открытые");
        п.очкиБоя = тег.getIntOr("очкиБоя", 0);
        п.уровеньБоя = тег.getIntOr("уровеньБоя", 0);
        п.опытБоя = тег.getIntOr("опытБоя", 0);
        п.стенкиПоказаны = тег.contains("стенкиПоказаны") ? WorldSkills.числа(тег, "стенкиПоказаны") : null;
        п.узлыПоказаны = тег.contains("узлыПоказаны") ? WorldSkills.строки(тег, "узлыПоказаны") : null;
        п.ступеньБояПоказана = тег.contains("ступеньБояПоказана") ? Integer.valueOf(тег.getIntOr("ступеньБояПоказана", 0)) : null;
        п.замокБояСломан = тег.getBooleanOr("замокБояСломан", false);
        п.прожито = тег.contains("прожито") ? тег.getLongOr("прожито", 0L) : -1L;
        п.часыБыли = тег.contains("часыБыли") ? тег.getLongOr("часыБыли", 0L) : -1L;
        п.очкиБориВзято = тег.getIntOr("очкиБориВзято", 0);
        п.очкиБориПоказано = тег.getIntOr("очкиБориПоказано", 0);
        п.ступеньБориПоказана = тег.contains("ступеньБориПоказана") ? Integer.valueOf(тег.getIntOr("ступеньБориПоказана", 0)) : null;
        п.очкиШахты = тег.getIntOr("очкиШахты", 0);
        п.уровеньШахты = тег.getIntOr("уровеньШахты", 0);
        п.опытШахты = тег.getIntOr("опытШахты", 0);
        п.стенкиШахтыПоказаны = тег.contains("стенкиШахтыПоказаны") ? WorldSkills.числа(тег, "стенкиШахтыПоказаны") : null;
        п.узлыШахтыПоказаны = тег.contains("узлыШахтыПоказаны") ? WorldSkills.строки(тег, "узлыШахтыПоказаны") : null;
        п.ступеньШахтыПоказана = тег.contains("ступеньШахтыПоказана") ? Integer.valueOf(тег.getIntOr("ступеньШахтыПоказана", 0)) : null;
        п.киркаШахтыПоказана = тег.getBooleanOr("киркаШахтыПоказана", false);
        п.вместеВШахте = тег.getLongOr("вместеВШахте", 0L);
        п.рудыУчёбы = тег.contains("рудыУчёбы") ? WorldSkills.строки(тег, "рудыУчёбы") : List.of();
        п.первыйУголь = тег.getBooleanOr("первыйУголь", false);
        п.первоеЖелезо = тег.getBooleanOr("первоеЖелезо", false);
        п.первыйЛазурит = тег.getBooleanOr("первыйЛазурит", false);
        п.первыеРуды = тег.contains("первыеРуды") ? WorldSkills.строки(тег, "первыеРуды") : List.of();
        п.первоеКопаниеЖдёт = тег.getBooleanOr("первоеКопаниеЖдёт", false);
        п.отдан = тег.getBooleanOr("отдан", false);
        if (тег.contains("ветки")) { CompoundTag в = тег.getCompoundOrEmpty("ветки"); for (String к : в.keySet()) п.ветки.put(к, в.getIntArray(к).map(int[]::clone).orElse(new int[0])); }
        return п;
    }

    public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
        ListTag открытые = new ListTag();
        this.открытые.forEach(s -> открытые.add(StringTag.valueOf((String)s)));
        тег.put("открытые", (Tag)открытые);
        тег.putInt("очкиБоя", this.очкиБоя);
        тег.putInt("уровеньБоя", this.уровеньБоя);
        тег.putInt("опытБоя", this.опытБоя);
        if (this.стенкиПоказаны != null) {
            ListTag стенки = new ListTag();
            this.стенкиПоказаны.forEach(i -> стенки.add(IntTag.valueOf((int)i)));
            тег.put("стенкиПоказаны", (Tag)стенки);
        }
        if (this.узлыПоказаны != null) {
            ListTag узлы = new ListTag();
            this.узлыПоказаны.forEach(s -> узлы.add(StringTag.valueOf((String)s)));
            тег.put("узлыПоказаны", (Tag)узлы);
        }
        if (this.ступеньБояПоказана != null) {
            тег.putInt("ступеньБояПоказана", this.ступеньБояПоказана.intValue());
        }
        тег.putBoolean("замокБояСломан", this.замокБояСломан);
        тег.putBoolean("отдан", this.отдан);
        if (!this.ветки.isEmpty()) { CompoundTag в = new CompoundTag(); this.ветки.forEach((к, з) -> в.putIntArray(к, з.clone())); тег.put("ветки", в); }
        тег.putLong("прожито", this.прожито);
        тег.putLong("часыБыли", this.часыБыли);
        тег.putInt("очкиБориВзято", this.очкиБориВзято);
        тег.putInt("очкиБориПоказано", this.очкиБориПоказано);
        if (this.ступеньБориПоказана != null) {
            тег.putInt("ступеньБориПоказана", this.ступеньБориПоказана.intValue());
        }
        тег.putInt("очкиШахты", this.очкиШахты);
        тег.putInt("уровеньШахты", this.уровеньШахты);
        тег.putInt("опытШахты", this.опытШахты);
        if (this.стенкиШахтыПоказаны != null) {
            ListTag стенки = new ListTag();
            this.стенкиШахтыПоказаны.forEach(i -> стенки.add(IntTag.valueOf((int)i)));
            тег.put("стенкиШахтыПоказаны", (Tag)стенки);
        }
        if (this.узлыШахтыПоказаны != null) {
            ListTag узлы = new ListTag();
            this.узлыШахтыПоказаны.forEach(s -> узлы.add(StringTag.valueOf((String)s)));
            тег.put("узлыШахтыПоказаны", (Tag)узлы);
        }
        if (this.ступеньШахтыПоказана != null) {
            тег.putInt("ступеньШахтыПоказана", this.ступеньШахтыПоказана.intValue());
        }
        тег.putBoolean("киркаШахтыПоказана", this.киркаШахтыПоказана);
        тег.putLong("вместеВШахте", this.вместеВШахте);
        ListTag руды = new ListTag();
        this.рудыУчёбы.forEach(s -> руды.add(StringTag.valueOf((String)s)));
        тег.put("рудыУчёбы", (Tag)руды);
        тег.putBoolean("первыйУголь", this.первыйУголь);
        тег.putBoolean("первоеЖелезо", this.первоеЖелезо);
        тег.putBoolean("первыйЛазурит", this.первыйЛазурит);
        ListTag первые = new ListTag();
        this.первыеРуды.forEach(s -> первые.add(StringTag.valueOf((String)s)));
        тег.put("первыеРуды", (Tag)первые);
        тег.putBoolean("первоеКопаниеЖдёт", this.первоеКопаниеЖдёт);
        return тег;
    }

    private static List<String> строки(CompoundTag тег, String ключ) {
        ArrayList<String> с = new ArrayList<String>();
        ListTag список = тег.getListOrEmpty(ключ);
        for (int i = 0; i < список.size(); ++i) {
            с.add(список.getStringOr(i, ""));
        }
        return List.copyOf(с);
    }

    private static List<Integer> числа(CompoundTag тег, String ключ) {
        ArrayList<Integer> с = new ArrayList<Integer>();
        ListTag список = тег.getListOrEmpty(ключ);
        for (int i = 0; i < список.size(); ++i) {
            с.add(список.getIntOr(i, 0));
        }
        return List.copyOf(с);
    }
}

