import java.time.Duration;
import java.time.Instant;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public class ResourceFreshnessTest {
    // A fixed check time makes the results independent of when the test runs.
    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    private static int passed;

    private static void check(String name, Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError(name + ": expected " + expected + ", got " + actual);
        }
        System.out.println("PASS | " + name + " | expected " + expected + " | actual " + actual);
        passed++;
    }

    // Use the specified cutoffs so a bug in getLimit() cannot change the expected results.
    private static void checkBoundaries(ResourceFreshness.Mode mode, int halfMinutes, int fullMinutes) {
        Duration half = Duration.ofMinutes(halfMinutes);
        // Check just before and exactly at each threshold to verify when the label changes.
        Duration full = Duration.ofMinutes(fullMinutes);
        checkAge(mode, half.minusSeconds(1), ResourceFreshness.Label.Fresh);
        checkAge(mode, half, ResourceFreshness.Label.Aging);
        checkAge(mode, full.minusSeconds(1), ResourceFreshness.Label.Aging);
        checkAge(mode, full, ResourceFreshness.Label.Stale);
    }

    private static void checkAge(ResourceFreshness.Mode mode,
                                 Duration age, ResourceFreshness.Label expected) {
        check(mode + " age " + age, expected,
              ResourceFreshness.getFreshness(NOW.minus(age), NOW, mode));
    }

    private static void checkFutureTimestamp() {
        Logger logger = Logger.getLogger(ResourceFreshness.class.getName());
        class ClockWarning extends Handler {
        // Capture the classifier’s warning so the test can verify it as well as the label.
            boolean received;
            public void publish(LogRecord record) {
                if (record.getMessage().contains("Clock problem")) {
                    received = true;
                }
            }
            public void flush() {}
            public void close() {}
        }
        ClockWarning warning = new ClockWarning();
        logger.addHandler(warning);
        try {
            check("Future timestamp", ResourceFreshness.Label.Fresh,
                  ResourceFreshness.getFreshness(NOW.plusSeconds(1), NOW,
                          ResourceFreshness.Mode.NORMAL));
            check("Clock problem logged", true, warning.received);
        } finally {
            logger.removeHandler(warning);
        }
    }

    public static void main(String[] args) {
        var normal = ResourceFreshness.Mode.NORMAL;
        var emergency = ResourceFreshness.Mode.ACTIVE_EMERGENCY;
        checkBoundaries(normal, 120, 240);
        checkBoundaries(emergency, 30, 60);
        checkAge(normal, Duration.ofHours(3), ResourceFreshness.Label.Aging);
        checkAge(emergency, Duration.ofHours(3), ResourceFreshness.Label.Stale);
        check("Missing timestamp", ResourceFreshness.Label.Stale,
              ResourceFreshness.getFreshness(null, NOW, normal));
        checkFutureTimestamp();
        System.out.println(passed + " checks passed.");
    }
}
