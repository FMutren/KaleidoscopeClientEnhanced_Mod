package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedEffectNames;
import ict.minesunshineone.kaleido.enhanced.wire.HudLookupCache;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.InputStream;
import java.util.Optional;

/** Client-thread only. Caches positive/negative resource probes and PNG dimensions cleanly across reloads. */
public final class HudTextures {
    public record Dimensions(int width, int height) { }

    private static final HudLookupCache<ResourceLocation, Boolean> PRESENT = new HudLookupCache<>(64);
    private static final HudLookupCache<ResourceLocation, ResourceLocation> EFFECTS = new HudLookupCache<>(512);
    private static final HudLookupCache<ResourceLocation, Dimensions> SIZES = new HudLookupCache<>(32);
    private static ResourceManager manager;

    private HudTextures() { }

    public static void invalidate() {
        manager = null;
        PRESENT.clear();
        EFFECTS.clear();
        SIZES.clear();
    }

    private static void use(Minecraft mc) {
        ResourceManager current = mc.getResourceManager();
        if (manager != current) {
            invalidate();
            manager = current;
        }
    }

    public static boolean present(Minecraft mc, ResourceLocation texture) {
        use(mc);
        return Boolean.TRUE.equals(PRESENT.get(texture, HudTextures::exists));
    }

    public static ResourceLocation effect(Minecraft mc, ResourceLocation id) {
        use(mc);
        return EFFECTS.get(id, HudTextures::findEffect);
    }

    public static Dimensions dimensions(Minecraft mc, ResourceLocation texture) {
        use(mc);
        return SIZES.get(texture, HudTextures::readDimensions);
    }

    private static boolean exists(ResourceLocation texture) {
        return manager.getResource(texture).isPresent();
    }

    private static Dimensions readDimensions(ResourceLocation texture) {
        Optional<Resource> res = manager.getResource(texture);
        if (res.isEmpty()) {
            return null;
        }
        try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
            return new Dimensions(img.getWidth(), img.getHeight());
        } catch (Exception ignored) {
            return null;
        }
    }

    private static ResourceLocation findEffect(ResourceLocation id) {
        String path = "textures/mob_effect/" + id.getPath() + ".png";
        ResourceLocation primary = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), path);
        if (exists(primary)) {
            return primary;
        }
        String alias = EnhancedEffectNames.aliasNamespace(id.getNamespace());
        if (alias == null) {
            return null;
        }
        ResourceLocation alternate = ResourceLocation.fromNamespaceAndPath(alias, path);
        return exists(alternate) ? alternate : null;
    }
}
