package ma.reservaqa;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class AdminMonitoringService {
 private final JdbcTemplate db;
 AdminMonitoringService(JdbcTemplate db){this.db=db;}
 record Page<T>(List<T> items,boolean hasMore){}
 record Provider(long id,String name,String email,String city,boolean enabled){}
 record Offering(long id,String name,String category,String providerName,String priceMad,boolean active){}
 record Booking(long id,String serviceName,String providerName,String clientEmail,Instant start,String status){}
 private String validate(String q,String status,Set<String> allowed,int limit,long afterId){
  String term=q==null?"":q.strip();
  if(term.length()>120||!allowed.contains(status)||limit<1||limit>50||afterId<0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Filtres invalides.");
  return term;
 }
 private <T> Page<T> page(List<T> rows,int limit){return new Page<>(rows.stream().limit(limit).toList(),rows.size()>limit);}
 @Transactional(readOnly=true) Page<Provider> providers(String q,String status,int limit,long afterId){
  String term=validate(q,status,Set.of("ALL","ACTIVE","DISABLED"),limit,afterId);
  var rows=db.query("""
    select u.id,u.email,u.enabled,p.display_name,p.city from app_user u join provider_profile p on p.provider_id=u.id
    where u.role='PROVIDER' and u.id>? and (?='ALL' or (?='ACTIVE' and u.enabled) or (?='DISABLED' and not u.enabled))
    and (position(lower(?) in lower(p.display_name))>0 or position(lower(?) in lower(u.email))>0 or position(lower(?) in lower(p.city))>0)
    order by u.id limit ?
   """,(r,n)->new Provider(r.getLong("id"),r.getString("display_name"),r.getString("email"),r.getString("city"),r.getBoolean("enabled")),afterId,status,status,status,term,term,term,limit+1);
  return page(rows,limit);
 }
 @Transactional(readOnly=true) Page<Offering> offerings(String q,String status,int limit,long afterId){
  String term=validate(q,status,Set.of("ALL","ACTIVE","ARCHIVED"),limit,afterId);
  var rows=db.query("""
   select s.id,s.name,s.category,s.price_mad,s.active,p.display_name from service_catalog s join provider_profile p on p.provider_id=s.provider_id
   where s.id>? and (?='ALL' or (?='ACTIVE' and s.active) or (?='ARCHIVED' and not s.active))
   and (position(lower(?) in lower(s.name))>0 or position(lower(?) in lower(s.category))>0 or position(lower(?) in lower(p.display_name))>0)
   order by s.id limit ?
   """,(r,n)->new Offering(r.getLong("id"),r.getString("name"),r.getString("category"),r.getString("display_name"),r.getBigDecimal("price_mad").toPlainString(),r.getBoolean("active")),afterId,status,status,status,term,term,term,limit+1);
  return page(rows,limit);
 }
 @Transactional(readOnly=true) Page<Booking> bookings(String q,String status,int limit,long afterId){
  String term=validate(q,status,Set.of("ALL","PENDING","CONFIRMED","CANCELLED","EXPIRED","COMPLETED"),limit,afterId);
  var rows=db.query("""
   select b.id,b.starts_at,b.status,b.service_name_snapshot,p.display_name,u.email from booking b
   join app_user u on u.id=b.client_id join provider_profile p on p.provider_id=b.provider_id
   join service_catalog s on s.id=b.service_id
   where b.id>? and (?='ALL' or b.status=?)
   and (position(lower(?) in lower(coalesce(b.service_name_snapshot,s.name)))>0 or position(lower(?) in lower(u.email))>0 or position(lower(?) in lower(p.display_name))>0)
   order by b.id limit ?
   """,(r,n)->new Booking(r.getLong("id"),r.getString("service_name_snapshot"),r.getString("display_name"),r.getString("email"),r.getObject("starts_at",OffsetDateTime.class).toInstant(),r.getString("status")),afterId,status,status,term,term,term,limit+1);
  return page(rows,limit);
 }
}
