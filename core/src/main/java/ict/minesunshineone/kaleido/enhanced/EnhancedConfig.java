package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedConfigData;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/** Fabric wrapper around :common's EnhancedConfigData at config/kaleidoscope_client_enhanced.json. */
public final class EnhancedConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("KaleidoscopeClientEnhanced");
    private static volatile EnhancedConfigData instance;

    private EnhancedConfig() { }

    public static EnhancedConfigData get() {
        EnhancedConfigData current = instance;
        if (current != null) {
            return current;
        }
        synchronized (EnhancedConfig.class) {
            if (instance == null) {
                instance = EnhancedConfigData.loadOrCreate(configPath(), LOGGER::warn);
            }
            return instance;
        }
    }

    /** Only publish a complete, valid replacement. File creation belongs to the initial get(). */
    public static synchronized void reload() {
        EnhancedConfigData reloaded = EnhancedConfigData.reloadIfPresent(configPath(), LOGGER::warn);
        if (reloaded != null) {
            instance = reloaded;
        }
    }

    /** F3+T should not trigger lazy initialization. */
    public static synchronized void reloadIfLoaded() {
        if (instance != null) {
            reload();
        }
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(EnhancedConfigData.FILE_NAME);
    }
}
