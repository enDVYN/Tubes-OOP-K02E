public enum GameState {
    MENU, PLAYING, PAUSED, WIN, LOSE;

    public boolean isOver() {
        return this == WIN || this == LOSE;
    }
}
