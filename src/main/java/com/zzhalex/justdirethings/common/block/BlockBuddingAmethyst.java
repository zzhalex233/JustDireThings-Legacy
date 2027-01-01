package com.zzhalex.justdirethings.common.block;

import com.zzhalex.justdirethings.registry.ModContentBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

public final class BlockBuddingAmethyst extends BlockSimpleContent {
    private static final EnumFacing[] FACES = EnumFacing.values();

    public BlockBuddingAmethyst() {
        super("budding_amethyst", Material.ROCK, JDTSoundTypes.AMETHYST, 1.5F, 2.5F, 0);
        setTickRandomly(true);
    }

    @Override public EnumPushReaction getPushReaction(IBlockState state) { return EnumPushReaction.DESTROY; }
    @Override public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, EntityPlayer player) { return false; }
    @Override public Item getItemDropped(IBlockState state, Random random, int fortune) { return Items.AIR; }
    @Override public int quantityDropped(Random random) { return 0; }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (world.isRemote || random.nextInt(5) != 0) return;
        EnumFacing face = FACES[random.nextInt(FACES.length)];
        BlockPos target = pos.offset(face);
        if (!world.isBlockLoaded(target)) return;
        IBlockState previous = world.getBlockState(target);
        Block block = previous.getBlock();
        Block next;
        if (BlockAmethystCluster.canStartAt(previous)) {
            next = ModContentBlocks.SMALL_AMETHYST_BUD;
        } else if (block instanceof BlockAmethystCluster && previous.getValue(BlockAmethystCluster.FACING) == face) {
            if (block == ModContentBlocks.SMALL_AMETHYST_BUD) next = ModContentBlocks.MEDIUM_AMETHYST_BUD;
            else if (block == ModContentBlocks.MEDIUM_AMETHYST_BUD) next = ModContentBlocks.LARGE_AMETHYST_BUD;
            else if (block == ModContentBlocks.LARGE_AMETHYST_BUD) next = ModContentBlocks.AMETHYST_CLUSTER;
            else return;
        } else return;
        world.setBlockState(target, BlockAmethystCluster.orient(next, face, previous), 3);
    }
}
