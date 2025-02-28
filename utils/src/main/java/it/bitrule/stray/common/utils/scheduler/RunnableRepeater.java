package it.bitrule.stray.common.utils.scheduler;

import lombok.Data;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor @Data
public final class RunnableRepeater {

    private final Runnable runnable;
    private final int interval;
}