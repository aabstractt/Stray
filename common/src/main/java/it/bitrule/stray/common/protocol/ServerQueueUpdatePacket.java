package it.bitrule.stray.common.protocol;

import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

@Getter
public final class ServerQueueUpdatePacket extends CloudPacket {

    private @Nullable String serverName;

    private int currentPlayers;

    public ServerQueueUpdatePacket() {
        super(32);
    }

    @Override
    public void encode(@NonNull CloudByteStream stream) {
        if (this.serverName == null) {
            throw new IllegalStateException("Some fields non valid to encode");
        }

        stream.writeString(this.serverName);
        stream.writeInt(this.currentPlayers);
    }

    @Override
    public void decode(@NonNull CloudByteStream stream) {
        this.serverName = stream.readString();
        this.currentPlayers = stream.readInt();
    }

    public static @NonNull ServerQueueUpdatePacket create(
            @NonNull String serverName,
            int currentPlayers
    ) {
        ServerQueueUpdatePacket packet = new ServerQueueUpdatePacket();

        packet.serverName = serverName;
        packet.currentPlayers = currentPlayers;

        return packet;
    }
}