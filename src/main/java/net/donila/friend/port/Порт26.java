package net.donila.friend.port;

import com.mojang.serialization.MapCodec;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Мостики 1.21.1 → 26.3 там, где одного вызова больше нет, а смысл прежний.
 * Каждый метод повторяет старое поведение ванили настолько близко, насколько позволяет 26.3.
 *
 */
public final class Порт26 {
   /** весь плоский тег сущности как CompoundTag: старые ключи остаются на прежнем месте в сохранении */
   public static final MapCodec<CompoundTag> ВЕСЬ_ТЕГ = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

   private Порт26() {
   }

   /** readAdditionalSaveData(ValueInput) → прежний CompoundTag со всеми ключами */
   public static CompoundTag тег(ValueInput in) {
      return in.read(ВЕСЬ_ТЕГ).orElseGet(CompoundTag::new);
   }

   /** addAdditionalSaveData(ValueOutput): дописать ключи старого CompoundTag плоско, как раньше */
   public static void записать(ValueOutput out, CompoundTag tag) {
      if (!tag.isEmpty()) {
         out.store(ВЕСЬ_ТЕГ, tag);
      }
   }

   // CompoundTag.putUUID/getUUID/hasUUID убраны; формат тот же — массив из 4 int (UUIDUtil.CODEC)
   public static void putUUID(CompoundTag tag, String key, UUID id) {
      tag.store(key, UUIDUtil.CODEC, id);
   }

   public static UUID getUUID(CompoundTag tag, String key) {
      return tag.read(key, UUIDUtil.CODEC).orElse(null);
   }

   public static boolean hasUUID(CompoundTag tag, String key) {
      return tag.read(key, UUIDUtil.CODEC).isPresent();
   }

   /** ServerLevel.setDayTime: в 26.3 время — часы Верхнего мира на сервере */
   public static void setDayTime(Level level, long time) {
      if (level.getServer() != null) {
         level.getServer().clockManager().setTotalTicks(level.registryAccess().getOrThrow(WorldClocks.OVERWORLD), time);
      }
   }

   /** ServerLevel.setWeatherParameters: погода теперь общая у сервера */
   public static void setWeatherParameters(Level level, int clear, int rain, boolean raining, boolean thundering) {
      if (level.getServer() != null) {
         level.getServer().setWeatherParameters(clear, rain, raining, thundering);
      }
   }

   /** LivingEntity.swing(hand): обычный взмах (как при использовании предмета), с рассылкой клиентам */
   public static void swing(LivingEntity who, InteractionHand hand) {
      who.swing(hand, who.getItemInHand(hand).getInteractAnimation(), false);
   }

   /** Entity.spawnAtLocation(stack[, dy]) теперь просит ServerLevel; на клиенте — ничего, как и раньше */
   public static ItemEntity spawnAtLocation(Entity who, ItemStack stack) {
      return who.level() instanceof ServerLevel sl ? who.spawnAtLocation(sl, stack) : null;
   }

   public static ItemEntity spawnAtLocation(Entity who, ItemStack stack, float dy) {
      return who.level() instanceof ServerLevel sl ? who.spawnAtLocation(sl, stack, dy) : null;
   }

   /** ServerPlayer.teleportTo(level, x, y, z, yRot, xRot) */
   public static void teleportTo(ServerPlayer who, ServerLevel level, double x, double y, double z, float yRot, float xRot) {
      who.teleportTo(level, x, y, z, Set.of(), yRot, xRot, true);
   }

   /** ServerPlayer.playNotifySound: звук слышит только этот игрок */
   public static void playNotifySound(net.minecraft.world.entity.player.Player player, SoundEvent sound, SoundSource source, float volume, float pitch) {
      if (!(player instanceof ServerPlayer who) || who.connection == null) {
         return;
      }
      who.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), source,
            who.getX(), who.getY(), who.getZ(), volume, pitch, who.getRandom().nextLong()));
   }

   /** CommandSourceStack.hasPermission(уровень) → права 26.3 */
   public static boolean право(CommandSourceStack src, int level) {
      return право(src.permissions(), level);
   }

   public static boolean право(PermissionSet set, int level) {
      Permission p = switch (level) {
         case 0 -> null;
         case 1 -> Permissions.COMMANDS_MODERATOR;
         case 2 -> Permissions.COMMANDS_GAMEMASTER;
         case 3 -> Permissions.COMMANDS_ADMIN;
         default -> Permissions.COMMANDS_OWNER;
      };
      return p == null || set.hasPermission(p);
   }

   /** ServerPlayer.getRespawnPosition(): точка возрождения или null */
   public static BlockPos respawnPos(ServerPlayer who) {
      ServerPlayer.RespawnConfig c = who.getRespawnConfig();
      return c == null ? null : c.respawnData().pos();
   }

   /** ServerPlayer.getRespawnDimension(): измерение точки возрождения (по умолчанию Верхний мир, как в 1.21.1) */
   public static net.minecraft.resources.ResourceKey<Level> respawnDim(ServerPlayer who) {
      ServerPlayer.RespawnConfig c = who.getRespawnConfig();
      return c == null ? Level.OVERWORLD : c.respawnData().dimension();
   }

   // ItemStack.save/parse/parseOptional убраны — те же кодеки через RegistryOps
   public static net.minecraft.nbt.Tag сохранить(ItemStack stack, net.minecraft.core.HolderLookup.Provider реестры) {
      return ItemStack.CODEC.encodeStart(реестры.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), stack).getOrThrow();
   }

   /** stack.save(реестры, into): ключи предмета дописываются в into (как раньше) */
   public static net.minecraft.nbt.Tag сохранить(ItemStack stack, net.minecraft.core.HolderLookup.Provider реестры, CompoundTag into) {
      net.minecraft.nbt.Tag t = сохранить(stack, реестры);
      if (t instanceof CompoundTag c) {
         into.merge(c);
         return into;
      }
      return t;
   }

   /** stack.saveOptional(реестры): пустой — пустой тег */
   public static net.minecraft.nbt.Tag сохранитьИлиПусто(ItemStack stack, net.minecraft.core.HolderLookup.Provider реестры) {
      return stack.isEmpty() ? new CompoundTag() : сохранить(stack, реестры);
   }

   public static java.util.Optional<ItemStack> разобрать(net.minecraft.core.HolderLookup.Provider реестры, net.minecraft.nbt.Tag tag) {
      return ItemStack.CODEC.parse(реестры.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), tag)
         .resultOrPartial(e -> net.donila.friend.McFriend.LOGGER.error("Предмет не прочитан: {}", e));
   }

   /** ItemStack.parseOptional(реестры, тег): пустой тег → EMPTY */
   public static ItemStack разобратьИлиПусто(net.minecraft.core.HolderLookup.Provider реестры, CompoundTag tag) {
      return tag.isEmpty() ? ItemStack.EMPTY : разобрать(реестры, tag).orElse(ItemStack.EMPTY);
   }

   /** BlockState.blocksMotion() убран; в 1.21.1 было: не паутина, не росток бамбука и «твёрдый» по старому признаку */
   public static boolean blocksMotion(net.minecraft.world.level.block.state.BlockState s) {
      return !s.is(net.minecraft.world.level.block.Blocks.COBWEB) && !s.is(net.minecraft.world.level.block.Blocks.BAMBOO_SAPLING) && s.isSolid();
   }

   /** SoundEvents.CAT_HURT / CAT_PURR: в 26.3 звуки кошки по вариантам — обычная взрослая */
   public static SoundEvent звукКошки(boolean мурчит) {
      net.minecraft.world.entity.animal.feline.CatSoundVariant.CatSoundSet з = net.minecraft.sounds.SoundEvents.CAT_SOUNDS
         .get(net.minecraft.world.entity.animal.feline.CatSoundVariants.SoundSet.CLASSIC).adultSounds();
      return (мурчит ? з.purrSound() : з.hurtSound()).value();
   }
}
