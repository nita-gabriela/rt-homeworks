import com.google.gson.*;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class VehicleTracker {
    private record Vehicle(double distance, Instant time) {}
    private final Map<Integer, Vehicle> vehicles = new ConcurrentHashMap<>();
    private final Selection selection;
    private final DistanceCalculator calculator;
    VehicleTracker(Selection selection, DistanceCalculator calculator) { this.selection=selection; this.calculator=calculator; }
    void accept(String json) {
                try {
                    var v=JsonParser.parseString(json).getAsJsonObject();
                    int id=v.get("id").getAsInt();
                    if(!Integer.toString(selection.route()).equals(ConsoleSelection.str(v,"route_id")) || !selection.trip().equals(ConsoleSelection.str(v,"trip_id"))) {vehicles.remove(id);return;}
                    Instant t=Instant.parse(ConsoleSelection.str(v,"timestamp"));
                    double d=calculator.distance(selection.lat(),selection.lon(),v.get("lat").getAsDouble(),v.get("lon").getAsDouble());
                    if(Double.isFinite(d)) vehicles.compute(id,(k,old)->old==null||t.isAfter(old.time())?new Vehicle(d,t):old);
                } catch(RuntimeException ignored) { /* mesaj incomplet */ }
    }
    double nearest() {
                Instant now=Instant.now(); vehicles.entrySet().removeIf(e->e.getValue().time().isBefore(now.minusSeconds(90)));
                double d=vehicles.values().stream().filter(v->!v.time().isAfter(now.plusSeconds(10))).mapToDouble(Vehicle::distance).min().orElse(-1);
        return d;
    }
}
