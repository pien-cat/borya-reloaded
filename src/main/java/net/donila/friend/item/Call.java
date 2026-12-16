package net.donila.friend.item;

import net.minecraft.world.InteractionResult;
import net.donila.friend.port.Порт26;
import java.util.Comparator;
import java.util.List;
import net.donila.friend.entity.WalkerEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class Call extends Item {
   private static final double SEARCH = 1024.0;
   private static final double ASIDE = 1.0;

   public Call(Properties properties) {
      super(properties);
   }

   @Override
   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      } else {
         List<WalkerEntity> walkers = level.getEntitiesOfClass(WalkerEntity.class, player.getBoundingBox().inflate(1024.0));
         if (walkers.isEmpty()) {
            say(
               player,
               "\u0425\u043e\u0434\u043e\u043a\u0430 \u043f\u043e\u0431\u043b\u0438\u0437\u043e\u0441\u0442\u0438 \u043d\u0435\u0442 \u2014 \u043c\u043e\u0436\u0435\u0442, \u043a\u0443\u0441\u043e\u043a \u043c\u0438\u0440\u0430 \u043d\u0435 \u0437\u0430\u0433\u0440\u0443\u0436\u0435\u043d"
            );
            return InteractionResult.FAIL;
         } else {
            walkers.sort(Comparator.comparingDouble(player::distanceToSqr));
            WalkerEntity walker = walkers.get(0);
            int away = (int)Math.round(Math.sqrt(player.distanceToSqr(walker)));
            if (player.isShiftKeyDown()) {
               this.bring(level, player, walker, away);
            } else {
               this.go(level, player, walker, away);
            }

            return InteractionResult.SUCCESS;
         }
      }
   }

   private void go(Level level, Player player, WalkerEntity walker, int away) {
      if (player instanceof ServerPlayer server && level instanceof ServerLevel world) {
         double x = walker.getX() + 1.0;
         double z = walker.getZ();
         Порт26.teleportTo(server, world, x, walker.getY(), z, server.getYRot(), server.getXRot());
         this.puff(level, walker.blockPosition());
         this.puff(level, BlockPos.containing(x, walker.getY(), z));
         say(player, "\u0422\u044b \u0443 \u0425\u043e\u0434\u043e\u043a\u0430 (\u0431\u044b\u043b\u043e " + away + " \u0431\u043b)");
      }
   }

   private void bring(Level level, Player player, WalkerEntity walker, int away) {
      BlockPos where = player.blockPosition();
      walker.stop();
      walker.teleportTo(where.getX() + 0.5, where.getY(), where.getZ() + 0.5);
      this.puff(level, where);
      say(
         player,
         "\u0425\u043e\u0434\u043e\u043a \u0437\u0434\u0435\u0441\u044c (\u0431\u044b\u043b \u0432 "
            + away
            + " \u0431\u043b), \u043f\u0440\u0438\u043a\u0430\u0437 \u0441\u043d\u044f\u0442"
      );
   }

   private void puff(Level level, BlockPos where) {
      level.playSound(null, where, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.4F);
   }

   private static void say(Player player, String text) {
      player.sendOverlayMessage(Component.literal("[\u0437\u043e\u0432] " + text));
   }
}
