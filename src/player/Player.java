package player;

import bomb.Bomb;
import common.BombType;
import common.Direction;
import common.Position;
import entity.Damageable;
import entity.Entity;
import exception.ActionException;
import powerup.PowerUp;

public class Player extends Entity implements Damageable {
    public static final int START_LIVES = 3;
    public static final int MAX_BOMB = 3;
    public static final int MAX_BLAST = 5;
    public static final int MAX_LIVES = 5;
    public static final double BASE_SPEED = 4.0;
    public static final double MAX_SPEED = BASE_SPEED * 2;
    public static final double INVULNERABLE_DURATION = 1.5;

    private Direction direction;
    private int lives;
    private int bombCapacity;
    private int activeBombs;
    private int blastRange;
    private double speed;
    private boolean invulnerable;
    private boolean remoteUnlocked;
    private BombType selectedBomb;
    private final Position spawn;
    private double invulnerableTimer;
    private double moveCooldown;

    public Player(Position spawn) {
        super(spawn);
        this.spawn = spawn;
        this.direction = Direction.DOWN;
        this.lives = START_LIVES;
        this.bombCapacity = 1;
        this.activeBombs = 0;
        this.blastRange = 1;
        this.speed = BASE_SPEED;
        this.selectedBomb = BombType.NORMAL;
    }

    public void update(double dt) {
        if (moveCooldown > 0) {
            moveCooldown = Math.max(0, moveCooldown - dt);
        }
        if (invulnerable) {
            invulnerableTimer -= dt;
            if (invulnerableTimer <= 0) {
                invulnerable = false;
                invulnerableTimer = 0;
            }
        }
    }

    public boolean canMove() {
        return moveCooldown <= 0;
    }

    public void move(Direction d) {
        direction = d;
        setPosition(position.translate(d));
        moveCooldown = 1.0 / speed;
    }

    public Bomb placeBomb() throws ActionException {
        if (activeBombs >= bombCapacity) {
            throw new ActionException("Kapasitas bomb penuh (" + activeBombs + "/" + bombCapacity + ").");
        }
        Bomb bomb = Bomb.create(selectedBomb, position, this);
        activeBombs++;
        return bomb;
    }

    public void selectBomb(BombType type) throws ActionException {
        if (type == BombType.REMOTE && !remoteUnlocked) {
            throw new ActionException("Remote Bomb belum bisa dipakai. Ambil Remote Detonator dulu.");
        }
        selectedBomb = type;
    }

    public void detonate() throws ActionException {
        if (!remoteUnlocked) {
            throw new ActionException("Kamu belum memiliki Remote Detonator.");
        }
    }

    @Override
    public boolean takeDamage(int amount, Object source) {
        if (invulnerable || lives <= 0 || amount <= 0) {
            return false;
        }
        lives = Math.max(0, lives - amount);
        return true;
    }

    public void respawn(Position p) {
        setPosition(p);
        invulnerable = true;
        invulnerableTimer = INVULNERABLE_DURATION;
        moveCooldown = 0;
    }

    public boolean collect(PowerUp p) {
        return p.applyTo(this);
    }

    public boolean increaseBombCapacity() {
        if (bombCapacity >= MAX_BOMB) {
            return false;
        }
        bombCapacity++;
        return true;
    }

    public boolean increaseBlastRange() {
        if (blastRange >= MAX_BLAST) {
            return false;
        }
        blastRange++;
        return true;
    }

    public boolean increaseSpeed() {
        if (speed >= MAX_SPEED) {
            return false;
        }
        speed = Math.min(MAX_SPEED, speed + BASE_SPEED * 0.5);
        return true;
    }

    public boolean addLife() {
        if (lives >= MAX_LIVES) {
            return false;
        }
        lives++;
        return true;
    }

    public boolean unlockRemote() {
        if (remoteUnlocked) {
            return false;
        }
        remoteUnlocked = true;
        return true;
    }

    public void onBombExploded() {
        activeBombs = Math.max(0, activeBombs - 1);
    }

    public Direction getDirection() {
        return direction;
    }

    public int getLives() {
        return lives;
    }

    public int getBombCapacity() {
        return bombCapacity;
    }

    public int getActiveBombs() {
        return activeBombs;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public double getSpeed() {
        return speed;
    }

    public int getSpeedBonusPercent() {
        return (int) Math.round((speed / BASE_SPEED - 1) * 100);
    }

    public boolean isInvulnerable() {
        return invulnerable;
    }

    public boolean isRemoteUnlocked() {
        return remoteUnlocked;
    }

    public BombType getSelectedBomb() {
        return selectedBomb;
    }

    public Position getSpawn() {
        return spawn;
    }

    @Override
    public char getSymbol() {
        return invulnerable ? 'p' : 'P';
    }
}
