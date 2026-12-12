package ma.reservaqa;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("demo")
@EnabledIfEnvironmentVariable(named="RESERVA_TEST_DB_URL",matches=".+")
class AccountIntegrationTest {
 @DynamicPropertySource static void config(DynamicPropertyRegistry r){
  String url=System.getenv("RESERVA_TEST_DB_URL");
  if(url==null||!url.matches("jdbc:postgresql://[^/]+/reserva_test(?:\\?.*)?"))throw new IllegalStateException("Base reserva_test requise");
  r.add("spring.datasource.url",()->url);r.add("spring.datasource.username",()->System.getenv().getOrDefault("RESERVA_TEST_DB_USER","reserva"));r.add("spring.datasource.password",()->System.getenv().getOrDefault("RESERVA_TEST_DB_PASSWORD",""));
 }
 @Autowired DemoScenarioData scenarios; @Autowired MockMvc mvc; @Autowired JdbcTemplate db; @Autowired AccountService accounts; @Autowired PasswordEncoder encoder;
 String email,admin; final String password="Original123!";
 @BeforeEach void setup(){
  String suffix=UUID.randomUUID().toString();email="client-"+suffix+"@example.test";admin="admin-"+suffix+"@example.test";
  db.update("insert into app_user(email,password_hash,role) values (?,?,'ADMIN')",admin,encoder.encode(password));
 }
 String registration(String role){return "{\"email\":\""+email+"\",\"password\":\""+password+"\",\"role\":\""+role+"\"}";}
 MockHttpSession login(String email,String password)throws Exception{return (MockHttpSession)mvc.perform(post("/api/auth/login").with(csrf()).param("username",email).param("password",password)).andExpect(status().isNoContent()).andReturn().getRequest().getSession(false);}
 @Test void scenariosDemonstrationIsolesEtIdempotents(){
  scenarios.seed();
  long owner=db.queryForObject("select id from app_user where email=?",Long.class,DemoScenarioData.PROVIDER);
  int services=db.queryForObject("select count(*) from service_catalog where provider_id=?",Integer.class,owner);
  int bookings=db.queryForObject("select count(*) from booking where provider_id=?",Integer.class,owner);
  assertEquals(3,services);assertEquals(5,bookings);
  assertEquals(1,db.queryForObject("select count(*) from booking where provider_id=? and status='CONFIRMED'",Integer.class,owner));
  scenarios.seed();assertEquals(services,db.queryForObject("select count(*) from service_catalog where provider_id=?",Integer.class,owner));
  assertEquals(bookings,db.queryForObject("select count(*) from booking where provider_id=?",Integer.class,owner));
 }
 @Test void inscriptionEtDroits() throws Exception {
  mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration("CLIENT"))).andExpect(status().isForbidden());
  mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(registration("ADMIN"))).andExpect(status().isBadRequest());
  mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(registration("CLIENT"))).andExpect(status().isCreated());
  mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(registration("CLIENT"))).andExpect(status().isConflict());
  var session=login(email,password);
  mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
  mvc.perform(get("/api/admin/users").session(session)).andExpect(status().isForbidden());
 }
 @Test void resetUniqueExpirationEtInvalidationSessions() throws Exception {
  accounts.register(new AccountService.Registration(email,password,"CLIENT"));var old=login(email,password);var adminSession=login(admin,password);
  mvc.perform(post("/api/auth/reset-request").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"email\":\""+email+"\"}")).andExpect(status().isNoContent());
  mvc.perform(get("/api/admin/demo-mailbox").session(old).param("email",email)).andExpect(status().isForbidden());
  mvc.perform(get("/api/admin/demo-mailbox").session(adminSession).param("email",email)).andExpect(status().isOk());
  String token=accounts.readDemoMessage(email);
  mvc.perform(post("/api/auth/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"token\":\""+token+"\",\"password\":\"Nouveau123!\"}")).andExpect(status().isNoContent());
  mvc.perform(get("/api/auth/me").session(old)).andExpect(status().isUnauthorized());
  mvc.perform(post("/api/auth/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"token\":\""+token+"\",\"password\":\"Nouveau123!\"}")).andExpect(status().isBadRequest());
  login(email,"Nouveau123!");
  accounts.requestReset(email);String expired=accounts.readDemoMessage(email);db.update("update password_reset set expires_at=clock_timestamp() where user_id=(select id from app_user where email=?)",email);
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->accounts.reset(expired,"AutreMot123!"));
 }
 @Test void adminActiveDesactiveEtInvalideSession() throws Exception {
  accounts.register(new AccountService.Registration(email,password,"CLIENT"));var client=login(email,password);var adminSession=login(admin,password);
  long id=db.queryForObject("select id from app_user where email=?",Long.class,email);
  mvc.perform(patch("/api/admin/users/"+id+"/enabled").session(adminSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}")).andExpect(status().isNoContent());
  mvc.perform(get("/api/auth/me").session(client)).andExpect(status().isUnauthorized());
  mvc.perform(post("/api/auth/login").with(csrf()).param("username",email).param("password",password)).andExpect(status().isUnauthorized());
  mvc.perform(patch("/api/admin/users/"+id+"/enabled").session(adminSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true}")).andExpect(status().isNoContent());
  login(email,password);
  long adminId=db.queryForObject("select id from app_user where email=?",Long.class,admin);
  mvc.perform(patch("/api/admin/users/"+adminId+"/enabled").session(adminSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}")).andExpect(status().isConflict());
 }
 @Test void changementMotDePasseAvecAncienRequis() throws Exception {
  accounts.register(new AccountService.Registration(email,password,"CLIENT"));var client=login(email,password);
  mvc.perform(post("/api/account/password").session(client).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"currentPassword\":\"faux\",\"newPassword\":\"Nouveau123!\"}")).andExpect(status().isBadRequest());
  mvc.perform(post("/api/account/password").session(client).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"currentPassword\":\"Original123!\",\"newPassword\":\"Nouveau123!\"}")).andExpect(status().isNoContent());
  mvc.perform(get("/api/auth/me").session(client)).andExpect(status().isUnauthorized());login(email,"Nouveau123!");
 }
}
