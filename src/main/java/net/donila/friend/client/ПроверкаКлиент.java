package net.donila.friend.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import java.io.IOException;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Function;
import net.donila.friend.McFriend;
import net.donila.friend.debug.Проверка;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.AfterKeyPress;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import net.minecraft.client.input.KeyEvent;

@Environment(EnvType.CLIENT)
public final class ПроверкаКлиент {
   private static KeyMapping клавиша;
   private static int вошёлТиков = -1;
   private static final int ДАТЬ_ПРОГРУЗИТЬСЯ = 40;
   private static boolean удалитьУход;
   private static int удалитьЧерез;

   private ПроверкаКлиент() {
   }

   public static void register() {
      if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
         клавиша = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mcfriend.check", Type.KEYBOARD, InputConstants.KEY_O, McFriendClient.КАТЕГОРИЯ));
         ClientTickEvents.END_CLIENT_TICK.register(ПроверкаКлиент::тик);
         ScreenEvents.AFTER_INIT.register((AfterInit)(игра, экран, ширина, высота) -> {
            if (экран instanceof TitleScreen) {
               ScreenKeyboardEvents.afterKeyPress(экран).register((AfterKeyPress)(э, клав) -> {
                  if (клавиша.matches(клав) && игра.gui.screen() == э) {
                     if (клав.hasControlDown() && клав.hasShiftDown()) {
                        открытьУход(игра);
                     } else {
                        открыть(игра);
                     }
                  }
               });
            }
         });
      }
   }

   private static void тик(Minecraft игра) {
      IntegratedServer идёт = игра.getSingleplayerServer();
      if (идёт != null && Проверка.мусорный(идёт)) {
         удалитьУход = true;
      }

      if (удалитьУход && идёт == null && игра.gui.screen() instanceof TitleScreen && --удалитьЧерез <= 0) {
         удалитьЧерез = 20;
         удалитьУход = !удалитьМирУхода(игра);
      }

      while (клавиша.consumeClick()) {
         if (игра.gui.screen() == null && игра.player != null) {
            поставить(игра, InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT));
         }
      }

      if (вошёлТиков >= 0 && игра.player != null && игра.gui.screen() == null && ++вошёлТиков >= 40) {
         вошёлТиков = -1;
         поставить(игра, false);
      }
   }

   private static void поставить(Minecraft игра, boolean дальше) {
      IntegratedServer сервер = игра.getSingleplayerServer();
      if (сервер != null) {
         сервер.execute(() -> Проверка.клавиша(сервер, дальше));
      }
   }

   private static void открытьУход(Minecraft игра) {
      if (удалитьМирУхода(игра)) {
         вошёлТиков = 0;
         LevelSettings настройки = new LevelSettings(
            "\u0411\u043e\u0440\u044f: \u043f\u0440\u043e\u0432\u0435\u0440\u043a\u0430 \u0443\u0445\u043e\u0434\u0430",
            GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true,
            WorldDataConfiguration.DEFAULT
         );
         Function<HolderLookup.Provider, WorldDimensions> измерения = WorldPresets::createNormalWorldDimensions;
         игра.createWorldOpenFlows().createFreshLevel("borya-uhod-proverka", настройки, new WorldOptions(20261031L, true, false), измерения, new TitleScreen());
      }
   }

   private static boolean удалитьМирУхода(Minecraft игра) {
      if (!игра.getLevelSource().levelExists("borya-uhod-proverka")) {
         return true;
      } else {
         try {
            boolean var2;
            try (LevelStorageAccess доступ = игра.getLevelSource().createAccess("borya-uhod-proverka")) {
               доступ.deleteLevel();
               McFriend.LOGGER
                  .info(
                     "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u043c\u0443\u0441\u043e\u0440\u043d\u044b\u0439 \u043c\u0438\u0440 \u00ab{}\u00bb \u0443\u0434\u0430\u043b\u0451\u043d",
                     "\u0411\u043e\u0440\u044f: \u043f\u0440\u043e\u0432\u0435\u0440\u043a\u0430 \u0443\u0445\u043e\u0434\u0430"
                  );
               var2 = true;
            }

            return var2;
         } catch (RuntimeException | IOException var6) {
            McFriend.LOGGER
               .warn(
                  "\u041f\u0420\u041e\u0412\u0415\u0420\u041a\u0410 | \u043c\u0443\u0441\u043e\u0440\u043d\u044b\u0439 \u043c\u0438\u0440 \u00ab{}\u00bb \u043d\u0435 \u0443\u0434\u0430\u043b\u0438\u043b: {}",
                  "\u0411\u043e\u0440\u044f: \u043f\u0440\u043e\u0432\u0435\u0440\u043a\u0430 \u0443\u0445\u043e\u0434\u0430",
                  var6.toString()
               );
            return false;
         }
      }
   }

   private static void открыть(Minecraft игра) {
      вошёлТиков = 0;
      if (игра.getLevelSource().levelExists("\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430")) {
         игра.createWorldOpenFlows().openWorld("\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430", () -> игра.gui.setScreen(new TitleScreen()));
      } else {
         LevelSettings настройки = new LevelSettings(
            "\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430",
            GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true,
            WorldDataConfiguration.DEFAULT
         );
         Function<HolderLookup.Provider, WorldDimensions> измерения = WorldPresets::createNormalWorldDimensions;
         игра.createWorldOpenFlows()
            .createFreshLevel(
               "\u041f\u0440\u043e\u0432\u0435\u0440\u043a\u0430", настройки, new WorldOptions(20261031L, true, false), измерения, new TitleScreen()
            );
      }
   }
}
