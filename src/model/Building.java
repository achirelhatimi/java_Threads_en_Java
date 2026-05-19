package model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Model representing the building structure.
 * Contains floors, elevator instances, active call states, and waiting passengers.
 * Thread-safe using a ReentrantLock to handle concurrent passenger arrivals and boarding.
 */
public class Building {
    private final int numFloors;
    private final List<Elevator> elevators;
    private final Map<Integer, List<Passenger>> waitingPassengers;
    private final boolean[] upCalls;
    private final boolean[] downCalls;
    private final ReentrantLock lock;

    /**
     * Constructs a Building.
     * @param numFloors Total floors in the building (e.g. 10)
     * @param elevators List of elevators operating in the building
     */
    public Building(int numFloors, List<Elevator> elevators) {
        this.numFloors = numFloors;
        this.elevators = elevators;
        this.waitingPassengers = new HashMap<>();
        for (int i = 0; i < numFloors; i++) {
            waitingPassengers.put(i, new ArrayList<>());
        }
        this.upCalls = new boolean[numFloors];
        this.downCalls = new boolean[numFloors];
        this.lock = new ReentrantLock();
    }

    public int getNumFloors() {
        return numFloors;
    }

    public List<Elevator> getElevators() {
        return elevators;
    }

    public ReentrantLock getLock() {
        return lock;
    }

    /**
     * Spawns a passenger on a floor and triggers the appropriate call button.
     * @param p The passenger to add.
     */
    public void addPassengerToFloor(Passenger p) {
        lock.lock();
        try {
            int floor = p.getSpawnFloor();
            waitingPassengers.get(floor).add(p);
            
            // Set the call button state
            Direction dir = p.getDestFloor() > floor ? Direction.UP : Direction.DOWN;
            setCall(floor, dir, true);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns a copy of the passengers waiting at a specific floor.
     */
    public List<Passenger> getPassengersAtFloorCopy(int floor) {
        lock.lock();
        try {
            return new ArrayList<>(waitingPassengers.get(floor));
        } finally {
            lock.unlock();
        }
    }

    /**
     * Boards passengers waiting at a floor onto a specific elevator.
     * Only boards passengers moving in the same direction, up to elevator capacity.
     * @param floor The floor number.
     * @param elevator The elevator cabin boarding passengers.
     * @param travelDirection The current movement direction of the elevator.
     * @return The list of successfully boarded passengers.
     */
    public List<Passenger> boardPassengers(int floor, Elevator elevator, Direction travelDirection) {
        lock.lock();
        try {
            List<Passenger> floorList = waitingPassengers.get(floor);
            List<Passenger> boarded = new ArrayList<>();
            
            elevator.getLock().lock();
            try {
                for (int i = floorList.size() - 1; i >= 0; i--) {
                    Passenger p = floorList.get(i);
                    Direction passengerDir = p.getDestFloor() > floor ? Direction.UP : Direction.DOWN;
                    
                    // Board passengers heading in the same direction, or board anyway if the elevator has no direction yet
                    if (travelDirection == Direction.NONE || travelDirection == passengerDir) {
                        boolean added = elevator.addPassenger(p);
                        if (added) {
                            boarded.add(p);
                            floorList.remove(i);
                        }
                    }
                }
            } finally {
                elevator.getLock().unlock();
            }

            // Recalculate if there are still passengers waiting at this floor for that direction
            boolean stillHasUp = false;
            boolean stillHasDown = false;
            for (Passenger p : floorList) {
                if (p.getDestFloor() > floor) stillHasUp = true;
                else stillHasDown = true;
            }
            setCall(floor, Direction.UP, stillHasUp);
            setCall(floor, Direction.DOWN, stillHasDown);

            return boarded;
        } finally {
            lock.unlock();
        }
    }

    public void setCall(int floor, Direction dir, boolean active) {
        lock.lock();
        try {
            if (floor >= 0 && floor < numFloors) {
                if (dir == Direction.UP) {
                    upCalls[floor] = active;
                } else if (dir == Direction.DOWN) {
                    downCalls[floor] = active;
                }
            }
        } finally {
            lock.unlock();
        }
    }

    public boolean hasCall(int floor, Direction dir) {
        lock.lock();
        try {
            if (floor >= 0 && floor < numFloors) {
                if (dir == Direction.UP) return upCalls[floor];
                if (dir == Direction.DOWN) return downCalls[floor];
            }
            return false;
        } finally {
            lock.unlock();
        }
    }

    public boolean hasAnyCallAtFloor(int floor) {
        lock.lock();
        try {
            return hasCall(floor, Direction.UP) || hasCall(floor, Direction.DOWN);
        } finally {
            lock.unlock();
        }
    }
}
