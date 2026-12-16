package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;

/**
 * Свой запас еды Бори — одно правило для всех: разгрузки («кладёт лишнее», «выкинуть») и «Найди еды» (не отдавать своё).
 * Живая игра 12.12: «почему он вечно свою еду выкидывает» — бета оставляла Боре еды на 10 сытости, остальное несла в сундук.
 * Теперь его: до {@link #ЕДЫ} шт. лучшей еды (по сытости, только то, что он ест сам) и до {@link #СЫРЬЯ} шт. сырья для
 * готовки (картошка, сырое мясо, рыба — что в печи становится заметно сытнее). Ядовитое и прочее — не запас.
 * То, что бета и так держит («твоё или нужное»: факелы, свои дрова, кирки…), не трогается.
 */
public final class ЗапасБори {
    private ЗапасБори() {}

    public static final int ЕДЫ = 24, СЫРЬЯ = 16;

    /** запас еды по ячейкам мешка (0 — не запас) */
    public static int[] поЯчейкам(BoryaEntity who) {
        Container мешок = who.bag();
        int[] запас = new int[мешок == null ? 0 : мешок.getContainerSize()];
        добавить(who, запас);
        return запас;
    }

    /** сколько штук этой вещи (всего в мешке) Боря держит себе; отдавать — только сверх этого */
    public static int сколькоОставить(BoryaEntity who, ItemStack стак) {
        if (стак == null || стак.isEmpty()) return 0;
        Container мешок = who.bag();
        int[] запас = поЯчейкам(who);
        int n = 0;
        for (int i = 0; i < запас.length; i++) if (ItemStack.isSameItemSameComponents(мешок.getItem(i), стак)) n += запас[i];
        return n;
    }

    /** Лишнее.своё / МешокПобольше.своё: досчитать к «своему» запас еды (меняет массив) */
    public static void добавить(BoryaEntity who, int[] своё) {
        Container мешок = who.bag();
        if (мешок == null || !(who.level() instanceof ServerLevel мир)) return;
        int n = Math.min(своё.length, мешок.getContainerSize());
        List<Integer> еда = new ArrayList<>(), сырьё = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ItemStack s = мешок.getItem(i);
            if (s.isEmpty() || Лишнее.твоёИлиНужное(who, s)) continue;
            if (ЕдаТебе.сырое(мир, s)) сырьё.add(i);
            else if (Поесть.можноСамому(s)) еда.add(i);
        }
        // бета оставляла еду на 10 сытости, начиная с худшей (20 картошек) — её счёт еды заменяем своим
        for (int i : еда) своё[i] = 0;
        for (int i : сырьё) своё[i] = 0;
        еда.sort(Comparator.comparingDouble((Integer i) -> -Food.restores(мешок.getItem(i))));
        оставить(мешок, своё, еда, ЕДЫ);
        оставить(мешок, своё, сырьё, СЫРЬЯ);
    }

    private static void оставить(Container мешок, int[] своё, List<Integer> где, int всего) {
        int было = 0;
        for (int i : где) {
            if (было >= всего) break;
            int добавить = Math.max(0, Math.min(мешок.getItem(i).getCount() - своё[i], всего - было));
            своё[i] += добавить;
            было += добавить;
        }
    }
}
