package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.TitledBorder;

/**
 * Modern dashboard panel that prints real-time statistics (KPI cards) of the simulation.
 * Uses a charcoal card grid with high-contrast colored metrics.
 */
public class StatsPanel extends JPanel {
    private final JLabel totalTripsVal;
    private final JLabel avgWaitVal;
    private final JLabel activeReqsVal;

    // Aesthetic theme colors
    private static final Color CARD_BG = new Color(15, 23, 42); // Slate 900
    private static final Color BORDER_COLOR = new Color(51, 65, 85); // Slate 700
    private static final Color VAL_EMERALD = new Color(16, 185, 129); // Emerald 500
    private static final Color VAL_CYAN = new Color(6, 182, 212); // Cyan 500
    private static final Color VAL_AMBER = new Color(245, 158, 11); // Amber 500

    public StatsPanel() {
        setLayout(new GridLayout(1, 3, 15, 0));
        setBackground(new Color(30, 41, 59)); // Matching BuildingPanel bg
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Card 1: Completed Trips
        JPanel tripCard = createCard("TOTAL COMPLETED TRIPS");
        totalTripsVal = new JLabel("0", SwingConstants.CENTER);
        totalTripsVal.setFont(new Font("Segoe UI", Font.BOLD, 28));
        totalTripsVal.setForeground(VAL_EMERALD);
        tripCard.add(totalTripsVal, BorderLayout.CENTER);
        add(tripCard);

        // Card 2: Average Wait Time
        JPanel waitCard = createCard("AVG PASSENGER WAIT TIME");
        avgWaitVal = new JLabel("0.00s", SwingConstants.CENTER);
        avgWaitVal.setFont(new Font("Segoe UI", Font.BOLD, 28));
        avgWaitVal.setForeground(VAL_CYAN);
        waitCard.add(avgWaitVal, BorderLayout.CENTER);
        add(waitCard);

        // Card 3: Active Requests
        JPanel reqCard = createCard("PENDING CALL QUEUE");
        activeReqsVal = new JLabel("0", SwingConstants.CENTER);
        activeReqsVal.setFont(new Font("Segoe UI", Font.BOLD, 28));
        activeReqsVal.setForeground(VAL_AMBER);
        reqCard.add(activeReqsVal, BorderLayout.CENTER);
        add(reqCard);
    }

    private JPanel createCard(String title) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 10));
        titleLabel.setForeground(new Color(148, 163, 184)); // Slate 400
        card.add(titleLabel, BorderLayout.NORTH);

        return card;
    }

    /**
     * Thread-safely updates the values shown in the stats panel.
     */
    public void updateStats(int trips, double avgWaitSeconds, int activeReqs) {
        // Run safely on EDT
        javax.swing.SwingUtilities.invokeLater(() -> {
            totalTripsVal.setText(String.valueOf(trips));
            avgWaitVal.setText(String.format("%.2fs", avgWaitSeconds));
            activeReqsVal.setText(String.valueOf(activeReqs));
        });
    }
}
