package it.bitrule.stray.server;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.network.protocol.RemoveObjectivePacket;
import cn.nukkit.network.protocol.SetDisplayObjectivePacket;
import cn.nukkit.network.protocol.SetScorePacket;
import cn.nukkit.plugin.PluginBase;
import cn.nukkit.scoreboard.data.DisplaySlot;
import cn.nukkit.scoreboard.data.SortOrder;
import cn.nukkit.utils.BossBarColor;
import cn.nukkit.utils.ConfigSection;
import cn.nukkit.utils.DummyBossBar;
import cn.nukkit.utils.TextFormat;
import it.bitrule.stray.common.utils.scheduler.TaskScheduler;
import it.bitrule.stray.server.scoreboard.ScoreboardLine;
import it.bitrule.stray.server.scoreboard.UpdateStatus;
import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;

public final class ScoreboardManager {

    public final static @NonNull String OBJECTIVE_NAME = "Plorex";

    @Getter private final static @NonNull ScoreboardManager instance = new ScoreboardManager();

    /**
     * Scoreboard replacer
     */
    public static @Nullable BiFunction<Player, String, String> replacer = null;

    /**
     * Scoreboard lines of the players
     */
    private final @NonNull Map<String, Set<ScoreboardLine>> scoreboardLines = new ConcurrentHashMap<>();

    /**
     * Default title of the scoreboard
     */
    private @Nullable String title = null;
    /**
     * Default lines of the scoreboard
     */
    private @NonNull Map<String, Object> defaultLines = new HashMap<>();

    public void init(@NonNull PluginBase pluginBase) {
        if (!this.defaultLines.isEmpty()) {
            throw new IllegalStateException("The default lines is already set");
        }

        if (this.title != null) {
            throw new IllegalStateException("The title is already set");
        }

        ConfigSection scoreboardSection = pluginBase.getConfig().getSection("scoreboard");
        if (scoreboardSection == null) {
            throw new IllegalStateException("The scoreboard section is not set");
        }

        this.title = scoreboardSection.getString("title");
        this.defaultLines = scoreboardSection.getSection("lines").getAllMap();
        if (this.defaultLines.isEmpty()) {
            throw new IllegalStateException("The default lines is already set");
        }

        TaskScheduler.getInstance().repeating(
                () -> {
                    if (replacer == null) return;

                    Server.getInstance()
                            .getOnlinePlayers()
                            .values().stream()
                            .filter(Player::isOnline)
                            .forEach(this::update);
                },
                1
        );
    }

    /**
     * Show the scoreboard to the player
     * @param player the player
     */
    public void show(@NonNull Player player) {
        if (this.defaultLines.isEmpty() || this.title == null) {
            throw new IllegalStateException("The default lines or the title is not set");
        }

        if (!player.isOnline()) {
            throw new IllegalStateException("Player is not online");
        }

        if (this.scoreboardLines.containsKey(player.getName().toLowerCase())) {
            throw new IllegalStateException("The player already has a scoreboard");
        }

        int priority = 0;
        Set<ScoreboardLine> lines = new HashSet<>();
        for (Map.Entry<String, Object> entry : this.defaultLines.entrySet()) {
            lines.add(new ScoreboardLine(
                    entry.getKey(),
                    entry.getValue().toString(),
                    priority++
            ));
        }

        this.scoreboardLines.put(player.getName().toLowerCase(), lines);

        player.dataPacket(new SetDisplayObjectivePacket(
                DisplaySlot.SIDEBAR,
                OBJECTIVE_NAME,
                TextFormat.colorize(title),
                "dummy",
                SortOrder.ASCENDING
        ));

        this.update(player);
    }

    /**
     * Update the scoreboard lines of the player
     * @param player the player
     */
    public void update(@NonNull Player player) {
        if (replacer == null) {
            throw new IllegalStateException("The replacer is not set");
        }

        if (!player.isOnline()) return;

        Set<ScoreboardLine> scoreboardLines = this.scoreboardLines.get(player.getName().toLowerCase());
        if (scoreboardLines == null) return;

        List<SetScorePacket.ScoreInfo> entriesRemoved = new ArrayList<>();
        List<SetScorePacket.ScoreInfo> entriesAdded = new ArrayList<>();
        AtomicInteger slotCounter = new AtomicInteger(0);

        scoreboardLines.stream()
                .sorted(Comparator.comparingInt(ScoreboardLine::getPriority))
                .forEach(scoreboardLine -> {
                    int oldSlot = scoreboardLine.getCurrentSlot();
                    String oldText = scoreboardLine.getText();

                    UpdateStatus updateStatus = scoreboardLine.update(
                            scoreboardLine.getIdentifier().startsWith("nothing_") ? "" : replacer.apply(player, scoreboardLine.getIdentifier()),
                            slotCounter.get()
                    );
                    if (updateStatus.equals(UpdateStatus.NON_UPDATED) && scoreboardLine.getText() != null) {
                        slotCounter.incrementAndGet();
                    } else if (updateStatus.equals(UpdateStatus.REMOVED) || oldText != null) {
                        entriesRemoved.add(scoreboardLine.createScoreInfo(oldSlot));
                    }

                    if (updateStatus.nonUpdated()) return;

                    entriesAdded.add(scoreboardLine.createScoreInfo());

                    slotCounter.incrementAndGet();
                });

        if (!entriesRemoved.isEmpty()) {
            player.dataPacket(new SetScorePacket() {{
                this.action = Action.REMOVE;
                this.infos = new ArrayList<>(entriesRemoved);
            }});

            entriesRemoved.clear();
        }

        if (!entriesAdded.isEmpty()) {
            player.dataPacket(new cn.nukkit.network.protocol.SetScorePacket() {{
                this.action = Action.SET;
                this.infos = new ArrayList<>(entriesAdded);
            }});

            entriesAdded.clear();
        }
    }

    public void hide(@NonNull Player player) {
        Set<ScoreboardLine> scoreboardLines = this.scoreboardLines.remove(player.getName().toLowerCase());
        if (scoreboardLines == null) return;

        scoreboardLines.clear();

        player.dataPacket(new RemoveObjectivePacket() {{
            this.objectiveName = OBJECTIVE_NAME;
        }});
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
}