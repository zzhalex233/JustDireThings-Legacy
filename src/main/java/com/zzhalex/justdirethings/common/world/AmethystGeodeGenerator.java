package com.zzhalex.justdirethings.common.world;

import com.zzhalex.justdirethings.common.block.BlockAmethystCluster;
import com.zzhalex.justdirethings.config.JDTConfig;
import com.zzhalex.justdirethings.registry.ModContentBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.FlatGeneratorInfo;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.NoiseGeneratorImproved;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Java 1.21.1 amethyst_geode placed/configured feature, adapted to 1.12 population. */
public final class AmethystGeodeGenerator implements IWorldGenerator {
    private static final EnumFacing[] FACES = EnumFacing.values();
    private static final int LIMIT = 16, WIDTH = 2 * LIMIT + 1;
    private static final byte OUTSIDE = 0, CRACK = 1, CAVITY = 2, INNER = 3, MIDDLE = 4, OUTER = 5;

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (!JDTConfig.AmethystGeodeGeneration || world.provider.getDimension() != 0
                || world.provider.getDimensionType() != DimensionType.OVERWORLD || random.nextFloat() >= 1.0F / 24) return;
        if (world.getWorldType() == WorldType.FLAT && !FlatGeneratorInfo.createFlatGeneratorFromString(
                world.getWorldInfo().getGeneratorOptions()).getWorldFeatures().containsKey("decoration")) return;

        // Population guarantees a 2x2 chunk window starting at (chunkX, chunkZ).
        // The feature's centres are on average 5 blocks ahead of the sampled origin.
        int x = (chunkX << 4) + 3 + random.nextInt(16);
        int z = (chunkZ << 4) + 3 + random.nextInt(16);
        BlockPos origin = new BlockPos(x, 6 + random.nextInt(25), z);
        if (world.getBiome(origin) == Biomes.VOID) return;
        Shape shape = new Shape(world.getSeed(), origin, random);
        origin = shape.fit(origin, chunkX << 4, chunkZ << 4);
        if (origin != null && shape.valid(world, origin)) shape.place(world, origin, random);
    }

    private static final class Shape {
        private final byte[] cells = new byte[WIDTH * WIDTH * WIDTH];
        private final BlockPos[] points;
        private int minX = LIMIT, minZ = LIMIT, maxX = -LIMIT, maxZ = -LIMIT;

        Shape(long seed, BlockPos origin, Random random) {
            int count = 3 + random.nextInt(2);
            double scale = count / 6.0;
            double hollow = 1 / Math.sqrt(1.7);
            double inner = 1 / Math.sqrt(2.2 + scale);
            double middle = 1 / Math.sqrt(3.2 + scale);
            double outer = 1 / Math.sqrt(4.2 + scale);
            double split = 1 / Math.sqrt(2 + random.nextDouble() / 2 + (count > 3 ? scale : 0));
            boolean cracked = random.nextFloat() < 0.95;
            points = new BlockPos[count];
            int[] offsets = new int[count];
            for (int i = 0; i < count; i++) {
                points[i] = new BlockPos(4 + random.nextInt(3), 4 + random.nextInt(3), 4 + random.nextInt(3));
                offsets[i] = 1 + random.nextInt(2);
            }
            int corner = cracked ? random.nextInt(4) : -1;
            int far = count * 2 + 1;
            int crackX = corner == 0 || corner == 2 ? far : 0;
            int crackZ = corner == 1 || corner == 2 ? far : 0;

            Random noiseSeed = new Random(seed);
            NoiseGeneratorImproved first = octave(noiseSeed), second = octave(noiseSeed);
            double[] plane = new double[WIDTH * WIDTH * 2];
            for (int y = -LIMIT; y <= LIMIT; y++) {
                java.util.Arrays.fill(plane, 0);
                sample(first, plane, origin, y, 1.0 / 16);
                sample(second, plane, origin, y, 1.0181268882175227 / 16);
                for (int z = -LIMIT; z <= LIMIT; z++) {
                    for (int x = -LIMIT; x <= LIMIT; x++) {
                        double noise = plane[((x + LIMIT) * WIDTH + z + LIMIT) * 2] * (0.05 / 1.2);
                        double density = 0;
                        for (int i = 0; i < count; i++) {
                            density += 1 / Math.sqrt(points[i].distanceSq(x, y, z) + offsets[i]) + noise;
                        }
                        if (density < outer) continue;
                        byte layer;
                        if (density >= hollow) layer = CAVITY;
                        else if (cracked && fissure(x - crackX, y, z - crackZ, noise) >= split) layer = CRACK;
                        else if (density >= inner) layer = INNER;
                        else layer = density >= middle ? MIDDLE : OUTER;
                        cells[index(x, y, z)] = layer;
                        minX = Math.min(x, minX);
                        maxX = Math.max(x, maxX);
                        minZ = Math.min(z, minZ);
                        maxZ = Math.max(z, maxZ);
                    }
                }
            }
        }

        private static double fissure(int x, int y, int z, double noise) {
            int horizontal = x * x + z * z + 2;
            return 1 / Math.sqrt(horizontal + (y-7)*(y-7)) + 1 / Math.sqrt(horizontal + (y-5)*(y-5))
                    + 1 / Math.sqrt(horizontal + (y-1)*(y-1)) + 3 * noise;
        }

        // Single-octave NormalNoise(-4, 1) uses two positional legacy random forks.
        private static NoiseGeneratorImproved octave(Random seed) {
            return new NoiseGeneratorImproved(new Random(seed.nextLong() ^ "octave_-4".hashCode()));
        }

        private static void sample(NoiseGeneratorImproved octave, double[] plane, BlockPos origin, int y, double step) {
            // ySize=1 selects 2D noise in 1.12. Use two identical samples per column
            // to get 3D gradients without reusing the old generator's cached Y fractions.
            octave.populateNoiseArray(plane, (origin.getX()-LIMIT)*step, (origin.getY()+y)*step,
                    (origin.getZ()-LIMIT)*step, WIDTH, 2, WIDTH, step, 0, step, 1);
        }

        private static int index(int x, int y, int z) {
            return ((z + LIMIT) * WIDTH + y + LIMIT) * WIDTH + x + LIMIT;
        }

        // Move a boundary-crossing shell just far enough to fit. Never force-load a
        // third chunk or cut a flat face across the geode at a population boundary.
        BlockPos fit(BlockPos origin, int startX, int startZ) {
            if (maxX - minX > 31 || maxZ - minZ > 31) return null;
            return new BlockPos(MathHelper.clamp(origin.getX(), startX - minX, startX + 31 - maxX),
                    origin.getY(), MathHelper.clamp(origin.getZ(), startZ - minZ, startZ + 31 - maxZ));
        }

        boolean valid(World world, BlockPos origin) {
            int invalid = 0;
            for (BlockPos point : points) {
                BlockPos pos = origin.add(point);
                IBlockState state = world.getBlockState(pos);
                Material material = state.getMaterial();
                if (state.getBlock().isAir(state, world, pos) || state.getBlock() == Blocks.BEDROCK
                        || material == Material.WATER || material == Material.LAVA
                        || state.getBlock() == Blocks.ICE || state.getBlock() == Blocks.PACKED_ICE) {
                    if (++invalid > 1) return false;
                }
            }
            return true;
        }

        void place(World world, BlockPos origin, Random random) {
            List<BlockPos> buds = new ArrayList<>(), cracks = new ArrayList<>();
            // Vanilla BlockPos iteration runs X fastest, then Y, then Z.
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = -LIMIT; y <= LIMIT; y++) {
                    for (int x = minX; x <= maxX; x++) {
                        byte layer = cells[index(x, y, z)];
                        if (layer == OUTSIDE) continue;
                        BlockPos pos = origin.add(x, y, z);
                        boolean budding = layer == INNER && random.nextFloat() < 0.083;
                        boolean decorate = budding && random.nextFloat() < 0.35;
                        if (pos.getY() < 0 || pos.getY() >= world.getHeight()) continue;
                        IBlockState old = world.getBlockState(pos);
                        Block block = old.getBlock();
                        if (block == Blocks.BEDROCK || block == Blocks.END_PORTAL_FRAME
                                || block.hasTileEntity(old) || old.getBlockHardness(world, pos) < 0) continue;
                        Block next;
                        switch (layer) {
                            case OUTER: next = ModContentBlocks.SMOOTH_BASALT; break;
                            case MIDDLE: next = ModContentBlocks.CALCITE; break;
                            case INNER: next = budding ? ModContentBlocks.BUDDING_AMETHYST : ModContentBlocks.AMETHYST_BLOCK; break;
                            default: next = Blocks.AIR;
                        }
                        world.setBlockState(pos, next.getDefaultState(), 2 | 16);
                        if (decorate) buds.add(pos);
                        if (layer == CRACK) cracks.add(pos);
                    }
                }
            }
            for (BlockPos pos : cracks) {
                for (EnumFacing face : FACES) {
                    BlockPos neighbor = pos.offset(face);
                    if (!world.isBlockLoaded(neighbor)) continue;
                    Block liquid = world.getBlockState(neighbor).getBlock();
                    if (liquid instanceof BlockLiquid) world.scheduleUpdate(neighbor, liquid, 0);
                }
            }
            Block[] stages = {ModContentBlocks.SMALL_AMETHYST_BUD, ModContentBlocks.MEDIUM_AMETHYST_BUD,
                    ModContentBlocks.LARGE_AMETHYST_BUD, ModContentBlocks.AMETHYST_CLUSTER};
            for (BlockPos pos : buds) {
                Block bud = stages[random.nextInt(stages.length)];
                for (EnumFacing face : FACES) {
                    BlockPos target = pos.offset(face);
                    if (!world.isBlockLoaded(target)) continue;
                    IBlockState previous = world.getBlockState(target);
                    if (BlockAmethystCluster.canStartAt(previous)) {
                        world.setBlockState(target, BlockAmethystCluster.orient(bud, face, previous), 2 | 16);
                        break;
                    }
                }
            }
        }
    }
}
