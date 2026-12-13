package ict.minesunshineone.kaleido.enhanced;

/**
 * Fast volatile gate for BlockShapeMixin so vanilla servers and worlds with no active
 * painting/glassware shape overrides skip all BlockStateBase shape checks in a single branch.
 */
public final class BlockShapeGate {
    private static volatile boolean anyActive;

    private BlockShapeGate() { }

    public static boolean isActive() {
        return anyActive;
    }

    public static void update(int paintingMask, int glasswareCarrier) {
        anyActive = paintingMask != 0 || glasswareCarrier != 0;
    }

    public static void reset() {
        anyActive = false;
    }
}
