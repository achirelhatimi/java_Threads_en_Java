package controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import model.Building;
import model.Direction;
import model.Elevator;
import model.Passenger;
import model.Request;
import model.Resident;
import model.VIPResident;
import view.DashboardFrame;

/**
 * Main simulation coordinator.
 * Manages ExecutorService, thread pool for elevators, concurrent request queue,
 * statistics compilation, and passenger generation.
 */
public class SimulationEngine {
    private final Building building;
    private final ElevatorDispatcher dispatcher;
    private final ExecutorService executorService;
    private final List<ElevatorController> controllers;
    private final Queue<Request> requestQueue;
    private final Random random;

    // Simulation settings & state
    private volatile boolean paused;
    private volatile double simSpeed;
    private Thread passengerSpawnThread;
    private Thread dispatcherThread;
    
    // KPI Statistics (Thread-safe)
    private final ReentrantLock statsLock;
    private int totalTripsCompleted;
    private long totalWaitTimeMs;
    private DashboardFrame uiFrame;

    public SimulationEngine(int numFloors, int numElevators) {
        this.random = new Random();
        this.paused = false;
        this.simSpeed = 1.0;
        this.requestQueue = new ConcurrentLinkedQueue<>();
        this.statsLock = new ReentrantLock();
        this.totalTripsCompleted = 0;
        this.totalWaitTimeMs = 0;

        // Initialize Elevators
        List<Elevator> elevators = new ArrayList<>();
        for (int i = 0; i < numElevators; i++) {
            char name = (char) ('A' + i);
            elevators.add(new Elevator("Elevator " + name, 6)); // Capacity 6
        }

        // Initialize Building
        this.building = new Building(numFloors, elevators);
        this.dispatcher = new DistanceAndDirectionDispatcher();

        // Initialize Thread Pool for Elevators
        this.executorService = Executors.newFixedThreadPool(numElevators);
        this.controllers = new ArrayList<>();

        for (Elevator e : elevators) {
            controllers.add(new ElevatorController(e, building, this));
        }
    }

    public void setUIFrame(DashboardFrame frame) {
        this.uiFrame = frame;
    }

    public Building getBuilding() {
        return building;
    }

    public double getSimSpeed() {
        return simSpeed;
    }

    public void setSimSpeed(double speed) {
        this.simSpeed = speed;
        LogManager.getInstance().logSystemEvent("Simulation speed changed to " + speed + "x");
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
        LogManager.getInstance().logSystemEvent(paused ? "Simulation PAUSED" : "Simulation RESUMED");
    }

    /**
     * Submits a request to the system.
     */
    public void submitRequest(Request req) {
        requestQueue.offer(req);
        LogManager.getInstance().logSystemEvent("New Request received: " + req);
    }

    /**
     * Starts the simulation threads.
     */
    public void start() {
        LogManager.getInstance().logSystemEvent("Starting Elevator Simulation Engine...");
        
        // 1. Start the elevator runnables in the thread pool
        for (ElevatorController controller : controllers) {
            executorService.submit(controller);
        }

        // 2. Start the Dispatcher Thread to handle requests
        dispatcherThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(100);
                    if (paused) continue;

                    Request nextRequest = requestQueue.poll();
                    if (nextRequest != null) {
                        dispatchRequest(nextRequest);
                    }
                } catch (InterruptedException e) {
                    break;
                }
            }
        }, "Dispatcher-Thread");
        dispatcherThread.start();

        // 3. Start the Passenger Spawning Thread
        passengerSpawnThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    // Spawn a passenger every 4 to 8 seconds (scaled by speed)
                    long spawnInterval = (long) ((4000 + random.nextInt(4000)) / simSpeed);
                    Thread.sleep(Math.max(500, spawnInterval));

                    if (!paused) {
                        spawnRandomPassenger();
                    }
                } catch (InterruptedException e) {
                    break;
                }
            }
        }, "Passenger-Generator-Thread");
        passengerSpawnThread.start();
    }

    /**
     * Dispatches a request using the scoring algorithm.
     */
    private void dispatchRequest(Request req) {
        Elevator optimalElevator = dispatcher.dispatch(req, building);
        if (optimalElevator != null) {
            optimalElevator.getLock().lock();
            try {
                // If elevator is idle, assign it directly
                optimalElevator.addInternalRequest(req.getSourceFloor());
                LogManager.getInstance().logSystemEvent(String.format(
                        "Request %s assigned to %s.", req, optimalElevator.getId()));
            } finally {
                optimalElevator.getLock().unlock();
            }
            
            // Mark the call on the building floor as active
            building.getLock().lock();
            try {
                building.setCall(req.getSourceFloor(), req.getDirection(), true);
            } finally {
                building.getLock().unlock();
            }
        } else {
            // Re-queue the request if no elevator can accept it
            requestQueue.offer(req);
        }
    }

    /**
     * Spawns a random resident or VIP and registers them in the building.
     */
    public void spawnRandomPassenger() {
        int numFloors = building.getNumFloors();
        int spawnFloor = random.nextInt(numFloors);
        int destFloor;
        do {
            destFloor = random.nextInt(numFloors);
        } while (destFloor == spawnFloor);

        String passengerId = "P" + (random.nextInt(900) + 100);
        Passenger passenger;

        // 20% chance to spawn a VIP Resident
        if (random.nextDouble() < 0.20) {
            passenger = new VIPResident(passengerId, spawnFloor, destFloor);
        } else {
            passenger = new Resident(passengerId, spawnFloor, destFloor);
        }

        building.addPassengerToFloor(passenger);
        LogManager.getInstance().logPassengerEvent(passengerId, 
                String.format("Spawned on floor %d, waiting to go to floor %d (%s).", 
                        spawnFloor, destFloor, passenger.getClass().getSimpleName()));

        // Submit call request to the queue
        submitRequest(new Request(spawnFloor, destFloor));
    }

    /**
     * Records a passenger's trip completion and compiles average wait statistics.
     */
    public void recordCompletedTrip(long waitTimeMs) {
        statsLock.lock();
        try {
            totalTripsCompleted++;
            totalWaitTimeMs += waitTimeMs;
            
            double averageSeconds = (totalWaitTimeMs / (double) totalTripsCompleted) / 1000.0;
            
            // Update Stats UI in real time
            if (uiFrame != null) {
                uiFrame.getStatsPanel().updateStats(
                        totalTripsCompleted, 
                        averageSeconds, 
                        requestQueue.size()
                );
            }
        } finally {
            statsLock.unlock();
        }
    }

    /**
     * Shuts down all active thread resources cleanly.
     */
    public void stop() {
        LogManager.getInstance().logSystemEvent("Stopping Simulation Engine...");
        
        if (passengerSpawnThread != null) {
            passengerSpawnThread.interrupt();
        }
        if (dispatcherThread != null) {
            dispatcherThread.interrupt();
        }

        // Stop elevator controllers
        for (ElevatorController controller : controllers) {
            controller.stop();
        }

        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(2, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
        }

        LogManager.getInstance().close();
    }
}
