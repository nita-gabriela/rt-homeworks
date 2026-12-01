import com.google.gson.*;
import java.util.Scanner;

final class ConsoleSelection {
    static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }
    static JsonObject choose(Scanner sc, JsonArray a, String... keys) {
        if (a.isEmpty()) throw new IllegalStateException("Lista este goala");
        for (int i=0;i<a.size();i++) {
            var o=a.get(i).getAsJsonObject();
            System.out.print((i+1)+": ");
            for(String k:keys) System.out.print(str(o,k)+" ");
            System.out.println();
        }
        while(true) {
            System.out.print("Alege numarul: ");
            try { int n=Integer.parseInt(sc.nextLine()); if(n>=1&&n<=a.size()) return a.get(n-1).getAsJsonObject(); }
            catch(NumberFormatException ignored) {}
        }
    }

    static Selection select(TransportApi api) throws Exception {
        var sc=new Scanner(System.in);
        var line=choose(sc,api.api("lines").getAsJsonArray("lines"),"line","name");
        int route=line.get("route_id").getAsInt();
        var direction=choose(sc,api.api("line?route_id="+route).getAsJsonArray("directions"),"headsign");
        String trip=str(direction,"trip_id");
        var stop=choose(sc,direction.getAsJsonArray("stops"),"name");
        double lat=stop.get("lat").getAsDouble(), lon=stop.get("lon").getAsDouble();
        return new Selection(route,trip,lat,lon,str(stop,"name"));
    }
}
