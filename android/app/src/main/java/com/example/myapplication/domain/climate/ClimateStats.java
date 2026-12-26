package tues.sipy.app.domain.climate;

public final class ClimateStats {

    private final double min;
    private final double average;
    private final double max;

    public ClimateStats(double min, double average, double max) {
        this.min = min;
        this.average = average;
        this.max = max;
    }

    public double min() {
        return min;
    }

    public double average() {
        return average;
    }

    public double max() {
        return max;
    }
}
