package com.deathamir.loyaldestroyer.core;

/** The two bombers. Specs are loaded lazily from the generated JSON. */
public enum AircraftType {
    B29("b29"),
    B52H("b52h");

    private final String id;
    private AircraftSpec spec;

    AircraftType(String id) {
        this.id = id;
    }

    public String id() { return id; }

    public synchronized AircraftSpec spec() {
        if (spec == null) {
            spec = AircraftSpec.load(id);
        }
        return spec;
    }

    public static AircraftType byOrdinal(int ordinal) {
        AircraftType[] all = values();
        return all[Math.max(0, Math.min(all.length - 1, ordinal))];
    }
}
