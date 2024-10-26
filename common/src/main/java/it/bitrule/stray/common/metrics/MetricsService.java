package it.bitrule.stray.common.metrics;

import it.bitrule.stray.common.metrics.impl.CPUMetric;
import it.bitrule.stray.common.metrics.impl.MemoryMetric;
import it.bitrule.stray.common.metrics.impl.Metric;
import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class MetricsService {

    @Getter private final static @NonNull MetricsService instance = new MetricsService();

    private @Nullable MetricsServer metricsServer;

    private final @NonNull Set<Metric> metrics = new HashSet<>();

    public void start(@NonNull String address) {
        this.metricsServer = new MetricsServer();

        this.registerMetric(
                new MemoryMetric(),
                new CPUMetric()
        );
        this.metrics.forEach(Metric::register);

        try {
            this.metricsServer.start(new MetricsHandler(), address);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void doCollect() {
        this.metrics.forEach(Metric::doCollect);
    }

    // This method is executed after the collection of the metrics
    public void postCollect() {
        this.metrics.forEach(Metric::postCollect);
    }

    public void stop() {
        if (this.metricsServer == null) return;

        try {
            this.metricsServer.stop();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Register a metric
     * @param metrics The metrics to register
     */
    public void registerMetric(@NonNull Metric... metrics) {
        this.metrics.addAll(Arrays.asList(metrics));
    }
}