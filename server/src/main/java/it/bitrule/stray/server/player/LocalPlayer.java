package it.bitrule.stray.server.player;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.network.protocol.types.DisplaySlot;
import cn.nukkit.network.protocol.types.SortOrder;
import cn.nukkit.utils.TextFormat;
import it.bitrule.stray.common.server.queue.QueueInfo;
import it.bitrule.stray.common.server.queue.QueueSlot;
import it.bitrule.stray.common.utils.concurrency.Promise;
import it.bitrule.stray.server.player.scoreboard.ScoreboardLine;
import it.bitrule.stray.server.player.scoreboard.UpdateStatus;
import it.bitrule.stray.server.player.scoreboard.packets.RemoveObjectivePacket;
import it.bitrule.stray.server.player.scoreboard.packets.SetDisplayObjectivePacket;
import it.bitrule.stray.server.player.scoreboard.packets.SetScorePacket;
import it.bitrule.stray.server.player.scoreboard.packets.entry.ScorePacketEntry;
import lombok.Data;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;

@RequiredArgsConstructor @Data
public final class LocalPlayer {

    public final static @NonNull String OBJECTIVE_NAME = "Plorex";

    /**
     * The XUID of the player
     */
    private final @NonNull String xuid;
    /**
     * The name of the player
     */
    private final @NonNull String name;
    /**
     * The queue slot of the player
     */
    private @Nullable QueueSlot queueSlot;
    /**
     * The queue info promise of the player
     */
    private @Nullable Promise<QueueInfo> queueInfoPromise;

    /**
     * The scoreboard lines of the player
     */
    private @NonNull Set<ScoreboardLine> scoreboardLines = ConcurrentHashMap.newKeySet();

    /**
     * Show the scoreboard to the player
     * And set the default lines
     *
     * @param defaultLines the default lines
     * @param title the title of the scoreboard
     */
    public void show(@NonNull Map<String, Object> defaultLines, @NonNull String title) {
        Player nukkitPlayer = this.toNukkitPlayer();
        if (nukkitPlayer == null || !nukkitPlayer.isOnline()) {
            throw new IllegalStateException("Player is not online");
        }

        int priority = 0;
        for (Map.Entry<String, Object> entry : defaultLines.entrySet()) {
            this.scoreboardLines.add(new ScoreboardLine(
                    entry.getKey(),
                    entry.getValue().toString(),
                    priority++
            ));
        }

        nukkitPlayer.dataPacket(new SetDisplayObjectivePacket() {{
            this.displaySlot = DisplaySlot.SIDEBAR.getSlotName();

            this.objectiveName = OBJECTIVE_NAME;
            this.displayName = TextFormat.colorize(title);

            this.criteriaName = "dummy";

            this.sortOrder = SortOrder.ASCENDING.ordinal();
        }});
    }

    /**
     * Update the scoreboard lines of the player
     * @param replacer the replacer function
     */
    public void update(@NonNull BiFunction<Player, String, String> replacer) {
        Player nukkitPlayer = this.toNukkitPlayer();
        if (nukkitPlayer == null || !nukkitPlayer.isOnline()) return;

        List<ScorePacketEntry> entriesRemoved = new ArrayList<>();
        List<ScorePacketEntry> entriesAdded = new ArrayList<>();
        AtomicInteger slotCounter = new AtomicInteger(0);

        this.scoreboardLines.stream()
                .sorted(Comparator.comparingInt(ScoreboardLine::getPriority))
                .forEach(scoreboardLine -> {
                    int oldSlot = scoreboardLine.getCurrentSlot();
                    String oldText = scoreboardLine.getText();

                    UpdateStatus updateStatus = scoreboardLine.update(
                            scoreboardLine.getIdentifier().startsWith("nothing_") ? "" : replacer.apply(nukkitPlayer, scoreboardLine.getIdentifier()),
                            slotCounter.get()
                    );
                    if (updateStatus.equals(UpdateStatus.NON_UPDATED) && scoreboardLine.getText() != null) {
                        slotCounter.incrementAndGet();
                    } else if (updateStatus.equals(UpdateStatus.REMOVED) || oldText != null) {
                        entriesRemoved.add(scoreboardLine.createPacketEntry(oldSlot));
                    }

                    if (updateStatus.nonUpdated()) return;

                    entriesAdded.add(scoreboardLine.createPacketEntry());

                    slotCounter.incrementAndGet();
                });

        if (!entriesRemoved.isEmpty()) {
            nukkitPlayer.dataPacket(new SetScorePacket() {{
                this.type = SetScorePacket.TYPE_REMOVE;
                this.entries = entriesRemoved.toArray(new ScorePacketEntry[0]);
            }});
        }

        if (!entriesAdded.isEmpty()) {
            nukkitPlayer.dataPacket(new SetScorePacket() {{
                this.type = SetScorePacket.TYPE_CHANGE;
                this.entries = entriesAdded.toArray(new ScorePacketEntry[0]);
            }});
        }

        entriesRemoved.clear();
        entriesAdded.clear();
    }

    public void hide() {
        Player nukkitPlayer = this.toNukkitPlayer();
        if (nukkitPlayer == null || !nukkitPlayer.isOnline()) return;

        this.scoreboardLines.clear();

        nukkitPlayer.dataPacket(new RemoveObjectivePacket() {{
            this.objectiveName = OBJECTIVE_NAME;
        }});
    }

    public @Nullable Player toNukkitPlayer() {
        return Server.getInstance().getPlayerExact(this.name);
    }
}