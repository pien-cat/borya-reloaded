package net.donila.friend.client;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Куда выводить реплики Бори: и в чат, и на экран (плашка над инвентарём), только в чат или только на экран.
 * Настройка клиента — у каждого игрока своя, сервер о ней не знает. Хранится в config/mcfriend-client.properties.
 */
@Environment(EnvType.CLIENT)
public final class ВыводРеплик {
    public enum Куда {
        ВСЁ("в чате и на экране"),
        ЧАТ("только в чате"),
        ЭКРАН("только на экране");

        public final String подпись;

        Куда(String подпись) {
            this.подпись = подпись;
        }
    }

    private static final String КЛЮЧ = "replies";
    private static Куда куда;

    private ВыводРеплик() {
    }

    private static Path файл() {
        return FabricLoader.getInstance().getConfigDir().resolve("mcfriend-client.properties");
    }

    public static Куда куда() {
        if (куда == null) {
            куда = Куда.ВСЁ;
            Path ф = файл();
            if (Files.isRegularFile(ф)) {
                Properties п = new Properties();
                try (Reader r = Files.newBufferedReader(ф, StandardCharsets.UTF_8)) {
                    п.load(r);
                    куда = Куда.valueOf(п.getProperty(КЛЮЧ, "ВСЁ"));
                } catch (Exception e) {
                    куда = Куда.ВСЁ;
                }
            }
        }
        return куда;
    }

    public static void куда(Куда выбор) {
        куда = выбор;
        Path ф = файл();
        Properties п = new Properties();
        try {
            if (Files.isRegularFile(ф)) {
                try (Reader r = Files.newBufferedReader(ф, StandardCharsets.UTF_8)) {
                    п.load(r);
                }
            }
            п.setProperty(КЛЮЧ, выбор.name());
            Files.createDirectories(ф.getParent());
            try (Writer w = Files.newBufferedWriter(ф, StandardCharsets.UTF_8)) {
                п.store(w, "Borya Reloaded: настройки клиента");
            }
        } catch (Exception ignored) {
            // не записалось — выбор действует до перезапуска
        }
    }

    public static void дальше() {
        Куда[] все = Куда.values();
        куда(все[(куда().ordinal() + 1) % все.length]);
    }

    public static boolean вЧат() {
        return куда() != Куда.ЭКРАН;
    }

    public static boolean наЭкран() {
        return куда() != Куда.ЧАТ;
    }
}
