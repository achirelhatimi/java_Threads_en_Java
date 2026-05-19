package view;

import controller.SimulationEngine;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Main application window frame holding all visual sub-panels in a balanced layout.
 * Displays live active requests in the center, satisfying the exact requested UI features.
 */
public class DashboardFrame extends JFrame {
    private final SimulationEngine engine;
    private BuildingPanel buildingPanel;
    private StatsPanel statsPanel;
    private ActiveRequestsPanel activeRequestsPanel;
    private ControlPanel controlPanel;

    public DashboardFrame(SimulationEngine engine) {
        this.engine = engine;
        setTitle("ELEVATOR SIMULATION DASHBOARD - MULTITHREADED JAVA SE");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        
        initializeUI();
        
        // Handle window closing event to stop threads and close open streams cleanly
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                engine.stop();
            }
        });
        
        pack();
        setLocationRelativeTo(null); // Center window
        setVisible(true);
    }

    private void initializeUI() {
        // Main Container bg
        JPanel mainContainer = new JPanel(new BorderLayout(10, 10));
        mainContainer.setBackground(new Color(30, 41, 59)); // Slate 800
        mainContainer.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setContentPane(mainContainer);

        // 1. Header banner
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(15, 23, 42)); // Slate 900
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(51, 65, 85), 1),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));

        JLabel titleText = new JLabel("INTELLIGENT ELEVATOR COORDINATOR");
        titleText.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleText.setForeground(Color.WHITE);
        headerPanel.add(titleText, BorderLayout.WEST);

        JLabel subtitleText = new JLabel("Multithreaded LOOK-SCAN Dispatcher | Real-Time I/O Logging");
        subtitleText.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subtitleText.setForeground(new Color(148, 163, 184)); // Slate 400
        headerPanel.add(subtitleText, BorderLayout.EAST);

        mainContainer.add(headerPanel, BorderLayout.NORTH);

        // 2. Left side: Building Panel inside JScrollPane
        buildingPanel = new BuildingPanel(engine.getBuilding());
        JScrollPane buildingScroll = new JScrollPane(buildingPanel);
        buildingScroll.setBorder(BorderFactory.createLineBorder(new Color(51, 65, 85), 1));
        buildingScroll.setPreferredSize(new Dimension(buildingPanel.getPreferredSize().width + 20, 600));
        mainContainer.add(buildingScroll, BorderLayout.WEST);

        // 3. Right side: Dashboard Console, Control Center, and Live Stats
        JPanel rightPanel = new JPanel(new BorderLayout(0, 10));
        rightPanel.setBackground(new Color(30, 41, 59));

        // Stats Card Panel at Top
        statsPanel = new StatsPanel();
        rightPanel.add(statsPanel, BorderLayout.NORTH);

        // Live Active Requests List in Center (Affichage des requêtes en cours)
        activeRequestsPanel = new ActiveRequestsPanel(engine);
        rightPanel.add(activeRequestsPanel, BorderLayout.CENTER);

        // Control Panel at Bottom
        controlPanel = new ControlPanel(engine);
        rightPanel.add(controlPanel, BorderLayout.SOUTH);

        mainContainer.add(rightPanel, BorderLayout.CENTER);
    }

    public StatsPanel getStatsPanel() {
        return statsPanel;
    }

    public ActiveRequestsPanel getActiveRequestsPanel() {
        return activeRequestsPanel;
    }
}
