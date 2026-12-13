package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Cookery Flatulence (ict_kaleidoscope:flatulence_self/v1):
 * Immediate client Shift-key rising-edge upward impulse (vy += 0.75) when not already shifting.
 */
public final class FlatulenceClientEffect {
    private static boolean prevShiftHeld;

    private FlatulenceClientEffect() { }

    public static void tickInput(LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != player || McCompat.hasOpenScreen(mc)) {
            prevShiftHeld = false;
            return;
        }
        boolean shiftNow = mc.options.keyShift.isDown();
        boolean risingEdge = shiftNow && !prevShiftHeld;
        prevShiftHeld = shiftNow;
        if (risingEdge && !player.isShiftKeyDown() && UnifiedTrackedEffect.FLATULENCE_SELF.active(player)) {
            player.setDeltaMovement(player.getDeltaMovement().add(new Vec3(0.0, 0.75, 0.0)));
        }
    }

    public static void reset() {
        prevShiftHeld = false;
    }
}
