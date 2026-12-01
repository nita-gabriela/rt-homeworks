
interface TrackerLink extends AutoCloseable { void start(String session, Runnable onBoarded) throws Exception; void publish(String session, String state); }
