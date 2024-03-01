package it.bitrule.stray.server.player.scoreboard;

import cn.nukkit.utils.TextFormat;
import it.bitrule.stray.server.player.LocalPlayer;
import it.bitrule.stray.server.player.scoreboard.packets.entry.ScorePacketEntry;
import lombok.Data;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import javax.annotation.Nullable;
import java.util.Objects;

@RequiredArgsConstructor @Data
public final class ScoreboardLine {

    /**
     * The identifier of the line
     */
    private final @NonNull String identifier;
    /**
     * The primary text of the line
     */
    private final @NonNull String primaryText;
    /**
     * The priority of the line
     */
    private final int priority;

    /**
     * The current slot of the line
     */
    private int currentSlot = 0;
    /**
     * The old slot of the line
     */
    private int oldSlot = 0;

    /**
     * The text the player is seeing
     */
    private @Nullable String text = null;
    /**
     * The old text the player was seeing
     */
    private @Nullable String oldText = null;

    /**
     * Update the text of the line
     * And give the status of the update
     * If non was update, it will return NON_UPDATED and not going to send any packet
     * If the text was removed, it will return REMOVED and going to send a packet to remove the line
     * If the text was updated, it will return UPDATED and going to send a packet to update the line
     *
     * @param text the new text
     * @param slot the new slot
     * @return the status of the update
     */
    public @NonNull UpdateStatus update(@Nullable String text, int slot) {
        if (this.currentSlot == slot && Objects.equals(this.text, text)) return UpdateStatus.NON_UPDATED;
        if (this.currentSlot != slot && text == null && this.text == null) return UpdateStatus.NON_UPDATED;

        this.oldSlot = this.currentSlot;
        this.currentSlot = slot;

        this.oldText = this.text;
        this.text = text;

        return text != null ? UpdateStatus.UPDATED : UpdateStatus.REMOVED;
    }

    public @NonNull ScorePacketEntry createPacketEntry() {
        return this.createPacketEntry(this.currentSlot);
    }

    public @NonNull ScorePacketEntry createPacketEntry(int targetSlot) {
        return new ScorePacketEntry() {{
            this.scoreboardId = targetSlot;
            this.objectiveName = LocalPlayer.OBJECTIVE_NAME;
            this.score = targetSlot;

            this.type = ScorePacketEntry.TYPE_FAKE_PLAYER;

            this.entityUniqueId = targetSlot;
            this.customName = TextFormat.colorize(ScoreboardLine.this.primaryText + (ScoreboardLine.this.text != null ? ScoreboardLine.this.text : ""));
        }};
    }
}