package it.bitrule.stray.server.utils;

import cn.nukkit.utils.Config;
import it.bitrule.stray.common.utils.LocalConfig;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;

@RequiredArgsConstructor
public final class ServerConfiguration implements LocalConfig {

    private final @NonNull Config config;

    @Override
    public @Nullable String getString(@NonNull String key, @Nullable String def) {
        return this.config.getString(key, def);
    }

    @Override
    public int getInt(@NonNull String key, int def) {
        return this.config.getInt(key, def);
    }

    @Override
    public boolean getBoolean(@NonNull String key, boolean def) {
        return this.config.getBoolean(key, def);
    }
}