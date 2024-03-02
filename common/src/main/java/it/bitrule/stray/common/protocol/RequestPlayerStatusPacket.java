package it.bitrule.stray.common.protocol;

import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

@Getter
public final class RequestPlayerStatusPacket extends CloudPacket {

    private @Nullable String xuid;
    private @Nullable String name;
    private @Nullable String serverName;
    private @Nullable String proxyName;

    private long sinceJoined;
    private int priority;

    public RequestPlayerStatusPacket() {
        super(30);
    }

    @Override
    public void encode(@NonNull CloudByteStream stream) {
        if (this.xuid == null || this.name == null || this.serverName == null || this.proxyName == null) {
            throw new IllegalStateException("PlayerStatusUpdatePacket is not fully initialized!");
        }

        stream.writeString(this.xuid);
        stream.writeString(this.name);
        stream.writeString(this.serverName);
        stream.writeString(this.proxyName);

        stream.writeLong(this.sinceJoined);
        stream.writeInt(this.priority);
    }

    @Override
    public void decode(@NonNull CloudByteStream stream) {
        this.xuid = stream.readString();
        this.name = stream.readString();
        this.serverName = stream.readString();
        this.proxyName = stream.readString();

        this.sinceJoined = stream.readLong();
        this.priority = stream.readInt();
    }

    public static @NonNull RequestPlayerStatusPacket create(
            @NonNull String xuid,
            @NonNull String name,
            @NonNull String serverName,
            @NonNull String proxyName,
            long sinceJoined,
            int priority
    ) {
        RequestPlayerStatusPacket packet = new RequestPlayerStatusPacket();
        packet.xuid = xuid;
        packet.name = name;
        packet.serverName = serverName;
        packet.proxyName = proxyName;
        packet.sinceJoined = sinceJoined;
        packet.priority = priority;

        return packet;
    }
}