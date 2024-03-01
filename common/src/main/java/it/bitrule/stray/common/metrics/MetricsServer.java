package it.bitrule.stray.common.metrics;

import lombok.Data;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.handler.gzip.GzipHandler;
import org.jetbrains.annotations.Nullable;

import java.net.InetSocketAddress;

@RequiredArgsConstructor @Data
public final class MetricsServer {

    private @Nullable Server server;

    public void start(@NonNull MetricsHandler metricsHandler, @NonNull String address) throws Exception {
        GzipHandler gzipHandler = new GzipHandler();
        gzipHandler.setHandler(metricsHandler);

        String[] addressSplit = address.split(":");
        this.server = new Server(new InetSocketAddress(addressSplit[0], Integer.parseInt(addressSplit[1])));
        this.server.setHandler(gzipHandler);

        this.server.start();
    }

    public void stop() throws Exception {
        if (this.server == null) {
            return;
        }

        this.server.stop();
    }
}