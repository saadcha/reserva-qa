package ma.reservaqa;

import java.time.*;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Fixtures opt-in isolées ; aucun compte ou rendez-vous préexistant n'est modifié. */
@Configuration @Profile("demo")
class DemoScenarioData {
 static final String CLIENT="scenarios-client@example.test", PROVIDER="scenarios-prestataire@example.test", SEED="scenarios-isoles-v1";
 private final JdbcTemplate db; private final PasswordEncoder encoder; private final TransactionTemplate tx;
 DemoScenarioData(JdbcTemplate db,PasswordEncoder encoder,PlatformTransactionManager manager){this.db=db;this.encoder=encoder;this.tx=new TransactionTemplate(manager);}
 @Bean ApplicationRunner scenarioRunner(Environment env){return args->{if(env.getProperty("reserva.demo.scenarios",Boolean.class,false))seed();};}
 void seed(){tx.executeWithoutResult(status->{
  if(db.queryForObject("select exists(select 1 from demo_seed_state where seed_key=?)",Boolean.class,SEED))return;
  if(db.queryForObject("select exists(select 1 from app_user where email in (?,?))",Boolean.class,CLIENT,PROVIDER))return;
  if(db.update("insert into demo_seed_state(seed_key) values (?) on conflict do nothing",SEED)==0)return;
  String password=encoder.encode("DemoScenario123!");
  db.update("insert into app_user(email,password_hash,role) values (?,?,'CLIENT'),(?,?,'PROVIDER')",CLIENT,password,PROVIDER,password);
  long client=db.queryForObject("select id from app_user where email=?",Long.class,CLIENT), provider=db.queryForObject("select id from app_user where email=?",Long.class,PROVIDER);
  db.update("update provider_profile set display_name=?,city=?,description=? where provider_id=?","Espace Horizon", "Casablanca", "Prestataire fictif réservé aux scénarios de test ReservaQA.",provider);
  db.update("insert into provider_availability(provider_id,iso_day,starts,ends) select ?,d,'09:00'::time,'18:00'::time from generate_series(1,5) d",provider);
  long service=db.queryForObject("insert into service_catalog(provider_id,name,duration_minutes,price_mad,category,description) values (?,'Séance découverte Horizon',60,180,'Bien-être','Une séance fictive pour découvrir l’espace.') returning id",Long.class,provider);
  db.update("insert into service_catalog(provider_id,name,duration_minutes,price_mad,category,description) values (?,'Atelier respiration',45,140,'Bien-être','Un atelier individuel fictif.'),(?,'Bilan personnalisé',90,260,'Coaching','Un bilan fictif adapté à vos objectifs.')",provider,provider);
  LocalDate day=LocalDate.now(TimeRules.ZONE).plusDays(40);while(day.getDayOfWeek().getValue()>5)day=day.plusDays(1);
  Instant future=TimeRules.resolve(day.atTime(10,0));
  add(client,provider,service,future,"CONFIRMED",false);
  add(client,provider,service,future.plusSeconds(4*3600),"PENDING",true);
  add(client,provider,service,Instant.now().minusSeconds(21*86400L),"CANCELLED",false);
  add(client,provider,service,Instant.now().minusSeconds(14*86400L),"EXPIRED",false);
  add(client,provider,service,Instant.now().minusSeconds(7*86400L),"COMPLETED",false);
 });}
 private void add(long client,long provider,long service,Instant start,String status,boolean pending){
  OffsetDateTime startUtc=OffsetDateTime.ofInstant(start,ZoneOffset.UTC);
  Long id=db.queryForObject("""
   insert into booking(client_id,provider_id,service_id,starts_at,ends_at,expires_at,status,service_name_snapshot,price_mad_snapshot)
   values (?,?,?,?,?,clock_timestamp()+interval '15 minutes','PENDING','Séance découverte Horizon',180) returning id
   """,Long.class,client,provider,service,startUtc,startUtc.plusHours(1));
  if(!pending)db.update("update booking set status=? where id=?",status,id);
 }
}
