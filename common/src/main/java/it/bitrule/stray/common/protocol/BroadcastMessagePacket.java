package it.bitrule.stray.common.protocol;

import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@Getter
public final class BroadcastMessagePacket extends CloudPacket {

    private @Nullable String messageKey;
    private final @NonNull List<String> arguments = new ArrayList<>();
    private @Nullable String permission;

    private boolean needPermission;

    public BroadcastMessagePacket() {
        super(BROADCAST_MESSAGE_PACKET);
    }

    @Override
    public void decode(@NonNull CloudByteStream stream) {
        this.messageKey = stream.readString();

        int argumentsCount = stream.readInt();
        if (argumentsCount > 0) {
            for (int i = 0; i < argumentsCount; i++) {
                this.arguments.add(stream.readString());
            }
        }

        this.needPermission = stream.readBoolean();

        if (!this.needPermission) return;

        this.permission = stream.readString();
    }

    @Override
    public void encode(@NonNull CloudByteStream stream) {
        if (this.messageKey == null || this.permission == null) {
            throw new IllegalStateException("Winker cannot encode this packet due to field null");
        }

        stream.writeString(this.messageKey);

        stream.writeInt(this.arguments.size());
        this.arguments.forEach(stream::writeString);

        stream.writeBoolean(this.needPermission);

        if (!this.needPermission) return;

        stream.writeString(this.permission);
    }

    public static @NonNull BroadcastMessagePacket create(@NonNull String message, String[] arguments, @NonNull String permission, boolean needPermission) {
        BroadcastMessagePacket packet = new BroadcastMessagePacket();

        packet.messageKey = message;
        packet.arguments.addAll(List.of(arguments));

        packet.permission = permission;
        packet.needPermission = needPermission;

        return packet;
    }
}