package net.donila.friend.debug;

import net.minecraft.world.entity.EntitySpawnReason;
import net.donila.friend.port.Порт26;
import net.minecraft.world.entity.EntityTypes;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Comparator;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class VillagerInBed {
   private static final double БОРЯ_БЛИЖЕ = 64.0;
   private static final double ПРИЦЕЛ = 6.0;

   private VillagerInBed() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("\u0436\u0438\u0442\u0435\u043b\u044c").requires(кто -> Порт26.право(кто, 2)))
                  .executes(c -> положить((CommandSourceStack)c.getSource()))
            )
         );
   }

   private static int положить(CommandSourceStack откуда) throws CommandSyntaxException {
      ServerPlayer ты = откуда.getPlayerOrException();
      ServerLevel мир = ты.level();
      BlockPos кровать = подПрицелом(мир, ты);
      boolean смотришь = кровать != null;
      if (кровать == null) {
         BoryaEntity боря = мир.getEntitiesOfClass(BoryaEntity.class, ты.getBoundingBox().inflate(64.0), LivingEntity::isAlive)
            .stream()
            .min(Comparator.comparingDouble(ты::distanceToSqr))
            .orElse(null);
         if (боря == null) {
            откуда.sendFailure(
               Component.literal(
                  "\u0411\u043e\u0440\u0438 \u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442 (\u0438\u043b\u0438 \u043f\u043e\u0441\u043c\u043e\u0442\u0440\u0438 \u043d\u0430 \u043a\u0440\u043e\u0432\u0430\u0442\u044c)"
               )
            );
            return 0;
         }

         кровать = боря.кровать().где();
         if (кровать == null) {
            откуда.sendFailure(
               Component.literal(
                  "\u0423 \u0411\u043e\u0440\u0438 \u043d\u0435\u0442 \u0441\u0432\u043e\u0435\u0439 \u043a\u0440\u043e\u0432\u0430\u0442\u0438 \u2014 \u043d\u0430\u0437\u043d\u0430\u0447\u044c \u043a\u043e\u043b\u0435\u0441\u043e\u043c \u00ab\u042d\u0442\u043e \u0442\u0432\u043e\u044f \u043a\u0440\u043e\u0432\u0430\u0442\u044c\u00bb \u0438\u043b\u0438 \u043f\u043e\u0441\u043c\u043e\u0442\u0440\u0438 \u043d\u0430 \u043a\u0440\u043e\u0432\u0430\u0442\u044c"
               )
            );
            return 0;
         }
      }

      BlockState s = мир.getBlockState(кровать);
      if (s.getBlock() instanceof BedBlock && !s.getValue(BedBlock.OCCUPIED)) {
         Villager житель = EntityTypes.VILLAGER.create(мир, EntitySpawnReason.COMMAND);
         if (житель == null) {
            return 0;
         } else {
            житель.snapTo(кровать.getX() + 0.5, кровать.getY(), кровать.getZ() + 0.5, 0.0F, 0.0F);
            мир.addFreshEntity(житель);
            BlockPos место = кровать;
            мир.getPoiManager().take(тип -> тип.is(PoiTypes.HOME), (тип, где) -> где.equals(место), место, 1);
            житель.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(мир.dimension(), кровать));
            житель.startSleeping(кровать);
            McFriend.LOGGER
               .info(
                  "\u0411\u043e\u0440\u044f: /\u0436\u0438\u0442\u0435\u043b\u044c \u2014 \u0436\u0438\u0442\u0435\u043b\u044c \u043b\u0451\u0433 \u0432 {} {}",
                  смотришь
                     ? "\u043a\u0440\u043e\u0432\u0430\u0442\u044c \u043f\u043e\u0434 \u043f\u0440\u0438\u0446\u0435\u043b\u043e\u043c"
                     : "\u043a\u0440\u043e\u0432\u0430\u0442\u044c \u0411\u043e\u0440\u0438",
                  кровать.toShortString()
               );
            откуда.sendSuccess(
               () -> Component.literal(
                  смотришь
                     ? "\u0416\u0438\u0442\u0435\u043b\u044c \u043b\u0451\u0433 \u0432 \u044d\u0442\u0443 \u043a\u0440\u043e\u0432\u0430\u0442\u044c."
                     : "\u0416\u0438\u0442\u0435\u043b\u044c \u043b\u0451\u0433 \u0432 \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u0411\u043e\u0440\u0438. \u041d\u043e\u0447\u044c\u044e \u0411\u043e\u0440\u044f \u043f\u0440\u0438\u0434\u0451\u0442 \u0438 \u043f\u0440\u043e\u0433\u043e\u043d\u0438\u0442 \u0435\u0433\u043e."
               ),
               false
            );
            return 1;
         }
      } else {
         откуда.sendFailure(
            Component.literal(
               смотришь
                  ? "\u042d\u0442\u0430 \u043a\u0440\u043e\u0432\u0430\u0442\u044c \u0437\u0430\u043d\u044f\u0442\u0430"
                  : "\u041a\u0440\u043e\u0432\u0430\u0442\u044c \u0411\u043e\u0440\u0438 \u0437\u0430\u043d\u044f\u0442\u0430 \u0438\u043b\u0438 \u0435\u0451 \u043d\u0435\u0442"
            )
         );
         return 0;
      }
   }

   private static BlockPos подПрицелом(ServerLevel мир, ServerPlayer ты) {
      if (ты.pick(6.0, 1.0F, false) instanceof BlockHitResult попал && попал.getType() == Type.BLOCK) {
         BlockPos где = попал.getBlockPos();
         BlockState s = мир.getBlockState(где);
         if (!(s.getBlock() instanceof BedBlock)) {
            return null;
         } else {
            return s.getValue(BedBlock.PART) == BedPart.HEAD ? где : где.relative(s.getValue(BedBlock.FACING));
         }
      } else {
         return null;
      }
   }
}
