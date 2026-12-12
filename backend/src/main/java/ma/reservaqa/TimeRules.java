package ma.reservaqa;
import java.time.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
final class TimeRules {
 static final ZoneId ZONE=ZoneId.of("Africa/Casablanca");
 private TimeRules(){}
 static Instant resolve(LocalDateTime local){
  if(local==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Horaire requis.");
  var offsets=ZONE.getRules().getValidOffsets(local);
  if(offsets.size()!=1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Heure locale ambiguë ou inexistante.");
  return local.atOffset(offsets.get(0)).toInstant();
 }
 static boolean atLeast24Hours(Instant now,Instant start){return !start.isBefore(now.plus(Duration.ofHours(24)));}
 static OffsetDateTime utc(Instant value){return value.atOffset(ZoneOffset.UTC);}
}
