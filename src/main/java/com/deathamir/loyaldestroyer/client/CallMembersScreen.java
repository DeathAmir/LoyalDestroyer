package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.network.CallMembersPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public final class CallMembersScreen extends Screen {
    private EditBox xField;
    private EditBox yField;
    private EditBox zField;
    private int bombIndex;
    private int aircraftIndex;

    public CallMembersScreen() {
        super(Component.literal("CALL OF MEMBERS"));
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int top = height / 2 - 92;
        xField = new EditBox(font, cx - 100, top + 28, 62, 20, Component.literal("X"));
        yField = new EditBox(font, cx - 31, top + 28, 62, 20, Component.literal("Y"));
        zField = new EditBox(font, cx + 38, top + 28, 62, 20, Component.literal("Z"));
        xField.setValue(Integer.toString((int) minecraft.player.getX()));
        yField.setValue(Integer.toString((int) minecraft.player.getY()));
        zField.setValue(Integer.toString((int) minecraft.player.getZ()));
        addRenderableWidget(xField);
        addRenderableWidget(yField);
        addRenderableWidget(zField);
        addRenderableWidget(Button.builder(bombLabel(), b -> {
            bombIndex = (bombIndex + 1) % BombType.values().length;
            b.setMessage(bombLabel());
        }).bounds(cx - 100, top + 58, 200, 20).build());
        addRenderableWidget(Button.builder(aircraftLabel(), b -> {
            aircraftIndex = (aircraftIndex + 1) % AircraftType.values().length;
            b.setMessage(aircraftLabel());
        }).bounds(cx - 100, top + 84, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("REQUEST AIRSTRIKE"), b -> submit())
                .bounds(cx - 100, top + 116, 200, 22).build());
        addRenderableWidget(Button.builder(Component.literal("CANCEL"), b -> onClose())
                .bounds(cx - 100, top + 143, 200, 20).build());
    }

    private Component bombLabel() {
        return Component.literal("Payload: " + BombType.values()[bombIndex].id().toUpperCase());
    }

    private Component aircraftLabel() {
        return Component.literal("Aircraft: " + AircraftType.values()[aircraftIndex].id().toUpperCase());
    }

    private void submit() {
        try {
            double x = Double.parseDouble(xField.getValue());
            double y = Double.parseDouble(yField.getValue());
            double z = Double.parseDouble(zField.getValue());
            PacketDistributor.sendToServer(new CallMembersPayload(x, y, z, bombIndex, aircraftIndex));
            onClose();
        } catch (NumberFormatException ignored) {
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(Component.literal("Invalid coordinates."), true);
            }
        }
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui, mouseX, mouseY, partialTick);
        int cx = width / 2;
        int top = height / 2 - 92;
        gui.fill(cx - 112, top, cx + 112, top + 174, 0xE8101820);
        gui.fill(cx - 112, top, cx + 112, top + 2, 0xFF53D7C2);
        gui.drawCenteredString(font, "CALL OF MEMBERS", cx, top + 9, 0xFFE9F7FF);
        gui.drawCenteredString(font, "TARGET COORDINATES", cx, top + 18, 0xFF91AAB8);
        super.render(gui, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
