package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.food.Food;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Узел Бори «Мешок побольше» (borya.мешок2, 10.12): +9 общих ячеек (44–52 в МешокБори).
 * Здесь — логика «лишнего» (Лишнее.java беты считает только ячейки 0–26) на все общие ячейки:
 * «забит» — когда заняты все 36, поэтому Боря реже бежит разгружаться; разгрузка в сундук и выброс берут и из новых ячеек.
 * Вызывается из mixin МешокПобольшеЛишнее, только когда новые ячейки в деле (узел взят или в них что-то лежит),
 * иначе работает код беты как был.
 */
public final class МешокПобольше {
    public static final String НАВЫК = "мешок2";

    private МешокПобольше() {
    }

    /** Новые ячейки в деле: узел взят или в них что-то осталось. */
    public static boolean вДеле(BoryaEntity who) {
        return who.bag() instanceof МешокБори м && м.getContainerSize() >= МешокБори.ВСЕГО && (м.больше || м.допЗанят());
    }

    public static boolean больше(BoryaEntity who) {
        return who.bag() instanceof МешокБори м && м.getContainerSize() >= МешокБори.ВСЕГО && м.больше;
    }

    public static int[] своё(BoryaEntity who) {
        Container мешок = who.bag();
        int[] своё = new int[мешок.getContainerSize()];
        ArrayList<Integer> еда = new ArrayList<>();
        for (int i : МешокБори.общие(мешок)) {
            ItemStack s = мешок.getItem(i);
            if (s.isEmpty()) continue;
            if (Лишнее.твоёИлиНужное(who, s)) {
                своё[i] = s.getCount();
                continue;
            }
            if (!Поесть.можноСамому(s)) continue;
            еда.add(i);
        }
        еда.sort((a, b) -> Double.compare(Food.restores(мешок.getItem(a)), Food.restores(мешок.getItem(b))));
        double набрано = 0.0;
        for (int i : еда) {
            if (набрано >= Лишнее.ЕДЫ_СЕБЕ) break;
            ItemStack s = мешок.getItem(i);
            double даёт = Math.max(0.1, Food.restores(s));
            int надо = Math.min(s.getCount(), (int) Math.ceil((Лишнее.ЕДЫ_СЕБЕ - набрано) / даёт));
            своё[i] = надо;
            набрано += надо * даёт;
        }
        return своё;
    }

    public static int мест(BoryaEntity who) {
        int[] своё = своё(who);
        int n = 0;
        for (int i : МешокБори.общие(who.bag())) {
            if (who.bag().getItem(i).getCount() > своё[i]) ++n;
        }
        return n;
    }

    /** Все 36 общих ячеек заняты (только когда узел взят). */
    public static boolean забит(BoryaEntity who) {
        for (int i : МешокБори.общие(who.bag())) {
            if (who.bag().getItem(i).isEmpty()) return false;
        }
        return true;
    }

    public static ItemStack выкинуть(BoryaEntity who) {
        Container мешок = who.bag();
        int[] своё = своё(who);
        int лучшее = -1;
        int ступеньЛучшего = Integer.MAX_VALUE;
        for (int i : МешокБори.общие(мешок)) {
            ItemStack s = мешок.getItem(i);
            if (s.isEmpty() || своё[i] > 0) continue;
            int с = Лишнее.ступень(s);
            if (с == -1) continue;
            if (с < ступеньЛучшего || с == ступеньЛучшего && s.getCount() < мешок.getItem(лучшее).getCount()) {
                лучшее = i;
                ступеньЛучшего = с;
            }
        }
        if (лучшее < 0) return ItemStack.EMPTY;
        ItemStack что = мешок.getItem(лучшее).copy();
        мешок.setItem(лучшее, ItemStack.EMPTY);
        мешок.setChanged();
        Vec3 взгляд = who.getLookAngle();
        Vec3 вбок = new Vec3(-взгляд.z, 0.0, взгляд.x);
        Vec3 куда = вбок.lengthSqr() < 1.0E-4 ? who.position().add(1.3, 0.0, 0.0) : who.position().add(вбок.normalize().scale(1.3));
        Toss.подНоги((LivingEntity) who, что, куда);
        return что;
    }

    public static List<ItemStack> лишнее(BoryaEntity who) {
        Container мешок = who.bag();
        int[] своё = своё(who);
        ArrayList<ItemStack> всё = new ArrayList<>();
        for (int i : МешокБори.общие(мешок)) {
            ItemStack s = мешок.getItem(i);
            if (s.getCount() <= своё[i]) continue;
            всё.add(s.copyWithCount(s.getCount() - своё[i]));
        }
        return всё;
    }

    public static int положить(BoryaEntity who, Container ящик) {
        Container мешок = who.bag();
        int[] своё = своё(who);
        int положил = 0;
        for (int i : МешокБори.общие(мешок)) {
            ItemStack s = мешок.getItem(i);
            int лишнего = s.getCount() - своё[i];
            if (лишнего <= 0) continue;
            int легло = лишнего - Лишнее.вЯщик(ящик, s.copyWithCount(лишнего)).getCount();
            if (легло <= 0) continue;
            s.shrink(легло);
            положил += легло;
            if (s.isEmpty()) мешок.setItem(i, ItemStack.EMPTY);
        }
        мешок.setChanged();
        ящик.setChanged();
        return положил;
    }
}
