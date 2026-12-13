package ict.minesunshineone.kaleido.enhanced.wire;

import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * Unified 58-effect catalog & localized name resolver across all public + private Kaleidoscope addons
 * (including Nether legacy *_buff keys, WorldLiquor zh_cn legacy override, and smc:* effects).
 */
public final class EnhancedEffectNames {
    public static final Set<String> LEGACY_NETHER_BUFF_KEYS = Set.of("crimson", "ghost", "warped", "star_blessing");

    public static final Set<String> KNOWN_HARMFUL_PATHS = Set.of(
            "heavy_metal_poisoning",
            "mysterious_poison",
            "crazy",
            "explosion"
    );

    public static final Set<String> KNOWN_NEUTRAL_PATHS = Set.of(
            "slightly_tipsy",
            "numb",
            "reverse_gravity"
    );

    public enum ResolutionKind {
        TRANSLATABLE,
        TRANSLATABLE_WITH_FALLBACK,
        LITERAL
    }

    public record NameResolution(ResolutionKind kind, String value, String fallback) {
        public static NameResolution translatable(String key) {
            return new NameResolution(ResolutionKind.TRANSLATABLE, key, "");
        }

        public static NameResolution translatableWithFallback(String key, String fallback) {
            return new NameResolution(ResolutionKind.TRANSLATABLE_WITH_FALLBACK, key, fallback == null ? "" : fallback);
        }

        public static NameResolution literal(String text) {
            return new NameResolution(ResolutionKind.LITERAL, text == null ? "" : text, "");
        }
    }

    private EnhancedEffectNames() { }

    public static NameResolution resolve(String namespace, String path, String serverDisplayName, String language,
                                         Predicate<String> hasKey, UnaryOperator<String> getOrDefault) {
        String key = "effect." + namespace + "." + path.replace('/', '.');
        if ("kaleidoscope_nether".equals(namespace)) {
            if (LEGACY_NETHER_BUFF_KEYS.contains(path) && !hasKey.test(key) && hasKey.test(key + "_buff")) {
                return NameResolution.translatable(key + "_buff");
            }
            if ("tropical_strider".equals(path)) {
                return NameResolution.translatableWithFallback(key, fallbackText(serverDisplayName, "Tropical Strider"));
            }
        }
        if ("effect.kaleidoscope_world_liquor.bonemeal_spreader".equals(key) && "zh_cn".equals(language)
                && (!hasKey.test(key) || "Spring Aura".equals(getOrDefault.apply(key)))) {
            return NameResolution.translatableWithFallback("effect.kaleidoscope_world_liquor.bonemeal_spreader.zh_cn_legacy", "春野之息");
        }
        if ("effect.smc.ohh_ye_ye".equals(key) && !hasKey.test(key)) {
            return NameResolution.literal("zh_cn".equals(language) ? "哦耶耶～" : "Ohh Yeah Yeah~");
        }
        if ("effect.smc.elbow_strike".equals(key) && !hasKey.test(key)) {
            return NameResolution.literal("zh_cn".equals(language) ? "肘击" : "Elbow Strike");
        }
        if (hasKey.test(key)) {
            return NameResolution.translatable(key);
        }
        if (serverDisplayName != null && !serverDisplayName.isEmpty()) {
            if (serverDisplayName.startsWith("effect.")) {
                if (hasKey.test(serverDisplayName)) {
                    return NameResolution.translatable(serverDisplayName);
                }
                return NameResolution.translatableWithFallback(key, humanize(path));
            }
            return NameResolution.literal(serverDisplayName);
        }
        return NameResolution.translatableWithFallback(key, humanize(path));
    }

    public static int guessFallbackCategory(String path) {
        if (KNOWN_HARMFUL_PATHS.contains(path)) {
            return EnhancedWire.CAT_HARMFUL;
        }
        if (KNOWN_NEUTRAL_PATHS.contains(path)) {
            return EnhancedWire.CAT_NEUTRAL;
        }
        return EnhancedWire.CAT_BENEFICIAL;
    }

    public static String aliasNamespace(String namespace) {
        return switch (namespace) {
            case "kaleidoscope_cookery" -> "kaleidoscopecookery";
            case "kaleidoscopecookery" -> "kaleidoscope_cookery";
            default -> null;
        };
    }

    public static boolean isManagedEffectNamespace(String namespace) {
        return namespace != null && (namespace.startsWith("kaleidoscope_")
                || "kaleidoscopecookery".equals(namespace)
                || "smc".equals(namespace));
    }

    public static String fallbackText(String serverDisplayName, String defaultText) {
        return serverDisplayName != null && !serverDisplayName.isEmpty() && !serverDisplayName.startsWith("effect.")
                ? serverDisplayName
                : defaultText;
    }

    public static String humanize(String path) {
        String[] parts = path.replace('/', '_').split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }
}
