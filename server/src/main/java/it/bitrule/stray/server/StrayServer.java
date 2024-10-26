package it.bitrule.stray.server;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.level.Level;
import cn.nukkit.level.Location;
import cn.nukkit.level.Position;
import cn.nukkit.math.Vector3;
import cn.nukkit.plugin.PluginBase;
import cn.nukkit.utils.BossBarColor;
import cn.nukkit.utils.DummyBossBar;
import cn.nukkit.utils.TextFormat;
import com.google.gson.*;
import it.bitrule.miwiklark.common.Miwiklark;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.metrics.MetricsService;
import it.bitrule.stray.common.protocol.ResponseServerUpdatePacket;
import it.bitrule.stray.common.protocol.ServerHandshakePacket;
import it.bitrule.stray.common.protocol.SingleServerClosedPacket;
import it.bitrule.stray.common.registry.MonitorRegistry;
import it.bitrule.stray.common.server.ServerInfo;
import it.bitrule.stray.common.server.ServerStatus;
import it.bitrule.stray.common.server.queue.QueueInfo;
import it.bitrule.stray.common.server.queue.QueueSlot;
import it.bitrule.stray.common.utils.concurrency.ConcurrentObjectCache;
import it.bitrule.stray.common.utils.concurrency.ObjectCache;
import it.bitrule.stray.common.utils.logger.ExceptionLogger;
import it.bitrule.stray.common.utils.scheduler.CancelException;
import it.bitrule.stray.common.utils.scheduler.TaskScheduler;
import it.bitrule.stray.server.command.JoinQueueCommand;
import it.bitrule.stray.server.command.LeaveQueueCommand;
import it.bitrule.stray.server.command.LobbyCommand;
import it.bitrule.stray.server.command.UpCommand;
import it.bitrule.stray.server.listener.EventListener;
import it.bitrule.stray.server.listener.handler.ServerPacketHandler;
import it.bitrule.stray.server.metrics.*;
import it.bitrule.stray.server.player.LocalPlayer;
import it.bitrule.stray.server.utils.ServerConfiguration;
import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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

    private boolean loading = true;

    private final @NonNull List<String> tips = new ArrayList<>();

    @Override
    public void onLoad() {
        this.saveDefaultConfig();

        Miwiklark.GSON = new Gson().newBuilder()
                .registerTypeAdapter(Vector3.class, new Vector3Serializer())
                .registerTypeAdapter(Position.class, new PositionSerializer())
                .registerTypeAdapter(Location.class, new LocationSerializer())
                .create();

        if (!this.getConfig().getBoolean("mongodb.enabled")) return;

        try {
            Miwiklark.authMongo(this.getConfig().getString("mongodb.uri"));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to authenticate to MongoDB", e);
        }
    }

    @Override
    public void onEnable() {
        instance = this;

        Thread.setDefaultUncaughtExceptionHandler(new ExceptionLogger(
                this.getConfig().getString("server.name"),
                this.getConfig().getString("webhook-uri")
        ));

        this.serverName = this.getConfig().getString("server.name");
        this.serverGroup = this.getConfig().getString("server.group");

        this.lastTickUpdate = System.currentTimeMillis();

        this.tips.addAll(this.getConfig().getStringList("tips"));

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

        this.getServer().getScheduler().scheduleDelayedTask(
                this,
                () -> this.loading = false,
                30
        );

        this.getServer().getPluginManager().registerEvents(new EventListener(this.getConfig().getSection("scoreboard.lines").getAllMap()), this);

        this.getServer().getCommandMap().register("joinqueue", new JoinQueueCommand("joinqueue", "Join the queue for a server"));
        this.getServer().getCommandMap().register("leavequeue", new LeaveQueueCommand("leavequeue", "Leave the queue for a server"));
        this.getServer().getCommandMap().register("lobby", new LobbyCommand("lobby", "Connect to a lobby server"));
        this.getServer().getCommandMap().register("up", new UpCommand("up", "Teleport up by a number of blocks"));

        this.getServer().getScheduler().scheduleRepeatingTask(
                () -> {
                    for (Player player : this.getServer().getOnlinePlayers().values()) {
                        if (!player.isOnline()) continue;

                        LocalPlayer localPlayer = this.playerObjectCache.findById(player.getLoginChainData().getXUID()).orElse(null);
                        if (localPlayer == null) continue;

                        QueueSlot queueSlot = localPlayer.getQueueSlot();
                        if (queueSlot == null) continue;

                        ServerInfo serverInfo = MonitorRegistry.getInstance()
                                .getServerInfoObjectCache()
                                .findById(queueSlot.getServerName().toLowerCase())
                                .orElse(null);

                        player.sendMessage(TextFormat.colorize(ServerPacketHandler.wrapMessage(
                                localPlayer.getXuid(),
                                new QueueInfo(
                                        queueSlot.getSlot(),
                                        serverInfo != null ? serverInfo.getQueuedPlayers() : 0,
                                        serverInfo != null ? serverInfo.getCurrentPlayers() : 0,
                                        serverInfo != null ? serverInfo.getMaxSlots() : 0,
                                        ServerInfo.getDisplayName(queueSlot.getServerName(), serverInfo != null ? serverInfo.getServerStatus() : ServerStatus.OFFLINE)
                                )
                        )));
                    }
                },
                40 * 20,
                true
        );

        this.getServer().getScheduler().scheduleRepeatingTask(
                this::publishTip,
                20 * 60 * 2
        );
    }

    public void publishTip() {
        if (this.tips.isEmpty()) {
            this.tips.addAll(this.getConfig().getStringList("tips"));
        }

        Collections.shuffle(this.tips);

        String tip = this.tips.remove(0);
        if (tip == null || tip.isEmpty()) return;

        Server.getInstance().broadcastMessage(TextFormat.colorize(tip));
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

        if (this.loading) {
            this.lastTickUpdate = System.currentTimeMillis();
        }

        if (System.currentTimeMillis() - this.lastTickUpdate >= 10000L) {
            ExceptionLogger.logException(
                    this.serverName,
                    this.getConfig().getString("webhook-uri"),
                    new IllegalStateException("Server timeout after 10 seconds")
            );

            this.pendingShutdown = true;

            Server.getInstance().forceShutdown("Server timeout after 10 seconds");

            throw new CancelException();
        }

        StrayAPI.getPublisherRepository().publish(
                ServerHandshakePacket.create(
                        this.serverName,
                        this.serverGroup,
                        this.getServer().getMaxPlayers(),
                        this.getServer().hasWhitelist() ? ServerStatus.MAINTENANCE : ServerStatus.ONLINE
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
     * Get the bossbar for a player
     * If they don't have a bossbar, create a new one
     * YOU MUST CALL {@link Player#createBossBar(DummyBossBar)} TO SHOW THE BOSSBAR
     *
     * @param player the player
     * @return the bossbar
     */
    public static @NonNull DummyBossBar getBossBar(@NonNull Player player) {
        DummyBossBar dummyBossBar = player.getDummyBossBars().values().stream()
                .filter(bossBar -> TextFormat.clean(bossBar.getText()).contains("Treasure Island"))
                .findFirst()
                .orElse(null);
        if (dummyBossBar == null) {
            dummyBossBar = new DummyBossBar.Builder(player)
                    .text("")
                    .length(100)
                    .color(BossBarColor.YELLOW)
                    .build();
        }

        return dummyBossBar;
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

    public static class Vector3Serializer implements JsonSerializer<Vector3>, JsonDeserializer<Vector3> {

        @Override
        public Vector3 deserialize(JsonElement jsonElement, Type type, JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
            JsonObject jsonObject = jsonElement.getAsJsonObject();
            if (jsonObject == null) return null;

            return new Vector3(
                    jsonObject.get("x").getAsDouble(),
                    jsonObject.get("y").getAsDouble(),
                    jsonObject.get("z").getAsDouble()
            );
        }

        @Override
        public JsonElement serialize(Vector3 vector3, Type type, JsonSerializationContext jsonSerializationContext) {
            JsonObject jsonObject = new JsonObject();

            jsonObject.addProperty("x", vector3.x);
            jsonObject.addProperty("y", vector3.y);
            jsonObject.addProperty("z", vector3.z);

            return jsonObject;
        }
    }

    public static class PositionSerializer implements JsonSerializer<Position>, JsonDeserializer<Position> {

        @Override
        public @Nullable Position deserialize(JsonElement jsonElement, Type type, JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
            JsonObject jsonObject = jsonElement.getAsJsonObject();
            if (jsonObject == null) return null;

            String worldName = jsonObject.get("world").getAsString();
            if (worldName == null || worldName.isEmpty()) return null;

            Level level = Server.getInstance().getLevelByName(worldName);
            if (level == null) {
                throw new JsonIOException("The world " + worldName + " not was found");
            }

            return new Position(
                    jsonObject.get("x").getAsDouble(),
                    jsonObject.get("y").getAsDouble(),
                    jsonObject.get("z").getAsDouble(),
                    level
            );
        }

        @Override
        public JsonElement serialize(Position position, Type type, JsonSerializationContext jsonSerializationContext) {
            JsonObject jsonObject = new JsonObject();

            jsonObject.addProperty("x", position.x);
            jsonObject.addProperty("y", position.y);
            jsonObject.addProperty("z", position.z);
            jsonObject.addProperty("world", position.getLevel().getFolderName());

            return jsonObject;
        }
    }

    public static class LocationSerializer implements JsonSerializer<Location>, JsonDeserializer<Location> {

        @Override
        public @Nullable Location deserialize(JsonElement jsonElement, Type type, JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
            JsonObject jsonObject = jsonElement.getAsJsonObject();
            if (jsonObject == null) return null;

            String worldName = jsonObject.get("world").getAsString();
            if (worldName == null || worldName.isEmpty()) return null;

            Level level = Server.getInstance().getLevelByName(worldName);
            if (level == null) {
                throw new JsonIOException("The world " + worldName + " not was found");
            }

            return new Location(
                    jsonObject.get("x").getAsDouble(),
                    jsonObject.get("y").getAsDouble(),
                    jsonObject.get("z").getAsDouble(),
                    jsonObject.get("yaw").getAsFloat(),
                    jsonObject.get("pitch").getAsFloat(),
                    level
            );
        }

        @Override
        public JsonElement serialize(Location location, Type type, JsonSerializationContext jsonSerializationContext) {
            JsonObject jsonObject = new JsonObject();

            jsonObject.addProperty("x", location.x);
            jsonObject.addProperty("y", location.y);
            jsonObject.addProperty("z", location.z);
            jsonObject.addProperty("yaw", location.yaw);
            jsonObject.addProperty("pitch", location.pitch);
            jsonObject.addProperty("world", location.getLevel().getFolderName());

            return jsonObject;
        }
    }
}