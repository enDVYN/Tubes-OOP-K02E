package map;

import common.Position;
import world.GameWorld;

public class ExitTile extends Tile {
    public ExitTile(Position position) {
        super(position);
    }

    @Override
    public void onPlayerEnter(GameWorld world) {
        int remaining = world.remainingEnemies();
        if (remaining > 0) {
            world.showMessage("Pintu keluar terkunci. Kalahkan " + remaining + " musuh lagi.");
        }
    }

    @Override
    public char getSymbol() {
        return 'X';
    }
}
