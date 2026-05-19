package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Model representing an elevator.
 * Thread-safe using a ReentrantLock to handle concurrent modifications.
 */
public class Elevator {
    private final String id;
    private double currentFloor;
    private int targetFloor;
    private ElevatorState state;
    private Direction direction;
    private final List<Passenger> passengers;
    private final Set<Integer> internalRequests;
    private final int passengerCapacity;
    private final double weightLimit; // in kg
    private final ReentrantLock lock;

    /**
     * Constructs an Elevator.
     * @param id Identifier (e.g. "Elevator A")
     * @param passengerCapacity Max passengers
     */
    public Elevator(String id, int passengerCapacity) {
        this.id = id;
        this.currentFloor = 0.0;
        this.targetFloor = 0;
        this.state = ElevatorState.IDLE;
        this.direction = Direction.NONE;
        this.passengers = new ArrayList<>();
        this.internalRequests = new HashSet<>();
        this.passengerCapacity = passengerCapacity;
        this.weightLimit = passengerCapacity * 75.0; // 75kg average per capacity slot
        this.lock = new ReentrantLock();
    }

    public String getId() {
        return id;
    }

    public ReentrantLock getLock() {
        return lock;
    }

    public double getCurrentFloor() {
        lock.lock();
        try {
            return currentFloor;
        } finally {
            lock.unlock();
        }
    }

    public void setCurrentFloor(double currentFloor) {
        lock.lock();
        try {
            this.currentFloor = currentFloor;
        } finally {
            lock.unlock();
        }
    }

    public int getTargetFloor() {
        lock.lock();
        try {
            return targetFloor;
        } finally {
            lock.unlock();
        }
    }

    public void setTargetFloor(int targetFloor) {
        lock.lock();
        try {
            this.targetFloor = targetFloor;
        } finally {
            lock.unlock();
        }
    }

    public ElevatorState getState() {
        lock.lock();
        try {
            return state;
        } finally {
            lock.unlock();
        }
    }

    public void setState(ElevatorState state) {
        lock.lock();
        try {
            this.state = state;
        } finally {
            lock.unlock();
        }
    }

    public Direction getDirection() {
        lock.lock();
        try {
            return direction;
        } finally {
            lock.unlock();
        }
    }

    public void setDirection(Direction direction) {
        lock.lock();
        try {
            this.direction = direction;
        } finally {
            lock.unlock();
        }
    }

    public List<Passenger> getPassengersCopy() {
        lock.lock();
        try {
            return new ArrayList<>(passengers);
        } finally {
            lock.unlock();
        }
    }

    public Set<Integer> getInternalRequestsCopy() {
        lock.lock();
        try {
            return new HashSet<>(internalRequests);
        } finally {
            lock.unlock();
        }
    }

    public int getPassengerCapacity() {
        return passengerCapacity;
    }

    public double getWeightLimit() {
        return weightLimit;
    }

    /**
     * Gets the current weight of all passengers inside the cabin.
     */
    public double getCurrentWeight() {
        lock.lock();
        try {
            double total = 0.0;
            for (Passenger p : passengers) {
                total += p.getWeight();
            }
            return total;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Tries to add a passenger to the elevator.
     * Checks capacity and weight limits.
     * @return true if successful, false if overloaded.
     */
    public boolean addPassenger(Passenger p) {
        lock.lock();
        try {
            if (passengers.size() >= passengerCapacity) {
                return false; // Full
            }
            if (getCurrentWeight() + p.getWeight() > weightLimit) {
                return false; // Weight overload
            }
            passengers.add(p);
            internalRequests.add(p.getDestFloor());
            p.setBoardingTime(System.currentTimeMillis());
            return true;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Unloads passengers whose destination floor is reached.
     * @param floor The floor reached.
     * @return List of passenger who got off.
     */
    public List<Passenger> removePassengersAtFloor(int floor) {
        lock.lock();
        try {
            List<Passenger> exiting = new ArrayList<>();
            for (int i = passengers.size() - 1; i >= 0; i--) {
                Passenger p = passengers.get(i);
                if (p.getDestFloor() == floor) {
                    p.setExitTime(System.currentTimeMillis());
                    exiting.add(p);
                    passengers.remove(i);
                }
            }
            internalRequests.remove(floor);
            return exiting;
        } finally {
            lock.unlock();
        }
    }

    public void addInternalRequest(int floor) {
        lock.lock();
        try {
            internalRequests.add(floor);
        } finally {
            lock.unlock();
        }
    }

    public void removeInternalRequest(int floor) {
        lock.lock();
        try {
            internalRequests.remove(floor);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Moves the elevator closer to its target floor by a small step for smooth animation.
     * @param step The size of the movement step.
     */
    public void moveTowardsTarget(double step) {
        lock.lock();
        try {
            if (currentFloor < targetFloor) {
                currentFloor = Math.min(currentFloor + step, targetFloor);
            } else if (currentFloor > targetFloor) {
                currentFloor = Math.max(currentFloor - step, targetFloor);
            }
        } finally {
            lock.unlock();
        }
    }

    @Override
    public String toString() {
        lock.lock();
        try {
            return String.format("%s [Floor=%.2f, Target=%d, State=%s, Load=%d/%d, Dir=%s]", 
                    id, currentFloor, targetFloor, state, passengers.size(), passengerCapacity, direction);
        } finally {
            lock.unlock();
        }
    }
}
