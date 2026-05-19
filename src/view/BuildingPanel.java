package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Timer;
import model.Building;
import model.Direction;
import model.Elevator;
import model.ElevatorState;
import model.Passenger;
import model.VIPResident;

/**
 * Visual canvas that draws the building structure, shafts, sliding elevator doors,
 * and resident avatars. Uses Swing Timer for ultra-smooth double-buffered 30FPS repaints.
 */
public class BuildingPanel extends JPanel {
    private final Building building;
    private static final int FLOOR_HEIGHT = 65;
    private static final int SHAFT_WIDTH = 95;
    private static final int PADDING_LEFT = 80;
    
    // Aesthetic Colors (Sleek Dark Mode Theme)
    private static final Color BG_COLOR = new Color(30, 41, 59);        // Slate 800
    private static final Color SHAFT_BG = new Color(15, 23, 42);         // Slate 900
    private static final Color FLOOR_LINE_COLOR = new Color(51, 65, 85); // Slate 700
    private static final Color TEXT_PRIMARY = new Color(248, 250, 252);  // Slate 50
    private static final Color TEXT_MUTED = new Color(148, 163, 184);    // Slate 400
    
    // Call Button Colors
    private static final Color BTN_OFF = new Color(71, 85, 105);        // Slate 600
    private static final Color BTN_ON = new Color(245, 158, 11);         // Amber 500
    
    // Elevator Accent Colors
    private static final Color ELEV_A_COLOR = new Color(16, 185, 129);  // Emerald 500 (Elevator A)
    private static final Color ELEV_B_COLOR = new Color(99, 102, 241);  // Indigo 500 (Elevator B)
    private static final Color ELEV_CABIN_BG = new Color(30, 41, 59, 220); // Glassy Slate
    
    // Passenger Colors
    private static final Color PASSENGER_STD = new Color(56, 189, 248);  // Light Sky Blue
    private static final Color PASSENGER_VIP = new Color(234, 179, 8);   // Gold

    public BuildingPanel(Building building) {
        this.building = building;
        int preferredHeight = building.getNumFloors() * FLOOR_HEIGHT + 40;
        int preferredWidth = PADDING_LEFT + (building.getElevators().size() * (SHAFT_WIDTH + 40)) + 150;
        
        setPreferredSize(new Dimension(preferredWidth, preferredHeight));
        setBackground(BG_COLOR);

        // Start animation repaint timer at 30 Frames Per Second (FPS)
        Timer repaintTimer = new Timer(33, e -> repaint());
        repaintTimer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        
        Graphics2D g2d = (Graphics2D) g;
        // Enable anti-aliasing for smooth rendering of text and rounded borders
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawBuildingGrid(g2d);
        drawWaitingPassengers(g2d);
        drawElevatorCabins(g2d);
    }

    /**
     * Draws shafts, floors lines, and floor indicators.
     */
    private void drawBuildingGrid(Graphics2D g2d) {
        int numFloors = building.getNumFloors();
        int panelHeight = getHeight();
        int totalElevators = building.getElevators().size();

        g2d.setFont(new Font("Segoe UI", Font.BOLD, 12));

        for (int i = 0; i < numFloors; i++) {
            // Draw floor level lines from bottom up
            int y = panelHeight - 20 - (i * FLOOR_HEIGHT);

            // 1. Floor Labels
            g2d.setColor(TEXT_PRIMARY);
            g2d.drawString("FLOOR " + i, 15, y - (FLOOR_HEIGHT / 2) + 5);

            // 2. Up & Down Call Buttons Indicator
            building.getLock().lock();
            try {
                boolean upActive = building.hasCall(i, Direction.UP);
                boolean downActive = building.hasCall(i, Direction.DOWN);

                // UP Call Button (triangle pointing up)
                g2d.setColor(upActive ? BTN_ON : BTN_OFF);
                int[] xPointsUp = { 20, 26, 14 };
                int[] yPointsUp = { y - FLOOR_HEIGHT + 15, y - FLOOR_HEIGHT + 23, y - FLOOR_HEIGHT + 23 };
                g2d.fillPolygon(xPointsUp, yPointsUp, 3);

                // DOWN Call Button (triangle pointing down)
                g2d.setColor(downActive ? BTN_ON : BTN_OFF);
                int[] xPointsDown = { 20, 26, 14 };
                int[] yPointsDown = { y - 15, y - 23, y - 23 };
                g2d.fillPolygon(xPointsDown, yPointsDown, 3);
            } finally {
                building.getLock().unlock();
            }

            // 3. Horizontal floor separation line
            g2d.setColor(FLOOR_LINE_COLOR);
            g2d.setStroke(new BasicStroke(1.5f));
            g2d.drawLine(0, y, getWidth(), y);
        }

        // Draw Vertical Elevator Shafts
        for (int eIdx = 0; eIdx < totalElevators; eIdx++) {
            int shaftX = PADDING_LEFT + eIdx * (SHAFT_WIDTH + 40);
            
            // Draw dark background shaft cavity
            g2d.setColor(SHAFT_BG);
            g2d.fillRect(shaftX, 0, SHAFT_WIDTH, panelHeight - 20);

            // Draw shaft border rails
            g2d.setColor(FLOOR_LINE_COLOR);
            g2d.drawRect(shaftX, 0, SHAFT_WIDTH, panelHeight - 20);
        }
    }

    /**
     * Draws waiting passenger avatars standing beside the shaft lines.
     */
    private void drawWaitingPassengers(Graphics2D g2d) {
        int numFloors = building.getNumFloors();
        int panelHeight = getHeight();

        building.getLock().lock();
        try {
            for (int f = 0; f < numFloors; f++) {
                int y = panelHeight - 20 - (f * FLOOR_HEIGHT);
                List<Passenger> floorPassengers = building.getPassengersAtFloorCopy(f);

                int passengerIndex = 0;
                for (Passenger p : floorPassengers) {
                    // Position them next to elevator shaft A (to the right of floor label, to the left of shaft)
                    int pX = PADDING_LEFT - 40 - (passengerIndex * 24);
                    int pY = y - (FLOOR_HEIGHT / 2) - 10;

                    // Draw passenger body circle
                    boolean isVIP = (p instanceof VIPResident);
                    g2d.setColor(isVIP ? PASSENGER_VIP : PASSENGER_STD);
                    g2d.fillOval(pX, pY, 20, 20);

                    // If VIP, draw a golden highlight outline ring
                    if (isVIP) {
                        g2d.setColor(Color.WHITE);
                        g2d.setStroke(new BasicStroke(1.5f));
                        g2d.drawOval(pX, pY, 20, 20);
                    }

                    // Render destination floor text inside avatar
                    g2d.setColor(Color.BLACK);
                    g2d.setFont(new Font("Segoe UI", Font.BOLD, 10));
                    g2d.drawString(String.valueOf(p.getDestFloor()), pX + (p.getDestFloor() >= 10 ? 4 : 7), pY + 14);

                    passengerIndex++;
                    // Cap horizontal drawing to prevent overlapping names
                    if (passengerIndex >= 3) {
                        g2d.setColor(TEXT_MUTED);
                        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                        g2d.drawString("+" + (floorPassengers.size() - 3), pX - 12, pY + 14);
                        break;
                    }
                }
            }
        } finally {
            building.getLock().unlock();
        }
    }

    /**
     * Renders elevators and passenger counts, doors sliding animations.
     */
    private void drawElevatorCabins(Graphics2D g2d) {
        int panelHeight = getHeight();
        List<Elevator> elevators = building.getElevators();

        for (int i = 0; i < elevators.size(); i++) {
            Elevator elevator = elevators.get(i);
            elevator.getLock().lock();
            
            try {
                double currentFloor = elevator.getCurrentFloor();
                ElevatorState state = elevator.getState();
                Direction dir = elevator.getDirection();
                List<Passenger> inside = elevator.getPassengersCopy();

                int shaftX = PADDING_LEFT + i * (SHAFT_WIDTH + 40);
                
                // Calculate y coordinate based on currentFloor double for smooth transition
                int elevY = (int) (panelHeight - 20 - (currentFloor * FLOOR_HEIGHT) - FLOOR_HEIGHT);

                // 1. Draw Elevator Car Body Frame
                RoundRectangle2D cabinFrame = new RoundRectangle2D.Double(
                        shaftX + 4, elevY + 4, SHAFT_WIDTH - 8, FLOOR_HEIGHT - 8, 8, 8);
                
                g2d.setColor(ELEV_CABIN_BG);
                g2d.fill(cabinFrame);

                // Draw accent color border depending on elevator (cyan vs indigo)
                Color accentColor = (i == 0) ? ELEV_A_COLOR : ELEV_B_COLOR;
                g2d.setColor(accentColor);
                g2d.setStroke(new BasicStroke(2.0f));
                g2d.draw(cabinFrame);

                // 2. Draw Inside Passengers as grid of small colored circles inside cabin
                int pIdx = 0;
                g2d.setFont(new Font("Segoe UI", Font.BOLD, 9));
                
                for (Passenger p : inside) {
                    // 2x3 Grid positioning inside the cabin
                    int col = pIdx % 3;
                    int row = pIdx / 3;
                    
                    int pX = shaftX + 12 + (col * 22);
                    int pY = elevY + 28 + (row * 16);

                    boolean isVIP = (p instanceof VIPResident);
                    g2d.setColor(isVIP ? PASSENGER_VIP : PASSENGER_STD);
                    g2d.fillOval(pX, pY, 13, 13);

                    g2d.setColor(Color.BLACK);
                    g2d.drawString(String.valueOf(p.getDestFloor()), pX + 4, pY + 10);
                    
                    pIdx++;
                    if (pIdx >= 6) break; // Maximum 6 displayed inside cabin graphically
                }

                // 3. Draw Header details (Cabin name, direction indicator)
                g2d.setFont(new Font("Segoe UI", Font.BOLD, 10));
                g2d.setColor(TEXT_PRIMARY);
                g2d.drawString(elevator.getId().replace("Elevator ", ""), shaftX + 10, elevY + 16);

                // Draw small direction arrow
                if (dir == Direction.UP) {
                    g2d.setColor(Color.GREEN);
                    g2d.drawString("▲", shaftX + SHAFT_WIDTH - 20, elevY + 16);
                } else if (dir == Direction.DOWN) {
                    g2d.setColor(Color.RED);
                    g2d.drawString("▼", shaftX + SHAFT_WIDTH - 20, elevY + 16);
                }

                // 4. Animating Sliding Doors
                double doorOpenRatio = 0.0; // 0.0 closed, 1.0 fully open
                if (state == ElevatorState.DOORS_OPENING) {
                    doorOpenRatio = 0.5; // mid-way opening
                } else if (state == ElevatorState.DOORS_OPEN) {
                    doorOpenRatio = 1.0; // fully open
                } else if (state == ElevatorState.DOORS_CLOSING) {
                    doorOpenRatio = 0.3; // mid-closing
                }

                // Draw Sliding Doors (two overlapping metallic silver plates)
                int doorWidth = (SHAFT_WIDTH - 12) / 2;
                int maxOffset = doorWidth - 3;
                int actualOffset = (int) (doorOpenRatio * maxOffset);

                g2d.setColor(new Color(100, 116, 139, 240)); // Slate 500 semi-transparent doors
                g2d.setStroke(new BasicStroke(1.0f));

                // Left door panel
                g2d.fillRect(shaftX + 6 - actualOffset, elevY + 22, doorWidth, FLOOR_HEIGHT - 28);
                g2d.setColor(Color.WHITE);
                g2d.drawRect(shaftX + 6 - actualOffset, elevY + 22, doorWidth, FLOOR_HEIGHT - 28);

                // Right door panel
                g2d.setColor(new Color(100, 116, 139, 240));
                g2d.fillRect(shaftX + 6 + doorWidth + actualOffset, elevY + 22, doorWidth, FLOOR_HEIGHT - 28);
                g2d.setColor(Color.WHITE);
                g2d.drawRect(shaftX + 6 + doorWidth + actualOffset, elevY + 22, doorWidth, FLOOR_HEIGHT - 28);

            } finally {
                elevator.getLock().unlock();
            }
        }
    }
}
