package it.bitrule.stray.common.server;

import lombok.Data;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor @Data
public final class ServerInfo {

    private final @NonNull String name;
    private final @NonNull String group;

    private @NonNull ServerStatus serverStatus = ServerStatus.OFFLINE;

    private long lastHandshakeUpdate = 0L;
    private long lastShutdownUpdate = 0L;
    private long lastUpdate = 0L;
    private long startedAt = 0L;

    private int currentPlayers = 0;
    private int maxSlots = 20;

    private boolean manuallyClosed = false;
    private boolean forceClosed = true;
}