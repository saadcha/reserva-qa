package ma.reservaqa;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration @Profile("demo")
class DemoData {
 @Bean ApplicationRunner demo(JdbcTemplate db, PasswordEncoder encoder, org.springframework.transaction.PlatformTransactionManager manager){return args->{
  db.update("insert into app_user(email,password_hash,role) values (?,?,?) on conflict(email) do nothing","client@example.test",encoder.encode("DemoClient123!"),"CLIENT");
  db.update("insert into app_user(email,password_hash,role) values (?,?,?) on conflict(email) do nothing","client2@example.test",encoder.encode("DemoClient123!"),"CLIENT");
  db.update("insert into app_user(email,password_hash,role) values (?,?,?) on conflict(email) do nothing","prestataire@example.test",encoder.encode("DemoPrestataire123!"),"PROVIDER");
  db.update("insert into app_user(email,password_hash,role) values (?,?,?) on conflict(email) do nothing","admin@example.test",encoder.encode("DemoAdmin123!"),"ADMIN");
  int seedService=db.update("insert into demo_seed_state(seed_key) values ('service-demo-v1') on conflict do nothing");
  if(seedService==1) db.update("insert into service_catalog(provider_id,name,duration_minutes,price_mad) select id,'Consultation découverte',60,150 from app_user where email='prestataire@example.test' and not exists (select 1 from service_catalog where provider_id=app_user.id and name='Consultation découverte')");
  int first=db.update("insert into demo_seed_state(seed_key) values ('weekly-demo-v1') on conflict do nothing");
  if(first==1) db.update("insert into provider_availability(provider_id,iso_day,starts,ends) select u.id,d,'09:00'::time,'18:00'::time from app_user u cross join generate_series(1,5) d where u.email='prestataire@example.test'");
  new org.springframework.transaction.support.TransactionTemplate(manager).executeWithoutResult(status->{
   if(db.queryForObject("select count(*) from demo_seed_state where seed_key='public-catalog-v1'",Integer.class)>0)return;
   // Do not modify existing accounts that happen to use demo email addresses.
   if(db.queryForObject("select count(*) from app_user where email in ('atelier@example.test','studio@example.test')",Integer.class)>0)return;
   if(db.update("insert into demo_seed_state(seed_key) values ('public-catalog-v1') on conflict do nothing")==0)return;
   db.update("update provider_profile set display_name=?,city=?,description=? where provider_id=(select id from app_user where email=?)", "Maison Équilibre", "Casablanca", "Un espace fictif dédié à la détente et à l’accompagnement personnalisé.", "prestataire@example.test");
   db.update("update service_catalog set category=?,description=? where provider_id=(select id from app_user where email=?) and name=?", "Bien-être", "Une première rencontre pour faire le point sur vos besoins et choisir un accompagnement adapté.", "prestataire@example.test", "Consultation découverte");
   String hash=encoder.encode("DemoPrestataire123!");
   db.update("insert into app_user(email,password_hash,role) values (?,?,'PROVIDER'),(?,?,'PROVIDER') on conflict(email) do nothing", "atelier@example.test",hash,"studio@example.test",hash);
   db.update("update provider_profile set display_name=?,city=?,description=? where provider_id=(select id from app_user where email=?)", "Atelier Lumière", "Rabat", "Des rendez-vous beauté et soins dans une atmosphère conviviale. Prestataire fictif.", "atelier@example.test");
   db.update("update provider_profile set display_name=?,city=?,description=? where provider_id=(select id from app_user where email=?)", "Studio Atlas", "Marrakech", "Un accompagnement sportif adapté à vos objectifs. Prestataire fictif.", "studio@example.test");
   db.update("insert into provider_availability(provider_id,iso_day,starts,ends) select u.id,d,'09:00'::time,'18:00'::time from app_user u cross join generate_series(1,5) d where u.email in ('atelier@example.test','studio@example.test')");
   db.update("insert into service_catalog(provider_id,name,duration_minutes,price_mad,category,description) select id,?, ?, ?, ?, ? from app_user where email=?", "Soin visage",45,220,"Beauté","Un soin doux et personnalisé pour prendre du temps pour soi.","atelier@example.test");
   db.update("insert into service_catalog(provider_id,name,duration_minutes,price_mad,category,description) select id,?, ?, ?, ?, ? from app_user where email=?", "Séance coaching",60,300,"Coaching","Une séance individuelle pour avancer à votre rythme.","studio@example.test");
  });

 };}
}
