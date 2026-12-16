package net.donila.friend.entity;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.task.ЖелезныеВещи;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;

/**
 * Отметка 7 (живая игра 10.12): «не отдаёт железо, которое я ему же дала, хотя ему ничего крафтить не надо».
 * «Мешок нараспашку» отказывал в железе и угле всегда, когда взят навык «Добыча» («Железо и уголь мне самому нужны»),
 * даже когда все железные вещи уже сделаны (расклад: нужно 0). Теперь считает по раскладу железных вещей
 * (ЖелезныеВещи.посчитать, как ЖелезныеВещи.оставитьСебе при отдаче руды):
 * слитков оставляет сколько нужно на вещи, сырья — сколько не покрыто слитками и печкой, угля — на эту плавку;
 * лишнее отдаёт, хоть частью стопки. То, что ты ему сама дала (последние подобранные им вещи от тебя), — отдаёт всегда.
 */
public final class ЖелезоПоПросьбе {
    /** До какого тика подобранное от игрока уже вернул (чтобы не отдавать «твоё» дважды). */
    private static final Map<BoryaEntity, Map<Item, Long>> ВЕРНУЛ = Collections.synchronizedMap(new WeakHashMap<>());

    private ЖелезоПоПросьбе() {}

    public static boolean железо(ItemStack s) {
        return ЖелезныеВещи.железо(s) || ЖелезныеВещи.уголь(s);
    }

    /** Сколько из стопки в ячейке мешка можно отдать игроку (0 — ничего). */
    public static int можноОтдать(BoryaEntity боря, int ячейка, ItemStack вещь, Player игрок) {
        int всего = вещь.getCount();
        if (!ЖелезныеВещи.делает() || !(боря.level() instanceof ServerLevel мир)) return всего;
        ЖелезныеВещи.Расклад р = боря.запасЖелеза().расклад(боря, мир);
        int оставить;
        if (ЖелезныеВещи.слиток(вещь)) {
            int надо = Math.min(р.нужно, р.слитков);
            оставить = Math.max(0, надо - (р.слитков - всего));
        } else if (ЖелезныеВещи.сырьё(вещь)) {
            int надо = Math.max(0, р.нужно - р.слитков - р.вПечке);
            оставить = Math.max(0, надо - (р.сырья - всего));
        } else {
            int сырья = Math.min(Math.max(0, р.нужно - р.слитков - р.вПечке), р.сырья);
            int надо = сырья > 0 ? ЖелезныеВещи.угляНа(сырья) : 0;
            int угля = Box.count(боря.bag(), ЖелезныеВещи::уголь);
            оставить = Math.max(0, надо - (угля - всего));
        }
        int лишнее = Math.max(0, всего - оставить);
        int твоё = Math.min(всего, твоё(боря, вещь.getItem(), игрок));
        int можно = Math.max(лишнее, твоё);
        if (твоё > лишнее) ВЕРНУЛ.computeIfAbsent(боря, к -> new HashMap<>()).put(вещь.getItem(), мир.getGameTime());
        McFriend.LOGGER.info("Боря: мешок — просишь {} ×{}: расклад нужно {} (слитков {}, сырья {}, в печке {}), оставлю {}, лишнего {}, твоего {} → отдам {}",
                МешокНараспашку.id(вещь), всего, р.нужно, р.слитков, р.сырья, р.вПечке, оставить, лишнее, твоё, можно);
        return можно;
    }

    /** Сколько этой вещи игрок недавно дал Боре сам (броском) и Боря ещё не вернул. */
    static int твоё(BoryaEntity боря, Item что, Player игрок) {
        Map<Item, Long> вернул = ВЕРНУЛ.get(боря);
        long до = вернул == null ? Long.MIN_VALUE : вернул.getOrDefault(что, Long.MIN_VALUE);
        int n = 0;
        for (BoryaEntity.Подобрал п : боря.подобрано()) {
            if (п.от() == null || !п.от().getUUID().equals(игрок.getUUID()) || п.когда() <= до) continue;
            if (п.что().getItem() == что) n += п.что().getCount();
        }
        return n;
    }

    public static String зачем(BoryaEntity боря) {
        return "Это мне на железные вещи нужно — буду плавить.";
    }
}
