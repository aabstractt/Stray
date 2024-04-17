package it.bitrule.stray.common.repository;

import it.bitrule.stray.common.protocol.*;
import it.bitrule.stray.common.protocol.handler.InboundHandler;
import it.bitrule.stray.common.protocol.handler.OutboundHandler;
import it.bitrule.stray.common.utils.concurrency.Promise;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;
import redis.clients.jedis.BinaryJedisPubSub;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;

@RequiredArgsConstructor
public final class PublisherRepository {

    private final @NonNull Map<UUID, Promise<CloudPacket>> conversationMap = new HashMap<>();
    private final @NonNull Map<Integer, Class<? extends CloudPacket>> packetPool = new HashMap<>();
    private final @NonNull Set<Object> packetHandlers = new HashSet<>();

    private final @NonNull RedisRepository redisRepository;
    private final @NonNull String channelName;

    private @Nullable Subscription jedisPubSub = null;
    private @Nullable Thread thread = null;

    public void start() {
        this.thread = new Thread(() -> this.redisRepository.runCommand(jedis -> jedis.subscribe(this.jedisPubSub = new Subscription(), this.channelName.getBytes(StandardCharsets.UTF_8))));
        this.thread.start();

        this.registerPacket(
                new ResponseServerUpdatePacket(),
                new SingleServerClosedPacket(),
                new ServerHandshakePacket(),
                new RequestPlayerStatusPacket(),
                new ResponsePlayerStatusPacket(),
                new ServerQueueUpdatePacket()
        );
    }

    /**
     * Publish a packet to the channel
     * @param packet the packet to publish
     * @param async if the publishing should be async
     */
    public void publish(@NonNull CloudPacket packet, boolean async) {
        try {
            this.handleOutboundPacket(packet);
        } catch (InvocationTargetException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        CloudByteStream stream = new CloudByteStream(ByteBuffer.allocate(10000));

        stream.writeInt(packet.pid());
        packet.encode(stream);

        Runnable runnable = () -> this.redisRepository.runCommand(jedis -> jedis.publish(this.channelName.getBytes(StandardCharsets.UTF_8), stream.toArray()));

        if (async) {
            Promise.runAsync(runnable);
        } else {
            runnable.run();
        }
    }

    /**
     * Supply a packet to the channel
     * @param packet the packet to supply
     * @param async if the supplying should be async
     * @return the promise of the packet
     * @param <T> the type of the packet
     */
    public @NonNull <T extends CloudPacket> Promise<T> supplyPublish(@NonNull CloudPacket packet, boolean async) {
        CloudByteStream stream = new CloudByteStream(ByteBuffer.allocate(10000));

        stream.writeInt(packet.pid());
        packet.encode(stream);

        UUID conversationId = UUID.randomUUID();
        stream.writeString(conversationId.toString());

        Runnable runnable = () -> this.redisRepository.runCommand(jedis -> jedis.publish(this.channelName.getBytes(StandardCharsets.UTF_8), stream.toArray()));

        if (async) {
            Promise.runAsync(runnable);
        } else {
            runnable.run();
        }

        Promise<CloudPacket> promise = new Promise<>();
        this.conversationMap.put(conversationId, promise);

        return (Promise<T>) promise;
    }

    public void registerPacket(@NonNull CloudPacket... packets) {
        for (CloudPacket packet : packets) {
            this.packetPool.put(packet.pid(), packet.getClass());
        }
    }

    /**
     * Add a packet handler to the repository
     * @param handler the handler to add
     */
    public void addPacketHandler(@NonNull Object handler) {
        this.packetHandlers.add(handler);
    }

    private void handleInboundPacket(@NonNull CloudPacket packet) throws InvocationTargetException, IllegalAccessException {
        for (Object object : this.packetHandlers) {
            for (Method method : object.getClass().getMethods()) {
                if (method.getAnnotation(InboundHandler.class) == null) continue;

                Class<?>[] parameters = method.getParameterTypes();
                if (parameters.length != 1 || !parameters[0].isAssignableFrom(packet.getClass())) continue;

                method.invoke(object, packet);
            }
        }
    }

    private void handleOutboundPacket(@NonNull CloudPacket packet) throws InvocationTargetException, IllegalAccessException {
        for (Object object : this.packetHandlers) {
            for (Method method : object.getClass().getMethods()) {
                if (method.getAnnotation(OutboundHandler.class) == null) continue;

                Class<?>[] parameters = method.getParameterTypes();
                if (parameters.length != 1 || !parameters[0].isAssignableFrom(packet.getClass())) continue;

                method.invoke(object, packet);
            }
        }
    }

    public void shutdown() {
        if (this.thread != null) {
            this.thread.interrupt();
        }

        if (this.jedisPubSub != null) {
            this.jedisPubSub.unsubscribe();
        }
    }

    protected class Subscription extends BinaryJedisPubSub {

        @Override @SuppressWarnings("deprecation")
        public void onMessage(byte[] channel, byte[] message) {
            CloudByteStream stream = new CloudByteStream(ByteBuffer.wrap(message));

            Class<? extends CloudPacket> clazz = packetPool.get(stream.readInt());
            if (clazz == null) return;

            try {
                CloudPacket packet = clazz.newInstance();
                packet.decode(stream);

                handleInboundPacket(packet);

//                if (stream.remaining() == 0) return;
//
//                Promise<CloudPacket> promise = conversationMap.remove(UUID.fromString(stream.readString()));
//                if (promise == null) {
//                    throw new NullPointerException("No promise found for the conversation id");
//                }
//
//                promise.complete(packet);
            } catch (Exception e) {
                System.out.println("Unhandled packet " + clazz.getSimpleName() + " due to an exception:");

                e.printStackTrace(System.out);
            }
        }
    }
}