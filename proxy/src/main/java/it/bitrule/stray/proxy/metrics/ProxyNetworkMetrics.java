package it.bitrule.stray.proxy.metrics;

import dev.waterdog.waterdogpe.network.NetworkMetrics;
import io.prometheus.client.Counter;
import io.prometheus.client.Gauge;
import it.bitrule.stray.common.metrics.impl.Metric;
import lombok.NonNull;
import org.cloudburstmc.netty.channel.raknet.config.RakChannelMetrics;
import org.cloudburstmc.protocol.bedrock.PacketDirection;

public final class ProxyNetworkMetrics extends Metric implements RakChannelMetrics, NetworkMetrics {

    private final Counter datagrams = Counter.build()
            .name(prefix("proxy_datagram"))
            .help("Datagrams (Can be In or Out)")
            .labelNames("server_id", "type")
            .register();

    private final Counter ack = Counter.build()
            .name(prefix("proxy_ack"))
            .help("Ack (Can be In or Out)")
            .labelNames("server_id", "type")
            .register();

    private final Counter nack = Counter.build()
            .name(prefix("proxy_nack"))
            .help("NAck (Can be In or Out)")
            .labelNames("server_id", "type")
            .register();

    private final Counter packets = Counter.build()
            .name(prefix("proxy_packets"))
            .help("Packets compressed (Can be In or Out)")
            .labelNames("server_id", "type", "state")
            .register();

    private final Counter bytes = Counter.build()
            .name(prefix("proxy_bytes"))
            .help("Bytes compressed (Can be In or Out)")
            .labelNames("server_id", "type", "state")
            .register();

    private final @NonNull Counter queueTooLarge = Counter.build()
            .name(prefix("proxy_packet_queue_too_large"))
            .help("Packet queue too large")
            .labelNames("server_id")
            .register();

    private final @NonNull String serverName;

    public ProxyNetworkMetrics(@NonNull String serverName) {
        super(Gauge.build()
                .name(prefix("network_monitor"))
                .help("Network monitor")
                .labelNames("server_id", "type")
                .create()
        );

        this.serverName = serverName;
    }

    public void register() {
        super.register();
    }

    @Override
    public void doCollect() {}

    public void packetQueueTooLarge() {
        this.queueTooLarge.labels(this.serverName).inc();
    }

    @Override
    public void compressedBytes(int count, PacketDirection direction) {
        this.bytes.labels(
                this.serverName,
                direction == PacketDirection.CLIENT_BOUND ? "In" : "Out",
                "compressed"
        ).inc(count);
    }

    @Override
    public void decompressedBytes(int count, PacketDirection direction) {
        this.bytes.labels(
                this.serverName,
                direction == PacketDirection.CLIENT_BOUND ? "In" : "Out",
                "decompressed"
        ).inc(count);
    }

    @Override
    public void passedThroughBytes(int count, PacketDirection direction) {
        this.bytes.labels(
                this.serverName,
                direction == PacketDirection.CLIENT_BOUND ? "In" : "Out",
                "passed_through"
        ).inc(count);
    }

    @Override
    public void encodedPackets(int count, PacketDirection direction) {
        this.packets.labels(
                this.serverName,
                direction == PacketDirection.CLIENT_BOUND ? "In" : "Out",
                "encoded"
        ).inc(count);
    }

    @Override
    public void passedThroughPackets(int count, PacketDirection direction) {
        this.packets.labels(
                this.serverName,
                direction == PacketDirection.CLIENT_BOUND ? "In" : "Out",
                "passed_through"
        ).inc(count);
    }

    @Override
    public void droppedBytes(int count) {
        this.bytes.labels(this.serverName, "In", "dropped").inc(count);
    }

    public void bytesIn(int count) {
        this.bytes.labels(this.serverName, "In", "total").inc(count);
    }

    public void bytesOut(int count) {
        this.bytes.labels(this.serverName, "Out", "total").inc(count);
    }

    public void rakDatagramsIn(int count) {
        this.datagrams.labels(this.serverName, "In").inc(count);
    }

    public void rakDatagramsOut(int count) {
        this.datagrams.labels(this.serverName, "Out").inc(count);
    }

    public void rakStaleDatagrams(int count) {
        this.datagrams.labels(this.serverName, "Stale").inc(count);
    }

    public void ackIn(int count) {
        this.ack.labels(this.serverName, "In").inc(count);
    }

    public void ackOut(int count) {
        this.ack.labels(this.serverName, "Out").inc(count);
    }

    public void nackIn(int count) {
        this.nack.labels(this.serverName, "In").inc(count);
    }

    public void nackOut(int count) {
        this.nack.labels(this.serverName, "Out").inc(count);
    }
}