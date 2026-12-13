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
        CompoundTag tag = data.copyTag();
        if (!tag.getString("craftengine:id").orElse("").startsWith("kaleidoscope_grilling:")) {
            return null;
        }
        CompoundTag values = tag.getCompound("PublicBukkitValues").orElse(null);
        if (values == null) {
            return null;
        }
        if (values.getByte("kaleidoscope_grilling:eating_alt").orElse((byte) 0) != 1) {
            return null;
        }
        String token = values.getString("kaleidoscope_grilling:eating_token").orElse("");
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
