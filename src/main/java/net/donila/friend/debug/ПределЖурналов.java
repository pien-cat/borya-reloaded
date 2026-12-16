package net.donila.friend.debug;

import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

/**
 * T23: журналы mcfriend/действия и mcfriend/игрок росли без предела (~20–45 МБ в час).
 * Здесь — ротация: файл больше ПРЕДЕЛ закрывается, следующая запись идёт в новый файл,
 * в каждой папке остаётся не больше ХРАНИТЬ файлов. Сами ActionLog/PlayerTrace не меняются,
 * их поля и методы берутся отражением.
 */
public final class ПределЖурналов {
    public static final long ПРЕДЕЛ = 5L * 1024 * 1024;
    public static final int ХРАНИТЬ = 10;
    private static final int КАЖДЫЕ = 200;

    private ПределЖурналов() {}

    public static void register() {
        Path корень = FabricLoader.getInstance().getGameDir().resolve("mcfriend");
        подрезать(корень.resolve("игрок"), ХРАНИТЬ);
        ServerTickEvents.END_SERVER_TICK.register(сервер -> {
            if (сервер.getTickCount() % КАЖДЫЕ != 0) return;
            try {
                if (большой(корень.resolve("действия"))) сменить(ActionLog.class, "писатель", "действия");
                if (большой(корень.resolve("игрок"))) сменитьИгрока(сервер.getPlayerList().getPlayers(), корень.resolve("игрок"));
            } catch (Exception беда) {
                McFriend.LOGGER.warn("Предел журналов Бори: {}", беда.toString());
            }
        });
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) ПределЖурналовКлиент.register(корень);
    }

    /** Самый новый .txt в папке больше предела. */
    static boolean большой(Path папка) throws IOException {
        if (!Files.isDirectory(папка)) return false;
        try (Stream<Path> файлы = Files.list(папка)) {
            Path новый = файлы.filter(ф -> ф.getFileName().toString().endsWith(".txt")).max(Path::compareTo).orElse(null);
            return новый != null && Files.size(новый) > ПРЕДЕЛ;
        }
    }

    /** Закрыть писателя ActionLog; при следующей строке он сам откроет новый файл и уберёт старые. */
    static void сменить(Class<?> класс, String поле, String что) throws Exception {
        Field f = класс.getDeclaredField(поле);
        f.setAccessible(true);
        BufferedWriter был = (BufferedWriter) f.get(null);
        if (был == null) return;
        f.set(null, null);
        try { был.close(); } catch (IOException ignored) {}
        McFriend.LOGGER.info("Журнал Бори «{}» больше {} МБ — начинаю новый файл", что, ПРЕДЕЛ >> 20);
    }

    @SuppressWarnings("unchecked")
    private static void сменитьИгрока(List<ServerPlayer> игроки, Path папка) throws Exception {
        Field поле = PlayerTrace.class.getDeclaredField("ПИШЕМ");
        поле.setAccessible(true);
        Map<UUID, BufferedWriter> пишем = (Map<UUID, BufferedWriter>) поле.get(null);
        if (пишем.isEmpty()) return;
        Method начать = PlayerTrace.class.getDeclaredMethod("начать", ServerPlayer.class);
        начать.setAccessible(true);
        List<UUID> были = new ArrayList<>(пишем.keySet());
        for (BufferedWriter в : пишем.values()) try { в.close(); } catch (IOException ignored) {}
        пишем.clear();
        подрезать(папка, ХРАНИТЬ - были.size());
        for (ServerPlayer кто : игроки) if (были.contains(кто.getUUID())) начать.invoke(null, кто);
        McFriend.LOGGER.info("Журнал Бори «игрок» больше {} МБ — начинаю новый файл", ПРЕДЕЛ >> 20);
    }

    /** Оставить в папке не больше оставить самых новых .txt. */
    static void подрезать(Path папка, int оставить) {
        if (!Files.isDirectory(папка)) return;
        try (Stream<Path> файлы = Files.list(папка)) {
            List<Path> все = файлы.filter(ф -> ф.getFileName().toString().endsWith(".txt")).sorted().toList();
            for (int i = 0; i < все.size() - Math.max(0, оставить); i++) Files.deleteIfExists(все.get(i));
        } catch (IOException беда) {
            McFriend.LOGGER.warn("Предел журналов Бори: {}", беда.toString());
        }
    }
}
