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
 record Input(String name,Integer durationMinutes,BigDecimal priceMad,String category,String description){
  Input(String name,Integer durationMinutes,BigDecimal priceMad){this(name,durationMinutes,priceMad,null,null);}
 }
 record Item(long id,String name,int durationMinutes,String priceMad,boolean active,String category,String description){}
 private Item item(java.sql.ResultSet r,int n)throws java.sql.SQLException{return new Item(r.getLong("id"),r.getString("name"),r.getInt("duration_minutes"),r.getBigDecimal("price_mad").toPlainString(),r.getBoolean("active"),r.getString("category"),r.getString("description"));}
 private Input validated(Input input){
  if(input==null||input.name()==null||input.name().isBlank()||input.name().strip().length()>120||input.durationMinutes()==null||input.durationMinutes()<1||input.durationMinutes()>1440||input.priceMad()==null||input.priceMad().signum()<0||input.priceMad().compareTo(new BigDecimal("99999999.99"))>0||input.priceMad().stripTrailingZeros().scale()>2)
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Nom, durée ou prix invalide.");
  if(input.category()!=null && (input.category().isBlank() || input.category().strip().length()>80) || input.description()!=null && input.description().strip().length()>1000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Catégorie ou description invalide.");
  return new Input(input.name().strip(),input.durationMinutes(),input.priceMad().setScale(2,RoundingMode.UNNECESSARY),input.category()==null?null:input.category().strip(),input.description()==null?null:input.description().strip());
 }
 List<Item> mine(String email){long p=availability.providerForEmail(email);return db.query("select * from service_catalog where provider_id=? order by active desc,id",this::item,p);}
 @Transactional Item create(String email,Input raw){
  var v=validated(raw);long p=availability.providerForEmail(email);availability.lockProvider(p);
  return db.queryForObject("insert into service_catalog(provider_id,name,duration_minutes,price_mad,category,description) values (?,?,?,?,?,?) returning *",this::item,p,v.name(),v.durationMinutes(),v.priceMad(),v.category()==null?"Autres":v.category(),v.description()==null?"":v.description());
 }
 private void ensureEditable(long provider,long id){
  if(db.query("select id from service_catalog where id=? and provider_id=? and active",(r,n)->r.getLong(1),id,provider).isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Service introuvable.");
  availability.expireFor(provider);
  Boolean occupied=db.queryForObject("select exists(select 1 from booking where service_id=? and status in ('PENDING','CONFIRMED') and ends_at > clock_timestamp())",Boolean.class,id);
  if(Boolean.TRUE.equals(occupied))throw new ResponseStatusException(HttpStatus.CONFLICT,"Une réservation active dépend de ce service.");
 }
 @Transactional Item update(String email,long id,Input raw){
  var v=validated(raw);long p=availability.providerForEmail(email);availability.lockProvider(p);ensureEditable(p,id);
  return db.queryForObject("update service_catalog set name=?,duration_minutes=?,price_mad=?,category=coalesce(?,category),description=coalesce(?,description) where id=? and provider_id=? returning *",this::item,v.name(),v.durationMinutes(),v.priceMad(),v.category(),v.description(),id,p);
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

 record Profile(String displayName,String city,String description){}
 Profile profile(String email){long p=availability.providerForEmail(email);return db.queryForObject("select display_name,city,description from provider_profile where provider_id=?",(r,n)->new Profile(r.getString(1),r.getString(2),r.getString(3)),p);}
 @Transactional Profile updateProfile(String email,Profile input){
  if(input==null||input.displayName()==null||input.displayName().isBlank()||input.displayName().strip().length()>120||input.city()==null||input.city().strip().length()>80||input.description()==null||input.description().strip().length()>1000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Profil invalide.");
  long p=availability.providerForEmail(email);
  db.update("update provider_profile set display_name=?,city=?,description=? where provider_id=?",input.displayName().strip(),input.city().strip(),input.description().strip(),p);
  return profile(email);
 }

}
