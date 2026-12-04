package map;

import common.Position;
import world.GameWorld;

public class SwitchTile extends Tile {
    public SwitchTile(Position position) {
        super(position);
    }

    @Override
    public void onPlayerEnter(GameWorld world) {
        GameMap map = world.getCurrentMap();
        map.getSecurity().onSwitchActivated(map);
        world.showMessage("Switch aktif! Gate terbuka dan Laser Trap mati selama 6 detik.");
    }

    @Override
    public char getSymbol() {
        return 'S';
    }
}
