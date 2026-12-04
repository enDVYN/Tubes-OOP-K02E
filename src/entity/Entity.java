package entity;

import common.Position;

public abstract class Entity {
    protected Position position;
    protected boolean active;

    protected Entity(Position position) {
        this.position = position;
        this.active = true;
    }

    public Position getPosition() {
        return position;
    }

    protected void setPosition(Position position) {
        this.position = position;
    }

    public boolean isActive() {
        return active;
    }

    public void deactivate() {
        active = false;
    }

    public abstract char getSymbol();
}
