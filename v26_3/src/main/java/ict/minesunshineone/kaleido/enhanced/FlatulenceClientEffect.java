package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Cookery Flatulence (胀气, ict_kaleidoscope:flatulence_self/v1):
 * Immediate client Shift-key rising-edge upward impulse (vy += 0.75) when not already shifting.
 */
public final class FlatulenceClientEffect {
    private static boolean prevShiftHeld;

    private FlatulenceClientEffect() { }

    public static void tickInput(LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != player || mc.gui.screen() != null) {
            prevShiftHeld = false;
            return;
        }
        boolean shiftDown = mc.options.keyShift.isDown();
        boolean risingEdge = shiftDown && !prevShiftHeld;
        prevShiftHeld = shiftDown;
        if (risingEdge && !player.isShiftKeyDown() && UnifiedTrackedEffect.FLATULENCE_SELF.active(player)) {
            player.addDeltaMovement(new Vec3(0.0, 0.75, 0.0));
        }
    }

    public static void reset() {
        prevShiftHeld = false;
    }
}
