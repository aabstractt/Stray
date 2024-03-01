package it.bitrule.stray.common.metrics.impl;

import io.prometheus.client.Gauge;
import it.bitrule.stray.common.StrayAPI;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;

public final class CPUMetric extends Metric {

    public CPUMetric() {
        super(Gauge.build()
                .name(prefix("cpu_usage"))
                .help("Server CPU usage")
                .labelNames("server_id", "type")
                .create()
        );
    }

    @Override
    public void doCollect() {
        OperatingSystemMXBean operatingSystemMXBean = ManagementFactory.getOperatingSystemMXBean();
        if (!(operatingSystemMXBean instanceof com.sun.management.OperatingSystemMXBean sunOperatingSystemMXBean)) {
            throw new IllegalStateException("OperatingSystemMXBean is not an instance of com.sun.management.OperatingSystemMXBean");
        }

        String serverName = StrayAPI.getInstance().getServerName();

        this.collector.labels(serverName, "process_cpu_load_ratio").set(sunOperatingSystemMXBean.getProcessCpuLoad());
        this.collector.labels(serverName, "process_cpu_seconds_total").set(sunOperatingSystemMXBean.getProcessCpuTime() / 1E9);
        this.collector.labels(serverName, "process_start_time_seconds").set(ManagementFactory.getRuntimeMXBean().getStartTime() / 1E3);
    }
}