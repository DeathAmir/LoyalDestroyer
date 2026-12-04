package com.deathamir.loyaldestroyer.core;

import java.util.ArrayList;
import java.util.List;

/** Where bombs sit inside a bomb bay; the list order is the release order. */
public final class BayLayout {
    public record Slot(double x, double y, double z) {
    }

    private BayLayout() {
    }

    public static List<Slot> slots(AircraftSpec.Bay bay, BombType bomb) {
        return slots(bay, bomb.length(), bomb.diameter());
    }

    public static List<Slot> slots(AircraftSpec.Bay bay, double len, double dia) {
        List<Slot> out = new ArrayList<>();
        double pitch = dia + bay.gap();
        int cols = (int) Math.floor(bay.width() / pitch);
        int perColumn = (int) Math.floor(bay.length() / (len + bay.gap()));
        int layers = Math.min(bay.maxLayers(), (int) Math.floor(bay.depth() / pitch));
        if (cols <= 0 || perColumn <= 0 || layers <= 0) {
            return out;
        }
        double used = perColumn * (len + bay.gap());
        double zStart = bay.z1() - (bay.length() - used) / 2.0 - (len + bay.gap()) / 2.0;
        for (int layer = 0; layer < layers; layer++) {
            double y = bay.bottomY() + bay.gap() / 2.0 + dia / 2.0 + layer * pitch;
            for (int k = 0; k < perColumn; k++) {
                for (int c = 0; c < cols; c++) {
                    double x = (c - (cols - 1) / 2.0) * pitch;
                    out.add(new Slot(x, y, zStart - k * (len + bay.gap())));
                }
            }
        }
        return out;
    }

    public static int capacity(AircraftType type, BombType bomb) {
        return slots(type.spec().bay, bomb).size();
    }
}
