package com.zzhalex.justdirethings.client;

import com.zzhalex.justdirethings.Reference;
import com.zzhalex.justdirethings.registry.ModContentBlocks;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import com.zzhalex.justdirethings.common.block.BlockAmethystCluster;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.ModelFluid;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/** Keep the crystal cutout and draw the source water in the chunk's translucent pass. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Side.CLIENT)
public final class AmethystModel extends BakedModelWrapper<IBakedModel> {
    private final IBakedModel water;

    private AmethystModel(IBakedModel crystal, IBakedModel water) {
        super(crystal);
        this.water = water;
    }

    @SubscribeEvent
    public static void register(ModelRegistryEvent event) {
        for (Block block : ModContentBlocks.allBlocks()) {
            if (block instanceof BlockAmethystCluster) {
                ModelLoader.setCustomStateMapper(block, new StateMap.Builder().ignore(BlockAmethystCluster.WATERLOGGED).build());
            }
        }
    }

    @SubscribeEvent
    public static void bake(ModelBakeEvent event) {
        IBakedModel water = ModelFluid.WATER.bake(ModelFluid.WATER.getDefaultState(), DefaultVertexFormats.BLOCK,
                id -> Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(id.toString()));
        for (Block block : ModContentBlocks.allBlocks()) {
            if (!(block instanceof BlockAmethystCluster)) continue;
            for (ModelResourceLocation key : new HashSet<>(event.getModelManager().getBlockModelShapes()
                    .getBlockStateMapper().getVariants(block).values())) {
                IBakedModel model = event.getModelRegistry().getObject(key);
                if (model != null) event.getModelRegistry().putObject(key, new AmethystModel(model, water));
            }
        }
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
        if (MinecraftForgeClient.getRenderLayer() == BlockRenderLayer.TRANSLUCENT) {
            return state != null && state.getValue(BlockAmethystCluster.WATERLOGGED)
                    ? water.getQuads(state, side, rand) : Collections.emptyList();
        }
        return super.getQuads(state, side, rand);
    }
}
