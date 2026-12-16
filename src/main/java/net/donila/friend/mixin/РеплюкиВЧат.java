package net.donila.friend.mixin;

import java.util.HashMap;
import java.util.Map;
import net.donila.friend.client.Bubbles;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Bubble;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * T25-6: реплики Бори жили только в пузыре и плашке 1–12 с — пропущенную фразу или вопрос было
 * негде перечитать. Теперь каждая новая фраза Бори (ближе 32 бл) ещё и падает в чат серой строкой
 * «Боря: …» — только на клиенте, в историю чата; листается по T.
 */
@Mixin(value = Bubbles.class, remap = false)
public abstract class РеплюкиВЧат {
    @Unique private static final Map<Integer, Integer> mcfriend$вЧате = new HashMap<>();

    // public static void слушать(Minecraft)
    @Inject(method = "/^\\u0441\\u043b\\u0443\\u0448\\u0430\\u0442\\u044c$/", at = @At("HEAD"), remap = false)
    private static void вЧат(Minecraft игра, CallbackInfo ci) {
        if (игра.player == null || игра.level == null) {
            mcfriend$вЧате.clear();
            return;
        }
        for (Entity рядом : игра.level.entitiesForRendering()) {
            if (!(рядом instanceof BoryaEntity боря) || рядом.distanceToSqr((Entity)игра.player) > 1024.0) continue;
            Bubble облако = боря.bubble();
            int номер = облако.номер();
            Integer было = mcfriend$вЧате.put(рядом.getId(), номер);
            String текст = облако.текст();
            if (было == null || было == номер || текст == null || текст.isBlank()) continue;
            java.util.UUID чей = net.donila.friend.entity.Хозяева.хозяин(боря);  // 10.12: в чат — только свой Боря, чужой говорит пузырём
            if (чей != null && !чей.equals(игра.player.getUUID())) continue;
            String кто = боря.hasCustomName() && боря.getCustomName() != null ? боря.getCustomName().getString() : "Боря";  // карточка 303: имя от хозяина
            if (!net.donila.friend.client.ВыводРеплик.вЧат()) continue;  // настройки (J): «только на экране»
            игра.gui.hud.getChat().addClientSystemMessage(Component.literal("§7" + кто + ": " + текст + "§r"));
        }
    }
}
