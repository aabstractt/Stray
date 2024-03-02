package it.bitrule.stray.common.protocol;

import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

@Getter
public final class ResponsePlayerStatusPacket extends CloudPacket {

    private @Nullable String xuid;
    private @Nullable String displayName;

    private int position;
    private int size;
    private int onlinePlayers;
    private int maxPlayers;

    private boolean requested = false;

    public ResponsePlayerStatusPacket() {
        super(31);
    }

    @Override
    public void encode(@NonNull CloudByteStream stream) {
        if (this.xuid == null || this.displayName == null) {
            throw new IllegalStateException("PlayerStatusUpdatePacket is not fully initialized!");
        }

        stream.writeString(this.xuid);
        stream.writeString(this.displayName);

        stream.writeInt(this.position);
        stream.writeInt(this.size);
        stream.writeInt(this.onlinePlayers);
        stream.writeInt(this.maxPlayers);

        stream.writeBoolean(this.requested);
    }

    @Override
    public void decode(@NonNull CloudByteStream stream) {
        this.xuid = stream.readString();
        this.displayName = stream.readString();

        this.position = stream.readInt();
        this.size = stream.readInt();
        this.onlinePlayers = stream.readInt();
        this.maxPlayers = stream.readInt();

        this.requested = stream.readBoolean();
    }

    public static @NonNull ResponsePlayerStatusPacket create(
            @NonNull String xuid,
            @NonNull String displayName,
            int position,
            int size,
            int onlinePlayers,
            int maxPlayers,
            boolean requested
    ) {
        ResponsePlayerStatusPacket packet = new ResponsePlayerStatusPacket();
        packet.xuid = xuid;
        packet.displayName = displayName;

        packet.position = position;
        packet.size = size;
        packet.onlinePlayers = onlinePlayers;
        packet.maxPlayers = maxPlayers;

        packet.requested = requested;

        return packet;
    }
}