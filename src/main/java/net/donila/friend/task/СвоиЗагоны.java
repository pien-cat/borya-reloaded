package net.donila.friend.task;

import net.donila.friend.port.ДанныеМира;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.HolderLookup;

/**
 * Загоны, которые Боря поставил сам (12.12, игрок: «сам строит загон», «загон запоминает как свой»).
 * Хранятся в мире (mcfriend_svoi_zagony.dat): калитка и середина. На склоне загон не находится заливкой по одной высоте,
 * поэтому свой берём отсюда: 7×7, забор по краю, внутри 5×5.
 */
public final class СвоиЗагоны extends ДанныеМира {
    private static final String ИМЯ = "mcfriend_svoi_zagony";
    public static final ДанныеМира.Фабрика<СвоиЗагоны> FACTORY = new ДанныеМира.Фабрика<>(СвоиЗагоны::new, СвоиЗагоны::load, null);
    private final LongArrayList калитки = new LongArrayList();
    private final LongArrayList середины = new LongArrayList();

    public static СвоиЗагоны of(ServerLevel мир) {
        return ДанныеМира.данные(мир, FACTORY, ИМЯ);
    }

    public void запомнить(BlockPos калитка, BlockPos середина) {
        int i = this.калитки.indexOf(калитка.asLong());
        if (i >= 0) { this.середины.set(i, середина.asLong()); }
        else { this.калитки.add(калитка.asLong()); this.середины.add(середина.asLong()); }
        this.setDirty();
    }

    /** Свой загон не дальше даль бл от (x, z) с живой калиткой; null — нет. Пропавшие (калитку сломали) забывает. */
    public Загон.Пен рядом(ServerLevel мир, double x, double z, int даль) {
        Загон.Пен лучший = null;
        double ближе = Double.MAX_VALUE;
        for (int i = this.калитки.size() - 1; i >= 0; i--) {
            BlockPos к = BlockPos.of(this.калитки.getLong(i)), ц = BlockPos.of(this.середины.getLong(i));
            double d = Math.hypot(ц.getX() + 0.5 - x, ц.getZ() + 0.5 - z);
            if (d > даль || !мир.isLoaded(к)) continue;
            if (!(мир.getBlockState(к).getBlock() instanceof FenceGateBlock)) {
                this.калитки.removeLong(i);
                this.середины.removeLong(i);
                this.setDirty();
                continue;
            }
            if (d >= ближе) continue;
            ближе = d;
            лучший = пен(к, ц);
        }
        return лучший;
    }

    /** Загон 7×7 по калитке и середине (середина — на высоте ног). */
    public static Загон.Пен пен(BlockPos калитка, BlockPos середина) {
        int dx = Integer.signum(калитка.getX() - середина.getX()), dz = Integer.signum(калитка.getZ() - середина.getZ());
        boolean поX = Math.abs(калитка.getX() - середина.getX()) == Загон.ПОЛ;
        Direction наружу = поX ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
        Set<Long> клетки = new HashSet<>();
        for (int a = -Загон.ПОЛ + 1; a <= Загон.ПОЛ - 1; a++) for (int b = -Загон.ПОЛ + 1; b <= Загон.ПОЛ - 1; b++)
            клетки.add(Загон.ключ(середина.getX() + a, середина.getZ() + b));
        return new Загон.Пен(калитка.immutable(), калитка.relative(наружу).immutable(), калитка.relative(наружу.getOpposite()).immutable(), клетки, калитка.getY());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("gates", this.калитки.toLongArray());
        tag.putLongArray("centers", this.середины.toLongArray());
        return tag;
    }

    public static СвоиЗагоны load(CompoundTag tag, HolderLookup.Provider registries) {
        СвоиЗагоны з = new СвоиЗагоны();
        long[] к = tag.getLongArray("gates").orElse(new long[0]), с = tag.getLongArray("centers").orElse(new long[0]);
        for (int i = 0; i < Math.min(к.length, с.length); i++) { з.калитки.add(к[i]); з.середины.add(с[i]); }
        return з;
    }
}
