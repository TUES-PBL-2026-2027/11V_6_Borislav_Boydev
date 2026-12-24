package tues.sipy.app.domain.schedule;

public final class Durations {

    public static final int DEFAULT = 10;

    private static final int[] STEPS = {1, 2, 3, 5, 10, 15, 20, 30, 45};

    private Durations() {
    }

    public static int longer(int minutes) {
        for (int step : STEPS) {
            if (step > minutes) {
                return step;
            }
        }
        return minutes;
    }

    public static int shorter(int minutes) {
        for (int i = STEPS.length - 1; i >= 0; i--) {
            if (STEPS[i] < minutes) {
                return STEPS[i];
            }
        }
        return minutes;
    }

    public static boolean canBeLonger(int minutes) {
        return longer(minutes) != minutes;
    }

    public static boolean canBeShorter(int minutes) {
        return shorter(minutes) != minutes;
    }
}
