package model;

/**
 * Represents a standard resident passenger.
 * Demonstrates the principle of Inheritance.
 */
public class Resident extends Passenger {
    
    public Resident(String id, int spawnFloor, int destFloor) {
        super(id, spawnFloor, destFloor);
    }

    @Override
    public int getPriority() {
        return 1; // Standard priority
    }

    @Override
    public double getWeight() {
        return 70.0; // Average weight in kg
    }
}
