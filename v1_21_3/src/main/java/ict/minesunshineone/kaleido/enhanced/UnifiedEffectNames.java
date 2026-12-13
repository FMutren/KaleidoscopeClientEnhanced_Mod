package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedEffectNames;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

/** Unified localized name resolver across ALL 58 public + private effects (delegates to :common). */
public final class UnifiedEffectNames {
    private UnifiedEffectNames() { }

    public static MutableComponent resolve(ResourceLocation id, String serverDisplayName, String language) {
        Language lang = Language.getInstance();
        EnhancedEffectNames.NameResolution res = EnhancedEffectNames.resolve(
                id.getNamespace(), id.getPath(), serverDisplayName, language, lang::has, lang::getOrDefault);
        return switch (res.kind()) {
            case TRANSLATABLE -> Component.translatable(res.value());
            case TRANSLATABLE_WITH_FALLBACK -> Component.translatableWithFallback(res.value(), res.fallback());
            case LITERAL -> Component.literal(res.value());
        };
    }
}
