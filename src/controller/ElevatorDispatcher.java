package controller;

import model.Building;
import model.Elevator;
import model.Request;

/**
 * Interface defining the strategy for dispatching calls to elevators.
 * Demonstrates the principle of polymorphism and modular algorithm swapping.
 */
public interface ElevatorDispatcher {
    
    /**
     * Determines which elevator is best suited to handle a given request.
     * @param request The request to satisfy.
     * @param building The building context containing the elevators.
     * @return The optimal Elevator selected to handle the call.
     */
    Elevator dispatch(Request request, Building building);
}
