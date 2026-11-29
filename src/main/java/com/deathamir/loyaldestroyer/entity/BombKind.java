package com.deathamir.loyaldestroyer.entity;

public enum BombKind {
    FAT_MAN(20.0F, true, 1.0F),
    LITTLE_BOY(18.0F, true, 0.9F),
    TSAR_BOMBA(32.0F, true, 1.55F),
    GBU_57_MOP(12.0F, false, 0.7F);

    private final float power;
    private final boolean nuclear;
    private final float cloudScale;

    BombKind(float power, boolean nuclear, float cloudScale) {
        this.power = power;
        this.nuclear = nuclear;
        this.cloudScale = cloudScale;
    }

    public float power() {
        return power;
    }

    public boolean nuclear() {
        return nuclear;
    }

    public float cloudScale() {
        return cloudScale;
    }
}
