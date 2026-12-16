package net.donila.friend.mixin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import net.donila.friend.client.skills.НовыеВеткиОкно;
import net.donila.friend.skills.НовыеВетки;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Главный экран K: новые ветки открыты, если взят узел в ветке Бори; уровень, опыт, очки — из НовыеВетки; клик — окно ветки.
 */
@Mixin(targets = "net.donila.friend.client.skills.SkillsScreen", remap = false)
public abstract class НовыеВеткиНаЭкране {
    @Inject(method = "/^\\u0437\\u0430\\u043f\\u0435\\u0440\\u0442\\u0430$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void заперта(String id, CallbackInfoReturnable<Boolean> cir) {
        if (НовыеВетки.наша(id)) cir.setReturnValue(!НовыеВетки.открыта(id));
    }

    @Inject(method = "/^\\u0443\\u0440\\u043e\\u0432\\u0435\\u043d\\u044c$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void уровень(net.donila.friend.client.skills.SkillBranches.Ветка в, CallbackInfoReturnable<Integer> cir) {
        if (НовыеВетки.наша(в.id())) cir.setReturnValue(НовыеВетки.уровень(в.id()));
    }

    @Inject(method = "/^\\u043e\\u043f\\u044b\\u0442$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void опыт(net.donila.friend.client.skills.SkillBranches.Ветка в, CallbackInfoReturnable<Float> cir) {
        if (НовыеВетки.наша(в.id())) cir.setReturnValue(НовыеВетки.доля(в.id()));
    }

    @Inject(method = "/^\\u043e\\u0447\\u043a\\u0438$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void очки(net.donila.friend.client.skills.SkillBranches.Ветка в, CallbackInfoReturnable<Integer> cir) {
        if (НовыеВетки.наша(в.id())) cir.setReturnValue(НовыеВетки.очки(в.id()));
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void клик(net.minecraft.client.input.MouseButtonEvent событие, boolean двойной, CallbackInfoReturnable<Boolean> cir) {
        // 26.3: mouseClicked(MouseButtonEvent, boolean)
        if (net.donila.friend.client.Кисть.кнопка(событие.button()) != 0) return;
        try {
            Object я = this;
            Field fНад = я.getClass().getDeclaredField("над");
            fНад.setAccessible(true);
            @SuppressWarnings("unchecked") Map<String, Boolean> над = (Map<String, Boolean>) fНад.get(я);
            Method заперто = я.getClass().getDeclaredMethod("заперто");
            заперто.setAccessible(true);
            if ((Boolean) заперто.invoke(я)) return;
            java.util.List<String> какие = new java.util.ArrayList<>(НовыеВетки.ВЕТКИ);
            какие.add("fight"); // 11.12: окна «Бой» и «Шахта» — общие плоские, вместо старых FightScreen/MineScreen
            какие.add("mine");
            for (String id : какие) {
                boolean открыта = id.equals("fight") ? net.donila.friend.skills.OpenSkills.бой() : id.equals("mine") ? net.donila.friend.skills.OpenSkills.шахта() : НовыеВетки.открыта(id);
                if (!Boolean.TRUE.equals(над.get(id)) || !открыта) continue;
                Screen окно = НовыеВеткиОкно.окно((Screen) я, id);
                if (окно == null) return;
                Minecraft mc = Minecraft.getInstance();
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                mc.gui.setScreen(окно);
                cir.setReturnValue(true);
                return;
            }
        } catch (ReflectiveOperationException e) {
            net.donila.friend.McFriend.LOGGER.warn("Боря: навыки — окно новой ветки не открыть: {}", e.toString());
        }
    }
}
