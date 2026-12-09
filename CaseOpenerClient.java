package com.caseopener.client;

import com.caseopener.Packets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class CaseOpenerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyBinding openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.caseopener.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F, "category.caseopener"));

        // Vanilla uses F for "swap offhand". Two actions can't share a key, so move swap to G.
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            KeyBinding swap = client.options.swapHandsKey;
            if (swap.getBoundKeyTranslationKey().equals(openKey.getBoundKeyTranslationKey())) {
                swap.setBoundKey(InputUtil.fromKeyCode(GLFW.GLFW_KEY_G, 0));
                KeyBinding.updateKeysByCode();
                client.options.write();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.wasPressed()) {
                if (client.player == null || client.currentScreen != null) continue;
                if (ClientPlayNetworking.canSend(Packets.RequestMenu.ID)) {
                    ClientPlayNetworking.send(new Packets.RequestMenu());
                } else {
                    client.player.sendMessage(Text.literal("This server doesn't have Case Opener."), true);
                }
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(Packets.Menu.ID,
                (payload, context) -> context.client().setScreen(new CaseMenuScreen(payload)));
        ClientPlayNetworking.registerGlobalReceiver(Packets.Result.ID, (payload, context) -> {
            if (context.client().currentScreen instanceof CaseMenuScreen menu) {
                context.client().setScreen(new SpinScreen(menu, payload));
            }
        });
    }
}
