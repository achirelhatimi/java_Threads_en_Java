package controller;

import java.util.List;
import java.util.Set;
import model.Building;
import model.Direction;
import model.Elevator;
import model.ElevatorState;
import model.Passenger;

/**
 * Controller running in its own Thread for a single elevator cabin.
 * Manages states, animated passenger boarding, door cycles, and LOOK/SCAN decisions.
 * Thread-safe and highly synchronized to prevent deadlocks and concurrent conflicts.
 */
public class ElevatorController implements Runnable {
    private final Elevator elevator;
    private final Building building;
    private final SimulationEngine engine;
    private volatile boolean running;
    private int doorTimerCounter = 0; // counter for door operations to avoid freezing threads
    private static final int DOOR_CYCLE_STEPS = 10; // Steps to open/close doors

    public ElevatorController(Elevator elevator, Building building, SimulationEngine engine) {
        this.elevator = elevator;
        this.building = building;
        this.engine = engine;
        this.running = true;
    }

    public void stop() {
        this.running = false;
    }

    @Override
    public void run() {
        LogManager.getInstance().logSystemEvent("Thread started for " + elevator.getId());
        
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                // Control simulation speed (dynamic sleep)
                long sleepTime = (long) (50 / engine.getSimSpeed());
                Thread.sleep(Math.max(5, sleepTime));

                if (engine.isPaused()) {
                    continue; // Skip processing if simulation is paused
                }

                // Run state machine step
                step();

            } catch (InterruptedException e) {
                LogManager.getInstance().logSystemEvent(elevator.getId() + " interrupted, stopping thread.");
                break;
            } catch (Exception e) {
                System.err.println("Error in " + elevator.getId() + " loop: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        LogManager.getInstance().logSystemEvent("Thread stopped for " + elevator.getId());
    }

    /**
     * Primary state machine logic of the elevator.
     */
    private void step() {
        building.getLock().lock();
        elevator.getLock().lock();
        try {
            ElevatorState state = elevator.getState();
            double currentFloor = elevator.getCurrentFloor();
            int targetFloor = elevator.getTargetFloor();

            switch (state) {
                case IDLE:
                    processIdleState(currentFloor);
                    break;

                case MOVING:
                    processMovingState(currentFloor, targetFloor);
                    break;

                case DOORS_OPENING:
                    processDoorsOpeningState();
                    break;

                case DOORS_OPEN:
                    processDoorsOpenState((int) currentFloor);
                    break;

                case DOORS_CLOSING:
                    processDoorsClosingState();
                    break;
            }
        } finally {
            elevator.getLock().unlock();
            building.getLock().unlock();
        }
    }

    /**
     * IDLE: Resting at a floor. Check if there are any new assignments or pending requests.
     */
    private void processIdleState(double currentFloor) {
        int currentFloorInt = (int) Math.round(currentFloor);
        
        // Check if there is already an active request on the current floor where we are idling
        if (hasStopRequestAt(currentFloorInt)) {
            elevator.setState(ElevatorState.DOORS_OPENING);
            elevator.setTargetFloor(currentFloorInt);
            doorTimerCounter = 0;
            return;
        }

        // Search for next request to process (LOOK algorithm)
        Integer nextTarget = findNextTargetFloor(currentFloorInt);
        if (nextTarget != null) {
            elevator.setTargetFloor(nextTarget);
            elevator.setState(ElevatorState.MOVING);
            Direction newDir = nextTarget > currentFloorInt ? Direction.UP : Direction.DOWN;
            elevator.setDirection(newDir);
            LogManager.getInstance().logElevatorState(elevator.getId(), 
                    String.format("Departing floor %d heading %s towards floor %d.", 
                            currentFloorInt, newDir, nextTarget));
        } else {
            // No targets, stay idle
            elevator.setDirection(Direction.NONE);
        }
    }

    /**
     * MOVING: Cabin traveling between floors.
     */
    private void processMovingState(double currentFloor, int targetFloor) {
        // Smoothly step position
        double movementStep = 0.05; // 5% of a floor per tick
        elevator.moveTowardsTarget(movementStep);

        // Check if elevator arrived at target floor
        double newFloor = elevator.getCurrentFloor();
        if (Math.abs(newFloor - targetFloor) < 0.001) {
            elevator.setCurrentFloor(targetFloor); // Snap to integer
            elevator.setState(ElevatorState.DOORS_OPENING);
            doorTimerCounter = 0;
            LogManager.getInstance().logElevatorState(elevator.getId(), 
                    "Arrived at floor " + targetFloor + ". Opening doors.");
        } else {
            // LOOK Optimization: Can we stop at this intermediate integer floor?
            int intermediateFloor = (int) Math.round(newFloor);
            
            // Check if we are passing exactly over an integer floor and need to stop
            if (Math.abs(newFloor - intermediateFloor) < 0.04) {
                if (shouldStopAtIntermediateFloor(intermediateFloor)) {
                    elevator.setCurrentFloor(intermediateFloor); // Snap
                    elevator.setTargetFloor(intermediateFloor);
                    elevator.setState(ElevatorState.DOORS_OPENING);
                    doorTimerCounter = 0;
                    LogManager.getInstance().logElevatorState(elevator.getId(), 
                            "Stopping on intermediate floor " + intermediateFloor + " on the way.");
                }
            }
        }
    }

    /**
     * DOORS_OPENING: Opening sliding doors.
     */
    private void processDoorsOpeningState() {
        doorTimerCounter++;
        if (doorTimerCounter >= DOOR_CYCLE_STEPS) {
            elevator.setState(ElevatorState.DOORS_OPEN);
            doorTimerCounter = 0;
        }
    }

    /**
     * DOORS_OPEN: Boarding passengers, unloading destinations, and recalculating targets.
     */
    private void processDoorsOpenState(int currentFloor) {
        // 1. Unload passengers whose target floor is here
        List<Passenger> unloaded = elevator.removePassengersAtFloor(currentFloor);
        for (Passenger p : unloaded) {
            long travelTime = p.getTravelTime();
            LogManager.getInstance().logPassengerEvent(p.getId(), 
                    String.format("Exited elevator at destination floor %d.", currentFloor));
            LogManager.getInstance().logTravelTime(p.getId(), travelTime);
            
            // Add to stats
            engine.recordCompletedTrip(p.getWaitTime());
        }

        // 2. Board waiting passengers from the building floor (Locks already held in order)
        List<Passenger> boarded = building.boardPassengers(currentFloor, elevator, elevator.getDirection());

        for (Passenger p : boarded) {
            LogManager.getInstance().logPassengerEvent(p.getId(), 
                    String.format("Boarded elevator at floor %d heading to floor %d.", 
                            currentFloor, p.getDestFloor()));
            LogManager.getInstance().logWaitTime(p.getId(), p.getWaitTime());
        }

        // 3. Clear this floor call request from the queue (Locks already held in order)
        if (elevator.getDirection() == Direction.NONE) {
            building.setCall(currentFloor, Direction.UP, false);
            building.setCall(currentFloor, Direction.DOWN, false);
        } else {
            building.setCall(currentFloor, elevator.getDirection(), false);
        }

        doorTimerCounter++;
        // Keep doors open for a duration (e.g. 30 ticks) to let graphics render passenger exchange
        if (doorTimerCounter >= 30) {
            elevator.setState(ElevatorState.DOORS_CLOSING);
            doorTimerCounter = 0;
            LogManager.getInstance().logElevatorState(elevator.getId(), "Closing doors.");
        }
    }

    /**
     * DOORS_CLOSING: Closing sliding doors.
     */
    private void processDoorsClosingState() {
        doorTimerCounter++;
        if (doorTimerCounter >= DOOR_CYCLE_STEPS) {
            elevator.setState(ElevatorState.IDLE);
            doorTimerCounter = 0;
            
            // Recalculate target floor immediately to avoid stuttering
            int currentFloorInt = (int) Math.round(elevator.getCurrentFloor());
            Integer nextTarget = findNextTargetFloor(currentFloorInt);
            if (nextTarget != null) {
                elevator.setTargetFloor(nextTarget);
                elevator.setState(ElevatorState.MOVING);
                Direction newDir = nextTarget > currentFloorInt ? Direction.UP : Direction.DOWN;
                elevator.setDirection(newDir);
            } else {
                elevator.setDirection(Direction.NONE);
            }
        }
    }

    /**
     * LOOK Algorithm implementation:
     * Search for requests in the current direction. If none, reverse direction and check again.
     */
    private Integer findNextTargetFloor(int currentFloor) {
        Direction dir = elevator.getDirection();
        List<Passenger> inside = elevator.getPassengersCopy();
        
        // If we have passengers inside, we are bound to service their targets
        if (!inside.isEmpty()) {
            int nearestTarget = -1;
            int minDistance = Integer.MAX_VALUE;
            
            for (Passenger p : inside) {
                int dist = Math.abs(p.getDestFloor() - currentFloor);
                // Respect direction if moving
                if (dir == Direction.UP && p.getDestFloor() > currentFloor && dist < minDistance) {
                    minDistance = dist;
                    nearestTarget = p.getDestFloor();
                } else if (dir == Direction.DOWN && p.getDestFloor() < currentFloor && dist < minDistance) {
                    minDistance = dist;
                    nearestTarget = p.getDestFloor();
                } else if (dir == Direction.NONE && dist < minDistance) {
                    minDistance = dist;
                    nearestTarget = p.getDestFloor();
                }
            }
            if (nearestTarget != -1) return nearestTarget;
            
            // If none found in current direction but we still have passengers, check opposite direction
            for (Passenger p : inside) {
                int dist = Math.abs(p.getDestFloor() - currentFloor);
                if (dist < minDistance) {
                    minDistance = dist;
                    nearestTarget = p.getDestFloor();
                }
            }
            if (nearestTarget != -1) return nearestTarget;
        }

        // No passengers inside, look at external calls
        building.getLock().lock();
        try {
            int numFloors = building.getNumFloors();
            
            // Search in active direction first
            if (dir == Direction.UP || dir == Direction.NONE) {
                for (int f = currentFloor; f < numFloors; f++) {
                    if (building.hasAnyCallAtFloor(f)) return f;
                }
            }
            if (dir == Direction.DOWN || dir == Direction.NONE) {
                for (int f = currentFloor; f >= 0; f--) {
                    if (building.hasAnyCallAtFloor(f)) return f;
                }
            }
            
            // Search everywhere else if no calls in active direction
            if (dir == Direction.UP) {
                for (int f = currentFloor; f >= 0; f--) {
                    if (building.hasAnyCallAtFloor(f)) return f;
                }
            } else if (dir == Direction.DOWN) {
                for (int f = currentFloor; f < numFloors; f++) {
                    if (building.hasAnyCallAtFloor(f)) return f;
                }
            }
        } finally {
            building.getLock().unlock();
        }

        return null;
    }

    /**
     * Checks if we should stop at an intermediate floor we are passing.
     */
    private boolean shouldStopAtIntermediateFloor(int floor) {
        Direction dir = elevator.getDirection();
        
        // Stop if a passenger inside wants to exit here
        for (Passenger p : elevator.getPassengersCopy()) {
            if (p.getDestFloor() == floor) return true;
        }
        
        // Stop if there is a waiting call at this floor in the same direction we are moving
        building.getLock().lock();
        try {
            if (dir == Direction.UP && building.hasCall(floor, Direction.UP)) return true;
            if (dir == Direction.DOWN && building.hasCall(floor, Direction.DOWN)) return true;
        } finally {
            building.getLock().unlock();
        }

        return false;
    }

    private boolean hasStopRequestAt(int floor) {
        // Passenger exits
        for (Passenger p : elevator.getPassengersCopy()) {
            if (p.getDestFloor() == floor) return true;
        }
        
        // Waiting calls
        building.getLock().lock();
        try {
            if (building.hasAnyCallAtFloor(floor)) return true;
        } finally {
            building.getLock().unlock();
        }

        return false;
    }
}
