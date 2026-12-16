package net.donila.friend.port;

import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.syncher.EntityDataSerializer;

/**
 * 26.3: EntityDataSerializers.COMPOUND_TAG убран. Лицо и реплики Бори синхронизируются CompoundTag'ом —
 * свой сериализатор, зарегистрированный через Fabric (номер у клиента и сервера совпадает по id).
 *
 */
public final class СинхТег {
   public static final EntityDataSerializer<CompoundTag> ТЕГ = EntityDataSerializer.forValueType(ByteBufCodecs.TRUSTED_COMPOUND_TAG);

   static {
      FabricEntityDataRegistry.register(McFriend.id("compound_tag"), ТЕГ);
   }

   private СинхТег() {
   }

   /** вызвать в начале onInitialize — до классов сущностей */
   public static void init() {
   }
}
