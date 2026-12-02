import java.util.ArrayList;
import java.util.List;

/** The player, Deeper (F01). Map rules (walls, enemies) are checked by GameWorld. */
public class Player extends Entity implements Damageable {
    public static final int START_LIVES = 3;
    public static final int MAX_LIVES = 5;
    public static final int MAX_BOMB = 3;
    public static final int MAX_BLAST = 5;
    public static final int MAX_SPEED_LEVEL = 2;
    public static final double BASE_SPEED = 5.0;
    public static final double INVULNERABLE_TIME = 1.5;

    private Direction direction = Direction.DOWN;
    private int lives = START_LIVES;
    private int bombCapacity = 1;
    private int activeBombs;
    private int blastRange = 1;
    private int speedLevel;
    private double speed = BASE_SPEED;
    private boolean invulnerable;
    private double invulnerableTimer;
    private boolean remoteUnlocked;
    private BombType selectedBomb = BombType.NORMAL;
    private final Position spawn;
    private double moveCooldown;
    private final List<RemoteBomb> remoteBombs = new ArrayList<>();

    public Player(Position spawn) {
        super(spawn);
        this.spawn = spawn;
    }

    /** Moves one tile. GameWorld calls this only after checking the target tile. */
    public void move(Direction d) {
        direction = d;
        position = position.translate(d);
        moveCooldown = 1.0 / speed;
    }

    public void face(Direction d) { direction = d; }

    public boolean canMoveNow() { return moveCooldown <= 0; }

    public void tick(double dt) {
        if (moveCooldown > 0) moveCooldown = Math.max(0, moveCooldown - dt);
        if (invulnerable) {
            invulnerableTimer -= dt;
            if (invulnerableTimer <= 0) {
                invulnerable = false;
                invulnerableTimer = 0;
            }
        }
    }

    /** Creates a bomb of the selected type on the player's tile (F02.3.1). */
    public Bomb placeBomb() throws ActionException {
        if (activeBombs >= bombCapacity) {
            throw new ActionException("Bomb capacity is full (" + bombCapacity + ")");
        }
        Bomb bomb = switch (selectedBomb) {
            case NORMAL -> new NormalBomb(position, this);
            case PUMPED -> new PumpedBomb(position, this);
            case REMOTE -> {
                if (!remoteUnlocked) throw new ActionException("Remote Detonator not collected yet");
                RemoteBomb r = new RemoteBomb(position, this);
                remoteBombs.add(r);
                yield r;
            }
        };
        activeBombs++;
        return bomb;
    }

    public void selectBomb(BombType t) throws ActionException {
        if (t == BombType.REMOTE && !remoteUnlocked) {
            throw new ActionException("Remote Detonator not collected yet");
        }
        selectedBomb = t;
    }

    /** Asks every remote bomb of this player to explode (F02.3.3). */
    public void detonate() {
        for (RemoteBomb r : remoteBombs) r.requestDetonation();
        remoteBombs.clear();
    }

    public boolean hasRemoteBombs() { return !remoteBombs.isEmpty(); }

    @Override
    public boolean takeDamage(int amount, Object source) {
        if (invulnerable || lives <= 0 || amount <= 0) return false;
        lives = Math.max(0, lives - amount);
        return lives == 0;
    }

    public void respawn(Position p) {
        position = p;
        direction = Direction.DOWN;
        moveCooldown = 0;
        invulnerable = true;
        invulnerableTimer = INVULNERABLE_TIME;
    }

    public boolean collect(PowerUp p) {
        return p.applyTo(this);
    }

    public boolean increaseBombCapacity() {
        if (bombCapacity >= MAX_BOMB) return false;
        bombCapacity++;
        return true;
    }

    public boolean increaseBlastRange() {
        if (blastRange >= MAX_BLAST) return false;
        blastRange++;
        return true;
    }

    /** +50% of the base speed per level, max +100% (F06.2). */
    public boolean increaseSpeed() {
        if (speedLevel >= MAX_SPEED_LEVEL) return false;
        speedLevel++;
        speed = BASE_SPEED * (1.0 + 0.5 * speedLevel);
        return true;
    }

    public boolean addLife() {
        if (lives >= MAX_LIVES) return false;
        lives++;
        return true;
    }

    public void unlockRemote() { remoteUnlocked = true; }

    public void onBombExploded(Bomb b) {
        activeBombs = Math.max(0, activeBombs - 1);
        if (b instanceof RemoteBomb r) remoteBombs.remove(r);
    }

    public Direction getDirection() { return direction; }
    public int getLives() { return lives; }
    public int getBombCapacity() { return bombCapacity; }
    public int getActiveBombs() { return activeBombs; }
    public int getBlastRange() { return blastRange; }
    public double getSpeed() { return speed; }
    public int getSpeedLevel() { return speedLevel; }
    public boolean isInvulnerable() { return invulnerable; }
    public double getInvulnerableTimer() { return invulnerableTimer; }
    public boolean isRemoteUnlocked() { return remoteUnlocked; }
    public BombType getSelectedBomb() { return selectedBomb; }
    public Position getSpawn() { return spawn; }
    public boolean isAlive() { return lives > 0; }

    @Override
    public char getSymbol() { return 'P'; }
}
