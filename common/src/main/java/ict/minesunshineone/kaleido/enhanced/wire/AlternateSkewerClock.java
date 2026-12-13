package ict.minesunshineone.kaleido.enhanced.wire;

/** Owner-clock transition. A server-issued marker can correct one use, not a later use of a stale stack. */
public final class AlternateSkewerClock {
    public static final int DEFAULT_TICKS = 100;
    public static final int ALTERNATE_TICKS = 90;
    private static final int OFFSET = DEFAULT_TICKS - ALTERNATE_TICKS;
    private String lastMarker;
    private boolean adjusted;

    public int reconcile(String alternateMarker, int vanillaDuration, int remaining) {
        if (this.adjusted) {
            if (vanillaDuration == DEFAULT_TICKS && this.lastMarker.equals(alternateMarker)) {
                return remaining;
            }
            this.adjusted = false;
            if (remaining > 0) {
                remaining += OFFSET;
            }
        }
        if (alternateMarker == null || alternateMarker.equals(this.lastMarker) || vanillaDuration != DEFAULT_TICKS
                || remaining <= OFFSET || remaining > DEFAULT_TICKS) {
            return remaining;
        }
        this.lastMarker = alternateMarker;
        this.adjusted = true;
        return remaining - OFFSET;
    }

    public boolean adjusted() {
        return this.adjusted;
    }

    public void stopped() {
        this.adjusted = false;
    }
}
