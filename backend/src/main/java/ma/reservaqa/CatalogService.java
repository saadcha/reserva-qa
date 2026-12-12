package ma.reservaqa;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class CatalogService {
 private final JdbcTemplate db;
 private final AvailabilityService availability;
 CatalogService(JdbcTemplate db, AvailabilityService availability){this.db=db;this.availability=availability;}
 record Input(String name,Integer durationMinutes,BigDecimal priceMad){}
 record Item(long id,String name,int durationMinutes,String priceMad,boolean active){}
 private Item item(java.sql.ResultSet r,int n)throws java.sql.SQLException{return new Item(r.getLong("id"),r.getString("name"),r.getInt("duration_minutes"),r.getBigDecimal("price_mad").toPlainString(),r.getBoolean("active"));}
 private Input validated(Input input){
  if(input==null||input.name()==null||input.name().isBlank()||input.name().strip().length()>120||input.durationMinutes()==null||input.durationMinutes()<1||input.durationMinutes()>1440||input.priceMad()==null||input.priceMad().signum()<0||input.priceMad().compareTo(new BigDecimal("99999999.99"))>0||input.priceMad().stripTrailingZeros().scale()>2)
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Nom, durée ou prix invalide.");
  return new Input(input.name().strip(),input.durationMinutes(),input.priceMad().setScale(2,RoundingMode.UNNECESSARY));
 }
 List<Item> mine(String email){long p=availability.providerForEmail(email);return db.query("select * from service_catalog where provider_id=? order by active desc,id",this::item,p);}
 @Transactional Item create(String email,Input raw){
  var v=validated(raw);long p=availability.providerForEmail(email);availability.lockProvider(p);
  return db.queryForObject("insert into service_catalog(provider_id,name,duration_minutes,price_mad) values (?,?,?,?) returning *",this::item,p,v.name(),v.durationMinutes(),v.priceMad());
 }
 private void ensureEditable(long provider,long id){
  if(db.query("select id from service_catalog where id=? and provider_id=? and active",(r,n)->r.getLong(1),id,provider).isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Service introuvable.");
  availability.expireFor(provider);
  Boolean occupied=db.queryForObject("select exists(select 1 from booking where service_id=? and status in ('PENDING','CONFIRMED') and ends_at > clock_timestamp())",Boolean.class,id);
  if(Boolean.TRUE.equals(occupied))throw new ResponseStatusException(HttpStatus.CONFLICT,"Une réservation active dépend de ce service.");
 }
 @Transactional Item update(String email,long id,Input raw){
  var v=validated(raw);long p=availability.providerForEmail(email);availability.lockProvider(p);ensureEditable(p,id);
  return db.queryForObject("update service_catalog set name=?,duration_minutes=?,price_mad=? where id=? and provider_id=? returning *",this::item,v.name(),v.durationMinutes(),v.priceMad(),id,p);
 }
 @Transactional void archive(String email,long id){
  long p=availability.providerForEmail(email);availability.lockProvider(p);ensureEditable(p,id);
  db.update("update service_catalog set active=false where id=? and provider_id=?",id,p);
 }
 @Transactional Item reactivate(String email,long id){
  long p=availability.providerForEmail(email);availability.lockProvider(p);
  var rows=db.query("update service_catalog set active=true where id=? and provider_id=? and not active returning *",this::item,id,p);
  if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Service archivé introuvable.");
  return rows.get(0);
 }

}
