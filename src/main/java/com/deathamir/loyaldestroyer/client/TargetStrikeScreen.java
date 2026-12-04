package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.core.BayLayout;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.network.TargetStrikePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public final class TargetStrikeScreen extends Screen {
    private static final int[] DELAYS = {5, 10, 30, 60, 120};
    private final int targetEntityId;
    private final BlockPos targetPos;
    private int bombIndex;
    private int aircraftIndex;
    private int delayIndex = 1;
    private int bombCount = 1;

    public TargetStrikeScreen(int targetEntityId, BlockPos targetPos) {
        super(Component.literal("TARGET // STRIKE PLANNER"));
        this.targetEntityId = targetEntityId;
        this.targetPos = targetPos;
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(360, width - 24);
        int left = (width - panelWidth) / 2;
        int top = (height - 230) / 2;
        int buttonWidth = panelWidth - 36;
        addRenderableWidget(Button.builder(bombLabel(), b -> {
            bombIndex = (bombIndex + 1) % BombType.values().length;
            clampBombCount();
            b.setMessage(bombLabel());
            refreshBombCountButton();
        }).bounds(left + 18, top + 54, buttonWidth, 22).build());
        addRenderableWidget(Button.builder(aircraftLabel(), b -> {
            aircraftIndex = (aircraftIndex + 1) % AircraftType.values().length;
            clampBombCount();
            b.setMessage(aircraftLabel());
            refreshBombCountButton();
        }).bounds(left + 18, top + 82, buttonWidth, 22).build());
        addRenderableWidget(Button.builder(delayLabel(), b -> {
            delayIndex = (delayIndex + 1) % DELAYS.length;
            b.setMessage(delayLabel());
        }).bounds(left + 18, top + 110, buttonWidth, 22).build());
        addRenderableWidget(Button.builder(bombCountLabel(), b -> {
            int max = maxBombCount();
            bombCount = bombCount >= max ? 1 : bombCount + 1;
            b.setMessage(bombCountLabel());
        }).bounds(left + 18, top + 138, buttonWidth, 22).build());
        addRenderableWidget(Button.builder(Component.literal("START COUNTDOWN"),
                b -> startStrike()).bounds(left + 18, top + 174, buttonWidth, 24).build());
        addRenderableWidget(Button.builder(Component.literal("CANCEL"), b -> onClose())
                .bounds(left + 18, top + 202, buttonWidth, 20).build());
    }

    private int maxBombCount() {
        return Math.max(1, Math.min(12, BayLayout.capacity(
                AircraftType.values()[aircraftIndex], BombType.values()[bombIndex])));
    }

    private void clampBombCount() {
        bombCount = Math.max(1, Math.min(bombCount, maxBombCount()));
    }

    private void refreshBombCountButton() {
        for (var widget : children()) {
            if (widget instanceof Button button
                    && button.getMessage().getString().startsWith("BOMBS:")) {
                button.setMessage(bombCountLabel());
                return;
            }
        }
    }

    private Component bombLabel() {
        return Component.literal("BOMB: " + BombType.values()[bombIndex].id().toUpperCase());
    }

    private Component aircraftLabel() {
        return Component.literal("BOMBER: " + AircraftType.values()[aircraftIndex].id().toUpperCase());
    }

    private Component delayLabel() {
        return Component.literal("START IN: " + DELAYS[delayIndex] + " SECONDS");
    }

    private Component bombCountLabel() {
        return Component.literal("BOMBS: " + bombCount + " / " + maxBombCount());
    }

    private void startStrike() {
        PacketDistributor.sendToServer(new TargetStrikePayload(targetEntityId, bombIndex,
                aircraftIndex, DELAYS[delayIndex], bombCount));
        onClose();
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui, mouseX, mouseY, partialTick);
        int panelWidth = Math.min(360, width - 24);
        int left = (width - panelWidth) / 2;
        int top = (height - 230) / 2;
        gui.fill(left, top, left + panelWidth, top + 230, 0xF00A1720);
        gui.fill(left, top, left + panelWidth, top + 3, 0xFF42D8C2);
        gui.drawCenteredString(font, "TARGET STRIKE CONTROL", width / 2, top + 14, 0xFFE9F7FF);
        gui.drawCenteredString(font, "X " + targetPos.getX() + "   Y " + targetPos.getY()
                + "   Z " + targetPos.getZ(), width / 2, top + 32, 0xFF8DAEBC);
        super.render(gui, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}