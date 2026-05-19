package model;

/**
 * Abstract class representing a passenger in the elevator simulation.
 * Demonstrates the OOP principles of Abstraction, Encapsulation, and Inheritance.
 */
public abstract class Passenger {
    private final String id;
    private final int spawnFloor;
    private final int destFloor;
    private final long requestTime;
    private long boardingTime;
    private long exitTime;

    /**
     * Constructs a Passenger.
     * @param id The unique identifier for this passenger.
     * @param spawnFloor The floor where the passenger spawns and waits.
     * @param destFloor The destination floor.
     */
    public Passenger(String id, int spawnFloor, int destFloor) {
        this.id = id;
        this.spawnFloor = spawnFloor;
        this.destFloor = destFloor;
        this.requestTime = System.currentTimeMillis();
        this.boardingTime = -1;
        this.exitTime = -1;
    }

    public String getId() {
        return id;
    }

    public int getSpawnFloor() {
        return spawnFloor;
    }

    public int getDestFloor() {
        return destFloor;
    }

    public long getRequestTime() {
        return requestTime;
    }

    public long getBoardingTime() {
        return boardingTime;
    }

    public void setBoardingTime(long boardingTime) {
        this.boardingTime = boardingTime;
    }

    public long getExitTime() {
        return exitTime;
    }

    public void setExitTime(long exitTime) {
        this.exitTime = exitTime;
    }

    /**
     * Calculates the time spent waiting for the elevator to arrive (in milliseconds).
     */
    public long getWaitTime() {
        if (boardingTime == -1) {
            return System.currentTimeMillis() - requestTime;
        }
        return boardingTime - requestTime;
    }

    /**
     * Calculates the time spent inside the elevator (in milliseconds).
     */
    public long getTravelTime() {
        if (boardingTime == -1) return 0;
        if (exitTime == -1) {
            return System.currentTimeMillis() - boardingTime;
        }
        return exitTime - boardingTime;
    }

    /**
     * Returns the passenger's priority level.
     * Demonstrates Polymorphism.
     */
    public abstract int getPriority();

    /**
     * Returns the passenger's weight in kilograms.
     * Demonstrates Polymorphism.
     */
    public abstract double getWeight();

    @Override
    public String toString() {
        return String.format("%s[ID=%s, From=%d, To=%d, Priority=%d]", 
                getClass().getSimpleName(), id, spawnFloor, destFloor, getPriority());
    }
}
