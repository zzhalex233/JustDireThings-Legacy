package com.zzhalex.justdirethings.api.event;

import com.zzhalex.justdirethings.common.tile.base.TileMachineBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.Event;

/**
 * Posted synchronously on the logical server before the old machine
 * drops its owned contents and is removed. The world can already contain
 * the replacement block state. Use getOldState() and getTile() directly.
 * Listeners may drain their own attachments only. Do not replace the
 * block, remove the tile, or retain the live tile after dispatch.
 */
public final class MachineRemovingEvent extends Event {
    private final World world;
    private final BlockPos pos;
    private final IBlockState oldState;
    private final TileMachineBase tile;

    public MachineRemovingEvent(World world, BlockPos pos, IBlockState oldState, TileMachineBase tile) {
        this.world = world;
        this.pos = pos.toImmutable();
        this.oldState = oldState;
        this.tile = tile;
    }

    public World getWorld() {
        return world;
    }

    public BlockPos getPos() {
        return pos;
    }

    public IBlockState getOldState() {
        return oldState;
    }

    public TileMachineBase getTile() {
        return tile;
    }
}
