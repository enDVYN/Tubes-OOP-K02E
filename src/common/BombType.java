package common;

public enum BombType {
    NORMAL("Normal"),
    PUMPED("Pumped"),
    REMOTE("Remote");

    private final String displayName;

    BombType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
