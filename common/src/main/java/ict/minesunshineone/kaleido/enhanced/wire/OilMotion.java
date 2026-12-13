package ict.minesunshineone.kaleido.enhanced.wire;

import java.nio.ByteBuffer;

/** One play connection. Empty offer/ACK, then a short-lived owner-only foot cell or an empty reset. */
public final class OilMotion {
    public static final String OFFER = "oil_motion/offer/v1";
    public static final String SELF = "oil_motion/self/v1";
    public static final int BYTES = 20;
    public static final double IMPULSE = (double) 0.04F;
    private static final int LEASE_TICKS = 4;
    private static final long LEASE_NANOS = 400_000_000L;
    private boolean negotiated;
    private Contact contact;

    private record Contact(int entity, int x, int y, int z, float height, int tick, long nanos) { }

    public boolean offer(boolean enhanced, byte[] data) {
        if (!enhanced || negotiated || data == null || data.length != 0) return false;
        negotiated = true;
        return true;
    }

    public void reset(boolean disconnect) {
        contact = null;
        if (disconnect) negotiated = false;
    }

    public void receive(byte[] data, int tick, long nanos) {
        contact = null;
        if (!negotiated || data == null || data.length != BYTES) return;
        ByteBuffer buf = ByteBuffer.wrap(data);
        int entity = buf.getInt(), x = buf.getInt(), y = buf.getInt(), z = buf.getInt();
        float height = buf.getFloat();
        if (height > 0 && height <= 1) contact = new Contact(entity, x, y, z, height, tick, nanos);
    }

    public boolean hasContact() {
        return contact != null;
    }

    /** A mismatching cell or expired sample cannot be reused by walking back into the carrier. */
    public double depth(int entity, int x, int y, int z, double feet, int tick, long nanos) {
        Contact c = contact;
        if (c == null) return 0;
        int age = tick - c.tick;
        long elapsed = nanos - c.nanos;
        double depth = y + (double) c.height - feet;
        if (entity != c.entity || x != c.x || y != c.y || z != c.z || !(feet >= y && depth > 0)
                || age < 0 || age >= LEASE_TICKS || elapsed < 0 || elapsed >= LEASE_NANOS) {
            contact = null;
            return 0;
        }
        return depth;
    }

    public static boolean fluidJump(double depth, boolean grounded, double threshold) {
        return depth > 0 && (!grounded || depth > threshold);
    }
}
