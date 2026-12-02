public class RemoteDetonator extends AbstractPowerUp implements AbilityPowerUp {
    public RemoteDetonator(Position position) {
        super(PowerUpType.REMOTE_DETONATOR, position);
    }

    @Override
    public boolean applyTo(Player p) {
        boolean wasLocked = !p.isRemoteUnlocked();
        p.unlockRemote();
        return wasLocked;
    }

    @Override
    public boolean isUnlockedFor(Player p) { return p.isRemoteUnlocked(); }
}
