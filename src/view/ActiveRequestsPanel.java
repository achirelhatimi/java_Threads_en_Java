package view;

import controller.SimulationEngine;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import javax.swing.SwingUtilities;
import model.Building;
import model.Direction;
import model.Elevator;

/**
 * Modern panel that displays active requests in the system (Affichage des requêtes en cours).
 * Replaces the scrolling text log terminal with a clean, well-structured active list.
 */
public class ActiveRequestsPanel extends JPanel {
    private final DefaultListModel<String> listModel;
    private final JList<String> requestList;
    private final SimulationEngine engine;

    private static final Color PANEL_BG = new Color(15, 23, 42); // Slate 900
    private static final Color LIST_BG = new Color(9, 15, 29); // Deep dark
    private static final Color TEXT_CYAN = new Color(34, 211, 238); // Cyan 400
    private static final Color TEXT_MUTED = new Color(148, 163, 184); // Slate 400

    public ActiveRequestsPanel(SimulationEngine engine) {
        this.engine = engine;
        
        setLayout(new BorderLayout());
        setBackground(PANEL_BG);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Header Label
        JLabel titleLabel = new JLabel("ACTIVE PENDING REQUESTS");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        add(titleLabel, BorderLayout.NORTH);

        // List Model
        listModel = new DefaultListModel<>();
        requestList = new JList<>(listModel);
        requestList.setBackground(LIST_BG);
        requestList.setForeground(Color.WHITE);
        requestList.setFont(new Font("Segoe UI", Font.BOLD, 12));
        requestList.setSelectionBackground(LIST_BG);
        requestList.setFocusable(false);

        // Custom renderer for neat row padding and colored dots
        requestList.setCellRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel(value);
            label.setFont(new Font("Segoe UI", Font.BOLD, 12));
            label.setForeground(TEXT_CYAN);
            label.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            return label;
        });

        JScrollPane scrollPane = new JScrollPane(requestList);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(51, 65, 85), 1));
        scrollPane.setPreferredSize(new Dimension(300, 150));
        add(scrollPane, BorderLayout.CENTER);

        // Start a small UI refresh timer (e.g. every 200ms) to update active requests
        javax.swing.Timer updateTimer = new javax.swing.Timer(200, e -> updateRequestsList());
        updateTimer.start();
    }

    /**
     * Periodically queries current pending calls in the building and active cabin allocations.
     */
    private void updateRequestsList() {
        SwingUtilities.invokeLater(() -> {
            listModel.clear();
            Building building = engine.getBuilding();
            int numFloors = building.getNumFloors();

            building.getLock().lock();
            try {
                int count = 0;
                // Scan building calls
                for (int f = numFloors - 1; f >= 0; f--) {
                    if (building.hasCall(f, Direction.UP)) {
                        listModel.addElement(String.format(" ➔  Floor %d - Request to go UP (▲)", f));
                        count++;
                    }
                    if (building.hasCall(f, Direction.DOWN)) {
                        listModel.addElement(String.format(" ➔  Floor %d - Request to go DOWN (▼)", f));
                        count++;
                    }
                }

                // Check internal elevator cabin requests
                List<Elevator> elevators = building.getElevators();
                for (Elevator e : elevators) {
                    e.getLock().lock();
                    try {
                        for (Integer dest : e.getInternalRequestsCopy()) {
                            listModel.addElement(String.format(" ➔  %s - Stop requested at Floor %d", e.getId(), dest));
                            count++;
                        }
                    } finally {
                        e.getLock().unlock();
                    }
                }

                if (count == 0) {
                    listModel.addElement(" No active floor calls in the building.");
                }
            } finally {
                building.getLock().unlock();
            }
        });
    }
}
