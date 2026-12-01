import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            Config cfg = new Config();

            Dashboard dashboard = new Dashboard(cfg);

            dashboard.setVisible(true);
        });
    }
}