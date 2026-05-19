import controller.LogManager;
import controller.SimulationEngine;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import view.DashboardFrame;

/**
 * Main application runner and project entrypoint.
 */
public class Main {
    public static void main(String[] args) {
        // Set system look and feel for native menus, fonts, and window borders
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Fallback silently to default metal L&F
        }

        SwingUtilities.invokeLater(() -> {
            // Configuration parameters: 10 floors, 2 elevators
            int totalFloors = 10;
            int elevatorCount = 2;

            LogManager.getInstance().logSystemEvent("Initializing elevator simulator...");

            // Initialize simulation engine
            SimulationEngine engine = new SimulationEngine(totalFloors, elevatorCount);

            // Construct and bind UI frame dashboard
            DashboardFrame dashboard = new DashboardFrame(engine);
            engine.setUIFrame(dashboard);

            // Spawn initial test passenger calls to populate the board instantly
            engine.spawnRandomPassenger();
            engine.spawnRandomPassenger();

            // Run simulation threads (elevators, dispatcher, generator)
            engine.start();

            LogManager.getInstance().logSystemEvent("Simulation initialized successfully with " 
                    + totalFloors + " floors and " + elevatorCount + " elevators.");
        });
    }
}
