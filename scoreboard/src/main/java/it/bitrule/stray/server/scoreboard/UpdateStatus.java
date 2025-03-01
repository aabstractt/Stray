package it.bitrule.stray.server.scoreboard;

public enum UpdateStatus {
    UPDATED, NON_UPDATED, REMOVED;

    public boolean nonUpdated() {
        return !this.equals(UPDATED);
    }
}