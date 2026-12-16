package net.donila.friend.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Wood;
import net.donila.friend.task.ДеревянныеВещи;
import net.donila.friend.wood.Request;
import net.donila.friend.wood.ПородыДров;
import net.minecraft.world.Container;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Решение 10.12 («отдавай всё»): дерево по твоей просьбе — все нарубленные брёвна тебе.
 * 1) Wood.себеПослеТвоих выключен: набрал твоё — не дорубает «ещё N себе» и не ищет для этого новое дерево
 *    (раньше после гиганта заказ рос до 49 и он бродил по лесу в поисках тёмного дуба себе).
 * 2) Wood.отложитьСвои: брёвна, что были у него до просьбы («своих не отдам»), откладывает сначала НЕ той породы,
 *    что ты просила. Раньше брал с конца мешка — и оставлял себе 10 твоих тёмных дубов, а тебе отдавал свою берёзу.
 */
@Mixin(value = Wood.class, remap = false)
public abstract class ДроваВсёТебе {
    // private void себеПослеТвоих(BoryaEntity, ServerLevel, Request)
    @Inject(method = "/^\\u0441\\u0435\\u0431\\u0435\\u041f\\u043e\\u0441\\u043b\\u0435\\u0422\\u0432\\u043e\\u0438\\u0445$/", at = @At("HEAD"), cancellable = true, remap = false)
    private void неСебе(BoryaEntity who, ServerLevel мир, Request р, CallbackInfo ci) {
        if (р != null && !р.себе && !р.помощь) ci.cancel();
    }

    // private static List<ItemStack> отложитьСвои(BoryaEntity, Request)
    @Inject(method = "/^\\u043e\\u0442\\u043b\\u043e\\u0436\\u0438\\u0442\\u044c\\u0421\\u0432\\u043e\\u0438$/", at = @At("HEAD"), cancellable = true, remap = false)
    private static void своиНеТвоейПороды(BoryaEntity who, Request р, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (р == null || !ДеревянныеВещи.добыча()) return;
        Block твоя = ПородыДров.порода(р);
        List<ItemStack> отложено = new ArrayList<>();
        int брёвен = Math.max(0, р.своих) + (р.тебе >= 0 ? Math.max(0, р.нарублено - р.тебе) : 0);
        Predicate<ItemStack> бревно = ДеревянныеВещи::бревно;
        if (твоя != null) {
            брёвен -= отложить(who.bag(), бревно.and(s -> !(s.getItem() instanceof BlockItem б && б.getBlock() == твоя)), брёвен, отложено);
        }
        отложить(who.bag(), бревно, брёвен, отложено);
        отложить(who.bag(), ДеревянныеВещи::палка, Math.max(0, р.своихПалок), отложено);
        if (!отложено.isEmpty() && твоя != null)
            McFriend.LOGGER.info("Боря: дрова — свои брёвна оставляю не твоей породы ({} стопок), {} — все тебе", отложено.size(), ПородыДров.имя(твоя));
        cir.setReturnValue(отложено);
    }

    private static int отложить(Container мешок, Predicate<ItemStack> что, int сколько, List<ItemStack> куда) {
        int осталось = сколько;
        for (int i = мешок.getContainerSize() - 1; i >= 0 && осталось > 0; --i) {
            ItemStack s = мешок.getItem(i);
            if (s.isEmpty() || !что.test(s)) continue;
            int взять = Math.min(осталось, s.getCount());
            куда.add(s.split(взять));
            осталось -= взять;
        }
        мешок.setChanged();
        return сколько - осталось;
    }
}
