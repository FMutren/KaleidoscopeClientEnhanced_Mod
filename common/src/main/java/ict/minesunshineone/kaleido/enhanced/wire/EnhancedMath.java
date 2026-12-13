package ict.minesunshineone.kaleido.enhanced.wire;

/** Pure client-side animation, camera, vignette, and physics math shared across MC versions. */
public final class EnhancedMath {
    private EnhancedMath() { }

    public static final float REVERSE_GRAVITY_CAMERA_ROLL = 540.35394F;

    public static float tipsyRoll(double tick, float multiplier) {
        if (multiplier == 0.0f) {
            return 0.0f;
        }
        return EnhancedWire.tipsyRoll(tick) * multiplier;
    }

    public static float tipsyVignetteAlpha(float vignetteIntensity, float strength, double tick) {
        if (vignetteIntensity <= 0.001f || strength <= 0.0f) {
            return 0.0f;
        }
        float breathe = 0.85f + 0.15f * (float) Math.sin(tick / 16.0);
        float smooth = vignetteIntensity * vignetteIntensity * (3.0f - 2.0f * vignetteIntensity);
        return Math.clamp(0.16f * strength * smooth * breathe, 0.0f, 0.40f);
    }

    public record OhhYeYePose(float halfHeight, float yawDegrees, float scaleXZ, float scaleY) { }

    public static OhhYeYePose ohhYeYeTransform(double timeTicks, float boundingBoxHeight) {
        double progress = timeTicks / 20.0 * (Math.PI * 2.0);
        float sin = (float) Math.sin(2.0 * (progress % Math.PI));
        float yOffset = (float) (Math.tanh(2.0 * sin) / Math.tanh(2.0));
        float scaleY = 1.0F + yOffset * 0.25F;
        float scaleXZ = 1.0F - yOffset * 0.25F;
        float halfHeight = Math.max(boundingBoxHeight, 0.5F) * 0.5F * scaleY;
        float yawDegrees = (float) (progress * 90.0 % 360.0);
        return new OhhYeYePose(halfHeight, yawDegrees, scaleXZ, scaleY);
    }

    public record NumbGaitPose(boolean active, float rightArmX, float leftArmX,
                               float rightArmZ, float leftArmZ, float rightLegX, float leftLegX) {
        public static final NumbGaitPose INACTIVE = new NumbGaitPose(false, 0, 0, 0, 0, 0, 0);
    }

    public static NumbGaitPose numbFlailPose(float walkAnimationSpeed, float ageInTicks) {
        float movement = Math.clamp(walkAnimationSpeed * 1.8F, 0.0F, 1.0F);
        if (movement < 0.04F) {
            return NumbGaitPose.INACTIVE;
        }
        float phase = ageInTicks * 0.32F;
        float cos = (float) Math.cos(phase);
        float sin = (float) Math.sin(phase);
        return new NumbGaitPose(
                true,
                cos * 3.1F * movement,
                -cos * 3.1F * movement,
                sin * 0.75F * movement,
                -sin * 0.75F * movement,
                -cos * 1.65F * movement,
                cos * 1.65F * movement
        );
    }

    public record VelocityXZ(double x, double z, boolean changed) { }

    public static VelocityXZ boatingMasterVelocity(double vx, double vz, boolean inputUp, int amplifier) {
        if (amplifier < 0) {
            return new VelocityXZ(vx, vz, false);
        }
        if (inputUp) {
            float multiplier = 1.3F + Math.min(amplifier * 0.2F, 1.0F);
            double x = vx * multiplier;
            double z = vz * multiplier;
            double speed = Math.sqrt(x * x + z * z);
            if (speed > 1.2) {
                double ratio = 1.2 / speed;
                x *= ratio;
                z *= ratio;
            }
            return new VelocityXZ(x, z, true);
        }
        double speedSq = vx * vx + vz * vz;
        if (speedSq > 1.0E-4) {
            return new VelocityXZ(vx * 0.85F, vz * 0.85F, true);
        }
        return new VelocityXZ(vx, vz, false);
    }

    public static double dreamLookLift(double velocityY, double lookY) {
        return (lookY - velocityY) * 0.06;
    }

    public static int skewerUndim(int color) {
        return Math.min(255, Math.round((color >>> 16 & 255) / 0.36f)) << 16
                | Math.min(255, Math.round((color >>> 8 & 255) / 0.36f)) << 8
                | Math.min(255, Math.round((color & 255) / 0.36f));
    }

    public static int skewerDim(int color) {
        return (color & 0xff000000)
                | Math.round((color >>> 16 & 255) * 0.36f) << 16
                | Math.round((color >>> 8 & 255) * 0.36f) << 8
                | Math.round((color & 255) * 0.36f);
    }

    public static int scaleArgbAlpha(int argb, float factor) {
        int alpha = Math.clamp(Math.round(((argb >>> 24) & 0xFF) * factor), 0, 255);
        return (alpha << 24) | (argb & 0x00FFFFFF);
    }

    public static int argb(int a, int r, int g, int b) {
        return ((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    public static int argbWhite(float alpha) {
        int a = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        return (a << 24) | 0x00FFFFFF;
    }
}
