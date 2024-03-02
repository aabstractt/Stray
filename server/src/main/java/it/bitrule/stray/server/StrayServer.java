package it.bitrule.stray.server;

import cn.nukkit.Player;
import cn.nukkit.plugin.PluginBase;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.metrics.MetricsService;
import it.bitrule.stray.common.protocol.ResponseServerUpdatePacket;
import it.bitrule.stray.common.protocol.ServerHandshakePacket;
import it.bitrule.stray.common.protocol.SingleServerClosedPacket;
import it.bitrule.stray.common.registry.MonitorRegistry;
import it.bitrule.stray.common.server.ServerInfo;
import it.bitrule.stray.common.server.ServerStatus;
import it.bitrule.stray.common.utils.concurrency.ConcurrentObjectCache;
import it.bitrule.stray.common.utils.concurrency.ObjectCache;
import it.bitrule.stray.common.utils.logger.ExceptionLogger;
import it.bitrule.stray.common.utils.scheduler.CancelException;
import it.bitrule.stray.common.utils.scheduler.TaskScheduler;
import it.bitrule.stray.server.command.JoinQueueCommand;
import it.bitrule.stray.server.command.LeaveQueueCommand;
import it.bitrule.stray.server.listener.EventListener;
import it.bitrule.stray.server.listener.handler.ServerPacketHandler;
import it.bitrule.stray.server.metrics.*;
import it.bitrule.stray.server.player.LocalPlayer;
import it.bitrule.stray.server.utils.ServerConfiguration;
import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Consumer;

@Getter
public final class StrayServer extends PluginBase {

    private static @Nullable StrayServer instance;

    public static @NonNull StrayServer getInstance() {
        if (instance == null) {
            throw new IllegalStateException("Instance not initialized");
        }

        return instance;
    }

    /**
     * Local player object cache
     */
    private final @NonNull ObjectCache<String, LocalPlayer> playerObjectCache = new ConcurrentObjectCache<>();

    /**
     * Server name
     */
    private @Nullable String serverName;
    /**
     * Server group
     */
    private @Nullable String serverGroup;

    /**
     * Last players count
     */
    private int lastPlayersCount = -1;
    /**
     * Last tick update
     */
    private long lastTickUpdate = -1L;
    /**
     * Whitelisted status
     */
    private boolean whitelisted = false;

    /**
     * Pending shutdown
     */
    private boolean pendingShutdown = false;

    @Override
    public void onEnable() {
        instance = this;

        this.saveDefaultConfig();

        Thread.setDefaultUncaughtExceptionHandler(new ExceptionLogger(
                this.getConfig().getString("server.name"),
                this.getConfig().getString("webhook-uri")
        ));

        this.serverName = this.getConfig().getString("server.name");
        this.serverGroup = this.getConfig().getString("server.group");

        this.lastTickUpdate = System.currentTimeMillis();

        this.getServer().getScheduler().scheduleRepeatingTask(
                () -> this.lastTickUpdate = System.currentTimeMillis(),
                20
        );

        MetricsService.getInstance().registerMetric(
                new PlayersOnlineTotal(),
                new ServerLoadMetrics(),
                new TicksPerSecondMetrics(),
                new TotalChunksMetrics(),
                new TotalEntitiesMetrics()
        );

        StrayAPI.getInstance().start(new ServerConfiguration(this.getConfig()));
        StrayAPI.getPublisherRepository().addPacketHandler(new ServerPacketHandler());

        MonitorRegistry.getInstance().load(this::onServerStatusChange);

        TaskScheduler.getInstance().repeating(
                this::tickHandshake,
                10
        );

        this.getServer().getPluginManager().registerEvents(new EventListener(this.getConfig().getSection("scoreboard.lines").getAllMap()), this);

        this.getServer().getCommandMap().register("joinqueue", new JoinQueueCommand("joinqueue", "Join the queue for a server"));
        this.getServer().getCommandMap().register("leavequeue", new LeaveQueueCommand("leavequeue", "Leave the queue for a server"));
    }

    public void onDisable() {
        if (!this.pendingShutdown && this.serverName != null) {
            StrayAPI.getPublisherRepository().publish(
                    SingleServerClosedPacket.build(
                            this.serverName,
                            true
                    ),
                    false
            );
        }

        StrayAPI.getInstance().shutdown();
        TaskScheduler.getInstance().shutdown();
    }

    private void tickHandshake() {
        if (this.serverName == null || this.serverGroup == null) {
            throw new IllegalStateException("Server handshake not initialized");
        }

        if (System.currentTimeMillis() - this.lastTickUpdate >= 5000) {
            ExceptionLogger.logException(
                    this.serverName,
                    this.getConfig().getString("webhook-uri"),
                    new IllegalStateException("Server timeout after 10 seconds")
            );

            this.pendingShutdown = true;

            throw new CancelException();
        }

        StrayAPI.getPublisherRepository().publish(
                ServerHandshakePacket.create(
                        this.serverName,
                        this.serverGroup
                ),
                true
        );

        int currentPlayers = this.getServer().getOnlinePlayersCount();
        boolean whitelisted = this.getServer().hasWhitelist();

        if (currentPlayers == this.lastPlayersCount && this.whitelisted == whitelisted) return;

        this.getServer().getLogger().info("[" + this.serverName + " - Handshake] Sending an UPDATE due to players online is now " + currentPlayers + " from " + this.lastPlayersCount);

        this.lastPlayersCount = currentPlayers;
        this.whitelisted = whitelisted;

        StrayAPI.getPublisherRepository().publish(
                ResponseServerUpdatePacket.create(
                        Objects.requireNonNull(this.serverName),
                        whitelisted ? ServerStatus.MAINTENANCE : ServerStatus.ONLINE,
                        currentPlayers,
                        this.getServer().getMaxPlayers()
                ),
                true
        );
    }

    /**
     * Called when a server status change is detected
     * @param serverInfo the server info
     * @param newServerStatus the new server status
     */
    private void onServerStatusChange(@NonNull ServerInfo serverInfo, @NonNull ServerStatus newServerStatus) {
        if (serverInfo.getServerStatus().equals(newServerStatus)) return;

        Consumer<String> broadcast = message -> {
            this.getLogger().info(message);

            for (Player player : this.getServer().getOnlinePlayers().values()) {
                if (!player.hasPermission("stray.monitor.notify")) continue;

                player.sendMessage(message);
            }
        };

        boolean timeout = serverInfo.isForceClosed() && newServerStatus.equals(ServerStatus.OFFLINE);

        broadcast.accept(String.format(
                switch (newServerStatus) {
                    case ONLINE -> StrayAPI.SERVER_MONITOR_ONLINE;
                    case MAINTENANCE -> StrayAPI.SERVER_MONITOR_WHITELISTED;
                    case OFFLINE -> timeout ? StrayAPI.SERVER_MONITOR_TIMEOUT : StrayAPI.SERVER_MONITOR_OFFLINE;
                },
                serverInfo.getName()
        ));
        if (serverInfo.getServerStatus().equals(ServerStatus.ONLINE) && newServerStatus.equals(ServerStatus.MAINTENANCE)) return;

        broadcast.accept(String.format(
                switch (newServerStatus) {
                    case ONLINE, MAINTENANCE -> StrayAPI.SERVER_MONITOR_ADDED;
                    case OFFLINE -> StrayAPI.SERVER_MONITOR_REMOVED;
                },
                serverInfo.getName(),
                serverInfo.getGroup()
        ));
    }
}