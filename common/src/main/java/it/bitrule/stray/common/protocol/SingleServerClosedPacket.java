package it.bitrule.stray.common.protocol;

import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

@Getter
public final class SingleServerClosedPacket extends CloudPacket {

    private @Nullable String serverName;
    private boolean serverSide;

    public SingleServerClosedPacket() {
        super(101);
    }

    @Override
    public void encode(@NonNull CloudByteStream stream) {
        if (this.serverName == null) {
            throw new IllegalStateException("Winker cannot encode this packet due to field null");
        }

        stream.writeString(this.serverName);
        stream.writeBoolean(this.serverSide);
    }

    @Override
    public void decode(@NonNull CloudByteStream stream) {
        this.serverName = stream.readString();
        this.serverSide = stream.readBoolean();
    }

    public static @NonNull SingleServerClosedPacket build(@NonNull String serverName, boolean serverSide) {
        SingleServerClosedPacket packet = new SingleServerClosedPacket();

        packet.serverName = serverName;
        packet.serverSide = serverSide;

        return packet;
    }
}