package com.caseopener.client;

import com.caseopener.Packets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** The shop: one row per mod with a Buy button, paged to fit the window. */
public class CaseMenuScreen extends Screen {
    private static final int ROW = 26;
    private static final int WIDTH = 260;
    private static final int TOP = 40;

    private final Packets.Menu menu;
    private final List<ButtonWidget> buyButtons = new ArrayList<>();
    private int page;
    private int perPage;

    public CaseMenuScreen(Packets.Menu menu) {
        super(Text.literal("Case Shop"));
        this.menu = menu;
    }

    @Override
    protected void init() {
        buyButtons.clear();
        perPage = Math.max(1, (height - TOP - 40) / ROW);
        page = Math.min(page, pages() - 1);
        int left = (width - WIDTH) / 2;

        for (int i = 0; i < shown().size(); i++) {
            Packets.CaseInfo info = shown().get(i);
            ButtonWidget button = ButtonWidget.builder(Text.literal("Buy"), b -> {
                b.active = false;
                ClientPlayNetworking.send(new Packets.Buy(info.modId()));
            }).dimensions(left + WIDTH - 54, TOP + i * ROW + 2, 50, 20).build();
            buyButtons.add(addDrawableChild(button));
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> turnPage(-1))
                .dimensions(width / 2 - 62, height - 28, 20, 20).build()).active = page > 0;
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> turnPage(1))
                .dimensions(width / 2 + 42, height - 28, 20, 20).build()).active = page < pages() - 1;
        updateButtons();
    }

    private int pages() {
        return Math.max(1, (menu.cases().size() + perPage - 1) / perPage);
    }

    private List<Packets.CaseInfo> shown() {
        int from = page * perPage;
        return menu.cases().subList(from, Math.min(from + perPage, menu.cases().size()));
    }

    private void turnPage(int step) {
        page = Math.max(0, Math.min(pages() - 1, page + step));
        clearAndInit();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical != 0) turnPage(vertical > 0 ? -1 : 1);
        return true;
    }

    private int balance() {
        if (client == null || client.player == null) return 0;
        Item currency = Registries.ITEM.get(Identifier.of(menu.currency()));
        PlayerInventory inventory = client.player.getInventory();
        int total = 0;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isOf(currency)) total += stack.getCount();
        }
        return total;
    }

    private void updateButtons() {
        if (client == null || client.player == null) return;
        int balance = balance();
        for (int i = 0; i < buyButtons.size(); i++) {
            buyButtons.get(i).active = client.player.isCreative() || balance >= shown().get(i).price();
        }
    }

    /** Called when coming back from a spin. */
    public void refresh() {
        updateButtons();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int left = (width - WIDTH) / 2;
        String currency = Registries.ITEM.get(Identifier.of(menu.currency())).getName().getString();

        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("You have: " + balance() + " x " + currency), width / 2, 24, 0x55FF55);

        for (int i = 0; i < shown().size(); i++) {
            Packets.CaseInfo info = shown().get(i);
            int y = TOP + i * ROW;
            context.fill(left, y, left + WIDTH - 58, y + 24, 0xA0000000);
            context.drawItem(new ItemStack(Registries.ITEM.get(Identifier.of(info.icon()))), left + 4, y + 4);
            context.drawTextWithShadow(textRenderer,
                    textRenderer.trimToWidth(info.name() + " Case", WIDTH - 88), left + 26, y + 3, 0xFFFFFF);
            context.drawTextWithShadow(textRenderer,
                    info.price() + " x " + currency + "  |  " + info.itemCount() + " items",
                    left + 26, y + 14, 0xAAAAAA);
        }
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal((page + 1) + " / " + pages()), width / 2, height - 22, 0xFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
