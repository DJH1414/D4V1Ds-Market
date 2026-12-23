package com.david.market;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

import java.net.URI;

public class DavidMarketClient implements ClientModInitializer {
    public static final String MOD_ID = "davidmarket";
    public static final ResourceLocation LOGO = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/gui/logo.png");
    public static final MarketData DATA = MarketData.load();
    private static KeyMapping openKey;

    @Override
    public void onInitializeClient() {
        openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.davidmarket.open",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.davidmarket"
        ));

        // DonutSMP reports payments as ordinary server/game messages. Listen to both
        // channels because server versions may deliver the line through either path.
        ClientReceiveMessageEvents.GAME.register((message, overlay) ->
                DATA.processPaymentMessage(message.getString()));
        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) ->
                DATA.processPaymentMessage(message.getString()));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new MarketScreen());
                }
            }
        });
    }

    public static void openDiscord() {
        Util.getPlatform().openUri(URI.create("https://discord.gg/davids-market"));
    }
}
