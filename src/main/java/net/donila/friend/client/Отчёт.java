package net.donila.friend.client;

import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Отправка отметки (B) разработчику: текст игрока, версии, список модов и конец latest.log уходят POST-ом
 * на приёмник Borya Reloaded (Cloudflare Worker), тот пересылает файлом в Telegram. Только по кнопке игрока.
 * Ник, имя пользователя ОС, домашняя папка и IP в логе заменяются. Токена бота в моде нет — он в воркере.
 */
@Environment(EnvType.CLIENT)
public final class Отчёт {
    /** Приёмник Borya Reloaded (Cloudflare Worker). Пусто — кнопки «Отправить» нет. */
    private static final String ПРИЁМНИК = "";
    /** Для проверки и своих сборок: -Dborya.reports=http://… ; -Dborya.reports= (пусто) выключает. */
    public static final String АДРЕС = System.getProperty("borya.reports", ПРИЁМНИК);
    private static final int СТРОК_ЛОГА = 400;
    private static final int МАКС_ЛОГ = 150 * 1024;
    private static final long ПАУЗА_МС = 60_000L;
    private static final Pattern IP = Pattern.compile("\\b\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?\\b");
    private static volatile long последний;

    private Отчёт() {
    }

    public static boolean можно() {
        return !АДРЕС.isEmpty();
    }

    /** Через сколько секунд можно снова (0 — можно сейчас). */
    public static int ждать() {
        long прошло = System.currentTimeMillis() - последний;
        return прошло >= ПАУЗА_МС ? 0 : (int) ((ПАУЗА_МС - прошло + 999) / 1000);
    }

    public static void отправить(int номер, String текст) {
        Minecraft mc = Minecraft.getInstance();
        if (!можно()) return;
        int ж = ждать();
        if (ж > 0) {
            сказать(mc, Component.literal("Отчёт уже отправлялся, следующий можно через " + ж + " с").withStyle(ChatFormatting.YELLOW));
            return;
        }
        последний = System.currentTimeMillis();
        String ник = mc.getUser() == null ? "" : mc.getUser().getName();
        Path лог = mc.gameDirectory.toPath().resolve("logs").resolve("latest.log");
        сказать(mc, Component.literal("Отправляю отметку " + номер + " разработчику…").withStyle(ChatFormatting.GRAY));
        Thread поток = new Thread(() -> {
            String итог;
            boolean ок = false;
            try {
                Thread.sleep(1500L);  // строки «ОТМЕТКА» со снимком пишет сервер — даём дописать
                JsonObject т = new JsonObject();
                т.addProperty("app", "borya-reloaded");
                т.addProperty("mod", FabricLoader.getInstance().getModContainer("mcfriend").map(м -> м.getMetadata().getVersion().getFriendlyString()).orElse("?"));
                т.addProperty("mc", SharedConstants.getCurrentVersion().name());
                т.addProperty("mark", номер);
                т.addProperty("text", обезличить(текст.strip(), ник));
                т.addProperty("mods", моды());
                т.addProperty("log", обезличить(хвост(лог), ник));
                HttpClient клиент = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
                HttpRequest запрос = HttpRequest.newBuilder(URI.create(АДРЕС)).timeout(Duration.ofSeconds(20))
                        .header("content-type", "application/json; charset=utf-8")
                        .POST(HttpRequest.BodyPublishers.ofString(т.toString(), StandardCharsets.UTF_8)).build();
                HttpResponse<String> ответ = клиент.send(запрос, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                ок = ответ.statusCode() == 200;
                итог = ок ? "Отметка " + номер + " отправлена разработчику. Спасибо!"
                        : "Отметка " + номер + " не отправилась (" + ответ.statusCode() + "): " + ошибка(ответ.body());
                McFriend.LOGGER.info("ОТМЕТКА {} | отчёт: {}", номер, ок ? "отправлен" : "ответ " + ответ.statusCode());
            } catch (Exception e) {
                итог = "Отметка " + номер + " не отправилась: нет связи с приёмником. Пришли logs/latest.log в канал t.me/boryareloaded";
                McFriend.LOGGER.info("ОТМЕТКА {} | отчёт не отправлен: {}", номер, e.toString());
            }
            if (!ок) последний = 0L;
            final String что = итог;
            final boolean зелёный = ок;
            mc.execute(() -> сказать(mc, Component.literal(что).withStyle(зелёный ? ChatFormatting.GREEN : ChatFormatting.RED)));
        }, "Borya report");
        поток.setDaemon(true);
        поток.start();
    }

    private static void сказать(Minecraft mc, Component что) {
        if (mc.player != null) mc.player.sendSystemMessage(что);
    }

    private static String ошибка(String тело) {
        try {
            var э = com.google.gson.JsonParser.parseString(тело).getAsJsonObject();
            if (э.has("error")) return э.get("error").getAsString();
        } catch (Exception ignored) {
        }
        return тело.length() > 80 ? тело.substring(0, 80) : тело;
    }

    static String моды() {
        List<String> строки = new ArrayList<>();
        for (var м : FabricLoader.getInstance().getAllMods()) {
            String id = м.getMetadata().getId();
            if (м.getContainingMod().isPresent()) continue;  // вложенные модули (fabric-*-v1 внутри fabric-api)
            строки.add(id + " " + м.getMetadata().getVersion().getFriendlyString());
        }
        строки.sort(Comparator.naturalOrder());
        return String.join("\n", строки);
    }

    static String хвост(Path лог) {
        try {
            List<String> все = Files.readAllLines(лог, StandardCharsets.UTF_8);
            List<String> конец = все.subList(Math.max(0, все.size() - СТРОК_ЛОГА), все.size());
            String т = String.join("\n", конец);
            return т.length() > МАКС_ЛОГ ? т.substring(т.length() - МАКС_ЛОГ) : т;
        } catch (Exception e) {
            return "(latest.log не прочитан: " + e + ")";
        }
    }

    /** Убирает ник, имя пользователя ОС, домашнюю папку и IP. */
    static String обезличить(String т, String ник) {
        String дом = System.getProperty("user.home", "");
        if (дом.length() > 3) {
            т = т.replace(дом, "~");
            т = т.replace(дом.replace('\\', '/'), "~");
        }
        String юзер = System.getProperty("user.name", "");
        if (юзер.length() >= 3) т = т.replace(юзер, "user");
        if (ник != null && ник.length() >= 3) т = т.replace(ник, "Игрок");
        return IP.matcher(т).replaceAll("x.x.x.x");
    }
}
