package it.bitrule.stray.common.metrics;

import io.prometheus.client.CollectorRegistry;
import io.prometheus.client.exporter.common.TextFormat;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.eclipse.jetty.http.HttpStatus;
import org.eclipse.jetty.server.Request;
import org.eclipse.jetty.server.handler.AbstractHandler;

import java.io.IOException;

@RequiredArgsConstructor
public final class MetricsHandler extends AbstractHandler {

    private final @NonNull String path = "/metrics";

    @Override
    public void handle(String target, Request baseRequest, HttpServletRequest httpServletRequest, HttpServletResponse response) throws IOException, ServletException {
        if (!this.path.equals(target)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        MetricsService.getInstance().doCollect();

        response.setStatus(HttpStatus.OK_200);
        response.setContentType(TextFormat.CONTENT_TYPE_004);

        TextFormat.write004(response.getWriter(), CollectorRegistry.defaultRegistry.metricFamilySamples());

        baseRequest.setHandled(true);

        MetricsService.getInstance().postCollect();
    }
}