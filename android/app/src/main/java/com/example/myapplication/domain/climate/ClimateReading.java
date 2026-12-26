package tues.sipy.app.domain.climate;

public final class ClimateReading {

    private final long measuredAt;
    private final double temperature;
    private final double humidity;

    public ClimateReading(long measuredAt, double temperature, double humidity) {
        this.measuredAt = measuredAt;
        this.temperature = temperature;
        this.humidity = humidity;
    }

    public long measuredAt() {
        return measuredAt;
    }

    public double temperature() {
        return temperature;
    }

    public double humidity() {
        return humidity;
    }
}
