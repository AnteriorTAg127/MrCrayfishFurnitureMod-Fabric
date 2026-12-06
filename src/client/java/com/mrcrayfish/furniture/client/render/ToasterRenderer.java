package com.mrcrayfish.furniture.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mrcrayfish.furniture.appliance.ToasterBlockEntity;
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
 * Draws the slices that sit inside the toaster.
 */
public class ToasterRenderer implements BlockEntityRenderer<ToasterBlockEntity, ToasterRenderer.ToasterRenderState>
{
    private final ItemModelResolver resolver;

    public ToasterRenderer(BlockEntityRendererProvider.Context context)
    {
        this.resolver = context.itemModelResolver();
    }

    @Override
    public ToasterRenderState createRenderState()
    {
        return new ToasterRenderState();
    }

    @Override
    public void extractRenderState(ToasterBlockEntity blockEntity, ToasterRenderState state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay breakProgress)
    {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        state.items.clear();
        for(int slot = 0; slot < 2; slot++)
        {
            ItemStack stack = blockEntity.getItem(slot);
            ItemStackRenderState itemState = new ItemStackRenderState();
            this.resolver.updateForTopItem(itemState, stack, ItemDisplayContext.FIXED, blockEntity.getLevel(), null, slot);
            state.items.add(itemState);
        }
    }

    @Override
    public void submit(ToasterRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera)
    {
        for(int slot = 0; slot < state.items.size(); slot++)
        {
            ItemStackRenderState itemState = state.items.get(slot);
            if(itemState.isEmpty())
            {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(0.5F + (slot == 0 ? -0.09F : 0.09F), 0.62F, 0.5F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
            poseStack.scale(0.3F, 0.3F, 0.3F);
            itemState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    public static class ToasterRenderState extends BlockEntityRenderState
    {
        public final List<ItemStackRenderState> items = new ArrayList<>();
    }
}