package net.donila.friend.home;

import net.minecraft.server.players.NameAndId;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.MinecraftServer;

/**
 * Игра по сети (мир открыт «для сети»): хозяйка мира выдаёт и забирает команды у гостей, не выходя из мира.
 *   /админ            — у кого из гостей сейчас есть команды
 *   /админ Ник да     — дать команды (уровень, как у оператора своего мира: /gamemode, /tp, /give…)
 *   /админ Ник нет    — забрать
 * Команду видит и может вызвать только хозяйка мира; на выделенном сервере её нет (там есть /op и /deop).
 * Выданное живёт до выхода из мира: при следующем открытии гости снова без команд.
 * Если мир открыт для сети с «Разрешить читы: Вкл», команды есть у всех, и забрать их так нельзя — об этом команда скажет.
 */
public final class АдминПоСети {
    private АдминПоСети() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((d, r, e) -> d.register(
            Commands.literal("админ").requires(АдминПоСети::хозяйка)
                .executes(c -> список(c.getSource()))
                .then(Commands.argument("игрок", EntityArgument.player())
                    .executes(c -> про(c.getSource(), EntityArgument.getPlayer(c, "игрок")))
                    .then(Commands.literal("да").executes(c -> дать(c.getSource(), EntityArgument.getPlayer(c, "игрок"), true)))
                    .then(Commands.literal("нет").executes(c -> дать(c.getSource(), EntityArgument.getPlayer(c, "игрок"), false))))));
    }

    static boolean хозяйка(CommandSourceStack src) {
        ServerPlayer я = src.getPlayer();
        MinecraftServer с = src.getServer();
        return я != null && с != null && !с.isDedicatedServer() && с.isSingleplayerOwner(new NameAndId(я.getGameProfile()));
    }

    private static boolean естьКоманды(MinecraftServer с, ServerPlayer кто) {
        return с.getPlayerList().isOp(new NameAndId(кто.getGameProfile()));
    }

    private static int список(CommandSourceStack src) {
        MinecraftServer с = src.getServer();
        StringBuilder sb = new StringBuilder();
        for (ServerPlayer p : с.getPlayerList().getPlayers()) {
            if (с.isSingleplayerOwner(new NameAndId(p.getGameProfile()))) continue;
            sb.append(sb.length() == 0 ? "" : ", ").append(p.getName().getString()).append(естьКоманды(с, p) ? " — есть" : " — нет");
        }
        String текст = sb.length() == 0 ? "Гостей в мире нет." : "Команды у гостей: " + sb + ". Дать: /админ Ник да, забрать: /админ Ник нет";
        src.sendSuccess(() -> Component.literal(текст), false);
        return 1;
    }

    private static int про(CommandSourceStack src, ServerPlayer кто) {
        MinecraftServer с = src.getServer();
        String имя = кто.getName().getString();
        src.sendSuccess(() -> Component.literal(имя + (естьКоманды(с, кто) ? ": команды есть" : ": команд нет")
            + ". /админ " + имя + " да | нет"), false);
        return 1;
    }

    private static int дать(CommandSourceStack src, ServerPlayer кто, boolean да) {
        MinecraftServer с = src.getServer();
        String имя = кто.getName().getString();
        if (с.isSingleplayerOwner(new NameAndId(кто.getGameProfile()))) {
            src.sendFailure(Component.literal("Это ты, хозяйка мира: у тебя команды и так есть, если мир с читами."));
            return 0;
        }
        PlayerList игроки = с.getPlayerList();
        if (да) игроки.op(new NameAndId(кто.getGameProfile()));
        else игроки.deop(new NameAndId(кто.getGameProfile()));
        boolean есть = естьКоманды(с, кто);
        McFriend.LOGGER.info("Боря: админка по сети — {} {}: теперь команды {}", имя, да ? "выдана" : "забрана", есть ? "есть" : "нет");
        if (!да && есть) {
            src.sendFailure(Component.literal("У " + имя + " команды остались: мир открыт для сети с «Разрешить читы: Вкл», так они есть у всех. Открывай мир для сети с читами «Выкл»."));
            return 0;
        }
        src.sendSuccess(() -> Component.literal(имя + (есть ? ": команды выданы." : ": команды забраны.")), false);
        кто.sendSystemMessage(Component.literal(есть ? "Тебе выдали команды в этом мире." : "У тебя забрали команды в этом мире."));
        return 1;
    }
}
