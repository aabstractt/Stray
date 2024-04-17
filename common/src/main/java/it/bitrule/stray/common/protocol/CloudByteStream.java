package it.bitrule.stray.common.protocol;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

@RequiredArgsConstructor
public final class CloudByteStream {

    private final @NonNull ByteBuffer stream;

    public void writeInt(int value) {
        this.stream.putInt(value);
    }

    public int readInt() {
        return this.stream.getInt();
    }

    public void writeLong(long value) {
        this.stream.putLong(value);
    }

    public long readLong() {
        return this.stream.getLong();
    }

    public void writeString(@NonNull String value) {
        this.stream.putInt(value.length());
        this.stream.put(value.getBytes(StandardCharsets.UTF_8));
    }

    public void writeStringNullable(@Nullable String value) {
        this.writeBoolean(value != null);

        if (value == null) {
            return;
        }

        this.writeString(value);
    }

    public @NonNull String readString() {
        int length = this.stream.getInt();
        final byte[] chars = new byte[length];

        for (int i = 0; i < length; ++i) {
            chars[i] = this.stream.get();
        }

        return new String(chars);
    }

    public @Nullable String readStringNullable() {
        return this.readBoolean() ? this.readString() : null;
    }

    public void writeBoolean(boolean value) {
        this.stream.putInt(value ? 1 : 0);
    }

    public boolean readBoolean() {
        return this.stream.getInt() == 1;
    }

    public int remaining() {
        return this.stream.remaining();
    }

    public byte[] toArray() {
        return this.stream.array();
    }
}