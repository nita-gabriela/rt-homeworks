public final class Config {

    public final String API_URL =
            "https://control.aut.utcluj.ro/publictransport/api";

    public final String API_KEY = Secrets.API_KEY;



    public final String RABBIT_USER = Secrets.RABBIT_USER;
    public final String RABBIT_PASSWORD = Secrets.RABBIT_PASSWORD;
    public final String RABBIT_VHOST = "/";

    public final String STUDENT = "nita-gabriela";

    public final String RABBIT_HOST = "control.aut.utcluj.ro";
    public final int RABBIT_PORT = 11156;
    public final String RABBIT_EXCHANGE = "cluj.vehicles";
    public final String RABBIT_QUEUE = STUDENT + ".vehicles";
    public final String MQTT_BROKER =
            "tcp://control.aut.utcluj.ro:11188";

    public final String MQTT_USER = "";
    public final String MQTT_PASSWORD = "";


    public final String MQTT_COMMAND_TOPIC =
            "ssatr/" + STUDENT + "/tracker/commands";

    public final String MQTT_BOOT_TOPIC =
            "ssatr/" + STUDENT + "/tracker/boot";

    public Config() {
    }
}