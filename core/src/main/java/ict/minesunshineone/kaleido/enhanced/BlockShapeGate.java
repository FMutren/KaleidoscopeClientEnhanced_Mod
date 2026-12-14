package ict.minesunshineone.kaleido.enhanced;

/** Independent fast paths: a legacy carrier update must never disable leased positions, or vice versa. */
public final class BlockShapeGate {
    private static volatile boolean legacy;
    private static volatile boolean sections;

    private BlockShapeGate() { }

    public static boolean hasSections() {
        return sections;
    }

    static void setSectionsActive(boolean active) {
        sections = active;
    }

    public static boolean hasLegacyShapes() {
        return legacy;
    }

    public static void update(int paintingMask, int glasswareCarrier) {
        legacy = paintingMask != 0 || glasswareCarrier != 0;
    }

    public static void reset() {
        legacy = false;
        sections = false;
    }
}
