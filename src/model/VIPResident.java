package model;

/**
 * Represents a high-priority VIP resident passenger.
 * Demonstrates the principles of Inheritance and Polymorphism.
 */
public class VIPResident extends Passenger {
    
    public VIPResident(String id, int spawnFloor, int destFloor) {
        super(id, spawnFloor, destFloor);
    }

    @Override
    public int getPriority() {
        return 2; // High priority
    }

    @Override
    public double getWeight() {
        return 75.0; // VIP weight in kg
    }
}
