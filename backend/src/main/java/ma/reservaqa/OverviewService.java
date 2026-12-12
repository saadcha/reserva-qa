package ma.reservaqa;

import java.time.OffsetDateTime;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class OverviewService {
 private final JdbcTemplate db;
 OverviewService(JdbcTemplate db){this.db=db;}
 record Notice(long id,long bookingId,String kind,Instant createdAt,boolean read){}
 record Dashboard(long bookings,long pending,long confirmed,long cancelled,long expired,long upcoming,long activeServices,long activeUsers,long unreadNotifications){}
 @Transactional(readOnly=true) List<Notice> notices(String email){return db.query("""
  select n.* from notification n join app_user u on u.id=n.recipient_id
  where u.email=? order by n.id desc limit 100
  """,(r,n)->new Notice(r.getLong("id"),r.getLong("booking_id"),r.getString("kind"),r.getObject("created_at",OffsetDateTime.class).toInstant(),r.getObject("read_at")!=null),email);}
 record SimulatedEmail(long id,long bookingId,String kind,Instant createdAt,String subject,String body,boolean read,boolean reconstructed){}
 @Transactional(readOnly=true) List<SimulatedEmail> simulatedEmails(String email){
  return db.query("""
   select m.* from simulated_email m join app_user u on u.id=m.recipient_id
   where u.email=? order by m.id desc limit 100
   """,(r,n)->new SimulatedEmail(r.getLong("id"),r.getLong("booking_id"),r.getString("kind"),r.getObject("created_at",OffsetDateTime.class).toInstant(),r.getString("subject"),r.getString("body"),r.getObject("read_at")!=null,r.getBoolean("reconstructed")),email);
 }
 record EmailPage(List<SimulatedEmail> items,boolean hasMore){}
 @Transactional(readOnly=true) EmailPage simulatedEmailPage(String email,int limit,Long beforeId){
  if(limit<1||limit>50||(beforeId!=null&&beforeId<1))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Pagination invalide.");
  var rows=db.query("""
   select m.* from simulated_email m join app_user u on u.id=m.recipient_id
   where u.email=? and (?::bigint is null or m.id<?) order by m.id desc limit ?
   """,(r,n)->new SimulatedEmail(r.getLong("id"),r.getLong("booking_id"),r.getString("kind"),r.getObject("created_at",OffsetDateTime.class).toInstant(),r.getString("subject"),r.getString("body"),r.getObject("read_at")!=null,r.getBoolean("reconstructed")),email,beforeId,beforeId,limit+1);
  return new EmailPage(rows.stream().limit(limit).toList(),rows.size()>limit);
 }
 @Transactional void markEmailRead(String email,long id){
  int count=db.update("update simulated_email set read_at=coalesce(read_at,clock_timestamp()) where id=? and recipient_id=(select id from app_user where email=?)",id,email);
  if(count==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND);
 }
 @Transactional void markRead(String email,long id){
  int count=db.update("update notification set read_at=coalesce(read_at,clock_timestamp()) where id=? and recipient_id=(select id from app_user where email=?)",id,email);
  if(count==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND);
 }
 @Transactional int markAllRead(String email){return db.update("update notification set read_at=clock_timestamp() where recipient_id=(select id from app_user where email=?) and read_at is null",email);}
 @Transactional(readOnly=true) Dashboard dashboard(String email){
  var user=db.query("select id,role from app_user where email=?",(r,n)->new Object[]{r.getLong(1),r.getString(2)},email).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
  long id=(long)user[0];String role=(String)user[1];
  String where=switch(role){case "CLIENT"->"where client_id=?";case "PROVIDER"->"where provider_id=?";case "ADMIN"->"where ?::bigint is not null";default->throw new ResponseStatusException(HttpStatus.FORBIDDEN);};
  long[] totals=db.queryForObject("""
   select count(*), count(*) filter(where status='PENDING'), count(*) filter(where status='CONFIRMED'),
    count(*) filter(where status='CANCELLED'),count(*) filter(where status='EXPIRED'),
    count(*) filter(where status in ('PENDING','CONFIRMED') and starts_at>clock_timestamp())
   from booking
   """+where,(r,n)->new long[]{r.getLong(1),r.getLong(2),r.getLong(3),r.getLong(4),r.getLong(5),r.getLong(6)},id);
  long services=role.equals("PROVIDER")?db.queryForObject("select count(*) from service_catalog where active and provider_id=?",Long.class,id):role.equals("ADMIN")?db.queryForObject("select count(*) from service_catalog where active",Long.class):0L;
  long users=role.equals("ADMIN")?db.queryForObject("select count(*) from app_user where enabled",Long.class):0L;
  long unread=db.queryForObject("select count(*) from notification where recipient_id=? and read_at is null",Long.class,id);
  return new Dashboard(totals[0],totals[1],totals[2],totals[3],totals[4],totals[5],services,users,unread);
 }
}
