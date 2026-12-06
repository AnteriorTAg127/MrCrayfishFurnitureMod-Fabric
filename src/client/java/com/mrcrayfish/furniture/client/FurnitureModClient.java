package com.mrcrayfish.furniture.client;

import com.mrcrayfish.furniture.client.panel.PanelScreen;
import com.mrcrayfish.furniture.net.FurniturePayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

public class FurnitureModClient implements ClientModInitializer
{
    @Override
    public void onInitializeClient()
    {
        ClientPlayNetworking.registerGlobalReceiver(FurniturePayloads.OpenPanel.TYPE, (payload, context) ->
                context.client().execute(() -> context.client().setScreenAndShow(new PanelScreen(payload.kind(),
                        Component.literal(payload.title()), payload.lines(), payload.buttons()))));
    }
}
