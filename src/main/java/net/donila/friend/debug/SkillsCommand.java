package net.donila.friend.debug;

import net.donila.friend.port.Порт26;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SkillsCommand {
   private SkillsCommand() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "\u043d\u0430\u0432\u044b\u043a\u0438"
                           )
                           .requires(кто -> Порт26.право(кто, 2)))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("\u0443\u0440\u043e\u0432\u0435\u043d\u044c")
                                 .executes(c -> уровни((CommandSourceStack)c.getSource(), 1)))
                              .then(
                                 Commands.argument("\u0441\u043a\u043e\u043b\u044c\u043a\u043e", IntegerArgumentType.integer(1, 100))
                                    .executes(
                                       c -> уровни(
                                          (CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "\u0441\u043a\u043e\u043b\u044c\u043a\u043e")
                                       )
                                    )
                              )
                        ))
                     .then(Commands.literal("\u0441\u0431\u0440\u043e\u0441").executes(c -> {
                        FightProgress.сброс();
                        return сказать((CommandSourceStack)c.getSource());
                     })))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("\u0448\u0430\u0445\u0442\u0430")
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("\u0443\u0440\u043e\u0432\u0435\u043d\u044c")
                                       .executes(c -> уровниШахты((CommandSourceStack)c.getSource(), 1)))
                                    .then(
                                       Commands.argument("\u0441\u043a\u043e\u043b\u044c\u043a\u043e", IntegerArgumentType.integer(1, 100))
                                          .executes(
                                             c -> уровниШахты(
                                                (CommandSourceStack)c.getSource(),
                                                IntegerArgumentType.getInteger(c, "\u0441\u043a\u043e\u043b\u044c\u043a\u043e")
                                             )
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("\u043e\u043f\u044b\u0442")
                                 .then(Commands.argument("\u0441\u043a\u043e\u043b\u044c\u043a\u043e", IntegerArgumentType.integer(1, 100000)).executes(c -> {
                                    MineProgress.добавитьОпыт(IntegerArgumentType.getInteger(c, "\u0441\u043a\u043e\u043b\u044c\u043a\u043e"));
                                    return сказатьШахта((CommandSourceStack)c.getSource());
                                 }))
                           ))
                        .then(Commands.literal("\u0441\u0431\u0440\u043e\u0441").executes(c -> {
                           MineProgress.сброс();
                           return сказатьШахта((CommandSourceStack)c.getSource());
                        }))
                  )
            )
         );
   }

   private static int уровни(CommandSourceStack откуда, int сколько) {
      for (int i = 0; i < сколько; i++) {
         FightProgress.плюсУровень();
      }

      return сказать(откуда);
   }

   private static int сказать(CommandSourceStack откуда) {
      откуда.sendSuccess(
         () -> Component.literal(
            "\u0411\u043e\u0439: \u0443\u0440\u043e\u0432\u0435\u043d\u044c "
               + FightProgress.уровень()
               + ", \u043e\u0447\u043a\u043e\u0432 "
               + FightProgress.очки()
         ),
         false
      );
      return 1;
   }

   private static int уровниШахты(CommandSourceStack откуда, int сколько) {
      for (int i = 0; i < сколько; i++) {
         MineProgress.плюсУровень();
      }

      return сказатьШахта(откуда);
   }

   private static int сказатьШахта(CommandSourceStack откуда) {
      откуда.sendSuccess(
         () -> Component.literal(
            "\u0428\u0430\u0445\u0442\u0430: \u0443\u0440\u043e\u0432\u0435\u043d\u044c "
               + MineProgress.уровень()
               + ", \u043e\u0447\u043a\u043e\u0432 "
               + MineProgress.очки()
               + ", \u043e\u043f\u044b\u0442 "
               + MineProgress.опыт()
               + " \u0438\u0437 "
               + MineProgress.нужноОпыта()
         ),
         false
      );
      return 1;
   }
}
