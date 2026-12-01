import com.rabbitmq.client.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Consumer;
import java.util.concurrent.atomic.AtomicLong;
final class RabbitVehicleFeed implements VehicleFeed {

    private final Config cfg;
    private final AtomicLong receivedMessages =
            new AtomicLong(0);
    private Connection conn;
    private Channel ch;

    RabbitVehicleFeed(Config cfg) {
        this.cfg = cfg;
    }

    @Override
    public void start(Consumer<String> consumer) throws Exception {

        ConnectionFactory factory = new ConnectionFactory();

        factory.setHost(cfg.RABBIT_HOST);
        factory.setPort(cfg.RABBIT_PORT);
        factory.setUsername(cfg.RABBIT_USER);
        factory.setPassword(cfg.RABBIT_PASSWORD);
        factory.setVirtualHost(cfg.RABBIT_VHOST);

        factory.setAutomaticRecoveryEnabled(true);
        conn = factory.newConnection();
        ch = conn.createChannel();


        ch.exchangeDeclarePassive(cfg.RABBIT_EXCHANGE);


        String queue = ch.queueDeclare(
                cfg.RABBIT_QUEUE,
                false,
                true,
                true,
                Map.of("x-message-ttl", 30000)
        ).getQueue();


        ch.queueBind(queue, cfg.RABBIT_EXCHANGE, "");

        System.out.println("Coada proprie: " + queue);

        ch.basicConsume(
                queue,
                true,
                (tag, msg) -> {

                    String json = new String(
                            msg.getBody(),
                            StandardCharsets.UTF_8
                    );

                    long count = receivedMessages.incrementAndGet();

                    if (count == 1 || count % 100 == 0) {
                        System.out.println(
                                "[RabbitMQ] Mesaje primite: " + count
                        );
                    }

                    consumer.accept(json);
                },
                tag -> {}
        );

    }

    @Override
    public void close() throws Exception {

        try {
            if (ch != null && ch.isOpen()) {
                ch.close();
            }
        } finally {
            if (conn != null && conn.isOpen()) {
                conn.close();
            }
        }
    }
}