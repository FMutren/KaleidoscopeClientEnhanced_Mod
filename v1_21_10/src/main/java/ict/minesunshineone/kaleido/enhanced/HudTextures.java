package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.HudLookupCache;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/** Client-thread only. Cache positive and negative lookups, not open resources or texture handles. */
public final class HudTextures {
    private static final HudLookupCache<ResourceLocation, Boolean> PRESENT = new HudLookupCache<>(32);
    private static final HudLookupCache<ResourceLocation, ResourceLocation> EFFECTS = new HudLookupCache<>(512);
    private static ResourceManager manager;

    private HudTextures() { }

    public static void invalidate() {
        manager = null;
        PRESENT.clear();
        EFFECTS.clear();
    }

    private static void use(Minecraft mc) {
        ResourceManager current = mc.getResourceManager();
        if (manager != current) {
            invalidate();
            manager = current;
        }
    }

    static boolean present(Minecraft mc, ResourceLocation texture) {
        use(mc);
        return PRESENT.get(texture, HudTextures::exists);
    }

    static ResourceLocation effect(Minecraft mc, ResourceLocation id) {
        use(mc);
        return EFFECTS.get(id, HudTextures::findEffect);
    }

    private static boolean exists(ResourceLocation texture) {
        return manager.getResource(texture).isPresent();
    }

    private static ResourceLocation findEffect(ResourceLocation id) {
        String path = "textures/mob_effect/" + id.getPath() + ".png";
        ResourceLocation primary = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), path);
        if (exists(primary)) return primary;
        String alias = switch (id.getNamespace()) {
            case "kaleidoscope_cookery" -> "kaleidoscopecookery";
            case "kaleidoscopecookery" -> "kaleidoscope_cookery";
            default -> null;
        };
        if (alias == null) return null;
        ResourceLocation alternate = ResourceLocation.fromNamespaceAndPath(alias, path);
        return exists(alternate) ? alternate : null;
    }
}
