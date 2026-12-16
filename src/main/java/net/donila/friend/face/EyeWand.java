package net.donila.friend.face;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EyeWand extends Item {
   private static volatile Vec3 target;
   private static volatile ResourceKey<Level> where;
   private static volatile Entity живое;

   public EyeWand(Properties properties) {
      super(properties);
   }

   public static Vec3 target(Level level) {
      ResourceKey<Level> мир = where;
      if (мир != null && мир.equals(level.dimension())) {
         Entity кто = живое;
         if (кто != null) {
            if (!кто.isRemoved() && кто.level() == level) {
               return кто.getEyePosition();
            }

            живое = null;
         }

         return target;
      } else {
         return null;
      }
   }

   public static boolean alive() {
      Entity кто = живое;
      return кто != null && !кто.isRemoved();
   }

   public static void forget() {
      target = null;
      where = null;
      живое = null;
   }

   @Override
   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      } else {
         target = context.getClickLocation();
         where = level.dimension();
         живое = null;
         сказать(
            context.getPlayer(),
            String.format(
               "[\u0433\u043b\u0430\u0437\u0430] \u0441\u043c\u043e\u0442\u0440\u0438\u0442 \u0441\u044e\u0434\u0430: %.1f %.1f %.1f",
               target.x,
               target.y,
               target.z
            )
         );
         return InteractionResult.CONSUME;
      }
   }

   @Override
   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity кто, InteractionHand hand) {
      Level level = player.level();
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      } else {
         живое = кто;
         target = кто.getEyePosition();
         where = level.dimension();
         сказать(
            player,
            "[\u0433\u043b\u0430\u0437\u0430] \u0441\u043c\u043e\u0442\u0440\u0438\u0442 \u043d\u0430 "
               + кто.getName().getString()
               + " \u2014 \u0446\u0435\u043b\u044c \u0436\u0438\u0432\u0430\u044f, \u043f\u043b\u0430\u0432\u0430\u043d\u0438\u0435 \u0441\u043b\u0430\u0431\u0435\u0435"
         );
         return InteractionResult.CONSUME;
      }
   }

   @Override
   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      if (!level.isClientSide()) {
         forget();
         сказать(
            player,
            "[\u0433\u043b\u0430\u0437\u0430] \u043e\u0442\u043f\u0443\u0441\u0442\u0438\u043b, \u0432\u0437\u0433\u043b\u044f\u0434 \u0441\u043d\u043e\u0432\u0430 \u043f\u043e \u043f\u043e\u043b\u0437\u0443\u043d\u043a\u0430\u043c"
         );
      }

      return InteractionResult.SUCCESS;
   }

   private static void сказать(Player кому, String что) {
      if (кому != null) {
         кому.sendOverlayMessage(Component.literal(что).withStyle(ChatFormatting.GRAY));
      }
   }

   public static float[] aim(Vec3 eye, Vec3 at, float headYaw, float headPitch, float sweep) {
      return Aim.pupil(eye.x, eye.y, eye.z, at.x, at.y, at.z, headYaw, headPitch, sweep);
   }
}
