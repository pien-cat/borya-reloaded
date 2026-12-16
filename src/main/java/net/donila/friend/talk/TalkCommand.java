package net.donila.friend.talk;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class TalkCommand {
   private static final double NEAR = 32.0;

   private TalkCommand() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("mcfriend")
                     .then(
                        Commands.literal("answer")
                           .then(
                              Commands.argument("line", LongArgumentType.longArg(1L))
                                 .then(Commands.argument("index", IntegerArgumentType.integer(-1)).executes(TalkCommand::answer))
                           )
                     ))
                  .then(Commands.literal("talk").executes(TalkCommand::test))
            )
         );
   }

   private static int answer(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
      Talk.Reply reply = Talk.answer(LongArgumentType.getLong(context, "line"), IntegerArgumentType.getInteger(context, "index"), player);
      player.sendSystemMessage(Component.literal(reply.taken() ? "\u2192 " + reply.text() : "(" + reply.text() + ")").withStyle(ChatFormatting.GRAY));
      return reply.taken() ? 1 : 0;
   }

   private static int test(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
      BoryaEntity who = null;
      double best = 1024.0;

      for (BoryaEntity one : player.level().getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(32.0))) {
         double distance = one.distanceToSqr(player);
         if (distance < best) {
            best = distance;
            who = one;
         }
      }

      if (who == null) {
         player.sendSystemMessage(
            Component.literal("(\u0411\u043e\u0440\u0438 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442)").withStyle(ChatFormatting.GRAY)
         );
         return 0;
      } else {
         BoryaEntity speaker = who;
         Talk.Line line = Talk.begin(
            speaker,
            player,
            "\u043f\u0440\u043e\u0432\u0435\u0440\u043a\u0430",
            "\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430 \u0440\u0430\u0437\u0433\u043e\u0432\u043e\u0440\u0430. \u0412\u044b\u0431\u0435\u0440\u0438 \u043e\u0442\u0432\u0435\u0442 \u0438\u043b\u0438 \u043f\u0440\u043e\u043c\u043e\u043b\u0447\u0438.",
            List.of("\u0434\u0430", "\u043d\u0435\u0442", "\u043d\u0435 \u0437\u043d\u0430\u044e"),
            true,
            20,
            speaker.switched("\u0433\u043e\u0432\u043e\u0440\u0438\u0442\u044c \u0447\u0435\u0440\u0435\u0437 \u041b\u041b\u041c"),
            null
         );
         line.then = answer -> player.sendSystemMessage(
            Component.literal("<" + speaker.getName().getString() + "> \u043f\u043e\u043d\u044f\u043b: \u00ab" + answer + "\u00bb")
         );
         return 1;
      }
   }
}
