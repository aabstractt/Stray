package it.bitrule.stray.common.protocol;

import it.bitrule.stray.common.server.ServerStatus;
import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

@Getter
public final class ServerHandshakePacket extends CloudPacket {

    private @Nullable String serverName;
    private @Nullable String serverGroup;

    private int maxPlayers;

    private @Nullable ServerStatus serverStatus;

    public ServerHandshakePacket() {
        super(SERVER_HANDSHAKE_PACKET);
    }

    @Override
    public void encode(@NonNull CloudByteStream stream) {
        if (this.serverName == null || this.serverGroup == null || this.serverStatus == null) {
            throw new IllegalStateException("Some fields non valid to encode");
        }

        stream.writeString(this.serverName);
        stream.writeString(this.serverGroup);

        stream.writeInt(this.maxPlayers);

        stream.writeString(this.serverStatus.name());
    }

    @Override
    public void decode(@NonNull CloudByteStream stream) {
        this.serverName = stream.readString();
        this.serverGroup = stream.readString();

        this.maxPlayers = stream.readInt();

        this.serverStatus = ServerStatus.valueOf(stream.readString());
    }

    public static @NonNull ServerHandshakePacket create(
            @NonNull String serverName,
            @NonNull String serverGroup,
            int maxPlayers,
            @NonNull ServerStatus serverStatus
    ) {
        ServerHandshakePacket packet = new ServerHandshakePacket();
        packet.serverName = serverName;
        packet.serverGroup = serverGroup;

        packet.maxPlayers = maxPlayers;

        packet.serverStatus = serverStatus;

        return packet;
    }
}