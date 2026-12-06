package com.mrcrayfish.furniture.client.menu;

import com.mrcrayfish.furniture.menu.TvMenu;
import com.mrcrayfish.furniture.panel.Panels;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Television screen: one button per channel, the tuned channel is highlighted.
 */
public class TvScreen extends AbstractContainerScreen<TvMenu>
{
    private static final int COLUMNS = 2;

    public TvScreen(TvMenu menu, Inventory inventory, Component title)
    {
        super(menu, inventory, title, 220, 150);
    }

    @Override
    protected void init()
    {
        super.init();
        int count = Panels.TV_CHANNELS.size();
        for(int i = 0; i < count; i++)
        {
            int column = i % COLUMNS;
            int row = i / COLUMNS;
            int index = i;
            this.addRenderableWidget(Button.builder(Component.literal(Panels.TV_CHANNELS.get(i)), button ->
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, index))
                    .bounds(this.leftPos + 12 + column * 100, this.topPos + 34 + row * 24, 92, 20).build());
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a)
    {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, 0xFF2B2B2B);
        graphics.fill(this.leftPos + 3, this.topPos + 3, this.leftPos + this.imageWidth - 3, this.topPos + this.imageHeight - 3, 0xFF1B1B1B);
        int column = this.menu.channel() % COLUMNS;
        int row = this.menu.channel() / COLUMNS;
        graphics.fill(this.leftPos + 8 + column * 100, this.topPos + 30 + row * 24, this.leftPos + 106 + column * 100, this.topPos + 58 + row * 24, 0xFF55D04B);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY)
    {
        super.extractLabels(graphics, mouseX, mouseY);
        String name = Panels.TV_CHANNELS.get(Math.max(0, Math.min(this.menu.channel(), Panels.TV_CHANNELS.size() - 1)));
        graphics.text(this.font, Component.translatable("gui.cfm.tv.channel", name), 12, 16, 0xFFE0E0E0, false);
    }
}