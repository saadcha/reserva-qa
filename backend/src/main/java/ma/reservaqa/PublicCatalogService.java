package ma.reservaqa;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class PublicCatalogService {
 private final JdbcTemplate db;
 PublicCatalogService(JdbcTemplate db){this.db=db;}
 record PublicService(long id,String name,String description,String category,int durationMinutes,String priceMad,long providerId,String providerName,String city){}
 record Page(List<PublicService> items,boolean hasMore,int offset,int limit){}
 record Provider(long id,String name,String city,String description,List<PublicService> services){}
 private PublicService item(ResultSet r,int n)throws SQLException{return new PublicService(r.getLong("id"),r.getString("name"),r.getString("description"),r.getString("category"),r.getInt("duration_minutes"),r.getBigDecimal("price_mad").toPlainString(),r.getLong("provider_id"),r.getString("display_name"),r.getString("city"));}
 private static final String SELECT="""
  select s.id,s.name,s.description,s.category,s.duration_minutes,s.price_mad,s.provider_id,p.display_name,p.city
  from service_catalog s join app_user u on u.id=s.provider_id join provider_profile p on p.provider_id=u.id
  where s.active and u.enabled and u.role='PROVIDER'
  """;
 private String filter(String value,int max){String v=value==null?"":value.strip();if(v.length()>max)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Filtre trop long.");return v;}
 @Transactional(readOnly=true) Page search(String q,String city,String category,int limit,int offset){
  q=filter(q,120);city=filter(city,80);category=filter(category,80);
  if(limit<1||limit>50||offset<0||offset>10000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Pagination invalide.");
  var rows=db.query(SELECT+"""
   and (position(lower(?) in lower(s.name))>0 or position(lower(?) in lower(s.description))>0 or position(lower(?) in lower(p.display_name))>0)
   and position(lower(?) in lower(p.city))>0 and position(lower(?) in lower(s.category))>0
   order by s.id limit ? offset ?
   """,this::item,q,q,q,city,category,limit+1,offset);
  return new Page(rows.stream().limit(limit).toList(),rows.size()>limit,offset,limit);
 }
 @Transactional(readOnly=true) PublicService service(long id){return db.query(SELECT+" and s.id=?",this::item,id).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Service introuvable."));}
 @Transactional(readOnly=true) Provider provider(long id){
  var profiles=db.query("""
   select p.provider_id,p.display_name,p.city,p.description from provider_profile p join app_user u on u.id=p.provider_id
   where p.provider_id=? and u.enabled and u.role='PROVIDER'
   and exists(select 1 from service_catalog s where s.provider_id=u.id and s.active)
   """,(r,n)->new Provider(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),List.of()),id);
  if(profiles.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Prestataire introuvable.");
  var p=profiles.get(0);return new Provider(p.id(),p.name(),p.city(),p.description(),db.query(SELECT+" and s.provider_id=? order by s.id limit 100",this::item,id));
 }
}
