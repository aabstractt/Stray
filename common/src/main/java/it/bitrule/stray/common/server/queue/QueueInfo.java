package it.bitrule.stray.common.server.queue;

import lombok.Data;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor @Data
public final class QueueInfo {

    private final int position;
    private final int size;
    private final int onlinePlayers;
    private final int maxPlayers;

    private final @NonNull String displayName;
}