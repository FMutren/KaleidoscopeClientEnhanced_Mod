package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.resources.Identifier;

/** Construct immutable protocol IDs without touching the render-thread texture caches. */
final class ClientIds {
    private ClientIds() { }

    static Identifier of(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }
}
