package com.mrcrayfish.furniture.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mrcrayfish.furniture.appliance.ItemDisplayBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the item that sits on a plate or in a cup.
 */
public class DisplayRenderer implements BlockEntityRenderer<ItemDisplayBlockEntity, DisplayRenderer.DisplayRenderState>
{
    private final ItemModelResolver resolver;

    public DisplayRenderer(BlockEntityRendererProvider.Context context)
    {
        this.resolver = context.itemModelResolver();
    }

    @Override
    public DisplayRenderState createRenderState()
    {
        return new DisplayRenderState();
    }

    @Override
    public void extractRenderState(ItemDisplayBlockEntity blockEntity, DisplayRenderState state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay breakProgress)
    {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        ItemStack stack = blockEntity.stack();
        state.items.clear();
        if(!stack.isEmpty())
        {
            ItemStackRenderState itemState = new ItemStackRenderState();
            this.resolver.updateForTopItem(itemState, stack, ItemDisplayContext.FIXED, blockEntity.getLevel(), null, (int)blockEntity.getBlockPos().asLong());
            state.items.add(itemState);
        }
        state.plate = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(blockEntity.getBlockState().getBlock()).getPath().startsWith("plate");
    }

    @Override
    public void submit(DisplayRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera)
    {
        for(ItemStackRenderState itemState : state.items)
        {
            if(itemState.isEmpty())
            {
                continue;
            }
            poseStack.pushPose();
            if(state.plate)
            {
                poseStack.translate(0.5F, 0.0625F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                poseStack.scale(0.45F, 0.45F, 0.45F);
            }
            else
            {
                poseStack.translate(0.5F, 0.55F, 0.5F);
                poseStack.scale(0.3F, 0.3F, 0.3F);
            }
            itemState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    public static class DisplayRenderState extends BlockEntityRenderState
    {
        public final List<ItemStackRenderState> items = new ArrayList<>();
        public boolean plate;
    }
}