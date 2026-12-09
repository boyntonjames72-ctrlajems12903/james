package com.caseopener.client;

import com.caseopener.Packets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

/** The scrolling reel that slows down and stops on the prize. */
public class SpinScreen extends Screen {
    private static final int SLOT = 36;
    private static final long DURATION_MS = 5000;
    private static final int[] COLORS = {0xFF9E9E9E, 0xFF4CAF50, 0xFF2196F3, 0xFFAB47BC, 0xFFFFB300};
    private static final String[] TIERS = {"Common", "Uncommon", "Rare", "Epic", "LEGENDARY"};

    private final CaseMenuScreen parent;
    private final Packets.Result result;
    private final long start = Util.getMeasuringTimeMs();
    private int lastSlot;
    private boolean finished;
    private ButtonWidget back;

    public SpinScreen(CaseMenuScreen parent, Packets.Result result) {
        super(Text.literal("Opening case..."));
        this.parent = parent;
        this.result = result;
    }

    @Override
    protected void init() {
        back = addDrawableChild(ButtonWidget.builder(Text.literal("Back to shop"), b -> close())
                .dimensions(width / 2 - 60, height / 2 + 60, 120, 20).build());
        back.visible = finished;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        float t = Math.min(1f, (Util.getMeasuringTimeMs() - start) / (float) DURATION_MS);
        float eased = 1f - (float) Math.pow(1f - t, 4);
        float position = eased * result.winner() * SLOT;
        int centerX = width / 2;
        int y = height / 2 - SLOT / 2;
        int halfWidth = Math.min(160, width / 2 - 10);

        int slot = Math.round(position / SLOT);
        if (slot != lastSlot) {
            lastSlot = slot;
            play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.6f));
        }

        context.drawCenteredTextWithShadow(textRenderer, title, centerX, y - 30, 0xFFFFFF);
        context.enableScissor(centerX - halfWidth, y, centerX + halfWidth, y + SLOT);
        for (int i = 0; i < result.reel().size(); i++) {
            int x = Math.round(centerX - SLOT / 2f + i * SLOT - position);
            if (x + SLOT < centerX - halfWidth || x > centerX + halfWidth) continue;
            Packets.ReelEntry entry = result.reel().get(i);
            context.fill(x + 1, y, x + SLOT - 1, y + SLOT, 0xC0000000);
            context.fill(x + 1, y + SLOT - 4, x + SLOT - 1, y + SLOT, COLORS[entry.tier()]);
            context.drawItem(stack(entry), x + 10, y + 8);
        }
        context.disableScissor();
        context.fill(centerX, y - 6, centerX + 1, y + SLOT + 6, 0xFFFFFF55);

        if (t >= 1f) {
            Packets.ReelEntry won = result.reel().get(result.winner());
            if (!finished) {
                finished = true;
                back.visible = true;
                play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1f));
            }
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.literal(TIERS[won.tier()] + ": ").append(stack(won).getName()),
                    centerX, y + SLOT + 14, COLORS[won.tier()]);
        }
    }

    private void play(PositionedSoundInstance sound) {
        if (client != null) client.getSoundManager().play(sound);
    }

    private static ItemStack stack(Packets.ReelEntry entry) {
        return new ItemStack(Registries.ITEM.get(Identifier.of(entry.item())));
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
        parent.refresh();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
