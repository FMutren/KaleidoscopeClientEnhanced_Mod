package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;

import java.util.UUID;

public final class SkewerClockMarker {
    private SkewerClockMarker() { }

    public static String alternate(CustomData data) {
        if (data == null) {
            return null;
        }
        CompoundTag tag = McCompat.customDataTag(data);
        if (tag == null || !McCompat.getString(tag, "craftengine:id").startsWith("kaleidoscope_grilling:")) {
            return null;
        }
        CompoundTag values = McCompat.getCompound(tag, "PublicBukkitValues");
        if (values == null || McCompat.getByte(values, "kaleidoscope_grilling:eating_alt") != 1) {
            return null;
        }
        String token = McCompat.getString(values, "kaleidoscope_grilling:eating_token");
        if (token.length() != 36) {
            return null;
        }
        try {
            return UUID.fromString(token).toString().equals(token) ? token : null;
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }
}
