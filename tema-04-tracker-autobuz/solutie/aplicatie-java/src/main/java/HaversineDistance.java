
final class HaversineDistance implements DistanceCalculator {
    public double distance(double a,double b,double c,double d) {
        double x=Math.toRadians(c-a), y=Math.toRadians(d-b);
        double h=Math.pow(Math.sin(x/2),2)+Math.cos(Math.toRadians(a))*Math.cos(Math.toRadians(c))*Math.pow(Math.sin(y/2),2);
        return 12742000*Math.asin(Math.sqrt(Math.min(1,h)));
    }
}
