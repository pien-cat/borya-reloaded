package net.donila.friend.port;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * Мостики 26.3 для отладочных сцен (debug/): сохранение сущности в CompoundTag и обратно.
 * В 1.21.1 сцены звали addAdditionalSaveData/readAdditionalSaveData(CompoundTag) напрямую;
 * теперь они protected и на ValueOutput/ValueInput — гоняем полный тег через saveWithoutId/load.
 *
 */
public final class ОтладкаПорт26 {
   private ОтладкаПорт26() {
   }

   /** бывший entity.saveWithoutId(new CompoundTag()) */
   public static CompoundTag тег(Entity e) {
      TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, e.registryAccess());
      e.saveWithoutId(out);
      return out.buildResult();
   }

   /** бывший entity.load(tag) / readAdditionalSaveData(tag) после правки тега */
   public static void загрузить(Entity e, CompoundTag tag) {
      e.load(TagValueInput.create(ProblemReporter.DISCARDING, e.registryAccess(), tag));
   }
}
