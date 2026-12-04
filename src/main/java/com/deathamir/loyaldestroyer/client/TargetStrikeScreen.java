package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.core.AircraftType;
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

    public TargetStrikeScreen(int targetEntityId, BlockPos targetPos) {
        super(Component.literal("TARGET // STRIKE PLANNER"));
        this.targetEntityId = targetEntityId;
        this.targetPos = targetPos;
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(360, width - 24);
        int left = (width - panelWidth) / 2;
        int top = (height - 190) / 2;
        int buttonWidth = panelWidth - 36;
        addRenderableWidget(Button.builder(bombLabel(), b -> {
            bombIndex = (bombIndex + 1) % BombType.values().length;
            b.setMessage(bombLabel());
        }).bounds(left + 18, top + 54, buttonWidth, 22).build());
        addRenderableWidget(Button.builder(aircraftLabel(), b -> {
            aircraftIndex = (aircraftIndex + 1) % AircraftType.values().length;
            b.setMessage(aircraftLabel());
        }).bounds(left + 18, top + 82, buttonWidth, 22).build());
        addRenderableWidget(Button.builder(delayLabel(), b -> {
            delayIndex = (delayIndex + 1) % DELAYS.length;
            b.setMessage(delayLabel());
        }).bounds(left + 18, top + 110, buttonWidth, 22).build());
        addRenderableWidget(Button.builder(Component.literal("START COUNTDOWN"),
                b -> startStrike()).bounds(left + 18, top + 146, buttonWidth, 24).build());
        addRenderableWidget(Button.builder(Component.literal("CANCEL"), b -> onClose())
                .bounds(left + 18, top + 174, buttonWidth, 20).build());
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

    private void startStrike() {
        PacketDistributor.sendToServer(new TargetStrikePayload(targetEntityId, bombIndex,
                aircraftIndex, DELAYS[delayIndex]));
        onClose();
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui, mouseX, mouseY, partialTick);
        int panelWidth = Math.min(360, width - 24);
        int left = (width - panelWidth) / 2;
        int top = (height - 190) / 2;
        gui.fill(left, top, left + panelWidth, top + 202, 0xF00A1720);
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