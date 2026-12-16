package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Карточка 305:
 * — «брошено тобой» (подбирает как подарок) — только вещь, брошенная хозяином; чужие вещи Боря больше не тащит;
 * — «Боря упал без сознания» — сообщение только хозяину, а не всему серверу.
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class СвойБоряРазное {
    // private static boolean брошеноТобой(ItemEntity)
    @Inject(method = "/^\\u0431\\u0440\\u043e\\u0448\\u0435\\u043d\\u043e\\u0422\\u043e\\u0431\\u043e\\u0439$/", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void брошеноХозяином(ItemEntity лежит, CallbackInfoReturnable<Boolean> cir) {
        BoryaEntity б = Хозяева.тикает();
        Entity кто = лежит.getOwner();
        if (б != null && кто instanceof Player игрок && !Хозяева.свой(б, игрок)) cir.setReturnValue(false);
    }

    // private void погибнуть()
    @WrapOperation(method = "/^\\u043f\\u043e\\u0433\\u0438\\u0431\\u043d\\u0443\\u0442\\u044c$/", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"), remap = false, require = 1)
    private void упалХозяину(PlayerList игроки, Component текст, boolean надПанелью, Operation<Void> исходно) {
        UUID х = Хозяева.хозяин((BoryaEntity)(Object)this);
        if (х == null) { исходно.call(игроки, текст, надПанелью); return; }
        ServerPlayer хозяин = игроки.getPlayer(х);
        if (хозяин != null) хозяин.sendSystemMessage(текст);
    }
}
