package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.network.CallMembersPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public final class CallMembersScreen extends Screen {
    private final List<Vec3> targets = new ArrayList<>();
    private int bombIndex;
    private int aircraftIndex;
    private int mapLeft;
    private int mapTop;
    private int mapWidth;
    private int mapHeight;
    private final int[][] terrainColors = new int[160][120];
    private Button dispatchButton;
    private static final double MAP_RANGE = 224.0;

    public CallMembersScreen() {
        super(Component.literal("CALL OF MEMBERS // TACTICAL AIR SUPPORT"));
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(650, width - 24);
        int panelHeight = Math.min(390, height - 24);
        int left = (width - panelWidth) / 2;
        int top = (height - panelHeight) / 2;
        mapLeft = left + 18;
        mapTop = top + 54;
        mapWidth = Math.min(390, panelWidth - 250);
        mapHeight = panelHeight - 116;
        if (minecraft.level != null && minecraft.player != null) {
            for (int gx = 0; gx < 160; gx++) {
                for (int gz = 0; gz < 120; gz++) {
                    double wx = minecraft.player.getX() + ((gx + 0.5) / 160.0 - 0.5) * MAP_RANGE;
                    double wz = minecraft.player.getZ() + ((gz + 0.5) / 120.0 - 0.5) * MAP_RANGE;
                    int bx = net.minecraft.util.Mth.floor(wx);
                    int bz = net.minecraft.util.Mth.floor(wz);
                    if (!minecraft.level.hasChunkAt(new BlockPos(bx, minecraft.level.getMinBuildHeight(), bz))) {
                        terrainColors[gx][gz] = 0xFF18252B;
                        continue;
                    }
                    int by = minecraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
                    BlockPos ground = new BlockPos(bx, Math.max(minecraft.level.getMinBuildHeight(), by - 1), bz);
                    int color = minecraft.level.getBlockState(ground).getMapColor(minecraft.level, ground).col;
                    int shade = by % 7 == 0 ? 1 : 0;
                    int red = Math.min(255, ((color >> 16) & 255) + shade * 8);
                    int green = Math.min(255, ((color >> 8) & 255) + shade * 8);
                    int blue = Math.min(255, (color & 255) + shade * 8);
                    terrainColors[gx][gz] = 0xFF000000 | red << 16 | green << 8 | blue;
                }
            }
        }
        int right = mapLeft + mapWidth + 16;
        addRenderableWidget(Button.builder(Component.literal("PAYLOAD: " + BombType.values()[bombIndex].id().toUpperCase()),
                b -> { bombIndex = (bombIndex + 1) % BombType.values().length; b.setMessage(Component.literal(
                        "PAYLOAD: " + BombType.values()[bombIndex].id().toUpperCase())); })
                .bounds(right, mapTop + 4, panelWidth - mapWidth - 54, 22).build());
        addRenderableWidget(Button.builder(Component.literal("AIRCRAFT: " + AircraftType.values()[aircraftIndex].id().toUpperCase()),
                b -> { aircraftIndex = (aircraftIndex + 1) % AircraftType.values().length; b.setMessage(Component.literal(
                        "AIRCRAFT: " + AircraftType.values()[aircraftIndex].id().toUpperCase())); })
                .bounds(right, mapTop + 32, panelWidth - mapWidth - 54, 22).build());
        addRenderableWidget(Button.builder(Component.literal("MARK PLAYER POSITION"),
                b -> addTarget(minecraft.player.position())).bounds(right, mapTop + 68,
                panelWidth - mapWidth - 54, 20).build());
        addRenderableWidget(Button.builder(Component.literal("REMOVE LAST MARK"),
                b -> { if (!targets.isEmpty()) targets.remove(targets.size() - 1); updateDispatchLabel(); })
                .bounds(right, mapTop + 94, panelWidth - mapWidth - 54, 20).build());
        addRenderableWidget(Button.builder(Component.literal("CLEAR ALL MARKS"),
                b -> { targets.clear(); updateDispatchLabel(); }).bounds(right, mapTop + 120, panelWidth - mapWidth - 54, 20).build());
        dispatchButton = addRenderableWidget(Button.builder(Component.literal("DISPATCH 0 STRIKE(S)"),
                b -> dispatch()).bounds(right, mapTop + mapHeight - 4, panelWidth - mapWidth - 54, 24).build());
        addRenderableWidget(Button.builder(Component.literal("CANCEL"), b -> onClose())
                .bounds(right, mapTop + mapHeight + 24, panelWidth - mapWidth - 54, 20).build());
    }

    private void addTarget(Vec3 pos) {
        if (targets.size() >= 8) return;
        targets.add(new Vec3(pos.x, pos.y, pos.z));
        updateDispatchLabel();
    }

    private void updateDispatchLabel() {
        if (dispatchButton != null) dispatchButton.setMessage(Component.literal("DISPATCH " + targets.size() + " STRIKE(S)"));
    }

    private void dispatch() {
        if (targets.isEmpty() || minecraft.player == null) return;
        PacketDistributor.sendToServer(new CallMembersPayload(List.copyOf(targets), bombIndex, aircraftIndex));
        onClose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= mapLeft && mouseX <= mapLeft + mapWidth
                && mouseY >= mapTop && mouseY <= mapTop + mapHeight && minecraft.player != null) {
            double nx = (mouseX - mapLeft) / mapWidth - 0.5;
            double nz = (mouseY - mapTop) / mapHeight - 0.5;
            double x = minecraft.player.getX() + nx * MAP_RANGE;
            double z = minecraft.player.getZ() + nz * MAP_RANGE;
            int y = minecraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    net.minecraft.util.Mth.floor(x), net.minecraft.util.Mth.floor(z));
            if (minecraft.level.hasChunkAt(new BlockPos(net.minecraft.util.Mth.floor(x), y, net.minecraft.util.Mth.floor(z)))) {
                addTarget(new Vec3(x, y, z));
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui, mouseX, mouseY, partialTick);
        int panelWidth = Math.min(650, width - 24);
        int panelHeight = Math.min(390, height - 24);
        int left = (width - panelWidth) / 2;
        int top = (height - panelHeight) / 2;
        gui.fill(left, top, left + panelWidth, top + panelHeight, 0xF00A1720);
        gui.fill(left, top, left + panelWidth, top + 3, 0xFF42D8C2);
        gui.drawString(font, "CALL OF MEMBERS", left + 18, top + 14, 0xFFE9F7FF, false);
        gui.drawString(font, "WORLD TERRAIN MAP  /  CLICK TO MARK  /  MAX 8 TARGETS",
                left + 18, top + 32, 0xFF8DAEBC, false);
        gui.fill(mapLeft, mapTop, mapLeft + mapWidth, mapTop + mapHeight, 0xFF102B31);
        for (int gx = 0; gx < 160; gx++) {
            for (int gz = 0; gz < 120; gz++) {
                int x0 = mapLeft + gx * mapWidth / 160;
                int x1 = mapLeft + (gx + 1) * mapWidth / 160 + 1;
                int y0 = mapTop + gz * mapHeight / 120;
                int y1 = mapTop + (gz + 1) * mapHeight / 120 + 1;
                gui.fill(x0, y0, x1, y1, terrainColors[gx][gz]);
            }
        }
        for (int i = 0; i <= 8; i++) {
            int gx = mapLeft + i * mapWidth / 8;
            int gz = mapTop + i * mapHeight / 8;
            gui.fill(gx, mapTop, gx + 1, mapTop + mapHeight, 0x3353D7C2);
            gui.fill(mapLeft, gz, mapLeft + mapWidth, gz + 1, 0x3353D7C2);
        }
        gui.fill(mapLeft + mapWidth / 2 - 1, mapTop, mapLeft + mapWidth / 2 + 1,
                mapTop + mapHeight, 0x7753D7C2);
        gui.fill(mapLeft, mapTop + mapHeight / 2 - 1, mapLeft + mapWidth,
                mapTop + mapHeight / 2 + 1, 0x7753D7C2);
        int px = mapLeft + mapWidth / 2;
        int pz = mapTop + mapHeight / 2;
        gui.fill(px - 4, pz - 4, px + 5, pz + 5, 0xFFFFFFFF);
        if (minecraft.player != null) {
            gui.drawString(font, "YOU", px + 7, pz - 4, 0xFFFFFFFF, true);
            for (int i = 0; i < targets.size(); i++) {
                Vec3 target = targets.get(i);
                int tx = mapLeft + (int) ((target.x - minecraft.player.getX()) / MAP_RANGE * mapWidth) + mapWidth / 2;
                int tz = mapTop + (int) ((target.z - minecraft.player.getZ()) / MAP_RANGE * mapHeight) + mapHeight / 2;
                gui.fill(tx - 5, tz - 5, tx + 6, tz + 6, 0xFFFFC45B);
                gui.drawString(font, Integer.toString(i + 1), tx + 7, tz - 4, 0xFFFFE7B3, true);
            }
        }
        gui.drawString(font, "RANGE: 224 BLOCKS  |  MARKS: " + targets.size() + "/8",
                mapLeft, mapTop + mapHeight + 8, 0xFF8DAEBC, false);
        super.render(gui, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}