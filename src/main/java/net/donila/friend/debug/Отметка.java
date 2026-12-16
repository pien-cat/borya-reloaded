/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.server.MinecraftServer
 */
package net.donila.friend.debug;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import net.donila.friend.McFriend;
import net.fabricmc.loader.api.FabricLoader;
import net.donila.friend.debug.ЛогБеты;
import net.donila.friend.debug.ОтметкаМир;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Meter;
import net.donila.friend.talk.Bubble;
import net.donila.friend.task.Threat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.MinecraftServer;

public final class Отметка {
    private static final double ВОКРУГ = 40.0;
    private static final AtomicInteger НОМЕР = new AtomicInteger();

    private Отметка() {
    }

    public static int следующая() {
        return НОМЕР.incrementAndGet();
    }

    public static void снимок(MinecraftServer сервер, int номер) {
        String версия = FabricLoader.getInstance().getModContainer("mcfriend")
            .map(мод -> мод.getMetadata().getVersion().getFriendlyString())
            .orElse("неизвестно");
        Отметка.строка(номер, "версия мода: " + версия);
        for (ServerPlayer игрок : сервер.getPlayerList().getPlayers()) {
            ServerLevel мир = игрок.level();
            Отметка.строка(номер, String.format(Locale.ROOT, "ты: %s, %s, здоровье %.1f, режим %s; день %d, время %d, %s", Отметка.место((Entity)игрок), мир.dimension().identifier(), Float.valueOf(игрок.getHealth()), игрок.gameMode.getGameModeForPlayer().getName(), мир.getOverworldClockTime() / 24000L, мир.getOverworldClockTime() % 24000L, мир.isThundering() ? "гроза" : (мир.isRaining() ? "дождь" : "ясно")));
        }
        int борь = 0;
        for (ServerLevel мир : сервер.getAllLevels()) {
            for (BoryaEntity боря : мир.getEntities(ModEntities.BORYA, кто -> true)) {
                ++борь;
                Отметка.боря(номер, мир, боря);
            }
        }
        if (борь == 0) {
            Отметка.строка(номер, "Боря: рядом с тобой его нет, мир вокруг него не загружен");
        }
        ОтметкаМир.сохранить(сервер, номер);
    }

    public static void текст(int номер, String текст) {
        String слова = текст.strip().replaceAll("\\s*\\R\\s*", " / ");
        Отметка.строка(номер, (String)(слова.isEmpty() ? "окно закрыто без слов" : "написал: " + слова));
    }

    private static void боря(int номер, ServerLevel мир, BoryaEntity боря) {
        HomeMemory.Дом дом = боря.дом().дом();
        StringBuilder показатели = new StringBuilder();
        for (Meter показатель : боря.meters().all()) {
            показатели.append(String.format(Locale.ROOT, " %s %.1f", показатель.name(), показатель.value()));
        }
        Отметка.строка(номер, String.format(Locale.ROOT, "Боря: %s, %s, дело «%s», здоровье %.1f,%s", Отметка.место((Entity)боря), мир.dimension().identifier(), боря.tasks().now(), Float.valueOf(боря.getHealth()), показатели));
        Отметка.строка(номер, String.format(Locale.ROOT, "Боря: дом %s, у дома %s, проводы %s, по приказу %s, дорога ходов %d, бил его %s; в мешке: %s", new Object[]{дом == null ? "нет" : String.format(Locale.ROOT, "%.0f %.0f", дом.x(), дом.z()), боря.уДома(), боря.проводить(), боря.ordered(), боря.getRoute().moves().size(), Отметка.имя(боря.getLastHurtByMob()), Отметка.мешок(боря)}));
        Отметка.строка(номер, Отметка.дом(мир, боря));
        long молчит = боря.bubble().молчит() / 20L;
        StringBuilder фразы = new StringBuilder();
        for (Bubble.Прозвучала ф : боря.bubble().прозвучали()) {
            фразы.append(фразы.isEmpty() ? "" : "; ").append(String.format(Locale.ROOT, "«%s» %d с назад%s", ф.текст(), (мир.getGameTime() - ф.когда()) / 20L, ф.место() == null ? "" : " (" + ф.место() + ")"));
        }
        Отметка.строка(номер, String.format(Locale.ROOT, "Боря: молчит %d с; последние фразы: %s", молчит, фразы.isEmpty() ? "нет" : фразы));
        Отметка.строка(номер, "Боря: " + боря.роща().дляОтметки(мир, боря));
        Отметка.строка(номер, ЛогБеты.строка(мир, боря));
        List<Mob> злые = мир.getEntitiesOfClass(Mob.class, боря.getBoundingBox().inflate(40.0), м -> м.isAlive() && м != боря && Threat.угроза((Entity)м));
        for (Mob злой : злые) {
            Отметка.строка(номер, String.format(Locale.ROOT, "злой: %s%s в %.1f бл от Бори, %s, идёт на: %s", Отметка.имя((LivingEntity)злой), злой.isBaby() ? " (мелкий)" : "", Float.valueOf(злой.distanceTo((Entity)боря)), Отметка.место((Entity)злой), Отметка.имя(Threat.наКого(злой))));
        }
        if (злые.isEmpty()) {
            Отметка.строка(номер, "злых ближе 40 блоков к Боре нет");
        }
    }

    private static String дом(ServerLevel мир, BoryaEntity боря) {
        String было;
        ServerPlayer игрок;
        Player class_16572 = мир.getNearestPlayer((Entity)боря, 512.0);
        ServerPlayer ты = class_16572 instanceof ServerPlayer ? (игрок = (ServerPlayer)class_16572) : null;
        List<HomeGuess.Оценка> все = HomeGuess.оценить(мир, ты != null ? ты.blockPosition() : боря.blockPosition(), 48, ты);
        HomeEvents события = боря.событияДома();
        String string = было = события.пункт() == null ? "событий дома не было" : "последнее событие дома: «" + события.пункт().name() + "»";
        if (все.isEmpty()) {
            return "Боря: дом на F9 — построек рядом с тобой нет; " + было;
        }
        HomeGuess.Оценка о = все.get(0);
        return String.format(Locale.ROOT, "Боря: дом на F9 — %.0f %%, ступень «%s»; улики: %s; материал: %s; зон %d; %s", 100.0 * о.вероятность(), о.ступень().слово, о.словами(), о.материалом(), все.size(), было);
    }

    private static String мешок(BoryaEntity боря) {
        StringBuilder что = new StringBuilder();
        for (int i = 0; i < боря.bag().getContainerSize(); ++i) {
            ItemStack вещь = боря.bag().getItem(i);
            if (вещь.isEmpty()) continue;
            что.append(что.isEmpty() ? "" : ", ").append(вещь.getHoverName().getString()).append(" ").append(вещь.getCount());
        }
        return что.isEmpty() ? "пусто" : что.toString();
    }

    private static String место(Entity кто) {
        return String.format(Locale.ROOT, "%.1f %.1f %.1f", кто.getX(), кто.getY(), кто.getZ());
    }

    private static String имя(LivingEntity кто) {
        return кто == null ? "никто" : кто.getName().getString();
    }

    private static void строка(int номер, String что) {
        McFriend.LOGGER.info("ОТМЕТКА {} | {}", (Object)номер, (Object)что);
    }
}

