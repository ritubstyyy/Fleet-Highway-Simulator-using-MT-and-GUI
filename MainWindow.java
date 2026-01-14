import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;

public class MainWindow extends JFrame {

    private static final int VEHICLE_COUNT = 3;

    private Highway highway;
    private final List<Vehicle> vehicles = new ArrayList<>();
    private final List<Thread> vehicleThreads = new ArrayList<>();

    // Top metrics
    private JLabel totalDistanceLabel;
    private JLabel totalVehicleMileageLabel;
    private JLabel diffLabel;
    private JCheckBox syncCheckBox;

    // Per-vehicle UI
    private JLabel[] vehicleIdLabels;
    private JLabel[] vehicleMileageLabels;
    private JLabel[] vehicleStatusLabels;
    private JProgressBar[] vehicleFuelBars;
    private JButton[] vehicleRefuelButtons;

    // Control buttons
    private JButton startButton;
    private JButton pauseButton;
    private JButton resumeButton;
    private JButton stopButton;

    // Log area
    private JTextArea logArea;

    // Swing timer for refreshing GUI
    private Timer guiUpdateTimer;

    // Colors for dark theme
    private static final Color BG_DARK = new Color(30, 30, 30);
    private static final Color BG_DARKER = new Color(25, 25, 25);
    private static final Color BG_PANEL = new Color(37, 37, 38);
    private static final Color BG_CARD = new Color(45, 45, 48);
    private static final Color BORDER_COLOR = new Color(62, 62, 66);
    private static final Color TEXT_PRIMARY = new Color(241, 241, 241);
    private static final Color TEXT_SECONDARY = new Color(200, 200, 200);
    private static final Color ACCENT_BLUE = new Color(0, 122, 204);

    public MainWindow() {
        super("Fleet Highway Simulator");

        initComponents();
        layoutComponents();
        registerEventHandlers();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        pack();
        setLocationRelativeTo(null); // center
        setVisible(true);
    }

    private void initComponents() {
        highway = new Highway();

        // Metrics
        totalDistanceLabel = new JLabel("Total Highway Distance: 0 km");
        totalVehicleMileageLabel = new JLabel("Sum of Vehicle Mileages: 0 km");
        diffLabel = new JLabel("Difference: 0 km");
        syncCheckBox = new JCheckBox("Use Synchronization (Fix Race Condition)");
        syncCheckBox.setSelected(false); // start with race condition

        Font metricFont = totalDistanceLabel.getFont().deriveFont(Font.BOLD, 13f);
        totalDistanceLabel.setFont(metricFont);
        totalVehicleMileageLabel.setFont(metricFont);
        diffLabel.setFont(metricFont);

        totalDistanceLabel.setForeground(TEXT_PRIMARY);
        totalVehicleMileageLabel.setForeground(TEXT_PRIMARY);
        diffLabel.setForeground(TEXT_PRIMARY);

        syncCheckBox.setForeground(TEXT_PRIMARY);
        syncCheckBox.setBackground(BG_PANEL);

        startButton = new JButton("Start");
        pauseButton = new JButton("Pause");
        resumeButton = new JButton("Resume");
        stopButton = new JButton("Stop");

        styleButton(startButton);
        styleButton(pauseButton);
        styleButton(resumeButton);
        styleButton(stopButton);

        pauseButton.setEnabled(false);
        resumeButton.setEnabled(false);
        stopButton.setEnabled(false);

        vehicleIdLabels = new JLabel[VEHICLE_COUNT];
        vehicleMileageLabels = new JLabel[VEHICLE_COUNT];
        vehicleStatusLabels = new JLabel[VEHICLE_COUNT];
        vehicleFuelBars = new JProgressBar[VEHICLE_COUNT];
        vehicleRefuelButtons = new JButton[VEHICLE_COUNT];

        for (int i = 0; i < VEHICLE_COUNT; i++) {
            vehicleIdLabels[i] = new JLabel("V" + (i + 1));
            vehicleMileageLabels[i] = new JLabel("0 km");
            vehicleStatusLabels[i] = new JLabel("Not started");

            vehicleIdLabels[i].setForeground(TEXT_PRIMARY);
            vehicleMileageLabels[i].setForeground(TEXT_SECONDARY);
            vehicleStatusLabels[i].setForeground(TEXT_SECONDARY);

            vehicleFuelBars[i] = new JProgressBar(0, 100);
            vehicleFuelBars[i].setStringPainted(true);
            vehicleFuelBars[i].setValue(0);
            vehicleFuelBars[i].setForeground(ACCENT_BLUE);
            vehicleFuelBars[i].setBackground(BG_DARKER);
            vehicleFuelBars[i].setBorder(BorderFactory.createLineBorder(BORDER_COLOR));

            vehicleRefuelButtons[i] = new JButton("Refuel");
            styleButton(vehicleRefuelButtons[i]);
            vehicleRefuelButtons[i].setEnabled(false);
        }

        logArea = new JTextArea(6, 40);
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setBackground(BG_DARKER);
        logArea.setForeground(TEXT_SECONDARY);
        logArea.setCaretColor(TEXT_PRIMARY);
        logArea.setSelectedTextColor(BG_DARKER);
        logArea.setSelectionColor(ACCENT_BLUE);

        guiUpdateTimer = new Timer(500, e -> updateGuiFromModel());
    }

    private void layoutComponents() {
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(BG_DARK);

        // ----- TITLE + METRICS -----
        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));
        titlePanel.setBackground(BG_PANEL);

        JLabel titleLabel = new JLabel("Fleet Highway Simulator", SwingConstants.LEFT);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        titleLabel.setForeground(TEXT_PRIMARY);

        titlePanel.add(titleLabel, BorderLayout.WEST);
        titlePanel.add(syncCheckBox, BorderLayout.EAST);

        // Metrics panel
        JPanel metricsPanel = new JPanel(new GridLayout(1, 3, 10, 0));
        metricsPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 10, 10));
        metricsPanel.setBackground(BG_DARK);

        metricsPanel.add(totalDistanceLabel);
        metricsPanel.add(totalVehicleMileageLabel);
        metricsPanel.add(diffLabel);

        JPanel northPanel = new JPanel(new BorderLayout());
        northPanel.setBackground(BG_DARK);
        northPanel.add(titlePanel, BorderLayout.NORTH);
        northPanel.add(metricsPanel, BorderLayout.SOUTH);

        add(northPanel, BorderLayout.NORTH);

        // ----- VEHICLE CARDS -----
        JPanel vehicleCardsPanel = new JPanel();
        vehicleCardsPanel.setLayout(new BoxLayout(vehicleCardsPanel, BoxLayout.Y_AXIS));
        vehicleCardsPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        vehicleCardsPanel.setBackground(BG_DARK);

        for (int i = 0; i < VEHICLE_COUNT; i++) {
            vehicleCardsPanel.add(createVehicleCard(i));
            vehicleCardsPanel.add(Box.createRigidArea(new Dimension(0, 8)));
        }

        JScrollPane centerScrollPane = new JScrollPane(vehicleCardsPanel);
        centerScrollPane.getVerticalScrollBar().setUnitIncrement(12);
        centerScrollPane.setBorder(BorderFactory.createEmptyBorder());
        centerScrollPane.getViewport().setBackground(BG_DARK);
        centerScrollPane.setBackground(BG_DARK);

        add(centerScrollPane, BorderLayout.CENTER);

        // ----- CONTROLS + LOG -----
        JPanel controlsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        controlsPanel.setBackground(BG_DARK);
        controlsPanel.add(startButton);
        controlsPanel.add(pauseButton);
        controlsPanel.add(resumeButton);
        controlsPanel.add(stopButton);

        JPanel logPanel = new JPanel(new BorderLayout());
        logPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                "Event Log",
                0, 0,
                new Font("SansSerif", Font.PLAIN, 12),
                TEXT_SECONDARY
        ));
        logPanel.setBackground(BG_DARK);

        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createEmptyBorder());
        logScroll.getViewport().setBackground(BG_DARKER);
        logScroll.setBackground(BG_DARKER);
        logPanel.add(logScroll, BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        southPanel.setBackground(BG_DARK);
        southPanel.add(controlsPanel, BorderLayout.NORTH);
        southPanel.add(logPanel, BorderLayout.CENTER);

        add(southPanel, BorderLayout.SOUTH);
    }

    private JPanel createVehicleCard(int index) {
        JPanel card = new JPanel(new BorderLayout(10, 5));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));
        card.setBackground(BG_CARD);

        // Left: ID + status
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);

        JLabel idLabel = vehicleIdLabels[index];
        idLabel.setFont(new Font("SansSerif", Font.BOLD, 16));

        JLabel statusLabel = vehicleStatusLabels[index];
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));

        left.add(idLabel);
        left.add(Box.createRigidArea(new Dimension(0, 4)));
        left.add(statusLabel);

        // Center: mileage + fuel bar
        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setOpaque(false);

        JLabel mileageLabel = vehicleMileageLabels[index];
        mileageLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));

        JProgressBar fuelBar = vehicleFuelBars[index];

        center.add(mileageLabel);
        center.add(Box.createRigidArea(new Dimension(0, 4)));
        center.add(fuelBar);

        // Right: action button
        JPanel right = new JPanel();
        right.setOpaque(false);
        right.add(vehicleRefuelButtons[index]);

        card.add(left, BorderLayout.WEST);
        card.add(center, BorderLayout.CENTER);
        card.add(right, BorderLayout.EAST);

        return card;
    }

    private void registerEventHandlers() {
        syncCheckBox.addActionListener(e -> {
            boolean useSync = syncCheckBox.isSelected();
            highway.setUseSync(useSync);
            log("Synchronization " + (useSync ? "ENABLED" : "DISABLED") + ".");
        });

        startButton.addActionListener(this::onStartClicked);
        pauseButton.addActionListener(this::onPauseClicked);
        resumeButton.addActionListener(this::onResumeClicked);
        stopButton.addActionListener(this::onStopClicked);

        for (int i = 0; i < VEHICLE_COUNT; i++) {
            final int index = i;
            vehicleRefuelButtons[i].addActionListener(e -> onRefuelClicked(index));
        }
    }

    private void onStartClicked(ActionEvent event) {
        startButton.setEnabled(false);
        pauseButton.setEnabled(true);
        resumeButton.setEnabled(false);
        stopButton.setEnabled(true);

        for (JButton refuelButton : vehicleRefuelButtons) {
            refuelButton.setEnabled(true);
        }

        // Reset highway and vehicles
        highway = new Highway();
        highway.setUseSync(syncCheckBox.isSelected());

        vehicles.clear();
        vehicleThreads.clear();

        int initialFuel = 30;      // more fuel so it runs longer
        int fuelConsumption = 1;

        for (int i = 0; i < VEHICLE_COUNT; i++) {
            Vehicle v = new Vehicle("V" + (i + 1), initialFuel, fuelConsumption, highway);
            vehicles.add(v);
            Thread t = new Thread(v, v.getId());
            vehicleThreads.add(t);
            t.start();
        }

        log("Simulation started with " + VEHICLE_COUNT + " vehicles.");
        guiUpdateTimer.start();
    }

    private void onPauseClicked(ActionEvent event) {
        for (Vehicle v : vehicles) {
            v.pauseVehicle();
        }
        pauseButton.setEnabled(false);
        resumeButton.setEnabled(true);
        log("Simulation paused.");
    }

    private void onResumeClicked(ActionEvent event) {
        for (Vehicle v : vehicles) {
            v.resumeVehicle();
        }
        pauseButton.setEnabled(true);
        resumeButton.setEnabled(false);
        log("Simulation resumed.");
    }

    private void onStopClicked(ActionEvent event) {
        for (Vehicle v : vehicles) {
            v.stopVehicle();
        }
        guiUpdateTimer.stop();

        pauseButton.setEnabled(false);
        resumeButton.setEnabled(false);
        stopButton.setEnabled(false);
        startButton.setEnabled(true);

        for (JButton refuelButton : vehicleRefuelButtons) {
            refuelButton.setEnabled(false);
        }

        log("Simulation stopped.");
    }

    private void onRefuelClicked(int index) {
        if (index >= 0 && index < vehicles.size()) {
            Vehicle v = vehicles.get(index);
            v.refuel(20); // add fuel
            log("Refueled " + v.getId() + " by 20 units.");
        }
    }

    private void updateGuiFromModel() {
        if (vehicles.isEmpty()) {
            return;
        }

        int sumMileage = 0;

        for (int i = 0; i < vehicles.size(); i++) {
            Vehicle v = vehicles.get(i);

            int mileage = v.getMileage();
            int fuel = v.getFuel();
            VehicleStatus status = v.getStatus();

            sumMileage += mileage;

            vehicleMileageLabels[i].setText(mileage + " km");

            int displayFuel = Math.min(Math.max(fuel, 0), 100);
            vehicleFuelBars[i].setValue(displayFuel);
            vehicleFuelBars[i].setString("Fuel: " + fuel);

            vehicleStatusLabels[i].setText(status.toString());
            vehicleStatusLabels[i].setForeground(colorForStatus(status));
        }

        int total = highway.getHighwayDistance();
        totalDistanceLabel.setText("Total Highway Distance: " + total + " km");
        totalVehicleMileageLabel.setText("Sum of Vehicle Mileages: " + sumMileage + " km");
        diffLabel.setText("Difference: " + (total - sumMileage) + " km");
    }

    private Color colorForStatus(VehicleStatus status) {
        switch (status) {
            case RUNNING:
                return new Color(0, 220, 130);          // bright green
            case PAUSED:
                return new Color(255, 190, 80);         // warm orange
            case OUT_OF_FUEL:
                return new Color(255, 85, 85);          // bright red
            case STOPPED:
            default:
                return new Color(150, 150, 150);        // gray
        }
    }

    private void log(String message) {
        logArea.append(message + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private void styleButton(JButton button) {
        button.setFocusPainted(false);
        button.setBackground(BG_PANEL);
        button.setForeground(TEXT_PRIMARY);
        button.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
    }
}
