import com.google.gson.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;

final class TransportApi {

    private final Config cfg;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    TransportApi(Config cfg) {
        this.cfg = cfg;
    }

    JsonObject api(String endpoint) throws Exception {

        var req = HttpRequest.newBuilder(
                        URI.create(cfg.API_URL + "/" + endpoint))
                .header("X-API-Key", cfg.API_KEY)
                .timeout(Duration.ofSeconds(20))
                .build();

        var res = http.send(
                req,
                HttpResponse.BodyHandlers.ofString()
        );

        if (res.statusCode() != 200) {
            throw new IllegalStateException(
                    "API HTTP " + res.statusCode()
            );
        }

        return JsonParser.parseString(res.body())
                .getAsJsonObject();
    }
}