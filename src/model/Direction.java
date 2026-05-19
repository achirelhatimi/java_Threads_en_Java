package model;

/**
 * Represents the direction of travel for elevators and floor calls.
 */
public enum Direction {
    UP,
    DOWN,
    NONE;

    @Override
    public String toString() {
        return name();
    }
}
