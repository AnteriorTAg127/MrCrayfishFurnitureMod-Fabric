package com.mrcrayfish.furniture.client.menu;

import com.mrcrayfish.furniture.appliance.BlenderBlockEntity;
import com.mrcrayfish.furniture.menu.BlenderMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Blender screen: four ingredient slots, a progress bar and a button that starts blending.
 */
public class BlenderScreen extends AbstractContainerScreen<BlenderMenu>
{
    public BlenderScreen(BlenderMenu menu, Inventory inventory, Component title)
    {
        super(menu, inventory, title, 176, 166);
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 71;
    }

    @Override
    protected void init()
    {
        super.init();
        this.addRenderableWidget(Button.builder(Component.translatable("gui.cfm.blender.blend"), button ->
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0))
                .bounds(this.leftPos + 112, this.topPos + 18, 56, 18).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a)
    {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, 0xFFC6C6C6);
        graphics.fill(this.leftPos + 3, this.topPos + 15, this.leftPos + 109, this.topPos + 27, 0xFF8B8B8B);
        int progress = Math.min(72, this.menu.progress() * 72 / BlenderBlockEntity.BLEND_TIME);
        graphics.fill(this.leftPos + 16, this.topPos + 48, this.leftPos + 88, this.topPos + 56, 0xFF373737);
        graphics.fill(this.leftPos + 17, this.topPos + 49, this.leftPos + 17 + progress, this.topPos + 55, this.menu.blending() ? 0xFF55D04B : 0xFFB0B0B0);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY)
    {
        super.extractLabels(graphics, mouseX, mouseY);
        graphics.text(this.font, Component.translatable("gui.cfm.blender.drinks", this.menu.drinkCount()), 116, 44, 0xFF404040, false);
    }
}