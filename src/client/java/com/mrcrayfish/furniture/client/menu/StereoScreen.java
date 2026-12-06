package com.mrcrayfish.furniture.client.menu;

import com.mrcrayfish.furniture.appliance.StereoBlockEntity;
import com.mrcrayfish.furniture.menu.StereoMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Stereo screen: shows the record that is playing and a button that stops it.
 */
public class StereoScreen extends AbstractContainerScreen<StereoMenu>
{
    public StereoScreen(StereoMenu menu, Inventory inventory, Component title)
    {
        super(menu, inventory, title, 200, 110);
    }

    @Override
    protected void init()
    {
        super.init();
        this.addRenderableWidget(Button.builder(Component.translatable("gui.cfm.stereo.stop"), button ->
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0))
                .bounds(this.leftPos + 60, this.topPos + 76, 80, 18).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a)
    {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, 0xFFC6C6C6);
        graphics.fill(this.leftPos + 3, this.topPos + 3, this.leftPos + this.imageWidth - 3, this.topPos + this.imageHeight - 3, 0xFF8B8B8B);
        graphics.fill(this.leftPos + 6, this.topPos + 6, this.leftPos + this.imageWidth - 6, this.topPos + this.imageHeight - 6, 0xFF2B2B2B);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY)
    {
        super.extractLabels(graphics, mouseX, mouseY);
        ItemStack record = ItemStack.EMPTY;
        if(this.minecraft.level != null && this.minecraft.level.getBlockEntity(this.menu.pos()) instanceof StereoBlockEntity stereo)
        {
            record = stereo.record();
        }
        Component now = record.isEmpty()
                ? Component.translatable("gui.cfm.stereo.empty")
                : Component.translatable("gui.cfm.stereo.now_playing", record.getHoverName());
        graphics.text(this.font, now, 10, 30, 0xFFE0E0E0, false);
        Component state = this.menu.playing() ? Component.translatable("gui.cfm.stereo.playing") : Component.translatable("gui.cfm.stereo.stopped");
        graphics.text(this.font, state, 10, 50, 0xFF9BE09B, false);
    }
}