package ma.reservaqa;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named="RESERVA_TEST_DB_URL",matches=".+")
class PostgresBookingTest {
 @DynamicPropertySource static void dbConfig(DynamicPropertyRegistry r){
  String url=System.getenv("RESERVA_TEST_DB_URL");
  if(url==null||!url.matches("jdbc:postgresql://[^/]+/reserva_test(?:\\?.*)?"))throw new IllegalStateException("La base de test doit s'appeler exactement reserva_test.");
  r.add("spring.datasource.url",()->url);
  r.add("spring.datasource.username",()->System.getenv().getOrDefault("RESERVA_TEST_DB_USER","reserva"));
  r.add("spring.datasource.password",()->System.getenv().getOrDefault("RESERVA_TEST_DB_PASSWORD",""));
 }
 @Autowired JdbcTemplate db; @Autowired BookingService service; @Autowired PasswordEncoder encoder; @Autowired MockMvc mvc;
 String a,b; long serviceId; Instant start;
 @BeforeEach void setup(){
  assertEquals("reserva_test",db.queryForObject("select current_database()",String.class));
  String suffix=UUID.randomUUID().toString();a="a-"+suffix+"@example.test";b="b-"+suffix+"@example.test";
  String hash=encoder.encode("DemoClient123!");
  db.update("insert into app_user(email,password_hash,role) values (?,?,'CLIENT'),(?,?,'CLIENT'),(?,?,'PROVIDER')",a,hash,b,hash,"p-"+suffix+"@example.test",hash);
  long provider=db.queryForObject("select id from app_user where email=?",Long.class,"p-"+suffix+"@example.test");
  serviceId=db.queryForObject("insert into service_catalog(provider_id,name,duration_minutes,price_mad) values (?,'Test',60,150) returning id",Long.class,provider);
  start=Instant.now().plus(100,ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
 }
 @Test void deuxClientsEnConcurrenceUneSeuleReservation() throws Exception {
  var pool=Executors.newFixedThreadPool(2);var gate=new CountDownLatch(1);
  try{
   Callable<Object> first=()->{gate.await();try{return service.create(a,serviceId,start);}catch(DataIntegrityViolationException e){return e;}};
   Callable<Object> second=()->{gate.await();try{return service.create(b,serviceId,start);}catch(DataIntegrityViolationException e){return e;}};
   var x=pool.submit(first);var y=pool.submit(second);gate.countDown();Object xx=x.get(20,TimeUnit.SECONDS),yy=y.get(20,TimeUnit.SECONDS);
   assertTrue((xx instanceof BookingService.BookingDto && yy instanceof DataIntegrityViolationException)||(yy instanceof BookingService.BookingDto && xx instanceof DataIntegrityViolationException));
   assertEquals(1,db.queryForObject("select count(*) from booking where service_id=? and status='PENDING'",Integer.class,serviceId));
  }finally{pool.shutdownNow();}
 }
 @Test void chevauchementPartielRefuseMaisIntervalleConsecutifAccepte(){
  service.create(a,serviceId,start);
  assertThrows(DataIntegrityViolationException.class,()->service.create(b,serviceId,start.plus(30,ChronoUnit.MINUTES)));
  assertEquals("PENDING",service.create(b,serviceId,start.plus(60,ChronoUnit.MINUTES)).status());
 }
 @Test void nettoyageAvantReservationEtPaiementTardif(){
  var first=service.create(a,serviceId,start);
  db.update("update booking set expires_at=clock_timestamp()-interval '1 second' where id=?",first.id());
  assertFalse(service.pay(a,first.id()));
  assertEquals("EXPIRED",db.queryForObject("select status from booking where id=?",String.class,first.id()));
  var replacement=service.create(b,serviceId,start);
  assertTrue(service.pay(b,replacement.id()));
  assertEquals("CONFIRMED",db.queryForObject("select status from booking where id=?",String.class,replacement.id()));
 }
 @Test void nettoyageOpportunLibereReservationEchue(){
  var old=service.create(a,serviceId,start);db.update("update booking set expires_at=clock_timestamp()-interval '1 second' where id=?",old.id());
  assertEquals("PENDING",service.create(b,serviceId,start).status());
  assertEquals("EXPIRED",db.queryForObject("select status from booking where id=?",String.class,old.id()));
 }
 @Test void droitsCsrfEtReponseConflitHttp() throws Exception {
  String json="{\"serviceId\":"+serviceId+",\"start\":\""+start+"\"}";
  mvc.perform(post("/api/auth/login").with(csrf()).param("username",a).param("password","DemoClient123!")).andExpect(status().isNoContent());
  mvc.perform(post("/api/bookings").with(user(a).roles("CLIENT")).contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isForbidden());
  mvc.perform(post("/api/bookings").with(user("prestataire@example.test").roles("PROVIDER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isForbidden());
  mvc.perform(post("/api/bookings").with(user(a).roles("CLIENT")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"));
  mvc.perform(post("/api/bookings").with(user(b).roles("CLIENT")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isConflict());
  long id=db.queryForObject("select id from booking where service_id=?",Long.class,serviceId);
  mvc.perform(post("/api/bookings/"+id+"/pay").with(user(b).roles("CLIENT")).with(csrf())).andExpect(status().isNotFound());
 }
 @Test void paiementEtExpirationSimultanesNeConfirmentPasUneDemandeEchue() throws Exception {
  var booking=service.create(a,serviceId,start);db.update("update booking set expires_at=clock_timestamp()-interval '1 second' where id=?",booking.id());
  var pool=Executors.newFixedThreadPool(2);var gate=new CountDownLatch(1);
  try {var payment=pool.submit(()->{gate.await();return service.pay(a,booking.id());});var cleanup=pool.submit(()->{gate.await();service.expire();return true;});
   gate.countDown();assertFalse(payment.get(20,TimeUnit.SECONDS));cleanup.get(20,TimeUnit.SECONDS);
   assertEquals("EXPIRED",db.queryForObject("select status from booking where id=?",String.class,booking.id()));
  }finally{pool.shutdownNow();}
 }
 @Test void dateLocaleCasablancaEstConvertieEnInstantUtc() throws Exception {
  var local=java.time.LocalDateTime.of(2031,7,15,10,30);
  var expected=local.atZone(java.time.ZoneId.of("Africa/Casablanca")).toInstant();
  String json="{\"serviceId\":"+serviceId+",\"localStart\":\""+local+"\"}";
  mvc.perform(post("/api/bookings").with(user(a).roles("CLIENT")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.start").value(expected.toString()));
 }

}
