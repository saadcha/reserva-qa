package ma.reservaqa;
import java.time.Instant;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class TimeRulesTest {
 @Test void limite24HeuresIncluse(){var now=Instant.parse("2030-06-01T10:00:00Z");assertTrue(TimeRules.atLeast24Hours(now,now.plus(Duration.ofHours(24))));assertFalse(TimeRules.atLeast24Hours(now,now.plus(Duration.ofHours(24)).minusNanos(1)));}
}
