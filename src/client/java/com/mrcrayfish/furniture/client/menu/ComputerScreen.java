package com.mrcrayfish.furniture.client.menu;

import com.mrcrayfish.furniture.menu.ComputerMenu;
import com.mrcrayfish.furniture.shop.MineBay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * Computer screen: the MineBay catalogue with the player's coin balance and one button per entry.
 */
public class ComputerScreen extends AbstractContainerScreen<ComputerMenu>
{
    private static final int COLUMNS = 2;
    private static final int MAX_ROWS = 5;

    public ComputerScreen(ComputerMenu menu, Inventory inventory, Component title)
    {
        super(menu, inventory, title, 260, 200);
    }

    @Override
    protected void init()
    {
        super.init();
        List<MineBay.Entry> entries = MineBay.entries();
        int visible = Math.min(entries.size(), COLUMNS * MAX_ROWS);
        for(int i = 0; i < visible; i++)
        {
            MineBay.Entry entry = entries.get(i);
            int column = i % COLUMNS;
            int row = i / COLUMNS;
            int index = i;
            Component label = Component.literal(entry.count() + "x ").append(new net.minecraft.world.item.ItemStack(entry.item()).getHoverName()).append(" (" + entry.price() + "c)");
            this.addRenderableWidget(Button.builder(label, button ->
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, index))
                    .bounds(this.leftPos + 10 + column * 122, this.topPos + 42 + row * 24, 118, 20).build());
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a)
    {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, 0xFFC6C6C6);
        graphics.fill(this.leftPos + 4, this.topPos + 4, this.leftPos + this.imageWidth - 4, this.topPos + this.imageHeight - 4, 0xFF3B6EA5);
        graphics.fill(this.leftPos + 8, this.topPos + 30, this.leftPos + this.imageWidth - 8, this.topPos + 34, 0xFFE8E8E8);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY)
    {
        super.extractLabels(graphics, mouseX, mouseY);
        graphics.text(this.font, Component.translatable("gui.cfm.computer.balance", this.menu.balance()), 10, 17, 0xFFFFFFFF, false);
        if(MineBay.entries().isEmpty())
        {
            graphics.text(this.font, Component.translatable("gui.cfm.computer.empty"), 10, 50, 0xFFFFFFFF, false);
        }
    }
}