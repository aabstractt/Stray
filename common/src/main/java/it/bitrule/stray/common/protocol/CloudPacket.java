package it.bitrule.stray.common.protocol;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public abstract class CloudPacket {

    public final static int REQUEST_ACCOUNT_LOAD_PACKET = 0;
    public final static int RESPONSE_ACCOUNT_LOAD_PACKET = 1;
    public final static int RESPONSE_GRANTS_LOAD_PACKET = 2;
    public final static int RESPONSE_PUNISHMENTS_LOAD_PACKET = 3;
    public final static int RESPONSE_SERVER_UPDATE_PACKET = 4;
    public final static int SERVER_HANDSHAKE_PACKET = 5;
    public final static int BROADCAST_MESSAGE_PACKET = 6;
    public final static int RESPONSE_SERVER_QUEUE_AMOUNT_PACKET = 7;
    public final static int REQUEST_SERVER_ADD_QUEUE_PACKET = 8;
    public final static int RESPONSE_SERVER_ADD_QUEUE_PACKET = 9;

    private final @NonNull Integer pid;

    public void encode(@NonNull CloudByteStream stream) {
        throw new IllegalCallerException("This packet cannot be encoded!");
    }

    public void decode(@NonNull CloudByteStream stream) {
        throw new IllegalCallerException("This packet cannot be decoded!");
    }

    public @NonNull Integer pid() {
        return this.pid;
    }
}