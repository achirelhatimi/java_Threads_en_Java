package controller;

import model.Building;
import model.Direction;
import model.Elevator;
import model.ElevatorState;
import model.Request;

/**
 * An optimized elevator dispatcher that selects the best elevator using a scoring system
 * based on distance, movement direction compatibility, and current load factor.
 * Minimizes travel and waiting times by preventing empty runs and dead mileage (LOOK/SCAN).
 */
public class DistanceAndDirectionDispatcher implements ElevatorDispatcher {

    @Override
    public Elevator dispatch(Request request, Building building) {
        Elevator bestElevator = null;
        double bestScore = Double.MAX_VALUE;

        for (Elevator elevator : building.getElevators()) {
            double score = calculateScore(elevator, request, building.getNumFloors());
            
            LogManager.getInstance().logSystemEvent(String.format(
                    "Dispatcher evaluated %s for %s: Score = %.2f", 
                    elevator.getId(), request, score));

            if (score < bestScore) {
                bestScore = score;
                bestElevator = elevator;
            }
        }

        return bestElevator;
    }

    /**
     * Calculates the suitability score of an elevator for a given request.
     * Lower scores indicate better suitability.
     */
    private double calculateScore(Elevator elevator, Request request, int totalFloors) {
        elevator.getLock().lock();
        try {
            double currentFloor = elevator.getCurrentFloor();
            int reqFloor = request.getSourceFloor();
            Direction reqDir = request.getDirection();
            
            // 1. Distance factor (Base Score)
            double distance = Math.abs(currentFloor - reqFloor);
            
            // 2. Capacity Check (Avoid assigning calls to completely full elevators)
            if (elevator.getPassengersCopy().size() >= elevator.getPassengerCapacity()) {
                return 1000.0 + distance; // High penalty
            }

            double directionPenalty = 0.0;
            
            if (elevator.getState() != ElevatorState.IDLE && elevator.getDirection() != Direction.NONE) {
                Direction elevatorDir = elevator.getDirection();
                
                if (elevatorDir == reqDir) {
                    // Moving in the same direction
                    if (elevatorDir == Direction.UP) {
                        if (currentFloor <= reqFloor) {
                            // Elevator is below the call and moving up: ideal pick-up!
                            directionPenalty = 0.0;
                        } else {
                            // Elevator is above the call and moving up: must finish trip, reverse, etc.
                            directionPenalty = totalFloors * 1.0;
                        }
                    } else { // Direction.DOWN
                        if (currentFloor >= reqFloor) {
                            // Elevator is above the call and moving down: ideal pick-up!
                            directionPenalty = 0.0;
                        } else {
                            // Elevator is below the call and moving down: must finish trip, reverse, etc.
                            directionPenalty = totalFloors * 1.0;
                        }
                    }
                } else {
                    // Moving in opposite direction: will need to reverse
                    directionPenalty = totalFloors * 0.75;
                }
            } else {
                // Elevator is idle: can respond immediately
                directionPenalty = 0.0;
            }

            // 3. Load factor (Small penalty for carrying more passengers, distributing weight)
            double loadFactor = elevator.getPassengersCopy().size() * 0.5;

            // Final score formula
            return distance + directionPenalty + loadFactor;

        } finally {
            elevator.getLock().unlock();
        }
    }
}
