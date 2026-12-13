package ict.minesunshineone.kaleido.enhanced.wire;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure Java 21 configuration model & flat JSON persistence for config/kaleidoscope_client_enhanced.json.
 * Zero Minecraft/Fabric/Gson dependencies so :common stays 100% standalone.
 */
public final class EnhancedConfigData {
    public static final String FILE_NAME = "kaleidoscope_client_enhanced.json";

    private static final Pattern ENTRY_PATTERN = Pattern.compile(
            "\"([A-Za-z0-9_]+)\"\\s*:\\s*(true|false|-?[0-9]+(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?)"
    );

    public boolean vanillaTopRightEffectHud = true;
    public boolean inventoryEffectPanelEnabled = true;
    public boolean blockHudEnabled = true;
    public boolean blockHudBottomCounter = true;
    public int blockHudOffsetX = 0;
    public int blockHudOffsetY = 0;
    public float tipsyRollMultiplier = 1.0f;
    public boolean tipsyVignetteEnabled = true;
    public float tipsyVignetteStrength = 1.0f;
    public boolean hotFoodBadgeEnabled = true;
    public boolean ohhYeYeMusicEnabled = true;
    public boolean treasureSenseXrayEnabled = true;

    public EnhancedConfigData() { }

    public void sanitize() {
        if (!Float.isFinite(this.tipsyRollMultiplier) || this.tipsyRollMultiplier < 0.0f) {
            this.tipsyRollMultiplier = 1.0f;
        } else if (this.tipsyRollMultiplier > 3.0f) {
            this.tipsyRollMultiplier = 3.0f;
        }
        if (!Float.isFinite(this.tipsyVignetteStrength) || this.tipsyVignetteStrength < 0.0f) {
            this.tipsyVignetteStrength = 1.0f;
        } else if (this.tipsyVignetteStrength > 2.0f) {
            this.tipsyVignetteStrength = 2.0f;
        }
        this.blockHudOffsetX = Math.clamp(this.blockHudOffsetX, -400, 400);
        this.blockHudOffsetY = Math.clamp(this.blockHudOffsetY, -300, 300);
    }

    public String toJson() {
        StringBuilder sb = new StringBuilder(512);
        sb.append("{\n");
        sb.append("  \"vanillaTopRightEffectHud\": ").append(this.vanillaTopRightEffectHud).append(",\n");
        sb.append("  \"inventoryEffectPanelEnabled\": ").append(this.inventoryEffectPanelEnabled).append(",\n");
        sb.append("  \"blockHudEnabled\": ").append(this.blockHudEnabled).append(",\n");
        sb.append("  \"blockHudBottomCounter\": ").append(this.blockHudBottomCounter).append(",\n");
        sb.append("  \"blockHudOffsetX\": ").append(this.blockHudOffsetX).append(",\n");
        sb.append("  \"blockHudOffsetY\": ").append(this.blockHudOffsetY).append(",\n");
        sb.append("  \"tipsyRollMultiplier\": ").append(formatFloat(this.tipsyRollMultiplier)).append(",\n");
        sb.append("  \"tipsyVignetteEnabled\": ").append(this.tipsyVignetteEnabled).append(",\n");
        sb.append("  \"tipsyVignetteStrength\": ").append(formatFloat(this.tipsyVignetteStrength)).append(",\n");
        sb.append("  \"hotFoodBadgeEnabled\": ").append(this.hotFoodBadgeEnabled).append(",\n");
        sb.append("  \"ohhYeYeMusicEnabled\": ").append(this.ohhYeYeMusicEnabled).append(",\n");
        sb.append("  \"treasureSenseXrayEnabled\": ").append(this.treasureSenseXrayEnabled).append('\n');
        sb.append("}\n");
        return sb.toString();
    }

    private static String formatFloat(float value) {
        return String.format(Locale.ROOT, "%s", value);
    }

    public static EnhancedConfigData fromJson(String json) {
        if (json == null) {
            throw new IllegalArgumentException("null config json");
        }
        String trimmed = json.trim();
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            throw new IllegalArgumentException("config json must be an object");
        }
        Map<String, String> values = new LinkedHashMap<>();
        Matcher matcher = ENTRY_PATTERN.matcher(trimmed);
        while (matcher.find()) {
            values.put(matcher.group(1), matcher.group(2));
        }
        EnhancedConfigData config = new EnhancedConfigData();
        config.vanillaTopRightEffectHud = parseBool(values, "vanillaTopRightEffectHud", config.vanillaTopRightEffectHud);
        config.inventoryEffectPanelEnabled = parseBool(values, "inventoryEffectPanelEnabled", config.inventoryEffectPanelEnabled);
        config.blockHudEnabled = parseBool(values, "blockHudEnabled", config.blockHudEnabled);
        config.blockHudBottomCounter = parseBool(values, "blockHudBottomCounter", config.blockHudBottomCounter);
        config.blockHudOffsetX = parseInt(values, "blockHudOffsetX", config.blockHudOffsetX);
        config.blockHudOffsetY = parseInt(values, "blockHudOffsetY", config.blockHudOffsetY);
        config.tipsyRollMultiplier = parseFloat(values, "tipsyRollMultiplier", config.tipsyRollMultiplier);
        config.tipsyVignetteEnabled = parseBool(values, "tipsyVignetteEnabled", config.tipsyVignetteEnabled);
        config.tipsyVignetteStrength = parseFloat(values, "tipsyVignetteStrength", config.tipsyVignetteStrength);
        config.hotFoodBadgeEnabled = parseBool(values, "hotFoodBadgeEnabled", config.hotFoodBadgeEnabled);
        config.ohhYeYeMusicEnabled = parseBool(values, "ohhYeYeMusicEnabled", config.ohhYeYeMusicEnabled);
        config.treasureSenseXrayEnabled = parseBool(values, "treasureSenseXrayEnabled", config.treasureSenseXrayEnabled);
        config.sanitize();
        return config;
    }

    public static EnhancedConfigData loadOrCreate(Path path, BiConsumer<String, Throwable> warn) {
        EnhancedConfigData config = new EnhancedConfigData();
        if (Files.isRegularFile(path)) {
            try {
                config = fromJson(Files.readString(path, StandardCharsets.UTF_8));
            } catch (Exception error) {
                if (warn != null) {
                    warn.accept("Failed to read " + path + "; using defaults", error);
                }
            }
        }
        config.sanitize();
        config.save(path, warn);
        return config;
    }

    public static EnhancedConfigData reloadIfPresent(Path path, BiConsumer<String, Throwable> warn) {
        if (!Files.isRegularFile(path)) {
            return null;
        }
        try {
            return fromJson(Files.readString(path, StandardCharsets.UTF_8));
        } catch (Exception error) {
            if (warn != null) {
                warn.accept("Failed to reload " + path + "; retaining current options", error);
            }
            return null;
        }
    }

    public void save(Path path, BiConsumer<String, Throwable> warn) {
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, toJson(), StandardCharsets.UTF_8);
        } catch (IOException error) {
            if (warn != null) {
                warn.accept("Failed to write " + path, error);
            }
        }
    }

    private static boolean parseBool(Map<String, String> values, String key, boolean fallback) {
        String raw = values.get(key);
        if ("true".equals(raw)) {
            return true;
        }
        if ("false".equals(raw)) {
            return false;
        }
        return fallback;
    }

    private static int parseInt(Map<String, String> values, String key, int fallback) {
        String raw = values.get(key);
        if (raw == null || "true".equals(raw) || "false".equals(raw)) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static float parseFloat(Map<String, String> values, String key, float fallback) {
        String raw = values.get(key);
        if (raw == null || "true".equals(raw) || "false".equals(raw)) {
            return fallback;
        }
        try {
            return Float.parseFloat(raw);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
