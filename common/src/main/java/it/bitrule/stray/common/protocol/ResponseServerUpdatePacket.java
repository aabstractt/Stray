package it.bitrule.stray.common.protocol;

import it.bitrule.stray.common.server.ServerStatus;
import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

@Getter
public final class ResponseServerUpdatePacket extends CloudPacket {

    private @Nullable String serverName;
    private @Nullable ServerStatus serverStatus;

    private int currentPlayers;
    private int maxSlots;

    public ResponseServerUpdatePacket() {
        super(RESPONSE_SERVER_UPDATE_PACKET);
    }

    @Override
    public void encode(@NonNull CloudByteStream stream) {
        if (this.serverName == null || this.serverStatus == null) {
            throw new IllegalStateException("Some fields non valid to encode");
        }

        stream.writeString(this.serverName);
        stream.writeInt(this.serverStatus.ordinal());

        stream.writeInt(this.currentPlayers);
        stream.writeInt(this.maxSlots);
    }

    @Override
    public void decode(@NonNull CloudByteStream stream) {
        this.serverName = stream.readString();
        this.serverStatus = ServerStatus.fromOrdinal(stream.readInt());

        this.currentPlayers = stream.readInt();
        this.maxSlots = stream.readInt();
    }

    public static @NonNull ResponseServerUpdatePacket create(
            @NonNull String serverName,
            @NonNull ServerStatus serverStatus,
            int currentPlayers,
            int maxSlots
    ) {
        ResponseServerUpdatePacket packet = new ResponseServerUpdatePacket();

        packet.serverName = serverName;
        packet.serverStatus = serverStatus;

        packet.currentPlayers = currentPlayers;
        packet.maxSlots = maxSlots;

        return packet;
    }
}