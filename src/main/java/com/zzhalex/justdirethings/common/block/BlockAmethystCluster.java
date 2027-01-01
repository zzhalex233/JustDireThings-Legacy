package com.zzhalex.justdirethings.common.block;

import com.zzhalex.justdirethings.registry.ModContentItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Explosion;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;
import net.minecraftforge.fluids.BlockFluidBase;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

public final class BlockAmethystCluster extends BlockTimeCrystalCluster {
    public static final PropertyBool WATERLOGGED = PropertyBool.create("waterlogged");

    // Forge damages the held tool before harvesting. The supplied snapshot still
    // identifies a pickaxe that broke on this block.
    private final ThreadLocal<ItemStack> harvestTool = new ThreadLocal<>();

    public BlockAmethystCluster(String name, int height, int inset, int light, boolean mature, SoundType sound) {
        super(name, height, inset, light, mature, sound);
        setDefaultState(getDefaultState().withProperty(WATERLOGGED, false));
        setResistance(2.5F);
        setHarvestLevel("pickaxe", 0);
    }

    @Override protected BlockStateContainer createBlockState() {
        return new BlockStateContainer.Builder(this).add(FACING, WATERLOGGED)
                .add(BlockFluidBase.FLUID_RENDER_PROPS.toArray(new IUnlistedProperty<?>[0])).build();
    }

    @Override public int getMetaFromState(IBlockState state) {
        return super.getMetaFromState(state) | (state.getValue(WATERLOGGED) ? 8 : 0);
    }

    @Override public IBlockState getStateFromMeta(int meta) {
        return super.getStateFromMeta(meta & 7).withProperty(WATERLOGGED, (meta & 8) != 0);
    }

    public static boolean canStartAt(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.AIR || (block == Blocks.WATER || block == Blocks.FLOWING_WATER)
                && state.getValue(BlockLiquid.LEVEL) == 0;
    }

    private static boolean wet(IBlockState state) {
        return state.getMaterial() == Material.WATER || state.getBlock() instanceof BlockAmethystCluster && state.getValue(WATERLOGGED);
    }

    public static IBlockState orient(Block bud, EnumFacing face, IBlockState previous) {
        return bud.getDefaultState().withProperty(FACING, face).withProperty(WATERLOGGED, wet(previous));
    }

    @Override public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing face,
                                                      float x, float y, float z, int meta, EntityLivingBase placer) {
        return super.getStateForPlacement(world, pos, face, x, y, z, meta, placer)
                .withProperty(WATERLOGGED, wet(world.getBlockState(pos)));
    }

    private static IBlockState replacement(IBlockState state) {
        return state.getValue(WATERLOGGED) ? Blocks.FLOWING_WATER.getDefaultState() : Blocks.AIR.getDefaultState();
    }

    @Override public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean harvest) {
        onBlockHarvested(world, pos, state, player);
        return world.setBlockState(pos, replacement(state), world.isRemote ? 11 : 3);
    }

    @Override public void onBlockExploded(World world, BlockPos pos, Explosion explosion) {
        world.setBlockState(pos, replacement(world.getBlockState(pos)), 3);
        onExplosionDestroy(world, pos, explosion);
    }

    @Override public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        EnumFacing face = state.getValue(FACING);
        BlockPos support = pos.offset(face.getOpposite());
        if (!world.isRemote && world.isBlockLoaded(support) && !world.isSideSolid(support, face)) {
            dropBlockAsItem(world, pos, state, 0);
            world.setBlockState(pos, replacement(state), 3);
        }
    }

    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                              EnumHand hand, EnumFacing side, float x, float y, float z) {
        ItemStack held = player.getHeldItem(hand);
        boolean drain = state.getValue(WATERLOGGED);
        if (held.getItem() != (drain ? Items.BUCKET : Items.WATER_BUCKET) || !player.canPlayerEdit(pos, side, held)
                || !world.isBlockModifiable(player, pos) || !drain && world.provider.doesWaterVaporize()) return false;
        if (world.isRemote) return true;
        world.setBlockState(pos, state.withProperty(WATERLOGGED, !drain), 3);
        world.playSound(null, pos, drain ? SoundEvents.ITEM_BUCKET_FILL : SoundEvents.ITEM_BUCKET_EMPTY,
                SoundCategory.BLOCKS, 1, 1);
        if (!player.capabilities.isCreativeMode) {
            ItemStack result = new ItemStack(drain ? Items.WATER_BUCKET : Items.BUCKET);
            held.shrink(1);
            if (held.isEmpty()) player.setHeldItem(hand, result);
            else if (!player.inventory.addItemStackToInventory(result)) player.dropItem(result, false);
        }
        return true;
    }

    @Override public boolean canHarvestBlock(IBlockAccess world, BlockPos pos, EntityPlayer player) { return true; }
    @Override public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return fullyGrown ? ModContentItems.getItem("amethyst_shard") : Items.AIR;
    }
    @Override public int quantityDropped(Random random) { return fullyGrown ? 2 : 0; }

    // A machine using a pickaxe can request the same Fortune roll without an EntityPlayer.
    @Override public int quantityDroppedWithBonus(int fortune, Random random) {
        if (!fullyGrown) return 0;
        return 4 * (fortune > 0 ? Math.max(1, random.nextInt(fortune + 2)) : 1);
    }

    @Override public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state,
                                        TileEntity tile, ItemStack tool) {
        harvestTool.set(tool);
        try {
            super.harvestBlock(world, player, pos, state, tile, tool);
        } finally {
            harvestTool.remove();
        }
    }

    @Override public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        if (!fullyGrown) return;
        EntityPlayer player = harvesters.get();
        ItemStack tool = harvestTool.get();
        boolean pick = tool != null && !tool.isEmpty() && tool.getItem().getHarvestLevel(tool, "pickaxe", player, state) >= 0;
        Random random = world instanceof World ? ((World)world).rand : RANDOM;
        drops.add(new ItemStack(ModContentItems.getItem("amethyst_shard"), pick ? quantityDroppedWithBonus(fortune, random) : quantityDropped(random)));
    }

    @Override public float getBlockLiquidHeight(World world, BlockPos pos, IBlockState state, Material material) {
        return waterHeight(world, pos, state, material);
    }

    private static float waterHeight(IBlockAccess world, BlockPos pos, IBlockState state, Material material) {
        if (material != Material.WATER || !state.getValue(WATERLOGGED)) return 0;
        return wet(world.getBlockState(pos.up())) ? 1F : 8F / 9F;
    }

    @Override public Boolean isEntityInsideMaterial(IBlockAccess world, BlockPos pos, IBlockState state, Entity entity,
                                                    double y, Material material, boolean head) {
        if (material != Material.WATER || !state.getValue(WATERLOGGED)) return null;
        return (head ? y : entity.getEntityBoundingBox().minY) < pos.getY() + waterHeight(world, pos, state, material);
    }

    @Override public Boolean isAABBInsideMaterial(World world, BlockPos pos, AxisAlignedBB box, Material material) {
        return material == Material.WATER ? isAABBInsideLiquid(world, pos, box) : null;
    }

    @Override public Boolean isAABBInsideLiquid(World world, BlockPos pos, AxisAlignedBB box) {
        IBlockState state = world.getBlockState(pos);
        return state.getValue(WATERLOGGED) && box.minY < pos.getY() + waterHeight(world, pos, state, Material.WATER);
    }

    @Override @SideOnly(Side.CLIENT)
    public boolean canRenderInLayer(IBlockState state, BlockRenderLayer layer) {
        return layer == BlockRenderLayer.CUTOUT || layer == BlockRenderLayer.TRANSLUCENT && state.getValue(WATERLOGGED);
    }

    @Override @SideOnly(Side.CLIENT)
    public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (!state.getValue(WATERLOGGED)) return state;
        IExtendedBlockState wet = (IExtendedBlockState) state;
        float height = waterHeight(world, pos, state, Material.WATER);
        for (int i = 0; i < 4; i++) wet = wet.withProperty(BlockFluidBase.LEVEL_CORNERS[i], height);
        return wet;
    }

    @Override @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing face) {
        if (state.getValue(WATERLOGGED) && wet(world.getBlockState(pos.offset(face)))) return false;
        return super.shouldSideBeRendered(state, world, pos, face);
    }
}
