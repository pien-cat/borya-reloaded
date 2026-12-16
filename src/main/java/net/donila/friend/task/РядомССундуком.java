package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * «Дошёл до сундука»: по краю сундука (двойной — вместе со второй половиной), а не по середине, и сундук может
 * стоять до трёх блоков выше ног. В подвале «юрийной» сундуки стоят столбами 58–61 по два в ряд: Боря стоял
 * в проходе вплотную к ближней половине, а дальняя (29,61,313) была «далеко» — 2 бл до середины, 3 бл по высоте.
 */
final class РядомССундуком {
    private РядомССундуком() {
    }

    /** близко — как раньше, от середины блока (1.8); край сундука ближе на полблока. */
    static boolean рядом(BoryaEntity who, ServerLevel мир, BlockPos сундук, double близко) {
        double dy = сундук.getY() - who.getY();
        if (dy <= -2.5 || dy >= 3.5) {
            return false;
        }

        double minX = сундук.getX(), maxX = сундук.getX() + 1, minZ = сундук.getZ(), maxZ = сундук.getZ() + 1;
        BlockState s = мир.getBlockState(сундук);
        if (s.getBlock() instanceof ChestBlock && s.hasProperty(ChestBlock.TYPE) && s.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos вторая = сундук.relative(ChestBlock.getConnectedDirection(s));
            minX = Math.min(minX, вторая.getX());
            maxX = Math.max(maxX, вторая.getX() + 1);
            minZ = Math.min(minZ, вторая.getZ());
            maxZ = Math.max(maxZ, вторая.getZ() + 1);
        }

        double dx = Math.max(0.0, Math.max(minX - who.getX(), who.getX() - maxX));
        double dz = Math.max(0.0, Math.max(minZ - who.getZ(), who.getZ() - maxZ));
        return Math.hypot(dx, dz) <= близко - 0.5;
    }
}
