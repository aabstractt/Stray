package it.bitrule.stray.common.protocol;

import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

@Getter
public final class ServerHandshakePacket extends CloudPacket {

    private @Nullable String serverName;
    private @Nullable String serverGroup;

    public ServerHandshakePacket() {
        super(SERVER_HANDSHAKE_PACKET);
    }

    @Override
    public void encode(@NonNull CloudByteStream stream) {
        if (this.serverName == null || this.serverGroup == null) {
            throw new IllegalStateException("Some fields non valid to encode");
        }

        stream.writeString(this.serverName);
        stream.writeString(this.serverGroup);
    }

    @Override
    public void decode(@NonNull CloudByteStream stream) {
        this.serverName = stream.readString();
        this.serverGroup = stream.readString();
    }

    public static @NonNull ServerHandshakePacket create(@NonNull String serverName, @NonNull String serverGroup) {
        ServerHandshakePacket packet = new ServerHandshakePacket();
        packet.serverName = serverName;
        packet.serverGroup = serverGroup;

        return packet;
    }
}