package ma.reservaqa;
import java.time.Instant;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class TimeRulesTest {
 @Test void limite24HeuresIncluse(){var now=Instant.parse("2030-06-01T10:00:00Z");assertTrue(TimeRules.atLeast24Hours(now,now.plus(Duration.ofHours(24))));assertFalse(TimeRules.atLeast24Hours(now,now.plus(Duration.ofHours(24)).minusNanos(1)));}
 @Test void heuresLocalesAmbiguesOuInexistantesRefusees(){
  var rules=TimeRules.ZONE.getRules();var cursor=Instant.parse("2025-01-01T00:00:00Z");boolean gap=false,overlap=false;
  for(int i=0;i<12&&(!gap||!overlap);i++){
   var transition=rules.nextTransition(cursor);assertNotNull(transition);cursor=transition.getInstant().plusSeconds(1);
   if(transition.isGap()){var local=transition.getDateTimeBefore().plusMinutes(1);assertThrows(org.springframework.web.server.ResponseStatusException.class,()->TimeRules.resolve(local));gap=true;}
   if(transition.isOverlap()){var local=transition.getDateTimeAfter().plusMinutes(1);assertThrows(org.springframework.web.server.ResponseStatusException.class,()->TimeRules.resolve(local));overlap=true;}
  }
  assertTrue(gap);assertTrue(overlap);
 }
}
