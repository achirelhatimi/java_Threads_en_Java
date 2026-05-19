package controller;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Thread-safe logger that records elevator events to a log file.
 * Demonstrates the manipulation of files (flux) in Java and synchronization.
 */
public class LogManager {
    private static LogManager instance;
    private static final String LOG_FILE_PATH = "elevator_simulation.log";
    private final File logFile;
    private PrintWriter fileWriter;
    private final ReentrantLock lock;
    private final SimpleDateFormat dateFormat;

    private LogManager() {
        this.logFile = new File(LOG_FILE_PATH);
        this.lock = new ReentrantLock();
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
        try {
            // Overwrite log file at startup, then append
            this.fileWriter = new PrintWriter(new BufferedWriter(new FileWriter(logFile, false)), true);
            logSystemEvent("Simulation log started.");
        } catch (IOException e) {
            System.err.println("Failed to initialize log file: " + e.getMessage());
        }
    }

    public static LogManager getInstance() {
        if (instance == null) {
            synchronized (LogManager.class) {
                if (instance == null) {
                    instance = new LogManager();
                }
            }
        }
        return instance;
    }

    /**
     * Helper to write logs.
     */
    private void writeLog(String category, String message) {
        lock.lock();
        try {
            String timestamp = dateFormat.format(new Date());
            String formattedMsg = String.format("[%s] [%s] %s", timestamp, category, message);
            
            // Print to standard console
            System.out.println(formattedMsg);

            // Write to file
            if (fileWriter != null) {
                fileWriter.println(formattedMsg);
            }
        } finally {
            lock.unlock();
        }
    }

    public void logSystemEvent(String message) {
        writeLog("SYSTEM", message);
    }

    public void logElevatorState(String elevatorId, String stateDescription) {
        writeLog(elevatorId, stateDescription);
    }

    public void logPassengerEvent(String passengerId, String eventDescription) {
        writeLog("PASSENGER", String.format("Passenger %s: %s", passengerId, eventDescription));
    }

    public void logWaitTime(String passengerId, long waitTimeMs) {
        writeLog("STATS", String.format("Passenger %s waited for %.2f seconds before boarding.", 
                passengerId, waitTimeMs / 1000.0));
    }

    public void logTravelTime(String passengerId, long travelTimeMs) {
        writeLog("STATS", String.format("Passenger %s reached target in %.2f seconds.", 
                passengerId, travelTimeMs / 1000.0));
    }

    /**
     * Closes the file writer stream properly.
     */
    public void close() {
        lock.lock();
        try {
            if (fileWriter != null) {
                logSystemEvent("Simulation log closed.");
                fileWriter.close();
                fileWriter = null;
            }
        } finally {
            lock.unlock();
        }
    }
}
