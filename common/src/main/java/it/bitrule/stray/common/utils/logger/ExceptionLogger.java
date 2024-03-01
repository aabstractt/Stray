package it.bitrule.stray.common.utils.logger;

import it.bitrule.plorex.common.utils.concurrency.Promise;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import java.awt.*;
import java.io.IOException;
import java.util.Arrays;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public final class ExceptionLogger implements Thread.UncaughtExceptionHandler {

    private final @NonNull String serverName;
    private final @NonNull String uri;

    @Override
    public void uncaughtException(Thread t, Throwable e) {
        logException(this.serverName, this.uri, e);
    }

    public static void logException(@NonNull String serverName, @NonNull String uri, @NonNull Throwable throwable) {
        throwable.printStackTrace(System.out);

        String message = Arrays.stream(throwable.getStackTrace()).map(StackTraceElement::toString).collect(Collectors.joining("\\n"));

        WebhookUtil webhookUtil = new WebhookUtil(uri);
        webhookUtil.setUsername("Error Logger");
        webhookUtil.addEmbed(new WebhookUtil.EmbedObject()
                .setTitle("EXCEPTION on " + serverName + " - " + throwable)
                .setDescription("```java\\n" + message.substring(0, Math.min(message.length(), 400)) + "\\n```")
                .setColor(Color.RED)
        );

        Promise.runAsync(() -> {
            try {
                webhookUtil.execute();
            } catch (IOException ex) {
                throw new RuntimeException(ex);
            }
        });
    }
}