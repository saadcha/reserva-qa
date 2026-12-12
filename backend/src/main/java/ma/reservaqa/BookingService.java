package ma.reservaqa;
import java.time.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class BookingService {
 private final JdbcTemplate db; private final AvailabilityService availability;
 BookingService(JdbcTemplate db,AvailabilityService availability){this.db=db;this.availability=availability;}
 record ServiceDto(long id,long providerId,String name,int durationMinutes,String priceMad){}
 record BookingDto(long id,long serviceId,Instant start,Instant end,Instant expiresAt,String status,String serviceName,String priceMad){}
 List<ServiceDto> services(){return db.query("select id,provider_id,name,duration_minutes,price_mad from service_catalog s where active and exists(select 1 from app_user p where p.id=s.provider_id and p.enabled) order by id",(r,n)->new ServiceDto(r.getLong(1),r.getLong(2),r.getString(3),r.getInt(4),r.getBigDecimal(5).toPlainString()));}
 private BookingDto booking(java.sql.ResultSet r,int n)throws java.sql.SQLException{return new BookingDto(r.getLong("id"),r.getLong("service_id"),r.getObject("starts_at",OffsetDateTime.class).toInstant(),r.getObject("ends_at",OffsetDateTime.class).toInstant(),r.getObject("expires_at",OffsetDateTime.class).toInstant(),r.getString("status"),r.getString("service_name_snapshot"),r.getBigDecimal("price_mad_snapshot")==null?null:r.getBigDecimal("price_mad_snapshot").toPlainString());}
 @Scheduled(fixedDelayString="${reserva.expiration.interval-ms:30000}")
 @Transactional public void expire(){db.update("update booking set status='EXPIRED' where status='PENDING' and expires_at <= clock_timestamp()");}
 @Transactional BookingDto create(String email,long serviceId,Instant start){
  if(start==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Date requise.");
  long provider=availability.providerForService(serviceId);
  availability.lockProvider(provider);availability.expireFor(provider);
  if(db.query("select id from app_user where email=? and role='CLIENT' and enabled for update",(r,n)->r.getLong(1),email).isEmpty())throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Compte désactivé.");
  var durations=db.query("select duration_minutes from service_catalog where id=? and active",(r,n)->r.getInt(1),serviceId);
  if(durations.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Service introuvable.");
  int duration=durations.get(0);
  availability.requireAvailable(provider,start,start.plus(Duration.ofMinutes(duration)));
  var created=db.query("""
   insert into booking(client_id,provider_id,service_id,starts_at,ends_at,expires_at,status,service_name_snapshot,price_mad_snapshot)
   select u.id,s.provider_id,s.id,?,? + (s.duration_minutes * interval '1 minute'),clock_timestamp()+interval '15 minutes','PENDING',s.name,s.price_mad
   from app_user u cross join service_catalog s
   where u.email=? and u.role='CLIENT' and u.enabled and s.id=? and s.active and ? > clock_timestamp()
   returning *
   """,this::booking,OffsetDateTime.ofInstant(start,ZoneOffset.UTC),OffsetDateTime.ofInstant(start,ZoneOffset.UTC),email,serviceId,OffsetDateTime.ofInstant(start,ZoneOffset.UTC));
  if(created.isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Service ou horaire invalide.");
  return created.get(0);
 }
 @Transactional(readOnly=true) List<BookingDto> mine(String email){return db.query("select b.* from booking b join app_user u on u.id=b.client_id where u.email=? order by b.id desc",this::booking,email);}
 @Transactional(readOnly=true) List<BookingDto> forProvider(String email){long id=availability.providerForEmail(email);return db.query("select * from booking where provider_id=? order by starts_at desc,id desc limit 100",this::booking,id);}
 record ProviderBookingPage(List<BookingDto> items, boolean hasMore){}
 @Transactional(readOnly=true) ProviderBookingPage providerPage(String email,int limit,Instant beforeStart,Long beforeId){return providerPage(email,limit,beforeStart,beforeId,"ALL");}
 @Transactional(readOnly=true) ProviderBookingPage providerPage(String email,int limit,Instant beforeStart,Long beforeId,String status){
  if(!java.util.Set.of("ALL","PENDING","CONFIRMED","CANCELLED","EXPIRED","COMPLETED").contains(status)||limit<1||limit>50||(beforeStart==null)!=(beforeId==null)||(beforeId!=null&&beforeId<1)||(beforeStart!=null&&(beforeStart.isBefore(Instant.parse("0001-01-01T00:00:00Z"))||beforeStart.isAfter(Instant.parse("9999-12-31T23:59:59Z")))))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Pagination invalide.");
  long provider=availability.providerForEmail(email);
  List<BookingDto> rows;
  if(beforeStart==null)rows=db.query("select * from booking where provider_id=? and (?='ALL' or status=?) order by starts_at desc,id desc limit ?",this::booking,provider,status,status,limit+1);
  else rows=db.query("select * from booking where provider_id=? and (?='ALL' or status=?) and (starts_at,id) < (?,?) order by starts_at desc,id desc limit ?",this::booking,provider,status,status,OffsetDateTime.ofInstant(beforeStart,ZoneOffset.UTC),beforeId,limit+1);
  return new ProviderBookingPage(rows.stream().limit(limit).toList(),rows.size()>limit);
 }
 @Transactional boolean pay(String email,long id){
  var locked=db.query("select b.id from booking b join app_user u on u.id=b.client_id where b.id=? and u.email=? for update of b",(r,n)->r.getLong(1),id,email);
  if(locked.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Réservation introuvable.");
  int updated=db.update("update booking set status='CONFIRMED' where id=? and status='PENDING' and expires_at > clock_timestamp()",id);
  if(updated==1)return true;
  db.update("update booking set status='EXPIRED' where id=? and status='PENDING' and expires_at <= clock_timestamp()",id);
  return false;
 }
 private long ownerProvider(String email,long id){return db.query("select b.provider_id from booking b join app_user u on u.id=b.client_id where b.id=? and u.email=?",(r,n)->r.getLong(1),id,email).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Réservation introuvable."));}
 private BookingDto lockedBooking(String email,long id){return db.query("select b.* from booking b join app_user u on u.id=b.client_id where b.id=? and u.email=? for update of b",this::booking,id,email).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
 private Instant dbNow(){return db.queryForObject("select clock_timestamp()",OffsetDateTime.class).toInstant();}
 private void canChange(BookingDto b,Instant now){
  if(!b.status().equals("PENDING")&&!b.status().equals("CONFIRMED"))throw new ResponseStatusException(HttpStatus.CONFLICT,"Réservation non modifiable.");
  if(!TimeRules.atLeast24Hours(now,b.start()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Délai de 24 heures dépassé.");
 }
 @Transactional void cancel(String email,long id){
  long provider=ownerProvider(email,id);availability.lockProvider(provider);availability.expireFor(provider);
  var b=lockedBooking(email,id);canChange(b,dbNow());db.update("update booking set status='CANCELLED' where id=?",id);
 }
 @Transactional BookingDto reschedule(String email,long id,Instant newStart){
  if(newStart==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Horaire requis.");
  long provider=ownerProvider(email,id);availability.lockProvider(provider);availability.expireFor(provider);
  var old=lockedBooking(email,id);var now=dbNow();canChange(old,now);
  if(!TimeRules.atLeast24Hours(now,newStart))throw new ResponseStatusException(HttpStatus.CONFLICT,"Le nouveau rendez-vous doit être à 24 heures au moins.");
  var newEnd=newStart.plus(Duration.between(old.start(),old.end()));availability.requireAvailable(provider,newStart,newEnd);
  return db.queryForObject("update booking set starts_at=?,ends_at=? where id=? returning *",this::booking,TimeRules.utc(newStart),TimeRules.utc(newEnd),id);
 }

}
