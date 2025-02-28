package it.bitrule.stray.common.utils.scheduler;

import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class TaskScheduler {

    @Getter private final static @NonNull TaskScheduler instance = new TaskScheduler();

    private final Map<Integer, LinkedList<RunnableRepeater>> assignedTasks = new ConcurrentHashMap<>();

    private boolean running = true;

    private int currentTick = 0;
    private @Nullable Thread thread = null;

    public void init() {
        this.thread = new Thread(() -> {
            while (this.running) {
                this.currentTick++;

                this.tick();

                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    if (this.running) {
                        throw new RuntimeException(e);
                    }
                }
            }
        });
        this.thread.start();
    }

    public void shutdown() {
        this.running = false;

        if (this.thread == null) {
            return;
        }

        this.thread.interrupt();
    }

    private void tick() {
        // 2. Run all tasks assigned to current tick
        LinkedList<RunnableRepeater> queued = this.assignedTasks.remove(this.currentTick);
        if (queued == null) {
            return;
        }

        queued.forEach(runnableRepeater -> {
            try {
                runnableRepeater.getRunnable().run();
            } catch (Exception e) {
                if (e instanceof CancelException) {
                    return;
                }

                e.printStackTrace(System.out);
            }

            this.repeating(runnableRepeater.getRunnable(), runnableRepeater.getInterval());
        });
    }

    public void repeating(@NonNull Runnable runnable, int interval) {
        if (this.thread == null || this.thread.isInterrupted()) {
            throw new IllegalStateException("LocalScheduler is not initialized!");
        }

        this.assignedTasks.computeIfAbsent(
                this.currentTick + interval,
                k -> new LinkedList<>()
        ).add(new RunnableRepeater(runnable, interval));
    }
}