import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import java.util.UUID;
import java.nio.charset.StandardCharsets;

final class MqttTrackerLink implements TrackerLink {

    private final Config cfg;
    private MqttClient mqtt;

    MqttTrackerLink(Config cfg) {
        this.cfg = cfg;
    }

    @Override
    public void start(String session, Runnable onBoarded)
            throws Exception {

        if (!cfg.STUDENT.matches("[A-Za-z0-9_-]+")
                || cfg.STUDENT.equals("COMPLETEAZA")) {
            throw new IllegalArgumentException(
                    "Identificator student invalid"
            );
        }

        mqtt = new MqttClient(
                cfg.MQTT_BROKER,
                "java-" + UUID.randomUUID(),
                new MemoryPersistence()
        );

        MqttConnectOptions opt = new MqttConnectOptions();

        opt.setAutomaticReconnect(true);
        opt.setCleanSession(false);

        if (!cfg.MQTT_USER.isBlank()) {
            opt.setUserName(cfg.MQTT_USER);
            opt.setPassword(
                    cfg.MQTT_PASSWORD.toCharArray()
            );
        }

        mqtt.connect(opt);

        mqtt.subscribe(
                cfg.MQTT_BOOT_TOPIC,
                1,
                (topic, msg) -> {
                    String payload = new String(
                            msg.getPayload(),
                            StandardCharsets.UTF_8
                    );

                    if (session.equals(payload)) {
                        onBoarded.run();
                    }
                }
        );
    }

    @Override
    public void publish(String session, String state) {

        String payload = session + "|" + state;

        if (mqtt != null && mqtt.isConnected()) {
            try {
                mqtt.publish(
                        cfg.MQTT_COMMAND_TOPIC,
                        payload.getBytes(StandardCharsets.UTF_8),
                        1,
                        false
                );
            } catch (MqttException e) {
                System.err.println(e.getMessage());
            }
        }
    }

    @Override
    public void close() throws Exception {

        if (mqtt != null) {
            try {
                if (mqtt.isConnected()) {
                    mqtt.disconnect();
                }
            } finally {
                mqtt.close();
            }
        }
    }
}