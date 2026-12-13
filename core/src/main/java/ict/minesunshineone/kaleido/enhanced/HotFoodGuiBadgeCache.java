package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.IdentityHashMap;

/**
 * Zero-copy, bounded identity cache for Grilling's HotFoodGuiBadge check.
 * Avoids CustomData.copyTag() deep NBT clones on every rendered inventory/hotbar/JEI slot.
 */
public final class HotFoodGuiBadgeCache {
    public static final String BADGE_NAMESPACE = "kaleidoscope_grilling";
    public static final String BADGE_PATH = "textures/gui/hot_food_badge.png";

    private static final String MARKER_KEY = "kaleidoscope_grilling:hot_badge";
    private static final String HEAT_KEY = "kaleidoscope_grilling:hot_until";
    private static final int MAX_ENTRIES = 256;

    // Sentinel values stored in the cache:
    //   0L  -> not hot food
    //   1L  -> permanent hot_badge == 1
    //  >1L  -> hot_until expiry timestamp (epoch ms if > 1e11, otherwise level gameTime)
    private static final IdentityHashMap<CustomData, Long> CACHE = new IdentityHashMap<>(64);

    private HotFoodGuiBadgeCache() { }

    public static void clear() {
        CACHE.clear();
    }

    public static boolean isHot(Minecraft mc, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return false;
        }
        Long cached = CACHE.get(customData);
        long state;
        if (cached != null) {
            state = cached;
        } else {
            state = inspect(customData);
            if (CACHE.size() >= MAX_ENTRIES) {
                CACHE.clear();
            }
            CACHE.put(customData, state);
        }
        if (state == 0L) {
            return false;
        }
        if (state == 1L) {
            return true;
        }
        if (state > 100_000_000_000L) {
            return state > System.currentTimeMillis();
        }
        return mc.level != null && state > mc.level.getGameTime();
    }

    private static long inspect(CustomData customData) {
        CompoundTag tag = McCompat.customDataTag(customData);
        if (tag == null) {
            return 0L;
        }
        CompoundTag pbv = McCompat.getCompound(tag, "PublicBukkitValues");
        if (pbv == null) {
            return 0L;
        }
        if (McCompat.getByte(pbv, MARKER_KEY) == 1) {
            return 1L;
        }
        long hotUntil = McCompat.getLong(pbv, HEAT_KEY);
        return hotUntil > 1L ? hotUntil : 0L;
    }
}
