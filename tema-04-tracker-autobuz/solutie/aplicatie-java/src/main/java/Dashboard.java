
import com.google.gson.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

final class Dashboard extends JFrame {

    private static final Color BLUE = new Color(37, 99, 235);
    private static final Color GREEN = new Color(22, 163, 74);
    private static final Color BACKGROUND = new Color(245, 247, 250);

    private final Config cfg;
    private final TransportApi api;

    private final CardLayout layout = new CardLayout();
    private final JPanel content = new JPanel(layout);

    private final JComboBox<Option> lines = new JComboBox<>();
    private final JComboBox<Option> directions = new JComboBox<>();
    private final JComboBox<Option> stops = new JComboBox<>();

    private final JLabel summary = new JLabel();
    private final JLabel busLabel = new JLabel();
    private final JLabel distanceLabel = new JLabel("--");
    private final JLabel statusLabel = new JLabel();
    private final JLabel completedTrip = new JLabel();

    private final JButton boardedButton =
            new JButton("Am urcat în autobuz");

    private final AtomicBoolean monitoring =
            new AtomicBoolean(false);

    private final AtomicBoolean boarded =
            new AtomicBoolean(false);

    private Selection selection;

    private SwingWorker<Void, Void> worker;

    private boolean loadingDirections = false;
    private int loadedRoute = -1;
    private Option loadedDirection;

    Dashboard(Config cfg) {

        this.cfg = cfg;
        this.api = new TransportApi(cfg);

        setTitle("CTP Bus Tracker");
        setSize(650, 550);
        setMinimumSize(new Dimension(600, 500));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        content.add(createLinePanel(), "line");
        content.add(createDirectionPanel(), "direction");
        content.add(createStopPanel(), "stop");
        content.add(createConfirmationPanel(), "confirm");
        content.add(createMonitorPanel(), "monitor");
        content.add(createCompletedPanel(), "completed");

        add(content);

        loadLines();
    }

    private record Option(JsonObject data, String label) {

        @Override
        public String toString() {
            return label;
        }
    }


    private JPanel createPage(String title, String subtitle) {

        JPanel panel = new JPanel(new BorderLayout(15, 25));

        panel.setBackground(BACKGROUND);
        panel.setBorder(new EmptyBorder(30, 35, 30, 35));

        JPanel header = new JPanel();

        header.setOpaque(false);
        header.setLayout(
                new BoxLayout(header, BoxLayout.Y_AXIS)
        );

        JLabel heading = new JLabel(title);

        heading.setFont(
                new Font("SansSerif", Font.BOLD, 24)
        );

        JLabel description = new JLabel(subtitle);

        description.setFont(
                new Font("SansSerif", Font.PLAIN, 14)
        );

        description.setForeground(Color.GRAY);

        header.add(heading);
        header.add(Box.createVerticalStrut(10));
        header.add(description);

        panel.add(header, BorderLayout.NORTH);

        return panel;
    }

    private JButton button(String text, Runnable action) {

        JButton button = new JButton(text);

        button.setFont(
                new Font("SansSerif", Font.BOLD, 14)
        );

        button.setFocusPainted(false);
        button.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        button.setPreferredSize(new Dimension(150, 40));

        button.addActionListener(e -> action.run());

        return button;
    }

    private void stylePrimary(JButton button, Color color) {

        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
    }

    private JPanel navigation(
            String previous,
            String nextText,
            Runnable nextAction
    ) {

        JPanel panel = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0)
        );

        panel.setOpaque(false);

        JButton cancel = button(
                "Anulează",
                this::closeApplication
        );

        panel.add(cancel);

        if (previous != null) {

            JButton back = button(
                    "Înapoi",
                    () -> layout.show(content, previous)
            );

            panel.add(back);
        }

        JButton next = button(nextText, nextAction);

        stylePrimary(next, BLUE);

        panel.add(next);

        return panel;
    }

    private JPanel selectionField(JComboBox<Option> combo) {

        JPanel panel = new JPanel(new GridBagLayout());

        panel.setOpaque(false);

        combo.setFont(
                new Font("SansSerif", Font.PLAIN, 16)
        );

        combo.setPreferredSize(new Dimension(450, 45));

        combo.setMaximumRowCount(15);

        panel.add(combo);

        return panel;
    }


    private JPanel createLinePanel() {

        JPanel panel = createPage(
                "Cu ce autobuz vrei să mergi?",
                "Pasul 1 din 4 - Selectează linia"
        );

        panel.add(
                selectionField(lines),
                BorderLayout.CENTER
        );

        panel.add(
                navigation(
                        null,
                        "Continuă",
                        this::loadDirections
                ),
                BorderLayout.SOUTH
        );

        return panel;
    }


    private JPanel createDirectionPanel() {

        JPanel panel = createPage(
                "În ce direcție mergi?",
                "Pasul 2 din 4 - Selectează direcția"
        );

        panel.add(
                selectionField(directions),
                BorderLayout.CENTER
        );

        panel.add(
                navigation(
                        "line",
                        "Continuă",
                        this::loadStops
                ),
                BorderLayout.SOUTH
        );

        return panel;
    }


    private JPanel createStopPanel() {

        JPanel panel = createPage(
                "De la ce stație urci?",
                "Pasul 3 din 4 - Selectează stația"
        );

        panel.add(
                selectionField(stops),
                BorderLayout.CENTER
        );

        panel.add(
                navigation(
                        "direction",
                        "Continuă",
                        this::confirmSelection
                ),
                BorderLayout.SOUTH
        );

        return panel;
    }


    private JPanel createConfirmationPanel() {

        JPanel panel = createPage(
                "Verifică selecția",
                "Pasul 4 din 4 - Confirmă călătoria"
        );

        summary.setFont(
                new Font("SansSerif", Font.PLAIN, 18)
        );

        panel.add(summary, BorderLayout.CENTER);

        panel.add(
                navigation(
                        "stop",
                        "Pornește",
                        this::startMonitoring
                ),
                BorderLayout.SOUTH
        );

        return panel;
    }

    private JPanel createMonitorPanel() {

        JPanel panel = createPage(
                "Monitorizare în timp real",
                "Urmărește apropierea autobuzului"
        );

        JPanel body = new JPanel();

        body.setOpaque(false);

        body.setLayout(
                new BoxLayout(body, BoxLayout.Y_AXIS)
        );

        busLabel.setFont(
                new Font("SansSerif", Font.BOLD, 18)
        );

        JLabel distanceTitle = new JLabel(
                "Distanța până la stație"
        );

        distanceTitle.setFont(
                new Font("SansSerif", Font.PLAIN, 14)
        );

        distanceLabel.setFont(
                new Font("SansSerif", Font.BOLD, 46)
        );

        distanceLabel.setForeground(BLUE);

        statusLabel.setFont(
                new Font("SansSerif", Font.PLAIN, 16)
        );

        statusLabel.setText(
                "Se așteaptă poziția autobuzului..."
        );

        boardedButton.setFont(
                new Font("SansSerif", Font.BOLD, 16)
        );

        stylePrimary(boardedButton, GREEN);

        boardedButton.setFocusPainted(false);

        boardedButton.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        boardedButton.setMaximumSize(
                new Dimension(300, 45)
        );

        boardedButton.setVisible(false);

        boardedButton.addActionListener(e -> {

            if (monitoring.get()) {

                boarded.set(true);

                boardedButton.setEnabled(false);

                statusLabel.setText(
                        "Se confirmă urcarea..."
                );
            }
        });

        body.add(busLabel);
        body.add(Box.createVerticalStrut(25));

        body.add(distanceTitle);
        body.add(distanceLabel);

        body.add(Box.createVerticalStrut(15));

        body.add(statusLabel);

        body.add(Box.createVerticalStrut(20));

        body.add(boardedButton);

        panel.add(body, BorderLayout.CENTER);

        JButton cancel = button(
                "Anulează monitorizarea",
                this::cancelMonitoring
        );

        panel.add(cancel, BorderLayout.SOUTH);

        return panel;
    }


    private JPanel createCompletedPanel() {

        JPanel panel = createPage(
                "Călătoria s-a încheiat!",
                "Urcarea în autobuz a fost confirmată."
        );

        JPanel body = new JPanel();

        body.setOpaque(false);

        body.setLayout(
                new BoxLayout(body, BoxLayout.Y_AXIS)
        );

        JLabel success = new JLabel("✓");

        success.setFont(
                new Font("SansSerif", Font.BOLD, 60)
        );

        success.setForeground(GREEN);

        success.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        JLabel message = new JLabel(
                "Călătorie plăcută!"
        );

        message.setFont(
                new Font("SansSerif", Font.BOLD, 26)
        );

        message.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        completedTrip.setFont(
                new Font("SansSerif", Font.PLAIN, 16)
        );

        completedTrip.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        JLabel question = new JLabel(
                "Dorești să începi o nouă călătorie?"
        );

        question.setFont(
                new Font("SansSerif", Font.PLAIN, 16)
        );

        question.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        body.add(success);
        body.add(Box.createVerticalStrut(10));

        body.add(message);
        body.add(Box.createVerticalStrut(25));

        body.add(completedTrip);
        body.add(Box.createVerticalStrut(25));

        body.add(question);

        panel.add(body, BorderLayout.CENTER);

        JPanel buttons = new JPanel(
                new GridLayout(1, 2, 15, 0)
        );

        buttons.setOpaque(false);

        JButton cancel = button(
                "Anulează",
                this::closeApplication
        );

        JButton newTrip = button(
                "Călătorie nouă",
                this::resetTrip
        );

        stylePrimary(newTrip, BLUE);

        buttons.add(cancel);
        buttons.add(newTrip);

        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }


    private Option selected(JComboBox<Option> combo) {

        return (Option) combo.getSelectedItem();
    }

    private String str(JsonObject object, String key) {

        return ConsoleSelection.str(object, key);
    }

    private void showWarning(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Atenție",
                JOptionPane.WARNING_MESSAGE
        );
    }


    private void loadLines() {

        lines.setEnabled(false);

        new SwingWorker<JsonArray, Void>() {

            @Override
            protected JsonArray doInBackground()
                    throws Exception {

                return api.api("lines")
                        .getAsJsonArray("lines");
            }

            @Override
            protected void done() {

                try {

                    JsonArray array = get();

                    lines.removeAllItems();

                    for (JsonElement element : array) {

                        JsonObject line =
                                element.getAsJsonObject();

                        lines.addItem(new Option(
                                line,
                                str(line, "line")
                                        + " - "
                                        + str(line, "name")
                        ));
                    }

                    lines.setSelectedIndex(-1);

                    if (lines.getItemCount() == 0) {

                        showWarning(
                                "Nu există linii disponibile."
                        );
                    }

                } catch (Exception e) {

                    showError(e);

                } finally {

                    lines.setEnabled(true);
                }
            }

        }.execute();
    }


    private void loadDirections() {

        if (loadingDirections) {
            return;
        }

        Option line = selected(lines);

        if (line == null) {

            showWarning("Selectează mai întâi o linie.");

            return;
        }

        int route = line.data()
                .get("route_id")
                .getAsInt();

        // Păstrăm selecția dacă linia nu s-a schimbat.
        if (route == loadedRoute
                && directions.getItemCount() > 0) {

            layout.show(content, "direction");

            return;
        }

        loadingDirections = true;

        lines.setEnabled(false);

        new SwingWorker<JsonArray, Void>() {

            @Override
            protected JsonArray doInBackground()
                    throws Exception {

                return api.api("line?route_id=" + route)
                        .getAsJsonArray("directions");
            }

            @Override
            protected void done() {

                try {

                    JsonArray array = get();

                    directions.removeAllItems();
                    stops.removeAllItems();

                    for (JsonElement element : array) {

                        JsonObject direction =
                                element.getAsJsonObject();

                        directions.addItem(new Option(
                                direction,
                                str(direction, "headsign")
                        ));
                    }

                    directions.setSelectedIndex(-1);

                    loadedRoute = route;
                    loadedDirection = null;

                    if (directions.getItemCount() == 0) {

                        showWarning(
                                "Nu există direcții disponibile."
                        );

                        return;
                    }

                    layout.show(content, "direction");

                } catch (Exception e) {

                    showError(e);

                } finally {

                    loadingDirections = false;

                    lines.setEnabled(true);
                }
            }

        }.execute();
    }


    private void loadStops() {

        Option direction = selected(directions);

        if (direction == null) {

            showWarning("Selectează o direcție.");

            return;
        }

        if (direction != loadedDirection) {

            stops.removeAllItems();

            JsonArray array = direction.data()
                    .getAsJsonArray("stops");

            for (JsonElement element : array) {

                JsonObject stop =
                        element.getAsJsonObject();

                stops.addItem(new Option(
                        stop,
                        str(stop, "name")
                ));
            }

            stops.setSelectedIndex(-1);

            loadedDirection = direction;
        }

        if (stops.getItemCount() == 0) {

            showWarning(
                    "Nu există stații disponibile."
            );

            return;
        }

        layout.show(content, "stop");
    }


    private void confirmSelection() {

        Option line = selected(lines);
        Option direction = selected(directions);
        Option stop = selected(stops);

        if (line == null
                || direction == null
                || stop == null) {

            showWarning(
                    "Completează toate selecțiile."
            );

            return;
        }

        selection = new Selection(

                line.data()
                        .get("route_id")
                        .getAsInt(),

                str(direction.data(), "trip_id"),

                stop.data()
                        .get("lat")
                        .getAsDouble(),

                stop.data()
                        .get("lon")
                        .getAsDouble(),

                str(stop.data(), "name")
        );

        summary.setText(
                "<html>"
                        + "<b>Linia:</b> "
                        + line.label()

                        + "<br><br><b>Direcția:</b> "
                        + direction.label()

                        + "<br><br><b>Stația:</b> "
                        + stop.label()

                        + "</html>"
        );

        layout.show(content, "confirm");
    }


    private void startMonitoring() {

        if (selection == null) {
            return;
        }

        if (worker != null && !worker.isDone()) {

            showWarning(
                    "Se închide monitorizarea anterioară. "
                            + "Încearcă din nou."
            );

            return;
        }

        Selection currentSelection = selection;

        monitoring.set(true);
        boarded.set(false);

        boardedButton.setVisible(false);
        boardedButton.setEnabled(true);

        distanceLabel.setText("--");

        statusLabel.setForeground(Color.DARK_GRAY);

        statusLabel.setText(
                "Se așteaptă poziția autobuzului..."
        );

        busLabel.setText(
                "<html>"

                        + "Linia: "
                        + selected(lines).label()

                        + "<br>Spre: "
                        + selected(directions).label()

                        + "<br>Stația: "
                        + currentSelection.name()

                        + "</html>"
        );

        completedTrip.setText(
                "<html>"

                        + "<b>Linia:</b> "
                        + selected(lines).label()

                        + "<br><br><b>Direcția:</b> "
                        + selected(directions).label()

                        + "<br><br><b>Stația:</b> "
                        + currentSelection.name()

                        + "</html>"
        );

        layout.show(content, "monitor");

        worker = new SwingWorker<>() {

            @Override
            protected Void doInBackground()
                    throws Exception {

                VehicleTracker tracker =
                        new VehicleTracker(
                                currentSelection,
                                new HaversineDistance()
                        );

                VehicleFeed feed =
                        new RabbitVehicleFeed(cfg);

                TrackerLink link =
                        new MqttTrackerLink(cfg);

                String session =
                        UUID.randomUUID().toString();

                try (feed; link) {


                    link.start(
                            session,
                            () -> boarded.set(true)
                    );

                    feed.start(tracker::accept);

                    System.out.println(
                            "Monitorizarea a început."
                    );

                    while (monitoring.get()) {

                        double distance =
                                tracker.nearest();

                        TrackerState state =
                                TrackerState.from(
                                        distance,
                                        boarded.get()
                                );

                        link.publish(
                                session,
                                state.name()
                        );

                        System.out.printf(
                                "%s | %s | %s%n",
                                currentSelection.name(),
                                state,
                                distance < 0
                                        ? "--"
                                        : Math.round(distance) + " m"
                        );


                        SwingUtilities.invokeLater(() -> {

                            if (monitoring.get()) {

                                updateDashboard(
                                        distance,
                                        state
                                );
                            }
                        });

                        if (state == TrackerState.BOARDED) {

                            System.out.println(
                                    "Urcare confirmată!"
                            );

                            break;
                        }

                        Thread.sleep(2000);
                    }


                    if (!monitoring.get()) {

                        link.publish(
                                session,
                                TrackerState.from(-1, false)
                                        .name()
                        );
                    }
                }

                return null;
            }

            @Override
            protected void done() {

                try {

                    get();

                    boolean completed =
                            monitoring.get() && boarded.get();

                    monitoring.set(false);

                    if (completed) {

                        boardedButton.setVisible(false);

                        layout.show(content, "completed");
                    }

                } catch (Exception e) {

                    boolean wasMonitoring =
                            monitoring.getAndSet(false);

                    if (wasMonitoring) {

                        showError(e);

                        layout.show(content, "confirm");
                    }
                }

                System.out.println(
                        "Monitorizarea s-a încheiat."
                );
            }
        };

        worker.execute();
    }

    private void updateDashboard(
            double distance,
            TrackerState state
    ) {

        if (state == TrackerState.BOARDED) {

            boardedButton.setVisible(false);

            statusLabel.setForeground(GREEN);

            statusLabel.setText(
                    "Urcare confirmată!"
            );

            return;
        }

        if (boarded.get()) {

            boardedButton.setEnabled(false);

            statusLabel.setText(
                    "Se confirmă urcarea..."
            );

            return;
        }

        statusLabel.setForeground(Color.DARK_GRAY);

        if (distance < 0) {

            distanceLabel.setText("--");

            statusLabel.setText(
                    "Se așteaptă poziția autobuzului..."
            );

            boardedButton.setVisible(false);

            return;
        }

        distanceLabel.setText(
                Math.round(distance) + " m"
        );

        if (distance < 300) {

            statusLabel.setText(
                    "Pregătește-te de urcare!"
            );

            statusLabel.setForeground(GREEN);

            boardedButton.setVisible(true);
            boardedButton.setEnabled(true);

        } else if (distance <= 1000) {

            statusLabel.setText(
                    "Autobuzul se apropie."
            );

            boardedButton.setVisible(false);

        } else {

            statusLabel.setText(
                    "Autobuzul este pe traseu."
            );

            boardedButton.setVisible(false);
        }

        content.revalidate();
        content.repaint();
    }

    private void cancelMonitoring() {

        int answer = JOptionPane.showConfirmDialog(
                this,
                "Dorești să anulezi monitorizarea?",
                "Anulare",
                JOptionPane.YES_NO_OPTION
        );

        if (answer == JOptionPane.YES_OPTION) {

            monitoring.set(false);

            boardedButton.setVisible(false);

            layout.show(content, "confirm");
        }
    }

    private void resetTrip() {

        monitoring.set(false);
        boarded.set(false);

        selection = null;

        loadedRoute = -1;
        loadedDirection = null;

        lines.setSelectedIndex(-1);

        directions.removeAllItems();
        stops.removeAllItems();

        distanceLabel.setText("--");

        statusLabel.setForeground(Color.DARK_GRAY);

        statusLabel.setText(
                "Se așteaptă poziția autobuzului..."
        );

        boardedButton.setVisible(false);
        boardedButton.setEnabled(true);

        summary.setText("");
        completedTrip.setText("");
        busLabel.setText("");

        layout.show(content, "line");
    }


    private void closeApplication() {

        monitoring.set(false);

        if (worker != null && !worker.isDone()) {

            setEnabled(false);

            Timer timer = new Timer(200, null);

            timer.addActionListener(e -> {

                if (worker.isDone()) {

                    timer.stop();

                    dispose();
                }
            });

            timer.start();

        } else {

            dispose();
        }
    }


    private void showError(Exception e) {

        e.printStackTrace();

        JOptionPane.showMessageDialog(
                this,
                "Conexiune indisponibilă. Încearcă din nou.",
                "Eroare",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
