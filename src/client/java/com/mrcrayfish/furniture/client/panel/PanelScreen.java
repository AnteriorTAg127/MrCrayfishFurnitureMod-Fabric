package com.mrcrayfish.furniture.client.panel;

import com.mrcrayfish.furniture.net.FurniturePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * A panel is the port's replacement for the 1.12 guis that only showed information: the MineBay
 * catalogue, the television channels, the blender recipe list and the stereo records. It draws a
 * dark card with a title, a list of lines and one button per server supplied action, then reports
 * the pressed index back to the server which owns the actual state.
 */
public class PanelScreen extends Screen
{
    private static final int PADDING = 12;
    private static final int LINE_HEIGHT = 11;
    private static final int BUTTON_HEIGHT = 18;

    private final String kind;
    private final List<String> lines;
    private final List<String> buttons;

    public PanelScreen(String kind, Component title, List<String> lines, List<String> buttons)
    {
        super(title);
        this.kind = kind;
        this.lines = List.copyOf(lines);
        this.buttons = List.copyOf(buttons);
    }

    @Override
    protected void init()
    {
        int columns = 2;
        int buttonWidth = 96;
        int rows = (this.buttons.size() + columns - 1) / columns;
        int totalWidth = columns * (buttonWidth + 4) - 4;
        int startX = this.width / 2 - totalWidth / 2;
        int startY = this.height / 2 + this.cardHeight() / 2 - rows * (BUTTON_HEIGHT + 4) - PADDING;
        for(int i = 0; i < this.buttons.size(); i++)
        {
            final int index = i;
            int column = i % columns;
            int row = i / columns;
            Button button = Button.builder(Component.literal(this.buttons.get(i)), pressed -> this.press(index))
                    .bounds(startX + column * (buttonWidth + 4), startY + row * (BUTTON_HEIGHT + 4), buttonWidth, BUTTON_HEIGHT)
                    .build();
            this.addRenderableWidget(button);
        }
        this.addRenderableWidget(Button.builder(Component.translatable("gui.cfm.close"), pressed -> this.onClose())
                .bounds(this.width / 2 - 40, this.height / 2 + this.cardHeight() / 2 - PADDING - 2, 80, BUTTON_HEIGHT)
                .build());
    }

    private int cardHeight()
    {
        int rows = Math.max(1, (this.buttons.size() + 1) / 2);
        return this.lines.size() * LINE_HEIGHT + rows * (BUTTON_HEIGHT + 4) + PADDING * 3;
    }

    private void press(int index)
    {
        ClientPlayNetworking.send(new FurniturePayloads.PanelAction(this.kind, index));
        this.onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick)
    {
        super.extractRenderState(extractor, mouseX, mouseY, partialTick);
        int cardWidth = 244;
        int left = this.width / 2 - cardWidth / 2;
        int top = this.height / 2 - this.cardHeight() / 2;
        extractor.fill(left, top, left + cardWidth, top + this.cardHeight(), 0xE0101010);
        extractor.outline(left, top, cardWidth, this.cardHeight(), 0xFF6E6E6E);
        extractor.centeredText(this.font, this.title, this.width / 2, top + PADDING / 2, 0xFFFFFF);
        int y = top + PADDING + LINE_HEIGHT;
        for(String line : this.lines)
        {
            extractor.text(this.font, line, left + PADDING, y, 0xE0E0E0);
            y += LINE_HEIGHT;
        }
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }
}