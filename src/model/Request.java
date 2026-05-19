package model;

import java.util.Objects;

/**
 * An immutable representation of a movement request in the elevator system.
 * Demonstrates the principle of encapsulation and data integrity.
 */
public final class Request {
    private final int sourceFloor;
    private final int destinationFloor;
    private final Direction direction;
    private final long timestamp;

    /**
     * Creates a new Request.
     * @param sourceFloor The floor from which the call is made.
     * @param destinationFloor The target floor.
     */
    public Request(int sourceFloor, int destinationFloor) {
        if (sourceFloor == destinationFloor) {
            throw new IllegalArgumentException("Source and destination floors cannot be the same.");
        }
        this.sourceFloor = sourceFloor;
        this.destinationFloor = destinationFloor;
        this.direction = destinationFloor > sourceFloor ? Direction.UP : Direction.DOWN;
        this.timestamp = System.currentTimeMillis();
    }

    public int getSourceFloor() {
        return sourceFloor;
    }

    public int getDestinationFloor() {
        return destinationFloor;
    }

    public Direction getDirection() {
        return direction;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Request request = (Request) o;
        return sourceFloor == request.sourceFloor && 
               destinationFloor == request.destinationFloor && 
               direction == request.direction;
    }

    @Override
    public int hashCode() {
        return Objects.hash(sourceFloor, destinationFloor, direction);
    }

    @Override
    public String toString() {
        return String.format("Request[Floor %d -> Floor %d (%s)]", sourceFloor, destinationFloor, direction);
    }
}
