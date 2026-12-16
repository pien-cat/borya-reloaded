package net.donila.friend.entity;

import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.debug.PathReport;
import net.donila.friend.mind.Mind;
import net.donila.friend.mind.Prompt;
import net.donila.friend.mind.Settings;
import net.donila.friend.perception.Descriptions;
import net.donila.friend.perception.Eyes;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public class FriendEntity extends PathfinderMob {
   private static final int LOOK_INTERVAL = 5;
   private final Set<Block> known = new HashSet<>();
   private final Mind mind = new Mind();
   private int sinceLastLook = 0;
   private boolean staying = false;
   private final SimpleContainer bag = new SimpleContainer(27);
   private boolean lookRequested = false;
   private BlockPos miningTarget;
   private final Set<BlockPos> spotted = new HashSet<>();
   private static final double FORGET_DISTANCE = 24.0;
   private final Set<BlockPos> shelved = new HashSet<>();
   private static final int RECHECK_PER_LOOK = 3;
   private static final int SWING_DURATION = 6;
   private Vec3 lastSpot;
   private int stillTicks;
   private int stuckReports;
   private static final int REPORT_INTERVAL = 10;
   private static final double REPORT_RANGE = 64.0;
   private int sinceReport;
   private static final String SEP = System.lineSeparator() + "  ";
   private int sinceExplain;
   private String lastExplained = "";

   public FriendEntity(EntityType<? extends PathfinderMob> type, Level level) {
      super(type, level);
      this.setCanPickUpLoot(true);
   }

   @Override
   protected void registerGoals() {
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new PanicGoal(this, 1.5));
      this.goalSelector.addGoal(2, new PickUpGoal(this));
      this.goalSelector.addGoal(3, new MineGoal(this));
      this.goalSelector.addGoal(4, new SearchGoal(this) {
         @Override
         public boolean canUse() {
            return !FriendEntity.this.staying && super.canUse();
         }
      });
      this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0) {
         @Override
         public boolean canUse() {
            return !FriendEntity.this.staying && !FriendEntity.this.isWorking() && super.canUse();
         }
      });
      this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
      this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
   }

   @Override
   protected InteractionResult mobInteract(Player player, InteractionHand hand) {
      if (!this.level().isClientSide()) {
         ItemStack offered = player.getItemInHand(hand);
         if (MineGoal.isPickaxe(offered)) {
            ItemStack had = this.getItemBySlot(EquipmentSlot.MAINHAND);
            this.setItemSlot(EquipmentSlot.MAINHAND, offered.copyWithCount(1));
            offered.shrink(1);
            if (!had.isEmpty()) {
               Порт26.spawnAtLocation(this, had);
            }

            player.sendSystemMessage(
               Component.literal(
                  "<\u0414\u0440\u0443\u0433> \u0414\u0430\u0439 \u0441\u044e\u0434\u0430. \u042f \u043f\u043e\u043f\u0440\u043e\u0431\u0443\u044e \u044d\u0442\u043e\u0439 \u0448\u0442\u0443\u043a\u043e\u0439."
               )
            );
            return InteractionResult.SUCCESS;
         }

         this.staying = !this.staying;
         this.getNavigation().stop();
         player.sendSystemMessage(
            Component.literal(
               this.staying
                  ? "<\u0414\u0440\u0443\u0433> \u0425\u043e\u0440\u043e\u0448\u043e, \u0441\u0442\u043e\u044e \u0437\u0434\u0435\u0441\u044c."
                  : "<\u0414\u0440\u0443\u0433> \u041b\u0430\u0434\u043d\u043e, \u043f\u043e\u0439\u0434\u0443 \u043f\u043e\u0431\u0440\u043e\u0434\u0438\u0442\u044c."
            )
         );
      }

      return InteractionResult.SUCCESS;
   }

   @Override
   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   @Override
   public void tick() {
      super.tick();
      // 26.3: ручной счёт взмаха (6 тиков) убран — LivingEntity ведёт его сам в swingState
   }

   private void watchForFreeze() {
      Vec3 here = this.position();
      if (this.lastSpot != null && here.distanceToSqr(this.lastSpot) < 0.01) {
         this.stillTicks++;
      } else {
         this.stillTicks = 0;
      }

      this.lastSpot = here;
      if (this.stillTicks >= 60 && this.stillTicks % 60 == 0 && this.stuckReports <= 12) {
         this.stuckReports++;
         StringBuilder running = new StringBuilder();

         for (WrappedGoal w : this.goalSelector.getAvailableGoals()) {
            if (w.isRunning()) {
               running.append(w.getGoal().getClass().getSimpleName()).append('(').append(w.getPriority()).append(") ");
            }
         }

         String mine = this.miningTarget == null
            ? "\u043d\u0435\u0442"
            : this.miningTarget.toShortString()
               + " \u0434\u0438\u0441\u0442="
               + String.format("%.1f", this.getEyePosition().distanceTo(Vec3.atCenterOf(this.miningTarget)))
               + " \u043f\u0443\u0442\u044c="
               + this.canWalkTo(this.miningTarget);
         McFriend.LOGGER
            .info(
               "\u0417\u0410\u041b\u0418\u041f {}\u0441 | \u0446\u0435\u043b\u0438: {}| \u0440\u0443\u0434\u0430: {} | \u043d\u0430\u0432\u0438\u0433\u0430\u0446\u0438\u044f: done={} stuck={} \u0446\u0435\u043b\u044c={} | \u043e\u0442\u043b\u043e\u0436\u0435\u043d\u043e={}",
               new Object[]{
                  this.stillTicks / 20,
                  running,
                  mine,
                  this.getNavigation().isDone(),
                  this.getNavigation().isStuck(),
                  this.getNavigation().getTargetPos(),
                  this.shelved.size()
               }
            );
      }
   }

   private void reportPaths() {
      if (Settings.get().showPaths && ++this.sinceReport >= 10) {
         this.sinceReport = 0;
         if (this.level() instanceof ServerLevel server) {
            BlockPos var12 = null;
            double best = Double.MAX_VALUE;

            for (BlockPos pos : this.shelved) {
               double d = this.distanceToSqr(Vec3.atCenterOf(pos));
               if (d < best) {
                  best = d;
                  var12 = pos;
               }
            }

            Path deadEnd = var12 == null ? null : this.getNavigation().createPath(var12, 0);
            Path walking = this.getNavigation().getPath();
            List<BlockPos> rejected = new ArrayList<>(this.shelved);
            List<BlockPos> queued = new ArrayList<>();

            for (BlockPos posx : this.spotted) {
               if (!this.shelved.contains(posx) && !posx.equals(this.miningTarget)) {
                  queued.add(posx);
               }
            }

            PathReport report = new PathReport(
               this.getId(),
               PathReport.pointsOf(walking),
               walking == null ? 0 : walking.getNextNodeIndex(),
               PathReport.pointsOf(deadEnd),
               this.miningTarget,
               rejected,
               queued
            );

            for (ServerPlayer player : server.players()) {
               if (player.distanceToSqr(this) < 4096.0) {
                  ServerPlayNetworking.send(player, report);
               }
            }
         }
      }
   }

   @Override
   protected void customServerAiStep(ServerLevel мирТика) {
      super.customServerAiStep(мирТика);
      this.watchForFreeze();
      this.reportPaths();
      Player nearby = this.level().getNearestPlayer(this, Settings.get().hearingRange);
      String answer = this.mind.take();
      if (answer != null && nearby != null) {
         this.speak(nearby, answer);
      }

      if (++this.sinceLastLook >= 5 || this.lookRequested) {
         this.sinceLastLook = 0;
         this.lookRequested = false;
         Eyes.Sighting fresh = null;
         List<Eyes.Sighting> seen = Eyes.look(this);

         for (Eyes.Sighting sighting : seen) {
            this.spotted.add(sighting.pos());
            if (!this.known.contains(sighting.block()) && (fresh == null || sighting.distance() < fresh.distance())) {
               fresh = sighting;
            }
         }

         this.miningTarget = this.pickMiningTarget();
         this.explain(seen, this.miningTarget);
         if (fresh != null && nearby != null && !this.mind.isThinking()) {
            if (Settings.get().enabled) {
               this.known.add(fresh.block());
               boolean bright = this.level().getMaxLocalRawBrightness(this.blockPosition()) >= 8;
               String situation = Prompt.noticed(fresh, bright);
               if (!this.mind.ask(nearby.getName().getString(), null, situation)) {
                  this.speak(
                     nearby,
                     "\u0421\u043b\u0443\u0448\u0430\u0439, \u0442\u0443\u0442 " + Descriptions.of(fresh.block()) + ". \u0427\u0442\u043e \u044d\u0442\u043e?"
                  );
               }
            }
         }
      }
   }

   @Override
   public boolean wantsToPickUp(ServerLevel мир, ItemStack stack) {
      return this.bag.canAddItem(stack);
   }

   public void collect(ItemEntity item) {
      if (this.level() instanceof ServerLevel мир) {
         this.pickUpItem(мир, item);
      }
   }

   @Override
   protected void pickUpItem(ServerLevel мир, ItemEntity item) {
      ItemStack stack = item.getItem();
      ItemStack left = this.bag.addItem(stack.copy());
      if (left.getCount() != stack.getCount()) {
         this.onItemPickup(item);
         this.take(item, stack.getCount() - left.getCount());
         this.playSound(SoundEvents.ITEM_PICKUP, 0.2F, 1.6F);
         if (left.isEmpty()) {
            item.discard();
         } else {
            item.setItem(left);
         }
      }
   }

   public SimpleContainer getBag() {
      return this.bag;
   }

   @Override
   protected void addAdditionalSaveData(ValueOutput out) {
      super.addAdditionalSaveData(out);
      this.bag.storeAsItemList(out.list("Bag", ItemStack.CODEC));
   }

   @Override
   protected void readAdditionalSaveData(ValueInput in) {
      super.readAdditionalSaveData(in);
      this.bag.fromItemList(in.listOrEmpty("Bag", ItemStack.CODEC));
   }

   public void requestLook() {
      this.lookRequested = true;
   }

   public boolean isWorking() {
      return this.hasPickaxe();
   }

   public boolean hasPickaxe() {
      return MineGoal.isPickaxe(this.getItemBySlot(EquipmentSlot.MAINHAND));
   }

   public BlockPos getMiningTarget() {
      return this.miningTarget;
   }

   private BlockPos pickMiningTarget() {
      this.spotted.removeIf(posx -> !Eyes.isOre(this.level().getBlockState(posx)) || this.distanceToSqr(Vec3.atCenterOf(posx)) > 576.0);
      this.shelved.retainAll(this.spotted);
      List<BlockPos> candidates = new ArrayList<>(this.spotted);
      candidates.sort(Comparator.comparingDouble(p -> this.distanceToSqr(Vec3.atCenterOf(p))));
      int rechecked = 0;
      Iterator var3 = candidates.iterator();

      BlockPos pos;
      while (true) {
         if (!var3.hasNext()) {
            return null;
         }

         pos = (BlockPos)var3.next();
         if (!this.shelved.contains(pos)) {
            break;
         }

         if (rechecked < 3) {
            rechecked++;
            if (this.canWalkTo(pos)) {
               this.shelved.remove(pos);
               break;
            }
         }
      }

      return pos;
   }

   public Set<BlockPos> getSpotted() {
      return this.spotted;
   }

   public boolean isShelved(BlockPos pos) {
      return this.shelved.contains(pos);
   }

   public void forgetMiningTarget(BlockPos pos) {
      if (pos != null) {
         this.shelved.add(pos.immutable());
      }

      this.miningTarget = null;
   }

   public void onMined(BlockPos pos) {
      this.shelved.remove(pos);
      this.spotted.remove(pos);
      this.miningTarget = null;
   }

   public boolean canWalkTo(BlockPos pos) {
      if (this.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) <= 3.2) {
         return true;
      } else {
         Path path = this.getNavigation().createPath(pos, 1);
         return path != null && path.canReach();
      }
   }

   private void explain(List<Eyes.Sighting> seen, BlockPos chosen) {
      if (Settings.get().explain && ++this.sinceExplain >= 20) {
         this.sinceExplain = 0;
         if (seen.isEmpty()) {
            this.lastExplained = "";
         } else {
            StringBuilder sb = new StringBuilder();
            if (!this.hasPickaxe()) {
               sb.append(
                  "\u043d\u0435\u0442 \u043a\u0438\u0440\u043a\u0438 \u2014 \u043d\u0435 \u043a\u043e\u043f\u0430\u0435\u0442 \u0432\u043e\u043e\u0431\u0449\u0435. "
               );
            }

            for (Eyes.Sighting s : seen) {
               String name = BuiltInRegistries.BLOCK.getKey(s.block()).getPath();
               sb.append(SEP)
                  .append(name)
                  .append(' ')
                  .append(s.pos().toShortString())
                  .append(" \u0432 ")
                  .append(String.format("%.1f", s.distance()))
                  .append(" \u0431\u043b \u2014 ");
               if (this.shelved.contains(s.pos())) {
                  sb.append(
                     "\u041e\u0422\u041b\u041e\u0416\u0415\u041d\u0410: \u0434\u043e\u0440\u043e\u0433\u0438 \u043d\u0435 \u0431\u044b\u043b\u043e, \u0436\u0434\u0443 \u043f\u043e\u044f\u0432\u043b\u0435\u043d\u0438\u044f"
                  );
               } else if (!this.canWalkTo(s.pos())) {
                  sb.append(
                     "\u041d\u0415 \u0414\u041e\u0419\u0422\u0418: \u043f\u0443\u0442\u044c \u043d\u0435 \u0441\u0442\u0440\u043e\u0438\u0442\u0441\u044f"
                  );
               } else if (s.pos().equals(chosen)) {
                  sb.append("\u0426\u0415\u041b\u042c \u2014 \u0438\u0434\u0443 \u043a\u043e\u043f\u0430\u0442\u044c");
               } else {
                  sb.append("\u0433\u043e\u0434\u043d\u0430, \u043d\u043e \u0435\u0441\u0442\u044c \u0431\u043b\u0438\u0436\u0435");
               }
            }

            String text = sb.toString();
            if (!text.equals(this.lastExplained)) {
               this.lastExplained = text;
               McFriend.LOGGER.info("\u0412\u0418\u0416\u0423 \u0420\u0423\u0414\u0423: {}", text);
            }
         }
      }
   }

   private void speak(Player listener, String line) {
      listener.sendSystemMessage(Component.literal("<\u0414\u0440\u0443\u0433> " + line));
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.25);
   }
}
