package ma.reservaqa;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class AccountService {
 private final JdbcTemplate db; private final PasswordEncoder encoder; private final Environment env;
 private final ConcurrentHashMap<String,String> demoMailbox=new ConcurrentHashMap<>();
 private final SecureRandom random=new SecureRandom();
 AccountService(JdbcTemplate db,PasswordEncoder encoder,Environment env){this.db=db;this.encoder=encoder;this.env=env;}
 record Registration(String email,String password,String role){}
 record UserDto(long id,String email,String role,boolean enabled){}
 private String email(String value){
  if(value==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Adresse invalide.");
  String email=value.strip().toLowerCase(Locale.ROOT);
  if(email.length()>254||!email.matches("^[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9-]+(?:\\.[a-z0-9-]+)+$"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Adresse invalide.");
  return email;
 }
 private void validatePassword(String p){if(p==null||p.length()<10||p.getBytes(StandardCharsets.UTF_8).length>72||p.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Mot de passe invalide.");}
 private boolean demo(){return env.matchesProfiles("demo");}
 private void onlyDemo(){if(!demo())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Récupération simulée indisponible.");}
 private String hash(String token){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
 @Transactional void register(Registration r){
  if(r==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  String e=email(r.email());validatePassword(r.password());
  if(!"CLIENT".equals(r.role())&&!"PROVIDER".equals(r.role()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Rôle invalide.");
  int count=db.update("insert into app_user(email,password_hash,role) values (?,?,?) on conflict(email) do nothing",e,encoder.encode(r.password()),r.role());
  if(count==0)throw new ResponseStatusException(HttpStatus.CONFLICT,"Compte déjà existant.");
 }
 @Transactional void requestReset(String address){
  onlyDemo();String e=email(address);
  var users=db.query("select id from app_user where email=? and enabled for update",(r,n)->r.getLong(1),e);
  if(users.isEmpty())return;
  byte[] bytes=new byte[32];random.nextBytes(bytes);String token=java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  db.update("insert into password_reset(user_id,token_hash,expires_at) values (?,?,clock_timestamp()+interval '30 minutes') on conflict(user_id) do update set token_hash=excluded.token_hash,expires_at=excluded.expires_at",users.get(0),hash(token));
  demoMailbox.put(e,token);
 }
 // Boîte factice en mémoire, consultable seulement par l'administrateur sur profil demo.
 String readDemoMessage(String address){onlyDemo();String token=demoMailbox.get(email(address));if(token==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND);return token;}
 @Transactional void reset(String token,String password){
  onlyDemo();validatePassword(password);
  if(token==null||!token.matches("[A-Za-z0-9_-]{43}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Code invalide ou expiré.");
  var ids=db.query("select p.user_id from password_reset p join app_user u on u.id=p.user_id where p.token_hash=? and p.expires_at > clock_timestamp() and u.enabled for update of p,u",(r,n)->r.getLong(1),hash(token));
  if(ids.isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Code invalide ou expiré.");
  long id=ids.get(0);String address=db.queryForObject("select email from app_user where id=?",String.class,id);
  db.update("update app_user set password_hash=?,auth_version=auth_version+1 where id=?",encoder.encode(password),id);
  db.update("delete from password_reset where user_id=?",id);demoMailbox.remove(address,token);
 }
 @Transactional void changePassword(String actor,String oldPassword,String newPassword){
  validatePassword(newPassword);
  var rows=db.query("select id,password_hash from app_user where email=? and enabled for update",(r,n)->new Object[]{r.getLong(1),r.getString(2)},actor);
  if(rows.isEmpty()||oldPassword==null||!encoder.matches(oldPassword,(String)rows.get(0)[1]))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Mot de passe actuel incorrect.");
  long id=(long)rows.get(0)[0];db.update("update app_user set password_hash=?,auth_version=auth_version+1 where id=?",encoder.encode(newPassword),id);
  db.update("delete from password_reset where user_id=?",id);demoMailbox.remove(actor);
 }
 List<UserDto> all(){return db.query("select id,email,role,enabled from app_user order by id",(r,n)->new UserDto(r.getLong(1),r.getString(2),r.getString(3),r.getBoolean(4)));}
 record UserPage(List<UserDto> items,boolean hasMore){}
 @Transactional(readOnly=true) UserPage searchUsers(String q,int limit,long afterId){
  String term=q==null?"":q.strip();
  if(term.length()>254||limit<1||limit>50||afterId<0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Recherche ou pagination invalide.");
  var rows=db.query("select id,email,role,enabled from app_user where id>? and (position(lower(?) in lower(email))>0 or position(lower(?) in lower(role))>0) order by id limit ?",(r,n)->new UserDto(r.getLong(1),r.getString(2),r.getString(3),r.getBoolean(4)),afterId,term,term,limit+1);
  return new UserPage(rows.stream().limit(limit).toList(),rows.size()>limit);
 }
 @Transactional void setEnabled(String actor,long id,boolean enabled){
  var users=db.query("select id,email,role from app_user where id=? for update",(r,n)->new UserDto(r.getLong(1),r.getString(2),r.getString(3),true),id);
  if(users.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  var u=users.get(0);if(u.role().equals("ADMIN"))throw new ResponseStatusException(HttpStatus.CONFLICT,"Le compte administrateur ne peut pas être modifié ici.");
  if(!enabled){
   // Verrou identique aux opérations de réservation pour éviter la course sur un prestataire.
   if(u.role().equals("PROVIDER"))db.query("select id from app_user where id=? for update",(r,n)->r.getLong(1),id);
   db.update("update booking set status='EXPIRED' where status='PENDING' and expires_at <= clock_timestamp() and (provider_id=? or client_id=?)",id,id);
   boolean busy=Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from booking where (provider_id=? or client_id=?) and status in ('PENDING','CONFIRMED') and ends_at>clock_timestamp())",Boolean.class,id,id));
   if(busy)throw new ResponseStatusException(HttpStatus.CONFLICT,"Réservations actives futures.");
  }
  db.update("update app_user set enabled=?,auth_version=auth_version+1 where id=?",enabled,id);
  db.update("delete from password_reset where user_id=?",id);demoMailbox.remove(u.email());
 }
}
