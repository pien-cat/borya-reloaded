/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.Blocks
 *  net.minecraft.core.BlockPos
 *  net.minecraft.world.level.block.entity.BlockEntity
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.chunk.LevelChunk
 *  net.minecraft.world.level.chunk.LevelChunkSection
 *  net.minecraft.world.level.levelgen.Heightmap$Types
 *  net.minecraft.world.level.material.FluidState
 */
package net.donila.friend.move;

import net.minecraft.world.attribute.EnvironmentAttributes;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;

public final class Snapshot
implements BlockGetter {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState UNKNOWN = Blocks.BARRIER.defaultBlockState();
    private final Map<Long, LevelChunk> chunks;
    private final int minY;
    private final int height;
    private final boolean ultraWarm;
    private int unknown;
    private LevelChunk recent;
    private long recentKey = Long.MIN_VALUE;

    private Snapshot(Map<Long, LevelChunk> chunks, int minY, int height, boolean ultraWarm) {
        this.chunks = chunks;
        this.minY = minY;
        this.height = height;
        this.ultraWarm = ultraWarm;
    }

    public boolean ultraWarm() {
        return this.ultraWarm;
    }

    public LevelChunkSection section(int sectionX, int sectionY, int sectionZ) {
        LevelChunk chunk = this.chunkAt(sectionX, sectionZ);
        if (chunk == null) {
            return null;
        }
        LevelChunkSection[] sections = chunk.getSections();
        int index = chunk.getSectionIndexFromSectionY(sectionY);
        if (index < 0 || index >= sections.length) {
            return null;
        }
        LevelChunkSection section = sections[index];
        return section == null || section.hasOnlyAir() ? null : section;
    }

    public static Snapshot around(Level level, BlockPos centre, int radius) {
        int fromX = centre.getX() - radius >> 4;
        int toX = centre.getX() + radius >> 4;
        int fromZ = centre.getZ() - radius >> 4;
        int toZ = centre.getZ() + radius >> 4;
        HashMap<Long, LevelChunk> taken = new HashMap<Long, LevelChunk>();
        for (int x = fromX; x <= toX; ++x) {
            for (int z = fromZ; z <= toZ; ++z) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    taken.put(Snapshot.key(x, z), chunk);
                }
            }
        }
        return new Snapshot(taken, level.getMinY(), level.getHeight(), level.environmentAttributes().getDimensionValue(EnvironmentAttributes.WATER_EVAPORATES));
    }

    public int unknown() {
        return this.unknown;
    }

    public int size() {
        return this.chunks.size();
    }

    private static long key(int chunkX, int chunkZ) {
        return (long)chunkX << 32 ^ (long)chunkZ & 0xFFFFFFFFL;
    }

    public BlockState getBlockState(BlockPos pos) {
        int y = pos.getY();
        if (y < this.minY || y >= this.minY + this.height) {
            return AIR;
        }
        LevelChunk chunk = this.chunkAt(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) {
            ++this.unknown;
            return UNKNOWN;
        }
        LevelChunkSection[] sections = chunk.getSections();
        int index = chunk.getSectionIndex(y);
        if (index < 0 || index >= sections.length) {
            return AIR;
        }
        LevelChunkSection section = sections[index];
        if (section == null || section.hasOnlyAir()) {
            return AIR;
        }
        return section.getBlockState(pos.getX() & 0xF, y & 0xF, pos.getZ() & 0xF);
    }

    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    public BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    public int getMinY() {
        return this.minY;
    }

    public int getHeight() {
        return this.height;
    }

    public int top(int x, int z) {
        LevelChunk chunk = this.chunkAt(x >> 4, z >> 4);
        return chunk == null ? Integer.MIN_VALUE : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 0xF, z & 0xF) + 1;
    }

    private LevelChunk chunkAt(int chunkX, int chunkZ) {
        long want = Snapshot.key(chunkX, chunkZ);
        if (want == this.recentKey) {
            return this.recent;
        }
        LevelChunk found = this.chunks.get(want);
        this.recentKey = want;
        this.recent = found;
        return found;
    }
}

