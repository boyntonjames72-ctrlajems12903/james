package com.caseopener;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CaseOpenerMod implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("caseopener");
    private static final int REEL_LENGTH = 50;
    private static final int WINNER_INDEX = 44;

    private Config config;
    private Map<String, Cases.Case> cases;

    @Override
    public void onInitialize() {
        Packets.register();

        // Built when the server starts, after every mod has registered its items.
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            config = Config.load();
            cases = Cases.build(config);
            LOGGER.info("Made {} cases", cases.size());
        });

        ServerPlayNetworking.registerGlobalReceiver(Packets.RequestMenu.ID,
                (payload, context) -> sendMenu(context.player()));
        ServerPlayNetworking.registerGlobalReceiver(Packets.Buy.ID,
                (payload, context) -> buy(context.player(), payload.modId()));
    }

    private void sendMenu(ServerPlayerEntity player) {
        List<Packets.CaseInfo> list = new ArrayList<>();
        for (Cases.Case box : cases.values()) {
            list.add(new Packets.CaseInfo(box.modId, box.name, box.price, box.size(),
                    Registries.ITEM.getId(box.icon()).toString()));
        }
        ServerPlayNetworking.send(player, new Packets.Menu(config.currency, list));
    }

    private void buy(ServerPlayerEntity player, String modId) {
        Cases.Case box = cases.get(modId);
        if (box == null || !player.isAlive() || player.isSpectator()) return;

        // The server takes the payment so the client cannot cheat. Creative is free.
        if (!player.isCreative() && !pay(player.getInventory(), box.price)) {
            player.sendMessage(Text.literal("You can't afford that case."), true);
            return;
        }

        Cases.Drop won = box.roll(player.getRandom());
        List<Packets.ReelEntry> reel = new ArrayList<>();
        for (int i = 0; i < REEL_LENGTH; i++) {
            Cases.Drop drop = i == WINNER_INDEX ? won : box.roll(player.getRandom());
            reel.add(new Packets.ReelEntry(Registries.ITEM.getId(drop.item()).toString(), drop.tier()));
        }
        player.getInventory().offerOrDrop(new ItemStack(won.item()));
        ServerPlayNetworking.send(player, new Packets.Result(reel, WINNER_INDEX));
    }

    private boolean pay(PlayerInventory inventory, int price) {
        Item currency = Registries.ITEM.get(Identifier.of(config.currency));
        int owned = 0;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isOf(currency)) owned += stack.getCount();
        }
        if (owned < price) return false;

        int left = price;
        for (int i = 0; i < inventory.size() && left > 0; i++) {
            ItemStack stack = inventory.getStack(i);
            if (!stack.isOf(currency)) continue;
            int taken = Math.min(left, stack.getCount());
            stack.decrement(taken);
            left -= taken;
        }
        return true;
    }
}
