import javax.swing.SwingUtilities;

public class FleetSimulatorApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new MainWindow();
        });
    }
}
