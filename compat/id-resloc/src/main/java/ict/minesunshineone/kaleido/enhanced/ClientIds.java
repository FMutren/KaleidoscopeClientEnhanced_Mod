package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.resources.ResourceLocation;

/** Construct immutable protocol IDs without touching the render-thread texture caches. */
final class ClientIds {
    private ClientIds() { }

    static ResourceLocation of(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
