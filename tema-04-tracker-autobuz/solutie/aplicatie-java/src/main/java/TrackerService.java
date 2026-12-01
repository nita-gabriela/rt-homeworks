import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

final class TrackerService {
    private final VehicleFeed feed;
    private final TrackerLink link;
    private final VehicleTracker tracker;
    TrackerService(VehicleFeed feed, TrackerLink link, VehicleTracker tracker) {this.feed=feed;this.link=link;this.tracker=tracker;}
    void run(Selection selection) throws Exception {
        var boarded=new AtomicBoolean(false);
        String session=UUID.randomUUID().toString();
        try(feed;link) {
            link.start(session,()->{if(boarded.compareAndSet(false,true)) System.out.println("Urcare confirmata prin BOOT!");});
            feed.start(tracker::accept);
            while(true) {
                double d=tracker.nearest();
                var state=TrackerState.from(d,boarded.get());
                link.publish(session,state.name());
                System.out.printf("%s | %s | %s%n",selection.name(),state,d<0?"--":Math.round(d)+" m");
                if(state==TrackerState.BOARDED) break;
                Thread.sleep(2000);
            }
        }
    }
}
