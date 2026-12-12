package ma.reservaqa;
import java.time.*;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class AvailabilityService {
 private final JdbcTemplate db;
 AvailabilityService(JdbcTemplate db){this.db=db;}
 record Window(long id,int day,LocalTime start,LocalTime end){}
 record Leave(long id,Instant start,Instant end){}
 record Range(Instant start,Instant end){}
 long providerForService(long id){return db.query("select provider_id from service_catalog s where id=? and active and exists(select 1 from app_user p where p.id=s.provider_id and p.enabled)",(r,n)->r.getLong(1),id).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Service introuvable."));}
 long providerForEmail(String email){return db.query("select id from app_user where email=? and role='PROVIDER' and enabled",(r,n)->r.getLong(1),email).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN));}
 void lockProvider(long id){if(db.query("select id from app_user where id=? and role='PROVIDER' and enabled for update",(r,n)->r.getLong(1),id).isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Prestataire introuvable.");}
 void expireFor(long id){db.update("update booking set status='EXPIRED' where provider_id=? and status='PENDING' and expires_at <= clock_timestamp()",id);}
 List<Window> windows(long id){return db.query("select id,iso_day,starts,ends from provider_availability where provider_id=? order by iso_day,starts",(r,n)->new Window(r.getLong(1),r.getInt(2),r.getObject(3,LocalTime.class),r.getObject(4,LocalTime.class)),id);}
 List<Leave> leaves(long id){return db.query("select id,starts_at,ends_at from provider_leave where provider_id=? order by starts_at",(r,n)->new Leave(r.getLong(1),r.getObject(2,OffsetDateTime.class).toInstant(),r.getObject(3,OffsetDateTime.class).toInstant()),id);}
 boolean covered(List<Window> windows,Instant start,Instant end){
  var a=start.atZone(TimeRules.ZONE);var b=end.atZone(TimeRules.ZONE);
  if(!a.toLocalDate().equals(b.toLocalDate())||!a.getOffset().equals(b.getOffset()))return false;
  return windows.stream().anyMatch(w->w.day()==a.getDayOfWeek().getValue()&&!a.toLocalTime().isBefore(w.start())&&!b.toLocalTime().isAfter(w.end()));
 }
 void requireAvailable(long provider,Instant start,Instant end){
  if(!covered(windows(provider),start,end))throw new ResponseStatusException(HttpStatus.CONFLICT,"Hors horaires du prestataire.");
  Boolean unavailable=db.queryForObject("select exists(select 1 from provider_leave where provider_id=? and starts_at < ? and ends_at > ?)",Boolean.class,provider,TimeRules.utc(end),TimeRules.utc(start));
  if(Boolean.TRUE.equals(unavailable))throw new ResponseStatusException(HttpStatus.CONFLICT,"Prestataire en congé.");
 }
 // Instantané indicatif : la réservation reste la seule opération qui garantit le créneau.
 @Transactional(readOnly=true, isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
 List<Range> freeSlots(long serviceId,LocalDate date){return freeSlots(serviceId,date,15);}
 @Transactional(readOnly=true, isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
 List<Range> freeSlots(long serviceId,LocalDate date,int step){
  if(step!=1&&step!=5&&step!=15&&step!=30)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Pas autorisés : 1, 5, 15 ou 30 minutes.");
  Instant now=db.queryForObject("select transaction_timestamp()",OffsetDateTime.class).toInstant();
  LocalDate today=now.atZone(TimeRules.ZONE).toLocalDate();
  if(date==null||date.isBefore(today)||date.isAfter(today.plusDays(90)))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Date hors plage : aujourd’hui à 90 jours.");
  var catalog=db.query("select provider_id,duration_minutes from service_catalog s where id=? and active and exists(select 1 from app_user p where p.id=s.provider_id and p.enabled)",(r,n)->new long[]{r.getLong(1),r.getInt(2)},serviceId);
  if(catalog.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Service introuvable.");
  long provider=catalog.get(0)[0];long duration=catalog.get(0)[1];
  var windows=windows(provider);var dayStart=date.atStartOfDay(TimeRules.ZONE).toInstant();var dayEnd=date.plusDays(1).atStartOfDay(TimeRules.ZONE).toInstant();
  var blocked=db.query("""
   select starts_at,ends_at from provider_leave where provider_id=? and starts_at < ? and ends_at > ?
   union all select starts_at,ends_at from booking where provider_id=? and starts_at < ? and ends_at > ?
    and (status='CONFIRMED' or (status='PENDING' and expires_at > ?))
   """,(r,n)->new Range(r.getObject(1,OffsetDateTime.class).toInstant(),r.getObject(2,OffsetDateTime.class).toInstant()),provider,TimeRules.utc(dayEnd),TimeRules.utc(dayStart),provider,TimeRules.utc(dayEnd),TimeRules.utc(dayStart),TimeRules.utc(now));
  var result=new java.util.ArrayList<Range>();
  for(int minute=0;minute<24*60;minute+=step){
   var local=date.atStartOfDay().plusMinutes(minute);var offsets=TimeRules.ZONE.getRules().getValidOffsets(local);
   if(offsets.size()!=1)continue;
   var start=local.atOffset(offsets.get(0)).toInstant();var end=start.plus(Duration.ofMinutes(duration));
   var endLocal=end.atZone(TimeRules.ZONE).toLocalDateTime();
   if(TimeRules.ZONE.getRules().getValidOffsets(endLocal).size()!=1||!start.isAfter(now)||!covered(windows,start,end))continue;
   if(blocked.stream().noneMatch(b->b.start().isBefore(end)&&b.end().isAfter(start)))result.add(new Range(start,end));
  }
  return result;
 }
 @Transactional Window addWindow(String email,int day,LocalTime start,LocalTime end){
  if(day<1||day>7||start==null||end==null||!start.isBefore(end))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Horaire invalide.");
  long p=providerForEmail(email);lockProvider(p);
  try{return db.queryForObject("insert into provider_availability(provider_id,iso_day,starts,ends) values (?,?,?,?) returning id,iso_day,starts,ends",(r,n)->new Window(r.getLong(1),r.getInt(2),r.getObject(3,LocalTime.class),r.getObject(4,LocalTime.class)),p,day,start,end);}
  catch(DataIntegrityViolationException ex){throw new ResponseStatusException(HttpStatus.CONFLICT,"Horaire déjà enregistré.");}
 }
 @Transactional void removeWindow(String email,long id){
  long p=providerForEmail(email);lockProvider(p);expireFor(p);
  var all=windows(p);if(all.stream().noneMatch(w->w.id()==id))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  var remaining=all.stream().filter(w->w.id()!=id).toList();
  var active=db.query("select starts_at,ends_at from booking where provider_id=? and status in ('PENDING','CONFIRMED') and ends_at > clock_timestamp()",(r,n)->new Range(r.getObject(1,OffsetDateTime.class).toInstant(),r.getObject(2,OffsetDateTime.class).toInstant()),p);
  if(active.stream().anyMatch(b->!covered(remaining,b.start(),b.end())))throw new ResponseStatusException(HttpStatus.CONFLICT,"Une réservation active dépend de cet horaire.");
  db.update("delete from provider_availability where id=? and provider_id=?",id,p);
 }
 @Transactional Leave addLeave(String email,Instant start,Instant end){
  if(start==null||end==null||!start.isBefore(end))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Congé invalide.");
  long p=providerForEmail(email);lockProvider(p);expireFor(p);
  Boolean occupied=db.queryForObject("select exists(select 1 from booking where provider_id=? and status in ('PENDING','CONFIRMED') and starts_at < ? and ends_at > ?)",Boolean.class,p,TimeRules.utc(end),TimeRules.utc(start));
  if(Boolean.TRUE.equals(occupied))throw new ResponseStatusException(HttpStatus.CONFLICT,"Une réservation active chevauche ce congé.");
  return db.queryForObject("insert into provider_leave(provider_id,starts_at,ends_at) values (?,?,?) returning id,starts_at,ends_at",(r,n)->new Leave(r.getLong(1),r.getObject(2,OffsetDateTime.class).toInstant(),r.getObject(3,OffsetDateTime.class).toInstant()),p,TimeRules.utc(start),TimeRules.utc(end));
 }
 @Transactional void removeLeave(String email,long id){long p=providerForEmail(email);lockProvider(p);if(db.update("delete from provider_leave where id=? and provider_id=?",id,p)==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND);}
}
