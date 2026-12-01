
enum TrackerState { FAR, MEDIUM, NEAR, NO_DATA, BOARDED;
    static TrackerState from(double d, boolean boarded) {return boarded?BOARDED:d<0?NO_DATA:d<300?NEAR:d<=1000?MEDIUM:FAR;}
}
