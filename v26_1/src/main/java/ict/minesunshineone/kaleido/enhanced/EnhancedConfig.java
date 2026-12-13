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

    public static synchronized void reload() {
        instance = EnhancedConfigData.loadOrCreate(configPath(), LOGGER::warn);
    }

    /** F3+T: apply edits without rewriting the file or reverting to defaults during a partial write. */
    public static synchronized void reloadIfLoaded() {
        if (instance == null) {
            return;
        }
        EnhancedConfigData reloaded = EnhancedConfigData.reloadIfPresent(configPath(), LOGGER::warn);
        if (reloaded != null) {
            instance = reloaded;
        }
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(EnhancedConfigData.FILE_NAME);
    }
}
