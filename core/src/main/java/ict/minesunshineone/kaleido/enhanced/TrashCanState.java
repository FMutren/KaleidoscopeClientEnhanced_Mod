package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/** Shared state for Cookery Trash Can seat effect (ict_kaleidoscope:trash_can_seat/v1). */
public final class TrashCanState {
    private static final String PATH = "textures/gui/trash_can_overlay.png";

    private TrashCanState() { }

    public static boolean isSeatedInTrashCan(Entity entity) {
        return entity != null && UnifiedTrackedEffect.TRASH_CAN_SEAT.active(entity);
    }

    public static boolean isLocalFirstPersonSeated() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null
                && mc.options.getCameraType().isFirstPerson()
                && UnifiedTrackedEffect.TRASH_CAN_SEAT.active(mc.player);
    }

    public static Object activeTexture(Minecraft mc) {
        if (!isLocalFirstPersonSeated()) {
            return null;
        }
        if (HudTextures.present(mc, "kaleidoscope_cookery", PATH)) {
            return HudTextures.of("kaleidoscope_cookery", PATH);
        }
        if (HudTextures.present(mc, "kaleidoscopecookery", PATH)) {
            return HudTextures.of("kaleidoscopecookery", PATH);
        }
        return null;
    }
}
