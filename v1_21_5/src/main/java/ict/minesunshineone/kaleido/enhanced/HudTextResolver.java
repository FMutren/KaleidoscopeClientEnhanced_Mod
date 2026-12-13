package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EffectStatusLayout;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Resolves wire_protocol_v1 hudText strings (@tr:key|fallback, @tr:key, or plain literal). */
public final class HudTextResolver {
    private HudTextResolver() { }

    public static MutableComponent resolve(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        Language lang = Language.getInstance();
        EffectStatusLayout.HudTextResolution res = EffectStatusLayout.resolveHudText(raw, lang::has);
        return res.translatable() ? Component.translatable(res.value()) : Component.literal(res.value());
    }
}
