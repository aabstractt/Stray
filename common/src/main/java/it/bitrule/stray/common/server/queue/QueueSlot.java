package it.bitrule.stray.common.server.queue;

import lombok.Data;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

@RequiredArgsConstructor @Data @ToString
public final class QueueSlot {

    private final @NonNull String xuid;
    private final @NonNull String name;
    private final @NonNull String serverName;

    private final long sinceJoined;
    private final int priority;

    private int slot = -2;
}