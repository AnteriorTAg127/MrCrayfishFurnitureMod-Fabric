package com.mrcrayfish.furniture.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * The two messages the furniture panels need. The server sends the contents of a panel (a title,
 * a list of lines and a list of button labels) and the client answers with the index of the button
 * that was pressed. A panel is deliberately menu-less: none of the appliances that use one have an
 * item inventory, so a plain screen is enough and no custom menu type is required.
 */
public final class FurniturePayloads
{
    public static final Identifier OPEN_PANEL_ID = Identifier.fromNamespaceAndPath("cfm", "open_panel");
    public static final Identifier PANEL_ACTION_ID = Identifier.fromNamespaceAndPath("cfm", "panel_action");

    public record OpenPanel(String kind, String title, List<String> lines, List<String> buttons) implements CustomPacketPayload
    {
        public static final Type<OpenPanel> TYPE = new Type<>(OPEN_PANEL_ID);
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenPanel> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, OpenPanel::kind,
                ByteBufCodecs.STRING_UTF8, OpenPanel::title,
                ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8), OpenPanel::lines,
                ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8), OpenPanel::buttons,
                OpenPanel::new);

        @Override
        public Type<? extends CustomPacketPayload> type()
        {
            return TYPE;
        }
    }

    public record PanelAction(String kind, int index) implements CustomPacketPayload
    {
        public static final Type<PanelAction> TYPE = new Type<>(PANEL_ACTION_ID);
        public static final StreamCodec<RegistryFriendlyByteBuf, PanelAction> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, PanelAction::kind,
                ByteBufCodecs.VAR_INT, PanelAction::index,
                PanelAction::new);

        @Override
        public Type<? extends CustomPacketPayload> type()
        {
            return TYPE;
        }
    }

    private FurniturePayloads()
    {
    }

    public static void register()
    {
        PayloadTypeRegistry.clientboundPlay().register(OpenPanel.TYPE, OpenPanel.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(PanelAction.TYPE, PanelAction.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PanelAction.TYPE, (payload, context) ->
                com.mrcrayfish.furniture.panel.Panels.handle(context.player(), payload.kind(), payload.index()));
    }
}