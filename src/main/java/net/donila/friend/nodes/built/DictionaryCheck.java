package net.donila.friend.nodes.built;

import net.donila.friend.nodes.Words;

final class DictionaryCheck {
   private DictionaryCheck() {
   }

   private static void everyWord() {
      Words.meterBelow("\u0441\u044b\u0442\u043e\u0441\u0442\u044c", 1.0);
      Words.meterAbove("\u0441\u044b\u0442\u043e\u0441\u0442\u044c", 1.0);
      Words.belt(
         "\u0441\u044b\u0442\u043e\u0441\u0442\u044c",
         new double[]{3.0, 5.0, 7.0},
         "\u043c\u0435\u043d\u044c\u0448\u0435 3",
         "\u043e\u0442 3 \u0434\u043e 5",
         "\u043e\u0442 5 \u0434\u043e 7",
         "7 \u0438 \u0431\u043e\u043b\u044c\u0448\u0435"
      );
      Words.sumBelow("\u0441\u044b\u0442\u043e\u0441\u0442\u044c", "\u0441\u044b\u0442\u043e\u0441\u0442\u044c", 1.0);
      Words.flagSet("\u043f\u0440\u043e\u0431\u0430");
      Words.markSet("\u043f\u0440\u043e\u0431\u0430");
      Words.counterReached("\u043f\u0440\u043e\u0431\u0430", 1.0);
      Words.bagHas("\u043b\u0438\u0448\u043d\u0435\u0435");
      Words.costly(Words.playerNear(1.0));
      Words.chestNear("\u0438\u0433\u0440\u043e\u043a\u0430", 1.0);
      Words.chance(0.5);
      Words.switchOn("\u0445\u043e\u0434\u0438\u0442\u044c \u0437\u0430 \u043c\u043d\u043e\u0439");
      Words.setFlag("\u043f\u0440\u043e\u0431\u0430");
      Words.clearFlag("\u043f\u0440\u043e\u0431\u0430");
      Words.setMark("\u043f\u0440\u043e\u0431\u0430", 1.0);
      Words.countUp("\u043f\u0440\u043e\u0431\u0430");
      Words.resetCounters();
      Words.changeMeter("\u0441\u044b\u0442\u043e\u0441\u0442\u044c", 1.0);
      Words.goTo("\u0441\u0443\u043d\u0434\u0443\u043a");
      Words.comeTo(1.0);
      Words.putIntoChest("\u043b\u0438\u0448\u043d\u0435\u0435");
      Words.eat("\u0441\u043a\u0440\u043e\u043c\u043d\u043e\u0435");
      Words.eatGift();
      Words.giveBack();
      Words.giveTo("\u043b\u0438\u0448\u043d\u0435\u0435", "\u0447\u0438\u0441\u043b\u043e", 1, "\u0441\u043a\u0440\u043e\u043c\u043d\u043e\u0435");
      Words.giftMatches("\u043b\u0438\u0448\u043d\u0435\u0435");
      Words.foodThatFits();
      Words.happened("\u0438\u0433\u0440\u043e\u043a \u0434\u0430\u043b", "\u043b\u0438\u0448\u043d\u0435\u0435", 1.0);
      Words.talk("\u043f\u0440\u043e\u0431\u0430", "\u043f\u0440\u043e\u0431\u0430", "\u0434\u0430", 1.0, "\u0434\u0430", 1.0, "\u043f\u0440\u043e\u0431\u0430");
      Words.waitFor(1.0, 1.0);
      Words.lookAt("\u0438\u0433\u0440\u043e\u043a\u0430", 1.0, 1.0);
   }
}
