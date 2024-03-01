package it.bitrule.stray.common.server;

public enum ServerStatus {
    OFFLINE(),
    MAINTENANCE(),
    ONLINE();

    public static ServerStatus fromOrdinal(int ordinal) {
        for (ServerStatus serverStatus : values()) {
            if (serverStatus.ordinal() == ordinal) return serverStatus;
        }

        throw new IllegalStateException("An invalid ordinal value received " + ordinal);
    }
}