package view;

import controller.SimulationEngine;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import model.Request;

/**
 * Controller panel containing visual interactives such as spawning a passenger,
 * pausing/resuming, and slider adjustment for speed controls.
 * Buttons are custom-styled to bypass native Windows overrides and remain 100% legible.
 */
public class ControlPanel extends JPanel {
    private final SimulationEngine engine;
    private final JButton pauseBtn;

    public ControlPanel(SimulationEngine engine) {
        this.engine = engine;
        
        setLayout(new GridLayout(2, 1, 0, 8));
        setBackground(new Color(15, 23, 42)); // Slate 900
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(51, 65, 85), 1),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        // Line 1: Basic simulation state and speed controls
        JPanel line1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        line1.setBackground(new Color(15, 23, 42));

        // Pause/Resume button
        pauseBtn = createStyledButton("PAUSE SYSTEM", new Color(245, 158, 11), Color.BLACK);
        pauseBtn.addActionListener(e -> {
            boolean currentPaused = engine.isPaused();
            engine.setPaused(!currentPaused);
            if (!currentPaused) {
                pauseBtn.setText("RESUME SYSTEM");
                pauseBtn.setBackground(new Color(16, 185, 129)); // Emerald Green
                pauseBtn.setForeground(Color.WHITE);
            } else {
                pauseBtn.setText("PAUSE SYSTEM");
                pauseBtn.setBackground(new Color(245, 158, 11)); // Amber
                pauseBtn.setForeground(Color.BLACK);
            }
        });
        line1.add(pauseBtn);

        // Speed Adjustment Slider
        JLabel speedLabel = new JLabel("SPEED:");
        speedLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        speedLabel.setForeground(Color.WHITE);
        line1.add(speedLabel);

        JSlider speedSlider = new JSlider(JSlider.HORIZONTAL, 1, 5, 2); // 1 = 0.5x, 2 = 1.0x, 3 = 2.0x, 4 = 3.0x, 5 = 4.0x
        speedSlider.setBackground(new Color(15, 23, 42));
        speedSlider.setPaintTicks(true);
        speedSlider.setSnapToTicks(true);
        speedSlider.setMinorTickSpacing(1);
        speedSlider.addChangeListener(e -> {
            int val = speedSlider.getValue();
            double speed = 1.0;
            switch (val) {
                case 1: speed = 0.5; break;
                case 2: speed = 1.0; break;
                case 3: speed = 2.0; break;
                case 4: speed = 3.0; break;
                case 5: speed = 4.0; break;
            }
            engine.setSimSpeed(speed);
        });
        line1.add(speedSlider);

        // Add Spawner
        JButton spawnRandomBtn = createStyledButton("SPAWN RANDOM RESIDENT", new Color(99, 102, 241), Color.WHITE);
        spawnRandomBtn.addActionListener(e -> engine.spawnRandomPassenger());
        line1.add(spawnRandomBtn);

        add(line1);

        // Line 2: Manual Passenger Call Request Creation Panel
        JPanel line2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        line2.setBackground(new Color(15, 23, 42));

        JLabel manualLabel = new JLabel("MANUAL CALL:");
        manualLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        manualLabel.setForeground(Color.WHITE);
        line2.add(manualLabel);

        // Dropdown source floors
        int totalFloors = engine.getBuilding().getNumFloors();
        String[] floorStrings = new String[totalFloors];
        for (int i = 0; i < totalFloors; i++) {
            floorStrings[i] = "Floor " + i;
        }

        JComboBox<String> srcBox = new JComboBox<>(floorStrings);
        srcBox.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        srcBox.setSelectedIndex(0);
        line2.add(new JLabel("FROM:"));
        line2.add(srcBox);

        JComboBox<String> destBox = new JComboBox<>(floorStrings);
        destBox.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        destBox.setSelectedIndex(Math.min(totalFloors - 1, 5));
        line2.add(new JLabel("TO:"));
        line2.add(destBox);

        JButton callBtn = createStyledButton("EXECUTE CALL", new Color(239, 68, 68), Color.WHITE);
        callBtn.addActionListener(e -> {
            int src = srcBox.getSelectedIndex();
            int dest = destBox.getSelectedIndex();
            if (src != dest) {
                // Spawn passenger and submit request
                model.Passenger p = new model.Resident("MANUAL" + (int)(Math.random()*100), src, dest);
                engine.getBuilding().addPassengerToFloor(p);
                engine.submitRequest(new Request(src, dest));
            }
        });
        line2.add(callBtn);

        add(line2);
    }

    /**
     * Helper to instantiate a flat modern button that bypasses OS native L&F overrides,
     * ensuring that text labels are 100% visible and extremely clear.
     */
    private JButton createStyledButton(String text, Color bgColor, Color fgColor) {
        JButton btn = new JButton(text);
        btn.setUI(new javax.swing.plaf.basic.BasicButtonUI()); // Force Flat UI look (stops Windows override)
        btn.setBackground(bgColor);
        btn.setForeground(fgColor);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setOpaque(true);
        btn.setBorderPainted(true);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(bgColor.darker(), 1),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));
        return btn;
    }
}
