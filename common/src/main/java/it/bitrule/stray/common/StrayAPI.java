package it.bitrule.stray.common;

import it.bitrule.stray.common.metrics.MetricsService;
import it.bitrule.stray.common.protocol.handler.defaults.MonitorPacketHandler;
import it.bitrule.stray.common.repository.PublisherRepository;
import it.bitrule.stray.common.repository.RedisRepository;
import it.bitrule.stray.common.repository.connection.RedisConnection;
import it.bitrule.stray.common.utils.LocalConfig;
import it.bitrule.stray.common.utils.MinecraftUtils;
import it.bitrule.stray.common.utils.scheduler.TaskScheduler;
import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public final class StrayAPI {

    public final static @NonNull String MONITOR_PREFIX = MinecraftUtils.translateAlternateColorCodes("&7[&eServer Monitor&7]&f");

    public final static @NonNull String SERVER_MONITOR_ADDED = MinecraftUtils.translateAlternateColorCodes(
            MONITOR_PREFIX + "&f Server &e%s&f has been added to the &6%s's&f group"
    );
    public final static @NonNull String SERVER_MONITOR_REMOVED = MinecraftUtils.translateAlternateColorCodes(
            MONITOR_PREFIX + "&f Server &e%s&f has been removed from the &6%s's&f group"
    );

    public final static @NonNull String SERVER_MONITOR_ONLINE = MinecraftUtils.translateAlternateColorCodes(
            MONITOR_PREFIX + "&e %s&f has just came&a online"
    );
    public final static @NonNull String SERVER_MONITOR_WHITELISTED = MinecraftUtils.translateAlternateColorCodes(
            MONITOR_PREFIX + "&e %s&f has just came&6 maintenance"
    );
    public final static @NonNull String SERVER_MONITOR_OFFLINE = MinecraftUtils.translateAlternateColorCodes(
            MONITOR_PREFIX + "&e %s&f has just went&c offline"
    );
    public final static @NonNull String SERVER_MONITOR_TIMEOUT = MinecraftUtils.translateAlternateColorCodes(
            MONITOR_PREFIX + "&e %s&f has just went&c offline&f due to a timeout"
    );

    @Getter private final static @NonNull StrayAPI instance = new StrayAPI();

    private @Nullable RedisConnection redisConnection;

    private @Nullable PublisherRepository publisherRepository;
    private @Nullable RedisRepository redisRepository;

    private @Nullable LocalConfig localConfig;

    /**
     * Post start the PlorexAPI
     * Executed after initialize everything
     * @param localConfig The local configuration
     */
    public void start(@NonNull LocalConfig localConfig) {
        if (this.redisRepository != null || this.redisConnection != null) {
            throw new IllegalStateException("PlorexAPI already started");
        }

        TaskScheduler.getInstance().init();

        this.redisConnection = new RedisConnection(
                Objects.requireNonNull(localConfig.getString("redis.address")),
                localConfig.getString("redis.password"),
                localConfig.getInt("redis.databaseId", 1)
        );
        this.redisConnection.connect();

        this.redisRepository = new RedisRepository(this.redisConnection);

        String channel = localConfig.getString("redis.channel");
        if (channel == null) {
            throw new IllegalStateException("Channel is null");
        }

        this.localConfig = localConfig;

        this.publisherRepository = new PublisherRepository(this.redisRepository, channel);

        this.publisherRepository.addPacketHandler(new MonitorPacketHandler());
        this.publisherRepository.start();

        MetricsService.getInstance().start(Objects.requireNonNull(localConfig.getString("metrics-address")));
    }

    public @NonNull String getServerName() {
        if (this.localConfig == null) {
            throw new IllegalStateException("Local config is null");
        }

        String serverName = this.localConfig.getString("server.name");
        if (serverName == null) {
            throw new IllegalStateException("Server name is null");
        }

        return serverName;
    }

    public @NonNull String getServerGroup() {
        if (this.localConfig == null) {
            throw new IllegalStateException("Local config is null");
        }

        String serverGroup = this.localConfig.getString("server.group");
        if (serverGroup == null) {
            throw new IllegalStateException("Server name is null");
        }

        return serverGroup;
    }

    public void shutdown() {
        MetricsService.getInstance().stop();

        if (this.publisherRepository == null) {
            throw new IllegalStateException("An error occurred while try inject BridgeRepository");
        }

        this.publisherRepository.shutdown();

        if (this.redisConnection == null) {
            throw new IllegalStateException("Connection with Redis never initialized");
        }

        this.redisConnection.shutdown();
    }

    /**
     * Get the Redis repository
     * @return The Redis repository
     */
    public static @NonNull RedisRepository getRedisRepository() {
        if (instance.redisRepository == null) {
            throw new IllegalStateException("Redis repository is null");
        }

        return instance.redisRepository;
    }

    /**
     * Get the Bridge repository
     * @return The Bridge repository
     */
    public static @NonNull PublisherRepository getPublisherRepository() {
        if (instance.publisherRepository == null) {
            throw new IllegalStateException("Bridge repository is null");
        }

        return instance.publisherRepository;
    }
}