package ma.reservaqa;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration @Profile("demo")
class DemoData {
 @Bean ApplicationRunner demo(JdbcTemplate db, PasswordEncoder encoder){return args->{
  db.update("insert into app_user(email,password_hash,role) values (?,?,?) on conflict(email) do nothing","client@example.test",encoder.encode("DemoClient123!"),"CLIENT");
  db.update("insert into app_user(email,password_hash,role) values (?,?,?) on conflict(email) do nothing","client2@example.test",encoder.encode("DemoClient123!"),"CLIENT");
  db.update("insert into app_user(email,password_hash,role) values (?,?,?) on conflict(email) do nothing","prestataire@example.test",encoder.encode("DemoPrestataire123!"),"PROVIDER");
  db.update("insert into app_user(email,password_hash,role) values (?,?,?) on conflict(email) do nothing","admin@example.test",encoder.encode("DemoAdmin123!"),"ADMIN");
  int seedService=db.update("insert into demo_seed_state(seed_key) values ('service-demo-v1') on conflict do nothing");
  if(seedService==1) db.update("insert into service_catalog(provider_id,name,duration_minutes,price_mad) select id,'Consultation découverte',60,150 from app_user where email='prestataire@example.test' and not exists (select 1 from service_catalog where provider_id=app_user.id and name='Consultation découverte')");
  int first=db.update("insert into demo_seed_state(seed_key) values ('weekly-demo-v1') on conflict do nothing");
  if(first==1) db.update("insert into provider_availability(provider_id,iso_day,starts,ends) select u.id,d,'09:00'::time,'18:00'::time from app_user u cross join generate_series(1,5) d where u.email='prestataire@example.test'");
 };}
}
