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
 @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager; @Autowired OverviewService overview; @Autowired AccountService accounts; @Autowired CatalogService catalog; @Autowired JdbcTemplate db; @Autowired BookingService service; @Autowired AvailabilityService availability; @Autowired PasswordEncoder encoder; @Autowired MockMvc mvc;
 String a,b,providerEmail; long serviceId,providerId; Instant start;
 @BeforeEach void setup(){
  assertEquals("reserva_test",db.queryForObject("select current_database()",String.class));
  String suffix=UUID.randomUUID().toString();a="a-"+suffix+"@example.test";b="b-"+suffix+"@example.test";
  String hash=encoder.encode("DemoClient123!");
  db.update("insert into app_user(email,password_hash,role) values (?,?,'CLIENT'),(?,?,'CLIENT'),(?,?,'PROVIDER')",a,hash,b,hash,"p-"+suffix+"@example.test",hash);
  providerEmail="p-"+suffix+"@example.test";
  providerId=db.queryForObject("select id from app_user where email=?",Long.class,providerEmail);
  serviceId=db.queryForObject("insert into service_catalog(provider_id,name,duration_minutes,price_mad) values (?,'Test',60,150) returning id",Long.class,providerId);
  db.update("insert into provider_availability(provider_id,iso_day,starts,ends) select ?,d,'00:00'::time,'23:59'::time from generate_series(1,7) d",providerId);
  start=java.time.LocalDate.now(TimeRules.ZONE).plusDays(100).atTime(10,0).atZone(TimeRules.ZONE).toInstant();
 }
 @Test void espacePrestataireProfilServicesEtRendezVousProteges() throws Exception {
  String profile="{\"displayName\":\"Cabinet Atlas Test\",\"city\":\"Fès\",\"description\":\"Présentation test\"}";
  mvc.perform(put("/api/provider/profile").with(user(a).roles("CLIENT")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(profile)).andExpect(status().isForbidden());
  mvc.perform(put("/api/provider/profile").with(user(providerEmail).roles("PROVIDER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(profile)).andExpect(status().isOk()).andExpect(jsonPath("$.city").value("Fès"));
  mvc.perform(get("/api/catalog/providers/"+providerId)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Cabinet Atlas Test"));
  mvc.perform(put("/api/provider/profile").with(user(providerEmail).roles("PROVIDER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"displayName\":\" \",\"city\":\"Fès\",\"description\":\"\"}")).andExpect(status().isBadRequest());
  String item="{\"name\":\"Service public\",\"durationMinutes\":60,\"priceMad\":150,\"category\":\"Santé\",\"description\":\"Texte public\"}";
  mvc.perform(put("/api/provider/services/"+serviceId).with(user(providerEmail).roles("PROVIDER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(item)).andExpect(status().isOk()).andExpect(jsonPath("$.category").value("Santé"));
  mvc.perform(get("/api/catalog/services/"+serviceId)).andExpect(status().isOk()).andExpect(jsonPath("$.description").value("Texte public"));
  var booking=service.create(a,serviceId,start);
  mvc.perform(get("/api/provider/bookings").with(user(providerEmail).roles("PROVIDER"))).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(booking.id())).andExpect(jsonPath("$[0].email").doesNotExist());
  mvc.perform(get("/api/provider/bookings").with(user(a).roles("CLIENT"))).andExpect(status().isForbidden());
  String other="other-"+UUID.randomUUID()+"@example.test";
  db.update("insert into app_user(email,password_hash,role) values (?,?,'PROVIDER')",other,encoder.encode("DemoPrestataire123!"));
  mvc.perform(get("/api/provider/bookings").with(user(other).roles("PROVIDER"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
  mvc.perform(put("/api/provider/services/"+serviceId).with(user(other).roles("PROVIDER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(item)).andExpect(status().isNotFound());
 }
 @Test void administrationActionsRespectentReglesEtJournal() throws Exception {
  String admin="moderateur-"+UUID.randomUUID()+"@example.test";db.update("insert into app_user(email,password_hash,role) values (?,?,'ADMIN')",admin,encoder.encode("DemoAdmin123!"));
  var auth=user(admin).roles("ADMIN");var active=service.create(a,serviceId,start);
  mvc.perform(post("/api/admin/services/"+serviceId+"/archive").with(user(a).roles("CLIENT")).with(csrf())).andExpect(status().isForbidden());
  mvc.perform(post("/api/admin/services/"+serviceId+"/archive").with(auth)).andExpect(status().isForbidden());
  mvc.perform(post("/api/admin/services/"+serviceId+"/archive").with(auth).with(csrf())).andExpect(status().isConflict());
  assertEquals(0,db.queryForObject("select count(*) from admin_action_log where target_id=?",Integer.class,serviceId));
  mvc.perform(post("/api/admin/bookings/"+active.id()+"/cancel").with(auth).with(csrf())).andExpect(status().isNoContent());
  assertEquals("CANCELLED",db.queryForObject("select status from booking where id=?",String.class,active.id()));
  assertTrue(overview.simulatedEmails(a).stream().anyMatch(e->e.bookingId()==active.id()&&e.kind().equals("CANCELLED")));
  mvc.perform(post("/api/admin/services/"+serviceId+"/archive").with(auth).with(csrf())).andExpect(status().isNoContent());
  mvc.perform(post("/api/admin/services/"+serviceId+"/reactivate").with(auth).with(csrf())).andExpect(status().isNoContent());
  assertEquals(3,db.queryForObject("select count(*) from admin_action_log where actor_id=(select id from app_user where email=?)",Integer.class,admin));
  var late=service.create(a,serviceId,start.plus(4,ChronoUnit.HOURS));
  db.update("update booking set starts_at=clock_timestamp()+interval '23 hours',ends_at=clock_timestamp()+interval '24 hours' where id=?",late.id());
  mvc.perform(post("/api/admin/bookings/"+late.id()+"/cancel").with(auth).with(csrf())).andExpect(status().isConflict());
  assertEquals("PENDING",db.queryForObject("select status from booking where id=?",String.class,late.id()));
  assertEquals(3,db.queryForObject("select count(*) from admin_action_log where actor_id=(select id from app_user where email=?)",Integer.class,admin));
 }
 @Test void paginationBoiteEmailIsoleeEtSansPerte() throws Exception {
  var booking=service.create(a,serviceId,start);
  db.update("insert into notification(recipient_id,booking_id,kind) select (select id from app_user where email=?),?, 'CREATED' from generate_series(1,45)",a,booking.id());
  var ids=new java.util.HashSet<Long>();Long cursor=null;boolean more;
  do{var page=overview.simulatedEmailPage(a,20,cursor);for(var mail:page.items())assertTrue(ids.add(mail.id()));more=page.hasMore();if(more)cursor=page.items().get(page.items().size()-1).id();}while(more);
  assertEquals(46,ids.size());
  mvc.perform(get("/api/simulated-emails/page").with(user(b).roles("CLIENT"))).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
  mvc.perform(get("/api/simulated-emails/page").with(user(a).roles("CLIENT")).param("limit","51")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/simulated-emails/page").with(user(a).roles("CLIENT")).param("beforeId","-1")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/simulated-emails/page")).andExpect(status().isUnauthorized());
 }
 @Test void emailSimuleAnnuleSiTransactionAnnulee(){
  var id=new java.util.concurrent.atomic.AtomicLong();
  new org.springframework.transaction.support.TransactionTemplate(transactionManager).executeWithoutResult(tx->{
   id.set(service.create(a,serviceId,start).id());
   assertEquals(2,db.queryForObject("select count(*) from simulated_email where booking_id=?",Integer.class,id.get()));
   tx.setRollbackOnly();
  });
  assertEquals(0,db.queryForObject("select count(*) from booking where id=?",Integer.class,id.get()));
  assertEquals(0,db.queryForObject("select count(*) from simulated_email where booking_id=?",Integer.class,id.get()));
 }
 @Test void emailsSimulesPropresAuDestinataireEtSuiventLesEvenements() throws Exception {
  var booking=service.create(a,serviceId,start);
  assertTrue(service.pay(a,booking.id()));
  service.reschedule(a,booking.id(),start.plus(2,ChronoUnit.DAYS));
  service.cancel(a,booking.id());
  var emails=overview.simulatedEmails(a);
  assertEquals(java.util.List.of("CANCELLED","RESCHEDULED","CONFIRMED","CREATED"),emails.stream().filter(e->e.bookingId()==booking.id()).map(OverviewService.SimulatedEmail::kind).toList());
  assertTrue(emails.get(0).body().contains("aucun message réel"));
  assertFalse(emails.get(0).reconstructed());assertFalse(emails.get(0).read());
  long emailId=emails.get(0).id();
  mvc.perform(post("/api/simulated-emails/"+emailId+"/read").with(user(b).roles("CLIENT")).with(csrf())).andExpect(status().isNotFound());
  mvc.perform(post("/api/simulated-emails/"+emailId+"/read").with(user(a).roles("CLIENT"))).andExpect(status().isForbidden());
  mvc.perform(post("/api/simulated-emails/"+emailId+"/read").with(user(a).roles("CLIENT")).with(csrf())).andExpect(status().isNoContent());
  assertTrue(overview.simulatedEmails(a).get(0).read());
  assertTrue(overview.simulatedEmails(b).stream().noneMatch(e->e.bookingId()==booking.id()));
  assertEquals(4,overview.simulatedEmails(providerEmail).stream().filter(e->e.bookingId()==booking.id()).count());
  mvc.perform(get("/api/simulated-emails").with(user(a).roles("CLIENT"))).andExpect(status().isOk()).andExpect(jsonPath("$[0].kind").value("CANCELLED"));
  mvc.perform(get("/api/simulated-emails").with(user(b).roles("CLIENT"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
  mvc.perform(get("/api/simulated-emails")).andExpect(status().isUnauthorized());
 }
 @Test void supervisionAdminProtegeeEtFiltree() throws Exception {
  String unique="cabinet-"+UUID.randomUUID();
  db.update("update provider_profile set display_name=?,city='Agadir' where provider_id=?",unique,providerId);
  db.update("update service_catalog set name='Consultation spécialisée',category='TestQA' where id=?",serviceId);
  var book=service.create(a,serviceId,start);
  var admin=user("admin@example.test").roles("ADMIN");
  mvc.perform(get("/api/admin/providers/page").with(admin).param("q",unique).param("status","ACTIVE"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1)).andExpect(jsonPath("$.items[0].id").value(providerId)).andExpect(jsonPath("$.items[0].passwordHash").doesNotExist());
  mvc.perform(get("/api/admin/services/page").with(admin).param("q",unique).param("status","ACTIVE"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(serviceId));
  mvc.perform(get("/api/admin/bookings/page").with(admin).param("q",unique).param("status","PENDING"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(book.id())).andExpect(jsonPath("$.items[0].clientEmail").value(a));
  mvc.perform(get("/api/admin/bookings/page").with(admin).param("q",unique).param("status","CONFIRMED"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
  mvc.perform(get("/api/admin/services/page").with(admin).param("status","BAD" )).andExpect(status().isBadRequest());
  mvc.perform(get("/api/admin/providers/page").with(admin).param("limit","51")).andExpect(status().isBadRequest());
  for(String path:java.util.List.of("providers","services","bookings")){
   mvc.perform(get("/api/admin/"+path+"/page")).andExpect(status().isUnauthorized());
   mvc.perform(get("/api/admin/"+path+"/page").with(user(a).roles("CLIENT"))).andExpect(status().isForbidden());
   mvc.perform(get("/api/admin/"+path+"/page").with(user(providerEmail).roles("PROVIDER"))).andExpect(status().isForbidden());
  }
 }
 @Test void rechercheAdministrationPagineeEtProtegee() throws Exception {
  String prefix="search-"+UUID.randomUUID().toString();
  db.update("insert into app_user(email,password_hash,role) select ? || '-' || n || '@example.test', ?, 'CLIENT' from generate_series(1,45) n",prefix,encoder.encode("DemoClient123!"));
  var seen=new java.util.HashSet<Long>();long cursor=0;boolean more;
  do{var page=accounts.searchUsers(prefix.toUpperCase(java.util.Locale.ROOT),20,cursor);for(var u:page.items())assertTrue(seen.add(u.id()));more=page.hasMore();if(more)cursor=page.items().get(page.items().size()-1).id();}while(more);
  assertEquals(45,seen.size());
  mvc.perform(get("/api/admin/users/page").with(user("admin@example.test").roles("ADMIN")).param("q",prefix).param("limit","20"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(20)).andExpect(jsonPath("$.hasMore").value(true)).andExpect(jsonPath("$.items[0].passwordHash").doesNotExist());
  mvc.perform(get("/api/admin/users/page").with(user("admin@example.test").roles("ADMIN")).param("q","client").param("limit","1")).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].role").value("CLIENT"));
  mvc.perform(get("/api/admin/users/page").with(user("admin@example.test").roles("ADMIN")).param("q","%"+prefix)).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
  mvc.perform(get("/api/admin/users/page").with(user("admin@example.test").roles("ADMIN")).param("limit","51")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/admin/users/page").with(user("admin@example.test").roles("ADMIN")).param("afterId","-1")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/admin/users/page").with(user(a).roles("CLIENT"))).andExpect(status().isForbidden());
  mvc.perform(get("/api/admin/users/page").with(user(providerEmail).roles("PROVIDER"))).andExpect(status().isForbidden());
  mvc.perform(get("/api/admin/users/page")).andExpect(status().isUnauthorized());
 }
 @Test void paginationPrestataireParCurseurSansLimiteDeCentEtSansFuite() throws Exception {
  db.update("""
   insert into booking(client_id,provider_id,service_id,starts_at,ends_at,expires_at,status)
   select (select id from app_user where email=?),?,?, '2031-01-01T10:00:00Z'::timestamptz, '2031-01-01T11:00:00Z'::timestamptz, now(), 'CANCELLED'
   from generate_series(1,105)
   """,a,providerId,serviceId);
  var seen=new java.util.HashSet<Long>(); Instant cursorStart=null; Long cursorId=null; boolean more;
  do {var page=service.providerPage(providerEmail,10,cursorStart,cursorId);assertTrue(page.items().size()<=10);
   for(var booking:page.items())assertTrue(seen.add(booking.id()),"Doublon entre pages");
   more=page.hasMore(); if(more){var last=page.items().get(page.items().size()-1);cursorStart=last.start();cursorId=last.id();}
  } while(more);
  assertEquals(105,seen.size());
  mvc.perform(get("/api/provider/bookings/page").with(user(providerEmail).roles("PROVIDER")).param("limit","10"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(10)).andExpect(jsonPath("$.hasMore").value(true)).andExpect(jsonPath("$.items[0].email").doesNotExist());
  var first=service.providerPage(providerEmail,10,null,null);var last=first.items().get(first.items().size()-1);
  mvc.perform(get("/api/provider/bookings/page").with(user(providerEmail).roles("PROVIDER")).param("limit","10").param("beforeStart",last.start().toString()).param("beforeId",Long.toString(last.id()))).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(10)).andExpect(jsonPath("$.items[0].id").value(service.providerPage(providerEmail,10,last.start(),last.id()).items().get(0).id()));
  mvc.perform(get("/api/provider/bookings/page").with(user(providerEmail).roles("PROVIDER")).param("status","CANCELLED").param("limit","10")).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(10)).andExpect(jsonPath("$.items[0].status").value("CANCELLED"));
  mvc.perform(get("/api/provider/bookings/page").with(user(providerEmail).roles("PROVIDER")).param("status","PENDING")).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
  mvc.perform(get("/api/provider/bookings/page").with(user(providerEmail).roles("PROVIDER")).param("status","INVALIDE")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/provider/bookings/page").with(user(providerEmail).roles("PROVIDER")).param("limit","51")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/provider/bookings/page").with(user(providerEmail).roles("PROVIDER")).param("beforeId","1")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/provider/bookings/page").with(user(a).roles("CLIENT"))).andExpect(status().isForbidden());
  String other="page-"+UUID.randomUUID()+"@example.test";db.update("insert into app_user(email,password_hash,role) values (?,?,'PROVIDER')",other,encoder.encode("DemoPrestataire123!"));
  mvc.perform(get("/api/provider/bookings/page").with(user(other).roles("PROVIDER"))).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0)).andExpect(jsonPath("$.hasMore").value(false));
 }
 @Test void cataloguePublicFiltreEtMasqueServicesArchives() throws Exception {
  db.update("update provider_profile set display_name='Cabinet Unique', city='Rabat', description='Présentation publique' where provider_id=?",providerId);
  db.update("update service_catalog set name='Soin Unique',category='Bien-être',description='Description publique' where id=?",serviceId);
  mvc.perform(get("/api/catalog/services").param("q","Soin Unique").param("city","rabat").param("category","Bien-être"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1)).andExpect(jsonPath("$.items[0].id").value(serviceId)).andExpect(jsonPath("$.items[0].email").doesNotExist());
  mvc.perform(get("/api/catalog/services/"+serviceId)).andExpect(status().isOk()).andExpect(jsonPath("$.providerName").value("Cabinet Unique")).andExpect(jsonPath("$.email").doesNotExist());
  mvc.perform(get("/api/catalog/providers/"+providerId)).andExpect(status().isOk()).andExpect(jsonPath("$.services[0].id").value(serviceId)).andExpect(jsonPath("$.email").doesNotExist());
  mvc.perform(get("/api/catalog/services").param("limit","51")).andExpect(status().isBadRequest());
  db.update("update service_catalog set active=false where id=?",serviceId);
  mvc.perform(get("/api/catalog/services/"+serviceId)).andExpect(status().isNotFound());
  mvc.perform(get("/api/catalog/providers/"+providerId)).andExpect(status().isNotFound());
  db.update("update service_catalog set active=true where id=?",serviceId);
  db.update("update app_user set enabled=false where id=?",providerId);
  mvc.perform(get("/api/catalog/services/"+serviceId)).andExpect(status().isNotFound());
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

 @Test void annulationRespecteDelaiEtLibereCreneau(){
  var booking=service.create(a,serviceId,start);service.pay(a,booking.id());service.cancel(a,booking.id());
  assertEquals("CANCELLED",db.queryForObject("select status from booking where id=?",String.class,booking.id()));
  assertEquals("PENDING",service.create(b,serviceId,start).status());
  Instant bientot=Instant.now().plus(23,ChronoUnit.HOURS).truncatedTo(ChronoUnit.HOURS);
  var near=service.create(a,serviceId,bientot);
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.cancel(a,near.id()));
  assertEquals("PENDING",db.queryForObject("select status from booking where id=?",String.class,near.id()));
 }
 @Test void reportRefuseConserveAncienCreneauPuisReportReussi(){
  var old=service.create(a,serviceId,start);service.pay(a,old.id());
  var occupied=start.plus(2,ChronoUnit.HOURS);service.create(b,serviceId,occupied);
  assertThrows(DataIntegrityViolationException.class,()->service.reschedule(a,old.id(),occupied));
  assertEquals(start,service.mine(a).stream().filter(x->x.id()==old.id()).findFirst().orElseThrow().start());
  var moved=service.reschedule(a,old.id(),start.plus(4,ChronoUnit.HOURS));
  assertEquals(start.plus(4,ChronoUnit.HOURS),moved.start());assertEquals("CONFIRMED",moved.status());
  assertEquals("PENDING",service.create(b,serviceId,start).status());
 }
 @Test void horairesEtCongesProtegentReservationsActives(){
  var old=service.create(a,serviceId,start);service.pay(a,old.id());
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->availability.addLeave(providerEmail,start.minus(1,ChronoUnit.MINUTES),start.plus(10,ChronoUnit.MINUTES)));
  int day=start.atZone(TimeRules.ZONE).getDayOfWeek().getValue();
  long window=availability.windows(providerId).stream().filter(w->w.day()==day).findFirst().orElseThrow().id();
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->availability.removeWindow(providerEmail,window));
  var free=start.plus(4,ChronoUnit.HOURS);availability.addLeave(providerEmail,free,free.plus(1,ChronoUnit.HOURS));
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.create(b,serviceId,free));
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.create(b,serviceId,start.atZone(TimeRules.ZONE).toLocalDate().atTime(23,30).atZone(TimeRules.ZONE).toInstant()));
 }
 @Test void absenceEtReservationConcurrentesNePeuventCoexister() throws Exception {
  var pool=Executors.newFixedThreadPool(2);var gate=new CountDownLatch(1);
  try {
   var reserve=pool.submit(()->{gate.await();try{service.create(a,serviceId,start);return true;}catch(org.springframework.web.server.ResponseStatusException e){return false;}});
   var leave=pool.submit(()->{gate.await();try{availability.addLeave(providerEmail,start,start.plus(1,ChronoUnit.HOURS));return true;}catch(org.springframework.web.server.ResponseStatusException e){return false;}});
   gate.countDown();assertNotEquals(reserve.get(20,TimeUnit.SECONDS),leave.get(20,TimeUnit.SECONDS));
  }finally{pool.shutdownNow();}
 }
 @Test void droitsApiProviderEtAnnulationAutrui() throws Exception {
  mvc.perform(get("/api/provider/availability").with(user(a).roles("CLIENT"))).andExpect(status().isForbidden());
  mvc.perform(post("/api/provider/leaves").with(user(a).roles("CLIENT")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"start\":\"2031-07-15T10:00:00\",\"end\":\"2031-07-15T11:00:00\"}")).andExpect(status().isForbidden());
  var booking=service.create(a,serviceId,start);
  mvc.perform(post("/api/bookings/"+booking.id()+"/cancel").with(user(b).roles("CLIENT")).with(csrf())).andExpect(status().isNotFound());
 }

 @Test void apiPrestataireEtReportClient() throws Exception {
  mvc.perform(get("/api/provider/availability").with(user(providerEmail).roles("PROVIDER"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(7));
  mvc.perform(post("/api/provider/availability").with(user(providerEmail).roles("PROVIDER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"day\":1,\"start\":\"08:00\",\"end\":\"09:00\"}")).andExpect(status().isCreated());
  var booking=service.create(a,serviceId,start);
  var target=start.plus(3,ChronoUnit.HOURS);
  mvc.perform(patch("/api/bookings/"+booking.id()+"/reschedule").with(user(a).roles("CLIENT")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"start\":\""+target+"\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.start").value(target.toString()));
  mvc.perform(post("/api/bookings/"+booking.id()+"/cancel").with(user(a).roles("CLIENT")).with(csrf())).andExpect(status().isNoContent());
  assertEquals("CANCELLED",db.queryForObject("select status from booking where id=?",String.class,booking.id()));
 }

 @Test void rechercheCreneauxRespecteReservationsCongesEtExpiration() throws Exception {
  var day=java.time.LocalDate.now(TimeRules.ZONE).plusDays(10);
  var base=day.atTime(10,0).atZone(TimeRules.ZONE).toInstant();
  var booking=service.create(a,serviceId,base);
  var leave=availability.addLeave(providerEmail,base.plus(2,ChronoUnit.HOURS),base.plus(3,ChronoUnit.HOURS));
  var slots=availability.freeSlots(serviceId,day);
  assertFalse(slots.stream().anyMatch(x->x.start().equals(base)));
  assertFalse(slots.stream().anyMatch(x->x.start().equals(base.minus(30,ChronoUnit.MINUTES))));
  assertTrue(slots.stream().anyMatch(x->x.start().equals(base.plus(1,ChronoUnit.HOURS))));
  assertFalse(slots.stream().anyMatch(x->x.start().equals(base.plus(2,ChronoUnit.HOURS))));
  db.update("update booking set expires_at=clock_timestamp()-interval '1 second' where id=?",booking.id());
  assertTrue(availability.freeSlots(serviceId,day).stream().anyMatch(x->x.start().equals(base)));
  availability.removeLeave(providerEmail,leave.id());
  assertTrue(availability.freeSlots(serviceId,day).stream().anyMatch(x->x.start().equals(base.plus(2,ChronoUnit.HOURS))));
  mvc.perform(get("/api/services/"+serviceId+"/slots").param("date",day.toString())).andExpect(status().isOk()).andExpect(jsonPath("$[0].start").exists());
 }
 @Test void rechercheCreneauxValideDateEtService() throws Exception {
  var today=java.time.LocalDate.now(TimeRules.ZONE);
  mvc.perform(get("/api/services/"+serviceId+"/slots").param("date",today.minusDays(1).toString())).andExpect(status().isBadRequest());
  mvc.perform(get("/api/services/"+serviceId+"/slots").param("date",today.plusDays(91).toString())).andExpect(status().isBadRequest());
  mvc.perform(get("/api/services/999999999/slots").param("date",today.plusDays(10).toString())).andExpect(status().isNotFound());
  mvc.perform(get("/api/services/"+serviceId+"/slots").param("date","incorrect")).andExpect(status().isBadRequest());
 }

 @Test void catalogueCreationModificationArchivageEtDroits() throws Exception {
  String payload="{\"name\":\"Massage test\",\"durationMinutes\":45,\"priceMad\":\"199.50\"}";
  mvc.perform(post("/api/provider/services").with(user(a).roles("CLIENT")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(payload)).andExpect(status().isForbidden());
  mvc.perform(post("/api/provider/services").with(user(providerEmail).roles("PROVIDER")).contentType(MediaType.APPLICATION_JSON).content(payload)).andExpect(status().isForbidden());
  mvc.perform(post("/api/provider/services").with(user(providerEmail).roles("PROVIDER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(payload)).andExpect(status().isCreated()).andExpect(jsonPath("$.priceMad").value("199.50"));
  long id=db.queryForObject("select id from service_catalog where provider_id=? and name='Massage test'",Long.class,providerId);
  mvc.perform(put("/api/provider/services/"+id).with(user(providerEmail).roles("PROVIDER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Massage modifié\",\"durationMinutes\":30,\"priceMad\":0}")).andExpect(status().isOk()).andExpect(jsonPath("$.durationMinutes").value(30));
  mvc.perform(delete("/api/provider/services/"+id).with(user(providerEmail).roles("PROVIDER")).with(csrf())).andExpect(status().isNoContent());
  mvc.perform(get("/api/services/"+id+"/availability")).andExpect(status().isNotFound());
  mvc.perform(get("/api/services/"+id+"/slots").param("date",java.time.LocalDate.now(TimeRules.ZONE).plusDays(1).toString())).andExpect(status().isNotFound());
  assertTrue(service.services().stream().noneMatch(x->x.id()==id));
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.create(a,id,start));
 }
 @Test void catalogueValidationEtProprietaire() throws Exception {
  for(String payload : java.util.List.of("{\"name\":\" \",\"durationMinutes\":60,\"priceMad\":5}","{\"name\":\"X\",\"durationMinutes\":0,\"priceMad\":5}","{\"name\":\"X\",\"durationMinutes\":60,\"priceMad\":-1}","{\"name\":\"X\",\"durationMinutes\":60,\"priceMad\":1.001}"))
   mvc.perform(post("/api/provider/services").with(user(providerEmail).roles("PROVIDER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(payload)).andExpect(status().isBadRequest());
  String other="other-"+UUID.randomUUID()+"@example.test";db.update("insert into app_user(email,password_hash,role) values (?,?,'PROVIDER')",other,encoder.encode("x"));
  mvc.perform(delete("/api/provider/services/"+serviceId).with(user(other).roles("PROVIDER")).with(csrf())).andExpect(status().isNotFound());
  mvc.perform(put("/api/provider/services/"+serviceId).with(user(other).roles("PROVIDER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"X\",\"durationMinutes\":60,\"priceMad\":1}")).andExpect(status().isNotFound());
 }
 @Test void serviceActifProtegeEtHistoriqueConserve() throws Exception {
  var booking=service.create(a,serviceId,start);
  mvc.perform(delete("/api/provider/services/"+serviceId).with(user(providerEmail).roles("PROVIDER")).with(csrf())).andExpect(status().isConflict());
  mvc.perform(put("/api/provider/services/"+serviceId).with(user(providerEmail).roles("PROVIDER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"X\",\"durationMinutes\":60,\"priceMad\":1}")).andExpect(status().isConflict());
  service.cancel(a,booking.id());
  mvc.perform(delete("/api/provider/services/"+serviceId).with(user(providerEmail).roles("PROVIDER")).with(csrf())).andExpect(status().isNoContent());
  assertEquals("CANCELLED",db.queryForObject("select status from booking where id=?",String.class,booking.id()));
  assertFalse(db.queryForObject("select active from service_catalog where id=?",Boolean.class,serviceId));
 }
 @Test void archivageEtReservationEnConcurrenceNeReussissentPasEnsemble() throws Exception {
  var pool=Executors.newFixedThreadPool(2);var gate=new CountDownLatch(1);
  try{
   var book=pool.submit(()->{gate.await();try{service.create(a,serviceId,start);return true;}catch(org.springframework.web.server.ResponseStatusException e){return false;}});
   var arch=pool.submit(()->{gate.await();try{catalog.archive(providerEmail,serviceId);return true;}catch(org.springframework.web.server.ResponseStatusException e){return false;}});
   gate.countDown();assertNotEquals(book.get(20,TimeUnit.SECONDS),arch.get(20,TimeUnit.SECONDS));
  }finally{pool.shutdownNow();}
 }

 @Test void desactivationRefuseeAvecReservationActiveEtCacheServices() throws Exception {
  var booking=service.create(a,serviceId,start);
  long client=db.queryForObject("select id from app_user where email=?",Long.class,a);
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->accounts.setEnabled("admin",client,false));
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->accounts.setEnabled("admin",providerId,false));
  service.cancel(a,booking.id());accounts.setEnabled("admin",providerId,false);
  assertTrue(service.services().stream().noneMatch(x->x.id()==serviceId));
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.create(b,serviceId,start));
 }
 @Test void reservationEtDesactivationDuClientSontSerialisees() throws Exception {
  long client=db.queryForObject("select id from app_user where email=?",Long.class,a);
  var pool=Executors.newFixedThreadPool(2);var gate=new CountDownLatch(1);
  try{
   var book=pool.submit(()->{gate.await();try{service.create(a,serviceId,start);return true;}catch(org.springframework.web.server.ResponseStatusException e){return false;}});
   var disable=pool.submit(()->{gate.await();try{accounts.setEnabled("admin",client,false);return true;}catch(org.springframework.web.server.ResponseStatusException e){return false;}});
   gate.countDown();assertNotEquals(book.get(20,TimeUnit.SECONDS),disable.get(20,TimeUnit.SECONDS));
  }finally{pool.shutdownNow();}
 }
 @Test void recuperationIndisponibleHorsDemo() throws Exception {
  mvc.perform(post("/api/auth/reset-request").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"x@example.test\"}")).andExpect(status().isServiceUnavailable());
 }

 @Test void notificationsTransactionnellesEtPrivees() throws Exception {
  var first=service.create(a,serviceId,start);
  assertEquals("CREATED",overview.notices(a).get(0).kind());assertEquals("CREATED",overview.notices(providerEmail).get(0).kind());
  assertTrue(overview.notices(b).isEmpty());
  service.pay(a,first.id());service.reschedule(a,first.id(),start.plus(2,ChronoUnit.HOURS));service.cancel(a,first.id());
  assertEquals(java.util.List.of("CANCELLED","RESCHEDULED","CONFIRMED","CREATED"),overview.notices(a).stream().map(OverviewService.Notice::kind).toList());
  var notice=overview.notices(a).get(0);
  mvc.perform(post("/api/notifications/"+notice.id()+"/read").with(user(b).roles("CLIENT")).with(csrf())).andExpect(status().isNotFound());
  mvc.perform(post("/api/notifications/"+notice.id()+"/read").with(user(a).roles("CLIENT")).with(csrf())).andExpect(status().isNoContent());
  assertTrue(overview.notices(a).get(0).read());
 }
 @Test void echecReservationNeCreePasNotificationEtExpirationNotifie(){
  var first=service.create(a,serviceId,start);
  assertThrows(DataIntegrityViolationException.class,()->service.create(b,serviceId,start));
  assertTrue(overview.notices(b).isEmpty());assertEquals(1,overview.notices(a).size());
  db.update("update booking set expires_at=clock_timestamp()-interval '1 second' where id=?",first.id());service.expire();
  assertEquals("EXPIRED",overview.notices(a).get(0).kind());assertEquals("EXPIRED",overview.notices(providerEmail).get(0).kind());
 }
 @Test void tableauDeBordIsoleParUtilisateurEtProtege() throws Exception {
  var booking=service.create(a,serviceId,start);service.pay(a,booking.id());
  assertEquals(1,overview.dashboard(a).confirmed());assertEquals(0,overview.dashboard(b).confirmed());assertEquals(1,overview.dashboard(providerEmail).confirmed());
  mvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/dashboard").with(user(a).roles("CLIENT"))).andExpect(status().isOk()).andExpect(jsonPath("$.confirmed").value(1));
  mvc.perform(post("/api/notifications/1/read").with(user(a).roles("CLIENT"))).andExpect(status().isForbidden());
 }
 @Test void recherchePasVariableEtValidationHttp() throws Exception {
  var day=java.time.LocalDate.now(TimeRules.ZONE).plusDays(10);var tenFive=day.atTime(10,5).atZone(TimeRules.ZONE).toInstant();
  assertTrue(availability.freeSlots(serviceId,day,5).stream().anyMatch(x->x.start().equals(tenFive)));
  assertFalse(availability.freeSlots(serviceId,day,15).stream().anyMatch(x->x.start().equals(tenFive)));
  mvc.perform(get("/api/services/"+serviceId+"/slots").param("date",day.toString()).param("step","7")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/services/"+serviceId+"/slots").param("date",day.toString()).param("step","30")).andExpect(status().isOk());
 }

 @Test void instantanePrixResisteAuReportEtAuxModifications(){
  var original=service.create(a,serviceId,start);
  assertEquals("Test",original.serviceName());assertEquals("150.00",original.priceMad());
  var moved=service.reschedule(a,original.id(),start.plus(2,ChronoUnit.HOURS));
  assertEquals("150.00",moved.priceMad());service.cancel(a,original.id());
  catalog.update(providerEmail,serviceId,new CatalogService.Input("Nouveau nom",60,new java.math.BigDecimal("250.00")));
  var historique=service.mine(a).stream().filter(x->x.id()==original.id()).findFirst().orElseThrow();
  assertEquals("Test",historique.serviceName());assertEquals("150.00",historique.priceMad());
  assertThrows(org.springframework.dao.DataAccessException.class,()->db.update("update booking set price_mad_snapshot=1 where id=?",original.id()));
  assertEquals("250.00",service.create(b,serviceId,start).priceMad());
 }
 @Test void reactiverServiceUniquementProprietaire() throws Exception {
  catalog.archive(providerEmail,serviceId);
  String other="p-"+UUID.randomUUID()+"@example.test";db.update("insert into app_user(email,password_hash,role) values (?,?,'PROVIDER')",other,encoder.encode("x"));
  mvc.perform(post("/api/provider/services/"+serviceId+"/reactivate").with(user(a).roles("CLIENT")).with(csrf())).andExpect(status().isForbidden());
  mvc.perform(post("/api/provider/services/"+serviceId+"/reactivate").with(user(other).roles("PROVIDER")).with(csrf())).andExpect(status().isNotFound());
  mvc.perform(post("/api/provider/services/"+serviceId+"/reactivate").with(user(providerEmail).roles("PROVIDER"))).andExpect(status().isForbidden());
  mvc.perform(post("/api/provider/services/"+serviceId+"/reactivate").with(user(providerEmail).roles("PROVIDER")).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.active").value(true));
  assertTrue(service.services().stream().anyMatch(x->x.id()==serviceId));
 }
 @Test void notificationsToutLireIsolentLesDestinataires() throws Exception {
  service.create(a,serviceId,start);assertEquals(1,overview.dashboard(a).unreadNotifications());assertEquals(1,overview.dashboard(providerEmail).unreadNotifications());
  mvc.perform(post("/api/notifications/read-all").with(user(a).roles("CLIENT")).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.updated").value(1));
  assertEquals(0,overview.dashboard(a).unreadNotifications());assertEquals(1,overview.dashboard(providerEmail).unreadNotifications());
 }
 @Test void rechercheMinuteEtFrontieres(){
  var day=java.time.LocalDate.now(TimeRules.ZONE).plusDays(10);var minute=day.atTime(10,1).atZone(TimeRules.ZONE).toInstant();
  assertTrue(availability.freeSlots(serviceId,day,1).stream().anyMatch(x->x.start().equals(minute)));
  assertFalse(availability.freeSlots(serviceId,day,5).stream().anyMatch(x->x.start().equals(minute)));
  var leave=availability.addLeave(providerEmail,minute.plus(60,ChronoUnit.MINUTES),minute.plus(90,ChronoUnit.MINUTES));
  assertTrue(availability.freeSlots(serviceId,day,1).stream().anyMatch(x->x.start().equals(minute)));
  assertFalse(availability.freeSlots(serviceId,day,1).stream().anyMatch(x->x.start().equals(minute.plus(1,ChronoUnit.MINUTES))));
  availability.removeLeave(providerEmail,leave.id());
 }

}
