import java.time.Duration;
import java.time.Instant;
import java.util.logging.Logger;

public class ResourceFreshness {
    public enum Mode { NORMAL, ACTIVE_EMERGENCY }
    public enum Label { Fresh, Aging, Stale }

    private static final Logger LOG = Logger.getLogger(ResourceFreshness.class.getName());

    // The stale limit applies to all resources and starts at 4 hours normally or 1 hour in an emergency.
    static Duration getLimit(Mode mode) {
        return Duration.ofHours(mode == Mode.NORMAL ? 4 : 1);
    }

    // The caller supplies the current mode. The label measures the age of the report,
    // independent of the provider’s reported operating status.
    public static Label getFreshness(Instant lastUpdated, Instant now, Mode mode) {
        // Without a timestamp, the update age is unknown.
        if (lastUpdated == null) {
            return Label.Stale;
        }
        Duration age = Duration.between(lastUpdated, now);
        if (age.isNegative()) {
            // The design flags future timestamps for investigation and returns Fresh.
            LOG.warning("Clock problem: last update is in the future");
            return Label.Fresh;
        }
        Duration limit = getLimit(mode);
        if (age.compareTo(limit) >= 0) {
            return Label.Stale;
        }
        // A report becomes Aging at half the stale limit (2 hours or 30 minutes).
        if (age.compareTo(limit.dividedBy(2)) >= 0) {
            return Label.Aging;
        }
        return Label.Fresh;
    }

           // The demo checks the same three-hour-old OPEN report in both modes.
    public static void main(String[] args) {
        Instant now = Instant.parse("2026-12-10T12:00:00Z");
        Instant lastUpdated = Instant.parse("2026-12-10T09:00:00Z");
        String reportedStatus = "OPEN";
        System.out.println("Example shelter | updated " + lastUpdated + " | checked " + now);
        for (Mode mode : Mode.values()) {
            Label label = getFreshness(lastUpdated, now, mode);
            System.out.printf("%s | reported status %s | freshness %s%n", mode, reportedStatus, label);
        }
    }
}
