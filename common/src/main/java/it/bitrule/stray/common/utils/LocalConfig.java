package it.bitrule.stray.common.utils;

import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

public interface LocalConfig {

    /**
     * Get a string from the configuration
     * @param key the key
     * @return the value
     */
    default @Nullable String getString(@NonNull String key) {
        return this.getString(key, null);
    }

    /**
     * Get a string from the configuration
     * @param key the key
     * @param def the default value
     * @return the value
     */
    @Nullable String getString(@NonNull String key, @Nullable String def);

    /**
     * Get an integer from the configuration
     * @param key the key
     * @param def the default value
     * @return the value
     */
    int getInt(@NonNull String key, int def);

    /**
     * Get a boolean from the configuration
     * @param key the key
     * @param def the default value
     * @return the value
     */
    boolean getBoolean(@NonNull String key, boolean def);
}