package model;

/**
 * Represents the current operational state of an elevator.
 */
public enum ElevatorState {
    IDLE,
    MOVING,
    DOORS_OPENING,
    DOORS_OPEN,
    DOORS_CLOSING;

    @Override
    public String toString() {
        switch (this) {
            case IDLE: return "Resting";
            case MOVING: return "Moving";
            case DOORS_OPENING: return "Opening Doors";
            case DOORS_OPEN: return "Doors Open";
            case DOORS_CLOSING: return "Closing Doors";
            default: return name();
        }
    }
}
